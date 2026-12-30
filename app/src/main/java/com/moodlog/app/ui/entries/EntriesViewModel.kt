package com.moodlog.app.ui.entries

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moodlog.app.data.db.ActivityEntity
import com.moodlog.app.data.db.MoodLevelEntity
import com.moodlog.app.data.prefs.SettingsRepository
import com.moodlog.app.data.repo.ActivityRepository
import com.moodlog.app.data.repo.DiaryRepository
import com.moodlog.app.data.repo.EntryRepository
import com.moodlog.app.data.repo.MoodRepository
import com.moodlog.app.domain.DayRecord
import com.moodlog.app.domain.FaceStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

enum class SearchPeriod(val days: Long?) { ALL(null), WEEK(7), MONTH(30), THREE_MONTHS(90), YEAR(365) }

data class EntryFilters(
    val period: SearchPeriod = SearchPeriod.ALL,
    val moodLevels: Set<Int> = emptySet(),
    val activityIds: Set<Long> = emptySet(),
    val hasPhoto: Boolean = false,
    val hasVoice: Boolean = false,
) {
    val active: Boolean get() = period != SearchPeriod.ALL || moodLevels.isNotEmpty() || activityIds.isNotEmpty() || hasPhoto || hasVoice
}

@HiltViewModel
class EntriesViewModel @Inject constructor(
    private val diary: DiaryRepository,
    private val entryRepo: EntryRepository,
    moodRepo: MoodRepository,
    activityRepo: ActivityRepository,
    settings: SettingsRepository,
) : ViewModel() {
    val month = MutableStateFlow(YearMonth.now())
    val query = MutableStateFlow("")
    val filters = MutableStateFlow(EntryFilters())
    val searchOpen = MutableStateFlow(false)

    val records: StateFlow<List<DayRecord>> = diary.records.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val moods: StateFlow<List<MoodLevelEntity>> = moodRepo.moods.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val activities: StateFlow<List<ActivityEntity>> = activityRepo.activities.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val faceStyle: StateFlow<FaceStyle> = settings.settings.map { it.faceStyle }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FaceStyle.FILLED)

    /** Что показывать в ленте: при поиске/фильтрах — по всему времени, иначе записи выбранного месяца. */
    val visible: StateFlow<List<DayRecord>> = combine(records, month, query, filters, searchOpen) { all, ym, q, f, open ->
        val searching = open && (q.isNotBlank() || f.active)
        if (!searching) all.filter { YearMonth.from(it.date) == ym }
        else {
            val from = f.period.days?.let { LocalDate.now().toEpochDay() - it + 1 }
            val needle = q.trim().lowercase()
            all.filter { r ->
                (from == null || r.epochDay >= from) &&
                    (f.moodLevels.isEmpty() || r.level in f.moodLevels) &&
                    (f.activityIds.isEmpty() || r.activities.any { it.id in f.activityIds }) &&
                    (!f.hasPhoto || r.photoUris.isNotEmpty()) &&
                    (!f.hasVoice || r.audioUri != null) &&
                    (needle.isEmpty() || r.note.lowercase().contains(needle) || r.moodName.lowercase().contains(needle) ||
                        r.activities.any { it.name.lowercase().contains(needle) })
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun shiftMonth(n: Long) = month.update { it.plusMonths(n) }
    fun setMonth(ym: YearMonth) { month.value = ym }
    fun openSearch() { searchOpen.value = true }
    fun closeSearch() { searchOpen.value = false; query.value = ""; filters.value = EntryFilters() }
    fun quickMood(moodId: Long) = viewModelScope.launch { entryRepo.setMood(LocalDate.now().toEpochDay(), moodId) }
    fun delete(epochDay: Long) = viewModelScope.launch { entryRepo.delete(epochDay) }
    fun fillTestData() = viewModelScope.launch { diary.fillTestData() }
}
