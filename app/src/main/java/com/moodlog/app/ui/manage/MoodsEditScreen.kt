package com.moodlog.app.ui.manage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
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
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.data.repo.MoodEditRepository
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.domain.MoodPalettes
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.settings.SettingsViewModel
import com.moodlog.app.ui.theme.MoodTheme

@Composable
private fun MoodIcon(m: MoodLevelEntity, style: FaceStyle, size: androidx.compose.ui.unit.Dp = 44.dp) {
    if (m.emoji != null) Box(Modifier.size(size), contentAlignment = Alignment.Center) { Text(m.emoji, fontSize = (size.value * 0.7f).sp) }
    else MoodFace(m.level, Color(m.colorArgb), Modifier.size(size), style)
}

@Composable
fun MoodsEditScreen(onBack: () -> Unit, onColors: () -> Unit, vm: MoodsEditViewModel = hiltViewModel(), sv: SettingsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val moods by vm.moods.collectAsStateWithLifecycle()
    val settings by sv.settings.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    var rename by remember { mutableStateOf<MoodLevelEntity?>(null) }
    var emoji by remember { mutableStateOf<MoodLevelEntity?>(null) }
    var color by remember { mutableStateOf<MoodLevelEntity?>(null) }
    var del by remember { mutableStateOf<MoodLevelEntity?>(null) }
    var adding by remember { mutableStateOf(false) }

    ScreenScaffold(stringResource(R.string.edit_moods_title), onBack) {
        Row(Modifier.fillMaxWidth().clip(CircleShape).background(c.card).padding(4.dp)) {
            listOf(R.string.tab_moods, R.string.tab_emoji).forEachIndexed { i, r ->
                Box(
                    Modifier.weight(1f).clip(CircleShape).background(if (tab == i) c.accent else Color.Transparent).clickable { tab = i }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(r), color = if (tab == i) Color.White else c.textSecondary, fontWeight = FontWeight.SemiBold) }
            }
        }
        if (tab == 0) {
            Text(stringResource(R.string.moods_hint, MoodEditRepository.MIN, MoodEditRepository.MAX), color = c.textSecondary, fontSize = 13.sp)
            GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
                moods.forEachIndexed { i, m ->
                    var menu by remember { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        MoodIcon(m, settings.faceStyle)
                        Spacer(Modifier.width(14.dp))
                        Text(m.name, Modifier.weight(1f), color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more_menu), tint = c.textSecondary) }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem({ Text(stringResource(R.string.act_rename)) }, { menu = false; rename = m })
                                DropdownMenuItem({ Text(stringResource(R.string.mood_change_emoji)) }, { menu = false; emoji = m })
                                DropdownMenuItem({ Text(stringResource(R.string.mood_change_color)) }, { menu = false; color = m })
                                DropdownMenuItem({ Text(stringResource(R.string.move_up)) }, { menu = false; vm.move(m, -1) }, enabled = i > 0)
                                DropdownMenuItem({ Text(stringResource(R.string.move_down)) }, { menu = false; vm.move(m, 1) }, enabled = i < moods.lastIndex)
                                DropdownMenuItem({ Text(stringResource(R.string.delete)) }, { menu = false; del = m }, enabled = moods.size > MoodEditRepository.MIN)
                            }
                        }
                    }
                }
                Divider0()
                Row(Modifier.fillMaxWidth().clickable(onClick = onColors).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.mood_change_colors), Modifier.weight(1f), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
                    moods.take(5).forEach { GlossyDot(Color(it.colorArgb), Modifier.padding(start = 4.dp).size(16.dp)) }
                }
            }
            GlossyButton(stringResource(R.string.mood_add), { adding = true }, Modifier.fillMaxWidth(), enabled = moods.size < MoodEditRepository.MAX)
        } else {
            Text(stringResource(R.string.emoji_style_hint), color = c.textSecondary, fontSize = 13.sp)
            GlossyCard(Modifier.fillMaxWidth()) {
                FaceStyle.entries.forEach { st ->
                    Row(
                        Modifier.fillMaxWidth().clickable { sv.update { setFaceStyle(st) } }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(settings.faceStyle == st, { sv.update { setFaceStyle(st) } })
                        Text(stringResource(when (st) { FaceStyle.FILLED -> R.string.face_filled; FaceStyle.OUTLINE -> R.string.face_outline; FaceStyle.BIG_EYES -> R.string.face_big_eyes }), Modifier.weight(1f), color = c.textPrimary)
                        moods.take(5).forEach { MoodFace(it.level, Color(it.colorArgb), Modifier.padding(start = 4.dp).size(30.dp), st) }
                    }
                }
            }
            SectionLabel(stringResource(R.string.emoji_custom))
            GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
                moods.forEach { m ->
                    Row(Modifier.fillMaxWidth().clickable { emoji = m }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        MoodIcon(m, settings.faceStyle, 36.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(m.name, Modifier.weight(1f), color = c.textPrimary)
                        Text(stringResource(R.string.mood_change_emoji), color = c.accent, fontSize = 13.sp)
                    }
                }
            }
        }
    }
    rename?.let { m -> TextInputDialog(stringResource(R.string.act_rename), m.name, onDismiss = { rename = null }) { vm.rename(m, it); rename = null } }
    if (adding) TextInputDialog(stringResource(R.string.mood_add), "", stringResource(R.string.mood_name), onDismiss = { adding = false }) { vm.add(it); adding = false }
    emoji?.let { m ->
        var v by remember(m.id) { mutableStateOf(m.emoji ?: "") }
        AlertDialog(
            onDismissRequest = { emoji = null }, title = { Text(stringResource(R.string.mood_change_emoji)) },
            text = { OutlinedTextField(v, { v = it.take(4) }, singleLine = true, supportingText = { Text(stringResource(R.string.emoji_input_hint)) }) },
            confirmButton = { TextButton({ vm.emoji(m, v); emoji = null }) { Text(stringResource(R.string.ok)) } },
            dismissButton = { TextButton({ vm.emoji(m, null); emoji = null }) { Text(stringResource(R.string.emoji_reset)) } },
        )
    }
    color?.let { m -> ColorPickerDialog(m.colorArgb, { color = null }) { vm.color(m, it) } }
    del?.let { m -> ConfirmDialog(stringResource(R.string.mood_delete_text, m.name), { del = null }) { vm.delete(m) } }
}

@Composable
private fun Divider0() = Box(Modifier.fillMaxWidth().height(1.dp).background(MoodTheme.colors.textSecondary.copy(alpha = 0.15f)))

@Composable
fun ColorsScreen(onBack: () -> Unit, vm: MoodsEditViewModel = hiltViewModel(), sv: SettingsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val moods by vm.moods.collectAsStateWithLifecycle()
    val settings by sv.settings.collectAsStateWithLifecycle()
    var pick by remember { mutableStateOf<MoodLevelEntity?>(null) }
    val names = mapOf("default" to R.string.pal_default, "rainbow" to R.string.pal_rainbow, "pastel" to R.string.pal_pastel, "ocean" to R.string.pal_ocean, "sunset" to R.string.pal_sunset)
    ScreenScaffold(stringResource(R.string.mood_change_colors), onBack) {
        SectionLabel(stringResource(R.string.palettes))
        MoodPalettes.all.forEach { p ->
            GlossyCard(Modifier.fillMaxWidth(), selected = settings.paletteId == p.id, onClick = {
                vm.applyColors(p.colors); sv.update { setPalette(p.id) }
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(names[p.id] ?: R.string.pal_default), Modifier.weight(1f), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
                    p.colors.forEach { GlossyDot(Color(it), Modifier.padding(start = 6.dp).size(24.dp)) }
                }
            }
        }
        SectionLabel(stringResource(R.string.own_colors))
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            moods.forEach { m ->
                Row(Modifier.fillMaxWidth().clickable { pick = m }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    MoodFace(m.level, Color(m.colorArgb), Modifier.size(36.dp), settings.faceStyle)
                    Spacer(Modifier.width(14.dp))
                    Text(m.name, Modifier.weight(1f), color = c.textPrimary)
                    GlossyDot(Color(m.colorArgb), Modifier.size(26.dp))
                }
            }
        }
    }
    pick?.let { m -> ColorPickerDialog(m.colorArgb, { pick = null }) { vm.color(m, it) } }
}
