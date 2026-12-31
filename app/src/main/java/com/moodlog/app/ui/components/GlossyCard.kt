package com.moodlog.app.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.moodlog.app.ui.theme.Dimens
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.ui.theme.StyleMode

/**
 * GlassAlarm-style thin glass card:
 * gradient translucent fill, soft top gloss, hairline specular line and a three-stop rim.
 * `selected` switches the rim to the accent gradient.
 */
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
    val src = remember { MutableInteractionSource() }
    var m = if (onClick != null) modifier.pressScale(src) else modifier
    if (c.style == StyleMode.LIQUID_GLASS) m = m.liquidGlass(Dimens.CardRadius)
    m = m
        .clip(shape)
        .drawWithCache {
            val fill = Brush.verticalGradient(listOf(c.cardTop, c.cardBottom))
            val gloss = Brush.verticalGradient(
                colors = listOf(
                    c.specular.copy(
                        alpha = when {
                            c.isFrosted -> 0.55f
                            c.isGlass -> 0.16f
                            else -> 0.035f
                        },
                    ),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = size.height * 0.46f,
            )
            val selectedWash = if (selected) c.accent.copy(alpha = 0.08f) else Color.Transparent
            val specularLine = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    c.specular.copy(
                        alpha = when {
                            c.isFrosted -> 0.95f
                            c.isGlass -> 0.62f
                            else -> 0f
                        },
                    ),
                    Color.Transparent,
                ),
            )
            val lineY = 0.7.dp.toPx()
            val lineStroke = 0.9.dp.toPx()
            val showSpecular = c.isGlass
            onDrawBehind {
                drawRect(fill)
                if (selected) drawRect(selectedWash)
                drawRect(gloss)
                if (showSpecular) {
                    drawLine(
                        brush = specularLine,
                        start = Offset(size.width * 0.07f, lineY),
                        end = Offset(size.width * 0.93f, lineY),
                        strokeWidth = lineStroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        .border(
            width = if (c.isGlass) 0.85.dp else 1.dp,
            brush = if (selected) {
                Brush.linearGradient(listOf(c.accent.copy(alpha = 0.95f), c.accent.copy(alpha = 0.35f)))
            } else {
                Brush.linearGradient(listOf(c.cardBorderStrong, c.cardBorder, c.cardBorderSoft))
            },
            shape = shape,
        )
    if (onClick != null) {
        m = m.clickable(interactionSource = src, indication = null, onClick = onClick)
    }
    Column(m.padding(contentPadding), content = content)
}
