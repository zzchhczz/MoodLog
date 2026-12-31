package com.moodlog.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodlog.app.ui.theme.Dimens
import com.moodlog.app.ui.theme.MoodTheme

/**
 * GlassAlarm-style pill button: accent gradient fill with a soft top gloss and hairline rim.
 * Pass a custom [color] (not [Color.Unspecified]) to get a secondary, neutral pill.
 */
@Composable
fun GlossyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = Dimens.ButtonHeight,
    color: Color = Color.Unspecified,
    edgeColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    fontSize: TextUnit = 18.sp,
) {
    val c = MoodTheme.colors
    val isPrimary = color == Color.Unspecified
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(height / 2)
    val fill = if (isPrimary) {
        Brush.horizontalGradient(listOf(c.accent, c.accentSecondary))
    } else {
        Brush.horizontalGradient(listOf(color, color))
    }
    val textColor = when {
        contentColor != Color.Unspecified -> contentColor
        isPrimary -> c.onAccent
        else -> c.textPrimary
    }
    Box(
        modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .pressScale(interaction)
            .clip(shape)
            .drawWithCache {
                val gloss = Brush.verticalGradient(
                    colors = listOf(
                        c.specular.copy(alpha = if (c.isGlass) 0.30f else 0.12f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = size.height * 0.6f,
                )
                onDrawBehind {
                    drawRect(fill)
                    drawRect(gloss)
                }
            }
            .border(
                width = 0.8.dp,
                color = when {
                    isPrimary && c.isGlass -> c.specular.copy(alpha = 0.40f)
                    !isPrimary -> c.cardBorderStrong
                    else -> Color.Transparent
                },
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
