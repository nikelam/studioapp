package com.example.data.local

import androidx.room.TypeConverter
import org.json.JSONArray

class StudioTypeConverters {
    @TypeConverter
    fun fromStringList(value: List<String>?): String {
        val array = JSONArray()
        value.orEmpty().forEach { array.put(it) }
        return array.toString()
    }

    @TypeConverter
    fun toStringList(value: String?): List<String> {
        if (value.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(value)
            List(array.length()) { index -> array.optString(index) }
                .filter { it.isNotBlank() }
        }.getOrElse { emptyList() }
    }
}
