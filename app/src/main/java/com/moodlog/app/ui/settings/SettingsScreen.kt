package com.moodlog.app.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.domain.TimeFormat
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.AppLocale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> Chips(items: List<Pair<T, Int>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (v, r) -> FilterChip(selected == v, { onSelect(v) }, { Text(stringResource(r)) }) }
    }
}

@Composable
fun SettingsScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val s by vm.settings.collectAsStateWithLifecycle()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var langMenu by remember { mutableStateOf(false) }
    val langs = listOf(AppLocale.SYSTEM to R.string.lang_system, "ru" to R.string.lang_ru, "en" to R.string.lang_en)
    val currentLang = AppLocale.currentSetting() // источник правды — AppCompat / системная настройка языка приложения
    ScreenScaffold(stringResource(R.string.settings_title), onBack) {
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp)) {
            Text(stringResource(R.string.first_day), Modifier.padding(horizontal = 16.dp), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
            Chips(listOf(1 to R.string.day_mon, 6 to R.string.day_sat, 7 to R.string.day_sun), s.firstDayOfWeek) { v -> vm.update { setFirstDay(v) } }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.time_format), Modifier.padding(horizontal = 16.dp), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
            Chips(listOf(TimeFormat.SYSTEM to R.string.tf_system, TimeFormat.H12 to R.string.tf_12, TimeFormat.H24 to R.string.tf_24), s.timeFormat) { v -> vm.update { setTimeFormat(v) } }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.language), Modifier.padding(horizontal = 16.dp), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
            Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                OutlinedButton({ langMenu = true }) { Text(stringResource(langs.firstOrNull { it.first == currentLang }?.second ?: R.string.lang_system)) }
                DropdownMenu(langMenu, { langMenu = false }) {
                    langs.forEach { (k, r) -> DropdownMenuItem({ Text(stringResource(r)) }, { langMenu = false; vm.update { setLanguage(k) }; AppLocale.apply(ctx, k) }) }
                }
            }
            Text(stringResource(R.string.language_note), Modifier.padding(horizontal = 16.dp), color = c.textSecondary, fontSize = 12.sp)
        }
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            SwitchRow(stringResource(R.string.vibration), null, s.vibration, { v -> vm.update { setVibration(v) } })
            SwitchRow(stringResource(R.string.sounds), stringResource(R.string.sounds_hint), s.sounds, { v -> vm.update { setSounds(v) } })
            SwitchRow(stringResource(R.string.animations), stringResource(R.string.animations_hint), s.animations, { v -> vm.update { setAnimations(v) } })
        }
    }
}
