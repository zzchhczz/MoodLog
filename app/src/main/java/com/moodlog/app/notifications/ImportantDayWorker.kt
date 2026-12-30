package com.moodlog.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.moodlog.app.R
import com.moodlog.app.data.repo.ExtrasRepository
import com.moodlog.app.domain.ImportantCategories
import com.moodlog.app.domain.daysLeft
import com.moodlog.app.util.AppLocale
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ImportantDayEntryPoint { fun extras(): ExtrasRepository }

/** Раз в сутки (около 09:00) показывает напоминания о важных днях: «в этот день / за 1, 3, 7 дней». */
class ImportantDayWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val repo = EntryPointAccessors.fromApplication(applicationContext, ImportantDayEntryPoint::class.java).extras()
        val today = LocalDate.now()
        val loc = AppLocale.localized(applicationContext)
        for (d in repo.activeImportantDays()) {
            if (d.remindDaysBefore < 0) continue
            val left = d.daysLeft(today)
            if (left != d.remindDaysBefore.toLong()) continue
            val title = d.title.ifBlank { loc.getString(catRes(d.category)) }
            val text = when (left) {
                0L -> loc.getString(R.string.notif_day_today, title)
                1L -> loc.getString(R.string.notif_day_tomorrow, title)
                else -> loc.getString(R.string.notif_day_in, title, left.toInt())
            }
            NotificationHelper.showImportantDay(applicationContext, d.id, loc.getString(R.string.app_name), text)
        }
        return Result.success()
    }

    companion object {
        private const val NAME = "moodlog_important_days"

        fun catRes(key: String): Int = when (ImportantCategories.byKey(key).key) {
            "birthday" -> R.string.cat_birthday; "relationship" -> R.string.cat_relationship; "family" -> R.string.cat_family
            "travel" -> R.string.cat_travel; "home" -> R.string.cat_home; "work" -> R.string.cat_work
            "education" -> R.string.cat_education; else -> R.string.cat_custom
        }

        /** Ставит ежедневную проверку (первый запуск — ближайшие 09:00). Повторный вызов ничего не меняет. */
        fun schedule(ctx: Context) {
            val now = LocalDateTime.now()
            var first = now.toLocalDate().atTime(LocalTime.of(9, 0))
            if (!first.isAfter(now)) first = first.plusDays(1)
            val delay = Duration.between(now, first).toMinutes()
            val req = PeriodicWorkRequestBuilder<ImportantDayWorker>(24, TimeUnit.HOURS).setInitialDelay(delay, TimeUnit.MINUTES).build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
