package com.moodlog.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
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
import com.moodlog.app.domain.StatsCalc
import com.moodlog.app.ui.components.GlossyCard
import com.moodlog.app.ui.components.MoodFace
import com.moodlog.app.ui.components.activityIcon
import com.moodlog.app.ui.components.rememberReveal
import com.moodlog.app.ui.theme.Dimens
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.monthTitle
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun StatsScreen(vm: StatsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val year by vm.year.collectAsStateWithLifecycle()
    val range by vm.range.collectAsStateWithLifecycle()
    val all by vm.records.collectAsStateWithLifecycle()
    val moods by vm.moods.collectAsStateWithLifecycle()
    val style by vm.faceStyle.collectAsStateWithLifecycle()
    val yearRecords = remember(all, year) { all.filter { it.date.year == year } }
    val today = LocalDate.now().toEpochDay()
    val insights = remember(all) { StatsCalc.insights(all, today) }

    Column(
        Modifier.statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Выбор года (для блоков а, в, г, д)
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.nav_stats), Modifier.weight(1f).padding(start = 6.dp), color = c.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = { vm.shiftYear(-1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.cd_prev_month), tint = c.textPrimary) }
            Text(year.toString(), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            IconButton(onClick = { vm.shiftYear(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.cd_next_month), tint = c.textPrimary) }
        }

        // (а) Год в пикселях
        StatCard(R.string.stats_year_pixels) { YearPixels(year, yearRecords, moods) }

        // (б) Линейный график
        StatCard(R.string.stats_line_title) {
            val names = listOf(
                LineRange.WEEK to R.string.range_week, LineRange.MONTH to R.string.range_month, LineRange.QUARTER to R.string.range_3m,
                LineRange.YEAR to R.string.range_year, LineRange.ALL to R.string.range_all,
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                names.forEach { (r, res) ->
                    val sel = r == range
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(if (sel) c.navPill else c.textSecondary.copy(alpha = 0.12f))
                            .clickable { vm.range.value = r }.padding(horizontal = 14.dp, vertical = 7.dp),
                    ) { Text(stringResource(res), color = if (sel) c.navPillContent else c.textSecondary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
                }
            }
            Spacer(Modifier.height(12.dp))
            MoodLineChart(all, range.days, moods, style)
        }

        // (в) Средние эмоции за год
        StatCard(R.string.stats_avg_year) {
            val avg = StatsCalc.average(yearRecords)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.stats_overall_score), Modifier.weight(1f), color = c.textSecondary)
                val lvl = avg?.roundToInt()?.coerceIn(1, 5)
                if (lvl != null) MoodFace(lvl, moods.colorOf(lvl), Modifier.size(28.dp), style, glossy = false)
                Text(avg?.let { String.format(Locale.ROOT, " %.1f", it) } ?: " –", color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Spacer(Modifier.height(10.dp))
            MonthlyBars(year, yearRecords, moods)
        }

        // (г) Распределение настроений
        StatCard(R.string.stats_distribution) {
            val counts = moods.map { it to yearRecords.count { r -> r.level == it.level } }
            val total = counts.sumOf { it.second }
            Row(verticalAlignment = Alignment.CenterVertically) {
                DistributionDonut(counts)
                Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    counts.forEach { (m, n) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MoodFace(m.level, Color(m.colorArgb), Modifier.size(24.dp), style, glossy = false)
                            Text(m.name, Modifier.weight(1f).padding(start = 8.dp), color = c.textPrimary, fontSize = 14.sp)
                            val pct = if (total == 0) 0 else (n * 100f / total).roundToInt()
                            Text("$n · $pct%", color = c.textSecondary, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // (д) Самые частые настроения и занятия
        StatCard(R.string.stats_top) {
            val topMoods = moods.map { it to yearRecords.count { r -> r.level == it.level } }.filter { it.second > 0 }.sortedByDescending { it.second }.take(3)
            val topActs = yearRecords.flatMap { it.activities }.groupBy { it.id }.map { (_, l) -> l.first() to l.size }.sortedByDescending { it.second }.take(5)
            if (topMoods.isEmpty()) Text(stringResource(R.string.stats_not_enough), color = c.textSecondary)
            else {
                Text(stringResource(R.string.stats_top_moods), color = c.textSecondary, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    topMoods.forEach { (m, n) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            MoodFace(m.level, Color(m.colorArgb), Modifier.size(48.dp), style)
                            Text("$n×", color = c.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (topActs.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.stats_top_activities), color = c.textSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    val max = topActs.first().second
                    val reveal = rememberReveal(topActs.map { it.second })
                    topActs.forEach { (a, n) ->
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(activityIcon(a.iconKey), null, tint = c.accent, modifier = Modifier.size(24.dp))
                            Text(a.name, Modifier.width(110.dp).padding(start = 8.dp), color = c.textPrimary, fontSize = 14.sp, maxLines = 1)
                            Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(50)).background(c.textSecondary.copy(alpha = 0.15f))) {
                                Box(Modifier.fillMaxWidth(n.toFloat() / max * reveal).height(10.dp).clip(RoundedCornerShape(50)).background(c.accent))
                            }
                            Text("$n×", Modifier.padding(start = 8.dp), color = c.textSecondary, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // (е) Умные выводы (без ИИ — простая арифметика по записям, за всё время)
        StatCard(R.string.stats_insights) {
            val dowDative = stringArrayResource(R.array.weekdays_dative)
            val lines = buildList<Pair<ImageVector, String>> {
                insights.weekdayLow?.let { add(Icons.Filled.SentimentDissatisfied to stringResource(R.string.insight_weekday_low, dowDative[it.day.value - 1])) }
                insights.weekdayHigh?.let { add(Icons.Filled.SentimentSatisfied to stringResource(R.string.insight_weekday_high, dowDative[it.day.value - 1])) }
                if (insights.good.isNotEmpty()) add(Icons.Filled.ThumbUp to stringResource(R.string.insight_good_acts, insights.good.joinToString(", ") { it.activity.name }))
                if (insights.bad.isNotEmpty()) add(Icons.Filled.ThumbDown to stringResource(R.string.insight_bad_acts, insights.bad.joinToString(", ") { it.activity.name }))
                insights.bestMonth?.let { add(Icons.Filled.EmojiEvents to stringResource(R.string.insight_best_month, monthTitle(it.month), String.format(Locale.ROOT, "%.1f", it.avg))) }
                insights.worstMonth?.let { add(Icons.Filled.CalendarMonth to stringResource(R.string.insight_worst_month, monthTitle(it.month), String.format(Locale.ROOT, "%.1f", it.avg))) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StreakBox(stringResource(R.string.insight_streak_current), insights.currentStreak)
                StreakBox(stringResource(R.string.insight_streak_best), insights.bestStreak)
            }
            Spacer(Modifier.height(12.dp))
            if (!insights.enough) Text(stringResource(R.string.insights_need_more), color = c.textSecondary)
            else if (lines.isEmpty()) Text(stringResource(R.string.insights_nothing), color = c.textSecondary)
            else lines.forEach { (icon, text) ->
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                    Icon(icon, null, tint = c.accent, modifier = Modifier.size(22.dp))
                    Text(text, Modifier.padding(start = 12.dp), color = c.textPrimary, fontSize = 15.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun List<MoodLevelEntity>.colorOf(level: Int): Color = firstOrNull { it.level == level }?.let { Color(it.colorArgb) } ?: Color.Gray

@Composable
private fun StatCard(titleRes: Int, content: @Composable () -> Unit) {
    GlossyCard(Modifier.fillMaxWidth()) {
        Text(stringResource(titleRes), color = MoodTheme.colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun StreakBox(label: String, days: Int) {
    val c = MoodTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocalFireDepartment, null, tint = c.accent, modifier = Modifier.size(26.dp))
            Text(" $days", color = c.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, color = c.textSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}
