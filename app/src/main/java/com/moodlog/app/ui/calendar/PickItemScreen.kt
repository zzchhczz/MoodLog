package com.moodlog.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.domain.CalendarFilter
import com.moodlog.app.ui.components.GlossyCard
import com.moodlog.app.ui.components.MoodFace
import com.moodlog.app.ui.components.activityIcon
import com.moodlog.app.ui.theme.Dimens
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.monthTitle
import kotlinx.coroutines.launch
import java.time.YearMonth

private data class TopCell(val filter: CalendarFilter, val labelRes: Int, val icon: ImageVector)

@Composable
fun PickItemScreen(onBack: () -> Unit, vm: PickItemViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val month by vm.month.collectAsStateWithLifecycle()
    val current by vm.filter.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val records by vm.records.collectAsStateWithLifecycle()
    val moods by vm.moods.collectAsStateWithLifecycle()
    val activities by vm.activities.collectAsStateWithLifecycle()
    val style by vm.faceStyle.collectAsStateWithLifecycle()
    val metrics by vm.metrics.collectAsStateWithLifecycle()
    val monthRecords = remember(records, month) { records.filter { YearMonth.from(it.date) == month } }
    val q = query.trim().lowercase()
    var sortMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    fun pick(f: CalendarFilter) { vm.select(f); onBack() }

    val topCells = listOf(
        TopCell(CalendarFilter.Emoji, R.string.item_emoji, Icons.Filled.EmojiEmotions),
        TopCell(CalendarFilter.DayMood, R.string.item_day_mood, Icons.Filled.WbSunny),
        TopCell(CalendarFilter.Average, R.string.item_avg_mood, Icons.Filled.Equalizer),
        TopCell(CalendarFilter.Photo, R.string.item_photo, Icons.Filled.PhotoCamera),
    )
    val acts = activities.map { it to filterCount(CalendarFilter.Activity(it.id), monthRecords) }
        .filter { q.isEmpty() || it.first.name.lowercase().contains(q) }
        .let { l -> when (sort) { ItemSort.DEFAULT -> l; ItemSort.COUNT -> l.sortedByDescending { it.second }; ItemSort.NAME -> l.sortedBy { it.first.name.lowercase() } } }
    val mds = moods.map { it to filterCount(CalendarFilter.Mood(it.id), monthRecords) }
        .filter { q.isEmpty() || it.first.name.lowercase().contains(q) }
        .let { l -> when (sort) { ItemSort.DEFAULT -> l; ItemSort.COUNT -> l.sortedByDescending { it.second }; ItemSort.NAME -> l.sortedBy { it.first.name.lowercase() } } }
    val moodsHeaderIndex = 2 + acts.size // 0 = верхний блок, 1 = заголовок «Занятия»
    val onMoodsTab by remember(moodsHeaderIndex) { derivedStateOf { listState.firstVisibleItemIndex >= moodsHeaderIndex } }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = c.textPrimary) }
                Text(stringResource(R.string.pick_item_title), Modifier.weight(1f), color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Box {
                    IconButton(onClick = { sortMenu = true }) { Icon(Icons.AutoMirrored.Filled.Sort, stringResource(R.string.cd_sort), tint = c.textPrimary) }
                    DropdownMenu(sortMenu, { sortMenu = false }, containerColor = c.card) {
                        listOf(ItemSort.DEFAULT to R.string.sort_default, ItemSort.COUNT to R.string.sort_count, ItemSort.NAME to R.string.sort_name).forEach { (s, res) ->
                            DropdownMenuItem(
                                text = { Text(stringResource(res), color = if (s == sort) c.accent else c.textPrimary, fontWeight = if (s == sort) FontWeight.Bold else FontWeight.Normal) },
                                onClick = { vm.sort.value = s; sortMenu = false },
                            )
                        }
                    }
                }
            }
            TextField(
                value = query, onValueChange = { vm.query.value = it }, singleLine = true,
                placeholder = { Text(stringResource(R.string.pick_item_search), color = c.textSecondary) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { vm.query.value = "" }) { Icon(Icons.Filled.Close, null, tint = c.textSecondary) } },
                shape = RoundedCornerShape(24.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = c.card, unfocusedContainerColor = c.card,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = c.textPrimary, unfocusedTextColor = c.textPrimary, cursorColor = c.accent,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.ScreenPadding),
            )
            Text(monthTitle(month), color = c.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(horizontal = Dimens.ScreenPadding + 6.dp, vertical = 6.dp))
            LazyColumn(
                state = listState, modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = Dimens.ScreenPadding, end = Dimens.ScreenPadding, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "top") {
                    val shown = topCells.filter { q.isEmpty() || stringResource(it.labelRes).lowercase().contains(q) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        shown.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { cell ->
                                    GlossyCard(Modifier.weight(1f), selected = current == cell.filter, onClick = { pick(cell.filter) }) {
                                        Icon(cell.icon, null, tint = c.accent, modifier = Modifier.size(28.dp))
                                        Spacer(Modifier.height(6.dp))
                                        Text(stringResource(cell.labelRes), color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2)
                                        Text("${filterCount(cell.filter, monthRecords)}×", color = c.textSecondary, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "h_act") { Header(R.string.section_activities) }
                items(acts, key = { "a${it.first.id}" }) { (a, n) ->
                    ItemRow(selected = current == CalendarFilter.Activity(a.id), name = a.name, count = n, onClick = { pick(CalendarFilter.Activity(a.id)) }) {
                        Icon(activityIcon(a.iconKey), null, tint = c.accent, modifier = Modifier.size(32.dp))
                    }
                }
                item(key = "h_mood") { Header(R.string.section_moods) }
                items(mds, key = { "m${it.first.id}" }) { (m, n) ->
                    ItemRow(selected = current == CalendarFilter.Mood(m.id), name = m.name, count = n, onClick = { pick(CalendarFilter.Mood(m.id)) }) {
                        MoodFace(m.level, Color(m.colorArgb), Modifier.size(36.dp), style)
                    }
                }
                item(key = "h_metric") { Header(R.string.item_trackers) }
                items(com.moodlog.app.ui.extras.MetricSpecs.all, key = { "t${it.kind}" }) { spec ->
                    val n = metrics.count { it.kind == spec.kind && YearMonth.from(java.time.LocalDate.ofEpochDay(it.epochDay)) == month }
                    ItemRow(selected = current == CalendarFilter.Metric(spec.kind), name = stringResource(spec.labelRes), count = n, onClick = { pick(CalendarFilter.Metric(spec.kind)) }) {
                        Icon(spec.icon, null, tint = spec.color, modifier = Modifier.size(32.dp))
                    }
                }
            }
        }
        // Переключатель «Занятия | Настроения»
        Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp)
                .clip(RoundedCornerShape(50)).background(c.card).padding(4.dp),
        ) {
            SegTab(R.string.section_activities, !onMoodsTab) { scope.launch { listState.animateScrollToItem(1) } }
            SegTab(R.string.section_moods, onMoodsTab) { scope.launch { listState.animateScrollToItem(moodsHeaderIndex) } }
        }
    }
}

@Composable
private fun Header(res: Int) = Text(
    stringResource(res), color = MoodTheme.colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold,
    modifier = Modifier.padding(start = 6.dp, top = 12.dp),
)

@Composable
private fun ItemRow(selected: Boolean, name: String, count: Int, onClick: () -> Unit, icon: @Composable () -> Unit) {
    val c = MoodTheme.colors
    GlossyCard(Modifier.fillMaxWidth(), selected = selected, onClick = onClick, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            icon()
            Text(name, Modifier.weight(1f).padding(start = 14.dp), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
            Text("$count×", color = c.textSecondary)
        }
    }
}

@Composable
private fun SegTab(res: Int, selected: Boolean, onClick: () -> Unit) {
    val c = MoodTheme.colors
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(if (selected) c.navPill else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text(stringResource(res), color = if (selected) c.navPillContent else c.textSecondary, fontWeight = FontWeight.Bold) }
}
