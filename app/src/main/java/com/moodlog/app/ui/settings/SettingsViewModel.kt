package com.moodlog.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moodlog.app.data.BackgroundStorage
import com.moodlog.app.data.FontStorage
import com.moodlog.app.data.prefs.SettingsRepository
import com.moodlog.app.data.repo.MoodRepository
import com.moodlog.app.domain.AppSettings
import com.moodlog.app.domain.MoodPalettes
import com.moodlog.app.security.LockState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Общий VM экранов настроек: поток настроек + запись через [update]. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    val repo: SettingsRepository,
    val moodRepo: MoodRepository,
    val fontStorage: FontStorage,
    val backgroundStorage: BackgroundStorage,
    val lock: LockState,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    fun update(block: suspend SettingsRepository.() -> Unit) { viewModelScope.launch { repo.block() } }

    /** Recolours every seeded mood from the selected ready-made palette and remembers the choice. */
    fun applyMoodPalette(id: String) {
        viewModelScope.launch {
            moodRepo.applyPalette(MoodPalettes.byId(id).colors)
            repo.setPalette(id)
        }
    }
}
