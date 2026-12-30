package com.moodlog.app.ui.extras

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.moodlog.app.R
import com.moodlog.app.data.db.GoalEntity
import com.moodlog.app.data.repo.ExtrasRepository
import com.moodlog.app.domain.*
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class GoalsViewModel @Inject constructor(private val repo: ExtrasRepository) : ViewModel() {
    val goals: StateFlow<List<GoalEntity>> = repo.goals.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun add(key: String, title: String, days: Int) { viewModelScope.launch { repo.addGoal(key, title, days) } }
    fun toggle(id: Long, day: Long) { viewModelScope.launch { repo.toggleGoalDay(id, day) } }
    fun archive(id: Long, a: Boolean) { viewModelScope.launch { repo.setGoalArchived(id, a) } }
    fun delete(id: Long) { viewModelScope.launch { repo.deleteGoal(id) } }
}

private fun titleRes(k: String) = when (k) {
    "growth" -> R.string.goal_growth_title; "stress" -> R.string.goal_stress_title; "habits" -> R.string.goal_habits_title
    "couple" -> R.string.goal_couple_title; "family" -> R.string.goal_family_title; else -> R.string.goals_title
}
private fun shortRes(k: String) = when (k) {
    "growth" -> R.string.goal_growth_short; "stress" -> R.string.goal_stress_short; "habits" -> R.string.goal_habits_short
    "couple" -> R.string.goal_couple_short; else -> R.string.goal_family_short
}
private fun moreRes(k: String) = when (k) {
    "growth" -> R.string.goal_growth_more; "stress" -> R.string.goal_stress_more; "habits" -> R.string.goal_habits_more
    "couple" -> R.string.goal_couple_more; else -> R.string.goal_family_more
}

@Composable
fun GoalsScreen(onBack: () -> Unit, vm: GoalsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val goals by vm.goals.collectAsStateWithLifecycle()
    var detail by remember { mutableStateOf<GoalTemplate?>(null) }
    var creating by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<GoalEntity?>(null) }
    val active = goals.filter { !it.archived }
    val archived = goals.filter { it.archived }

    ScreenScaffold(stringResource(R.string.goals_title), onBack) {
        if (active.isNotEmpty()) {
            SectionLabel(stringResource(R.string.goals_mine))
            active.forEach { g -> GoalCard(g, vm, onDelete = { toDelete = g }) }
        }
        SectionLabel(stringResource(R.string.goals_ready))
        GoalTemplates.all.forEach { t ->
            GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                GoalArt(t.key, Color(t.colorArgb), Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)))
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(titleRes(t.key)), color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(shortRes(t.key)), color = c.textSecondary, fontSize = 14.sp)
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { detail = t }) { Text(stringResource(R.string.goals_more), color = c.accent) }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { vm.add(t.key, "", t.days) }) { Text(stringResource(R.string.goals_start), color = c.accent, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        GlossyButton(stringResource(R.string.goals_create), onClick = { creating = true }, modifier = Modifier.fillMaxWidth())
        if (archived.isNotEmpty()) {
            SectionLabel(stringResource(R.string.goals_archived))
            archived.forEach { g -> GoalCard(g, vm, onDelete = { toDelete = g }) }
        }
    }

    detail?.let { t ->
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text(stringResource(titleRes(t.key))) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GoalArt(t.key, Color(t.colorArgb), Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(20.dp)))
                    Text(stringResource(moreRes(t.key)))
                }
            },
            confirmButton = { TextButton(onClick = { vm.add(t.key, "", t.days); detail = null }) { Text(stringResource(R.string.goals_start)) } },
            dismissButton = { TextButton(onClick = { detail = null }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
    if (creating) NewGoalDialog(onDismiss = { creating = false }) { title, days -> vm.add(GoalTemplates.CUSTOM, title, days); creating = false }
    toDelete?.let { g -> ConfirmDialog(stringResource(R.string.goals_delete_confirm), { toDelete = null }) { vm.delete(g.id) } }
}

@Composable
private fun NewGoalDialog(onDismiss: () -> Unit, onOk: (String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var days by remember { mutableIntStateOf(21) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.goals_new_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(stringResource(R.string.goals_name)) }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.goals_days), Modifier.weight(1f))
                    IconButton(onClick = { days = (days - 1).coerceAtLeast(1) }) { Icon(Icons.Filled.Remove, null) }
                    Text("$days", fontWeight = FontWeight.Bold)
                    IconButton(onClick = { days = (days + 1).coerceAtMost(365) }) { Icon(Icons.Filled.Add, null) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onOk(name, days) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

@Composable
private fun GoalCard(g: GoalEntity, vm: GoalsViewModel, onDelete: () -> Unit) {
    val c = MoodTheme.colors
    val today = LocalDate.now().toEpochDay()
    val checked = g.checkedSet()
    val tpl = GoalTemplates.byKey(g.templateKey)
    val color = tpl?.let { Color(it.colorArgb) } ?: c.accent
    val title = if (tpl != null) stringResource(titleRes(g.templateKey)) else g.title
    var open by remember { mutableStateOf(false) }
    val p = g.progress()
    val doneToday = today in checked

    GlossyCard(Modifier.fillMaxWidth(), onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                val track = c.textSecondary.copy(alpha = 0.25f)
                val shown = rememberReveal(p) * p
                Canvas(Modifier.fillMaxSize()) {
                    val st = 7.dp.toPx()
                    drawArc(track, 0f, 360f, false, Offset(st / 2, st / 2), Size(size.width - st, size.height - st), style = Stroke(st))
                    drawArc(color, -90f, 360f * shown, false, Offset(st / 2, st / 2), Size(size.width - st, size.height - st), style = Stroke(st, cap = StrokeCap.Round))
                }
                Text("${(p * 100).toInt()}", color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(title, color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(stringResource(R.string.goals_progress, checked.size.coerceAtMost(g.targetDays), g.targetDays), color = c.textSecondary, fontSize = 13.sp)
                if (g.isDone()) Text(stringResource(R.string.goals_done), color = color, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            if (!g.archived) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(if (doneToday) color else c.textSecondary.copy(alpha = 0.2f))
                        .pressClickable { vm.toggle(g.id, today) },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Check, stringResource(R.string.goals_mark_today), tint = if (doneToday) Color.White else c.textSecondary) }
            }
        }
        if (open) {
            Spacer(Modifier.height(12.dp))
            val cells = (0 until g.targetDays).toList()
            cells.chunked(7).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { i ->
                        val day = g.startDay + i
                        val on = day in checked
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(CircleShape)
                                .background(if (on) color else c.textSecondary.copy(alpha = if (day > today) 0.08f else 0.2f))
                                .clickable(enabled = day <= today) { vm.toggle(g.id, day) },
                            contentAlignment = Alignment.Center,
                        ) { Text("${i + 1}", color = if (on) Color.White else c.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    }
                    repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Row(Modifier.fillMaxWidth()) {
                TextButton(onClick = { vm.archive(g.id, !g.archived) }) { Text(stringResource(if (g.archived) R.string.goals_unarchive else R.string.goals_archive), color = c.accent) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDelete) { Text(stringResource(R.string.delete), color = c.accent) }
            }
        }
    }
}
