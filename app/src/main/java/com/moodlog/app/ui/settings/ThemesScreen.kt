package com.moodlog.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.domain.DEFAULT_THEME_ID
import com.moodlog.app.ui.components.ColorPickerDialog
import com.moodlog.app.ui.components.ConfirmDialog
import com.moodlog.app.ui.components.GlossyCard
import com.moodlog.app.ui.components.ScreenScaffold
import com.moodlog.app.ui.components.SectionLabel
import com.moodlog.app.ui.theme.AppThemeSpec
import com.moodlog.app.ui.theme.AppThemes
import com.moodlog.app.ui.theme.CustomTheme
import com.moodlog.app.ui.theme.CustomThemes
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.ui.theme.ThemeGroup
import com.moodlog.app.ui.theme.themedBackground
import com.moodlog.app.ui.theme.toSpec

/** «Больше → Темы»: Liquid Glass (по умолчанию) + подтемы, классические, светлые и свои. Выбор сохраняется в DataStore. */
@Composable
fun ThemesScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val s by vm.settings.collectAsStateWithLifecycle()
    val customs = remember(s.customThemesJson) { CustomThemes.decode(s.customThemesJson) }
    var editor by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<CustomTheme?>(null) }

    ScreenScaffold(stringResource(R.string.themes_title), onBack) {
        ThemeGroup.entries.filter { it != ThemeGroup.CUSTOM }.forEach { g ->
            SectionLabel(stringResource(g.titleRes))
            AppThemes.all.filter { it.group == g }.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { t -> ThemeTile(t, s.appThemeId == t.id, Modifier.weight(1f), { vm.update { setAppTheme(t.id) } }) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        SectionLabel(stringResource(ThemeGroup.CUSTOM.titleRes))
        customs.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { t ->
                    ThemeTile(t.toSpec(), s.appThemeId == t.id, Modifier.weight(1f), { vm.update { setAppTheme(t.id) } }, onDelete = { toDelete = t })
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        GlossyCard(Modifier.fillMaxWidth(), onClick = { editor = true }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(Icons.Filled.Add, null, tint = c.accent)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.theme_create), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (editor) CustomThemeDialog(
        onDismiss = { editor = false },
        onSave = { t ->
            editor = false
            val json = CustomThemes.encode(customs + t)
            vm.update { saveCustomThemes(json, t.id) }
        },
    )
    toDelete?.let { t ->
        ConfirmDialog(stringResource(R.string.theme_delete_confirm, t.name), onDismiss = { toDelete = null }) {
            val json = CustomThemes.encode(customs.filterNot { it.id == t.id })
            val selected = if (s.appThemeId == t.id) DEFAULT_THEME_ID else null
            vm.update { saveCustomThemes(json, selected) }
        }
    }
}

/** Плитка-превью темы: свой фон, мини-карточка, название; галочка у выбранной. */
@Composable
private fun ThemeTile(spec: AppThemeSpec, selected: Boolean, modifier: Modifier, onClick: () -> Unit, onDelete: (() -> Unit)? = null) {
    val col = remember(spec) { spec.toColors() }
    val shape = RoundedCornerShape(22.dp)
    val name = spec.customName ?: stringResource(spec.nameRes)
    Box(
        modifier.height(104.dp).clip(shape).themedBackground(col)
            .border(if (selected) 2.5.dp else 1.dp, if (selected) col.accent else Color.White.copy(alpha = 0.25f), shape)
            .clickable(onClick = onClick),
    ) {
        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                Modifier.fillMaxWidth().padding(end = if (onDelete != null) 26.dp else 0.dp).height(36.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (col.glass) Color.White.copy(alpha = if (col.isDark) 0.14f else 0.6f) else col.card)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(16.dp).clip(CircleShape).background(col.accent))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.height(6.dp).weight(1f).clip(CircleShape).background(col.textSecondary.copy(alpha = 0.5f)))
            }
            Text(name, color = col.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(end = 26.dp))
        }
        if (selected) Box(
            Modifier.align(Alignment.BottomEnd).padding(8.dp).size(20.dp).clip(CircleShape).background(col.accent),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
        if (onDelete != null) Box(
            Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)).clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Close, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
    }
}

@Composable
private fun CustomThemeDialog(onDismiss: () -> Unit, onSave: (CustomTheme) -> Unit) {
    val defName = stringResource(R.string.theme_default_custom_name)
    var name by remember { mutableStateOf(defName) }
    var dark by remember { mutableStateOf(true) }
    var glass by remember { mutableStateOf(true) }
    var accent by remember { mutableIntStateOf(0xFF6EA8FF.toInt()) }
    var bg by remember { mutableIntStateOf(0xFF0A1330.toInt()) }
    var bgTouched by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf(0) } // 0 = нет, 1 = акцент, 2 = фон
    val id = remember { "custom_${System.currentTimeMillis()}" }
    val preview = CustomTheme(id, name.ifBlank { defName }, dark, glass, accent, bg)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.theme_create)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it.take(24) }, singleLine = true, label = { Text(stringResource(R.string.theme_custom_name)) }, modifier = Modifier.fillMaxWidth())
                ToggleLine(stringResource(R.string.theme_custom_dark), dark) {
                    dark = it
                    if (!bgTouched) bg = if (it) 0xFF0A1330.toInt() else 0xFFEAF3FF.toInt()
                }
                ToggleLine(stringResource(R.string.theme_custom_glass), glass) { glass = it }
                ColorLine(stringResource(R.string.theme_custom_accent), accent) { pick = 1 }
                ColorLine(stringResource(R.string.theme_custom_bg), bg) { pick = 2 }
                ThemeTile(preview.toSpec(), false, Modifier.fillMaxWidth(), {})
            }
        },
        confirmButton = { TextButton(onClick = { onSave(preview) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
    if (pick != 0) ColorPickerDialog(
        initial = if (pick == 1) accent else bg,
        onDismiss = { pick = 0 },
        onPick = { if (pick == 1) accent = it else { bg = it; bgTouched = true } },
    )
}

@Composable
private fun ToggleLine(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
private fun ColorLine(title: String, color: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(color)).border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape))
    }
}
