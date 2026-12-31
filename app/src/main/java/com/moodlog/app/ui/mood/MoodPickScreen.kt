package com.moodlog.app.ui.mood

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.ui.components.MoodFace
import com.moodlog.app.ui.components.pressClickable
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
        delay(450) // даём доиграть пружинной анимации
        val s = vm.state.value
        onContinue(s.epochDay, id, s.minuteOfDay)
        pending = null
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = Dimens.ScreenPadding),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(c.surface)
                    .border(0.85.dp, c.cardBorderStrong, CircleShape)
                    .pressClickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, stringResource(R.string.cd_close), tint = c.textPrimary, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.mood_title),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.headlineLarge,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DateTimeChip(
                icon = Icons.Rounded.CalendarMonth,
                text = dayLabel(context, state.epochDay),
            ) {
                val d = LocalDate.ofEpochDay(state.epochDay)
                DatePickerDialog(
                    context,
                    { _, y, m, day -> vm.setDate(LocalDate.of(y, m + 1, day).toEpochDay()) },
                    d.year, d.monthValue - 1, d.dayOfMonth,
                ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
            }
            Spacer(Modifier.size(8.dp))
            DateTimeChip(
                icon = Icons.Rounded.Schedule,
                text = formatMinuteOfDay(state.minuteOfDay),
            ) {
                TimePickerDialog(
                    context,
                    { _, h, m -> vm.setTime(h, m) },
                    state.minuteOfDay / 60, state.minuteOfDay % 60, true,
                ).show()
            }
        }
        if (state.hasExisting) {
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.mood_editing_existing),
                modifier = Modifier.fillMaxWidth(),
                color = c.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            moods.forEach { m ->
                MoodChoice(
                    mood = m,
                    style = style,
                    selected = m.id == state.selectedMoodId,
                    anySelected = state.selectedMoodId != null,
                    modifier = Modifier.weight(1f),
                ) {
                    if (com.moodlog.app.domain.UiPrefs.vibration) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.select(m.id)
                    pending = m.id
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.mood_hint),
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.surface)
                    .border(0.8.dp, c.cardBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                color = c.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.weight(1.25f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Column(
                Modifier
                    .widthIn(max = 118.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .pressClickable(onClick = onEditMoods)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(c.accent.copy(alpha = 0.14f))
                        .border(1.dp, c.accent.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Edit, null, tint = c.accent, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.mood_edit_moods),
                    color = c.accent,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun DateTimeChip(icon: ImageVector, text: String, onClick: () -> Unit) {
    val c = MoodTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(c.surface)
            .border(0.8.dp, c.cardBorder, RoundedCornerShape(50))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(start = 12.dp, end = 7.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = c.accent, modifier = Modifier.size(17.dp))
        Spacer(Modifier.size(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = c.accent, maxLines = 1)
        Icon(Icons.Rounded.ExpandMore, null, tint = c.accent, modifier = Modifier.size(19.dp))
    }
}

/** Пружинное увеличение выбранной мордашки, остальные притухают. Лицо рисуется 1:1 как в референсе. */
@Composable
private fun MoodChoice(
    mood: MoodLevelEntity,
    style: FaceStyle,
    selected: Boolean,
    anySelected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(if (selected) 1.24f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "scale")
    val dim by animateFloatAsState(if (anySelected && !selected) 0.35f else 1f, label = "dim")
    val color = Color(mood.colorArgb)
    Column(
        modifier
            .graphicsLayer { alpha = dim }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(56.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale },
        ) {
            MoodFace(mood.level, color, Modifier.fillMaxSize().sharedFace("face-${mood.id}"), style)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            mood.name,
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
