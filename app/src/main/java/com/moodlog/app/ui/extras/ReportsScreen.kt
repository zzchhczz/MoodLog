package com.moodlog.app.ui.extras

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.moodlog.app.R
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.data.prefs.SettingsRepository
import com.moodlog.app.data.repo.DiaryRepository
import com.moodlog.app.data.repo.MoodRepository
import com.moodlog.app.domain.*
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.stats.YearPixels
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.dayMonthShort
import com.moodlog.app.util.monthNarrow
import com.moodlog.app.util.weekdayShort
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class ReportsViewModel @Inject constructor(diary: DiaryRepository, moodRepo: MoodRepository, settings: SettingsRepository) : ViewModel() {
    val records: StateFlow<List<DayRecord>> = diary.records.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val moods: StateFlow<List<MoodLevelEntity>> = moodRepo.moods.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val faceStyle: StateFlow<FaceStyle> = settings.settings.map { it.faceStyle }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FaceStyle.FILLED)
    val weekOffset = MutableStateFlow(0)
    val year = MutableStateFlow(LocalDate.now().year)
}

@Composable
fun ReportsScreen(onBack: () -> Unit, vm: ReportsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    var tab by remember { mutableIntStateOf(0) }
    ScreenScaffold(stringResource(R.string.reports_title), onBack) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(c.card).padding(4.dp)) {
            listOf(R.string.reports_week, R.string.reports_year).forEachIndexed { i, res ->
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(50)).background(if (tab == i) c.navPill else Color.Transparent)
                        .clickable { tab = i }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(res), color = if (tab == i) c.navPillContent else c.textSecondary, fontWeight = FontWeight.Bold) }
            }
        }
        if (tab == 0) WeekTab(vm) else YearTab(vm)
    }
}

@Composable
private fun ShareRow(onShare: () -> Unit, onSave: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GlossyButton(stringResource(R.string.reports_share), onShare, Modifier.weight(1f), fontSize = 16.sp)
        GlossyButton(stringResource(R.string.reports_save), onSave, Modifier.weight(1f), fontSize = 16.sp, color = MoodTheme.colors.card, edgeColor = MoodTheme.colors.textSecondary.copy(alpha = 0.4f), contentColor = MoodTheme.colors.textPrimary)
    }
}

@Composable
private fun WeekTab(vm: ReportsViewModel) {
    val c = MoodTheme.colors
    val ctx = LocalContext.current
    val records by vm.records.collectAsStateWithLifecycle()
    val offset by vm.weekOffset.collectAsStateWithLifecycle()
    val style by vm.faceStyle.collectAsStateWithLifecycle()
    val start = Analytics.weekStart(LocalDate.now(), UiPrefs.firstDay).plusWeeks(offset.toLong())
    val r = remember(records, start) { Analytics.weekReport(records, start) }
    val end = start.plusDays(6)
    val rangeText = stringResource(R.string.reports_week_range, dayMonthShort(start), dayMonthShort(end))
    val deltaTxt = r.avg?.let { a -> r.prevAvg?.let { p ->
        val d = a - p
        stringResource(R.string.reports_vs_prev, (if (d >= 0) "+" else "") + ReportImages.fmt1(d))
    } }
    val weekdays = (0..6).map { weekdayShort(DayOfWeek.of((start.dayOfWeek.value - 1 + it) % 7 + 1)) }
    val texts = ReportImages.WeekTexts(
        title = stringResource(R.string.reports_week), range = rangeText, avgLabel = stringResource(R.string.reports_avg),
        avg = r.avg?.let { ReportImages.fmt1(it) } ?: "", delta = deltaTxt, entries = stringResource(R.string.reports_entries, r.count),
        weekdays = weekdays, bestTitle = stringResource(R.string.reports_best_days), bestDays = r.bestDays.map { dayMonthShort(it) },
        actsTitle = stringResource(R.string.reports_top_acts), acts = r.topActivities.map { "${it.first.name} · ${it.second}×" },
        noData = stringResource(R.string.reports_no_data), footer = stringResource(R.string.app_name),
    )
    val saved = stringResource(R.string.reports_saved); val failed = stringResource(R.string.reports_save_failed)
    val shareTitle = stringResource(R.string.reports_share_title)
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) {
            val ok = runCatching { ctx.contentResolver.openOutputStream(uri)!!.use { ReportImages.writePng(ReportImages.weekBitmap(r, texts), it) } }.isSuccess
            Toast.makeText(ctx, if (ok) saved else failed, Toast.LENGTH_SHORT).show()
        }
    }

    GlossyCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.weekOffset.value -= 1 }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = c.textPrimary) }
            Text(rangeText, Modifier.weight(1f), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconButton(onClick = { vm.weekOffset.value += 1 }, enabled = offset < 0) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = if (offset < 0) c.textPrimary else c.textSecondary.copy(alpha = 0.4f)) }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            (0..6).forEach { i ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(weekdays[i], color = c.textSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    val lvl = r.levels[i]; val col = r.colors[i]
                    if (lvl != null && col != null) MoodFace(lvl, Color(col), Modifier.size(36.dp), style)
                    else Box(Modifier.size(36.dp).clip(CircleShape).background(c.textSecondary.copy(alpha = 0.15f)))
                }
            }
        }
    }
    GlossyCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.reports_avg), color = c.textSecondary, fontSize = 14.sp)
        if (r.avg == null) Text(stringResource(R.string.reports_no_data), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        else {
            Text(ReportImages.fmt1(r.avg), color = c.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 48.sp)
            deltaTxt?.let { Text(it, color = c.accent, fontWeight = FontWeight.Bold) }
            Text(stringResource(R.string.reports_entries, r.count), color = c.textSecondary, fontSize = 13.sp)
        }
    }
    if (r.bestDays.isNotEmpty()) GlossyCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.reports_best_days), color = c.textSecondary, fontSize = 14.sp)
        Text(r.bestDays.joinToString(", ") { dayMonthShort(it) }, color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
    if (r.topActivities.isNotEmpty()) GlossyCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.reports_top_acts), color = c.textSecondary, fontSize = 14.sp)
        r.topActivities.forEach { (a, n) ->
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(activityIcon(a.iconKey), null, tint = c.accent, modifier = Modifier.size(24.dp))
                Text(a.name, Modifier.weight(1f).padding(start = 10.dp), color = c.textPrimary)
                Text("$n×", color = c.textSecondary)
            }
        }
    }
    ShareRow(
        onShare = { ReportImages.share(ctx, ReportImages.weekBitmap(r, texts), "moodlog_week_$start", shareTitle) },
        onSave = { saver.launch("moodlog_week_$start.png") },
    )
}

@Composable
private fun YearTab(vm: ReportsViewModel) {
    val c = MoodTheme.colors
    val ctx = LocalContext.current
    val records by vm.records.collectAsStateWithLifecycle()
    val moods by vm.moods.collectAsStateWithLifecycle()
    val year by vm.year.collectAsStateWithLifecycle()
    val yearRecords = remember(records, year) { records.filter { it.date.year == year } }
    val byDay = remember(yearRecords) { yearRecords.associateBy { it.epochDay } }
    val title = stringResource(R.string.reports_year); val footer = stringResource(R.string.app_name)
    val narrow = java.time.Month.entries.map { monthNarrow(it) }
    fun bitmap() = ReportImages.yearBitmap(year, title, footer, narrow) { d -> byDay[d.toEpochDay()]?.color }
    val saved = stringResource(R.string.reports_saved); val failed = stringResource(R.string.reports_save_failed)
    val shareTitle = stringResource(R.string.reports_share_title)
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) {
            val ok = runCatching { ctx.contentResolver.openOutputStream(uri)!!.use { ReportImages.writePng(bitmap(), it) } }.isSuccess
            Toast.makeText(ctx, if (ok) saved else failed, Toast.LENGTH_SHORT).show()
        }
    }
    GlossyCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.year.value -= 1 }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = c.textPrimary) }
            Text(year.toString(), Modifier.weight(1f), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconButton(onClick = { vm.year.value += 1 }, enabled = year < LocalDate.now().year) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = if (year < LocalDate.now().year) c.textPrimary else c.textSecondary.copy(alpha = 0.4f)) }
        }
        YearPixels(year, yearRecords, moods)
    }
    ShareRow(
        onShare = { ReportImages.share(ctx, bitmap(), "moodlog_year_$year", shareTitle) },
        onSave = { saver.launch("moodlog_year_$year.png") },
    )
}
