package com.moodlog.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import com.moodlog.app.domain.ThemeMode

/** The three appearance families inspired by GlassAlarm. */
enum class StyleMode(val key: String) {
    MINIMAL("minimal"),
    LIQUID_GLASS("glass"),
    FROSTED_GLASS("frosted");

    companion object {
        fun fromKey(key: String?): StyleMode = entries.firstOrNull { it.key == key } ?: LIQUID_GLASS
    }
}

/** Accent palettes shared by every style. */
enum class PaletteKey(val key: String) {
    GLASS_DARK("glass_dark"),
    CRIMSON("crimson"),
    BLUE("blue"),
    VIOLET("violet"),
    EMERALD("emerald"),
    ORANGE("orange"),
    SOLAR("solar"),
    TEAL("teal"),
    ROSE("rose"),
    MINIMAL("minimal");

    companion object {
        fun fromKey(key: String?): PaletteKey = entries.firstOrNull { it.key == key } ?: CRIMSON
    }
}

private data class PaletteDef(
    val primary: Color,
    val secondary: Color,
    val glow: Color,
    val onAccent: Color,
    val lightPrimary: Color,
    val lightSecondary: Color,
    val lightGlow: Color,
)

private fun paletteDef(id: PaletteKey): PaletteDef = when (id) {
    PaletteKey.GLASS_DARK -> PaletteDef(
        Color(0xFFA5B4FF), Color(0xFF7DD3FC), Color(0xFF5B6CFF), Color(0xFF0A0A1A),
        Color(0xFF4F5BD5), Color(0xFF3B82F6), Color(0xFF6366F1),
    )
    PaletteKey.CRIMSON -> PaletteDef(
        Color(0xFFFF3B5C), Color(0xFFFF8A9A), Color(0xFFE11D48), Color(0xFFFFFFFF),
        Color(0xFFE11D48), Color(0xFFFB7185), Color(0xFFF43F5E),
    )
    PaletteKey.BLUE -> PaletteDef(
        Color(0xFF3B9EFF), Color(0xFF7DD3FC), Color(0xFF2563EB), Color(0xFF06101F),
        Color(0xFF2563EB), Color(0xFF0EA5E9), Color(0xFF3B82F6),
    )
    PaletteKey.VIOLET -> PaletteDef(
        Color(0xFFA78BFA), Color(0xFFE0C3FC), Color(0xFF7C3AED), Color(0xFF120A24),
        Color(0xFF7C3AED), Color(0xFFA855F7), Color(0xFF8B5CF6),
    )
    PaletteKey.EMERALD -> PaletteDef(
        Color(0xFF34D399), Color(0xFFA7F3D0), Color(0xFF059669), Color(0xFF04150E),
        Color(0xFF059669), Color(0xFF10B981), Color(0xFF10B981),
    )
    PaletteKey.ORANGE -> PaletteDef(
        Color(0xFFFB923C), Color(0xFFFDBA74), Color(0xFFEA580C), Color(0xFF1D0B02),
        Color(0xFFEA580C), Color(0xFFF97316), Color(0xFFFB923C),
    )
    PaletteKey.SOLAR -> PaletteDef(
        Color(0xFFFACC15), Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF1A1400),
        Color(0xFFD97706), Color(0xFFEAB308), Color(0xFFF59E0B),
    )
    PaletteKey.TEAL -> PaletteDef(
        Color(0xFF2DD4BF), Color(0xFF99F6E4), Color(0xFF0D9488), Color(0xFF031A17),
        Color(0xFF0D9488), Color(0xFF14B8A6), Color(0xFF14B8A6),
    )
    PaletteKey.ROSE -> PaletteDef(
        Color(0xFFF472B6), Color(0xFFFBCFE8), Color(0xFFDB2777), Color(0xFF250617),
        Color(0xFFDB2777), Color(0xFFEC4899), Color(0xFFF472B6),
    )
    PaletteKey.MINIMAL -> PaletteDef(
        Color(0xFFE5E7EB), Color(0xFFFFFFFF), Color(0xFF9CA3AF), Color(0xFF0B0B0F),
        Color(0xFF4B5563), Color(0xFF6B7280), Color(0xFF9CA3AF),
    )
}

/** Small two-colour preview used by palette cells and the welcome screen. */
fun palettePreview(id: PaletteKey, style: StyleMode): Pair<Color, Color> {
    val p = paletteDef(id)
    return if (style == StyleMode.FROSTED_GLASS) p.lightPrimary to p.lightSecondary else p.primary to p.secondary
}

@Immutable
data class MoodLogColors(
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
    // ---- GlassAlarm design tokens ----
    val style: StyleMode = StyleMode.MINIMAL,
    val isFrosted: Boolean = false,
    val isGlass: Boolean = glass,
    val isLight: Boolean = !isDark,
    val cardTop: Color = card,
    val cardBottom: Color = card,
    val cardBorderStrong: Color = Color.White.copy(alpha = 0.25f),
    val cardBorder: Color = Color.White.copy(alpha = 0.12f),
    val cardBorderSoft: Color = Color.White.copy(alpha = 0.04f),
    val textTertiary: Color = textSecondary.copy(alpha = 0.65f),
    val accentSecondary: Color = accent,
    val glowA: Color = blobs.getOrElse(0) { accent },
    val glowB: Color = blobs.getOrElse(1) { accentSecondary },
    val glowC: Color = blobs.getOrElse(2) { accent },
    val onAccent: Color = Color.White,
    val surface: Color = card,
    val surfaceHigh: Color = card,
    val fieldBg: Color = card,
    val fieldBorder: Color = Color.White.copy(alpha = 0.12f),
    val divider: Color = Color.White.copy(alpha = 0.07f),
    val success: Color = Color(0xFF34D399),
    val danger: Color = Color(0xFFFF5D7A),
    val navBackground: Color = card,
    val navSelected: Color = Color.White.copy(alpha = 0.10f),
    val sheet: Color = card,
    val dialog: Color = card,
    val scrim: Color = Color.Black,
    val specular: Color = Color.White,
    val shadow: Color = Color.Black,
) {
    fun withAccent(a: Color) = copy(accent = a)
}

val LocalMoodLogColors = staticCompositionLocalOf {
    buildMoodLogColors(StyleMode.LIQUID_GLASS, PaletteKey.CRIMSON, 0.5f, darkTheme = true)
}

object MoodTheme {
    val colors: MoodLogColors @Composable get() = LocalMoodLogColors.current
}

@Composable
fun ThemeMode.resolveDark(): Boolean = when (this) {
    ThemeMode.DARK, ThemeMode.AMOLED -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

/** Builds the complete colour token set for the chosen style, palette and glass density. */
fun buildMoodLogColors(
    style: StyleMode,
    palette: PaletteKey = PaletteKey.CRIMSON,
    glassDepth: Float = 0.5f,
    darkTheme: Boolean = true,
    amoled: Boolean = false,
): MoodLogColors {
    val p = paletteDef(palette)
    val depth = 0.55f + glassDepth.coerceIn(0f, 1f) * 0.9f
    return when (style) {
        StyleMode.LIQUID_GLASS -> MoodLogColors(
            isDark = true,
            background = Color(0xFF04050B),
            card = Color(0xFF0B0F1F),
            textPrimary = Color(0xFFF8FAFF),
            textSecondary = Color(0xFFC6D0E8),
            navPill = p.primary.copy(alpha = 0.18f),
            navPillContent = p.secondary,
            accent = p.primary,
            glass = true,
            bgTop = Color(0xFF070A16),
            bgBottom = Color(0xFF04050B),
            blobs = listOf(p.glow, p.secondary, p.primary),
            style = style,
            isFrosted = false,
            isGlass = true,
            isLight = false,
            cardTop = Color(0xFFB9CAFF).copy(alpha = 0.105f * depth),
            cardBottom = Color(0xFF9FB4FF).copy(alpha = 0.038f * depth),
            cardBorderStrong = Color.White.copy(alpha = 0.34f),
            cardBorder = Color.White.copy(alpha = 0.13f),
            cardBorderSoft = Color.White.copy(alpha = 0.035f),
            textTertiary = Color(0xFF8D99B8),
            accentSecondary = p.secondary,
            glowA = p.glow,
            glowB = p.secondary,
            glowC = p.primary,
            onAccent = p.onAccent,
            surface = Color.White.copy(alpha = 0.065f * depth),
            surfaceHigh = Color.White.copy(alpha = 0.11f * depth),
            fieldBg = Color.White.copy(alpha = 0.055f * depth),
            fieldBorder = Color.White.copy(alpha = 0.13f),
            divider = Color.White.copy(alpha = 0.07f),
            navBackground = Color(0xFF0E1226).copy(alpha = 0.58f),
            navSelected = Color.White.copy(alpha = 0.12f),
            sheet = Color(0xFF0B0F1F),
            dialog = Color(0xFF10152A),
            scrim = Color.Black,
            specular = Color.White,
            shadow = Color.Black,
        )
        StyleMode.FROSTED_GLASS -> MoodLogColors(
            isDark = false,
            background = Color(0xFFDCE4F4),
            card = Color(0xFFF6F8FD),
            textPrimary = Color(0xFF0F1320),
            textSecondary = Color(0xFF4B556B),
            navPill = Color.White.copy(alpha = 0.88f),
            navPillContent = p.lightPrimary,
            accent = p.lightPrimary,
            glass = true,
            bgTop = Color(0xFFF3F6FD),
            bgBottom = Color(0xFFDCE4F4),
            blobs = listOf(p.lightGlow, p.secondary, p.primary),
            style = style,
            isFrosted = true,
            isGlass = true,
            isLight = true,
            cardTop = Color.White.copy(alpha = (0.68f * depth).coerceAtMost(0.94f)),
            cardBottom = Color.White.copy(alpha = (0.36f * depth).coerceAtMost(0.82f)),
            cardBorderStrong = Color.White.copy(alpha = 0.98f),
            cardBorder = Color.White.copy(alpha = 0.72f),
            cardBorderSoft = Color.White.copy(alpha = 0.28f),
            textTertiary = Color(0xFF8792A8),
            accentSecondary = p.lightSecondary,
            glowA = p.lightGlow,
            glowB = p.secondary,
            glowC = p.primary,
            onAccent = Color.White,
            surface = Color.White.copy(alpha = (0.50f * depth).coerceAtMost(0.85f)),
            surfaceHigh = Color.White.copy(alpha = (0.72f * depth).coerceAtMost(0.95f)),
            fieldBg = Color.White.copy(alpha = (0.56f * depth).coerceAtMost(0.9f)),
            fieldBorder = Color.White.copy(alpha = 0.90f),
            divider = Color(0xFF0F1320).copy(alpha = 0.08f),
            success = Color(0xFF059669),
            danger = Color(0xFFE11D48),
            navBackground = Color.White.copy(alpha = (0.62f * depth).coerceAtMost(0.9f)),
            navSelected = Color.White.copy(alpha = 0.88f),
            sheet = Color(0xFFF6F8FD),
            dialog = Color(0xFFF8FAFF),
            scrim = Color(0xFFE7EDF9),
            specular = Color.White,
            shadow = Color(0xFF1B2A4A),
        )
        StyleMode.MINIMAL -> {
            val dark = darkTheme
            val bg = when {
                !dark -> Color(0xFFF7F7F8)
                amoled -> Color(0xFF000000)
                else -> Color(0xFF08080D)
            }
            val cardBg = when {
                !dark -> Color(0xFFFFFFFF)
                amoled -> Color(0xFF0B0C0D)
                else -> Color(0xFF15151B)
            }
            val surfaceTone = when {
                !dark -> Color(0xFFF0F0F3)
                amoled -> Color(0xFF111214)
                else -> Color(0xFF1A1A21)
            }
            val secondaryTone = when {
                !dark -> Color(0xFF62626E)
                amoled -> Color(0xFFA2A2AE)
                else -> Color(0xFFA2A2AE)
            }
            val tertiaryTone = when {
                !dark -> Color(0xFF9A9AA6)
                else -> Color(0xFF6B6B76)
            }
            MoodLogColors(
                isDark = dark,
                background = bg,
                card = cardBg,
                textPrimary = if (dark) Color(0xFFF5F5F7) else Color(0xFF17171D),
                textSecondary = secondaryTone,
                navPill = p.primary.copy(alpha = 0.18f),
                navPillContent = p.primary,
                accent = p.primary.takeIf { palette != PaletteKey.MINIMAL } ?: if (dark) Color(0xFFE5E7EB) else Color(0xFF17171D),
                glass = false,
                bgTop = if (dark) bg else Color(0xFFFFFFFF),
                bgBottom = if (dark) bg else Color(0xFFF1F1F4),
                blobs = emptyList(),
                style = style,
                isFrosted = false,
                isGlass = false,
                isLight = !dark,
                cardTop = surfaceTone,
                cardBottom = cardBg,
                cardBorderStrong = if (dark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.14f),
                cardBorder = if (dark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.07f),
                cardBorderSoft = if (dark) Color.White.copy(alpha = 0.025f) else Color.Black.copy(alpha = 0.025f),
                textTertiary = tertiaryTone,
                accentSecondary = if (palette == PaletteKey.MINIMAL) {
                    if (dark) Color(0xFFFFFFFF) else Color(0xFF4B5563)
                } else p.secondary,
                glowA = p.glow,
                glowB = p.secondary,
                glowC = p.primary,
                onAccent = if (palette == PaletteKey.MINIMAL) {
                    if (dark) Color(0xFF0B0B0F) else Color.White
                } else p.onAccent,
                surface = surfaceTone,
                surfaceHigh = when {
                    !dark -> Color(0xFFFFFFFF)
                    amoled -> Color(0xFF18191C)
                    else -> Color(0xFF23232C)
                },
                fieldBg = when {
                    !dark -> Color.White
                    amoled -> Color(0xFF121316)
                    else -> Color(0xFF17171D)
                },
                fieldBorder = if (dark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.10f),
                divider = if (dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.07f),
                navBackground = if (dark) Color(0xFF0C0C11) else Color.White.copy(alpha = 0.92f),
                navSelected = if (dark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f),
                sheet = if (dark) cardBg else Color.White,
                dialog = if (dark) Color(0xFF17171D) else Color.White,
                scrim = Color.Black,
                specular = Color.White,
                shadow = Color.Black,
            )
        }
    }
}

/** Legacy palette constants kept for screens that reference them directly. */
private val DarkColors = buildMoodLogColors(StyleMode.LIQUID_GLASS, PaletteKey.CRIMSON)
private val LightColors = buildMoodLogColors(StyleMode.FROSTED_GLASS, PaletteKey.CRIMSON, darkTheme = false)

@Composable
fun MoodLogTheme(
    darkTheme: Boolean,
    amoled: Boolean = false,
    dynamic: Boolean = false,
    fontKey: String = "default",
    customFontsJson: String = "",
    fontScale: Float = 1f,
    spec: AppThemeSpec? = null,
    style: StyleMode = StyleMode.LIQUID_GLASS,
    palette: PaletteKey = PaletteKey.CRIMSON,
    glassDepth: Float = 0.5f,
    content: @Composable () -> Unit,
) {
    // Legacy "spec" is intentionally ignored: the new GlassAlarm-style engine owns all colours.
    val c = remember(style, palette, glassDepth, darkTheme, amoled) {
        buildMoodLogColors(style, palette, glassDepth, darkTheme, amoled)
    }
    val ctx = LocalContext.current
    val base = if (c.isDark) {
        darkColorScheme(
            primary = c.accent, onPrimary = c.onAccent, secondary = c.accentSecondary,
            background = c.background, onBackground = c.textPrimary, surface = c.card, onSurface = c.textPrimary,
            surfaceContainerHigh = c.card, surfaceContainer = c.card, surfaceVariant = c.surfaceHigh, onSurfaceVariant = c.textSecondary,
            outline = c.cardBorder, outlineVariant = c.divider, error = c.danger, onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = c.onAccent, secondary = c.accentSecondary,
            background = c.background, onBackground = c.textPrimary, surface = c.card, onSurface = c.textPrimary,
            surfaceContainerHigh = c.card, surfaceContainer = c.card, surfaceVariant = c.surfaceHigh, onSurfaceVariant = c.textSecondary,
            outline = c.cardBorder, outlineVariant = c.divider, error = c.danger, onError = Color.White,
        )
    }
    // Material You: only tint the accent; surfaces stay faithful to the chosen style.
    val useDynamic = dynamic && Build.VERSION.SDK_INT >= 31 && style == StyleMode.MINIMAL
    val scheme = if (useDynamic) {
        val d = if (c.isDark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        base.copy(primary = d.primary, onPrimary = d.onPrimary, secondary = d.secondary)
    } else base
    val colors = if (useDynamic) c.copy(accent = scheme.primary, accentSecondary = scheme.secondary) else c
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
