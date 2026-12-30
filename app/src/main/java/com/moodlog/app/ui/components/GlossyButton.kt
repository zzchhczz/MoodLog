package com.moodlog.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodlog.app.ui.theme.Dimens
import com.moodlog.app.ui.theme.MoodLogPalette
import com.moodlog.app.ui.theme.darken
import com.moodlog.app.ui.theme.lighten

/** Объёмная кнопка: нижняя грань, при нажатии верхняя часть «утапливается». Ширину задаёт modifier. */
@Composable
fun GlossyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = Dimens.ButtonHeight,
    color: Color = MoodLogPalette.Yellow,
    edgeColor: Color = MoodLogPalette.YellowEdge,
    contentColor: Color = MoodLogPalette.OnYellow,
    fontSize: TextUnit = 18.sp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val edge = Dimens.ButtonEdge
    val shift by animateDpAsState(if (pressed && enabled) edge else 0.dp, spring(stiffness = Spring.StiffnessMedium), label = "press")
    val shape = RoundedCornerShape(height / 2)
    Box(
        modifier
            .height(height + edge)
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
    ) {
        Box(Modifier.fillMaxWidth().height(height).align(Alignment.BottomCenter).clip(shape).background(edgeColor))
        Box(
            Modifier.fillMaxWidth().height(height).offset(y = shift).clip(shape)
                .background(Brush.verticalGradient(listOf(color.lighten(0.35f), color, color.darken(0.04f)))),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = contentColor, fontSize = fontSize, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
