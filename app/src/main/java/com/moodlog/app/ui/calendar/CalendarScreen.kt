package com.moodlog.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.domain.CalendarFilter
import com.moodlog.app.domain.DayRecord
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.domain.matches
import com.moodlog.app.ui.components.GlossyCard
import com.moodlog.app.ui.components.GlossyDot
import com.moodlog.app.ui.components.MonthHeader
import com.moodlog.app.ui.components.MonthPickerDialog
import com.moodlog.app.ui.components.MoodFace
import com.moodlog.app.ui.theme.Dimens
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.weekdayShort
import java.time.DayOfWeek
import com.moodlog.app.domain.UiPrefs
import com.moodlog.app.domain.MetricKind
import java.time.LocalDate
import java.time.YearMonth

/** Название и счётчик «× за месяц» для выбранного фильтра (используется и на экране «Выбрать элемент»). */
fun filterCount(filter: CalendarFilter, monthRecords: List<DayRecord>, metricCount: (String) -> Int = { 0 }): Int = when (filter) {
    CalendarFilter.Emoji, CalendarFilter.DayMood, CalendarFilter.Average -> monthRecords.size
    CalendarFilter.Photo -> monthRecords.count { it.photoUris.isNotEmpty() }
    is CalendarFilter.Mood -> monthRecords.count { filter.matches(it) }
    is CalendarFilter.Activity -> monthRecords.count { r -> r.activities.any { it.id == filter.id } }
    is CalendarFilter.Metric -> metricCount(filter.kind)
}

@Composable
fun CalendarScreen(onPickItem: () -> Unit, onDay: (Long) -> Unit, vm: CalendarViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val month by vm.month.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val records by vm.records.collectAsStateWithLifecycle()
    val moods by vm.moods.collectAsStateWithLifecycle()
    val activities by vm.activities.collectAsStateWithLifecycle()
    val style by vm.faceStyle.collectAsStateWithLifecycle()
    val metrics by vm.metrics.collectAsStateWithLifecycle()
    val metricByKind = remember(metrics) { metrics.filter { it.kind in MetricKind.numeric }.groupBy { it.kind }.mapValues { (_, l) -> l.associate { it.epochDay to it.value } } }
    var showPicker by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val byDay = remember(records) { records.associateBy { it.epochDay } }
    val monthRecords = remember(records, month) { records.filter { YearMonth.from(it.date) == month } }
    val label = when (val f = filter) {
        CalendarFilter.Emoji -> stringResource(R.string.item_emoji)
        CalendarFilter.DayMood -> stringResource(R.string.item_day_mood)
        CalendarFilter.Average -> stringResource(R.string.item_avg_mood)
        CalendarFilter.Photo -> stringResource(R.string.item_photo)
        is CalendarFilter.Mood -> moods.firstOrNull { it.id == f.moodId }?.name ?: ""
        is CalendarFilter.Activity -> activities.firstOrNull { it.id == f.id }?.name ?: ""
        is CalendarFilter.Metric -> com.moodlog.app.ui.extras.MetricSpecs.byKind(f.kind)?.let { stringResource(it.labelRes) } ?: ""
    }

    Column(Modifier.statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.ScreenPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Spacer(Modifier.height(8.dp))
        // Карточка-фильтр: «эмодзи 0× ▾» + «добавить +»
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(onClick = onPickItem).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$label ${filterCount(filter, monthRecords) { k -> metricByKind[k]?.keys?.count { d -> YearMonth.from(LocalDate.ofEpochDay(d)) == month } ?: 0 }}×", color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                    Icon(Icons.Filled.ArrowDropDown, null, tint = c.textSecondary)
                }
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(c.navPill).clickable { onDay(today.toEpochDay()) }.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.calendar_add), color = c.navPillContent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 4.dp))
                    Icon(Icons.Filled.Add, null, tint = c.navPillContent, modifier = Modifier.size(18.dp))
                }
            }
        }
        // Сетка месяца
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
            MonthHeader(month, { vm.shiftMonth(-1) }, { vm.shiftMonth(1) }, { showPicker = true })
            Row(Modifier.fillMaxWidth()) {
                (0..6).map { DayOfWeek.of((UiPrefs.firstDay - 1 + it) % 7 + 1) }.forEach { d ->
                    Text(weekdayShort(d), Modifier.weight(1f), color = c.textSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(6.dp))
            val first = month.atDay(1)
            val lead = (first.dayOfWeek.value - UiPrefs.firstDay + 7) % 7
            val gridStart = first.minusDays(lead.toLong())
            val weeks = (lead + month.lengthOfMonth() + 6) / 7
            val avgColors = moods.associate { it.level to Color(it.colorArgb) }
            repeat(weeks) { w ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    repeat(7) { d ->
                        val date = gridStart.plusDays((w * 7 + d).toLong())
                        DayCell(
                            date, today, YearMonth.from(date) == month, byDay[date.toEpochDay()], filter, byDay, avgColors, style, (filter as? CalendarFilter.Metric)?.let { metricByKind[it.kind]?.get(date.toEpochDay()) },
                            Modifier.weight(1f), onClick = { if (!date.isAfter(today)) onDay(date.toEpochDay()) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        MoodGaugeCard(monthRecords, moods, style, onMood = vm::selectMood)
        Spacer(Modifier.height(16.dp))
    }
    if (showPicker) MonthPickerDialog(month, { showPicker = false }) { vm.setMonth(it); showPicker = false }
}

@Composable
private fun DayCell(
    date: LocalDate, today: LocalDate, inMonth: Boolean, rec: DayRecord?, filter: CalendarFilter,
    byDay: Map<Long, DayRecord>, levelColors: Map<Int, Color>, style: FaceStyle, metricValue: Double?, modifier: Modifier, onClick: () -> Unit,
) {
    val c = MoodTheme.colors
    val isToday = date == today
    val future = date.isAfter(today)
    Column(modifier.alpha(if (inMonth) 1f else 0.4f).clickable(enabled = !future, onClick = onClick).padding(2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth(0.82f).aspectRatio(1f), contentAlignment = Alignment.Center) {
            val shown: Boolean = when (filter) {
                is CalendarFilter.Metric -> metricValue != null
                CalendarFilter.Emoji -> rec != null
                CalendarFilter.DayMood -> rec != null
                CalendarFilter.Average -> rec != null
                CalendarFilter.Photo -> rec != null && rec.photoUris.isNotEmpty()
                is CalendarFilter.Mood -> rec != null && filter.matches(rec)
                is CalendarFilter.Activity -> rec != null && rec.activities.any { it.id == filter.id }
            }
            if (filter is CalendarFilter.Metric && metricValue != null) {
                val spec = com.moodlog.app.ui.extras.MetricSpecs.byKind(filter.kind)
                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape).background(spec?.color ?: c.accent), contentAlignment = Alignment.Center) {
                    Text(spec?.let { com.moodlog.app.ui.extras.MetricSpecs.format(it, metricValue) } ?: "", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            } else if (shown && rec != null) {
                when (filter) {
                    CalendarFilter.DayMood -> GlossyDot(Color(rec.color), Modifier.fillMaxWidth().aspectRatio(1f))
                    CalendarFilter.Average -> {
                        val from = rec.epochDay - 6
                        val last7 = (from..rec.epochDay).mapNotNull { byDay[it]?.level }
                        val lvl = Math.round(last7.average()).toInt().coerceIn(1, 5)
                        GlossyDot(levelColors[lvl] ?: Color(rec.color), Modifier.fillMaxWidth().aspectRatio(1f))
                    }
                    CalendarFilter.Photo -> Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape).background(c.accent), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.PhotoCamera, null, tint = Color.White, modifier = Modifier.fillMaxWidth(0.5f).aspectRatio(1f))
                    }
                    else -> MoodFace(rec.level, Color(rec.color), Modifier.fillMaxWidth().aspectRatio(1f), style)
                }
            } else {
                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape).background(c.textSecondary.copy(alpha = if (future) 0.08f else 0.2f)), contentAlignment = Alignment.Center) {
                    if (!future) Icon(Icons.Filled.Add, null, tint = c.textSecondary, modifier = Modifier.fillMaxWidth(0.45f).aspectRatio(1f))
                }
            }
            if (isToday) Box(Modifier.fillMaxWidth().aspectRatio(1f).border(2.dp, c.accent, CircleShape))
        }
        Text(
            date.dayOfMonth.toString(), fontSize = 12.sp,
            color = if (isToday) c.accent else c.textSecondary,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
        )
    }
}
