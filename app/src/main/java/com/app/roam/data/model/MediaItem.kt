package com.app.roam.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

enum class MediaType {
    PHOTO,
    VIDEO
}

@Entity(
    tableName = "media_items",
    foreignKeys = [
        ForeignKey(
            entity = Journey::class,
            parentColumns = ["id"],
            childColumns = ["journeyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("journeyId")]
)
data class MediaItem(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val journeyId: String,
    val filePath: String,
    val type: MediaType = MediaType.PHOTO,
    val caption: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val capturedAt: Long = System.currentTimeMillis()
)
