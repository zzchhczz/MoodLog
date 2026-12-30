package com.moodlog.app.ui.entries

import android.content.pm.ApplicationInfo
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.moodlog.app.R
import com.moodlog.app.data.db.ActivityEntity
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.domain.DayRecord
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.ui.components.GlossyCard
import com.moodlog.app.ui.components.MonthHeader
import com.moodlog.app.ui.components.MonthPickerDialog
import com.moodlog.app.ui.components.MoodFace
import com.moodlog.app.ui.components.activityIcon
import com.moodlog.app.ui.theme.Dimens
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.dayLabel
import com.moodlog.app.util.formatMinuteOfDay
import java.time.LocalDate

@Composable
fun EntriesScreen(onEdit: (Long) -> Unit, onDayExtras: () -> Unit = {}, vm: EntriesViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val ctx = LocalContext.current
    val month by vm.month.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val searchOpen by vm.searchOpen.collectAsStateWithLifecycle()
    val visible by vm.visible.collectAsStateWithLifecycle()
    val all by vm.records.collectAsStateWithLifecycle()
    val moods by vm.moods.collectAsStateWithLifecycle()
    val activities by vm.activities.collectAsStateWithLifecycle()
    val style by vm.faceStyle.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<DayRecord?>(null) }
    val today = LocalDate.now().toEpochDay()
    val todayLevel = all.firstOrNull { it.epochDay == today }?.level

    Column(Modifier.statusBarsPadding()) {
        if (searchOpen) {
            SearchBar(query, filters.active, { vm.query.value = it }, { showFilters = true }, vm::closeSearch)
        } else {
            MonthHeader(month, { vm.shiftMonth(-1) }, { vm.shiftMonth(1) }, { showPicker = true }) {
                IconButton(onClick = vm::openSearch) { Icon(Icons.Filled.Search, stringResource(R.string.cd_search), tint = c.textPrimary) }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!searchOpen) {
                item(key = "quick") { QuickMoodCard(moods, style, todayLevel, onPick = vm::quickMood) }
                item(key = "gratitude") { com.moodlog.app.ui.extras.GratitudeCard(onMore = onDayExtras) }
            }
            if (visible.isEmpty()) {
                item(key = "empty") {
                    Text(
                        stringResource(if (searchOpen) R.string.entries_nothing_found else R.string.entries_empty),
                        color = c.textSecondary, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
            items(visible, key = { it.epochDay }) { r ->
                Text(dayLabel(ctx, r.epochDay), color = c.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp, top = 4.dp))
                EntryCard(r, style, onClick = { onEdit(r.epochDay) }, onLongClick = { toDelete = r })
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showPicker) MonthPickerDialog(month, { showPicker = false }) { vm.setMonth(it); showPicker = false }
    if (showFilters) FilterDialog(filters, moods, activities, style, { showFilters = false }) { vm.filters.value = it; showFilters = false }
    toDelete?.let { r ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = c.card,
            title = { Text(stringResource(R.string.delete_entry_title), color = c.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.delete_entry_text, dayLabel(ctx, r.epochDay)), color = c.textSecondary) },
            confirmButton = { TextButton(onClick = { vm.delete(r.epochDay); toDelete = null }) { Text(stringResource(R.string.delete_caps), color = c.accent, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.common_cancel_caps), color = c.textSecondary) } },
        )
    }
}

@Composable
private fun SearchBar(query: String, filtersActive: Boolean, onQuery: (String) -> Unit, onFilters: () -> Unit, onClose: () -> Unit) {
    val c = MoodTheme.colors
    Row(Modifier.fillMaxWidth().height(56.dp).padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = c.textPrimary) }
        TextField(
            value = query, onValueChange = onQuery, singleLine = true, modifier = Modifier.weight(1f),
            placeholder = { Text(stringResource(R.string.search_hint), color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = c.textPrimary, unfocusedTextColor = c.textPrimary, cursorColor = c.accent,
            ),
        )
        if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) { Icon(Icons.Filled.Close, stringResource(R.string.cd_clear), tint = c.textSecondary) }
        IconButton(onClick = onFilters) {
            Box {
                Icon(Icons.Filled.FilterList, stringResource(R.string.cd_filters), tint = if (filtersActive) c.accent else c.textPrimary)
                if (filtersActive) Box(Modifier.size(8.dp).align(Alignment.TopEnd).clip(CircleShape).background(c.accent))
            }
        }
    }
}

@Composable
private fun QuickMoodCard(moods: List<MoodLevelEntity>, style: FaceStyle, todayLevel: Int?, onPick: (Long) -> Unit) {
    val c = MoodTheme.colors
    GlossyCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.mood_title), color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            moods.forEach { m ->
                val dim = todayLevel != null && todayLevel != m.level
                Box(Modifier.clip(CircleShape).clickable { onPick(m.id) }.padding(2.dp)) {
                    MoodFace(m.level, Color(m.colorArgb), Modifier.size(52.dp), style)
                    if (dim) Box(Modifier.size(52.dp).clip(CircleShape).background(c.card.copy(alpha = 0.55f)))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntryCard(r: DayRecord, style: FaceStyle, onClick: () -> Unit, onLongClick: () -> Unit) {
    val c = MoodTheme.colors
    val haptic = LocalHapticFeedback.current
    GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        Column(
            Modifier.fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onLongClick() })
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MoodFace(r.level, Color(r.color), Modifier.size(48.dp), style)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(r.moodName, color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(formatMinuteOfDay(r.minuteOfDay), color = c.textSecondary, fontSize = 13.sp)
                }
                if (r.audioUri != null) Icon(Icons.Filled.Mic, null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
            }
            if (r.activities.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState()).fillMaxWidth()) {
                    r.activities.forEach {
                        Icon(activityIcon(it.iconKey), it.name, tint = c.accent, modifier = Modifier.size(26.dp))
                    }
                }
            }
            if (r.note.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(r.note, color = c.textPrimary, fontSize = 15.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            if (r.photoUris.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    r.photoUris.take(3).forEach {
                        AsyncImage(it, null, Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterDialog(
    initial: EntryFilters, moods: List<MoodLevelEntity>, activities: List<ActivityEntity>, style: FaceStyle,
    onDismiss: () -> Unit, onApply: (EntryFilters) -> Unit,
) {
    val c = MoodTheme.colors
    var f by remember { mutableStateOf(initial) }
    val periodNames = mapOf(
        SearchPeriod.ALL to R.string.period_all, SearchPeriod.WEEK to R.string.period_week, SearchPeriod.MONTH to R.string.period_30d,
        SearchPeriod.THREE_MONTHS to R.string.period_3m, SearchPeriod.YEAR to R.string.period_year,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text(stringResource(R.string.filters_title), color = c.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(R.string.filter_period)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchPeriod.entries.forEach { p ->
                        FilterChip(f.period == p, { f = f.copy(period = p) }, { Text(stringResource(periodNames.getValue(p))) })
                    }
                }
                SectionLabel(R.string.filter_mood)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    moods.forEach { m ->
                        FilterChip(
                            m.level in f.moodLevels,
                            { f = f.copy(moodLevels = f.moodLevels.toggle(m.level)) },
                            { Text(m.name) },
                            leadingIcon = { MoodFace(m.level, Color(m.colorArgb), Modifier.size(20.dp), style, glossy = false) },
                        )
                    }
                }
                if (activities.isNotEmpty()) {
                    SectionLabel(R.string.filter_activities)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        activities.forEach { a ->
                            FilterChip(
                                a.id in f.activityIds, { f = f.copy(activityIds = f.activityIds.toggle(a.id)) }, { Text(a.name) },
                                leadingIcon = { Icon(activityIcon(a.iconKey), null, Modifier.size(18.dp)) },
                            )
                        }
                    }
                }
                SwitchRow(R.string.filter_has_photo, f.hasPhoto) { f = f.copy(hasPhoto = it) }
                SwitchRow(R.string.filter_has_voice, f.hasVoice) { f = f.copy(hasVoice = it) }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(f) }) { Text(stringResource(R.string.common_ok_caps), color = c.accent, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = { onApply(EntryFilters()) }) { Text(stringResource(R.string.filters_reset_caps), color = c.textSecondary) } },
    )
}

private fun <T> Set<T>.toggle(x: T): Set<T> = if (x in this) this - x else this + x

@Composable
private fun SectionLabel(res: Int) =
    Text(stringResource(res), color = MoodTheme.colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))

@Composable
private fun SwitchRow(res: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(res), Modifier.weight(1f), color = MoodTheme.colors.textPrimary)
        Switch(checked, onChange)
    }
}
