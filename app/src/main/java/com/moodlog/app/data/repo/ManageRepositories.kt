package com.moodlog.app.data.repo

import android.content.Context
import androidx.core.graphics.ColorUtils
import androidx.room.withTransaction
import com.moodlog.app.R
import com.moodlog.app.data.DeviceIdProvider
import com.moodlog.app.data.db.*
import com.moodlog.app.domain.SeedIds
import com.moodlog.app.notifications.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/** Редактирование настроений: 3..7 уровней. `level` (1..5) остаётся шкалой для статистики и лиц, `position` — порядок (0 = лучшее). */
@Singleton
class MoodEditRepository @Inject constructor(
    private val db: MoodLogDatabase,
    private val dao: MoodLevelDao,
    private val entryDao: EntryDao,
    private val device: DeviceIdProvider,
) {
    companion object { const val MIN = 3; const val MAX = 7 }
    val moods: Flow<List<MoodLevelEntity>> = dao.observeAll()

    private fun levelFor(pos: Int, n: Int) = if (n <= 1) 5 else (5 - pos * 4.0 / (n - 1)).roundToInt().coerceIn(1, 5)

    private suspend fun active() = dao.getAllIncludingDeleted().filter { !it.deleted }.sortedWith(compareBy({ it.position }, { -it.level }))

    private suspend fun normalize(list: List<MoodLevelEntity>) {
        val now = System.currentTimeMillis()
        dao.updateAll(list.mapIndexed { i, m -> m.copy(position = i, level = levelFor(i, list.size), updatedAt = now, deviceId = device.deviceId) })
    }

    private suspend fun edit(m: MoodLevelEntity, f: (MoodLevelEntity) -> MoodLevelEntity) =
        dao.update(f(m).copy(updatedAt = System.currentTimeMillis(), deviceId = device.deviceId))

    suspend fun rename(m: MoodLevelEntity, name: String) = edit(m) { it.copy(name = name.trim()) }
    suspend fun setEmoji(m: MoodLevelEntity, emoji: String?) = edit(m) { it.copy(emoji = emoji?.trim()?.ifEmpty { null }) }
    suspend fun setColor(m: MoodLevelEntity, argb: Int) = edit(m) { it.copy(colorArgb = argb) }

    suspend fun move(m: MoodLevelEntity, delta: Int) = db.withTransaction {
        val list = active().toMutableList()
        val i = list.indexOfFirst { it.id == m.id }
        val j = i + delta
        if (i < 0 || j !in list.indices) return@withTransaction
        list.add(j, list.removeAt(i))
        normalize(list)
    }

    suspend fun add(name: String): Boolean = db.withTransaction {
        val list = active()
        if (list.size >= MAX) return@withTransaction false
        val m = MoodLevelEntity(
            uuid = UUID.randomUUID().toString(), level = 1, name = name.trim(), colorArgb = 0xFF9575CD.toInt(),
            position = list.size, updatedAt = System.currentTimeMillis(), deviceId = device.deviceId,
        )
        dao.insert(m)
        normalize(active())
        true
    }

    /** Удаление: записи с этим настроением переносятся на соседнее. */
    suspend fun delete(m: MoodLevelEntity): Boolean = db.withTransaction {
        val list = active()
        if (list.size <= MIN) return@withTransaction false
        val i = list.indexOfFirst { it.id == m.id }
        if (i < 0) return@withTransaction false
        val target = list.getOrNull(i - 1) ?: list[i + 1]
        val now = System.currentTimeMillis()
        entryDao.moveMood(m.id, target.id, now, device.deviceId)
        dao.update(m.copy(deleted = true, updatedAt = now, deviceId = device.deviceId))
        normalize(list.filter { it.id != m.id })
        true
    }

    /** Применяет палитру из 5 цветов ко всем уровням (интерполяция при n≠5). */
    suspend fun applyColors(five: List<Int>) = db.withTransaction {
        val list = active()
        val n = list.size
        val now = System.currentTimeMillis()
        dao.updateAll(list.mapIndexed { i, m ->
            val x = if (n <= 1) 0.0 else i * 4.0 / (n - 1)
            val lo = x.toInt().coerceAtMost(4); val hi = (lo + 1).coerceAtMost(4)
            m.copy(colorArgb = ColorUtils.blendARGB(five[lo], five[hi], (x - lo).toFloat()), updatedAt = now, deviceId = device.deviceId)
        })
    }

    suspend fun setColors(colors: List<Int>) = db.withTransaction {
        val list = active(); val now = System.currentTimeMillis()
        dao.updateAll(list.mapIndexed { i, m -> m.copy(colorArgb = colors.getOrElse(i) { m.colorArgb }, updatedAt = now, deviceId = device.deviceId) })
    }
}

@Singleton
class ActivityEditRepository @Inject constructor(
    private val dao: ActivityDao,
    private val device: DeviceIdProvider,
) {
    val byPosition: Flow<List<ActivityEntity>> = dao.observeByPosition()
    private suspend fun edit(a: ActivityEntity, f: (ActivityEntity) -> ActivityEntity) =
        dao.update(f(a).copy(updatedAt = System.currentTimeMillis(), deviceId = device.deviceId))

    suspend fun add(name: String, iconKey: String, group: String?) {
        dao.insert(ActivityEntity(uuid = UUID.randomUUID().toString(), name = name.trim(), iconKey = iconKey, groupKey = group?.trim()?.ifEmpty { null },
            position = dao.maxPosition() + 1, updatedAt = System.currentTimeMillis(), deviceId = device.deviceId))
    }
    suspend fun rename(a: ActivityEntity, name: String) = edit(a) { it.copy(name = name.trim()) }
    suspend fun setIcon(a: ActivityEntity, key: String) = edit(a) { it.copy(iconKey = key) }
    suspend fun setGroup(a: ActivityEntity, group: String?) = edit(a) { it.copy(groupKey = group?.trim()?.ifEmpty { null }) }
    suspend fun toggleFavorite(a: ActivityEntity) = edit(a) { it.copy(favorite = !it.favorite) }
    suspend fun delete(a: ActivityEntity) = edit(a) { it.copy(deleted = true) }
    suspend fun reorder(ordered: List<ActivityEntity>) {
        val now = System.currentTimeMillis()
        dao.updateAll(ordered.mapIndexed { i, a -> a.copy(position = i, updatedAt = now, deviceId = device.deviceId) })
    }
}

@Singleton
class TemplateRepository @Inject constructor(
    private val dao: NoteTemplateDao,
    private val device: DeviceIdProvider,
    @ApplicationContext private val context: Context,
) {
    val templates: Flow<List<NoteTemplateEntity>> = dao.observeAll()

    val defaults = listOf(
        "gratitude" to (R.string.tpl_gratitude_t to R.string.tpl_gratitude_b),
        "morning" to (R.string.tpl_morning_t to R.string.tpl_morning_b),
        "todo" to (R.string.tpl_todo_t to R.string.tpl_todo_b),
        "night" to (R.string.tpl_night_t to R.string.tpl_night_b),
        "energy" to (R.string.tpl_energy_t to R.string.tpl_energy_b),
        "selfreflect" to (R.string.tpl_self_t to R.string.tpl_self_b),
        "others" to (R.string.tpl_others_t to R.string.tpl_others_b),
        "letgo" to (R.string.tpl_letgo_t to R.string.tpl_letgo_b),
        "idea" to (R.string.tpl_idea_t to R.string.tpl_idea_b),
    )

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        dao.insertAll(defaults.mapIndexed { i, (key, r) ->
            NoteTemplateEntity(uuid = SeedIds.uuid("template:$key"), title = context.getString(r.first), body = context.getString(r.second),
                position = i, updatedAt = 0, deviceId = device.deviceId)
        })
    }

    suspend fun add(title: String, body: String) {
        dao.insert(NoteTemplateEntity(uuid = UUID.randomUUID().toString(), title = title.trim(), body = body,
            position = dao.maxPosition() + 1, updatedAt = System.currentTimeMillis(), deviceId = device.deviceId))
    }
    suspend fun update(t: NoteTemplateEntity, title: String, body: String) =
        dao.update(t.copy(title = title.trim(), body = body, updatedAt = System.currentTimeMillis(), deviceId = device.deviceId))
    suspend fun delete(t: NoteTemplateEntity) = dao.update(t.copy(deleted = true, updatedAt = System.currentTimeMillis(), deviceId = device.deviceId))
    suspend fun reorder(ordered: List<NoteTemplateEntity>) {
        val now = System.currentTimeMillis()
        dao.updateAll(ordered.mapIndexed { i, t -> t.copy(position = i, updatedAt = now, deviceId = device.deviceId) })
    }
}

@Singleton
class ReminderRepository @Inject constructor(
    private val dao: ReminderDao,
    private val scheduler: ReminderScheduler,
    private val device: DeviceIdProvider,
) {
    val reminders: Flow<List<ReminderEntity>> = dao.observeAll()

    suspend fun ensureDefault(hour: Int, minute: Int, enabled: Boolean) {
        dao.insertIgnore(ReminderEntity(uuid = SeedIds.uuid("reminder:default"), hour = hour, minute = minute, enabled = enabled,
            updatedAt = 0, deviceId = device.deviceId))
        scheduler.rescheduleAll()
    }

    suspend fun add(hour: Int, minute: Int, days: Int) {
        dao.insert(ReminderEntity(uuid = UUID.randomUUID().toString(), hour = hour, minute = minute, daysMask = days,
            updatedAt = System.currentTimeMillis(), deviceId = device.deviceId))
        scheduler.rescheduleAll()
    }

    suspend fun update(r: ReminderEntity, f: (ReminderEntity) -> ReminderEntity) {
        dao.update(f(r).copy(updatedAt = System.currentTimeMillis(), deviceId = device.deviceId))
        scheduler.rescheduleAll()
    }
    suspend fun delete(r: ReminderEntity) = update(r) { it.copy(deleted = true) }
}
