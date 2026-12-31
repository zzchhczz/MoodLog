package com.moodlog.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.moodlog.app.domain.FaceStyle

/**
 * Mood faces reproduced 1:1 from the reference screenshot:
 *  - flat saturated disc (no gloss/gradient),
 *  - black eyes / brows,
 *  - dark-maroon mouth strokes,
 *  - five distinct expressions (laughing tongue, smile, neutral, worried frown, scrunched >< frown).
 */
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

private val FaceEyeInk = Color(0xFF000000)
private val FaceMouthInk = Color(0xFF6C1313)
private val FaceMouthFill = Color(0xFFFF916E)
private val FaceTongue = Color(0xFFDB172E)

fun DrawScope.drawMoodFace(
    level: Int, color: Color, style: FaceStyle, glossy: Boolean = true,
    origin: Offset = Offset.Zero, diameter: Float = size.minDimension,
) {
    val d = diameter
    val sw = d * 0.034f
    translate(left = origin.x, top = origin.y) {
        when (style) {
            FaceStyle.FILLED -> {
                drawCircle(color, radius = d / 2f, center = Offset(d / 2f, d / 2f))
                drawReferenceFeatures(level, d, sw, bigEyes = false)
            }
            FaceStyle.BIG_EYES -> {
                drawCircle(color, radius = d / 2f, center = Offset(d / 2f, d / 2f))
                drawReferenceFeatures(level, d, sw, bigEyes = true)
            }
            FaceStyle.OUTLINE -> {
                drawCircle(color, radius = d / 2f - sw / 2f, center = Offset(d / 2f, d / 2f), style = Stroke(sw))
                drawReferenceFeatures(level, d, sw, bigEyes = false, lineInk = color, eyeInk = color)
            }
        }
    }
}

private fun DrawScope.drawReferenceFeatures(
    level: Int,
    d: Float,
    sw: Float,
    bigEyes: Boolean,
    lineInk: Color = FaceMouthInk,
    eyeInk: Color = FaceEyeInk,
) {
    val leftEyeX = d * 0.237f
    val rightEyeX = d * 0.763f
    val eyeY = d * 0.5865f
    val eyeR = d * 0.0515f

    // Eyes -----------------------------------------------------------------
    when {
        level == 5 -> {
            // Happy closed eyes: two soft arcs.
            drawArcPath(d, sw, eyeInk, listOf(Triple(0.155f, 0.592f, 0.211f) to 0.506f, Triple(0.845f, 0.592f, 0.789f) to 0.506f), mirror = true)
        }
        level == 1 -> {
            // Scrunched > < eyes + little stress ticks.
            val eyeSw = d * 0.038f
            drawLine(eyeInk, Offset(d * 0.20f, d * 0.53f), Offset(d * 0.30f, d * 0.59f), eyeSw, StrokeCap.Round)
            drawLine(eyeInk, Offset(d * 0.20f, d * 0.62f), Offset(d * 0.30f, d * 0.59f), eyeSw, StrokeCap.Round)
            drawLine(eyeInk, Offset(d * 0.80f, d * 0.53f), Offset(d * 0.70f, d * 0.59f), eyeSw, StrokeCap.Round)
            drawLine(eyeInk, Offset(d * 0.80f, d * 0.62f), Offset(d * 0.70f, d * 0.59f), eyeSw, StrokeCap.Round)

            val tick = Path().apply {
                moveTo(d * 0.236f, d * 0.382f)
                quadraticBezierTo(d * 0.170f, d * 0.370f, d * 0.171f, d * 0.438f)
            }
            drawPath(tick, eyeInk, style = Stroke(width = sw, cap = StrokeCap.Round))
            val tickR = Path().apply {
                moveTo(d * 0.764f, d * 0.382f)
                quadraticBezierTo(d * 0.830f, d * 0.370f, d * 0.829f, d * 0.438f)
            }
            drawPath(tickR, eyeInk, style = Stroke(width = sw, cap = StrokeCap.Round))
        }
        bigEyes -> {
            val er = d * 0.125f
            val pr = d * 0.060f
            listOf(leftEyeX, rightEyeX).forEach { x ->
                drawCircle(Color.White, er, Offset(x, eyeY))
                drawCircle(eyeInk, pr, Offset(x, eyeY))
            }
        }
        else -> {
            drawCircle(eyeInk, eyeR, Offset(leftEyeX, eyeY))
            drawCircle(eyeInk, eyeR, Offset(rightEyeX, eyeY))
        }
    }

    // Worried brows for "bad".
    if (level == 2) {
        drawArcPath(d, sw, eyeInk, listOf(Triple(0.160f, 0.419f, 0.201f) to 0.359f), mirror = false)
        drawArcPath(d, sw, eyeInk, listOf(Triple(0.840f, 0.419f, 0.799f) to 0.359f), mirror = false)
    }

    // Mouth ----------------------------------------------------------------
    when (level) {
        5 -> drawLaughingMouth(d)
        4 -> {
            val p = Path().apply {
                moveTo(d * 0.400f, d * 0.673f)
                quadraticBezierTo(d * 0.500f, d * 0.734f, d * 0.600f, d * 0.673f)
            }
            drawPath(p, lineInk, style = Stroke(width = sw, cap = StrokeCap.Round))
        }
        3 -> drawLine(
            lineInk,
            Offset(d * 0.365f, d * 0.689f),
            Offset(d * 0.635f, d * 0.689f),
            sw,
            StrokeCap.Round,
        )
        else -> {
            val p = Path().apply {
                moveTo(d * 0.372f, d * 0.756f)
                quadraticBezierTo(d * 0.500f, d * 0.550f, d * 0.628f, d * 0.756f)
            }
            drawPath(p, lineInk, style = Stroke(width = sw, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawArcPath(
    d: Float,
    sw: Float,
    color: Color,
    arcs: List<Pair<Triple<Float, Float, Float>, Float>>,
    mirror: Boolean,
) {
    arcs.forEach { (spec, ctrlY) ->
        val (startX, startY, endX) = spec
        val p = Path().apply {
            moveTo(d * startX, d * startY)
            quadraticBezierTo(d * endX, d * ctrlY, d * (endX + (endX - startX)), d * startY)
        }
        drawPath(p, color, style = Stroke(width = sw, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawLaughingMouth(d: Float) {
    // Outer D-shaped mouth with a thick maroon outline.
    val outer = Path().apply {
        moveTo(d * 0.322f, d * 0.640f)
        cubicTo(d * 0.365f, d * 0.632f, d * 0.635f, d * 0.632f, d * 0.678f, d * 0.640f)
        cubicTo(d * 0.710f, d * 0.700f, d * 0.660f, d * 0.842f, d * 0.500f, d * 0.842f)
        cubicTo(d * 0.340f, d * 0.842f, d * 0.290f, d * 0.700f, d * 0.322f, d * 0.640f)
        close()
    }
    drawPath(outer, FaceMouthInk)

    // Warm salmon interior.
    val inner = Path().apply {
        moveTo(d * 0.350f, d * 0.668f)
        cubicTo(d * 0.390f, d * 0.660f, d * 0.610f, d * 0.660f, d * 0.650f, d * 0.668f)
        cubicTo(d * 0.678f, d * 0.716f, d * 0.640f, d * 0.812f, d * 0.500f, d * 0.812f)
        cubicTo(d * 0.360f, d * 0.812f, d * 0.322f, d * 0.716f, d * 0.350f, d * 0.668f)
        close()
    }
    drawPath(inner, FaceMouthFill)

    // Red tongue tucked into the bottom of the mouth.
    clipPath(inner) {
        drawOval(
            color = FaceTongue,
            topLeft = Offset(d * 0.355f, d * 0.742f),
            size = Size(d * 0.290f, d * 0.135f),
        )
    }
}
