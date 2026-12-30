package com.moodlog.app.ui.extras

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.moodlog.app.R
import com.moodlog.app.data.db.DayMetricEntity
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.data.prefs.SettingsRepository
import com.moodlog.app.data.repo.ExtrasRepository
import com.moodlog.app.data.repo.MoodRepository
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.domain.MetricKind
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.dayLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class DayExtrasViewModel @Inject constructor(
    private val repo: ExtrasRepository, moodRepo: MoodRepository, settings: SettingsRepository, saved: SavedStateHandle,
) : ViewModel() {
    val day = MutableStateFlow(saved.get<Long>("epochDay") ?: LocalDate.now().toEpochDay())
    val metrics: StateFlow<List<DayMetricEntity>> = repo.metrics.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val moods: StateFlow<List<MoodLevelEntity>> = moodRepo.moods.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val faceStyle: StateFlow<FaceStyle> = settings.settings.map { it.faceStyle }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FaceStyle.FILLED)

    fun setPart(kind: String, moodUuid: String?) { val d = day.value; viewModelScope.launch { repo.setText(d, kind, moodUuid) } }
    fun setNumber(kind: String, v: Double) { val d = day.value; viewModelScope.launch { repo.setNumber(d, kind, v) } }
    fun clear(kind: String) { val d = day.value; viewModelScope.launch { repo.clearMetric(d, kind) } }
    fun setGratitude(text: String) { val d = day.value; viewModelScope.launch { repo.setText(d, MetricKind.GRATITUDE, text) } }
}

@Composable
fun DayExtrasScreen(onBack: () -> Unit, vm: DayExtrasViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val day by vm.day.collectAsStateWithLifecycle()
    val metrics by vm.metrics.collectAsStateWithLifecycle()
    val moods by vm.moods.collectAsStateWithLifecycle()
    val style by vm.faceStyle.collectAsStateWithLifecycle()
    val today = LocalDate.now().toEpochDay()
    val ofDay = remember(metrics, day) { metrics.filter { it.epochDay == day }.associateBy { it.kind } }

    ScreenScaffold(stringResource(R.string.day_extras_title), onBack) {
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.day.value = day - 1 }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = c.textPrimary) }
                Text(dayLabel(ctx, day), Modifier.weight(1f), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                IconButton(onClick = { vm.day.value = day + 1 }, enabled = day < today) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = if (day < today) c.textPrimary else c.textSecondary.copy(alpha = 0.4f)) }
            }
        }
        DayPartsCard(ofDay, moods, style, vm)
        GratitudeEditor(day, ofDay[MetricKind.GRATITUDE]?.text.orEmpty(), vm::setGratitude)
        TrackersCard(ofDay, metrics, vm)
    }
}

@Composable
private fun DayPartsCard(ofDay: Map<String, DayMetricEntity>, moods: List<MoodLevelEntity>, style: FaceStyle, vm: DayExtrasViewModel) {
    val c = MoodTheme.colors
    var open by remember { mutableStateOf<String?>(null) }
    val parts = listOf(MetricKind.PART_MORNING to R.string.part_morning, MetricKind.PART_DAY to R.string.part_day, MetricKind.PART_EVENING to R.string.part_evening)
    GlossyCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.day_parts_title), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            parts.forEach { (kind, res) ->
                val m = ofDay[kind]?.takeIf { !it.deleted }?.text?.let { u -> moods.firstOrNull { it.uuid == u } }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).pressClickable { open = if (open == kind) null else kind }.padding(8.dp)) {
                    if (m != null) MoodFace(m.level, Color(m.colorArgb), Modifier.size(52.dp), style)
                    else Box(Modifier.size(52.dp).clip(CircleShape).background(c.textSecondary.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) { Icon(Icons.Filled.Add, null, tint = c.textSecondary) }
                    Text(stringResource(res), color = if (open == kind) c.accent else c.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        open?.let { kind ->
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                moods.forEach { m -> Box(Modifier.clip(CircleShape).pressClickable { vm.setPart(kind, m.uuid); open = null }.padding(2.dp)) { MoodFace(m.level, Color(m.colorArgb), Modifier.size(44.dp), style) } }
            }
            if (ofDay[kind]?.takeIf { !it.deleted } != null) TextButton(onClick = { vm.setPart(kind, null); open = null }) { Text(stringResource(R.string.tracker_clear), color = c.accent) }
        }
    }
}

@Composable
private fun GratitudeEditor(day: Long, stored: String, onSave: (String) -> Unit) {
    val c = MoodTheme.colors
    var text by remember(day, stored) { mutableStateOf(stored) }
    GlossyCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.gratitude_q), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.gratitude_hint)) }, minLines = 2, maxLines = 6)
        if (text.trim() != stored.trim()) TextButton(onClick = { onSave(text) }, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.gratitude_save), color = c.accent, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun TrackersCard(ofDay: Map<String, DayMetricEntity>, all: List<DayMetricEntity>, vm: DayExtrasViewModel) {
    val c = MoodTheme.colors
    var editing by remember { mutableStateOf<MetricSpec?>(null) }
    GlossyCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.trackers_title), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        MetricSpecs.all.forEach { spec ->
            val cur = ofDay[spec.kind]?.takeIf { !it.deleted }?.value
            val last = all.filter { it.kind == spec.kind }.maxByOrNull { it.epochDay }?.value
            Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconCircle(spec.icon, spec.color, 36.dp)
                    Text(stringResource(spec.labelRes), Modifier.weight(1f).padding(start = 10.dp), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
                    if (!spec.chips) {
                        IconButton(onClick = { val v = cur ?: last ?: spec.default; vm.setNumber(spec.kind, (v - spec.step).coerceAtLeast(spec.min)) }, modifier = Modifier.size(36.dp)) { Icon(Icons.Filled.Remove, null, tint = c.textSecondary) }
                        Text(
                            if (cur != null) "${MetricSpecs.format(spec, cur)} ${stringResource(spec.unitRes)}" else "—",
                            Modifier.widthIn(min = 72.dp).clickable { editing = spec }, color = c.textPrimary, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        IconButton(onClick = { val v = if (cur == null) (last ?: spec.default) else cur + spec.step; vm.setNumber(spec.kind, v.coerceAtMost(spec.max)) }, modifier = Modifier.size(36.dp)) { Icon(Icons.Filled.Add, null, tint = c.textSecondary) }
                    }
                    if (cur != null) IconButton(onClick = { vm.clear(spec.kind) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Filled.Close, stringResource(R.string.tracker_clear), tint = c.textSecondary.copy(alpha = 0.7f), modifier = Modifier.size(18.dp)) }
                }
                if (spec.chips) Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { n ->
                        val on = cur?.toInt() == n
                        Box(
                            Modifier.weight(1f).height(38.dp).clip(CircleShape).background(if (on) spec.color else c.textSecondary.copy(alpha = 0.15f)).pressClickable { vm.setNumber(spec.kind, n.toDouble()) },
                            contentAlignment = Alignment.Center,
                        ) { Text("$n", color = if (on) Color.White else c.textPrimary, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
    editing?.let { spec ->
        TextInputDialog(stringResource(spec.labelRes), initial = ofDay[spec.kind]?.takeIf { !it.deleted }?.value?.let { MetricSpecs.format(spec, it) } ?: "", label = stringResource(R.string.tracker_enter),
            onDismiss = { editing = null }) { s ->
            s.replace(',', '.').trim().toDoubleOrNull()?.let { vm.setNumber(spec.kind, it.coerceIn(spec.min, spec.max)) }
            editing = null
        }
    }
}

// ---------- Карточка благодарности на «Записях» ----------

@HiltViewModel
class GratitudeCardViewModel @Inject constructor(private val repo: ExtrasRepository) : ViewModel() {
    val today: Long = LocalDate.now().toEpochDay()
    val text: StateFlow<String> = repo.metrics.map { l -> l.firstOrNull { it.epochDay == today && it.kind == MetricKind.GRATITUDE }?.text.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    fun save(t: String) { viewModelScope.launch { repo.setText(today, MetricKind.GRATITUDE, t) } }
}

@Composable
fun GratitudeCard(onMore: () -> Unit, vm: GratitudeCardViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val stored by vm.text.collectAsStateWithLifecycle()
    var text by remember(stored) { mutableStateOf(stored) }
    GlossyCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.gratitude_q), color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.gratitude_hint)) }, maxLines = 4)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onMore) { Text(stringResource(R.string.gratitude_more), color = c.textSecondary) }
            Spacer(Modifier.weight(1f))
            if (text.trim() != stored.trim()) TextButton(onClick = { vm.save(text) }) { Text(stringResource(R.string.gratitude_save), color = c.accent, fontWeight = FontWeight.Bold) }
        }
    }
}
