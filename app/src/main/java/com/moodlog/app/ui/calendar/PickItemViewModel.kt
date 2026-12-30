package com.moodlog.app.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moodlog.app.data.db.ActivityEntity
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.data.prefs.SettingsRepository
import com.moodlog.app.data.repo.ActivityRepository
import com.moodlog.app.data.repo.DiaryRepository
import com.moodlog.app.data.repo.MoodRepository
import com.moodlog.app.domain.CalendarFilter
import com.moodlog.app.domain.DayRecord
import com.moodlog.app.domain.FaceStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth
import javax.inject.Inject

enum class ItemSort { DEFAULT, COUNT, NAME }

@HiltViewModel
class PickItemViewModel @Inject constructor(
    diary: DiaryRepository,
    moodRepo: MoodRepository,
    activityRepo: ActivityRepository,
    settings: SettingsRepository,
    extras: com.moodlog.app.data.repo.ExtrasRepository,
    private val state: CalendarFilterState,
) : ViewModel() {
    val metrics: StateFlow<List<com.moodlog.app.data.db.DayMetricEntity>> = extras.metrics.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val month: StateFlow<YearMonth> = state.month
    val filter: StateFlow<CalendarFilter> = state.filter
    val query = MutableStateFlow("")
    val sort = MutableStateFlow(ItemSort.DEFAULT)
    val records: StateFlow<List<DayRecord>> = diary.records.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val moods: StateFlow<List<MoodLevelEntity>> = moodRepo.moods.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val activities: StateFlow<List<ActivityEntity>> = activityRepo.activities.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val faceStyle: StateFlow<FaceStyle> = settings.settings.map { it.faceStyle }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FaceStyle.FILLED)

    fun select(f: CalendarFilter) { state.filter.value = f }
}
