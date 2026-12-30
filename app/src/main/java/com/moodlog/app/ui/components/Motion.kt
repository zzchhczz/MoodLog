package com.moodlog.app.ui.components

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.composed
import androidx.compose.foundation.interaction.InteractionSource
import com.moodlog.app.domain.UiPrefs
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Только масштаб «утапливания» по состоянию нажатия [src] (ставится ПЕРВЫМ в цепочке, чтобы масштабировался и фон). */
fun Modifier.pressScale(src: InteractionSource): Modifier = composed {
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed && UiPrefs.animations) 0.96f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "press",
    )
    this.graphicsLayer { scaleX = s; scaleY = s }
}

/** «Утапливание»: при нажатии элемент пружинно уменьшается. Отключается настройкой «Анимации». */
fun Modifier.pressClickable(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed && UiPrefs.animations) 0.96f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "press",
    )
    this.graphicsLayer { scaleX = s; scaleY = s }.clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

// ---------- Shared element мордашки ----------

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalAnimScope = compositionLocalOf<AnimatedContentScope?> { null }

/** Общий элемент между экранами (напр. мордашка выбора настроения → шапка «занятий»). Без scope’ов или при выключенных анимациях — обычный Modifier. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedFace(key: String): Modifier {
    val shared = LocalSharedScope.current
    val anim = LocalAnimScope.current
    if (shared == null || anim == null || !UiPrefs.animations) return this
    return with(shared) { this@sharedFace.sharedElement(rememberSharedContentState(key = key), animatedVisibilityScope = anim) }
}

// ---------- Конфетти ----------

/** Глобальное состояние праздника: показывается поверх навигации (MoodLogNavHost). */
object Celebration {
    var token by mutableIntStateOf(0)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    fun fire(msg: String? = null) { message = msg; if (UiPrefs.animations) token++ }
    fun clearMessage() { message = null }
}

private class Piece(val x0: Float, val vx: Float, val vy: Float, val size: Float, val color: Color, val rot0: Float, val vr: Float, val round: Boolean)

/** Конфетти на Canvas: один Animatable-прогресс, частицы считаются аналитически (60 fps без аллокаций в кадре). */
@Composable
fun ConfettiOverlay() {
    val token = Celebration.token
    if (token == 0 || !UiPrefs.animations) return
    val progress = remember(token) { Animatable(0f) }
    val pieces = remember(token) {
        val colors = listOf(Color(0xFFFF5A5F), Color(0xFFFFDF6B), Color(0xFF85C48A), Color(0xFF4FC3F7), Color(0xFFBA68C8), Color(0xFFFFA726))
        List(90) {
            val a = Random.nextFloat() * (PI.toFloat() * 0.9f) + PI.toFloat() * 0.05f // веер вверх
            val sp = 700f + Random.nextFloat() * 900f
            Piece(Random.nextFloat(), cos(a) * sp * (if (Random.nextBoolean()) 1f else -1f) * 0.6f, -sin(a) * sp,
                8f + Random.nextFloat() * 10f, colors.random(), Random.nextFloat() * 360f, (Random.nextFloat() - 0.5f) * 720f, Random.nextBoolean())
        }
    }
    LaunchedEffect(token) { progress.animateTo(1f, androidx.compose.animation.core.tween(2200, easing = androidx.compose.animation.core.LinearEasing)) }
    if (progress.value >= 1f) return
    Canvas(Modifier.fillMaxSize()) {
        val t = progress.value * 2.2f // секунды
        val g = 1400f
        val fade = if (progress.value > 0.75f) (1f - progress.value) / 0.25f else 1f
        for (p in pieces) {
            val x = size.width * (0.15f + 0.7f * p.x0) + p.vx * t
            val y = size.height * 0.62f + p.vy * t + 0.5f * g * t * t
            if (y > size.height + 40f) continue
            rotate(p.rot0 + p.vr * t, pivot = Offset(x, y)) {
                val c = p.color.copy(alpha = fade)
                if (p.round) drawCircle(c, p.size / 2f, Offset(x, y))
                else drawRect(c, Offset(x - p.size / 2f, y - p.size / 4f), Size(p.size, p.size / 2f))
            }
        }
    }
}
