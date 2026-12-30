package com.moodlog.app.ui.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.domain.CustomFont
import com.moodlog.app.domain.CustomFonts
import com.moodlog.app.domain.ThemeMode
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.AppFonts
import com.moodlog.app.ui.theme.MoodTheme
import kotlinx.coroutines.launch

@Composable
fun FontScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val s by vm.settings.collectAsStateWithLifecycle()
    val customs = remember(s.customFontsJson) { CustomFonts.decode(s.customFontsJson) }
    var scale by remember(s.fontScale) { mutableFloatStateOf(s.fontScale) }
    var toDelete by remember { mutableStateOf<CustomFont?>(null) }
    var importFailed by remember { mutableStateOf(false) }

    // Шрифт может лежать где угодно (часто тип «application/octet-stream»), поэтому разрешаем любой файл и проверяем содержимое.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val f = vm.fontStorage.import(uri)
            if (f == null) importFailed = true
            else { importFailed = false; vm.update { saveCustomFonts(CustomFonts.encode(customs + f), AppFonts.customKey(f.id)) } }
        }
    }

    @Composable
    fun FontRow(key: String, title: String, onDelete: (() -> Unit)? = null) {
        val family = remember(key, s.customFontsJson) { AppFonts.familyFor(key, s.customFontsJson, ctx.filesDir) }
        Row(Modifier.fillMaxWidth().clickable { vm.update { setFont(key) } }.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(s.fontKey == key, { vm.update { setFont(key) } })
            Text(title, Modifier.weight(1f), color = c.textPrimary, fontSize = 18.sp, fontFamily = family, maxLines = 1)
            if (onDelete != null) IconButton(onDelete) { Icon(Icons.Filled.Delete, stringResource(R.string.delete), tint = c.textSecondary) }
        }
    }

    val activeFamily = remember(s.fontKey, s.customFontsJson) { AppFonts.familyFor(s.fontKey, s.customFontsJson, ctx.filesDir) }
    ScreenScaffold(stringResource(R.string.font_title), onBack) {
        SectionLabel(stringResource(R.string.font_builtin))
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            AppFonts.builtIn.forEach { f -> FontRow(f.key, f.name ?: stringResource(R.string.font_default)) }
        }
        SectionLabel(stringResource(R.string.font_custom))
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            customs.forEach { f -> FontRow(AppFonts.customKey(f.id), f.name) { toDelete = f } }
            SettingRow(Icons.Filled.Add, c.accent, stringResource(R.string.font_import), stringResource(R.string.font_import_hint), {
                vm.lock.expectReturn(); picker.launch(arrayOf("*/*"))
            })
            if (importFailed) Text(stringResource(R.string.font_import_failed), Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = c.accent, fontSize = 13.sp)
        }
        GlossyCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.font_size), color = c.textPrimary, fontSize = 16.sp)
            Slider(scale, { scale = it }, valueRange = 0.85f..1.3f, onValueChangeFinished = { vm.update { setFontScale(scale) } })
            Text(stringResource(R.string.font_sample), color = c.textSecondary, fontFamily = activeFamily)
        }
    }
    toDelete?.let { f ->
        ConfirmDialog(stringResource(R.string.font_delete_text, f.name), { toDelete = null }) {
            vm.fontStorage.delete(f)
            val wasSelected = s.fontKey == AppFonts.customKey(f.id)
            vm.update { saveCustomFonts(CustomFonts.encode(customs - f), if (wasSelected) "default" else null) }
        }
    }
}

@Composable
fun ColorModeScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val s by vm.settings.collectAsStateWithLifecycle()
    val modes = listOf(ThemeMode.SYSTEM to R.string.mode_system, ThemeMode.LIGHT to R.string.mode_light, ThemeMode.DARK to R.string.mode_dark, ThemeMode.AMOLED to R.string.mode_amoled)
    ScreenScaffold(stringResource(R.string.color_mode_title), onBack) {
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            modes.forEach { (m, r) ->
                Row(Modifier.fillMaxWidth().clickable { vm.update { setThemeMode(m) } }.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(s.themeMode == m, { vm.update { setThemeMode(m) } })
                    Text(stringResource(r), color = c.textPrimary, fontSize = 17.sp)
                }
            }
        }
        Text(stringResource(R.string.color_mode_note), color = c.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 8.dp))
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            val ok = Build.VERSION.SDK_INT >= 31
            SwitchRow(stringResource(R.string.material_you), stringResource(if (ok) R.string.material_you_hint else R.string.material_you_unavailable), s.dynamicColor && ok, { v -> vm.update { setDynamicColor(v) } }, enabled = ok)
        }
    }
}
