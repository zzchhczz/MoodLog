package com.moodlog.app.ui.theme

import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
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

val AppTypography = Typography()
