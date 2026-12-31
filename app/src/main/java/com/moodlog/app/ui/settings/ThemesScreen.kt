package com.moodlog.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.domain.MoodPalettes
import com.moodlog.app.ui.components.GlassSegmented
import com.moodlog.app.ui.components.GlossyCard
import com.moodlog.app.ui.components.MoodFace
import com.moodlog.app.ui.components.ScreenScaffold
import com.moodlog.app.ui.components.SectionLabel
import com.moodlog.app.ui.components.SettingRow
import com.moodlog.app.ui.components.StyleTile
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.ui.theme.PaletteKey
import com.moodlog.app.ui.theme.StyleMode
import com.moodlog.app.ui.theme.palettePreview
import kotlin.math.roundToInt

/**
 * GlassAlarm-style Appearance screen: three looks, glass depth, 10 accent palettes,
 * mood colours, face style, plus shortcuts to background, fonts, dock and colour mode.
 */
@Composable
fun ThemesScreen(
    onBack: () -> Unit,
    onOpenBackground: () -> Unit = {},
    onOpenFont: () -> Unit = {},
    onOpenDock: () -> Unit = {},
    onOpenColorMode: () -> Unit = {},
    vm: SettingsViewModel = hiltViewModel(),
) {
    val c = MoodTheme.colors
    val s by vm.settings.collectAsStateWithLifecycle()
    var localDepth by remember(s.glassDepth) { mutableFloatStateOf(s.glassDepth) }

    ScreenScaffold(stringResource(R.string.appearance_title), onBack) {
        SectionLabel(stringResource(R.string.appearance_style))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            StyleTile(
                title = stringResource(R.string.style_minimal),
                style = StyleMode.MINIMAL,
                selected = s.style == StyleMode.MINIMAL,
                onClick = { vm.update { setStyle(StyleMode.MINIMAL) } },
                modifier = Modifier.weight(1f),
            )
            StyleTile(
                title = stringResource(R.string.style_glass),
                style = StyleMode.LIQUID_GLASS,
                selected = s.style == StyleMode.LIQUID_GLASS,
                onClick = { vm.update { setStyle(StyleMode.LIQUID_GLASS) } },
                modifier = Modifier.weight(1f),
            )
            StyleTile(
                title = stringResource(R.string.style_frosted),
                style = StyleMode.FROSTED_GLASS,
                selected = s.style == StyleMode.FROSTED_GLASS,
                onClick = { vm.update { setStyle(StyleMode.FROSTED_GLASS) } },
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = stringResource(
                when (s.style) {
                    StyleMode.MINIMAL -> R.string.style_minimal_desc
                    StyleMode.LIQUID_GLASS -> R.string.style_glass_desc
                    StyleMode.FROSTED_GLASS -> R.string.style_frosted_desc
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        if (s.style != StyleMode.MINIMAL) {
            SectionLabel(stringResource(R.string.appearance_glass_depth))
            GlossyCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.appearance_glass_depth),
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        stringResource(R.string.appearance_glass_depth_desc, (localDepth * 100).roundToInt()),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.accent,
                    )
                }
                Slider(
                    value = localDepth,
                    onValueChange = { localDepth = it },
                    onValueChangeFinished = { vm.update { setGlassDepth(localDepth) } },
                    valueRange = 0f..1f,
                    modifier = Modifier.fillMaxWidth(),
                    colors = SliderDefaults.colors(
                        thumbColor = c.accent,
                        activeTrackColor = c.accent,
                        inactiveTrackColor = c.cardBorderStrong,
                    ),
                )
            }
        }

        SectionLabel(stringResource(R.string.appearance_palette))
        GlossyCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), contentPadding = PaddingValues(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PaletteKey.entries.chunked(2).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { palette ->
                            PaletteCell(
                                palette = palette,
                                selected = s.palette == palette,
                                style = s.style,
                                onClick = { vm.update { setAccentPalette(palette) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        SectionLabel(stringResource(R.string.appearance_mood_palette))
        GlossyCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), contentPadding = PaddingValues(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MoodPalettes.all.forEach { p ->
                    val selected = s.paletteId == p.id
                    val shape = RoundedCornerShape(18.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (selected) c.accent.copy(alpha = 0.10f) else c.surface)
                            .border(if (selected) 1.2.dp else 0.8.dp, if (selected) c.accent else c.cardBorder, shape)
                            .clickable { vm.applyMoodPalette(p.id) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        p.colors.forEachIndexed { i, argb ->
                            MoodFace(5 - i, Color(argb), Modifier.size(30.dp), FaceStyle.FILLED)
                        }
                        Spacer(Modifier.weight(1f))
                        if (selected) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(c.accent), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Check, null, tint = c.onAccent, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
        }

        SectionLabel(stringResource(R.string.appearance_face_style))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            FaceStyle.entries.forEach { st ->
                val selected = s.faceStyle == st
                val shape = RoundedCornerShape(20.dp)
                Column(
                    Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (selected) c.accent.copy(alpha = 0.10f) else c.surface)
                        .border(if (selected) 1.3.dp else 0.8.dp, if (selected) c.accent else c.cardBorder, shape)
                        .clickable { vm.update { setFaceStyle(st) } }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MoodFace(5, Color(MoodPalettes.byId(s.paletteId).colors[0]), Modifier.size(40.dp), st)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(
                            when (st) {
                                FaceStyle.FILLED -> R.string.face_filled
                                FaceStyle.OUTLINE -> R.string.face_outline
                                FaceStyle.BIG_EYES -> R.string.face_big_eyes
                            },
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) c.textPrimary else c.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))

        SectionLabel(stringResource(R.string.welcome_feature_custom_title))
        GlossyCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), contentPadding = PaddingValues(6.dp)) {
            SettingRow(Icons.Rounded.Image, Color(0xFF34D399), stringResource(R.string.bg_title), stringResource(R.string.bg_hint), onOpenBackground)
            SettingRow(Icons.Rounded.TextFields, Color(0xFFA78BFA), stringResource(R.string.font_title), stringResource(R.string.settings_font_desc), onOpenFont)
            SettingRow(Icons.Rounded.Dock, Color(0xFFFBBF24), stringResource(R.string.more_dock), stringResource(R.string.dock_style), onOpenDock)
            SettingRow(Icons.Rounded.ColorLens, Color(0xFF60A5FA), stringResource(R.string.color_mode_title), stringResource(R.string.color_mode_note), onOpenColorMode)
        }
        Text(
            stringResource(R.string.appearance_customize_hint),
            style = MaterialTheme.typography.bodySmall,
            color = c.textTertiary,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}

@Composable
private fun PaletteCell(
    palette: PaletteKey,
    selected: Boolean,
    style: StyleMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MoodTheme.colors
    val (first, second) = palettePreview(palette, style)
    val shape = RoundedCornerShape(17.dp)
    Row(
        modifier
            .clip(shape)
            .background(if (selected) c.accent.copy(alpha = 0.12f) else c.surface)
            .border(1.dp, if (selected) c.accent else c.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(first, second)))
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            paletteLabel(palette),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) c.textPrimary else c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.Check, null, tint = c.accent, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun paletteLabel(palette: PaletteKey): String = stringResource(
    when (palette) {
        PaletteKey.GLASS_DARK -> R.string.palette_glass_dark
        PaletteKey.CRIMSON -> R.string.palette_crimson
        PaletteKey.BLUE -> R.string.palette_blue
        PaletteKey.VIOLET -> R.string.palette_violet
        PaletteKey.EMERALD -> R.string.palette_emerald
        PaletteKey.ORANGE -> R.string.palette_orange
        PaletteKey.SOLAR -> R.string.palette_solar
        PaletteKey.TEAL -> R.string.palette_teal
        PaletteKey.ROSE -> R.string.palette_rose
        PaletteKey.MINIMAL -> R.string.palette_minimal
    },
)
