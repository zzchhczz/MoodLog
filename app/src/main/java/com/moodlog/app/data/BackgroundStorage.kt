package com.moodlog.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/** Фото на заднем фоне приложения: уменьшается до разумного размера и сохраняется в filesDir/background. */
@Singleton
class BackgroundStorage @Inject constructor(@ApplicationContext private val ctx: Context) {
    private fun dir() = File(ctx.filesDir, "background").apply { mkdirs() }

    fun file(name: String): File = File(dir(), name)

    /** Возвращает имя нового файла или null, если картинку прочитать не удалось. Каждый импорт — новое имя (кэш Coil не залипает). */
    suspend fun import(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, opts) }
            require(opts.outWidth > 0 && opts.outHeight > 0)
            val maxSide = 2200
            var sample = 1
            while (max(opts.outWidth, opts.outHeight) / (sample * 2) >= maxSide) sample *= 2
            val decoded = ctx.contentResolver.openInputStream(uri)!!.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }!!
            val rotation = ctx.contentResolver.openInputStream(uri)!!.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }
            var bmp = decoded
            val scale = maxSide.toFloat() / max(bmp.width, bmp.height)
            if (scale < 1f || rotation != 0f) {
                val m = Matrix().apply { if (scale < 1f) postScale(scale, scale); if (rotation != 0f) postRotate(rotation) }
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            }
            val name = "bg_${UUID.randomUUID()}.jpg"
            file(name).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            name
        }.getOrNull()
    }

    /** Удалить все файлы фона, кроме [keep]. */
    fun cleanup(keep: String?) {
        dir().listFiles()?.forEach { if (it.name != keep) runCatching { it.delete() } }
    }
}
