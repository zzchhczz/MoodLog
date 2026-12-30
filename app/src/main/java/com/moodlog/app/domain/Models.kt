package com.moodlog.app.domain

import java.util.UUID

/** Тема оформления по умолчанию — Liquid Glass. */
const val DEFAULT_THEME_ID = "glass_ocean"

enum class ThemeMode { DARK, LIGHT, SYSTEM, AMOLED }
enum class FaceStyle { FILLED, OUTLINE, BIG_EYES }
enum class TimeFormat { SYSTEM, H12, H24 }

/** Нижняя панель: прозрачная (по умолчанию), «стекло» или сплошная. */
enum class DockStyle { TRANSPARENT, GLASS, SOLID }
/** Кнопка «+»: выступает над панелью, внутри панели или скрыта. */
enum class DockAddMode { RAISED, INLINE, HIDDEN }

data class DockSettings(
    val style: DockStyle = DockStyle.TRANSPARENT,
    val opacity: Float = 0.55f, // непрозрачность фона для GLASS/SOLID
    val floating: Boolean = false, // «капсула» с отступами вместо полосы на всю ширину
    val heightDp: Int = 60,
    val labels: Boolean = true,
    val pillColor: Int = 0, // ARGB; 0 = цвет из темы
    val addMode: DockAddMode = DockAddMode.RAISED,
) {
    companion object { const val MIN_HEIGHT = 48; const val MAX_HEIGHT = 84 }
}

data class AppSettings(
    val onboardingDone: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val appThemeId: String = DEFAULT_THEME_ID, // id темы из AppThemes или своей (customThemesJson)
    val customThemesJson: String = "", // свои темы, JSON-массив
    val dynamicColor: Boolean = false,
    val fontKey: String = "default", // default | nunito | montserrat | lora | roboto_mono | comfortaa | caveat | custom:<id>
    val customFontsJson: String = "", // загруженные пользователем шрифты, JSON-массив (см. CustomFonts)
    val fontScale: Float = 1f,
    val faceStyle: FaceStyle = FaceStyle.FILLED,
    val paletteId: String = "default",
    val language: String = "system", // system | ru | en; реально применяется через AppLocale (AppCompat), тут — копия
    val dock: DockSettings = DockSettings(),
    val bgImage: String? = null, // имя файла в filesDir/background; null = фон темы
    val bgDim: Float = 0.35f, // затемнение фото 0..0.85
    val bgBlur: Float = 0f, // размытие фото, dp (Android 12+)
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val smartReminders: Boolean = true, // не напоминать, если запись за день уже есть
    val quietEnabled: Boolean = false,
    val quietStart: Int = 22 * 60, // минуты от полуночи
    val quietEnd: Int = 7 * 60,
    val firstDayOfWeek: Int = 1, // java.time.DayOfWeek.value: 1=Пн, 6=Сб, 7=Вс
    val timeFormat: TimeFormat = TimeFormat.H24,
    val vibration: Boolean = true,
    val sounds: Boolean = true,
    val animations: Boolean = true,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val biometric: Boolean = false,
    val lockOnBackground: Boolean = true,
    val hideInRecents: Boolean = false,
    val blockScreenshots: Boolean = false,
) {
    val hasPin get() = pinHash != null
}

/** Детерминированные uuid для стартовых данных (одинаковы на всех устройствах). */
object SeedIds {
    fun uuid(key: String): String = UUID.nameUUIDFromBytes("moodlog-seed:$key".toByteArray()).toString()
}
