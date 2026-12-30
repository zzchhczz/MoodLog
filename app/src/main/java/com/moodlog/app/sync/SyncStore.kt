package com.moodlog.app.sync

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.moodlog.app.data.db.*
import com.moodlog.app.notifications.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** Мост БД ↔ SyncData (связи по uuid, медиа по хешу содержимого). */
@Singleton
class SyncStore @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val db: MoodLogDatabase,
    private val scheduler: ReminderScheduler,
) {
    /** [refToFile]: ссылка на медиа (sha256.ext) → локальный файл (для загрузки на сервер и подстановки в URI). */
    class Snapshot(val data: SyncData, val refToFile: Map<String, File>)

    private data class Sig(val len: Long, val mtime: Long, val ref: String)
    private val hashCache = ConcurrentHashMap<String, Sig>()
    private val refRegex = Regex("^[A-Za-z0-9._-]{1,128}$")

    private data class Key(override val updatedAt: Long, override val deleted: Boolean, override val deviceId: String) : Syncable {
        override val uuid: String get() = ""
    }
    private fun key(u: Long, d: Boolean, dev: String) = Key(u, d, dev)

    fun localFile(dir: String, ref: String): File = File(File(ctx.filesDir, dir), ref)
    fun validRef(r: String) = refRegex.matches(r) && !r.contains("..")

    /** (папка, ссылка) для всех медиа живых записей. */
    fun mediaRefs(d: SyncData): List<Pair<String, String>> =
        d.entries.filter { !it.deleted }
            .flatMap { e -> e.photos.map { "photos" to it } + listOfNotNull(e.audio?.let { "audio" to it }) }
            .filter { validRef(it.second) }.distinct()

    private fun refFor(dir: String, uri: String, refs: MutableMap<String, File>): String {
        val name = uri.substringAfterLast('/')
        val f = File(File(ctx.filesDir, dir), name)
        if (!f.isFile) return name
        val cached = hashCache[f.absolutePath]
        val sig = if (cached != null && cached.len == f.length() && cached.mtime == f.lastModified()) cached else {
            val ext = name.substringAfterLast('.', "bin").let { if (Regex("[A-Za-z0-9]{1,8}").matches(it)) it.lowercase() else "bin" }
            Sig(f.length(), f.lastModified(), SyncCrypto.sha256Hex(f) + "." + ext).also { hashCache[f.absolutePath] = it }
        }
        refs[sig.ref] = f
        return sig.ref
    }

    suspend fun snapshot(): Snapshot {
        val refs = HashMap<String, File>()
        val moods = db.moodLevelDao().getAllIncludingDeleted()
        val acts = db.activityDao().getAllIncludingDeleted()
        val entries = db.entryDao().getAllIncludingDeleted()
        val links = db.entryActivityDao().getAll()
        val moodU = moods.associate { it.id to it.uuid }
        val actU = acts.associate { it.id to it.uuid }
        val entryU = entries.associate { it.id to it.uuid }
        val data = SyncData(
            moods.map { SMood(it.uuid, it.level, it.name, it.colorArgb, it.position, it.emoji, it.updatedAt, it.deleted, it.deviceId) },
            acts.map { SActivity(it.uuid, it.name, it.iconKey, it.groupKey, it.position, it.favorite, it.updatedAt, it.deleted, it.deviceId) },
            entries.mapNotNull { e ->
                val mu = moodU[e.moodId] ?: return@mapNotNull null
                SEntry(e.uuid, e.epochDay, e.minuteOfDay, mu, e.note, e.photoUris.map { refFor("photos", it, refs) },
                    e.audioUri?.let { refFor("audio", it, refs) }, e.updatedAt, e.deleted, e.deviceId)
            },
            links.mapNotNull { l ->
                val eu = entryU[l.entryId] ?: return@mapNotNull null
                val au = actU[l.activityId] ?: return@mapNotNull null
                SLink(l.uuid, eu, au, l.updatedAt, l.deleted, l.deviceId)
            },
            db.reminderDao().getAllIncludingDeleted().map { SReminder(it.uuid, it.hour, it.minute, it.daysMask, it.enabled, it.updatedAt, it.deleted, it.deviceId) },
            db.noteTemplateDao().getAllIncludingDeleted().map { STemplate(it.uuid, it.title, it.body, it.position, it.updatedAt, it.deleted, it.deviceId) },
            db.goalDao().getAllIncludingDeleted().map { SGoal(it.uuid, it.templateKey, it.title, it.targetDays, it.startDay, it.checkedDays, it.archived, it.updatedAt, it.deleted, it.deviceId) },
            db.importantDayDao().getAllIncludingDeleted().map { SImportantDay(it.uuid, it.category, it.title, it.epochDay, it.yearly, it.remindDaysBefore, it.updatedAt, it.deleted, it.deviceId) },
            db.dayMetricDao().getAllIncludingDeleted().map { SMetric(it.uuid, it.epochDay, it.kind, it.value, it.text, it.updatedAt, it.deleted, it.deviceId) },
            db.quickNoteDao().getAllIncludingDeleted().map { SQuickNote(it.uuid, it.text, it.createdAt, it.updatedAt, it.deleted, it.deviceId) },
        ).sorted()
        return Snapshot(data, refs)
    }

    /**
     * Записывает результат слияния в БД. Строка пишется, только если пришедшая версия новее текущей в БД
     * (правка пользователя во время синхронизации не затирается); при [force] (режим «Скачать») — если отличается.
     */
    suspend fun apply(merged: SyncData, snap: Snapshot, force: Boolean) {
        db.withTransaction {
            fun write(inc: Syncable, u: Long, d: Boolean, dev: String) =
                if (force) !(inc.updatedAt == u && inc.deleted == d && inc.deviceId == dev) else SyncMerge.beats(inc, key(u, d, dev))

            val md = db.moodLevelDao(); val ad = db.activityDao(); val ed = db.entryDao(); val ld = db.entryActivityDao()
            val rd = db.reminderDao(); val td = db.noteTemplateDao()

            val moodsEx = md.getAllIncludingDeleted().associateBy { it.uuid }
            for (m in merged.moods) {
                val ex = moodsEx[m.uuid]
                val ent = MoodLevelEntity(ex?.id ?: 0, m.uuid, m.level, m.name, m.colorArgb, m.position, m.emoji, m.updatedAt, m.deleted, m.deviceId)
                if (ex == null) md.insert(ent) else if (write(m, ex.updatedAt, ex.deleted, ex.deviceId)) md.update(ent)
            }
            val actsEx = ad.getAllIncludingDeleted().associateBy { it.uuid }
            for (a in merged.activities) {
                val ex = actsEx[a.uuid]
                val ent = ActivityEntity(ex?.id ?: 0, a.uuid, a.name, a.iconKey, a.groupKey, a.position, a.favorite, a.updatedAt, a.deleted, a.deviceId)
                if (ex == null) ad.insert(ent) else if (write(a, ex.updatedAt, ex.deleted, ex.deviceId)) ad.update(ent)
            }
            val moodId = md.getAllIncludingDeleted().associate { it.uuid to it.id }
            val actId = ad.getAllIncludingDeleted().associate { it.uuid to it.id }

            fun uri(dir: String, ref: String) = Uri.fromFile(snap.refToFile[ref] ?: localFile(dir, ref)).toString()
            val entEx = ed.getAllIncludingDeleted()
            val byUuid = entEx.associateBy { it.uuid }
            val byDay = entEx.associateBy { it.epochDay }
            val replaced = HashSet<Long>() // записи, у которых «по дню» заменился uuid (проигравшая запись дня)
            for (e in merged.entries) {
                val mid = moodId[e.moodUuid] ?: continue
                val ex = byUuid[e.uuid] ?: byDay[e.epochDay]
                val ent = EntryEntity(ex?.id ?: 0, e.uuid, e.epochDay, e.minuteOfDay, mid, e.note, e.photos.map { uri("photos", it) },
                    e.audio?.let { uri("audio", it) }, e.updatedAt, e.deleted, e.deviceId)
                runCatching {
                    if (ex == null) ed.insert(ent)
                    else if (ex.uuid != e.uuid) { ed.update(ent); replaced += ex.id }
                    else if (write(e, ex.updatedAt, ex.deleted, ex.deviceId)) ed.update(ent)
                    Unit
                }
            }

            val entryId = ed.getAllIncludingDeleted().associate { it.uuid to it.id }
            val linksEx = ld.getAll().associateBy { it.entryId to it.activityId }
            val mergedPairs = HashSet<Pair<Long, Long>>()
            for (l in merged.links) {
                val eid = entryId[l.entryUuid] ?: continue
                val aid = actId[l.activityUuid] ?: continue
                mergedPairs += eid to aid
                val ex = linksEx[eid to aid]
                val ent = EntryActivityEntity(ex?.id ?: 0, ex?.uuid ?: l.uuid, eid, aid, l.updatedAt, l.deleted, l.deviceId)
                if (ex == null) ld.insert(ent) else if (eid in replaced || write(l, ex.updatedAt, ex.deleted, ex.deviceId)) ld.update(ent)
            }
            if (replaced.isNotEmpty()) { // у заменённой записи чужие связи, которых нет в результате, гасим
                val now = System.currentTimeMillis()
                for ((k, ex) in linksEx) if (k.first in replaced && k !in mergedPairs && !ex.deleted) ld.update(ex.copy(deleted = true, updatedAt = now))
            }

            val remEx = rd.getAllIncludingDeleted().associateBy { it.uuid }
            for (r in merged.reminders) {
                val ex = remEx[r.uuid]
                val ent = ReminderEntity(ex?.id ?: 0, r.uuid, r.hour, r.minute, r.daysMask, r.enabled, r.updatedAt, r.deleted, r.deviceId)
                if (ex == null) rd.insert(ent) else if (write(r, ex.updatedAt, ex.deleted, ex.deviceId)) rd.update(ent)
            }
            val tplEx = td.getAllIncludingDeleted().associateBy { it.uuid }
            for (t in merged.templates) {
                val ex = tplEx[t.uuid]
                val ent = NoteTemplateEntity(ex?.id ?: 0, t.uuid, t.title, t.body, t.position, t.updatedAt, t.deleted, t.deviceId)
                if (ex == null) td.insert(ent) else if (write(t, ex.updatedAt, ex.deleted, ex.deviceId)) td.update(ent)
            }
            val gd = db.goalDao(); val idd = db.importantDayDao(); val md2 = db.dayMetricDao(); val qd = db.quickNoteDao()
            val goalEx = gd.getAllIncludingDeleted().associateBy { it.uuid }
            for (g in merged.goals) {
                val ex = goalEx[g.uuid]
                val ent = GoalEntity(ex?.id ?: 0, g.uuid, g.templateKey, g.title, g.targetDays, g.startDay, g.checkedDays, g.archived, g.updatedAt, g.deleted, g.deviceId)
                if (ex == null) gd.insert(ent) else if (write(g, ex.updatedAt, ex.deleted, ex.deviceId)) gd.update(ent)
            }
            val idEx = idd.getAllIncludingDeleted().associateBy { it.uuid }
            for (d in merged.importantDays) {
                val ex = idEx[d.uuid]
                val ent = ImportantDayEntity(ex?.id ?: 0, d.uuid, d.category, d.title, d.epochDay, d.yearly, d.remindDaysBefore, d.updatedAt, d.deleted, d.deviceId)
                if (ex == null) idd.insert(ent) else if (write(d, ex.updatedAt, ex.deleted, ex.deviceId)) idd.update(ent)
            }
            val metEx = md2.getAllIncludingDeleted().associateBy { it.uuid }
            for (m in merged.metrics) {
                val ex = metEx[m.uuid]
                val ent = DayMetricEntity(ex?.id ?: 0, m.uuid, m.epochDay, m.kind, m.value, m.text, m.updatedAt, m.deleted, m.deviceId)
                runCatching { if (ex == null) md2.insert(ent) else if (write(m, ex.updatedAt, ex.deleted, ex.deviceId)) md2.update(ent) }
            }
            val qEx = qd.getAllIncludingDeleted().associateBy { it.uuid }
            for (n in merged.quickNotes) {
                val ex = qEx[n.uuid]
                val ent = QuickNoteEntity(ex?.id ?: 0, n.uuid, n.text, n.createdAt, n.updatedAt, n.deleted, n.deviceId)
                if (ex == null) qd.insert(ent) else if (write(n, ex.updatedAt, ex.deleted, ex.deviceId)) qd.update(ent)
            }
        }
        scheduler.rescheduleAll()
    }
}
