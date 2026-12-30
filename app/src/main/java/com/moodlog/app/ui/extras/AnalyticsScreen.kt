package com.moodlog.app.ui.extras

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.moodlog.app.R
import com.moodlog.app.data.db.DayMetricEntity
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.data.repo.DiaryRepository
import com.moodlog.app.data.repo.ExtrasRepository
import com.moodlog.app.data.repo.MoodRepository
import com.moodlog.app.domain.*
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.monthTitle
import com.moodlog.app.util.weekdayShort
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@HiltViewModel
class AnalyticsViewModel @Inject constructor(diary: DiaryRepository, moodRepo: MoodRepository, extras: ExtrasRepository) : ViewModel() {
    val records: StateFlow<List<DayRecord>> = diary.records.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val moods: StateFlow<List<MoodLevelEntity>> = moodRepo.moods.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val metrics: StateFlow<List<DayMetricEntity>> = extras.metrics.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val monthA = MutableStateFlow(YearMonth.now().minusMonths(1))
    val monthB = MutableStateFlow(YearMonth.now())
}

private fun levelColor(moods: List<MoodLevelEntity>, v: Double): Color {
    val lvl = Math.round(v).toInt().coerceIn(1, 5)
    return moods.filter { it.level == lvl }.firstOrNull()?.let { Color(it.colorArgb) } ?: Color.Gray
}

@Composable
fun AnalyticsScreen(onBack: () -> Unit, vm: AnalyticsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val records by vm.records.collectAsStateWithLifecycle()
    val moods by vm.moods.collectAsStateWithLifecycle()
    val metrics by vm.metrics.collectAsStateWithLifecycle()
    val a by vm.monthA.collectAsStateWithLifecycle()
    val b by vm.monthB.collectAsStateWithLifecycle()
    val heat = remember(records) { Analytics.heatmap(records) }
    val corr = remember(records) { Analytics.correlations(records) }
    val sa = remember(records, a) { Analytics.monthStat(records, a) }
    val sb = remember(records, b) { Analytics.monthStat(records, b) }
    val today = LocalDate.now().toEpochDay()

    ScreenScaffold(stringResource(R.string.an_title), onBack) {
        // Тепловая карта
        GlossyCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.an_heat), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            if (records.size < 5) Text(stringResource(R.string.an_heat_empty), color = c.textSecondary)
            else {
                Spacer(Modifier.height(8.dp))
                Row {
                    Column(Modifier.padding(end = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        (1..7).forEach { Text(weekdayShort(DayOfWeek.of(it)), color = c.textSecondary, fontSize = 10.sp, modifier = Modifier.height(18.dp)) }
                    }
                    Canvas(Modifier.weight(1f).height(18.dp * 7 + 12.dp)) {
                        val gap = 2.dp.toPx(); val cw = (size.width - gap * 23) / 24f; val ch = 18.dp.toPx()
                        for (d in 0..6) for (h in 0..23) {
                            val v = heat.avg[d][h]
                            val col = if (v == null) c.textSecondary.copy(alpha = 0.12f) else levelColor(moods, v)
                            drawRoundRect(col, Offset(h * (cw + gap), d * (ch + gap)), Size(cw, ch), CornerRadius(3.dp.toPx()))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start = 28.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf(0, 6, 12, 18, 23).forEach { Text("$it", color = c.textSecondary, fontSize = 10.sp) }
                }
            }
        }
        // Сравнение месяцев
        GlossyCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.an_compare), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                listOf(sa to { d: Long -> vm.monthA.value = vm.monthA.value.plusMonths(d) }, sb to { d: Long -> vm.monthB.value = vm.monthB.value.plusMonths(d) }).forEach { (s, shift) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("‹", color = c.accent, fontSize = 24.sp, modifier = Modifier.pressClickable { shift(-1) }.padding(horizontal = 8.dp))
                            Text(monthTitle(s.month), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("›", color = c.accent, fontSize = 24.sp, modifier = Modifier.pressClickable { shift(1) }.padding(horizontal = 8.dp))
                        }
                        Text(s.avg?.let { ReportImages.fmt1(it) } ?: "—", color = c.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp)
                        Text(stringResource(R.string.an_entries) + ": ${s.count}", color = c.textSecondary, fontSize = 13.sp)
                        Text(stringResource(R.string.an_photos) + ": ${s.photos}", color = c.textSecondary, fontSize = 13.sp)
                        s.topActivity?.let { Text(stringResource(R.string.an_top) + ": ${it.first.name}", color = c.textSecondary, fontSize = 13.sp, maxLines = 1) }
                    }
                }
            }
        }
        // Корреляции
        GlossyCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.an_corr), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            val shown = corr.filter { kotlin.math.abs(it.diff) >= 0.1 }
            if (shown.isEmpty()) Text(stringResource(R.string.an_corr_none), color = c.textSecondary)
            (shown.take(4) + shown.takeLast(3).filter { it.diff < 0 }).distinctBy { it.activity.id }.forEach { x ->
                val v = ReportImages.fmt1(kotlin.math.abs(x.diff))
                Text(stringResource(if (x.diff >= 0) R.string.an_corr_up else R.string.an_corr_down, x.activity.name, v), color = if (x.diff >= 0) Color(0xFF85C48A) else c.accent, modifier = Modifier.padding(top = 6.dp), fontSize = 15.sp)
            }
        }
        // Трекеры
        GlossyCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.an_trackers), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            MetricSpecs.all.forEach { spec ->
                val s = Analytics.series(metrics, spec.kind, today - 29, today)
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconCircle(spec.icon, spec.color, 32.dp)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(stringResource(spec.labelRes), color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(if (s.isEmpty()) stringResource(R.string.an_tr_none) else stringResource(R.string.an_tr_avg, MetricSpecs.format(spec, s.map { it.second }.average()) + " " + stringResource(spec.unitRes)), color = c.textSecondary, fontSize = 12.sp)
                    }
                    if (s.size >= 2) Canvas(Modifier.width(90.dp).height(28.dp)) {
                        val lo = s.minOf { it.second }; val hi = s.maxOf { it.second }; val span = (hi - lo).takeIf { it > 0 } ?: 1.0
                        val pts = s.map { Offset(((it.first - (today - 29)) / 29f) * size.width, (size.height - ((it.second - lo) / span).toFloat() * size.height)) }
                        for (i in 1 until pts.size) drawLine(spec.color, pts[i - 1], pts[i], 2.dp.toPx())
                    }
                }
            }
        }
    }
}
