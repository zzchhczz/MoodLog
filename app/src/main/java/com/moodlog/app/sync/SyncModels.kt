package com.moodlog.app.sync

const val SYNC_SCHEMA = 1 // новые таблицы (ч.7) добавлены обратно-совместимо: старые файлы читаются, недостающие таблицы = пусто

/** Детерминированный uuid метрики дня (одинаков на всех телефонах). */
fun metricUuid(kind: String, epochDay: Long): String =
    java.util.UUID.nameUUIDFromBytes("moodlog-metric:$kind:$epochDay".toByteArray()).toString()

/** Общие поля КАЖДОЙ синхронизируемой строки. */
interface Syncable {
    val uuid: String
    val updatedAt: Long
    val deleted: Boolean
    val deviceId: String
}

data class SMood(
    override val uuid: String, val level: Int, val name: String, val colorArgb: Int, val position: Int, val emoji: String?,
    override val updatedAt: Long, override val deleted: Boolean, override val deviceId: String,
) : Syncable

data class SActivity(
    override val uuid: String, val name: String, val iconKey: String, val groupKey: String?, val position: Int, val favorite: Boolean,
    override val updatedAt: Long, override val deleted: Boolean, override val deviceId: String,
) : Syncable

/** photos/audio — ссылки на медиа вида "<sha256>.<ext>" (имя файла в media/ на сервере). */
data class SEntry(
    override val uuid: String, val epochDay: Long, val minuteOfDay: Int, val moodUuid: String, val note: String,
    val photos: List<String>, val audio: String?,
    override val updatedAt: Long, override val deleted: Boolean, override val deviceId: String,
) : Syncable

data class SLink(
    override val uuid: String, val entryUuid: String, val activityUuid: String,
    override val updatedAt: Long, override val deleted: Boolean, override val deviceId: String,
) : Syncable

data class SReminder(
    override val uuid: String, val hour: Int, val minute: Int, val daysMask: Int, val enabled: Boolean,
    override val updatedAt: Long, override val deleted: Boolean, override val deviceId: String,
) : Syncable

data class STemplate(
    override val uuid: String, val title: String, val body: String, val position: Int,
    override val updatedAt: Long, override val deleted: Boolean, override val deviceId: String,
) : Syncable

data class SGoal(
    override val uuid: String, val templateKey: String, val title: String, val targetDays: Int, val startDay: Long,
    val checkedDays: String, val archived: Boolean,
    override val updatedAt: Long, override val deleted: Boolean, override val deviceId: String,
) : Syncable

data class SImportantDay(
    override val uuid: String, val category: String, val title: String, val epochDay: Long, val yearly: Boolean, val remindDaysBefore: Int,
    override val updatedAt: Long, override val deleted: Boolean, override val deviceId: String,
) : Syncable

data class SMetric(
    override val uuid: String, val epochDay: Long, val kind: String, val value: Double, val text: String?,
    override val updatedAt: Long, override val deleted: Boolean, override val deviceId: String,
) : Syncable

data class SQuickNote(
    override val uuid: String, val text: String, val createdAt: Long,
    override val updatedAt: Long, override val deleted: Boolean, override val deviceId: String,
) : Syncable

data class SyncData(
    val moods: List<SMood> = emptyList(),
    val activities: List<SActivity> = emptyList(),
    val entries: List<SEntry> = emptyList(),
    val links: List<SLink> = emptyList(),
    val reminders: List<SReminder> = emptyList(),
    val templates: List<STemplate> = emptyList(),
    val goals: List<SGoal> = emptyList(),
    val importantDays: List<SImportantDay> = emptyList(),
    val metrics: List<SMetric> = emptyList(),
    val quickNotes: List<SQuickNote> = emptyList(),
) {
    fun sorted() = SyncData(
        moods.sortedBy { it.uuid }, activities.sortedBy { it.uuid }, entries.sortedBy { it.uuid },
        links.sortedBy { it.uuid }, reminders.sortedBy { it.uuid }, templates.sortedBy { it.uuid },
        goals.sortedBy { it.uuid }, importantDays.sortedBy { it.uuid }, metrics.sortedBy { it.uuid }, quickNotes.sortedBy { it.uuid },
    )

    fun rows(table: String): List<Any> = when (table) {
        "moods" -> moods; "activities" -> activities; "entries" -> entries
        "links" -> links; "reminders" -> reminders; "templates" -> templates
        "goals" -> goals; "important_days" -> importantDays; "metrics" -> metrics; "quick_notes" -> quickNotes
        else -> emptyList()
    }
}

enum class SyncError(val retryable: Boolean) {
    CONFIG(false), NO_NETWORK(true), WIFI_ONLY(false), HOST(true), NETWORK(true), TIMEOUT(true), AUTH(false), TLS(false),
    HOSTKEY(false), PASSPHRASE_REQUIRED(false), PASSPHRASE_WRONG(false), ENC_ON_SERVER(false), ENC_OFF_SERVER(false),
    SCHEMA(false), BUSY(true), OTHER(true),
}

class SyncException(val kind: SyncError, val detail: String? = null, cause: Throwable? = null) : Exception(detail ?: kind.name, cause)

enum class SyncMode {
    /** Слить локальное и удалённое (при конфликте побеждает больший updatedAt). */
    MERGE,
    /** Первый запуск на втором телефоне: при конфликте всегда побеждает сервер; локальные записи, которых нет на сервере, сохраняются. */
    DOWNLOAD,
}
