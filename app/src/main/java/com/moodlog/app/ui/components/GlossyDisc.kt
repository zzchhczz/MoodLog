package com.moodlog.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.runtime.Composable
import com.moodlog.app.ui.theme.darken
import com.moodlog.app.ui.theme.lighten

/** Глянцевый диск диаметра d в точке (0,0) текущей системы координат + блик. */
fun DrawScope.drawGlossyDisc(color: Color, d: Float, glossy: Boolean = true) {
    drawCircle(
        brush = Brush.verticalGradient(listOf(color.lighten(0.2f), color, color.darken(0.14f)), startY = 0f, endY = d),
        radius = d / 2, center = Offset(d / 2, d / 2),
    )
    if (glossy) {
        val w = d * 0.7f
        val h = d * 0.36f
        val top = d * 0.06f
        drawOval(
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0f)), startY = top, endY = top + h),
            topLeft = Offset((d - w) / 2, top), size = Size(w, h),
        )
    }
}

@Composable
fun GlossyDot(color: Color, modifier: Modifier) {
    Canvas(modifier) { drawGlossyDisc(color, size.minDimension) }
}
