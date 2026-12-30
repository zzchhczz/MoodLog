package com.moodlog.app.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.moodlog.app.R
import com.moodlog.app.data.backup.BackupManager
import com.moodlog.app.data.backup.ExportFormat
import com.moodlog.app.data.backup.ExportManager
import com.moodlog.app.security.LockState
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class DataViewModel @Inject constructor(val backup: BackupManager, val export: ExportManager, val lock: LockState) : ViewModel()

@Composable
fun BackupScreen(onBack: () -> Unit, vm: DataViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val okSave = stringResource(R.string.backup_saved)
    val okRestore = stringResource(R.string.backup_restored)
    val fail = stringResource(R.string.backup_failed)
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch { busy = true; status = if (vm.backup.export(uri).isSuccess) okSave else fail; busy = false }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { busy = true; status = vm.backup.restore(uri).fold({ String.format(okRestore, it) }, { fail }); busy = false }
    }
    ScreenScaffold(stringResource(R.string.backup_title), onBack) {
        Text(stringResource(R.string.backup_hint), color = c.textSecondary, fontSize = 14.sp)
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            SettingRow(Icons.Filled.FileUpload, c.accent, stringResource(R.string.backup_create), stringResource(R.string.backup_create_hint), {
                if (!busy) { vm.lock.expectReturn(); save.launch("moodlog_backup_${LocalDate.now()}.zip") }
            })
            SettingRow(Icons.Filled.FileDownload, c.textSecondary, stringResource(R.string.backup_restore), stringResource(R.string.backup_restore_hint), {
                if (!busy) { vm.lock.expectReturn(); restore.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
            })
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        status?.let { Text(it, color = c.textPrimary) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(label: String, day: LocalDate, onPick: (LocalDate) -> Unit, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton({ open = true }, modifier) { Text("$label: ${day.format(DateTimeFormatter.ofPattern("d.MM.yyyy", Locale.ROOT))}") }
    if (open) {
        val st = rememberDatePickerState(day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = { TextButton({ st.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }; open = false }) { Text(stringResource(R.string.ok)) } },
            dismissButton = { TextButton({ open = false }) { Text(stringResource(R.string.common_cancel)) } },
        ) { DatePicker(st) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(onBack: () -> Unit, vm: DataViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var from by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1)) }
    var to by remember { mutableStateOf(LocalDate.now()) }
    var format by remember { mutableStateOf(ExportFormat.CSV) }
    var busy by remember { mutableStateOf(false) }
    var empty by remember { mutableStateOf(false) }
    ScreenScaffold(stringResource(R.string.export_title), onBack) {
        GlossyCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.export_period), color = c.textPrimary, fontSize = 16.sp)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip({ from = LocalDate.now().withDayOfMonth(1); to = LocalDate.now() }, { Text(stringResource(R.string.period_month)) })
                AssistChip({ from = LocalDate.now().withDayOfYear(1); to = LocalDate.now() }, { Text(stringResource(R.string.period_year)) })
                AssistChip({ from = LocalDate.of(2000, 1, 1); to = LocalDate.now() }, { Text(stringResource(R.string.period_all)) })
            }
            DateField(stringResource(R.string.period_from), from, { from = it; if (to.isBefore(it)) to = it }, Modifier.fillMaxWidth())
            DateField(stringResource(R.string.period_to), to, { to = it; if (from.isAfter(it)) from = it }, Modifier.fillMaxWidth())
        }
        GlossyCard(Modifier.fillMaxWidth()) {
            ExportFormat.entries.forEach { f ->
                Row(Modifier.fillMaxWidth().clickable { format = f }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(format == f, { format = f })
                    Text(f.name, color = c.textPrimary)
                }
            }
        }
        GlossyButton(stringResource(R.string.export_share), {
            if (busy) return@GlossyButton
            scope.launch {
                busy = true; empty = false
                val file = vm.export.create(from.toEpochDay(), to.toEpochDay(), format)
                busy = false
                if (file == null) { empty = true; return@launch }
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
                val send = Intent(Intent.ACTION_SEND).setType(format.mime).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                vm.lock.expectReturn()
                ctx.startActivity(Intent.createChooser(send, ctx.getString(R.string.export_share)))
            }
        }, Modifier.fillMaxWidth(), enabled = !busy)
        if (empty) Text(stringResource(R.string.export_empty), color = c.accent)
    }
}
