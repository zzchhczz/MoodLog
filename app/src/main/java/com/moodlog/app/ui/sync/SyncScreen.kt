package com.moodlog.app.ui.sync

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.sync.SyncMode
import com.moodlog.app.sync.SyncProtocol
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun SyncScreen(onBack: () -> Unit, vm: SyncViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val d = vm.draft
    val running by vm.running.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    var showPass by remember { mutableStateOf(false) }
    var showPassphrase by remember { mutableStateOf(false) }
    var askFirst by remember { mutableStateOf(false) }
    var askEncOff by remember { mutableStateOf(false) }
    val ok = Color(0xFF85C48A)

    ScreenScaffold(
        stringResource(R.string.sync_title), onBack,
        trailing = { TextButton(onClick = vm::save, enabled = vm.dirty) { Text(stringResource(R.string.sync_save)) } },
    ) {
        Text(stringResource(R.string.sync_hint), color = c.textSecondary, fontSize = 14.sp)

        SectionLabel(stringResource(R.string.sync_protocol))
        GlossyCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SyncProtocol.values().forEach { p ->
                        FilterChip(selected = d.protocol == p, onClick = { vm.setProtocol(p) }, label = { Text(p.label) })
                    }
                }
                if (d.protocol == SyncProtocol.FTP) Text(stringResource(R.string.sync_ftp_warn), color = c.accent, fontSize = 13.sp)
            }
        }

        GlossyCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(d.host, { v -> vm.update { it.copy(host = v) } }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.sync_host)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                OutlinedTextField(if (d.port == 0) "" else d.port.toString(), { v -> vm.update { it.copy(port = v.filter(Char::isDigit).take(5).toIntOrNull() ?: 0) } },
                    Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.sync_port)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(d.user, { v -> vm.update { it.copy(user = v) } }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.sync_user)) })
                OutlinedTextField(d.password, { v -> vm.update { it.copy(password = v) } }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.sync_password)) },
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton({ showPass = !showPass }) {
                            Icon(if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, stringResource(R.string.sync_show_password))
                        }
                    })
                OutlinedTextField(d.remoteDir, { v -> vm.update { it.copy(remoteDir = v) } }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.sync_dir)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                GlossyButton(
                    stringResource(if (vm.testing) R.string.sync_testing else R.string.sync_test), { vm.test() },
                    Modifier.fillMaxWidth(), enabled = !vm.testing && d.isConfigured,
                )
                vm.testResult?.let { (good, msg) -> Text(msg, color = if (good) ok else c.accent, fontSize = 14.sp) }
                if (d.protocol == SyncProtocol.SFTP) {
                    TextButton(onClick = vm::forgetHostKey) { Text(stringResource(R.string.sync_forget_key)) }
                }
            }
        }

        SectionLabel(stringResource(R.string.sync_security))
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            Column {
                SwitchRow(stringResource(R.string.sync_encrypt), stringResource(R.string.sync_encrypt_hint), d.encrypt, { on ->
                    if (!on) askEncOff = true else vm.update { it.copy(encrypt = true) }
                })
                if (d.encrypt) Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(d.passphrase, { v -> vm.update { it.copy(passphrase = v) } }, Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text(stringResource(R.string.sync_passphrase)) },
                        visualTransformation = if (showPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton({ showPassphrase = !showPassphrase }) {
                                Icon(if (showPassphrase) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, stringResource(R.string.sync_show_password))
                            }
                        })
                    Text(stringResource(R.string.sync_pass_warn), color = c.accent, fontSize = 13.sp)
                }
            }
        }

        SectionLabel(stringResource(R.string.sync_auto))
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            Column {
                SwitchRow(stringResource(R.string.sync_auto_save), null, d.autoOnSave, { v -> vm.update { it.copy(autoOnSave = v) } })
                SwitchRow(stringResource(R.string.sync_auto_launch), null, d.autoOnLaunch, { v -> vm.update { it.copy(autoOnLaunch = v) } })
                SwitchRow(stringResource(R.string.sync_periodic), null, d.periodic, { v -> vm.update { it.copy(periodic = v) } })
                if (d.periodic) Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(6, 12, 24).forEach { h ->
                        FilterChip(selected = d.periodHours == h, onClick = { vm.update { it.copy(periodHours = h) } },
                            label = { Text(stringResource(R.string.sync_every_h, h)) })
                    }
                }
                SwitchRow(stringResource(R.string.sync_wifi), null, d.wifiOnly, { v -> vm.update { it.copy(wifiOnly = v) } })
            }
        }

        GlossyCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (running) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.sync_running), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    if (status.lastSyncAt > 0) stringResource(R.string.sync_last, DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(status.lastSyncAt)))
                    else stringResource(R.string.sync_never),
                    color = c.textPrimary, fontSize = 15.sp,
                )
                status.lastError?.let { Text(stringResource(R.string.sync_error, it), color = c.accent, fontSize = 14.sp) }
                if (status.lastError == null) status.lastInfo?.let { Text(it, color = c.textSecondary, fontSize = 13.sp) }
                GlossyButton(
                    stringResource(R.string.sync_now),
                    { if (status.lastSyncAt == 0L) askFirst = true else vm.syncNow(SyncMode.MERGE) },
                    Modifier.fillMaxWidth(), enabled = !running && d.isConfigured && (!d.encrypt || d.passphrase.isNotEmpty()),
                )
            }
        }
    }

    if (askFirst) AlertDialog(
        onDismissRequest = { askFirst = false },
        title = { Text(stringResource(R.string.sync_first_title)) },
        text = { Text(stringResource(R.string.sync_first_text)) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton({ askFirst = false; vm.syncNow(SyncMode.DOWNLOAD) }) { Text(stringResource(R.string.sync_first_download)) }
                TextButton({ askFirst = false; vm.syncNow(SyncMode.MERGE) }) { Text(stringResource(R.string.sync_first_merge)) }
                TextButton({ askFirst = false }) { Text(stringResource(R.string.sync_cancel)) }
            }
        },
    )
    if (askEncOff) AlertDialog(
        onDismissRequest = { askEncOff = false },
        title = { Text(stringResource(R.string.sync_enc_off_title)) },
        text = { Text(stringResource(R.string.sync_enc_off_text)) },
        confirmButton = { TextButton({ askEncOff = false; vm.update { it.copy(encrypt = false) } }) { Text(stringResource(R.string.sync_enc_off_ok)) } },
        dismissButton = { TextButton({ askEncOff = false }) { Text(stringResource(R.string.sync_cancel)) } },
    )
}
