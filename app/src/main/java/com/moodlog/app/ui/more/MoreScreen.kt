package com.moodlog.app.ui.more

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodlog.app.R
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.navigation.Routes
import com.moodlog.app.ui.theme.MoodLogPalette
import com.moodlog.app.ui.theme.MoodTheme

fun appVersion(ctx: android.content.Context): String =
    runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?"

@Composable
fun MoreScreen(onNavigate: (String) -> Unit) {
    val c = MoodTheme.colors
    val ctx = LocalContext.current
    val green = Color(0xFF15B790); val yellow = Color(0xFFF78C1E); val blue = Color(0xFF56A7D7); val purple = Color(0xFF9575CD); val gray = Color(0xFF8A94A6); val red = MoodTheme.colors.accent

    @Composable
    fun Group(vararg rows: Triple<ImageVector, Color, Pair<Int, () -> Unit>>) {
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            rows.forEach { (icon, color, t) -> SettingRow(icon, color, stringResource(t.first), null, t.second) }
        }
    }
    fun go(r: String) = { onNavigate(r) }

    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.nav_more), Modifier.padding(top = 14.dp, start = 4.dp), fontSize = 28.sp, fontWeight = FontWeight.Medium, color = c.textPrimary)
        GlossyCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MoodFace(5, green, Modifier.size(56.dp))
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(stringResource(R.string.app_name), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = c.textPrimary)
                    Text(stringResource(R.string.all_free), color = c.textSecondary)
                }
            }
        }
        Group(
            Triple(Icons.Filled.Flag, red, R.string.more_goals to go(Routes.GOALS)),
            Triple(Icons.Filled.Event, yellow, R.string.more_days to go(Routes.IMPORTANT_DAYS)),
            Triple(Icons.Filled.Assessment, blue, R.string.more_reports to go(Routes.REPORTS)),
            Triple(Icons.Filled.Insights, purple, R.string.more_analytics to go(Routes.ANALYTICS)),
            Triple(Icons.Filled.EmojiEvents, yellow, R.string.more_achievements to go(Routes.ACHIEVEMENTS)),
            Triple(Icons.Filled.PhotoLibrary, green, R.string.more_gallery to go(Routes.GALLERY)),
        )
        Group(
            Triple(Icons.Filled.WbSunny, yellow, R.string.more_day_extras to go(Routes.DAY_EXTRAS)),
            Triple(Icons.Filled.Air, blue, R.string.more_breathing to go(Routes.BREATHING)),
            Triple(Icons.Filled.StickyNote2, gray, R.string.more_quick_notes to go(Routes.QUICK_NOTES)),
        )
        Group(
            Triple(Icons.Filled.EmojiEmotions, green, R.string.more_moods to go(Routes.EDIT_MOODS)),
            Triple(Icons.Filled.Category, yellow, R.string.more_activities to go(Routes.EDIT_ACTIVITIES)),
            Triple(Icons.Filled.Description, blue, R.string.more_templates to go(Routes.TEMPLATES)),
            Triple(Icons.Filled.Notifications, red, R.string.more_reminders to go(Routes.REMINDERS)),
        )
        Group(
            Triple(Icons.Filled.Palette, blue, R.string.more_themes to go(Routes.THEMES)),
            Triple(Icons.Filled.Wallpaper, green, R.string.more_background to go(Routes.BACKGROUND)),
            Triple(Icons.Filled.Dock, yellow, R.string.more_dock to go(Routes.DOCK)),
            Triple(Icons.Filled.TextFields, purple, R.string.more_font to go(Routes.FONT)),
            Triple(Icons.Filled.Brightness6, gray, R.string.more_color_mode to go(Routes.COLOR_MODE)),
            Triple(Icons.Filled.Lock, red, R.string.more_pin to go(Routes.PIN)),
            Triple(Icons.Filled.Settings, blue, R.string.more_settings to go(Routes.SETTINGS)),
        )
        Group(
            Triple(Icons.Filled.Sync, blue, R.string.more_sync to go(Routes.SYNC)),
            Triple(Icons.Filled.Backup, green, R.string.more_backup to go(Routes.BACKUP)),
            Triple(Icons.Filled.IosShare, yellow, R.string.more_export to go(Routes.EXPORT)),
        )
        Group(
            Triple(Icons.Filled.Info, gray, R.string.more_about to go(Routes.ABOUT)),
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = MoodTheme.colors
    val ctx = LocalContext.current
    ScreenScaffold(stringResource(R.string.more_about), onBack) {
        GlossyCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MoodFace(5, Color(0xFF15B790), Modifier.size(64.dp))
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(stringResource(R.string.app_name), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = c.textPrimary)
                    Text(stringResource(R.string.about_version, appVersion(ctx)), color = c.textSecondary)
                }
            }
        }
        GlossyCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.about_text), color = c.textPrimary, fontSize = 15.sp)
        }
    }
}
