package com.moodlog.app

import android.app.Application
import com.moodlog.app.data.prefs.SettingsRepository
import com.moodlog.app.data.repo.MoodRepository
import com.moodlog.app.data.repo.ReminderRepository
import com.moodlog.app.data.repo.TemplateRepository
import com.moodlog.app.notifications.NotificationHelper
import com.moodlog.app.notifications.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class MoodLogApp : Application() {
    @Inject lateinit var moodRepository: MoodRepository
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var reminderRepository: ReminderRepository
    @Inject lateinit var templateRepository: TemplateRepository
    @Inject lateinit var syncScheduler: com.moodlog.app.sync.SyncScheduler
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        com.moodlog.app.notifications.ImportantDayWorker.schedule(this)
        appScope.launch {
            moodRepository.ensureSeeded()
            val s = settingsRepository.settings.first()
            templateRepository.ensureSeeded()
            if (s.onboardingDone) reminderRepository.ensureDefault(s.reminderHour, s.reminderMinute, s.reminderEnabled)
            syncScheduler.onAppStart()
        }
    }
}
