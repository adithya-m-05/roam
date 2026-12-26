package com.app.roam.data.model

import android.net.Uri
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.io.File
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
    val capturedAt: Long = System.currentTimeMillis(),
    val isReferenced: Boolean = false
)

fun String.toRoamMediaModel(): Any =
    if (startsWith("content://") || startsWith("file://")) Uri.parse(this) else File(this)

fun MediaItem.toMediaModel(): Any = filePath.toRoamMediaModel()

fun MediaItem.toMediaUri(): Uri =
    if (filePath.startsWith("content://") || filePath.startsWith("file://")) {
        Uri.parse(filePath)
    } else {
        Uri.fromFile(File(filePath))
    }

fun String.roamMediaExists(): Boolean =
    if (startsWith("content://")) true else File(this).exists()
