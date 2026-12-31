package com.moodlog.app.ui.onboarding

import android.app.TimePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodlog.app.R
import com.moodlog.app.domain.ActivitySets
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.domain.MoodPalette
import com.moodlog.app.domain.MoodPalettes
import com.moodlog.app.ui.components.GlassBadge
import com.moodlog.app.ui.components.GlassSegmented
import com.moodlog.app.ui.components.GlossyButton
import com.moodlog.app.ui.components.GlossyCard
import com.moodlog.app.ui.components.IconCircle
import com.moodlog.app.ui.components.MoodFace
import com.moodlog.app.ui.components.SectionLabel
import com.moodlog.app.ui.components.StyleTile
import com.moodlog.app.ui.components.activityIcon
import com.moodlog.app.ui.theme.MoodLogPalette
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.ui.theme.StyleMode
import com.moodlog.app.util.formatTime
import kotlin.math.cos
import kotlin.math.sin

// ---------- а) приветствие + выбор стиля ----------
@Composable
fun WelcomePage(
    language: String,
    style: StyleMode,
    onLanguage: (String) -> Unit,
    onStyle: (StyleMode) -> Unit,
    onStart: () -> Unit,
) {
    val c = MoodTheme.colors
    var legal by remember { mutableStateOf<Int?>(null) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        GlassBadge(stringResource(R.string.welcome_badge))
        Spacer(Modifier.height(18.dp))

        // Glass emblem with the reference "super" face.
        Box(
            Modifier
                .size(92.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.linearGradient(listOf(c.accent.copy(alpha = 0.95f), c.accentSecondary.copy(alpha = 0.85f))))
                .border(0.9.dp, c.specular.copy(alpha = 0.55f), RoundedCornerShape(30.dp)),
            contentAlignment = Alignment.Center,
        ) {
            MoodFace(5, MoodLogPalette.MoodSuper, Modifier.size(58.dp))
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.26f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(12.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.app_name).uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 5.sp),
            color = c.accentSecondary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.headlineLarge,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.welcome_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(22.dp))

        SectionLabel(stringResource(R.string.welcome_language), Modifier.fillMaxWidth())
        GlassSegmented(
            options = listOf(
                com.moodlog.app.util.AppLocale.SYSTEM to stringResource(R.string.lang_system),
                "ru" to stringResource(R.string.lang_ru),
                "en" to stringResource(R.string.lang_en),
            ),
            selected = language,
            onSelect = onLanguage,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(18.dp))

        SectionLabel(stringResource(R.string.welcome_style), Modifier.fillMaxWidth())
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            StyleTile(
                title = stringResource(R.string.style_minimal),
                style = StyleMode.MINIMAL,
                selected = style == StyleMode.MINIMAL,
                onClick = { onStyle(StyleMode.MINIMAL) },
                modifier = Modifier.weight(1f),
            )
            StyleTile(
                title = stringResource(R.string.style_glass),
                style = StyleMode.LIQUID_GLASS,
                selected = style == StyleMode.LIQUID_GLASS,
                onClick = { onStyle(StyleMode.LIQUID_GLASS) },
                modifier = Modifier.weight(1f),
            )
            StyleTile(
                title = stringResource(R.string.style_frosted),
                style = StyleMode.FROSTED_GLASS,
                selected = style == StyleMode.FROSTED_GLASS,
                onClick = { onStyle(StyleMode.FROSTED_GLASS) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(
                when (style) {
                    StyleMode.MINIMAL -> R.string.style_minimal_desc
                    StyleMode.LIQUID_GLASS -> R.string.style_glass_desc
                    StyleMode.FROSTED_GLASS -> R.string.style_frosted_desc
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.onb_style_hint),
            style = MaterialTheme.typography.labelSmall,
            color = c.textTertiary,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(20.dp))

        FeatureRow(
            icon = Icons.Rounded.Palette,
            tint = c.accent,
            title = stringResource(R.string.welcome_feature_moods_title),
            description = stringResource(R.string.welcome_feature_moods_desc),
        )
        Spacer(Modifier.height(12.dp))
        FeatureRow(
            icon = Icons.Rounded.Lock,
            tint = Color(0xFF34D399),
            title = stringResource(R.string.welcome_feature_private_title),
            description = stringResource(R.string.welcome_feature_private_desc),
        )
        Spacer(Modifier.height(12.dp))
        FeatureRow(
            icon = Icons.Rounded.AutoAwesome,
            tint = Color(0xFFFBBF24),
            title = stringResource(R.string.welcome_feature_custom_title),
            description = stringResource(R.string.welcome_feature_custom_desc),
        )
        Spacer(Modifier.height(22.dp))
        GlossyButton(stringResource(R.string.welcome_continue), onStart, Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val linkStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
            Text(stringResource(R.string.onb_terms), style = linkStyle, color = c.textTertiary, modifier = Modifier.clickable { legal = R.string.legal_terms_text })
            Text(stringResource(R.string.onb_privacy), style = linkStyle, color = c.textTertiary, modifier = Modifier.clickable { legal = R.string.legal_privacy_text })
        }
        Spacer(Modifier.height(20.dp))
    }
    legal?.let { res ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { legal = null },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { legal = null }) { Text(stringResource(R.string.common_ok)) } },
            text = { Text(stringResource(res)) },
        )
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, tint: Color, title: String, description: String) {
    val c = MoodTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        IconCircle(icon, tint, 38.dp)
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
            Text(description, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        }
    }
}

// ---------- б) палитра и тема эмодзи ----------
@Composable
fun PalettePage(paletteId: String, faceStyle: FaceStyle, onPalette: (String) -> Unit, onStyle: (FaceStyle) -> Unit) {
    val c = MoodTheme.colors
    val palette = MoodPalettes.byId(paletteId)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.onb_title_2),
            style = MaterialTheme.typography.headlineMedium,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.emoji_style_hint),
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        MoodPalettes.all.forEach { p ->
            PaletteCard(p, p.id == paletteId, faceStyle) { onPalette(p.id) }
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(8.dp))
        SectionLabel(stringResource(R.string.onb_emoji_theme), Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FaceStyle.entries.forEach { st ->
                GlossyCard(
                    Modifier.weight(1f),
                    selected = st == faceStyle,
                    onClick = { onStyle(st) },
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(5, 3, 1).forEach { lvl ->
                            MoodFace(lvl, Color(palette.colors[5 - lvl]), Modifier.size(38.dp), st)
                        }
                        Text(
                            stringResource(
                                when (st) {
                                    FaceStyle.FILLED -> R.string.face_filled
                                    FaceStyle.OUTLINE -> R.string.face_outline
                                    FaceStyle.BIG_EYES -> R.string.face_big_eyes
                                },
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (st == faceStyle) c.textPrimary else c.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PaletteCard(p: MoodPalette, selected: Boolean, faceStyle: FaceStyle, onClick: () -> Unit) {
    val c = MoodTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) c.accent.copy(alpha = 0.10f) else c.surface)
            .border(if (selected) 1.4.dp else 0.8.dp, if (selected) c.accent else c.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        p.colors.forEachIndexed { i, argb ->
            MoodFace(
                level = 5 - i,
                color = Color(argb),
                modifier = Modifier.size(42.dp),
                style = FaceStyle.FILLED,
            )
        }
        if (selected) {
            Box(
                Modifier.size(24.dp).clip(CircleShape).background(c.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Check, null, tint = c.onAccent, modifier = Modifier.size(15.dp))
            }
        }
    }
}

// ---------- в) наборы занятий ----------
@Composable
fun ActivitySetsPage(selected: Set<String>, onToggle: (String) -> Unit) {
    val c = MoodTheme.colors
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.onb_title_3),
            style = MaterialTheme.typography.headlineMedium,
            color = c.textPrimary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(ActivitySets.all, key = { it.id }) { def ->
                val checked = def.id in selected
                GlossyCard(
                    Modifier.fillMaxWidth(),
                    selected = checked,
                    onClick = { onToggle(def.id) },
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconCircle(activityIcon(def.iconKey), c.accent, 44.dp)
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(def.titleRes), style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Text(stringResource(def.subtitleRes), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        Checkbox(
                            checked, null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = c.accent,
                                checkmarkColor = c.onAccent,
                                uncheckedColor = c.textTertiary,
                            ),
                        )
                    }
                }
            }
        }
    }
}

// ---------- г) напоминания ----------
@Composable
fun ReminderPage(hour: Int, minute: Int, onTime: (Int, Int) -> Unit) {
    val c = MoodTheme.colors
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.onb_title_4),
            style = MaterialTheme.typography.headlineMedium,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
        )
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AnalogClock(hour, minute, Modifier.size(188.dp))
        }
        GlossyCard(
            Modifier.fillMaxWidth(),
            onClick = {
                TimePickerDialog(context, { _, h, m -> onTime(h, m) }, hour, minute, true).show()
            },
            shape = RoundedCornerShape(26.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatTime(hour, minute), style = MaterialTheme.typography.headlineLarge, color = c.textPrimary, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.onb_reminder_change), color = c.accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.onb_reminder_hint),
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AnalogClock(hour: Int, minute: Int, modifier: Modifier) {
    val c = MoodTheme.colors
    Canvas(modifier) {
        val d = size.minDimension
        val center = Offset(d / 2, d / 2)
        drawCircle(c.surface, radius = d / 2, center = center)
        drawCircle(c.cardBorderStrong, radius = d / 2 - 1.dp.toPx(), center = center, style = Stroke(1.5.dp.toPx()))
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0)
            val s = Offset(center.x + (d * 0.40f * sin(a)).toFloat(), center.y - (d * 0.40f * cos(a)).toFloat())
            val e = Offset(center.x + (d * 0.455f * sin(a)).toFloat(), center.y - (d * 0.455f * cos(a)).toFloat())
            drawLine(c.textTertiary, s, e, d * 0.012f, StrokeCap.Round)
        }
        fun hand(deg: Double, len: Float, w: Float) {
            val a = Math.toRadians(deg)
            drawLine(
                if (c.isDark) c.textPrimary else c.textPrimary,
                center,
                Offset(center.x + (len * sin(a)).toFloat(), center.y - (len * cos(a)).toFloat()),
                w,
                StrokeCap.Round,
            )
        }
        hand((hour % 12) * 30.0 + minute * 0.5, d * 0.24f, d * 0.035f)
        hand(minute * 6.0, d * 0.36f, d * 0.022f)
        drawCircle(c.accent, d * 0.035f, center)
    }
}
