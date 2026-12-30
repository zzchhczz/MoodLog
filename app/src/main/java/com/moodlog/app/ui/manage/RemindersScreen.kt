package com.moodlog.app.ui.manage

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.data.db.ReminderEntity
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.settings.SettingsViewModel
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.formatMinuteOfDay
import com.moodlog.app.util.formatTime
import com.moodlog.app.util.weekdayShort
import java.time.DayOfWeek

private fun daysLabel(mask: Int, everyDay: String): String =
    if (mask == 127) everyDay else DayOfWeek.entries.filter { (mask shr (it.value - 1)) and 1 == 1 }.joinToString(", ") { weekdayShort(it) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(h: Int, m: Int, onDismiss: () -> Unit, onOk: (Int, Int) -> Unit) {
    val st = rememberTimePickerState(h, m, true)
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { TimePicker(st) },
        confirmButton = { TextButton({ onOk(st.hour, st.minute); onDismiss() }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

@Composable
fun RemindersScreen(onBack: () -> Unit, vm: RemindersViewModel = hiltViewModel(), sv: SettingsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val ctx = LocalContext.current
    val list by vm.reminders.collectAsStateWithLifecycle()
    val s by sv.settings.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<ReminderEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var quietPick by remember { mutableStateOf<Int?>(null) } // 0 = начало, 1 = конец
    val permLauncher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) { if (Build.VERSION.SDK_INT >= 33) permLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS) }

    ScreenScaffold(stringResource(R.string.reminders_title), onBack, trailing = {
        IconButton({ adding = true }) { Icon(Icons.Filled.Add, stringResource(R.string.reminder_add), tint = c.accent) }
    }) {
        if (!vm.scheduler.canExact() && Build.VERSION.SDK_INT >= 31) {
            GlossyCard(Modifier.fillMaxWidth(), onClick = {
                ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
            }) {
                Text(stringResource(R.string.exact_alarm_title), fontWeight = FontWeight.Bold, color = c.textPrimary)
                Text(stringResource(R.string.exact_alarm_text), color = c.textSecondary, fontSize = 13.sp)
            }
        }
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            if (list.isEmpty()) Text(stringResource(R.string.reminders_empty), Modifier.padding(16.dp), color = c.textSecondary)
            list.forEach { r ->
                Row(Modifier.fillMaxWidth().clickable { editing = r }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(formatMinuteOfDay(r.hour * 60 + r.minute), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = if (r.enabled) c.textPrimary else c.textSecondary)
                        Text(daysLabel(r.daysMask, stringResource(R.string.every_day)), color = c.textSecondary, fontSize = 13.sp)
                    }
                    Switch(r.enabled, { v -> vm.edit(r) { it.copy(enabled = v) } }, colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = Color.White))
                }
            }
        }
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            SwitchRow(stringResource(R.string.smart_reminders), stringResource(R.string.smart_reminders_hint), s.smartReminders, { v -> sv.update { setSmartReminders(v) } })
            SwitchRow(stringResource(R.string.quiet_hours), stringResource(R.string.quiet_hours_hint), s.quietEnabled, { v -> sv.update { setQuiet(v, s.quietStart, s.quietEnd) } })
            if (s.quietEnabled) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(s.quietStart to R.string.quiet_from, s.quietEnd to R.string.quiet_to).forEachIndexed { i, (v, label) ->
                    Column(Modifier.weight(1f).clip(CircleShape).background(c.background).clickable { quietPick = i }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(label), color = c.textSecondary, fontSize = 12.sp)
                        Text(formatMinuteOfDay(v), color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }
        }
    }

    if (adding) ReminderDialog(null, onDismiss = { adding = false }, onDelete = null) { h, m, d -> vm.add(h, m, d) }
    editing?.let { r ->
        ReminderDialog(r, onDismiss = { editing = null }, onDelete = { vm.delete(r) }) { h, m, d -> vm.edit(r) { it.copy(hour = h, minute = m, daysMask = d, enabled = true) } }
    }
    quietPick?.let { i ->
        val cur = if (i == 0) s.quietStart else s.quietEnd
        TimeDialog(cur / 60, cur % 60, { quietPick = null }) { h, m ->
            val v = h * 60 + m
            sv.update { if (i == 0) setQuiet(true, v, s.quietEnd) else setQuiet(true, s.quietStart, v) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderDialog(r: ReminderEntity?, onDismiss: () -> Unit, onDelete: (() -> Unit)?, onOk: (Int, Int, Int) -> Unit) {
    val st = rememberTimePickerState(r?.hour ?: 20, r?.minute ?: 0, true)
    var mask by remember { mutableIntStateOf(r?.daysMask ?: 127) }
    val c = MoodTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TimePicker(st)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    DayOfWeek.entries.forEach { d ->
                        val on = (mask shr (d.value - 1)) and 1 == 1
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(if (on) c.accent else c.card).clickable { mask = mask xor (1 shl (d.value - 1)) },
                            contentAlignment = Alignment.Center,
                        ) { Text(weekdayShort(d).take(2), fontSize = 12.sp, color = if (on) Color.White else c.textSecondary) }
                    }
                }
            }
        },
        confirmButton = { TextButton({ if (mask != 0) { onOk(st.hour, st.minute, mask); onDismiss() } }) { Text(stringResource(R.string.ok)) } },
        dismissButton = {
            Row {
                if (onDelete != null) IconButton({ onDelete(); onDismiss() }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
                TextButton(onDismiss) { Text(stringResource(R.string.common_cancel)) }
            }
        },
    )
}
