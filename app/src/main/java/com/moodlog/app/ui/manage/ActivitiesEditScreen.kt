package com.moodlog.app.ui.manage

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.data.db.ActivityEntity
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme

@Composable
private fun IconPickerDialog(current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val c = MoodTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(stringResource(R.string.act_pick_icon)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ActivityIconKeys.chunked(5).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { k ->
                            Box(
                                Modifier.size(44.dp).clip(CircleShape).background(c.card).border(if (k == current) 2.dp else 0.dp, c.accent, CircleShape)
                                    .clickable { onPick(k); onDismiss() },
                                contentAlignment = Alignment.Center,
                            ) { Icon(activityIcon(k), null, tint = c.textPrimary) }
                        }
                    }
                }
            }
        },
        confirmButton = {}, dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

/** Диалог добавления/правки группы: ввод + чипы существующих групп. */
@Composable
private fun GroupDialog(initial: String, groups: List<String>, onDismiss: () -> Unit, onOk: (String?) -> Unit) {
    var v by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(stringResource(R.string.act_group)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(v, { v = it }, singleLine = true, label = { Text(stringResource(R.string.act_group_name)) })
                groups.forEach { g -> AssistChip(onClick = { v = g }, label = { Text(g) }) }
            }
        },
        confirmButton = { TextButton({ onOk(v.ifBlank { null }); onDismiss() }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

@Composable
fun ActivitiesEditScreen(onBack: () -> Unit, vm: ActivitiesEditViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val list by vm.activities.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    var rename by remember { mutableStateOf<ActivityEntity?>(null) }
    var icon by remember { mutableStateOf<ActivityEntity?>(null) }
    var group by remember { mutableStateOf<ActivityEntity?>(null) }
    var del by remember { mutableStateOf<ActivityEntity?>(null) }
    val groups = list.mapNotNull { it.groupKey }.distinct()

    ScreenScaffold(stringResource(R.string.edit_acts_title), onBack, trailing = {
        IconButton({ adding = true }) { Icon(Icons.Filled.Add, stringResource(R.string.act_add), tint = c.accent) }
    }) {
        Text(stringResource(R.string.acts_hint), color = c.textSecondary, fontSize = 13.sp)
        if (list.isEmpty()) Text(stringResource(R.string.acts_empty), color = c.textSecondary)
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            ReorderableList(list, { it.id }, 64.dp, onMove = vm::move) { a, handle ->
                var menu by remember { mutableStateOf(false) }
                Row(Modifier.fillMaxSize().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    DragHandleIcon(handle)
                    IconCircle(activityIcon(a.iconKey), c.accent, 38.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.name, color = c.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        a.groupKey?.let { Text(it, color = c.textSecondary, fontSize = 12.sp, maxLines = 1) }
                    }
                    IconButton({ vm.favorite(a) }) {
                        Icon(if (a.favorite) Icons.Filled.Star else Icons.Filled.StarBorder, stringResource(R.string.act_favorite), tint = if (a.favorite) com.moodlog.app.ui.theme.MoodLogPalette.Yellow else c.textSecondary)
                    }
                    Box {
                        IconButton({ menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more_menu), tint = c.textSecondary) }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem({ Text(stringResource(R.string.act_rename)) }, { menu = false; rename = a })
                            DropdownMenuItem({ Text(stringResource(R.string.act_pick_icon)) }, { menu = false; icon = a })
                            DropdownMenuItem({ Text(stringResource(R.string.act_group)) }, { menu = false; group = a })
                            DropdownMenuItem({ Text(stringResource(R.string.delete)) }, { menu = false; del = a })
                        }
                    }
                }
            }
        }
    }
    if (adding) {
        var name by remember { mutableStateOf("") }
        var key by remember { mutableStateOf("star") }
        AlertDialog(
            onDismissRequest = { adding = false }, title = { Text(stringResource(R.string.act_add)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(stringResource(R.string.act_name)) })
                    ActivityIconKeys.chunked(6).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { k ->
                                Box(Modifier.size(38.dp).clip(CircleShape).border(if (k == key) 2.dp else 0.dp, c.accent, CircleShape).clickable { key = k }, contentAlignment = Alignment.Center) {
                                    Icon(activityIcon(k), null, tint = c.textPrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ if (name.isNotBlank()) { vm.add(name, key, null); adding = false } }) { Text(stringResource(R.string.ok)) } },
            dismissButton = { TextButton({ adding = false }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
    rename?.let { a -> TextInputDialog(stringResource(R.string.act_rename), a.name, onDismiss = { rename = null }) { vm.rename(a, it); rename = null } }
    icon?.let { a -> IconPickerDialog(a.iconKey, { icon = null }) { vm.icon(a, it) } }
    group?.let { a -> GroupDialog(a.groupKey ?: "", groups, { group = null }) { vm.group(a, it) } }
    del?.let { a -> ConfirmDialog(stringResource(R.string.act_delete_text, a.name), { del = null }) { vm.delete(a) } }
}
