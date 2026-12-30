package com.moodlog.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.data.prefs.SettingsRepository
import com.moodlog.app.data.repo.DiaryRepository
import com.moodlog.app.data.repo.MoodRepository
import com.moodlog.app.domain.DayRecord
import com.moodlog.app.domain.FaceStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import javax.inject.Inject

enum class LineRange(val days: Long?) { WEEK(7), MONTH(30), QUARTER(90), YEAR(365), ALL(null) }

@HiltViewModel
class StatsViewModel @Inject constructor(
    diary: DiaryRepository,
    moodRepo: MoodRepository,
    settings: SettingsRepository,
) : ViewModel() {
    /** Год для «года в пикселях», средних по месяцам, распределения и частых настроений/занятий. */
    val year = MutableStateFlow(LocalDate.now().year)
    val range = MutableStateFlow(LineRange.MONTH)
    val records: StateFlow<List<DayRecord>> = diary.records.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val moods: StateFlow<List<MoodLevelEntity>> = moodRepo.moods.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val faceStyle: StateFlow<FaceStyle> = settings.settings.map { it.faceStyle }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FaceStyle.FILLED)

    fun shiftYear(n: Int) = year.update { it + n }
}
