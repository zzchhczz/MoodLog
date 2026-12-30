package com.moodlog.app.ui.extras

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.moodlog.app.ui.theme.darken
import com.moodlog.app.ui.theme.lighten

/** Векторные иллюстрации готовых целей (рисуются Canvas’ом, без растровых файлов). */
@Composable
fun GoalArt(key: String, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(color.lighten(0.25f), color.darken(0.15f))))
        when (key) {
            "growth" -> growth(color)
            "stress" -> stress(color)
            "habits" -> habits(color)
            "couple" -> couple(color)
            "family" -> family(color)
            else -> star(color)
        }
    }
}

private fun DrawScope.u(f: Float) = size.minDimension * f
private fun DrawScope.p(x: Float, y: Float) = Offset(size.width * x, size.height * y)

private fun DrawScope.heart(cx: Float, cy: Float, w: Float, c: Color) {
    val path = Path().apply {
        moveTo(cx, cy + w * 0.9f)
        cubicTo(cx - w * 1.6f, cy - w * 0.1f, cx - w * 0.7f, cy - w * 1.3f, cx, cy - w * 0.35f)
        cubicTo(cx + w * 0.7f, cy - w * 1.3f, cx + w * 1.6f, cy - w * 0.1f, cx, cy + w * 0.9f)
        close()
    }
    drawPath(path, c)
}

private fun DrawScope.growth(c: Color) {
    drawCircle(Color.White.copy(alpha = 0.85f), u(0.12f), p(0.72f, 0.26f)) // солнце
    drawCircle(Color.White.copy(alpha = 0.25f), u(0.2f), p(0.72f, 0.26f))
    val far = Path().apply { moveTo(size.width * 0.05f, size.height); lineTo(size.width * 0.35f, size.height * 0.5f); lineTo(size.width * 0.65f, size.height); close() }
    drawPath(far, c.darken(0.25f))
    val near = Path().apply { moveTo(size.width * 0.3f, size.height); lineTo(size.width * 0.62f, size.height * 0.32f); lineTo(size.width * 0.95f, size.height); close() }
    drawPath(near, c.darken(0.42f))
    val snow = Path().apply { moveTo(size.width * 0.62f, size.height * 0.32f); lineTo(size.width * 0.53f, size.height * 0.47f); lineTo(size.width * 0.62f, size.height * 0.44f); lineTo(size.width * 0.7f, size.height * 0.49f); close() }
    drawPath(snow, Color.White)
    drawLine(Color.White, p(0.62f, 0.32f), p(0.62f, 0.17f), u(0.012f)) // флажок
    drawPath(Path().apply { moveTo(size.width * 0.62f, size.height * 0.17f); lineTo(size.width * 0.73f, size.height * 0.21f); lineTo(size.width * 0.62f, size.height * 0.25f); close() }, Color(0xFFFFDF6B))
}

private fun DrawScope.stress(c: Color) {
    drawCircle(Color.White.copy(alpha = 0.9f), u(0.1f), p(0.7f, 0.25f)) // луна
    drawCircle(c.lighten(0.2f), u(0.085f), p(0.735f, 0.23f))
    for (i in 0..2) { // спокойные волны
        val y = size.height * (0.55f + i * 0.13f)
        val path = Path().apply {
            moveTo(0f, y)
            var x = 0f
            while (x < size.width) { quadraticBezierTo(x + size.width * 0.125f, y - u(0.05f), x + size.width * 0.25f, y); x += size.width * 0.25f }
        }
        drawPath(path, Color.White.copy(alpha = 0.7f - i * 0.18f), style = Stroke(u(0.018f), cap = StrokeCap.Round))
    }
    // лотос
    val cx = size.width * 0.35f; val by = size.height * 0.5f
    for (a in listOf(-38f, 0f, 38f)) {
        val petal = Path().apply {
            moveTo(cx, by)
            val dx = a / 38f * u(0.16f)
            quadraticBezierTo(cx + dx - u(0.07f), by - u(0.12f), cx + dx * 1.2f, by - u(0.22f) + kotlin.math.abs(a) * 0.002f * size.height)
            quadraticBezierTo(cx + dx + u(0.07f), by - u(0.12f), cx, by)
        }
        drawPath(petal, Color.White.copy(alpha = 0.92f))
    }
}

private fun DrawScope.habits(c: Color) {
    val shield = Path().apply {
        moveTo(size.width * 0.5f, size.height * 0.12f)
        lineTo(size.width * 0.8f, size.height * 0.24f)
        lineTo(size.width * 0.78f, size.height * 0.52f)
        cubicTo(size.width * 0.76f, size.height * 0.72f, size.width * 0.6f, size.height * 0.84f, size.width * 0.5f, size.height * 0.9f)
        cubicTo(size.width * 0.4f, size.height * 0.84f, size.width * 0.24f, size.height * 0.72f, size.width * 0.22f, size.height * 0.52f)
        lineTo(size.width * 0.2f, size.height * 0.24f)
        close()
    }
    drawPath(shield, Color.White.copy(alpha = 0.92f))
    val check = Path().apply { moveTo(size.width * 0.36f, size.height * 0.5f); lineTo(size.width * 0.47f, size.height * 0.62f); lineTo(size.width * 0.66f, size.height * 0.36f) }
    drawPath(check, c.darken(0.1f), style = Stroke(u(0.045f), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    for (i in 0..2) drawCircle(Color.White.copy(alpha = 0.35f), u(0.015f + i * 0.006f), p(0.1f + i * 0.04f, 0.8f - i * 0.15f))
}

private fun DrawScope.couple(c: Color) {
    heart(size.width * 0.4f, size.height * 0.5f, u(0.22f), Color.White.copy(alpha = 0.95f))
    heart(size.width * 0.6f, size.height * 0.56f, u(0.22f), Color(0xFFFFDF6B).copy(alpha = 0.95f))
    for (i in 0..4) heart(size.width * (0.12f + i * 0.19f), size.height * (0.15f + (i % 2) * 0.08f), u(0.03f), Color.White.copy(alpha = 0.5f))
}

private fun DrawScope.family(c: Color) {
    val ground = size.height * 0.88f
    val house = Path().apply { moveTo(size.width * 0.12f, size.height * 0.45f); lineTo(size.width * 0.35f, size.height * 0.22f); lineTo(size.width * 0.58f, size.height * 0.45f); close() }
    drawRect(Color.White.copy(alpha = 0.9f), p(0.17f, 0.45f), Size(size.width * 0.36f, ground - size.height * 0.45f))
    drawPath(house, c.darken(0.35f))
    drawRect(c.darken(0.2f), p(0.29f, 0.62f), Size(size.width * 0.12f, ground - size.height * 0.62f))
    heart(size.width * 0.35f, size.height * 0.38f, u(0.05f), Color(0xFFFF5A5F))
    // человечки
    val cols = listOf(Color.White, Color(0xFFFFDF6B), Color.White)
    val xs = listOf(0.66f, 0.78f, 0.9f); val hs = listOf(0.3f, 0.34f, 0.22f)
    for (i in 0..2) {
        val x = size.width * xs[i]; val h = size.height * hs[i]
        drawCircle(cols[i], u(0.035f), Offset(x, ground - h - u(0.03f)))
        drawRoundRect(cols[i], Offset(x - u(0.03f), ground - h), Size(u(0.06f), h), androidx.compose.ui.geometry.CornerRadius(u(0.03f)))
    }
    drawLine(Color.White.copy(alpha = 0.5f), Offset(0f, ground), Offset(size.width, ground), u(0.01f))
}

private fun DrawScope.star(c: Color) {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) u(0.3f) else u(0.13f)
        val a = Math.PI / 5 * i - Math.PI / 2
        val pt = Offset(size.width / 2 + (r * Math.cos(a)).toFloat(), size.height / 2 + (r * Math.sin(a)).toFloat())
        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    path.close()
    drawPath(path, Color(0xFFFFDF6B))
}
