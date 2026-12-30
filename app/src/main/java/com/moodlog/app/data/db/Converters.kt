package com.moodlog.app.data.db

import androidx.room.TypeConverter

class Converters {
    @TypeConverter fun fromList(v: List<String>): String = v.joinToString("\n")
    @TypeConverter fun toList(v: String): List<String> = if (v.isEmpty()) emptyList() else v.split("\n")
}
