package com.moodlog.app.ui.theme

import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.moodlog.app.R
import com.moodlog.app.domain.CustomFont
import com.moodlog.app.domain.CustomFonts
import java.io.File

/** Roboto = системный шрифт Android. */
val RobotoFamily: FontFamily = FontFamily.Default

/** Переменный шрифт (ось wght) из res/font: настоящие начертания Normal…ExtraBold, без синтетического жирного. */
@OptIn(ExperimentalTextApi::class)
private fun variable(@FontRes res: Int): FontFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold).map { w ->
        Font(res, w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight)))
    },
)

/** Nunito — шрифт онбординга и один из встроенных (OFL, кириллица + латиница). */
val NunitoFamily: FontFamily = variable(R.font.nunito)

/** Встроенный шрифт: ключ хранится в настройках, имя — собственное название шрифта (не переводится). */
class BuiltInFont(val key: String, val name: String?, val family: FontFamily)

object AppFonts {
    /** name == null → показываем строку font_default. */
    val builtIn: List<BuiltInFont> = listOf(
        BuiltInFont("default", null, RobotoFamily),
        BuiltInFont("nunito", "Nunito", NunitoFamily),
        BuiltInFont("montserrat", "Montserrat", variable(R.font.montserrat)),
        BuiltInFont("lora", "Lora", variable(R.font.lora)),
        BuiltInFont("roboto_mono", "Roboto Mono", variable(R.font.roboto_mono)),
        BuiltInFont("comfortaa", "Comfortaa", variable(R.font.comfortaa)),
        BuiltInFont("caveat", "Caveat", variable(R.font.caveat)),
    )

    /** Ключи старых версий → ближайшие настоящие шрифты. */
    private val legacy = mapOf("sans" to "default", "serif" to "lora", "mono" to "roboto_mono", "cursive" to "caveat")

    const val CUSTOM_PREFIX = "custom:"
    fun customKey(id: String) = CUSTOM_PREFIX + id

    private val customCache = HashMap<String, FontFamily>()

    private fun customFamily(filesDir: File, f: CustomFont): FontFamily? {
        val file = File(File(filesDir, "fonts"), f.file)
        if (!file.isFile) return null
        return customCache.getOrPut(file.absolutePath) { FontFamily(Font(file, FontWeight.Normal)) }
    }

    /** Семейство по ключу; для своих шрифтов читается файл из filesDir/fonts. Неизвестный/потерянный ключ → системный. */
    fun familyFor(key: String, customFontsJson: String, filesDir: File): FontFamily {
        val k = legacy[key] ?: key
        if (k.startsWith(CUSTOM_PREFIX)) {
            val id = k.removePrefix(CUSTOM_PREFIX)
            val f = CustomFonts.decode(customFontsJson).firstOrNull { it.id == id } ?: return RobotoFamily
            return customFamily(filesDir, f) ?: RobotoFamily
        }
        return builtIn.firstOrNull { it.key == k }?.family ?: RobotoFamily
    }
}

/** Airy 2026 typography: medium display weights, tighter tracking on big numerals. */
val AppTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Medium, fontSize = 46.sp, lineHeight = 50.sp, letterSpacing = (-1.4).sp),
        displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Medium, fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = (-1.2).sp),
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Medium, fontSize = 33.sp, lineHeight = 38.sp, letterSpacing = (-0.8).sp),
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Medium, fontSize = 28.sp, lineHeight = 33.sp, letterSpacing = (-0.4).sp),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 29.sp, letterSpacing = (-0.3).sp),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 25.sp),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Medium, fontSize = 19.sp, lineHeight = 24.sp),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 21.sp),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
        bodyLarge = base.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = base.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
        labelMedium = base.labelMedium.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
        labelSmall = base.labelSmall.copy(fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 13.sp),
    )
}
