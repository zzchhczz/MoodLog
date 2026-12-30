package com.moodlog.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.moodlog.app.sync.*
import com.moodlog.app.data.db.*
import com.moodlog.app.notifications.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/** Резервная копия: zip с data.json (все таблицы, связи по uuid), photos/ и audio/. Восстановление — слияние по uuid/дню, побеждает более новый updatedAt. */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val db: MoodLogDatabase,
    private val scheduler: ReminderScheduler,
) {
    private fun mediaDir(n: String) = File(ctx.filesDir, n).apply { mkdirs() }
    private fun nameOf(uri: String) = uri.substringAfterLast('/')
    private fun JSONObject.common(uuid: String, upd: Long, del: Boolean, dev: String) = apply {
        put("uuid", uuid); put("updatedAt", upd); put("deleted", del); put("deviceId", dev)
    }

    suspend fun export(target: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val moods = db.moodLevelDao().getAllIncludingDeleted()
            val acts = db.activityDao().getAllIncludingDeleted()
            val entries = db.entryDao().getAllIncludingDeleted()
            val links = db.entryActivityDao().getAll()
            val moodUuid = moods.associate { it.id to it.uuid }
            val actUuid = acts.associate { it.id to it.uuid }
            val entryUuid = entries.associate { it.id to it.uuid }
            val root = JSONObject().put("app", "MoodLog").put("version", 1).put("exportedAt", System.currentTimeMillis())
            root.put("moods", JSONArray(moods.map { JSONObject().common(it.uuid, it.updatedAt, it.deleted, it.deviceId)
                .put("level", it.level).put("name", it.name).put("colorArgb", it.colorArgb).put("position", it.position).put("emoji", it.emoji ?: JSONObject.NULL) }))
            root.put("activities", JSONArray(acts.map { JSONObject().common(it.uuid, it.updatedAt, it.deleted, it.deviceId)
                .put("name", it.name).put("iconKey", it.iconKey).put("groupKey", it.groupKey ?: JSONObject.NULL).put("position", it.position).put("favorite", it.favorite) }))
            root.put("entries", JSONArray(entries.map { e -> JSONObject().common(e.uuid, e.updatedAt, e.deleted, e.deviceId)
                .put("epochDay", e.epochDay).put("minuteOfDay", e.minuteOfDay).put("moodUuid", moodUuid[e.moodId]).put("note", e.note)
                .put("photos", JSONArray(e.photoUris.map { nameOf(it) })).put("audio", e.audioUri?.let { nameOf(it) } ?: JSONObject.NULL) }))
            root.put("links", JSONArray(links.mapNotNull { l ->
                val eu = entryUuid[l.entryId] ?: return@mapNotNull null; val au = actUuid[l.activityId] ?: return@mapNotNull null
                JSONObject().common(l.uuid, l.updatedAt, l.deleted, l.deviceId).put("entryUuid", eu).put("activityUuid", au)
            }))
            root.put("reminders", JSONArray(db.reminderDao().getAllIncludingDeleted().map { JSONObject().common(it.uuid, it.updatedAt, it.deleted, it.deviceId)
                .put("hour", it.hour).put("minute", it.minute).put("daysMask", it.daysMask).put("enabled", it.enabled) }))
            root.put("templates", JSONArray(db.noteTemplateDao().getAllIncludingDeleted().map { JSONObject().common(it.uuid, it.updatedAt, it.deleted, it.deviceId)
                .put("title", it.title).put("body", it.body).put("position", it.position) }))
            // Таблицы extras — тем же JSON-форматом, что и синхронизация.
            val extra = SyncData(
                goals = db.goalDao().getAllIncludingDeleted().map { SGoal(it.uuid, it.templateKey, it.title, it.targetDays, it.startDay, it.checkedDays, it.archived, it.updatedAt, it.deleted, it.deviceId) },
                importantDays = db.importantDayDao().getAllIncludingDeleted().map { SImportantDay(it.uuid, it.category, it.title, it.epochDay, it.yearly, it.remindDaysBefore, it.updatedAt, it.deleted, it.deviceId) },
                metrics = db.dayMetricDao().getAllIncludingDeleted().map { SMetric(it.uuid, it.epochDay, it.kind, it.value, it.text, it.updatedAt, it.deleted, it.deviceId) },
                quickNotes = db.quickNoteDao().getAllIncludingDeleted().map { SQuickNote(it.uuid, it.text, it.createdAt, it.updatedAt, it.deleted, it.deviceId) },
            )
            for (t in listOf("goals", "important_days", "metrics", "quick_notes")) root.put(t, JSONArray(String(SyncJson.encode(t, extra), Charsets.UTF_8)))

            ctx.contentResolver.openOutputStream(target, "w")!!.use { out ->
                ZipOutputStream(out.buffered()).use { zip ->
                    zip.putNextEntry(ZipEntry("data.json")); zip.write(root.toString().toByteArray()); zip.closeEntry()
                    val names = HashSet<String>()
                    entries.forEach { e ->
                        e.photoUris.forEach { u -> addFile(zip, "photos", nameOf(u), names) }
                        e.audioUri?.let { addFile(zip, "audio", nameOf(it), names) }
                    }
                }
            }
        }
    }

    private fun addFile(zip: ZipOutputStream, dir: String, name: String, seen: MutableSet<String>) {
        val f = File(mediaDir(dir), name)
        if (!f.exists() || !seen.add("$dir/$name")) return
        zip.putNextEntry(ZipEntry("$dir/$name")); f.inputStream().use { it.copyTo(zip) }; zip.closeEntry()
    }

    /** Возвращает число записей дневника в копии. */
    suspend fun restore(source: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var json: String? = null
            ctx.contentResolver.openInputStream(source)!!.use { ins ->
                ZipInputStream(ins.buffered()).use { zip ->
                    var e = zip.nextEntry
                    while (e != null) {
                        val n = e.name
                        when {
                            n == "data.json" -> json = zip.readBytes().toString(Charsets.UTF_8)
                            (n.startsWith("photos/") || n.startsWith("audio/")) && !e.isDirectory && !n.contains("..") -> {
                                val f = File(mediaDir(n.substringBefore('/')), n.substringAfter('/'))
                                if (!f.exists()) f.outputStream().use { zip.copyTo(it) }
                            }
                        }
                        e = zip.nextEntry
                    }
                }
            }
            val root = JSONObject(json ?: error("data.json not found"))
            require(root.optString("app") == "MoodLog") { "not a MoodLog backup" }
            merge(root)
            scheduler.rescheduleAll()
            root.getJSONArray("entries").length()
        }
    }

    private fun JSONArray.objs() = (0 until length()).map { getJSONObject(it) }
    private fun JSONObject.str(k: String) = if (isNull(k)) null else getString(k)

    private suspend fun merge(root: JSONObject) = db.withTransaction {
        val md = db.moodLevelDao(); val ad = db.activityDao(); val ed = db.entryDao(); val ld = db.entryActivityDao()
        root.getJSONArray("moods").objs().forEach { j ->
            val ex = md.getAllIncludingDeleted().firstOrNull { it.uuid == j.getString("uuid") }
            val inc = MoodLevelEntity(ex?.id ?: 0, j.getString("uuid"), j.getInt("level"), j.getString("name"), j.getInt("colorArgb"),
                j.optInt("position"), j.str("emoji"), j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            if (ex == null) md.insert(inc) else if (inc.updatedAt > ex.updatedAt) md.update(inc)
        }
        root.getJSONArray("activities").objs().forEach { j ->
            val ex = ad.getAllIncludingDeleted().firstOrNull { it.uuid == j.getString("uuid") }
            val inc = ActivityEntity(ex?.id ?: 0, j.getString("uuid"), j.getString("name"), j.getString("iconKey"), j.str("groupKey"),
                j.getInt("position"), j.optBoolean("favorite"), j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            if (ex == null) ad.insert(inc) else if (inc.updatedAt > ex.updatedAt) ad.update(inc)
        }
        val moodId = md.getAllIncludingDeleted().associate { it.uuid to it.id }
        val actId = ad.getAllIncludingDeleted().associate { it.uuid to it.id }
        root.getJSONArray("entries").objs().forEach { j ->
            val mid = moodId[j.getString("moodUuid")] ?: return@forEach
            val day = j.getLong("epochDay")
            val ex = ed.getByDay(day)
            val photos = j.getJSONArray("photos").let { a -> (0 until a.length()).map { android.net.Uri.fromFile(File(mediaDir("photos"), a.getString(it))).toString() } }
            val audio = j.str("audio")?.let { android.net.Uri.fromFile(File(mediaDir("audio"), it)).toString() }
            val inc = EntryEntity(ex?.id ?: 0, ex?.uuid ?: j.getString("uuid"), day, j.getInt("minuteOfDay"), mid, j.getString("note"), photos, audio,
                j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            if (ex == null) ed.insert(inc) else if (inc.updatedAt > ex.updatedAt) ed.update(inc)
        }
        val entryId = ed.getAllIncludingDeleted().associate { it.uuid to it.id }
        val existingLinks = ld.getAll().associateBy { it.entryId to it.activityId }
        root.getJSONArray("links").objs().forEach { j ->
            val eid = entryId[j.getString("entryUuid")] ?: return@forEach
            val aid = actId[j.getString("activityUuid")] ?: return@forEach
            val ex = existingLinks[eid to aid]
            val inc = EntryActivityEntity(ex?.id ?: 0, ex?.uuid ?: j.getString("uuid"), eid, aid, j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            if (ex == null) ld.insert(inc) else if (inc.updatedAt > ex.updatedAt) ld.update(inc)
        }
        val rd = db.reminderDao()
        root.getJSONArray("reminders").objs().forEach { j ->
            val ex = rd.getAllIncludingDeleted().firstOrNull { it.uuid == j.getString("uuid") }
            val inc = ReminderEntity(ex?.id ?: 0, j.getString("uuid"), j.getInt("hour"), j.getInt("minute"), j.getInt("daysMask"), j.getBoolean("enabled"),
                j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            if (ex == null) rd.insert(inc) else if (inc.updatedAt > ex.updatedAt) rd.update(inc)
        }
        val td = db.noteTemplateDao()
        root.getJSONArray("templates").objs().forEach { j ->
            val ex = td.getAllIncludingDeleted().firstOrNull { it.uuid == j.getString("uuid") }
            val inc = NoteTemplateEntity(ex?.id ?: 0, j.getString("uuid"), j.getString("title"), j.getString("body"), j.getInt("position"),
                j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            if (ex == null) td.insert(inc) else if (inc.updatedAt > ex.updatedAt) td.update(inc)
        }
        // Таблицы extras (в старых копиях их нет — пропускаем).
        var x = SyncData()
        for (t in listOf("goals", "important_days", "metrics", "quick_notes")) {
            if (root.has(t)) x = SyncJson.decode(t, root.getJSONArray(t).toString().toByteArray(Charsets.UTF_8), x)
        }
        val gd = db.goalDao(); val idd = db.importantDayDao(); val mtd = db.dayMetricDao(); val qd = db.quickNoteDao()
        val gEx = gd.getAllIncludingDeleted().associateBy { it.uuid }
        x.goals.forEach { g ->
            val ex = gEx[g.uuid]
            val inc = GoalEntity(ex?.id ?: 0, g.uuid, g.templateKey, g.title, g.targetDays, g.startDay, g.checkedDays, g.archived, g.updatedAt, g.deleted, g.deviceId)
            if (ex == null) gd.insert(inc) else if (inc.updatedAt > ex.updatedAt) gd.update(inc)
        }
        val iEx = idd.getAllIncludingDeleted().associateBy { it.uuid }
        x.importantDays.forEach { d ->
            val ex = iEx[d.uuid]
            val inc = ImportantDayEntity(ex?.id ?: 0, d.uuid, d.category, d.title, d.epochDay, d.yearly, d.remindDaysBefore, d.updatedAt, d.deleted, d.deviceId)
            if (ex == null) idd.insert(inc) else if (inc.updatedAt > ex.updatedAt) idd.update(inc)
        }
        val mEx = mtd.getAllIncludingDeleted().associateBy { it.uuid }
        x.metrics.forEach { m ->
            val ex = mEx[m.uuid]
            val inc = DayMetricEntity(ex?.id ?: 0, m.uuid, m.epochDay, m.kind, m.value, m.text, m.updatedAt, m.deleted, m.deviceId)
            runCatching { if (ex == null) mtd.insert(inc) else if (inc.updatedAt > ex.updatedAt) mtd.update(inc) }
        }
        val qEx = qd.getAllIncludingDeleted().associateBy { it.uuid }
        x.quickNotes.forEach { n ->
            val ex = qEx[n.uuid]
            val inc = QuickNoteEntity(ex?.id ?: 0, n.uuid, n.text, n.createdAt, n.updatedAt, n.deleted, n.deviceId)
            if (ex == null) qd.insert(inc) else if (inc.updatedAt > ex.updatedAt) qd.update(inc)
        }
    }
}
