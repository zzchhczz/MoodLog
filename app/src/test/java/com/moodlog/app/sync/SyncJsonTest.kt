package com.moodlog.app.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class SyncJsonTest {
    private val full = SyncData(
        moods = listOf(SMood("m1", 5, "Супер", -1, 0, "😀", 10, false, "A"), SMood("m2", 4, "Хорошо", 5, 1, null, 11, true, "B")),
        activities = listOf(SActivity("a1", "Спорт", "run", null, 2, true, 12, false, "A"), SActivity("a2", "Сон", "bed", "sleep", 3, false, 13, false, "A")),
        entries = listOf(
            SEntry("e1", 20000, 615, "m1", "строка\nс \"кавычками\"", listOf("h1.jpg", "h2.jpg"), "h3.m4a", 14, false, "A"),
            SEntry("e2", 20001, 0, "m2", "", emptyList(), null, 15, true, "B"),
        ),
        links = listOf(SLink("l1", "e1", "a1", 16, false, "A")),
        reminders = listOf(SReminder("r1", 21, 30, 127, true, 17, false, "A")),
        templates = listOf(STemplate("t1", "Заголовок", "☐ дело", 0, 18, false, "A")),
    ).sorted()

    @Test fun roundTripAllTables() {
        var back = SyncData()
        for (t in SyncJson.TABLES) back = SyncJson.decode(t, SyncJson.encode(t, full), back)
        assertEquals(full, back.sorted())
    }
}
