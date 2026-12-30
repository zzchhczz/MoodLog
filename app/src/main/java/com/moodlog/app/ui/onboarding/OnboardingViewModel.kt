package com.moodlog.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moodlog.app.data.prefs.SettingsRepository
import com.moodlog.app.data.repo.ActivityRepository
import com.moodlog.app.data.repo.MoodRepository
import com.moodlog.app.domain.ActivitySets
import com.moodlog.app.domain.FaceStyle
import com.moodlog.app.domain.MoodPalettes
import com.moodlog.app.notifications.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingState(
    val page: Int = 0,
    val language: String = com.moodlog.app.util.AppLocale.currentSetting(),
    val paletteId: String = "default",
    val faceStyle: FaceStyle = FaceStyle.FILLED,
    val selectedSets: Set<String> = ActivitySets.all.map { it.id }.toSet(),
    val hour: Int = 20,
    val minute: Int = 0,
)

const val ONBOARDING_LAST_PAGE = 3

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val moods: MoodRepository,
    private val activities: ActivityRepository,
    private val scheduler: ReminderScheduler,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    fun next() = _state.update { if (it.page < ONBOARDING_LAST_PAGE) it.copy(page = it.page + 1) else it }
    fun back() = _state.update { if (it.page > 0) it.copy(page = it.page - 1) else it }
    fun setLanguage(l: String) = _state.update { it.copy(language = l) }
    fun setPalette(id: String) = _state.update { it.copy(paletteId = id) }
    fun setFaceStyle(s: FaceStyle) = _state.update { it.copy(faceStyle = s) }
    fun toggleSet(id: String) = _state.update { it.copy(selectedSets = if (id in it.selectedSets) it.selectedSets - id else it.selectedSets + id) }
    fun setTime(h: Int, m: Int) = _state.update { it.copy(hour = h, minute = m) }

    fun finish(onDone: () -> Unit) {
        viewModelScope.launch {
            val s = _state.value
            moods.applyPalette(MoodPalettes.byId(s.paletteId).colors)
            activities.seedFromSets(s.selectedSets)
            settings.completeOnboarding(s.language, s.paletteId, s.faceStyle, s.hour, s.minute)
            scheduler.schedule(s.hour, s.minute)
            onDone()
        }
    }
}
