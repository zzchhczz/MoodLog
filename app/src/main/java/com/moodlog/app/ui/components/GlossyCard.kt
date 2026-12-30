package com.moodlog.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.moodlog.app.ui.theme.Dimens
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.ui.theme.lighten

/** Карточка: радиус 28dp, мягкая тень, верхний блик-кант; selected = рамка акцентом. */
@Composable
fun GlossyCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(Dimens.CardRadius),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = MoodTheme.colors
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val base = if (onClick != null) modifier.pressScale(src) else modifier
    var m = if (c.glass) {
        // Liquid Glass: полупрозрачная заливка, световой блик слева сверху и «ободок» с переходом света в тень.
        val fill = if (c.isDark) listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f))
        else listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.42f))
        val rim = if (selected) SolidColor(c.accent) else Brush.linearGradient(
            listOf(Color.White.copy(alpha = if (c.isDark) 0.55f else 0.95f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = if (c.isDark) 0.28f else 0.6f)),
        )
        base
            .clip(shape)
            .liquidGlass(Dimens.CardRadius)
            .background(Brush.verticalGradient(fill))
            .drawBehind {
                val r = size.width * 0.9f
                val center = Offset(size.width * 0.12f, 0f)
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = if (c.isDark) 0.20f else 0.5f), Color.Transparent), center = center, radius = r), radius = r, center = center)
            }
            .border(if (selected) 2.dp else 1.dp, rim, shape)
    } else {
        val border = if (selected) SolidColor(c.accent)
        else Brush.verticalGradient(listOf(Color.White.copy(alpha = if (c.isDark) 0.14f else 0.8f), Color.White.copy(alpha = 0f)))
        base
            .shadow(10.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(c.card.lighten(0.05f), c.card)))
            .border(if (selected) 2.dp else 1.dp, border, shape)
    }
    if (onClick != null) m = m.clickable(interactionSource = src, indication = null, onClick = onClick)
    Column(m.padding(contentPadding), content = content)
}
