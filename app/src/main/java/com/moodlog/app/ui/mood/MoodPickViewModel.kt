package com.moodlog.app.ui.mood

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moodlog.app.data.prefs.SettingsRepository
import com.moodlog.app.data.repo.EntryRepository
import com.moodlog.app.data.repo.MoodRepository
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.domain.FaceStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class MoodPickState(val epochDay: Long, val minuteOfDay: Int, val selectedMoodId: Long? = null, val hasExisting: Boolean = false)

@HiltViewModel
class MoodPickViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val entries: EntryRepository,
    moodRepository: MoodRepository,
    settings: SettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(
        MoodPickState(
            epochDay = savedStateHandle.get<Long>("epochDay") ?: LocalDate.now().toEpochDay(),
            minuteOfDay = LocalTime.now().let { it.hour * 60 + it.minute },
        )
    )
    val state: StateFlow<MoodPickState> = _state.asStateFlow()
    val moods: StateFlow<List<MoodLevelEntity>> =
        moodRepository.moods.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val faceStyle: StateFlow<FaceStyle> =
        settings.settings.map { it.faceStyle }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FaceStyle.FILLED)

    init { loadExisting(_state.value.epochDay) }

    fun setDate(day: Long) { _state.update { it.copy(epochDay = day) }; loadExisting(day) }
    fun setTime(h: Int, m: Int) = _state.update { it.copy(minuteOfDay = h * 60 + m) }
    fun select(id: Long) = _state.update { it.copy(selectedMoodId = id) }

    /** Одна запись в день: если есть, подставляем её настроение и время (редактирование). */
    private fun loadExisting(day: Long) {
        viewModelScope.launch {
            val e = entries.getByDay(day)?.takeIf { !it.deleted }
            _state.update {
                when {
                    it.epochDay != day -> it
                    e != null -> it.copy(selectedMoodId = e.moodId, minuteOfDay = e.minuteOfDay, hasExisting = true)
                    else -> it.copy(selectedMoodId = null, hasExisting = false)
                }
            }
        }
    }
}
