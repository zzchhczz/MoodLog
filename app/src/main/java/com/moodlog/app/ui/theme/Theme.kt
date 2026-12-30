package com.moodlog.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.moodlog.app.domain.ThemeMode
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density

@Immutable
class MoodLogColors(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val navPill: Color,
    val navPillContent: Color,
    val accent: Color,
    // Liquid Glass: карточки полупрозрачные, фон — градиент с цветными пятнами (см. themedBackground)
    val glass: Boolean = false,
    val bgTop: Color = background,
    val bgBottom: Color = background,
    val blobs: List<Color> = emptyList(),
) {
    fun withAccent(a: Color) = MoodLogColors(isDark, background, card, textPrimary, textSecondary, navPill, navPillContent, a, glass, bgTop, bgBottom, blobs)
}

private val DarkColors = MoodLogColors(
    true, MoodLogPalette.Black, MoodLogPalette.CardDark, Color.White, Color(0xFF9AA0A6),
    MoodLogPalette.NavPillDark, Color(0xFFFF8A8E), MoodLogPalette.Accent,
)
private val AmoledColors = DarkColors.let {
    MoodLogColors(true, Color.Black, Color(0xFF0B0C0D), it.textPrimary, it.textSecondary, it.navPill, it.navPillContent, it.accent)
}
private val LightColors = MoodLogColors(
    false, MoodLogPalette.LightBackground, MoodLogPalette.LightCard, MoodLogPalette.TextDark, Color(0xFF6B7278),
    MoodLogPalette.NavPillLight, Color(0xFFC62F35), MoodLogPalette.Accent,
)

val LocalMoodLogColors = staticCompositionLocalOf { DarkColors }

object MoodTheme {
    val colors: MoodLogColors @Composable get() = LocalMoodLogColors.current
}

@Composable
fun ThemeMode.resolveDark(): Boolean = when (this) {
    ThemeMode.DARK, ThemeMode.AMOLED -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun MoodLogTheme(
    darkTheme: Boolean,
    amoled: Boolean = false,
    dynamic: Boolean = false,
    fontKey: String = "default",
    customFontsJson: String = "",
    fontScale: Float = 1f,
    spec: AppThemeSpec? = null,
    content: @Composable () -> Unit,
) {
    // Готовая тема задаёт все цвета сама; «Классическая» (followsMode) работает по старой схеме (тёмная/светлая/AMOLED).
    val specColors = if (spec != null && !spec.followsMode) spec.toColors() else null
    val c = specColors ?: if (darkTheme && amoled) AmoledColors else if (darkTheme) DarkColors else LightColors
    val ctx = LocalContext.current
    val base = if (c.isDark) {
        darkColorScheme(
            primary = c.accent, onPrimary = Color.White, secondary = MoodLogPalette.Yellow,
            background = c.background, onBackground = c.textPrimary, surface = c.card, onSurface = c.textPrimary,
            surfaceContainerHigh = c.card, surfaceContainer = c.card, surfaceVariant = c.card, onSurfaceVariant = c.textSecondary,
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = Color.White, secondary = MoodLogPalette.Yellow,
            background = c.background, onBackground = c.textPrimary, surface = c.card, onSurface = c.textPrimary,
            surfaceContainerHigh = c.card, surfaceContainer = c.card, surfaceVariant = c.card, onSurfaceVariant = c.textSecondary,
        )
    }
    // Material You: берём только акцентные цвета системы, фон/карточки остаются фирменными.
    val useDynamic = dynamic && Build.VERSION.SDK_INT >= 31 && specColors == null
    val scheme = if (useDynamic) {
        val d = if (c.isDark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        base.copy(primary = d.primary, onPrimary = d.onPrimary, secondary = d.secondary)
    } else base
    val colors = if (useDynamic) c.withAccent(scheme.primary) else c
    val ff = remember(fontKey, customFontsJson) { AppFonts.familyFor(fontKey, customFontsJson, ctx.filesDir) }
    val typo = remember(ff) {
        fun TextStyle.f() = copy(fontFamily = ff)
        AppTypography.copy(
            displayLarge = AppTypography.displayLarge.f(), displayMedium = AppTypography.displayMedium.f(), displaySmall = AppTypography.displaySmall.f(),
            headlineLarge = AppTypography.headlineLarge.f(), headlineMedium = AppTypography.headlineMedium.f(), headlineSmall = AppTypography.headlineSmall.f(),
            titleLarge = AppTypography.titleLarge.f(), titleMedium = AppTypography.titleMedium.f(), titleSmall = AppTypography.titleSmall.f(),
            bodyLarge = AppTypography.bodyLarge.f(), bodyMedium = AppTypography.bodyMedium.f(), bodySmall = AppTypography.bodySmall.f(),
            labelLarge = AppTypography.labelLarge.f(), labelMedium = AppTypography.labelMedium.f(), labelSmall = AppTypography.labelSmall.f(),
        )
    }
    val dens = LocalDensity.current
    CompositionLocalProvider(
        LocalMoodLogColors provides colors,
        LocalDensity provides Density(dens.density, dens.fontScale * fontScale),
    ) {
        MaterialTheme(colorScheme = scheme, typography = typo) {
            // Шрифт применяется и к Text без явного style (LocalTextStyle), а не только к стилям Material.
            androidx.compose.material3.ProvideTextStyle(TextStyle(fontFamily = ff), content)
        }
    }
}
