package com.app.roam.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "journal_notes",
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
data class JournalNote(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val journeyId: String,
    val title: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)
