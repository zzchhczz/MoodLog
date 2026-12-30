package com.moodlog.app.ui.activities

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moodlog.app.data.MediaStorage
import com.moodlog.app.data.db.ActivityEntity
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.data.prefs.SettingsRepository
import com.moodlog.app.data.repo.ActivityRepository
import com.moodlog.app.data.repo.EntryRepository
import com.moodlog.app.data.repo.MoodRepository
import com.moodlog.app.domain.FaceStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ActivityUiState(
    val mood: MoodLevelEntity? = null,
    val faceStyle: FaceStyle = FaceStyle.FILLED,
    val activities: List<ActivityEntity> = emptyList(),
    val selected: Set<Long> = emptySet(),
    val note: String = "",
    val photos: List<String> = emptyList(),
    val audioUri: String? = null,
    val recording: Boolean = false,
    val recordSeconds: Int = 0,
    val playing: Boolean = false,
    val saving: Boolean = false,
)

private data class Draft(
    val selected: Set<Long> = emptySet(), val note: String = "", val photos: List<String> = emptyList(),
    val audio: String? = null, val recording: Boolean = false, val seconds: Int = 0,
    val playing: Boolean = false, val saving: Boolean = false,
)

@HiltViewModel
class ActivityViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val entries: EntryRepository,
    moodRepository: MoodRepository,
    private val activityRepository: ActivityRepository,
    settings: SettingsRepository,
    private val media: MediaStorage,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val epochDay: Long = savedStateHandle.get<Long>("epochDay")!!
    private val moodId: Long = savedStateHandle.get<Long>("moodId")!!
    private val minuteOfDay: Int = savedStateHandle.get<Int>("minute")!!

    private val draft = MutableStateFlow(Draft())
    private var initialPhotos: List<String> = emptyList()
    private var initialAudio: String? = null
    private var saved = false
    private var recorder: MediaRecorder? = null
    private var recordingFile: java.io.File? = null
    private var tickJob: Job? = null
    private var player: MediaPlayer? = null

    val uiState: StateFlow<ActivityUiState> = combine(
        draft, moodRepository.moods, activityRepository.activities, settings.settings,
    ) { d, moods, acts, s ->
        ActivityUiState(
            mood = moods.firstOrNull { it.id == moodId }, faceStyle = s.faceStyle, activities = acts,
            selected = d.selected, note = d.note, photos = d.photos, audioUri = d.audio, recording = d.recording,
            recordSeconds = d.seconds, playing = d.playing, saving = d.saving,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ActivityUiState())

    init {
        viewModelScope.launch {
            val e = entries.getByDay(epochDay)?.takeIf { !it.deleted }
            if (e != null) {
                initialPhotos = e.photoUris
                initialAudio = e.audioUri
                draft.update { it.copy(selected = entries.activityIds(e.id).toSet(), note = e.note, photos = e.photoUris, audio = e.audioUri) }
            }
        }
    }

    fun toggle(id: Long) = draft.update { it.copy(selected = if (id in it.selected) it.selected - id else it.selected + id) }
    fun setNote(t: String) = draft.update { it.copy(note = t) }

    fun addActivity(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { toggle(activityRepository.add(name)) }
    }

    fun addPhotos(uris: List<Uri>) {
        viewModelScope.launch {
            val imported = uris.mapNotNull { media.importPhoto(it) }
            draft.update { it.copy(photos = (it.photos + imported).take(8)) }
        }
    }

    fun removePhoto(uri: String) {
        if (uri !in initialPhotos) media.delete(uri)
        draft.update { it.copy(photos = it.photos - uri) }
    }

    // ---- голосовая заметка ----
    @Suppress("DEPRECATION")
    private fun newRecorder(): MediaRecorder = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()

    fun startRecording() {
        if (draft.value.recording) return
        stopPlayback()
        val file = media.newAudioFile()
        val r = newRecorder()
        try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(96_000)
            r.setAudioSamplingRate(44_100)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
        } catch (e: Exception) {
            runCatching { r.release() }
            file.delete()
            return
        }
        recorder = r
        recordingFile = file
        draft.update { it.copy(recording = true, seconds = 0) }
        tickJob = viewModelScope.launch { while (true) { delay(1000); draft.update { it.copy(seconds = it.seconds + 1) } } }
    }

    fun stopRecording() {
        val r = recorder ?: return
        tickJob?.cancel(); tickJob = null
        val file = recordingFile
        var ok = true
        try { r.stop() } catch (e: RuntimeException) { ok = false }
        runCatching { r.release() }
        recorder = null; recordingFile = null
        if (ok && file != null) {
            val old = draft.value.audio
            if (old != null && old != initialAudio) media.delete(old)
            draft.update { it.copy(recording = false, audio = Uri.fromFile(file).toString()) }
        } else {
            file?.delete()
            draft.update { it.copy(recording = false) }
        }
    }

    fun togglePlayback() {
        if (draft.value.playing) { stopPlayback(); return }
        val a = draft.value.audio ?: return
        val p = MediaPlayer()
        try {
            p.setDataSource(context, Uri.parse(a))
            p.setOnCompletionListener { stopPlayback() }
            p.prepare(); p.start()
            player = p
            draft.update { it.copy(playing = true) }
        } catch (e: Exception) { runCatching { p.release() } }
    }

    private fun stopPlayback() {
        player?.let { runCatching { it.stop() }; runCatching { it.release() } }
        player = null
        draft.update { it.copy(playing = false) }
    }

    fun deleteAudio() {
        stopPlayback()
        val a = draft.value.audio
        if (a != null && a != initialAudio) media.delete(a)
        draft.update { it.copy(audio = null) }
    }

    fun save(onDone: () -> Unit) {
        if (draft.value.saving) return
        stopRecording(); stopPlayback()
        draft.update { it.copy(saving = true) }
        viewModelScope.launch {
            val d = draft.value
            entries.save(epochDay, minuteOfDay, moodId, d.note.trim(), d.photos, d.audio, d.selected)
            saved = true
            (initialPhotos - d.photos.toSet()).forEach { media.delete(it) }
            val ia = initialAudio
            if (ia != null && ia != d.audio) media.delete(ia)
            onDone()
        }
    }

    override fun onCleared() {
        tickJob?.cancel()
        recorder?.let { runCatching { it.stop() }; runCatching { it.release() } }
        player?.let { runCatching { it.release() } }
        if (!saved) { // выбросили экран без сохранения: чистим только новые файлы
            val d = draft.value
            (d.photos - initialPhotos.toSet()).forEach { media.delete(it) }
            d.audio?.takeIf { it != initialAudio }?.let { media.delete(it) }
        }
    }
}
