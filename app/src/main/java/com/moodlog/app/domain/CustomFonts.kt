package com.moodlog.app.domain

import org.json.JSONArray
import org.json.JSONObject

/** Шрифт, загруженный пользователем (TTF/OTF). Файл лежит в filesDir/fonts/[file]. */
data class CustomFont(val id: String, val name: String, val file: String)

object CustomFonts {
    fun decode(json: String): List<CustomFont> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val a = JSONArray(json)
            (0 until a.length()).map { val o = a.getJSONObject(it); CustomFont(o.getString("id"), o.getString("name"), o.getString("file")) }
        }.getOrDefault(emptyList())
    }

    fun encode(list: List<CustomFont>): String =
        JSONArray().also { a -> list.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("file", it.file)) } }.toString()
}
