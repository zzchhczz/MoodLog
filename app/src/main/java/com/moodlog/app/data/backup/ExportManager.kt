package com.moodlog.app.data.backup

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.moodlog.app.R
import com.moodlog.app.data.db.*
import com.moodlog.app.util.formatMinuteOfDay
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class ExportFormat(val ext: String, val mime: String) { CSV("csv", "text/csv"), PDF("pdf", "application/pdf") }

@Singleton
class ExportManager @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val db: MoodLogDatabase,
) {
    private class Row(val day: LocalDate, val time: String, val mood: String, val activities: String, val note: String)

    private suspend fun rows(from: Long, to: Long): List<Row> {
        val moods = db.moodLevelDao().getAllIncludingDeleted().associate { it.id to it.name }
        val acts = db.activityDao().getAllIncludingDeleted().associate { it.id to it.name }
        val links = db.entryActivityDao().observeActive().first().groupBy { it.entryId }
        return db.entryDao().observeAll().first().filter { it.epochDay in from..to }.sortedBy { it.epochDay }.map { e ->
            Row(LocalDate.ofEpochDay(e.epochDay), formatMinuteOfDay(e.minuteOfDay), moods[e.moodId] ?: "",
                links[e.id].orEmpty().mapNotNull { acts[it.activityId] }.joinToString(", "), e.note)
        }
    }

    /** Создаёт файл в cache/exports и возвращает его; null — нет записей за период. */
    suspend fun create(from: Long, to: Long, format: ExportFormat): File? = withContext(Dispatchers.IO) {
        val data = rows(from, to)
        if (data.isEmpty()) return@withContext null
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val f = File(dir, "moodlog_${LocalDate.ofEpochDay(from)}_${LocalDate.ofEpochDay(to)}.${format.ext}")
        if (format == ExportFormat.CSV) writeCsv(f, data) else writePdf(f, data, from, to)
        f
    }

    private fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""

    private fun writeCsv(f: File, rows: List<Row>) {
        val sb = StringBuilder("\uFEFF")
        sb.append(listOf(R.string.exp_col_date, R.string.exp_col_time, R.string.exp_col_mood, R.string.exp_col_activities, R.string.exp_col_note)
            .joinToString(",") { esc(com.moodlog.app.util.AppLocale.localized(ctx).getString(it)) }).append("\r\n")
        rows.forEach { sb.append(listOf(it.day.toString(), it.time, it.mood, it.activities, it.note).joinToString(",") { v -> esc(v) }).append("\r\n") }
        f.writeText(sb.toString())
    }

    private fun wrap(text: String, p: Paint, width: Float): List<String> {
        val out = ArrayList<String>()
        text.split('\n').forEach { para ->
            var line = ""
            para.split(' ').forEach { w ->
                val t = if (line.isEmpty()) w else "$line $w"
                if (p.measureText(t) <= width) line = t else { if (line.isNotEmpty()) out.add(line); line = w }
            }
            out.add(line)
        }
        return out
    }

    private fun writePdf(f: File, rows: List<Row>, from: Long, to: Long) {
        val pw = 595; val ph = 842; val m = 40f; val width = pw - 2 * m
        val body = Paint().apply { textSize = 11f; isAntiAlias = true; color = 0xFF222222.toInt() }
        val head = Paint(body).apply { textSize = 13f; typeface = Typeface.DEFAULT_BOLD }
        val title = Paint(body).apply { textSize = 20f; typeface = Typeface.DEFAULT_BOLD }
        val sub = Paint(body).apply { color = 0xFF666666.toInt() }
        val doc = PdfDocument()
        var page: PdfDocument.Page? = null
        var canvas: android.graphics.Canvas? = null
        var y = 0f
        var n = 0
        fun newPage() {
            page?.let { doc.finishPage(it) }
            n++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, n).create())
            canvas = page!!.canvas; y = m + 14f
        }
        fun line(t: String, p: Paint, lh: Float) {
            if (y + lh > ph - m) newPage()
            canvas!!.drawText(t, m, y, p); y += lh
        }
        newPage()
        val loc = com.moodlog.app.util.AppLocale.current()
        val fmt = DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(loc, "yMMMMd"), loc)
        line(com.moodlog.app.util.AppLocale.localized(ctx).getString(R.string.exp_pdf_title), title, 28f)
        line("${LocalDate.ofEpochDay(from).format(fmt)} — ${LocalDate.ofEpochDay(to).format(fmt)}", sub, 22f)
        rows.forEach { r ->
            y += 8f
            line("${r.day.format(fmt)}, ${r.time} — ${r.mood}", head, 18f)
            if (r.activities.isNotEmpty()) wrap(r.activities, sub, width).forEach { line(it, sub, 15f) }
            if (r.note.isNotBlank()) wrap(r.note, body, width).forEach { line(it, body, 15f) }
        }
        page?.let { doc.finishPage(it) }
        f.outputStream().use { doc.writeTo(it) }
        doc.close()
    }
}
