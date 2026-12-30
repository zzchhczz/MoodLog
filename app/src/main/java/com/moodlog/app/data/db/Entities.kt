package com.moodlog.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// Во ВСЕХ таблицах: uuid, updatedAt (UTC millis), deleted (мягкое удаление), deviceId.

@Entity(tableName = "mood_levels", indices = [Index("uuid", unique = true)])
data class MoodLevelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val level: Int, // 5 = супер ... 1 = ужасно
    val name: String,
    val colorArgb: Int,
    val position: Int = 0, // порядок в списке: 0 = лучшее
    val emoji: String? = null, // свой эмодзи (null = нарисованное лицо)
    val updatedAt: Long,
    val deleted: Boolean = false,
    val deviceId: String,
)

@Entity(
    tableName = "entries",
    indices = [Index("uuid", unique = true), Index("epochDay", unique = true), Index("moodId")],
    foreignKeys = [ForeignKey(MoodLevelEntity::class, ["id"], ["moodId"], onDelete = ForeignKey.RESTRICT)],
)
data class EntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val epochDay: Long, // UNIQUE: одна запись в день (включая мягко удалённые)
    val minuteOfDay: Int,
    val moodId: Long,
    val note: String = "",
    val photoUris: List<String> = emptyList(),
    val audioUri: String? = null,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val deviceId: String,
)

@Entity(tableName = "activities", indices = [Index("uuid", unique = true)])
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val name: String,
    val iconKey: String,
    val groupKey: String? = null,
    val position: Int = 0,
    val favorite: Boolean = false,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val deviceId: String,
)

@Entity(
    tableName = "entry_activities",
    indices = [Index("uuid", unique = true), Index(value = ["entryId", "activityId"], unique = true), Index("activityId")],
    foreignKeys = [
        ForeignKey(EntryEntity::class, ["id"], ["entryId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ActivityEntity::class, ["id"], ["activityId"], onDelete = ForeignKey.CASCADE),
    ],
)
data class EntryActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val entryId: Long,
    val activityId: Long,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val deviceId: String,
)

/** Напоминание. daysMask: бит0=Пн ... бит6=Вс (127 = каждый день). */
@Entity(tableName = "reminders", indices = [Index("uuid", unique = true)])
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val hour: Int,
    val minute: Int,
    val daysMask: Int = 127,
    val enabled: Boolean = true,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val deviceId: String,
)

@Entity(tableName = "note_templates", indices = [Index("uuid", unique = true)])
data class NoteTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val title: String,
    val body: String,
    val position: Int = 0,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val deviceId: String,
)

/** Цель. checkedDays — epochDay отмеченных дней через запятую. templateKey: готовая цель или "custom". */
@Entity(tableName = "goals", indices = [Index("uuid", unique = true)])
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val templateKey: String,
    val title: String,
    val targetDays: Int = 21,
    val startDay: Long,
    val checkedDays: String = "",
    val archived: Boolean = false,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val deviceId: String,
)

/** Важный день. epochDay — дата события; yearly — повторяется каждый год; remindDaysBefore < 0 — без напоминания. */
@Entity(tableName = "important_days", indices = [Index("uuid", unique = true)])
data class ImportantDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val category: String,
    val title: String,
    val epochDay: Long,
    val yearly: Boolean = true,
    val remindDaysBefore: Int = 1,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val deviceId: String,
)

/**
 * Универсальная метрика дня. kind: sleep|water|steps|weight|energy|anxiety|breath (value) ,
 * gratitude (text), part_morning|part_day|part_evening (text = uuid настроения).
 * uuid детерминированный (kind + epochDay) — одинаковый на всех телефонах, конфликтов дублей нет.
 */
@Entity(tableName = "day_metrics", indices = [Index("uuid", unique = true), Index(value = ["epochDay", "kind"], unique = true)])
data class DayMetricEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val epochDay: Long,
    val kind: String,
    val value: Double = 0.0,
    val text: String? = null,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val deviceId: String,
)

@Entity(tableName = "quick_notes", indices = [Index("uuid", unique = true)])
data class QuickNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val text: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val deviceId: String,
)
