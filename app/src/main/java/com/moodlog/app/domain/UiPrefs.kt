package com.moodlog.app.domain

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Глобальные UI-настройки (Compose state, обновляются из MainActivity). Читаются форматтерами, вибрацией, анимациями. */
object UiPrefs {
    var is24h by mutableStateOf(true)
    var firstDay by mutableStateOf(1)
    var vibration by mutableStateOf(true)
    var sounds by mutableStateOf(true)
    var animations by mutableStateOf(true)

    fun update(s: AppSettings, systemIs24h: Boolean) {
        is24h = when (s.timeFormat) { TimeFormat.SYSTEM -> systemIs24h; TimeFormat.H24 -> true; TimeFormat.H12 -> false }
        firstDay = s.firstDayOfWeek; vibration = s.vibration; sounds = s.sounds; animations = s.animations
    }
}
