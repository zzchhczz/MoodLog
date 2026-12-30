package com.moodlog.app.data.repo

import android.content.Context
import androidx.room.withTransaction
import com.moodlog.app.R
import com.moodlog.app.data.DeviceIdProvider
import com.moodlog.app.data.db.*
import com.moodlog.app.domain.MetricKind
import com.moodlog.app.domain.SeedIds
import com.moodlog.app.domain.checkedSet
import com.moodlog.app.sync.SyncScheduler
import com.moodlog.app.sync.metricUuid
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Цели, важные дни, метрики дня (трекеры, благодарность, настроение по частям дня), быстрые заметки. Все записи: updatedAt + deviceId, удаление мягкое. */
@Singleton
class ExtrasRepository @Inject constructor(
    private val db: MoodLogDatabase,
    private val goalDao: GoalDao,
    private val dayDao: ImportantDayDao,
    private val metricDao: DayMetricDao,
    private val noteDao: QuickNoteDao,
    private val entryDao: EntryDao,
    private val linkDao: EntryActivityDao,
    private val activityDao: ActivityDao,
    private val device: DeviceIdProvider,
    private val syncScheduler: SyncScheduler,
    @ApplicationContext private val context: Context,
) {
    private suspend fun notifySync() = withContext(Dispatchers.IO) { syncScheduler.onEntryChanged() }
    private fun now() = System.currentTimeMillis()

    // ---------- Цели ----------
    val goals: Flow<List<GoalEntity>> = goalDao.observeAll()

    suspend fun addGoal(templateKey: String, title: String, targetDays: Int): Long {
        val id = goalDao.insert(GoalEntity(uuid = UUID.randomUUID().toString(), templateKey = templateKey, title = title.trim(), targetDays = targetDays.coerceIn(1, 3650),
            startDay = LocalDate.now().toEpochDay(), updatedAt = now(), deviceId = device.deviceId))
        notifySync(); return id
    }

    suspend fun toggleGoalDay(goalId: Long, epochDay: Long) {
        val g = goalDao.getById(goalId) ?: return
        val set = g.checkedSet().toMutableSet()
        if (!set.add(epochDay)) set.remove(epochDay)
        goalDao.update(g.copy(checkedDays = set.sorted().joinToString(","), updatedAt = now(), deviceId = device.deviceId))
        notifySync()
    }

    suspend fun setGoalArchived(goalId: Long, archived: Boolean) {
        val g = goalDao.getById(goalId) ?: return
        goalDao.update(g.copy(archived = archived, updatedAt = now(), deviceId = device.deviceId)); notifySync()
    }

    suspend fun deleteGoal(goalId: Long) {
        val g = goalDao.getById(goalId) ?: return
        goalDao.update(g.copy(deleted = true, updatedAt = now(), deviceId = device.deviceId)); notifySync()
    }

    // ---------- Важные дни ----------
    val importantDays: Flow<List<ImportantDayEntity>> = dayDao.observeAll()
    suspend fun activeImportantDays(): List<ImportantDayEntity> = dayDao.getActive()

    suspend fun saveImportantDay(id: Long?, category: String, title: String, epochDay: Long, yearly: Boolean, remindDaysBefore: Int) {
        val ex = if (id != null) dayDao.getActive().firstOrNull { it.id == id } else null
        if (ex == null) dayDao.insert(ImportantDayEntity(uuid = UUID.randomUUID().toString(), category = category, title = title.trim(), epochDay = epochDay,
            yearly = yearly, remindDaysBefore = remindDaysBefore, updatedAt = now(), deviceId = device.deviceId))
        else dayDao.update(ex.copy(category = category, title = title.trim(), epochDay = epochDay, yearly = yearly, remindDaysBefore = remindDaysBefore, updatedAt = now(), deviceId = device.deviceId))
        notifySync()
    }

    suspend fun deleteImportantDay(id: Long) {
        val ex = dayDao.getActive().firstOrNull { it.id == id } ?: return
        dayDao.update(ex.copy(deleted = true, updatedAt = now(), deviceId = device.deviceId)); notifySync()
    }

    // ---------- Метрики дня ----------
    val metrics: Flow<List<DayMetricEntity>> = metricDao.observeAll()

    suspend fun setNumber(epochDay: Long, kind: String, value: Double) = upsertMetric(epochDay, kind, value, null, deleted = false)
    suspend fun setText(epochDay: Long, kind: String, text: String?) = upsertMetric(epochDay, kind, 0.0, text?.trim(), deleted = text.isNullOrBlank())
    suspend fun clearMetric(epochDay: Long, kind: String) = upsertMetric(epochDay, kind, 0.0, null, deleted = true)

    private suspend fun upsertMetric(day: Long, kind: String, value: Double, text: String?, deleted: Boolean) {
        val ex = metricDao.get(day, kind)
        if (ex == null) {
            if (deleted) return
            metricDao.insert(DayMetricEntity(uuid = metricUuid(kind, day), epochDay = day, kind = kind, value = value, text = text, updatedAt = now(), deviceId = device.deviceId))
        } else metricDao.update(ex.copy(value = value, text = text, deleted = deleted, updatedAt = now(), deviceId = device.deviceId))
        notifySync()
    }

    /** Добавляет минуты дыхательной практики к сегодняшнему дню и привязывает занятие «Дыхание» к записи дня (если она есть). */
    suspend fun logBreathing(minutes: Double) {
        val today = LocalDate.now().toEpochDay()
        val prev = metricDao.get(today, MetricKind.BREATH)?.takeIf { !it.deleted }?.value ?: 0.0
        upsertMetric(today, MetricKind.BREATH, prev + minutes, null, deleted = false)
        db.withTransaction {
            val uuid = SeedIds.uuid("activity:breathing")
            val have = activityDao.getAllIncludingDeleted().firstOrNull { it.uuid == uuid }
            val act = have ?: run {
                val id = activityDao.insert(ActivityEntity(uuid = uuid, name = context.getString(R.string.breath_activity_name), iconKey = "rest",
                    groupKey = "health", position = activityDao.maxPosition() + 1, updatedAt = now(), deviceId = device.deviceId))
                activityDao.getAllIncludingDeleted().first { it.id == id }
            }
            if (act.deleted) return@withTransaction
            val e = entryDao.getByDay(today)?.takeIf { !it.deleted } ?: return@withTransaction
            val l = linkDao.getByEntryId(e.id).firstOrNull { it.activityId == act.id }
            if (l == null) linkDao.insert(EntryActivityEntity(uuid = UUID.randomUUID().toString(), entryId = e.id, activityId = act.id, updatedAt = now(), deviceId = device.deviceId))
            else if (l.deleted) linkDao.update(l.copy(deleted = false, updatedAt = now(), deviceId = device.deviceId))
        }
        notifySync()
    }

    // ---------- Быстрые заметки ----------
    val quickNotes: Flow<List<QuickNoteEntity>> = noteDao.observeAll()

    suspend fun addQuickNote(text: String) {
        if (text.isBlank()) return
        val t = now()
        noteDao.insert(QuickNoteEntity(uuid = UUID.randomUUID().toString(), text = text.trim(), createdAt = t, updatedAt = t, deviceId = device.deviceId)); notifySync()
    }

    suspend fun updateQuickNote(id: Long, text: String) {
        val n = noteDao.getById(id) ?: return
        noteDao.update(n.copy(text = text.trim(), updatedAt = now(), deviceId = device.deviceId)); notifySync()
    }

    suspend fun deleteQuickNote(id: Long) {
        val n = noteDao.getById(id) ?: return
        noteDao.update(n.copy(deleted = true, updatedAt = now(), deviceId = device.deviceId)); notifySync()
    }
}
