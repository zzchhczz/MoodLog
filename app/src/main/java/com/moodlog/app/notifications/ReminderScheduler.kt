package com.moodlog.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.WorkManager
import com.moodlog.app.data.DeviceIdProvider
import com.moodlog.app.data.db.ReminderDao
import com.moodlog.app.data.db.ReminderEntity
import com.moodlog.app.domain.SeedIds
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Точные будильники (AlarmManager) на каждое включённое напоминание; BootReceiver восстанавливает их после перезагрузки. */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: ReminderDao,
    private val device: DeviceIdProvider,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val am get() = context.getSystemService(AlarmManager::class.java)

    fun canExact(): Boolean = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()

    /** Совместимость с онбордингом: задаёт время напоминания по умолчанию. */
    fun schedule(hour: Int, minute: Int) {
        scope.launch {
            val uuid = SeedIds.uuid("reminder:default")
            val cur = dao.getAllIncludingDeleted().firstOrNull { it.uuid == uuid }
            if (cur == null) dao.insertIgnore(ReminderEntity(uuid = uuid, hour = hour, minute = minute, updatedAt = System.currentTimeMillis(), deviceId = device.deviceId))
            else dao.update(cur.copy(hour = hour, minute = minute, enabled = true, deleted = false, updatedAt = System.currentTimeMillis(), deviceId = device.deviceId))
            rescheduleAll()
        }
    }

    fun cancel() { scope.launch { dao.getAllIncludingDeleted().forEach { cancelAlarm(it.id) } } }

    suspend fun rescheduleAll() {
        WorkManager.getInstance(context).cancelUniqueWork("daily_reminder") // старый механизм
        dao.getAllIncludingDeleted().forEach { r -> if (r.enabled && !r.deleted && r.daysMask != 0) setAlarm(r) else cancelAlarm(r.id) }
    }

    suspend fun rescheduleOne(id: Long) {
        val r = dao.getById(id) ?: return
        if (r.enabled && !r.deleted && r.daysMask != 0) setAlarm(r) else cancelAlarm(id)
    }

    private fun pi(id: Long) = PendingIntent.getBroadcast(
        context, id.toInt(), Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION).putExtra("id", id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun cancelAlarm(id: Long) = am.cancel(pi(id))

    private fun setAlarm(r: ReminderEntity) {
        val at = nextTrigger(r, LocalDateTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (canExact()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(r.id))
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(r.id))
    }

    companion object {
        /** Ближайшее срабатывание строго после now с учётом дней недели (бит0 = Пн). */
        fun nextTrigger(r: ReminderEntity, now: LocalDateTime): LocalDateTime {
            var t = now.withHour(r.hour).withMinute(r.minute).withSecond(0).withNano(0)
            repeat(8) {
                if (t.isAfter(now) && (r.daysMask shr (t.dayOfWeek.value - 1)) and 1 == 1) return t
                t = t.plusDays(1)
            }
            return t
        }
    }
}
