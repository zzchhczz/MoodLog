package com.moodlog.app.ui.mood

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.ui.components.MoodFace
import com.moodlog.app.ui.components.sharedFace
import com.moodlog.app.ui.theme.Dimens
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.dayLabel
import com.moodlog.app.util.formatMinuteOfDay
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun MoodPickScreen(
    onClose: () -> Unit,
    onContinue: (epochDay: Long, moodId: Long, minute: Int) -> Unit,
    onEditMoods: () -> Unit = {},
    vm: MoodPickViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val moods by vm.moods.collectAsStateWithLifecycle()
    val style by vm.faceStyle.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val c = MoodTheme.colors
    var pending by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(pending) {
        val id = pending ?: return@LaunchedEffect
        delay(450) // даём доиграть пружинную анимацию
        val s = vm.state.value
        onContinue(s.epochDay, id, s.minuteOfDay)
        pending = null
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = Dimens.ScreenPadding)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            IconButton(onClose) { Icon(Icons.Filled.Close, stringResource(R.string.cd_close)) }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.mood_title), Modifier.fillMaxWidth(), fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Chip(dayLabel(context, state.epochDay)) {
                val d = LocalDate.ofEpochDay(state.epochDay)
                DatePickerDialog(context, { _, y, m, day -> vm.setDate(LocalDate.of(y, m + 1, day).toEpochDay()) }, d.year, d.monthValue - 1, d.dayOfMonth)
                    .apply { datePicker.maxDate = System.currentTimeMillis() }.show()
            }
            Spacer(Modifier.size(8.dp))
            Chip(formatMinuteOfDay(state.minuteOfDay)) {
                TimePickerDialog(context, { _, h, m -> vm.setTime(h, m) }, state.minuteOfDay / 60, state.minuteOfDay % 60, true).show()
            }
        }
        if (state.hasExisting) {
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.mood_editing_existing), Modifier.fillMaxWidth(), color = c.textSecondary, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth()) {
            moods.forEach { m ->
                MoodChoice(m, style, m.id == state.selectedMoodId, state.selectedMoodId != null, Modifier.weight(1f)) {
                    if (com.moodlog.app.domain.UiPrefs.vibration) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.select(m.id)
                    pending = m.id
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.mood_hint), Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = c.textSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.weight(1.3f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Row(
                Modifier.clip(CircleShape).background(c.card)
                    .clickable(onClick = onEditMoods)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Edit, null, Modifier.size(18.dp), tint = c.textSecondary)
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.mood_edit_moods), fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun Chip(text: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(MoodTheme.colors.card).clickable(onClick = onClick).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontWeight = FontWeight.Medium)
        Icon(Icons.Filled.ArrowDropDown, null)
    }
}

/** Пружинное увеличение выбранной мордашки, остальные притухают. */
@Composable
private fun MoodChoice(mood: MoodLevelEntity, style: FaceStyle, selected: Boolean, anySelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1.3f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "scale")
    val dim by animateFloatAsState(if (anySelected && !selected) 0.35f else 1f, label = "dim")
    val color = Color(mood.colorArgb)
    Column(
        modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .graphicsLayer { alpha = dim },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(Dimens.FaceLarge).graphicsLayer { scaleX = scale; scaleY = scale }.then(
            if (style == FaceStyle.OUTLINE) Modifier else Modifier.shadow(6.dp, CircleShape, ambientColor = color, spotColor = color)
        )) { MoodFace(mood.level, color, Modifier.fillMaxSize().sharedFace("face-${mood.id}"), style) }
        Spacer(Modifier.height(14.dp))
        Text(mood.name, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
