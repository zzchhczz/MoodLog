package com.moodlog.app.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import com.moodlog.app.R
import com.moodlog.app.domain.DEFAULT_THEME_ID
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

enum class ThemeGroup(@StringRes val titleRes: Int) {
    GLASS(R.string.theme_group_glass),
    CLASSIC(R.string.theme_group_classic),
    LIGHT(R.string.theme_group_light),
    CUSTOM(R.string.theme_group_custom),
}

/** Готовая тема оформления. `followsMode` = «Классическая»: тёмная/светлая/AMOLED выбираются в «Цветовом режиме». */
@Immutable
data class AppThemeSpec(
    val id: String,
    @StringRes val nameRes: Int,
    val group: ThemeGroup,
    val dark: Boolean,
    val background: Color,
    val card: Color, // непрозрачный цвет (диалоги, меню, клавиатура PIN)
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val navPill: Color,
    val navPillContent: Color,
    val glass: Boolean = false,
    val bgTop: Color = background,
    val bgBottom: Color = background,
    val blobs: List<Color> = emptyList(),
    val followsMode: Boolean = false,
    val customName: String? = null,
) {
    fun toColors() = MoodLogColors(
        isDark = dark, background = background, card = card, textPrimary = textPrimary, textSecondary = textSecondary,
        navPill = navPill, navPillContent = navPillContent, accent = accent,
        glass = glass, bgTop = bgTop, bgBottom = bgBottom, blobs = blobs,
    )
}

// ---------- построители ----------

private fun glass(
    id: String, @StringRes name: Int, top: Long, bottom: Long, accent: Long, b1: Long, b2: Long, b3: Long,
) = glassSpec(id, name, ThemeGroup.GLASS, true, Color(top), Color(bottom), Color(accent), listOf(Color(b1), Color(b2), Color(b3)))

private fun glassLight(
    id: String, @StringRes name: Int, top: Long, bottom: Long, accent: Long, b1: Long, b2: Long, b3: Long,
) = glassSpec(id, name, ThemeGroup.GLASS, false, Color(top), Color(bottom), Color(accent), listOf(Color(b1), Color(b2), Color(b3)))

internal fun glassSpec(
    id: String, @StringRes name: Int, group: ThemeGroup, dark: Boolean, top: Color, bottom: Color, accent: Color,
    blobs: List<Color>, customName: String? = null,
): AppThemeSpec = if (dark) AppThemeSpec(
    id, name, group, true, background = bottom, card = lerp(bottom, Color.White, 0.14f),
    textPrimary = Color.White, textSecondary = Color(0xFFB9C0D4), accent = accent,
    navPill = lerp(bottom, accent, 0.32f), navPillContent = accent.lighten(0.35f),
    glass = true, bgTop = top, bgBottom = bottom, blobs = blobs, customName = customName,
) else AppThemeSpec(
    id, name, group, false, background = bottom, card = lerp(bottom, Color.White, 0.7f),
    textPrimary = Color(0xFF1B2233), textSecondary = Color(0xFF5B6478), accent = accent,
    navPill = lerp(Color.White, accent, 0.22f), navPillContent = accent.darken(0.25f),
    glass = true, bgTop = top, bgBottom = bottom, blobs = blobs, customName = customName,
)

internal fun solidSpec(
    id: String, @StringRes name: Int, group: ThemeGroup, dark: Boolean, bg: Color, card: Color, accent: Color,
    customName: String? = null,
): AppThemeSpec = if (dark) AppThemeSpec(
    id, name, group, true, bg, card, Color.White, Color(0xFF9AA0A6), accent,
    navPill = lerp(card, accent, 0.28f), navPillContent = accent.lighten(0.3f), customName = customName,
) else AppThemeSpec(
    id, name, group, false, bg, card, Color(0xFF1E2124), Color(0xFF6B7278), accent,
    navPill = lerp(Color.White, accent, 0.2f), navPillContent = accent.darken(0.25f), customName = customName,
)

private fun dark(id: String, @StringRes name: Int, bg: Long, card: Long, accent: Long) =
    solidSpec(id, name, ThemeGroup.CLASSIC, true, Color(bg), Color(card), Color(accent))

private fun light(id: String, @StringRes name: Int, bg: Long, accent: Long) =
    solidSpec(id, name, ThemeGroup.LIGHT, false, Color(bg), Color.White, Color(accent))

// ---------- каталог ----------

object AppThemes {
    val classic = AppThemeSpec(
        "classic", R.string.theme_classic, ThemeGroup.CLASSIC, true,
        MoodLogPalette.Black, MoodLogPalette.CardDark, Color.White, Color(0xFF9AA0A6), MoodLogPalette.Accent,
        MoodLogPalette.NavPillDark, Color(0xFFFF8A8E), followsMode = true,
    )

    val all: List<AppThemeSpec> = listOf(
        // Liquid Glass (по умолчанию — первая) и подтемы
        glass("glass_ocean", R.string.theme_glass_ocean, 0xFF0A1330, 0xFF04060F, 0xFF6EA8FF, 0xFF2F6BFF, 0xFF7C4DFF, 0xFF22D3EE),
        glass("glass_aurora", R.string.theme_glass_aurora, 0xFF06201F, 0xFF050B14, 0xFF5EEAD4, 0xFF14B8A6, 0xFF8B5CF6, 0xFF22C55E),
        glass("glass_sunset", R.string.theme_glass_sunset, 0xFF2A0E24, 0xFF0F0710, 0xFFFF9E6B, 0xFFFF7A45, 0xFFFF3D81, 0xFF8E44FF),
        glass("glass_rose", R.string.theme_glass_rose, 0xFF2B0B1F, 0xFF0E0610, 0xFFFF7DB0, 0xFFFF4D94, 0xFFC026D3, 0xFFFB7185),
        glass("glass_violet", R.string.theme_glass_violet, 0xFF170F3A, 0xFF07050F, 0xFFB79CFF, 0xFF7C3AED, 0xFF4F46E5, 0xFFC084FC),
        glass("glass_mint", R.string.theme_glass_mint, 0xFF0A2A22, 0xFF04100D, 0xFF6EE7B7, 0xFF10B981, 0xFF34D399, 0xFF06B6D4),
        glass("glass_amber", R.string.theme_glass_amber, 0xFF2A1706, 0xFF0E0803, 0xFFFFB347, 0xFFF59E0B, 0xFFEF4444, 0xFFFB923C),
        glass("glass_graphite", R.string.theme_glass_graphite, 0xFF1B1F2B, 0xFF07080C, 0xFFA5B4FC, 0xFF64748B, 0xFF475569, 0xFF94A3B8),
        glassLight("glass_frost", R.string.theme_glass_frost, 0xFFEAF3FF, 0xFFF6EEFF, 0xFF3B82F6, 0xFF7CB7FF, 0xFFC4A8FF, 0xFF9BE7FF),
        glassLight("glass_peach", R.string.theme_glass_peach, 0xFFFFF1E8, 0xFFFFE8F0, 0xFFF4694B, 0xFFFFB38A, 0xFFFF9EC0, 0xFFFFD27A),
        // Классические тёмные
        classic,
        dark("midnight", R.string.theme_midnight, 0xFF0B1020, 0xFF151B30, 0xFF6C8CFF),
        dark("forest", R.string.theme_forest, 0xFF0D1511, 0xFF16231B, 0xFF5FD38D),
        dark("mocha", R.string.theme_mocha, 0xFF17110D, 0xFF241A14, 0xFFD9A066),
        dark("plum", R.string.theme_plum, 0xFF150E1A, 0xFF21172A, 0xFFD77BFF),
        dark("deep_ocean", R.string.theme_deep_ocean, 0xFF0A1418, 0xFF112228, 0xFF38C5D9),
        dark("ember", R.string.theme_ember, 0xFF160D0B, 0xFF271713, 0xFFFF7043),
        dark("nordic", R.string.theme_nordic, 0xFF0F141B, 0xFF1A222C, 0xFF88C0D0),
        dark("graphite", R.string.theme_graphite, 0xFF121212, 0xFF1E1E1E, 0xFFB0BEC5),
        // Светлые
        light("sakura", R.string.theme_sakura, 0xFFFFF4F6, 0xFFE8658B),
        light("mint_light", R.string.theme_mint_light, 0xFFF0F9F4, 0xFF2FA36B),
        light("sky", R.string.theme_sky, 0xFFF1F7FD, 0xFF2F80ED),
        light("sand", R.string.theme_sand, 0xFFFAF5EB, 0xFFC98A2B),
        light("lavender", R.string.theme_lavender, 0xFFF6F2FD, 0xFF7E57C2),
        light("grapefruit", R.string.theme_grapefruit, 0xFFFFF3EF, 0xFFF2543D),
    )

    private val byId = all.associateBy { it.id }

    fun resolve(id: String, customJson: String): AppThemeSpec =
        byId[id] ?: CustomThemes.decode(customJson).firstOrNull { it.id == id }?.toSpec() ?: byId.getValue(DEFAULT_THEME_ID)
}

// ---------- свои темы (хранятся в DataStore как JSON) ----------

data class CustomTheme(val id: String, val name: String, val dark: Boolean, val glass: Boolean, val accent: Int, val bg: Int)

object CustomThemes {
    fun decode(json: String): List<CustomTheme> = runCatching {
        val a = JSONArray(json)
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            CustomTheme(o.getString("id"), o.getString("name"), o.getBoolean("dark"), o.getBoolean("glass"), o.getInt("accent"), o.getInt("bg"))
        }
    }.getOrDefault(emptyList())

    fun encode(list: List<CustomTheme>): String = JSONArray().also { arr ->
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("dark", it.dark).put("glass", it.glass).put("accent", it.accent).put("bg", it.bg))
        }
    }.toString()
}

fun CustomTheme.toSpec(): AppThemeSpec {
    val a = Color(accent)
    val base = Color(bg)
    return if (glass) {
        val bottom = if (dark) base.darken(0.55f) else base.lighten(0.5f)
        glassSpec(id, 0, ThemeGroup.CUSTOM, dark, base, bottom, a, listOf(a, a.shiftHue(60f), a.shiftHue(-50f)), customName = name)
    } else {
        solidSpec(id, 0, ThemeGroup.CUSTOM, dark, base, if (dark) base.lighten(0.08f) else Color.White, a, customName = name)
    }
}

private fun Color.shiftHue(deg: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    hsv[0] = (hsv[0] + deg + 360f) % 360f
    return Color(android.graphics.Color.HSVToColor(hsv))
}

// ---------- фон ----------

/**
 * Фон приложения в стиле GlassAlarm: вертикальный градиент + плавающие светящиеся сферы
 * (Liquid / Frosted Glass) или спокойный минималистичный градиент.
 * [drift] — небольшое смещение сфер для плавной анимации (от -1 до 1).
 */
fun Modifier.themedBackground(c: MoodLogColors, drift: Float = 0f): Modifier = drawBehind {
    drawRect(Brush.verticalGradient(listOf(c.bgTop, c.bgBottom)))
    if (!c.glass) return@drawBehind
    val w = size.width
    val h = size.height
    val dx = drift * w * 0.026f
    val dy = drift * h * 0.018f
    val strength = 1f

    // Sphere A — upper right, warm primary glow.
    run {
        val center = Offset(w * 0.92f + dx, h * 0.06f + dy)
        val r = w * 0.86f
        val a = if (c.isFrosted) 0.36f else 0.44f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(c.glowA.copy(alpha = a * strength), c.glowA.copy(alpha = 0.12f * strength), Color.Transparent),
                center = center, radius = r,
            ),
            radius = r, center = center,
        )
    }
    // Sphere B — left middle, secondary glow.
    run {
        val center = Offset(w * 0.04f - dx * 0.7f, h * 0.42f - dy * 0.7f)
        val r = w * 0.74f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(c.glowB.copy(alpha = 0.30f * strength), c.glowB.copy(alpha = 0.07f * strength), Color.Transparent),
                center = center, radius = r,
            ),
            radius = r, center = center,
        )
    }
    // Sphere C — lower right, accent pulse.
    run {
        val center = Offset(w * 0.86f + dx * 0.6f, h * 0.96f + dy * 0.6f)
        val r = w * 0.90f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(c.glowC.copy(alpha = 0.28f * strength), c.glowC.copy(alpha = 0.05f * strength), Color.Transparent),
                center = center, radius = r,
            ),
            radius = r, center = center,
        )
    }
    // Diagonal light sheet, like light across glass.
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                c.specular.copy(alpha = if (c.isFrosted) 0.30f else 0.055f),
                Color.Transparent,
                c.specular.copy(alpha = if (c.isFrosted) 0.14f else 0.022f),
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h * 0.55f),
        ),
    )
    if (!c.isFrosted) {
        // Static micro specks (drawn once, not animated).
        for (i in 0 until 30) {
            val x = ((i * 73 + 17) % 101) / 101f * w
            val y = ((i * 37 + 11) % 97) / 97f * h
            val a = 0.035f + 0.075f * (((i * 13) % 7) / 7f)
            drawCircle(Color.White.copy(alpha = a), radius = 1.1f * density, center = Offset(x, y))
        }
    }
}
