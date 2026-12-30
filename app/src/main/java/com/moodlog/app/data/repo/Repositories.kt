package com.moodlog.app.data.repo

import android.content.Context
import androidx.room.withTransaction
import com.moodlog.app.R
import com.moodlog.app.data.DeviceIdProvider
import com.moodlog.app.data.db.*
import com.moodlog.app.domain.ActivitySets
import com.moodlog.app.domain.MoodPalettes
import com.moodlog.app.domain.SeedIds
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MoodRepository @Inject constructor(
    private val dao: MoodLevelDao,
    private val device: DeviceIdProvider,
    @ApplicationContext private val context: Context,
) {
    val moods: Flow<List<MoodLevelEntity>> = dao.observeAll()

    suspend fun ensureSeeded() {
        val have = dao.getAllIncludingDeleted().map { it.uuid }.toSet()
        val names = listOf(R.string.mood_super, R.string.mood_good, R.string.mood_soso, R.string.mood_bad, R.string.mood_awful)
        val colors = MoodPalettes.byId("default").colors
        val now = System.currentTimeMillis()
        dao.insertAll(names.indices.mapNotNull { i ->
            val level = 5 - i
            val uuid = SeedIds.uuid("mood:$level")
            if (uuid in have) null
            else MoodLevelEntity(uuid = uuid, level = level, name = context.getString(names[i]), colorArgb = colors[i], position = i, updatedAt = 0, deviceId = device.deviceId)
        })
    }

    /** colors: супер..ужасно */
    suspend fun applyPalette(colors: List<Int>) {
        ensureSeeded()
        val now = System.currentTimeMillis()
        dao.updateAll(dao.getAllIncludingDeleted().map { it.copy(colorArgb = colors[5 - it.level], updatedAt = now, deviceId = device.deviceId) })
    }
}

@Singleton
class ActivityRepository @Inject constructor(
    private val dao: ActivityDao,
    private val device: DeviceIdProvider,
    @ApplicationContext private val context: Context,
) {
    val activities: Flow<List<ActivityEntity>> = dao.observeAll()

    suspend fun seedFromSets(setIds: Set<String>) {
        val have = dao.getAllIncludingDeleted().map { it.uuid }.toSet()
        val now = System.currentTimeMillis()
        val items = ActivitySets.all.filter { it.id in setIds }.flatMap { s -> s.items.map { s.id to it } }
            .distinctBy { it.second.key }
            .filter { SeedIds.uuid("activity:${it.second.key}") !in have }
            .map { (setId, a) ->
                ActivityEntity(
                    uuid = SeedIds.uuid("activity:${a.key}"), name = context.getString(a.nameRes), iconKey = a.iconKey,
                    groupKey = setId, position = a.order, updatedAt = 0, deviceId = device.deviceId,
                )
            }
        dao.insertAll(items)
    }

    suspend fun add(name: String): Long = dao.insert(
        ActivityEntity(
            uuid = UUID.randomUUID().toString(), name = name.trim(), iconKey = "star",
            position = dao.maxPosition() + 1, updatedAt = System.currentTimeMillis(), deviceId = device.deviceId,
        )
    )
}

@Singleton
class EntryRepository @Inject constructor(
    private val db: MoodLogDatabase,
    private val entryDao: EntryDao,
    private val linkDao: EntryActivityDao,
    private val device: DeviceIdProvider,
    private val syncScheduler: com.moodlog.app.sync.SyncScheduler,
) {
    private suspend fun notifySync() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { syncScheduler.onEntryChanged() }

    fun observeAll(): Flow<List<EntryEntity>> = entryDao.observeAll()
    suspend fun getByDay(epochDay: Long): EntryEntity? = entryDao.getByDay(epochDay)
    suspend fun activityIds(entryId: Long): List<Long> = linkDao.getActiveActivityIds(entryId)
    fun observeLinks(): Flow<List<EntryActivityEntity>> = linkDao.observeActive()

    /** Мягкое удаление записи дня (deleted=true); повторное сохранение «оживляет» её. */
    suspend fun delete(epochDay: Long) {
        val e = entryDao.getByDay(epochDay) ?: return
        if (e.deleted) return
        entryDao.update(e.copy(deleted = true, updatedAt = System.currentTimeMillis(), deviceId = device.deviceId))
        notifySync()
    }

    /** Быстрая отметка: у существующей записи меняется только настроение, иначе создаётся запись «сейчас». */
    suspend fun setMood(epochDay: Long, moodId: Long) {
        val e = entryDao.getByDay(epochDay)
        if (e != null && !e.deleted) {
            entryDao.update(e.copy(moodId = moodId, updatedAt = System.currentTimeMillis(), deviceId = device.deviceId))
            notifySync()
        } else {
            val t = java.time.LocalTime.now()
            save(epochDay, t.hour * 60 + t.minute, moodId, "", emptyList(), null, emptySet())
        }
    }

    /** Одна запись на день: существующую (в т.ч. мягко удалённую) обновляем, иначе создаём. */
    suspend fun save(
        epochDay: Long, minuteOfDay: Int, moodId: Long, note: String,
        photoUris: List<String>, audioUri: String?, activityIds: Set<Long>,
    ) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val dev = device.deviceId
            val existing = entryDao.getByDay(epochDay)
            val entryId: Long
            if (existing == null) {
                entryId = entryDao.insert(
                    EntryEntity(
                        uuid = UUID.randomUUID().toString(), epochDay = epochDay, minuteOfDay = minuteOfDay, moodId = moodId,
                        note = note, photoUris = photoUris, audioUri = audioUri, updatedAt = now, deviceId = dev,
                    )
                )
            } else {
                entryDao.update(
                    existing.copy(
                        minuteOfDay = minuteOfDay, moodId = moodId, note = note, photoUris = photoUris,
                        audioUri = audioUri, deleted = false, updatedAt = now, deviceId = dev,
                    )
                )
                entryId = existing.id
            }
            val links = linkDao.getByEntryId(entryId)
            val byActivity = links.associateBy { it.activityId }
            activityIds.forEach { aid ->
                val l = byActivity[aid]
                if (l == null) linkDao.insert(EntryActivityEntity(uuid = UUID.randomUUID().toString(), entryId = entryId, activityId = aid, updatedAt = now, deviceId = dev))
                else if (l.deleted) linkDao.update(l.copy(deleted = false, updatedAt = now, deviceId = dev))
            }
            links.filter { it.activityId !in activityIds && !it.deleted }
                .forEach { linkDao.update(it.copy(deleted = true, updatedAt = now, deviceId = dev)) }
        }
        notifySync()
    }
}
