package com.moodlog.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.ui.theme.MoodLogPalette

/** level: 5 = супер ... 1 = ужасно. Векторная мордашка в одной из трёх тем. */
@Composable
fun MoodFace(
    level: Int,
    color: Color,
    modifier: Modifier = Modifier.size(48.dp),
    style: FaceStyle = FaceStyle.FILLED,
    glossy: Boolean = true,
) {
    Canvas(modifier) { drawMoodFace(level, color, style, glossy, Offset.Zero, size.minDimension) }
}

fun DrawScope.drawMoodFace(
    level: Int, color: Color, style: FaceStyle, glossy: Boolean = true,
    origin: Offset = Offset.Zero, diameter: Float = size.minDimension,
) {
    val d = diameter
    val sw = d * 0.065f
    translate(left = origin.x, top = origin.y) {
        when (style) {
            FaceStyle.FILLED -> { drawGlossyDisc(color, d, glossy); drawFeatures(level, d, MoodLogPalette.FaceInk, sw, false) }
            FaceStyle.BIG_EYES -> { drawGlossyDisc(color, d, glossy); drawFeatures(level, d, MoodLogPalette.FaceInk, sw, true) }
            FaceStyle.OUTLINE -> {
                drawCircle(color, radius = d / 2 - sw / 2, center = Offset(d / 2, d / 2), style = Stroke(sw))
                drawFeatures(level, d, color, sw, false)
            }
        }
    }
}

private fun DrawScope.drawFeatures(level: Int, d: Float, ink: Color, sw: Float, bigEyes: Boolean) {
    val eyeY = d * 0.40f
    val xs = listOf(d * 0.34f, d * 0.66f)
    if (bigEyes) {
        val er = d * 0.14f
        val py = if (level <= 2) d * 0.025f else if (level >= 4) -d * 0.015f else 0f
        xs.forEach { x ->
            drawCircle(Color.White, er, Offset(x, eyeY))
            drawCircle(ink, er * 0.5f, Offset(x, eyeY + py))
        }
    } else {
        xs.forEach { x -> drawCircle(ink, d * 0.055f, Offset(x, eyeY)) }
    }
    if (level == 1) {
        val by = if (bigEyes) d * 0.08f else 0f
        drawLine(ink, Offset(d * 0.24f, d * 0.31f - by), Offset(d * 0.42f, d * 0.25f - by), sw, StrokeCap.Round)
        drawLine(ink, Offset(d * 0.58f, d * 0.25f - by), Offset(d * 0.76f, d * 0.31f - by), sw, StrokeCap.Round)
    }
    val k = when (level) { 5 -> 1f; 4 -> 0.55f; 3 -> 0f; 2 -> -0.55f; else -> -1f }
    val y = if (k >= 0) d * 0.60f else d * 0.68f
    val path = Path().apply {
        moveTo(d * 0.30f, y)
        quadraticBezierTo(d * 0.5f, y + k * d * 0.30f, d * 0.70f, y)
    }
    if (level == 5) {
        path.close()
        drawPath(path, ink)
    } else {
        drawPath(path, ink, style = Stroke(width = sw, cap = StrokeCap.Round))
    }
}

