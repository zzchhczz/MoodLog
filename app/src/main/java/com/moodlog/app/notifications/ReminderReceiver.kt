package com.moodlog.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.moodlog.app.data.db.EntryDao
import com.moodlog.app.data.db.ReminderDao
import com.moodlog.app.data.prefs.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

/** Срабатывание напоминания / восстановление после перезагрузки, смены времени и часового пояса. */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var reminders: ReminderDao
    @Inject lateinit var entries: EntryDao
    @Inject lateinit var settings: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                if (intent.action == ACTION) {
                    val id = intent.getLongExtra("id", -1)
                    val r = reminders.getById(id)
                    if (r != null && r.enabled && !r.deleted) {
                        val s = settings.settings.first()
                        val today = entries.getByDay(LocalDate.now().toEpochDay())
                        // Умные напоминания: запись за сегодня уже есть → молчим. Тихие часы → молчим.
                        val skip = (s.smartReminders && today != null && !today.deleted) || (s.quietEnabled && inQuiet(s.quietStart, s.quietEnd))
                        if (!skip) { NotificationHelper.ensureChannel(context); NotificationHelper.showReminder(context, silent = !s.sounds) }
                    }
                    scheduler.rescheduleOne(id)
                } else scheduler.rescheduleAll()
            } finally { pending.finish() }
        }
    }

    private fun inQuiet(start: Int, end: Int): Boolean {
        val n = LocalTime.now().let { it.hour * 60 + it.minute }
        return if (start <= end) n in start until end else n >= start || n < end
    }

    companion object { const val ACTION = "com.moodlog.app.REMINDER" }
}
