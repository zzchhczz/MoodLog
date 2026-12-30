package com.moodlog.app.data

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Фото и аудио хранятся в filesDir/photos и filesDir/audio. */
@Singleton
class MediaStorage @Inject constructor(@ApplicationContext private val ctx: Context) {
    private fun dir(name: String) = File(ctx.filesDir, name).apply { mkdirs() }

    suspend fun importPhoto(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val f = File(dir("photos"), "${UUID.randomUUID()}.jpg")
            ctx.contentResolver.openInputStream(uri)!!.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
            Uri.fromFile(f).toString()
        }.getOrNull()
    }

    fun newAudioFile(): File = File(dir("audio"), "${UUID.randomUUID()}.m4a")

    fun delete(uriString: String) {
        val path = Uri.parse(uriString).path ?: return
        if (path.startsWith(ctx.filesDir.absolutePath)) runCatching { File(path).delete() }
    }
}
