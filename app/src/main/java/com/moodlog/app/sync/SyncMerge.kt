package com.moodlog.app.sync

import java.util.UUID

/** Чистое слияние двух снимков по uuid. Без Android, детерминированное (merge(a,b) == merge(b,a)). */
object SyncMerge {
    data class Result(val data: SyncData, val dayConflicts: Int)

    const val DEFAULT_LABEL = "— запись с другого телефона —"

    /** true, если [a] «новее» [b]: больший updatedAt, при равенстве — удаление, затем больший deviceId (для детерминизма). */
    fun beats(a: Syncable, b: Syncable): Boolean =
        compareValuesBy(a, b, { it.updatedAt }, { it.deleted }, { it.deviceId }) > 0

    private fun <T : Syncable> byUuid(a: List<T>, b: List<T>): List<T> {
        val m = LinkedHashMap<String, T>()
        for (x in a + b) {
            val cur = m[x.uuid]
            if (cur == null || beats(x, cur)) m[x.uuid] = x
        }
        return m.values.toList()
    }

    private fun <T : Syncable> best(list: List<T>): T = list.reduce { a, b -> if (beats(b, a)) b else a }

    /** Режим «Скачать с сервера»: у локальных строк, которые есть и на сервере, приоритет сбрасывается — побеждает сервер. */
    fun remoteWins(local: SyncData, remote: SyncData): SyncData {
        val m = remote.moods.map { it.uuid }.toSet(); val a = remote.activities.map { it.uuid }.toSet()
        val e = remote.entries.map { it.uuid }.toSet(); val l = remote.links.map { it.uuid }.toSet()
        val r = remote.reminders.map { it.uuid }.toSet(); val t = remote.templates.map { it.uuid }.toSet()
        val g = remote.goals.map { it.uuid }.toSet(); val i = remote.importantDays.map { it.uuid }.toSet()
        val x = remote.metrics.map { it.uuid }.toSet(); val q = remote.quickNotes.map { it.uuid }.toSet()
        return SyncData(
            local.moods.map { if (it.uuid in m) it.copy(updatedAt = -1) else it },
            local.activities.map { if (it.uuid in a) it.copy(updatedAt = -1) else it },
            local.entries.map { if (it.uuid in e) it.copy(updatedAt = -1) else it },
            local.links.map { if (it.uuid in l) it.copy(updatedAt = -1) else it },
            local.reminders.map { if (it.uuid in r) it.copy(updatedAt = -1) else it },
            local.templates.map { if (it.uuid in t) it.copy(updatedAt = -1) else it },
            local.goals.map { if (it.uuid in g) it.copy(updatedAt = -1) else it },
            local.importantDays.map { if (it.uuid in i) it.copy(updatedAt = -1) else it },
            local.metrics.map { if (it.uuid in x) it.copy(updatedAt = -1) else it },
            local.quickNotes.map { if (it.uuid in q) it.copy(updatedAt = -1) else it },
        )
    }

    fun merge(local: SyncData, remote: SyncData, conflictLabel: String = DEFAULT_LABEL): Result {
        val moods = byUuid(local.moods, remote.moods)
        val acts = byUuid(local.activities, remote.activities)
        val reminders = byUuid(local.reminders, remote.reminders)
        val templates = byUuid(local.templates, remote.templates)

        // Записи: сначала по uuid, затем «одна запись в день».
        val entries = ArrayList<SEntry>()
        val remap = HashMap<String, String>() // uuid проигравшей записи -> uuid победившей
        var conflicts = 0
        for ((_, g) in byUuid(local.entries, remote.entries).groupBy { it.epochDay }) {
            if (g.size == 1) { entries += g[0]; continue }
            val alive = g.filter { !it.deleted }
            if (alive.size <= 1) { entries += alive.firstOrNull() ?: best(g); continue } // живая запись вытесняет чужие tombstone
            conflicts++
            val win = best(alive)
            var note = win.note; var photos = win.photos; var audio = win.audio
            for (l in alive.filter { it.uuid != win.uuid }.sortedBy { it.uuid }) {
                remap[l.uuid] = win.uuid
                val ln = l.note.trim()
                if (ln.isNotEmpty() && !note.contains(ln)) note = if (note.isBlank()) ln else note.trimEnd() + "\n\n" + conflictLabel + "\n" + ln
                photos = photos + l.photos.filter { it !in photos }
                if (audio == null) audio = l.audio
            }
            val changed = note != win.note || photos != win.photos || audio != win.audio
            entries += if (changed) win.copy(note = note, photos = photos, audio = audio, updatedAt = g.maxOf { it.updatedAt } + 1) else win
        }

        // Связи «запись–занятие»: ключ — пара (entryUuid, activityUuid); связи проигравших записей переносим на победившую.
        val entryUuids = entries.map { it.uuid }.toSet(); val actUuids = acts.map { it.uuid }.toSet()
        val pairs = LinkedHashMap<Pair<String, String>, SLink>()
        for (l0 in local.links + remote.links) {
            val e = remap[l0.entryUuid]
            val l = when {
                e == null -> l0
                l0.deleted -> continue
                else -> l0.copy(uuid = UUID.nameUUIDFromBytes("link:$e:${l0.activityUuid}".toByteArray()).toString(), entryUuid = e)
            }
            if (l.entryUuid !in entryUuids || l.activityUuid !in actUuids) continue
            val k = l.entryUuid to l.activityUuid
            val cur = pairs[k]
            if (cur == null || beats(l, cur)) pairs[k] = l
        }
        return Result(
            SyncData(
                moods, acts, entries, pairs.values.toList(), reminders, templates,
                byUuid(local.goals, remote.goals), byUuid(local.importantDays, remote.importantDays),
                byUuid(local.metrics, remote.metrics), byUuid(local.quickNotes, remote.quickNotes),
            ).sorted(), conflicts,
        )
    }
}
