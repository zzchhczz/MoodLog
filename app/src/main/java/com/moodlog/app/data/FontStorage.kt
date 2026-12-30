package com.moodlog.app.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import com.moodlog.app.domain.CustomFont
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Загруженные пользователем шрифты: копируются в filesDir/fonts, проверяются на настоящий TTF/OTF. */
@Singleton
class FontStorage @Inject constructor(@ApplicationContext private val ctx: Context) {
    private fun dir() = File(ctx.filesDir, "fonts").apply { mkdirs() }

    private fun displayName(uri: Uri): String? = runCatching {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment

    /** Заголовок sfnt: 00 01 00 00 (TrueType), "true", "OTTO" (CFF-OpenType). Коллекции .ttc не поддерживаются. */
    private fun looksLikeFont(f: File): Boolean {
        if (f.length() < 256 || f.length() > 25L * 1024 * 1024) return false
        val h = ByteArray(4)
        f.inputStream().use { if (it.read(h) != 4) return false }
        val tag = String(h, Charsets.ISO_8859_1)
        val ok = (h[0].toInt() == 0 && h[1].toInt() == 1 && h[2].toInt() == 0 && h[3].toInt() == 0) || tag == "true" || tag == "OTTO"
        if (!ok) return false
        // Android должен суметь разобрать файл как шрифт (createFromFile для битого файла бросает исключение).
        return runCatching { Typeface.createFromFile(f) }.isSuccess
    }

    /** null = файл не является шрифтом или не удалось прочитать. */
    suspend fun import(uri: Uri): CustomFont? = withContext(Dispatchers.IO) {
        runCatching {
            val shown = displayName(uri) ?: "Font"
            val id = UUID.randomUUID().toString()
            val ext = if (shown.endsWith(".otf", ignoreCase = true)) "otf" else "ttf"
            val f = File(dir(), "$id.$ext")
            ctx.contentResolver.openInputStream(uri)!!.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
            if (!looksLikeFont(f)) { f.delete(); null }
            else CustomFont(id, shown.substringBeforeLast('.').trim().ifEmpty { "Font" }.take(40), f.name)
        }.getOrNull()
    }

    fun delete(font: CustomFont) { runCatching { File(dir(), font.file).delete() } }
}
