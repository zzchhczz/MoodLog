package com.moodlog.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember

/** Прогресс появления графика 0..1; перезапускается при смене key. */
@Composable
fun rememberReveal(key: Any?, millis: Int = 900): Float {
    val a = remember { Animatable(0f) }
    val animate = com.moodlog.app.domain.UiPrefs.animations
    LaunchedEffect(key, animate) {
        if (!animate) { a.snapTo(1f); return@LaunchedEffect }
        a.snapTo(0f)
        a.animateTo(1f, tween(millis, easing = FastOutSlowInEasing))
    }
    return a.value
}
