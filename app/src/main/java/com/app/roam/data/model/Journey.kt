package com.app.roam.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class JourneyCategory(val label: String, val pluralLabel: String) {
    DRIVE("Drive", "Drives"),
    CAFE("Cafe", "Cafes"),
    VIEWPOINT("Viewpoint", "Viewpoints"),
    PHOTO_SPOT("Photo Spot", "Photo Spots"),
    TRIP("Trip", "Trips"),
    OTHER("Other", "Other")
}

@Entity(tableName = "journeys")
data class Journey(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val category: JourneyCategory = JourneyCategory.TRIP,
    val startDate: Long = System.currentTimeMillis(),
    val endDate: Long? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationName: String? = null,
    val coverPhotoPath: String? = null,
    val isWishlist: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
