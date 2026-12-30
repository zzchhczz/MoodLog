package com.moodlog.app.ui.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodlog.app.R
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.domain.DayRecord
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.domain.StatsCalc
import com.moodlog.app.ui.components.GlossyCard
import com.moodlog.app.ui.components.MoodFace
import com.moodlog.app.ui.components.rememberReveal
import com.moodlog.app.ui.theme.MoodTheme
import java.util.Locale
import kotlin.math.roundToInt

private const val MIN_ENTRIES = 3

/** «Счетчик настроения»: полукруглый спидометр распределения за месяц + 5 мордашек с бейджами. */
@Composable
fun MoodGaugeCard(
    monthRecords: List<DayRecord>,
    moods: List<MoodLevelEntity>, // супер..ужасно
    style: FaceStyle,
    onMood: (Long) -> Unit, // id настроения
    modifier: Modifier = Modifier,
) {
    val c = MoodTheme.colors
    // Считаем по id настроения, а не по level: при 6–7 уровнях level повторяется, и записи считались дважды.
    val counts = moods.associate { it.id to monthRecords.count { r -> r.moodId == it.id } }
    val avg = StatsCalc.average(monthRecords)
    val enough = monthRecords.size >= MIN_ENTRIES
    val reveal = rememberReveal(monthRecords.map { it.level })
    val colorByLevel = moods.associate { it.level to Color(it.colorArgb) }
    GlossyCard(modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
        Box {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.mood_counter_title), color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.BottomCenter) {
                    val track = c.textSecondary.copy(alpha = 0.2f)
                    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                        val sw = 26.dp.toPx()
                        val radius = minOf((size.width - sw) / 2f, size.height - sw / 2f - 2f)
                        val center = Offset(size.width / 2f, size.height - sw / 2f - 2f)
                        val topLeft = Offset(center.x - radius, center.y - radius)
                        val arcSize = Size(radius * 2, radius * 2)
                        val total = counts.values.sum().coerceAtLeast(0)
                        if (total == 0) {
                            drawArc(track, 180f, 180f, false, topLeft, arcSize, style = Stroke(sw))
                        } else {
                            var start = 180f
                            val gap = if (counts.count { it.value > 0 } > 1) 2f else 0f
                            moods.forEach { m -> // лучшее слева -> худшее справа, сумма дуг ровно 180°
                                val n = counts[m.id] ?: 0
                                if (n > 0) {
                                    val sweep = 180f * n / total * reveal
                                    drawArc(Color(m.colorArgb), start, (sweep - gap).coerceAtLeast(0.5f), false, topLeft, arcSize, style = Stroke(sw))
                                    start += sweep
                                }
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 6.dp)) {
                        val lvl = avg?.roundToInt()?.coerceIn(1, 5)
                        if (lvl != null) MoodFace(lvl, colorByLevel[lvl] ?: c.accent, Modifier.size(40.dp), style)
                        Text(
                            avg?.let { String.format(Locale.ROOT, "%.1f", it) } ?: "–",
                            color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    moods.forEach { m ->
                        Box(Modifier.clip(CircleShape).clickable { onMood(m.id) }.padding(top = 8.dp, end = 8.dp)) {
                            MoodFace(m.level, Color(m.colorArgb), Modifier.size(46.dp), style)
                            Box(
                                Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape).background(c.accent),
                                contentAlignment = Alignment.Center,
                            ) { Text((counts[m.id] ?: 0).toString(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.mood_counter_hint), color = c.textSecondary, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
            if (!enough) {
                Box(Modifier.matchParentSize().background(c.card.copy(alpha = 0.88f)), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.mood_counter_need_more), color = c.textPrimary, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(32.dp))
                }
            }
        }
    }
}
