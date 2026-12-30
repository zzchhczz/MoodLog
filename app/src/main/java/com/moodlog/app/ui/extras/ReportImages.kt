package com.moodlog.app.ui.extras

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import androidx.core.content.FileProvider
import com.moodlog.app.domain.WeekReport
import java.io.File
import java.time.LocalDate
import java.util.Locale

/** Рендер отчётов в Bitmap средствами android.graphics (не зависит от экрана) + сохранение/«поделиться». */
object ReportImages {
    private const val W = 1080

    class WeekTexts(
        val title: String, val range: String, val avgLabel: String, val avg: String, val delta: String?, val entries: String,
        val weekdays: List<String>, val bestTitle: String, val bestDays: List<String>, val actsTitle: String, val acts: List<String>, val noData: String,
        val footer: String,
    )

    private fun paint(color: Int, size: Float, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color; textSize = size; textAlign = align
        typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
    }

    private fun background(c: Canvas, h: Int) {
        val p = Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), 0xFF0F1B2D.toInt(), 0xFF2B1B3D.toInt(), Shader.TileMode.CLAMP) }
        c.drawRect(0f, 0f, W.toFloat(), h.toFloat(), p)
        c.drawCircle(W * 0.9f, h * 0.08f, 320f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FF5A5F })
        c.drawCircle(W * 0.05f, h * 0.9f, 380f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x2229B6F6 })
    }

    fun weekBitmap(r: WeekReport, t: WeekTexts): Bitmap {
        val h = 1500
        val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        background(c, h)
        val white = 0xFFFFFFFF.toInt(); val gray = 0xFFB0B7C3.toInt()
        c.drawText(t.title, 70f, 150f, paint(white, 64f, true))
        c.drawText(t.range, 70f, 215f, paint(gray, 40f))
        // 7 дней
        val colW = (W - 140f) / 7f
        for (i in 0..6) {
            val cx = 70f + colW * i + colW / 2f
            c.drawText(t.weekdays[i], cx, 330f, paint(gray, 34f, false, Paint.Align.CENTER))
            val col = r.colors[i]
            if (col != null) {
                c.drawCircle(cx, 410f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
                c.drawCircle(cx - 14f, 396f, 7f, paint(0xFF222222.toInt(), 1f)); c.drawCircle(cx + 14f, 396f, 7f, paint(0xFF222222.toInt(), 1f))
                val lvl = r.levels[i] ?: 3
                val mouth = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF222222.toInt(); style = Paint.Style.STROKE; strokeWidth = 6f; strokeCap = Paint.Cap.ROUND }
                val bend = (lvl - 3) * 9f
                val path = Path().apply { moveTo(cx - 20f, 430f); quadTo(cx, 430f + bend * 2f, cx + 20f, 430f) }
                c.drawPath(path, mouth)
            } else c.drawCircle(cx, 410f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF })
        }
        // среднее
        c.drawText(t.avgLabel, 70f, 600f, paint(gray, 40f))
        if (r.avg != null) {
            c.drawText(t.avg, 70f, 740f, paint(white, 150f, true))
            t.delta?.let { c.drawText(it, 70f, 810f, paint(0xFFFFDF6B.toInt(), 40f, true)) }
            c.drawText(t.entries, 70f, 870f, paint(gray, 36f))
        } else c.drawText(t.noData, 70f, 700f, paint(white, 48f, true))
        // лучшие дни
        var y = 980f
        if (t.bestDays.isNotEmpty()) {
            c.drawText(t.bestTitle, 70f, y, paint(gray, 40f)); y += 60f
            c.drawText(t.bestDays.joinToString(", "), 70f, y, paint(white, 46f, true)); y += 90f
        }
        if (t.acts.isNotEmpty()) {
            c.drawText(t.actsTitle, 70f, y, paint(gray, 40f)); y += 60f
            t.acts.take(5).forEach { a -> c.drawText("•  $a", 70f, y, paint(white, 44f)); y += 62f }
        }
        c.drawText(t.footer, W / 2f, h - 60f, paint(0x88FFFFFF.toInt(), 32f, false, Paint.Align.CENTER))
        return bmp
    }

    /** Год в пикселях: 12 столбцов × 31 строка. [colorOf] — цвет дня (null = нет записи). */
    fun yearBitmap(year: Int, title: String, footer: String, monthNarrow: List<String>, colorOf: (LocalDate) -> Int?): Bitmap {
        val h = 1700
        val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        background(c, h)
        c.drawText(title, 70f, 140f, paint(0xFFFFFFFF.toInt(), 60f, true))
        c.drawText(year.toString(), W - 70f, 140f, paint(0xFFB0B7C3.toInt(), 60f, true, Paint.Align.RIGHT))
        val left = 70f; val top = 260f; val gap = 6f
        val cw = (W - 140f - gap * 11) / 12f
        val ch = (h - top - 150f - gap * 30) / 31f
        for (m in 1..12) {
            c.drawText(monthNarrow[m - 1], left + (m - 1) * (cw + gap) + cw / 2f, top - 24f, paint(0xFFB0B7C3.toInt(), 30f, false, Paint.Align.CENTER))
            val len = java.time.YearMonth.of(year, m).lengthOfMonth()
            for (d in 1..len) {
                val col = colorOf(LocalDate.of(year, m, d)) ?: 0x22FFFFFF
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
                val x = left + (m - 1) * (cw + gap); val y = top + (d - 1) * (ch + gap)
                c.drawRoundRect(RectF(x, y, x + cw, y + ch), 8f, 8f, p)
            }
        }
        c.drawText(footer, W / 2f, h - 60f, paint(0x88FFFFFF.toInt(), 32f, false, Paint.Align.CENTER))
        return bmp
    }

    fun writePng(bmp: Bitmap, out: java.io.OutputStream) { bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }

    fun share(ctx: Context, bmp: Bitmap, name: String, chooserTitle: String) {
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
        val f = File(dir, name.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".png")
        f.outputStream().use { writePng(bmp, it) }
        val uri: Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(i, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun fmt1(d: Double): String = String.format(Locale.US, "%.1f", d)
}
