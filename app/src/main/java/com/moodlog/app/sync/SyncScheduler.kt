package com.moodlog.app.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Автосинхронизация через WorkManager. Задачи ждут сеть (и Wi-Fi, если включено) — поэтому офлайн-изменения копятся в БД
 * и уходят, когда сеть появилась. Автозапуски работают только после первой (ручной) синхронизации.
 */
@Singleton
class SyncScheduler @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val prefs: SyncPrefs,
) {
    private companion object {
        const val SAVE = "moodlog_sync_save"
        const val LAUNCH = "moodlog_sync_launch"
        const val PERIODIC = "moodlog_sync_periodic"
    }

    private fun wm() = WorkManager.getInstance(ctx)
    private fun constraints(c: SyncConfig) =
        Constraints.Builder().setRequiredNetworkType(if (c.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED).build()
    private fun active(c: SyncConfig) = c.isConfigured && prefs.initialized

    /** После сохранения/удаления записи: отложенная (дебаунс 15 с) синхронизация. */
    fun onEntryChanged() {
        val c = prefs.read()
        if (!active(c) || !c.autoOnSave) return
        wm().enqueueUniqueWork(
            SAVE, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(constraints(c)).setInitialDelay(15, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES).build(),
        )
    }

    fun onAppStart() {
        val c = prefs.read()
        if (active(c) && c.autoOnLaunch) {
            wm().enqueueUniqueWork(
                LAUNCH, ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(constraints(c))
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES).build(),
            )
        }
        applyPeriodic(c)
    }

    /** Периодическая синхронизация раз в 6/12/24 ч (или отмена, если выключена). */
    fun applyPeriodic(c: SyncConfig = prefs.read()) {
        if (active(c) && c.periodic) {
            wm().enqueueUniquePeriodicWork(
                PERIODIC, ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<SyncWorker>(c.periodHours.toLong(), TimeUnit.HOURS).setConstraints(constraints(c)).build(),
            )
        } else wm().cancelUniqueWork(PERIODIC)
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SyncEntryPoint { fun engine(): SyncEngine }

class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val engine = EntryPointAccessors.fromApplication(applicationContext, SyncEntryPoint::class.java).engine()
        val r = engine.sync(SyncMode.MERGE, auto = true)
        return when {
            r.ok || r.skipped -> Result.success()
            r.retryable && runAttemptCount < 3 -> Result.retry()
            else -> Result.failure()
        }
    }
}
