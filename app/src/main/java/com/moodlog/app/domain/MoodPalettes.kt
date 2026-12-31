package com.moodlog.app.domain

/** colors: ARGB, порядок: супер, хорошо, так себе, плохо, ужасно. */
data class MoodPalette(val id: String, val colors: List<Int>)

object MoodPalettes {
    private fun p(id: String, vararg c: Long) = MoodPalette(id, c.map { it.toInt() })
    val all = listOf(
        // Reference palette from the MoodLog picker screenshot: teal, lime, blue, orange, red.
        p("default", 0xFF15B790, 0xFF8CCD2A, 0xFF56A7D7, 0xFFF78C1E, 0xFFF12039),
        p("rainbow", 0xFF15B790, 0xFF8CCD2A, 0xFF56A7D7, 0xFFF78C1E, 0xFFF12039),
        p("pastel", 0xFFA8E6CF, 0xFFDCEDC1, 0xFFFFD3B6, 0xFFFFAAA5, 0xFFB5B9C6),
        p("ocean", 0xFF4DD0E1, 0xFF4FC3F7, 0xFF7986CB, 0xFF9575CD, 0xFF78909C),
        p("sunset", 0xFFFFD54F, 0xFFFFB74D, 0xFFFF8A65, 0xFFE57373, 0xFFBA68C8),
    )
    fun byId(id: String) = all.firstOrNull { it.id == id } ?: all.first()
}
