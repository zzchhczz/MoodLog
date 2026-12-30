package com.moodlog.app.ui.extras

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.moodlog.app.R
import com.moodlog.app.data.db.ImportantDayEntity
import com.moodlog.app.data.repo.ExtrasRepository
import com.moodlog.app.domain.*
import com.moodlog.app.notifications.ImportantDayWorker
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.dayMonthShort
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class ImportantDaysViewModel @Inject constructor(private val repo: ExtrasRepository) : ViewModel() {
    val days: StateFlow<List<ImportantDayEntity>> = repo.importantDays.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun save(id: Long?, cat: String, title: String, epochDay: Long, yearly: Boolean, remind: Int) { viewModelScope.launch { repo.saveImportantDay(id, cat, title, epochDay, yearly, remind) } }
    fun delete(id: Long) { viewModelScope.launch { repo.deleteImportantDay(id) } }
}

fun categoryIcon(key: String): ImageVector = when (key) {
    "birthday" -> Icons.Filled.Cake; "relationship" -> Icons.Filled.Favorite; "family" -> Icons.Filled.FamilyRestroom
    "travel" -> Icons.Filled.Flight; "home" -> Icons.Filled.Home; "work" -> Icons.Filled.Work
    "education" -> Icons.Filled.School; else -> Icons.Filled.Star
}

private data class DayDraft(val id: Long?, val category: String, val title: String, val epochDay: Long, val yearly: Boolean, val remind: Int)

@Composable
fun ImportantDaysScreen(onBack: () -> Unit, vm: ImportantDaysViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val days by vm.days.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    var draft by remember { mutableStateOf<DayDraft?>(null) }
    val sorted = remember(days, today) {
        days.sortedWith(compareBy({ it.daysLeft(today) < 0 }, { kotlin.math.abs(it.daysLeft(today)) }))
    }

    ScreenScaffold(stringResource(R.string.days_title), onBack) {
        SectionLabel(stringResource(R.string.days_add))
        ImportantCategories.all.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { cat ->
                    val col = Color(cat.colorArgb)
                    GlossyCard(Modifier.weight(1f), onClick = { draft = DayDraft(null, cat.key, "", today.toEpochDay(), cat.yearlyDefault, 1) }, contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconCircle(categoryIcon(cat.key), col)
                            Text(stringResource(ImportantDayWorker.catRes(cat.key)), Modifier.padding(start = 10.dp), color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 2)
                        }
                    }
                }
            }
        }
        SectionLabel(stringResource(R.string.days_upcoming))
        if (sorted.isEmpty()) Text(stringResource(R.string.days_empty), color = c.textSecondary, modifier = Modifier.padding(horizontal = 8.dp))
        sorted.forEach { d ->
            val cat = ImportantCategories.byKey(d.category)
            val left = d.daysLeft(today)
            val name = d.title.ifBlank { stringResource(ImportantDayWorker.catRes(d.category)) }
            GlossyCard(Modifier.fillMaxWidth(), onClick = { draft = DayDraft(d.id, d.category, d.title, d.epochDay, d.yearly, d.remindDaysBefore) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconCircle(categoryIcon(d.category), Color(cat.colorArgb), 44.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(name, color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(dayMonthShort(d.nextDate(today)) + if (d.remindDaysBefore >= 0) "  🔔" else "", color = c.textSecondary, fontSize = 13.sp)
                    }
                    Text(
                        when {
                            left == 0L -> stringResource(R.string.days_today)
                            left == 1L -> stringResource(R.string.days_tomorrow)
                            left > 1 -> stringResource(R.string.days_in, left.toInt())
                            else -> stringResource(R.string.days_ago, (-left).toInt())
                        },
                        color = if (left in 0..7) c.accent else c.textSecondary, fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    draft?.let { dr ->
        DayDialog(dr, onDismiss = { draft = null }, onSave = { x -> vm.save(x.id, x.category, x.title, x.epochDay, x.yearly, x.remind); draft = null },
            onDelete = dr.id?.let { id -> { vm.delete(id); draft = null } })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayDialog(d: DayDraft, onDismiss: () -> Unit, onSave: (DayDraft) -> Unit, onDelete: (() -> Unit)?) {
    val c = MoodTheme.colors
    var title by remember { mutableStateOf(d.title) }
    var day by remember { mutableLongStateOf(d.epochDay) }
    var yearly by remember { mutableStateOf(d.yearly) }
    var remind by remember { mutableIntStateOf(d.remind) }
    var cat by remember { mutableStateOf(d.category) }
    var pickDate by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val remindOptions = listOf(-1 to R.string.days_remind_none, 0 to R.string.days_remind_0, 1 to R.string.days_remind_1, 3 to R.string.days_remind_3, 7 to R.string.days_remind_7)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (d.id == null) R.string.days_new else R.string.days_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ImportantCategories.all.forEach { k ->
                        Box(
                            Modifier.clip(CircleShape).background(if (cat == k.key) Color(k.colorArgb) else Color(k.colorArgb).copy(alpha = 0.25f)).clickable { cat = k.key }.padding(10.dp),
                        ) { Icon(categoryIcon(k.key), stringResource(ImportantDayWorker.catRes(k.key)), tint = Color.White, modifier = Modifier.size(22.dp)) }
                    }
                }
                OutlinedTextField(title, { title = it }, singleLine = true, label = { Text(stringResource(R.string.days_name)) }, placeholder = { Text(stringResource(ImportantDayWorker.catRes(cat))) }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.CalendarMonth, null); Spacer(Modifier.width(8.dp))
                    Text("${stringResource(R.string.days_date)}: ${LocalDate.ofEpochDay(day)}")
                }
                Row(Modifier.fillMaxWidth().clickable { yearly = !yearly }, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.days_yearly), Modifier.weight(1f)); Switch(yearly, { yearly = it })
                }
                Box {
                    OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Notifications, null); Spacer(Modifier.width(8.dp))
                        Text(stringResource(remindOptions.first { it.first == remind }.second))
                    }
                    DropdownMenu(menu, { menu = false }) {
                        remindOptions.forEach { (v, res) -> DropdownMenuItem(text = { Text(stringResource(res)) }, onClick = { remind = v; menu = false }) }
                    }
                }
                if (onDelete != null) TextButton(onClick = onDelete) { Text(stringResource(R.string.delete), color = c.accent) }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(DayDraft(d.id, cat, title, day, yearly, remind)) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )

    if (pickDate) {
        val st = rememberDatePickerState(initialSelectedDateMillis = day * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = { TextButton(onClick = { st.selectedDateMillis?.let { day = Math.floorDiv(it, 86_400_000L) }; pickDate = false }) { Text(stringResource(R.string.ok)) } },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text(stringResource(R.string.common_cancel)) } },
        ) { DatePicker(st) }
    }
}
