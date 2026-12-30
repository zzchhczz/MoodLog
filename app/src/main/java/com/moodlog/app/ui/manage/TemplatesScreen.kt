package com.moodlog.app.ui.manage

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.data.db.NoteTemplateEntity
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme

@Composable
fun TemplatesScreen(onBack: () -> Unit, vm: TemplatesViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val list by vm.templates.collectAsStateWithLifecycle()
    var edit by remember { mutableStateOf<NoteTemplateEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf<NoteTemplateEntity?>(null) }
    ScreenScaffold(stringResource(R.string.templates_title), onBack) {
        Text(stringResource(R.string.templates_hint), color = c.textSecondary, fontSize = 13.sp)
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            ReorderableList(list, { it.id }, 68.dp, onMove = vm::move) { t, handle ->
                Row(Modifier.fillMaxSize().clickable { edit = t }.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    DragHandleIcon(handle)
                    Column(Modifier.weight(1f)) {
                        Text(t.title, color = c.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(t.body.replace('\n', ' '), color = c.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton({ del = t }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete), tint = c.textSecondary) }
                }
            }
        }
        GlossyButton(stringResource(R.string.template_add), { adding = true }, Modifier.fillMaxWidth())
    }
    if (adding || edit != null) {
        val t = edit
        var title by remember(t?.id) { mutableStateOf(t?.title ?: "") }
        var body by remember(t?.id) { mutableStateOf(t?.body ?: "") }
        AlertDialog(
            onDismissRequest = { adding = false; edit = null },
            title = { Text(stringResource(if (t == null) R.string.template_add else R.string.template_edit)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, singleLine = true, label = { Text(stringResource(R.string.template_name)) })
                    OutlinedTextField(body, { body = it }, minLines = 4, maxLines = 8, label = { Text(stringResource(R.string.template_text)) })
                }
            },
            confirmButton = {
                TextButton({
                    if (title.isNotBlank()) { if (t == null) vm.add(title, body) else vm.update(t, title, body); adding = false; edit = null }
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton({ adding = false; edit = null }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
    del?.let { t -> ConfirmDialog(stringResource(R.string.template_delete_text, t.title), { del = null }) { vm.delete(t) } }
}

/** Полноэкранный редактор заметки: вставка шаблона в текст. Результат возвращается через [onDone]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(initial: String, onClose: () -> Unit, onDone: (String) -> Unit, vm: TemplatesViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val templates by vm.templates.collectAsStateWithLifecycle()
    var text by remember { mutableStateOf(initial) }
    var sheet by remember { mutableStateOf(false) }
    ScreenScaffold(stringResource(R.string.note_editor_title), onClose, trailing = {
        TextButton({ onDone(text) }) { Text(stringResource(R.string.done), color = c.accent, fontWeight = FontWeight.Bold) }
    }) {
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().heightIn(min = 280.dp), placeholder = { Text(stringResource(R.string.note_hint)) })
        GlossyButton(stringResource(R.string.note_pick_template), { sheet = true }, Modifier.fillMaxWidth())
    }
    if (sheet) ModalBottomSheet(onDismissRequest = { sheet = false }) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.note_pick_template), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            templates.forEach { t ->
                Text(
                    t.title, Modifier.fillMaxWidth().clickable { text = if (text.isBlank()) t.body else text.trimEnd() + "\n\n" + t.body; sheet = false }.padding(vertical = 12.dp),
                    fontSize = 16.sp,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
