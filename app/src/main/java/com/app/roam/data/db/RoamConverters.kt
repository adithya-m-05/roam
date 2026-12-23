package com.app.roam.data.db

import androidx.room.TypeConverter
import com.app.roam.data.model.JourneyCategory
import com.app.roam.data.model.MediaType

class RoamConverters {
    @TypeConverter
    fun fromJourneyCategory(category: JourneyCategory): String = category.name

    @TypeConverter
    fun toJourneyCategory(value: String): JourneyCategory =
        runCatching { JourneyCategory.valueOf(value) }.getOrDefault(JourneyCategory.OTHER)

    @TypeConverter
    fun fromMediaType(type: MediaType): String = type.name

    @TypeConverter
    fun toMediaType(value: String): MediaType =
        runCatching { MediaType.valueOf(value) }.getOrDefault(MediaType.PHOTO)
}
