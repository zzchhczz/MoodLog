package com.moodlog.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.moodlog.app.domain.AppSettings
import com.moodlog.app.domain.DEFAULT_THEME_ID
import com.moodlog.app.domain.DockAddMode
import com.moodlog.app.domain.DockSettings
import com.moodlog.app.domain.DockStyle
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.domain.ThemeMode
import com.moodlog.app.domain.TimeFormat
import com.moodlog.app.ui.theme.PaletteKey
import com.moodlog.app.ui.theme.StyleMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "moodlog_settings")

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private object K {
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val themeMode = stringPreferencesKey("theme_mode")
        val style = stringPreferencesKey("style_mode")
        val accentPalette = stringPreferencesKey("accent_palette")
        val glassDepth = floatPreferencesKey("glass_depth")
        val appTheme = stringPreferencesKey("app_theme_id")
        val customThemes = stringPreferencesKey("custom_themes")
        val dynamic = booleanPreferencesKey("dynamic_color")
        val fontKey = stringPreferencesKey("font_key")
        val customFonts = stringPreferencesKey("custom_fonts")
        val dockStyle = stringPreferencesKey("dock_style")
        val dockOpacity = floatPreferencesKey("dock_opacity")
        val dockFloating = booleanPreferencesKey("dock_floating")
        val dockHeight = intPreferencesKey("dock_height")
        val dockLabels = booleanPreferencesKey("dock_labels")
        val dockPill = intPreferencesKey("dock_pill_color")
        val dockAdd = stringPreferencesKey("dock_add_mode")
        val bgImage = stringPreferencesKey("bg_image")
        val bgDim = floatPreferencesKey("bg_dim")
        val bgBlur = floatPreferencesKey("bg_blur")
        val fontScale = floatPreferencesKey("font_scale")
        val faceStyle = stringPreferencesKey("face_style")
        val palette = stringPreferencesKey("palette_id")
        val language = stringPreferencesKey("language")
        val remindEnabled = booleanPreferencesKey("reminder_enabled")
        val remindHour = intPreferencesKey("reminder_hour")
        val remindMinute = intPreferencesKey("reminder_minute")
        val smart = booleanPreferencesKey("smart_reminders")
        val quietEnabled = booleanPreferencesKey("quiet_enabled")
        val quietStart = intPreferencesKey("quiet_start")
        val quietEnd = intPreferencesKey("quiet_end")
        val firstDay = intPreferencesKey("first_day_of_week")
        val timeFormat = stringPreferencesKey("time_format")
        val vibration = booleanPreferencesKey("vibration")
        val sounds = booleanPreferencesKey("sounds")
        val animations = booleanPreferencesKey("animations")
        val pinHash = stringPreferencesKey("pin_hash")
        val pinSalt = stringPreferencesKey("pin_salt")
        val biometric = booleanPreferencesKey("biometric")
        val lockOnBackground = booleanPreferencesKey("lock_on_background")
        val hideInRecents = booleanPreferencesKey("hide_in_recents")
        val blockScreenshots = booleanPreferencesKey("block_screenshots")
    }

    private fun legacyStyle(themeId: String): StyleMode = when {
        themeId == "glass_frost" || themeId == "glass_peach" -> StyleMode.FROSTED_GLASS
        themeId.startsWith("glass_") -> StyleMode.LIQUID_GLASS
        else -> StyleMode.MINIMAL
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        val legacyTheme = p[K.appTheme] ?: DEFAULT_THEME_ID
        val style = p[K.style]?.let { StyleMode.fromKey(it) } ?: legacyStyle(legacyTheme)
        val accentPalette = p[K.accentPalette]?.let { PaletteKey.fromKey(it) } ?: PaletteKey.CRIMSON
        AppSettings(
            onboardingDone = p[K.onboardingDone] ?: false,
            themeMode = runCatching { ThemeMode.valueOf(p[K.themeMode] ?: "DARK") }.getOrDefault(ThemeMode.DARK),
            style = style,
            palette = accentPalette,
            glassDepth = p[K.glassDepth] ?: 0.5f,
            appThemeId = legacyTheme,
            customThemesJson = p[K.customThemes] ?: "",
            dynamicColor = p[K.dynamic] ?: false,
            fontKey = p[K.fontKey] ?: "default",
            customFontsJson = p[K.customFonts] ?: "",
            fontScale = p[K.fontScale] ?: 1f,
            faceStyle = runCatching { FaceStyle.valueOf(p[K.faceStyle] ?: "FILLED") }.getOrDefault(FaceStyle.FILLED),
            paletteId = p[K.palette] ?: "default",
            language = p[K.language]?.takeIf { it == "ru" || it == "en" } ?: "system",
            dock = DockSettings(
                style = runCatching { DockStyle.valueOf(p[K.dockStyle] ?: "TRANSPARENT") }.getOrDefault(DockStyle.TRANSPARENT),
                opacity = p[K.dockOpacity] ?: 0.55f,
                floating = p[K.dockFloating] ?: false,
                heightDp = (p[K.dockHeight] ?: 60).coerceIn(DockSettings.MIN_HEIGHT, DockSettings.MAX_HEIGHT),
                labels = p[K.dockLabels] ?: true,
                pillColor = p[K.dockPill] ?: 0,
                addMode = runCatching { DockAddMode.valueOf(p[K.dockAdd] ?: "RAISED") }.getOrDefault(DockAddMode.RAISED),
            ),
            bgImage = p[K.bgImage],
            bgDim = p[K.bgDim] ?: 0.35f,
            bgBlur = p[K.bgBlur] ?: 0f,
            reminderEnabled = p[K.remindEnabled] ?: true,
            reminderHour = p[K.remindHour] ?: 20,
            reminderMinute = p[K.remindMinute] ?: 0,
            smartReminders = p[K.smart] ?: true,
            quietEnabled = p[K.quietEnabled] ?: false,
            quietStart = p[K.quietStart] ?: (22 * 60),
            quietEnd = p[K.quietEnd] ?: (7 * 60),
            firstDayOfWeek = p[K.firstDay] ?: 1,
            timeFormat = runCatching { TimeFormat.valueOf(p[K.timeFormat] ?: "H24") }.getOrDefault(TimeFormat.H24),
            vibration = p[K.vibration] ?: true,
            sounds = p[K.sounds] ?: true,
            animations = p[K.animations] ?: true,
            pinHash = p[K.pinHash],
            pinSalt = p[K.pinSalt],
            biometric = p[K.biometric] ?: false,
            lockOnBackground = p[K.lockOnBackground] ?: true,
            hideInRecents = p[K.hideInRecents] ?: false,
            blockScreenshots = p[K.blockScreenshots] ?: false,
        )
    }

    private suspend fun <T> set(key: Preferences.Key<T>, v: T) { context.dataStore.edit { it[key] = v } }

    suspend fun setThemeMode(m: ThemeMode) = set(K.themeMode, m.name)
    suspend fun setStyle(s: StyleMode) = set(K.style, s.key)
    suspend fun setAccentPalette(p: PaletteKey) = set(K.accentPalette, p.key)
    suspend fun setGlassDepth(v: Float) = set(K.glassDepth, v.coerceIn(0f, 1f))
    suspend fun setDynamicColor(v: Boolean) = set(K.dynamic, v)
    suspend fun setAppTheme(id: String) = set(K.appTheme, id)
    suspend fun setCustomThemes(json: String) = set(K.customThemes, json)
    /** Сохранить список своих тем и (опционально) сразу выбрать одну из них, одной транзакцией. */
    suspend fun saveCustomThemes(json: String, selectId: String?) {
        context.dataStore.edit { it[K.customThemes] = json; if (selectId != null) it[K.appTheme] = selectId }
    }
    suspend fun setFont(key: String) = set(K.fontKey, key)
    /** Сохранить список своих шрифтов и (опционально) сразу выбрать один, одной транзакцией. */
    suspend fun saveCustomFonts(json: String, selectKey: String?) {
        context.dataStore.edit { it[K.customFonts] = json; if (selectKey != null) it[K.fontKey] = selectKey }
    }
    suspend fun setDock(d: DockSettings) {
        context.dataStore.edit {
            it[K.dockStyle] = d.style.name; it[K.dockOpacity] = d.opacity; it[K.dockFloating] = d.floating; it[K.dockHeight] = d.heightDp
            it[K.dockLabels] = d.labels; it[K.dockPill] = d.pillColor; it[K.dockAdd] = d.addMode.name
        }
    }
    /** file == null → убрать фото фона. */
    suspend fun setBackgroundImage(file: String?) {
        context.dataStore.edit { if (file == null) it.remove(K.bgImage) else it[K.bgImage] = file }
    }
    suspend fun setBgDim(v: Float) = set(K.bgDim, v)
    suspend fun setBgBlur(v: Float) = set(K.bgBlur, v)
    suspend fun setFontScale(v: Float) = set(K.fontScale, v)
    suspend fun setFaceStyle(s: FaceStyle) = set(K.faceStyle, s.name)
    suspend fun setPalette(id: String) = set(K.palette, id)
    suspend fun setLanguage(v: String) = set(K.language, v)
    suspend fun setSmartReminders(v: Boolean) = set(K.smart, v)
    suspend fun setQuiet(enabled: Boolean, start: Int, end: Int) {
        context.dataStore.edit { it[K.quietEnabled] = enabled; it[K.quietStart] = start; it[K.quietEnd] = end }
    }
    suspend fun setFirstDay(v: Int) = set(K.firstDay, v)
    suspend fun setTimeFormat(v: TimeFormat) = set(K.timeFormat, v.name)
    suspend fun setVibration(v: Boolean) = set(K.vibration, v)
    suspend fun setSounds(v: Boolean) = set(K.sounds, v)
    suspend fun setAnimations(v: Boolean) = set(K.animations, v)
    suspend fun setBiometric(v: Boolean) = set(K.biometric, v)
    suspend fun setLockOnBackground(v: Boolean) = set(K.lockOnBackground, v)
    suspend fun setHideInRecents(v: Boolean) = set(K.hideInRecents, v)
    suspend fun setBlockScreenshots(v: Boolean) = set(K.blockScreenshots, v)

    suspend fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        context.dataStore.edit { it[K.pinSalt] = salt; it[K.pinHash] = hash(pin, salt) }
    }

    suspend fun clearPin() {
        context.dataStore.edit { it.remove(K.pinHash); it.remove(K.pinSalt); it[K.biometric] = false }
    }

    fun checkPin(s: AppSettings, pin: String): Boolean = s.pinHash != null && s.pinSalt != null && hash(pin, s.pinSalt) == s.pinHash

    private fun hash(pin: String, salt: String): String =
        MessageDigest.getInstance("SHA-256").digest("$salt:$pin".toByteArray()).joinToString("") { "%02x".format(it) }

    suspend fun completeOnboarding(
        language: String,
        paletteId: String,
        faceStyle: FaceStyle,
        hour: Int,
        minute: Int,
        style: StyleMode,
        accentPalette: PaletteKey,
        glassDepth: Float,
    ) {
        context.dataStore.edit {
            it[K.language] = language
            it[K.palette] = paletteId
            it[K.faceStyle] = faceStyle.name
            it[K.style] = style.key
            it[K.accentPalette] = accentPalette.key
            it[K.glassDepth] = glassDepth.coerceIn(0f, 1f)
            it[K.remindEnabled] = true
            it[K.remindHour] = hour
            it[K.remindMinute] = minute
            it[K.onboardingDone] = true
        }
        context.getSharedPreferences("moodlog_boot", Context.MODE_PRIVATE).edit().putBoolean("onboarded", true).commit()
    }
}
