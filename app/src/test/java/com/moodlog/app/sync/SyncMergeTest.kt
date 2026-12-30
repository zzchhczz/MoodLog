package com.moodlog.app.sync

import org.junit.Assert.*
import org.junit.Test

class SyncMergeTest {
    private fun mood(u: String, upd: Long, name: String = "m", del: Boolean = false, dev: String = "A") =
        SMood(u, 5, name, 0, 0, null, upd, del, dev)
    private fun act(u: String, upd: Long, del: Boolean = false) = SActivity(u, "a", "star", null, 0, false, upd, del, "A")
    private fun entry(u: String, day: Long, upd: Long, note: String = "", del: Boolean = false, dev: String = "A", photos: List<String> = emptyList(), audio: String? = null) =
        SEntry(u, day, 600, "m1", note, photos, audio, upd, del, dev)
    private fun link(u: String, e: String, a: String, upd: Long, del: Boolean = false) = SLink(u, e, a, upd, del, "A")
    private fun data(
        entries: List<SEntry> = emptyList(), links: List<SLink> = emptyList(), moods: List<SMood> = emptyList(), acts: List<SActivity> = listOf(act("act1", 1)),
    ) = SyncData(moods = moods, activities = acts, entries = entries, links = links)

    // ---- конфликты ----

    @Test fun newerLocalWins() {
        val r = SyncMerge.merge(data(listOf(entry("e1", 1, 200, "локально"))), data(listOf(entry("e1", 1, 100, "на сервере"))))
        assertEquals("локально", r.data.entries.single().note)
    }

    @Test fun newerRemoteWins() {
        val r = SyncMerge.merge(data(listOf(entry("e1", 1, 100, "локально"))), data(listOf(entry("e1", 1, 300, "на сервере"))))
        assertEquals("на сервере", r.data.entries.single().note)
    }

    @Test fun disjointRecordsAreUnited() {
        val r = SyncMerge.merge(data(listOf(entry("e1", 1, 100))), data(listOf(entry("e2", 2, 100))))
        assertEquals(setOf("e1", "e2"), r.data.entries.map { it.uuid }.toSet())
        assertEquals(0, r.dayConflicts)
    }

    @Test fun mergeIsCommutative() {
        val a = data(listOf(entry("e1", 1, 100, "a", dev = "A"), entry("e3", 3, 50, "x")), moods = listOf(mood("m1", 5, "один")))
        val b = data(listOf(entry("e1", 1, 100, "b", dev = "B"), entry("e4", 3, 60, "y")), moods = listOf(mood("m1", 5, "два", dev = "B")))
        assertEquals(SyncMerge.merge(a, b).data, SyncMerge.merge(b, a).data)
    }

    // ---- удаления ----

    @Test fun newerDeleteBeatsOlderEdit() {
        val r = SyncMerge.merge(data(listOf(entry("e1", 1, 100, "текст"))), data(listOf(entry("e1", 1, 200, "текст", del = true))))
        assertTrue(r.data.entries.single().deleted)
    }

    @Test fun newerEditResurrectsOlderDelete() {
        val r = SyncMerge.merge(data(listOf(entry("e1", 1, 300, "снова", del = false))), data(listOf(entry("e1", 1, 200, "", del = true))))
        assertFalse(r.data.entries.single().deleted)
        assertEquals("снова", r.data.entries.single().note)
    }

    @Test fun deleteWinsTie() {
        val r = SyncMerge.merge(data(listOf(entry("e1", 1, 100))), data(listOf(entry("e1", 1, 100, del = true))))
        assertTrue(r.data.entries.single().deleted)
    }

    @Test fun deletedLinkStaysDeleted() {
        val e = listOf(entry("e1", 1, 100))
        val r = SyncMerge.merge(
            data(e, listOf(link("l1", "e1", "act1", 100))),
            data(e, listOf(link("l1", "e1", "act1", 200, del = true))),
        )
        assertTrue(r.data.links.single().deleted)
    }

    @Test fun orphanLinksAreDropped() {
        val r = SyncMerge.merge(data(listOf(entry("e1", 1, 100)), listOf(link("l1", "nope", "act1", 100), link("l2", "e1", "nope", 100))), data())
        assertTrue(r.data.links.isEmpty())
    }

    // ---- «одна запись в день» ----

    @Test fun sameDayTwoPhonesKeepsNewerAndAppendsOtherNote() {
        val a = data(listOf(entry("eA", 10, 100, "утро", dev = "A")))
        val b = data(listOf(entry("eB", 10, 200, "вечер", dev = "B")))
        val r = SyncMerge.merge(a, b, "— с другого —")
        val e = r.data.entries.single()
        assertEquals(1, r.dayConflicts)
        assertEquals("eB", e.uuid)
        assertTrue(e.note.startsWith("вечер"))
        assertTrue(e.note.contains("— с другого —"))
        assertTrue(e.note.endsWith("утро"))
        assertTrue(e.updatedAt > 200) // изменение должно уйти на сервер и на второй телефон
    }

    @Test fun sameDayResultIsSameFromBothSides() {
        val a = data(listOf(entry("eA", 10, 100, "утро", dev = "A", photos = listOf("p1.jpg"))))
        val b = data(listOf(entry("eB", 10, 200, "вечер", dev = "B", photos = listOf("p2.jpg"))))
        val ab = SyncMerge.merge(a, b).data
        assertEquals(ab, SyncMerge.merge(b, a).data)
        assertEquals(listOf("p2.jpg", "p1.jpg"), ab.entries.single().photos)
    }

    @Test fun sameDayMergeIsIdempotentAndDoesNotDuplicateNote() {
        val a = data(listOf(entry("eA", 10, 100, "утро")))
        val b = data(listOf(entry("eB", 10, 200, "вечер")))
        val first = SyncMerge.merge(a, b).data
        // третий телефон всё ещё держит старую запись eA и синхронизируется с уже слитым сервером
        val again = SyncMerge.merge(a, first).data
        assertEquals(first.entries, again.entries)
    }

    @Test fun sameDayLinksMovedToWinner() {
        val a = data(listOf(entry("eA", 10, 100)), listOf(link("lA", "eA", "act1", 100)))
        val b = data(listOf(entry("eB", 10, 200)), emptyList())
        val r = SyncMerge.merge(a, b)
        val l = r.data.links.single()
        assertEquals("eB", l.entryUuid)
        assertFalse(l.deleted)
    }

    @Test fun sameDayAliveBeatsForeignTombstone() {
        val r = SyncMerge.merge(data(listOf(entry("eA", 10, 100, "жива"))), data(listOf(entry("eB", 10, 500, "", del = true))))
        assertEquals("eA", r.data.entries.single().uuid)
        assertEquals(0, r.dayConflicts)
    }

    @Test fun sameDayIdenticalNoteNotDuplicated() {
        val r = SyncMerge.merge(data(listOf(entry("eA", 10, 100, "то же"))), data(listOf(entry("eB", 10, 200, "то же"))))
        assertEquals("то же", r.data.entries.single().note)
        assertEquals(200L, r.data.entries.single().updatedAt) // содержимое не менялось — updatedAt не трогаем
    }

    // ---- режим «Скачать с сервера» ----

    @Test fun remoteWinsModeOverridesNewerLocalOnSharedRowsButKeepsLocalOnly() {
        val local = data(listOf(entry("e1", 1, 900, "локально"), entry("e2", 2, 900, "только у меня")))
        val remote = data(listOf(entry("e1", 1, 100, "сервер")))
        val r = SyncMerge.merge(SyncMerge.remoteWins(local, remote), remote).data
        assertEquals("сервер", r.entries.first { it.uuid == "e1" }.note)
        assertEquals("только у меня", r.entries.first { it.uuid == "e2" }.note)
    }

    @Test fun moodEditedOnOnePhoneReachesOther() {
        val seed = mood("m1", 0, "Супер")
        val edited = mood("m1", 500, "Отлично", dev = "B")
        assertEquals("Отлично", SyncMerge.merge(data(moods = listOf(seed)), data(moods = listOf(edited))).data.moods.single().name)
    }
}
