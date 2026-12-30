package com.moodlog.app.ui.extras

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moodlog.app.R
import com.moodlog.app.data.repo.ExtrasRepository
import com.moodlog.app.domain.UiPrefs
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.formatDuration
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BreathingViewModel @Inject constructor(private val repo: ExtrasRepository) : ViewModel() {
    fun log(seconds: Int) { if (seconds >= 30) viewModelScope.launch { repo.logBreathing(seconds / 60.0) } }
}

private enum class Phase(val labelRes: Int) { INHALE(R.string.breath_inhale), HOLD(R.string.breath_hold), EXHALE(R.string.breath_exhale) }
private data class Step(val phase: Phase, val seconds: Int)
private enum class Technique(val titleRes: Int, val descRes: Int, val steps: List<Step>) {
    FOUR_SEVEN_EIGHT(R.string.breath_478, R.string.breath_478_desc, listOf(Step(Phase.INHALE, 4), Step(Phase.HOLD, 7), Step(Phase.EXHALE, 8))),
    BOX(R.string.breath_box, R.string.breath_box_desc, listOf(Step(Phase.INHALE, 4), Step(Phase.HOLD, 4), Step(Phase.EXHALE, 4), Step(Phase.HOLD, 4))),
}

@Composable
fun BreathingScreen(onBack: () -> Unit, vm: BreathingViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val haptic = LocalHapticFeedback.current
    var technique by remember { mutableStateOf(Technique.FOUR_SEVEN_EIGHT) }
    var minutes by remember { mutableIntStateOf(3) }
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf<Phase?>(null) }
    var phaseLeft by remember { mutableIntStateOf(0) }
    var elapsed by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf(false) }
    val scale = remember { Animatable(0.4f) }
    val total = minutes * 60

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        done = false; elapsed = 0
        var finishedNaturally = false
        try {
            outer@ while (true) {
                for (st in technique.steps) {
                    phase = st.phase
                    if (UiPrefs.vibration) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val target = when (st.phase) { Phase.INHALE -> 1f; Phase.EXHALE -> 0.4f; Phase.HOLD -> scale.value }
                    launch {
                        if (UiPrefs.animations) scale.animateTo(target, tween(st.seconds * 1000, easing = if (st.phase == Phase.HOLD) LinearEasing else FastOutSlowInEasing))
                        else scale.snapTo(target)
                    }
                    for (s in st.seconds downTo 1) { phaseLeft = s; delay(1000); elapsed++ }
                }
                if (elapsed >= total) { finishedNaturally = true; break@outer }
            }
        } finally {
            val e = elapsed
            running = false; phase = null
            if (finishedNaturally) { done = true; vm.log(e) } else vm.log(e) // досрочная остановка: пишем, если ≥ 30 с
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { scale.snapTo(0.4f) }
        }
    }

    ScreenScaffold(stringResource(R.string.breath_title), onBack) {
        Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
            val accent = c.accent
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f * 0.92f
                drawCircle(accent.copy(alpha = 0.15f), r, Offset(size.width / 2, size.height / 2), style = Stroke(3.dp.toPx()))
                val cr = r * scale.value
                drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.95f), accent.copy(alpha = 0.35f)), center = center, radius = cr), cr, center)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    phase?.let { stringResource(it.labelRes) } ?: if (done) stringResource(R.string.breath_done) else stringResource(R.string.breath_ready),
                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 56.dp),
                )
                if (running) Text("$phaseLeft", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        if (running) Text(stringResource(R.string.breath_left, formatDuration((total - elapsed).coerceAtLeast(0))), color = c.textSecondary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Technique.entries.forEach { t ->
            GlossyCard(Modifier.fillMaxWidth(), selected = technique == t, onClick = { if (!running) technique = t }) {
                Text(stringResource(t.titleRes), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(stringResource(t.descRes), color = c.textSecondary, fontSize = 13.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 3, 5, 10).forEach { m ->
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(50)).background(if (minutes == m) c.navPill else c.card).clickable(enabled = !running) { minutes = m }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.breath_minutes, m), color = if (minutes == m) c.navPillContent else c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
            }
        }
        GlossyButton(stringResource(if (running) R.string.breath_stop else R.string.breath_start), onClick = { running = !running }, modifier = Modifier.fillMaxWidth())
        Text(stringResource(R.string.breath_hint), color = c.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 8.dp))
    }
}
