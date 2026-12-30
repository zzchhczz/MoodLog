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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodlog.app.R
import com.moodlog.app.domain.ActivitySets
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.domain.MoodPalette
import com.moodlog.app.domain.MoodPalettes
import com.moodlog.app.ui.components.GlossyButton
import com.moodlog.app.ui.components.GlossyCard
import com.moodlog.app.ui.components.GlossyDot
import com.moodlog.app.ui.components.MoodFace
import com.moodlog.app.ui.components.activityIcon
import com.moodlog.app.ui.components.drawGlossyDisc
import com.moodlog.app.ui.components.drawMoodFace
import com.moodlog.app.ui.theme.MoodLogPalette
import com.moodlog.app.ui.theme.NunitoFamily
import com.moodlog.app.util.formatTime
import kotlin.math.cos
import kotlin.math.sin

private val Title = TextStyle(fontFamily = NunitoFamily, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 34.sp, color = Color.White, textAlign = TextAlign.Center)
private val Body = TextStyle(fontFamily = NunitoFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp, color = Color.White.copy(alpha = 0.92f), textAlign = TextAlign.Center)

// ---------- а) приветствие ----------
@Composable
fun WelcomePage(language: String, onLanguage: (String) -> Unit, onStart: () -> Unit) {
    var legal by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) { WelcomeIllustration(Modifier.fillMaxSize()) }
        Text(stringResource(R.string.onb_title_1), style = Title)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.onb_desc_1), style = Body)
        Spacer(Modifier.height(20.dp))
        LanguageDropdown(language, onLanguage)
        Spacer(Modifier.height(20.dp))
        GlossyButton(stringResource(R.string.onb_start), onStart, Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val link = Body.copy(fontSize = 12.sp, textDecoration = TextDecoration.Underline)
            Text(stringResource(R.string.onb_terms), style = link, modifier = Modifier.clickable { legal = R.string.legal_terms_text })
            Text(stringResource(R.string.onb_privacy), style = link, modifier = Modifier.clickable { legal = R.string.legal_privacy_text })
        }
        Spacer(Modifier.height(12.dp))
    }
    legal?.let { res ->
        AlertDialog(
            onDismissRequest = { legal = null },
            confirmButton = { TextButton(onClick = { legal = null }) { Text(stringResource(R.string.common_ok)) } },
            text = { Text(stringResource(res)) },
        )
    }
}

@Composable
private fun LanguageDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(com.moodlog.app.util.AppLocale.SYSTEM to R.string.lang_system, "ru" to R.string.lang_ru, "en" to R.string.lang_en)
    val current = (options.firstOrNull { it.first == selected } ?: options.first()).second
    Box {
        Row(
            Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).clickable { expanded = true }
                .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(current), style = Body.copy(fontWeight = FontWeight.SemiBold))
            Icon(Icons.Filled.ArrowDropDown, null, tint = Color.White)
        }
        DropdownMenu(expanded, { expanded = false }) {
            options.forEach { (code, res) ->
                DropdownMenuItem(text = { Text(stringResource(res)) }, onClick = { onSelect(code); expanded = false })
            }
        }
    }
}

@Composable
private fun WelcomeIllustration(modifier: Modifier) {
    val c = MoodPalettes.byId("default").colors.map { Color(it) }
    Canvas(modifier) {
        val u = minOf(size.height, size.width * 0.75f)
        val cx = size.width / 2
        val cy = size.height / 2
        drawCircle(Color.White.copy(alpha = 0.14f), radius = u * 0.5f, center = Offset(cx, cy))
        fun face(level: Int, dia: Float, dx: Float, dy: Float) =
            drawMoodFace(level, c[5 - level], FaceStyle.FILLED, origin = Offset(cx + dx * u, cy + dy * u), diameter = dia * u)
        face(4, 0.34f, -0.62f, -0.42f)
        face(3, 0.30f, 0.36f, -0.50f)
        face(2, 0.30f, -0.56f, 0.12f)
        face(1, 0.34f, 0.30f, 0.10f)
        face(5, 0.56f, -0.28f, -0.30f)
        sparkle(Offset(cx + 0.45f * u, cy - 0.15f * u), u * 0.06f)
        sparkle(Offset(cx - 0.40f * u, cy + 0.45f * u), u * 0.05f)
        sparkle(Offset(cx + 0.05f * u, cy - 0.55f * u), u * 0.04f)
    }
}

private fun DrawScope.sparkle(c: Offset, r: Float) {
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticBezierTo(c.x, c.y, c.x + r, c.y)
        quadraticBezierTo(c.x, c.y, c.x, c.y + r)
        quadraticBezierTo(c.x, c.y, c.x - r, c.y)
        quadraticBezierTo(c.x, c.y, c.x, c.y - r)
        close()
    }
    drawPath(p, Color.White)
}

// ---------- б) палитра и тема эмодзи ----------
@Composable
fun PalettePage(paletteId: String, faceStyle: FaceStyle, onPalette: (String) -> Unit, onStyle: (FaceStyle) -> Unit) {
    val palette = MoodPalettes.byId(paletteId)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.onb_title_2), style = Title)
        Spacer(Modifier.height(24.dp))
        MoodPalettes.all.forEach { p ->
            PalettePill(p, p.id == paletteId) { onPalette(p.id) }
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.onb_emoji_theme), style = Body.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp))
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FaceStyle.values().forEach { st ->
                GlossyCard(Modifier.weight(1f), selected = st == faceStyle, onClick = { onStyle(st) }, contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(5, 3, 1).forEach { lvl -> MoodFace(lvl, Color(palette.colors[5 - lvl]), Modifier.size(40.dp), st) }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PalettePill(p: MoodPalette, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        Modifier.fillMaxWidth().height(56.dp).clip(shape).background(Color.Black.copy(alpha = 0.18f))
            .then(if (selected) Modifier.border(3.dp, Color.White, shape) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) { p.colors.forEach { GlossyDot(Color(it), Modifier.size(36.dp)) } }
}

// ---------- в) наборы занятий ----------
@Composable
fun ActivitySetsPage(selected: Set<String>, onToggle: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.onb_title_3), style = Title, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(ActivitySets.all, key = { it.id }) { def ->
                val checked = def.id in selected
                GlossyCard(Modifier.fillMaxWidth(), selected = checked, onClick = { onToggle(def.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked, null, colors = CheckboxDefaults.colors(checkedColor = MoodLogPalette.Accent))
                        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text(stringResource(def.titleRes), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(stringResource(def.subtitleRes), fontSize = 13.sp, color = Color.Gray)
                        }
                        Box(Modifier.size(48.dp).drawBehind { drawGlossyDisc(MoodLogPalette.Accent, size.minDimension) }, contentAlignment = Alignment.Center) {
                            Icon(activityIcon(def.iconKey), null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }
    }
}

// ---------- г) напоминания ----------
@Composable
fun ReminderPage(hour: Int, minute: Int, onTime: (Int, Int) -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.onb_title_4), style = Title)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { AnalogClock(hour, minute, Modifier.size(200.dp)) }
        GlossyCard(Modifier.fillMaxWidth(), onClick = {
            TimePickerDialog(context, { _, h, m -> onTime(h, m) }, hour, minute, true).show()
        }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatTime(hour, minute), fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.onb_reminder_change), color = MoodLogPalette.Accent, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.onb_reminder_hint), style = Body.copy(fontSize = 14.sp))
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AnalogClock(hour: Int, minute: Int, modifier: Modifier) {
    Canvas(modifier) {
        val d = size.minDimension
        val c = Offset(d / 2, d / 2)
        drawGlossyDisc(Color.White, d)
        val ink = MoodLogPalette.FaceInk
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0)
            val s = Offset(c.x + (d * 0.40f * sin(a)).toFloat(), c.y - (d * 0.40f * cos(a)).toFloat())
            val e = Offset(c.x + (d * 0.45f * sin(a)).toFloat(), c.y - (d * 0.45f * cos(a)).toFloat())
            drawLine(ink, s, e, d * 0.015f, StrokeCap.Round)
        }
        fun hand(deg: Double, len: Float, w: Float) {
            val a = Math.toRadians(deg)
            drawLine(ink, c, Offset(c.x + (len * sin(a)).toFloat(), c.y - (len * cos(a)).toFloat()), w, StrokeCap.Round)
        }
        hand((hour % 12) * 30.0 + minute * 0.5, d * 0.25f, d * 0.04f)
        hand(minute * 6.0, d * 0.36f, d * 0.025f)
        drawCircle(MoodLogPalette.Accent, d * 0.035f, c)
    }
}
