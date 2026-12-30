package com.moodlog.app.sync

import org.json.JSONArray
import org.json.JSONObject

/** data/<таблица>.json — JSON-массив строк. Связи — по uuid (entryUuid, activityUuid, moodUuid). */
object SyncJson {
    val TABLES = listOf("moods", "activities", "entries", "links", "reminders", "templates", "goals", "important_days", "metrics", "quick_notes")

    private fun JSONObject.base(s: Syncable): JSONObject {
        put("uuid", s.uuid); put("updatedAt", s.updatedAt); put("deleted", s.deleted); put("deviceId", s.deviceId)
        return this
    }
    private fun JSONObject.str(k: String): String? = if (!has(k) || isNull(k)) null else getString(k)
    private fun JSONArray.objs(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun bytes(l: List<JSONObject>): ByteArray = JSONArray(l).toString().toByteArray(Charsets.UTF_8)
    private fun parse(b: ByteArray): List<JSONObject> = JSONArray(String(b, Charsets.UTF_8)).objs()

    fun encode(table: String, d: SyncData): ByteArray = bytes(
        when (table) {
            "moods" -> d.moods.map {
                JSONObject().base(it).put("level", it.level).put("name", it.name).put("colorArgb", it.colorArgb)
                    .put("position", it.position).put("emoji", it.emoji ?: JSONObject.NULL)
            }
            "activities" -> d.activities.map {
                JSONObject().base(it).put("name", it.name).put("iconKey", it.iconKey).put("groupKey", it.groupKey ?: JSONObject.NULL)
                    .put("position", it.position).put("favorite", it.favorite)
            }
            "entries" -> d.entries.map {
                JSONObject().base(it).put("epochDay", it.epochDay).put("minuteOfDay", it.minuteOfDay).put("moodUuid", it.moodUuid)
                    .put("note", it.note).put("photos", JSONArray(it.photos)).put("audio", it.audio ?: JSONObject.NULL)
            }
            "links" -> d.links.map { JSONObject().base(it).put("entryUuid", it.entryUuid).put("activityUuid", it.activityUuid) }
            "reminders" -> d.reminders.map {
                JSONObject().base(it).put("hour", it.hour).put("minute", it.minute).put("daysMask", it.daysMask).put("enabled", it.enabled)
            }
            "templates" -> d.templates.map {
                JSONObject().base(it).put("title", it.title).put("body", it.body).put("position", it.position)
            }
            "goals" -> d.goals.map {
                JSONObject().base(it).put("templateKey", it.templateKey).put("title", it.title).put("targetDays", it.targetDays)
                    .put("startDay", it.startDay).put("checkedDays", it.checkedDays).put("archived", it.archived)
            }
            "important_days" -> d.importantDays.map {
                JSONObject().base(it).put("category", it.category).put("title", it.title).put("epochDay", it.epochDay)
                    .put("yearly", it.yearly).put("remindDaysBefore", it.remindDaysBefore)
            }
            "metrics" -> d.metrics.map {
                JSONObject().base(it).put("epochDay", it.epochDay).put("kind", it.kind).put("value", it.value).put("text", it.text ?: JSONObject.NULL)
            }
            "quick_notes" -> d.quickNotes.map { JSONObject().base(it).put("text", it.text).put("createdAt", it.createdAt) }
            else -> error("unknown table $table")
        }
    )

    /** Читает файл таблицы и кладёт строки в соответствующий список [into]. */
    fun decode(table: String, b: ByteArray, into: SyncData): SyncData {
        val rows = parse(b)
        return when (table) {
            "moods" -> into.copy(moods = rows.map { j ->
                SMood(j.getString("uuid"), j.getInt("level"), j.getString("name"), j.getInt("colorArgb"), j.optInt("position"), j.str("emoji"),
                    j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            })
            "activities" -> into.copy(activities = rows.map { j ->
                SActivity(j.getString("uuid"), j.getString("name"), j.getString("iconKey"), j.str("groupKey"), j.optInt("position"), j.optBoolean("favorite"),
                    j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            })
            "entries" -> into.copy(entries = rows.map { j ->
                val ph = j.getJSONArray("photos")
                SEntry(j.getString("uuid"), j.getLong("epochDay"), j.getInt("minuteOfDay"), j.getString("moodUuid"), j.optString("note", ""),
                    (0 until ph.length()).map { ph.getString(it) }, j.str("audio"),
                    j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            })
            "links" -> into.copy(links = rows.map { j ->
                SLink(j.getString("uuid"), j.getString("entryUuid"), j.getString("activityUuid"),
                    j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            })
            "reminders" -> into.copy(reminders = rows.map { j ->
                SReminder(j.getString("uuid"), j.getInt("hour"), j.getInt("minute"), j.optInt("daysMask", 127), j.optBoolean("enabled", true),
                    j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            })
            "templates" -> into.copy(templates = rows.map { j ->
                STemplate(j.getString("uuid"), j.getString("title"), j.getString("body"), j.optInt("position"),
                    j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            })
            "goals" -> into.copy(goals = rows.map { j ->
                SGoal(j.getString("uuid"), j.getString("templateKey"), j.getString("title"), j.optInt("targetDays", 21), j.getLong("startDay"),
                    j.optString("checkedDays", ""), j.optBoolean("archived"), j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            })
            "important_days" -> into.copy(importantDays = rows.map { j ->
                SImportantDay(j.getString("uuid"), j.getString("category"), j.getString("title"), j.getLong("epochDay"), j.optBoolean("yearly", true),
                    j.optInt("remindDaysBefore", -1), j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            })
            "metrics" -> into.copy(metrics = rows.map { j ->
                SMetric(j.getString("uuid"), j.getLong("epochDay"), j.getString("kind"), j.optDouble("value", 0.0), j.str("text"),
                    j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            })
            "quick_notes" -> into.copy(quickNotes = rows.map { j ->
                SQuickNote(j.getString("uuid"), j.getString("text"), j.getLong("createdAt"), j.getLong("updatedAt"), j.getBoolean("deleted"), j.getString("deviceId"))
            })
            else -> into
        }
    }
}
