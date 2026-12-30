package com.moodlog.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.domain.DockAddMode
import com.moodlog.app.domain.DockSettings
import com.moodlog.app.domain.DockStyle
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.navigation.Routes
import com.moodlog.app.ui.theme.MoodTheme

/** «Больше → Нижняя панель»: живой предпросмотр и все настройки дока. Изменения применяются сразу. */
@Composable
fun DockScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val s by vm.settings.collectAsStateWithLifecycle()
    val d = s.dock
    var previewRoute by remember { mutableStateOf(Routes.ENTRIES) }
    var colorDialog by remember { mutableStateOf(false) }
    fun change(n: DockSettings) = vm.update { setDock(n) }

    // Ползунки двигаются плавно (локальное значение), в настройки пишем при отпускании.
    var opacity by remember(d.opacity) { mutableFloatStateOf(d.opacity) }
    var height by remember(d.heightDp) { mutableFloatStateOf(d.heightDp.toFloat()) }

    ScreenScaffold(stringResource(R.string.dock_title), onBack) {
        // Предпросмотр: настоящая панель, вкладки кликабельны — пилюля скользит.
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp)) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                MoodBottomBar(previewRoute, onTab = { previewRoute = it }, onAdd = {}, dock = d.copy(opacity = opacity, heightDp = height.toInt()), preview = true)
            }
            Text(stringResource(R.string.dock_preview_hint), Modifier.padding(horizontal = 16.dp), color = c.textSecondary, fontSize = 12.sp)
        }

        SectionLabel(stringResource(R.string.dock_style))
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp)) {
            ChipsRow(
                listOf(DockStyle.TRANSPARENT to R.string.dock_style_transparent, DockStyle.GLASS to R.string.dock_style_glass, DockStyle.SOLID to R.string.dock_style_solid),
                d.style,
            ) { change(d.copy(style = it)) }
            if (d.style != DockStyle.TRANSPARENT) {
                Text(stringResource(R.string.dock_opacity), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
                Slider(opacity, { opacity = it }, Modifier.padding(horizontal = 16.dp), valueRange = 0.1f..1f, onValueChangeFinished = { change(d.copy(opacity = opacity)) })
            }
            Text(stringResource(R.string.dock_height), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
            Slider(
                height, { height = it }, Modifier.padding(horizontal = 16.dp),
                valueRange = DockSettings.MIN_HEIGHT.toFloat()..DockSettings.MAX_HEIGHT.toFloat(),
                onValueChangeFinished = { change(d.copy(heightDp = height.toInt())) },
            )
        }

        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            SwitchRow(stringResource(R.string.dock_floating), stringResource(R.string.dock_floating_hint), d.floating, { change(d.copy(floating = it)) })
            SwitchRow(stringResource(R.string.dock_labels), null, d.labels, { change(d.copy(labels = it)) })
        }

        SectionLabel(stringResource(R.string.dock_add))
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp)) {
            ChipsRow(
                listOf(DockAddMode.RAISED to R.string.dock_add_raised, DockAddMode.INLINE to R.string.dock_add_inline, DockAddMode.HIDDEN to R.string.dock_add_hidden),
                d.addMode,
            ) { change(d.copy(addMode = it)) }
        }

        SectionLabel(stringResource(R.string.dock_pill))
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp)) {
            ChipsRow(listOf(false to R.string.dock_pill_theme, true to R.string.dock_pill_custom), d.pillColor != 0) { custom ->
                if (custom) colorDialog = true else change(d.copy(pillColor = 0))
            }
            if (d.pillColor != 0) Box(
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(36.dp).clip(CircleShape)
                    .background(Color(d.pillColor)).border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape).clickable { colorDialog = true },
            )
        }

        OutlinedButton({ change(DockSettings()) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.dock_reset)) }
    }
    if (colorDialog) ColorPickerDialog(if (d.pillColor != 0) d.pillColor else c.navPill.toArgb(),
        { colorDialog = false }, { change(d.copy(pillColor = it)) })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ChipsRow(items: List<Pair<T, Int>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        items.forEach { (v, r) -> FilterChip(selected == v, { onSelect(v) }, { Text(stringResource(r), maxLines = 1) }) }
    }
}
