package com.moodlog.app.ui.lock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.offset
import com.moodlog.app.domain.UiPrefs
import com.moodlog.app.ui.components.liquidGlass
import com.moodlog.app.ui.theme.MoodTheme
import kotlin.math.roundToInt

const val PIN_LENGTH = 4

/** Цифровая клавиатура из «жидкого стекла» (преломление фона), точки с пружинной анимацией, тряска при ошибке. onComplete вызывается при вводе PIN_LENGTH цифр. */
@Composable
fun PinPad(
    title: String,
    error: String? = null,
    onComplete: (String) -> Unit,
    onBiometric: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = MoodTheme.colors
    val haptic = LocalHapticFeedback.current
    val fg = if (c.isDark) Color.White else c.textPrimary
    var pin by remember(title, error) { mutableStateOf("") }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(error) {
        if (error != null && UiPrefs.animations) {
            if (UiPrefs.vibration) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            for (t in listOf(-14f, 14f, -10f, 10f, -5f, 0f)) shake.animateTo(t, tween(55))
        }
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = fg.copy(alpha = 0.92f))
        Spacer(Modifier.height(24.dp))
        Row(Modifier.offset { IntOffset(shake.value.dp.roundToPx(), 0) }, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            repeat(PIN_LENGTH) { i ->
                val filled = i < pin.length
                val scale by animateFloatAsState(if (filled) 1f else 0.62f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "dot")
                Box(
                    Modifier.size(16.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape)
                        .background(if (filled) (if (error != null) c.accent else fg) else fg.copy(alpha = 0.3f)),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(error ?: " ", color = c.accent, fontSize = 14.sp)
        Spacer(Modifier.height(14.dp))
        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("bio", "0", "del"))
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.padding(vertical = 9.dp)) {
                row.forEach { k ->
                    val hidden = k == "bio" && onBiometric == null
                    GlassKey(hidden = hidden, plain = k == "del" || k == "bio", fg = fg, onClick = {
                        if (UiPrefs.vibration) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        when (k) {
                            "del" -> pin = pin.dropLast(1)
                            "bio" -> onBiometric?.invoke()
                            else -> if (pin.length < PIN_LENGTH) {
                                pin += k
                                if (pin.length == PIN_LENGTH) { val p = pin; pin = ""; onComplete(p) }
                            }
                        }
                    }) { Label(k, onBiometric != null, fg) }
                }
            }
        }
    }
}

@Composable
private fun Label(k: String, bio: Boolean, fg: Color) {
    when (k) {
        "del" -> Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = fg)
        "bio" -> if (bio) Icon(Icons.Filled.Fingerprint, null, tint = fg, modifier = Modifier.size(30.dp))
        else -> Text(k, fontSize = 30.sp, color = fg, fontWeight = FontWeight.Medium)
    }
}

/** Кнопка-«стекло»: преломление фона, ободок с бликом, при нажатии пружинно уменьшается и подсвечивается. */
@Composable
private fun GlassKey(hidden: Boolean, plain: Boolean, fg: Color, onClick: () -> Unit, content: @Composable () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && UiPrefs.animations) 0.88f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "key")
    val glow by animateFloatAsState(if (pressed) 0.30f else 0f, tween(120), label = "glow")
    val rim = Brush.linearGradient(listOf(fg.copy(alpha = 0.7f), fg.copy(alpha = 0.05f), fg.copy(alpha = 0.35f)))
    Box(
        Modifier.size(76.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (hidden || plain) Modifier else Modifier.clip(CircleShape).liquidGlass(100.dp).background(fg.copy(alpha = 0.10f)).border(1.2.dp, rim, CircleShape))
            .then(if (hidden) Modifier else Modifier.clip(CircleShape).background(fg.copy(alpha = glow)).clickable(interactionSource = src, indication = null, onClick = onClick)),
        contentAlignment = Alignment.Center,
    ) { if (!hidden) content() }
}
