package com.moodlog.app.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodlog.app.R
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.domain.DayRecord
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.domain.StatsCalc
import com.moodlog.app.ui.components.MoodFace
import com.moodlog.app.ui.components.rememberReveal
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.dayMonthShort
import com.moodlog.app.util.monthNarrow
import java.time.LocalDate
import java.time.Month
import kotlin.math.roundToInt

private fun levelColor(moods: List<MoodLevelEntity>, level: Int): Color =
    moods.firstOrNull { it.level == level }?.let { Color(it.colorArgb) } ?: Color.Gray

/** (а) Год в пикселях: 12 столбцов-месяцев × 31 строка-день, цвет = настроение; столбцы появляются волной. */
@Composable
fun YearPixels(year: Int, records: List<DayRecord>, moods: List<MoodLevelEntity>, modifier: Modifier = Modifier) {
    val c = MoodTheme.colors
    val byDay = remember(records) { records.associateBy { it.epochDay } }
    val reveal = rememberReveal(records.size to year, 1200)
    val empty = c.textSecondary.copy(alpha = 0.15f)
    val today = LocalDate.now().toEpochDay()
    Column(modifier) {
        Row(Modifier.fillMaxWidth()) {
            Month.entries.forEach {
                Text(monthNarrow(it), Modifier.weight(1f), color = c.textSecondary, fontSize = 11.sp, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(4.dp))
        Canvas(Modifier.fillMaxWidth().height((12.dp * 31))) {
            val gap = 2.dp.toPx()
            val cw = (size.width - gap * 11) / 12f
            val ch = (size.height - gap * 30) / 31f
            for (m in 1..12) {
                val a = (reveal * 14f - (m - 1)).coerceIn(0f, 1f)
                val len = java.time.YearMonth.of(year, m).lengthOfMonth()
                for (d in 1..len) {
                    val ep = LocalDate.of(year, m, d).toEpochDay()
                    val rec = byDay[ep]
                    val col = when {
                        rec != null -> levelColor(moods, rec.level)
                        ep > today -> empty.copy(alpha = 0.06f)
                        else -> empty
                    }
                    drawRoundRect(
                        col.copy(alpha = col.alpha * a),
                        Offset((m - 1) * (cw + gap), (d - 1) * (ch + gap)), Size(cw, ch), CornerRadius(3.dp.toPx()),
                    )
                }
            }
        }
    }
}

/** (б) Линейный график по дням. Слева — мордашки как ось Y, линия «прорисовывается» слева направо. */
@Composable
fun MoodLineChart(records: List<DayRecord>, rangeDays: Long?, moods: List<MoodLevelEntity>, style: FaceStyle, modifier: Modifier = Modifier) {
    val c = MoodTheme.colors
    val today = LocalDate.now().toEpochDay()
    val data = remember(records, rangeDays) {
        val from = rangeDays?.let { today - it + 1 } ?: (records.minOfOrNull { it.epochDay } ?: today)
        records.filter { it.epochDay in from..today }.sortedBy { it.epochDay } to from
    }
    val (pts, from) = data
    val reveal = rememberReveal(pts.size to rangeDays, 1100)
    if (pts.size < 2) {
        Text(stringResource(R.string.stats_not_enough), color = c.textSecondary, modifier = modifier.fillMaxWidth().padding(vertical = 24.dp), textAlign = TextAlign.Center)
        return
    }
    Column(modifier) {
        Row(Modifier.fillMaxWidth().height(180.dp)) {
            Column(Modifier.height(180.dp), verticalArrangement = Arrangement.SpaceBetween) {
                (5 downTo 1).forEach { MoodFace(it, levelColor(moods, it), Modifier.size(18.dp), style, glossy = false) }
            }
            val grid = c.textSecondary.copy(alpha = 0.18f)
            val lineColor = c.accent
            Canvas(Modifier.weight(1f).height(180.dp).padding(start = 8.dp)) {
                val pad = 9.dp.toPx()
                fun y(level: Int) = pad + (5 - level) / 4f * (size.height - 2 * pad)
                val span = (today - from).coerceAtLeast(1).toFloat()
                fun x(day: Long) = (day - from) / span * size.width
                for (l in 1..5) drawLine(grid, Offset(0f, y(l)), Offset(size.width, y(l)), 1.dp.toPx())
                clipRect(right = size.width * reveal) {
                    val path = Path()
                    pts.forEachIndexed { i, r ->
                        val px = x(r.epochDay); val py = y(r.level)
                        if (i == 0) path.moveTo(px, py)
                        else {
                            val prev = pts[i - 1]
                            val mx = (x(prev.epochDay) + px) / 2f
                            path.cubicTo(mx, y(prev.level), mx, py, px, py)
                        }
                    }
                    drawPath(path, lineColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    val rad = if (pts.size > 120) 2.dp.toPx() else 4.dp.toPx()
                    pts.forEach { drawCircle(levelColor(moods, it.level), rad, Offset(x(it.epochDay), y(it.level))) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 26.dp, top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(dayMonthShort(LocalDate.ofEpochDay(from)), color = c.textSecondary, fontSize = 11.sp)
            Text(dayMonthShort(LocalDate.ofEpochDay(today)), color = c.textSecondary, fontSize = 11.sp)
        }
    }
}

/** (в) Средние эмоции по месяцам года: столбцы растут снизу, цвет = ближайшее настроение. */
@Composable
fun MonthlyBars(year: Int, records: List<DayRecord>, moods: List<MoodLevelEntity>, modifier: Modifier = Modifier) {
    val c = MoodTheme.colors
    val avgs = remember(records) { (1..12).map { m -> StatsCalc.average(records.filter { it.date.monthValue == m }) } }
    val reveal = rememberReveal(avgs to year, 900)
    val stub = c.textSecondary.copy(alpha = 0.2f)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val gap = 6.dp.toPx()
            val bw = (size.width - gap * 11) / 12f
            avgs.forEachIndexed { i, a ->
                val left = i * (bw + gap)
                if (a == null) {
                    drawRoundRect(stub, Offset(left, size.height - 4.dp.toPx()), Size(bw, 4.dp.toPx()), CornerRadius(3.dp.toPx()))
                } else {
                    val h = (a / 5.0).toFloat() * size.height * reveal
                    drawRoundRect(levelColor(moods, a.roundToInt().coerceIn(1, 5)), Offset(left, size.height - h), Size(bw, h.coerceAtLeast(4.dp.toPx())), CornerRadius(6.dp.toPx()))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Month.entries.forEach { Text(monthNarrow(it), Modifier.weight(1f), color = c.textSecondary, fontSize = 11.sp, textAlign = TextAlign.Center) }
        }
    }
}

/** (г) Кольцевая диаграмма распределения; сектора разворачиваются по часовой. */
@Composable
fun DistributionDonut(counts: List<Pair<MoodLevelEntity, Int>>, modifier: Modifier = Modifier) {
    val c = MoodTheme.colors
    val total = counts.sumOf { it.second }
    val reveal = rememberReveal(counts.map { it.second }, 900)
    val track = c.textSecondary.copy(alpha = 0.2f)
    Canvas(modifier.size(150.dp)) {
        val sw = 26.dp.toPx()
        val d = size.minDimension - sw
        val tl = Offset(sw / 2, sw / 2)
        if (total == 0) drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(sw))
        else {
            var start = -90f
            counts.forEach { (m, n) ->
                if (n > 0) {
                    val sweep = 360f * n / total * reveal
                    drawArc(Color(m.colorArgb), start, (sweep - 1.5f).coerceAtLeast(0.5f), false, tl, Size(d, d), style = Stroke(sw))
                    start += sweep
                }
            }
        }
    }
}
