package com.app.roam.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.app.roam.data.model.JournalNote
import com.app.roam.data.model.Journey
import com.app.roam.data.model.MediaItem
import kotlinx.coroutines.flow.Flow

@Dao
interface RoamDao {

    // Journeys
    @Query("SELECT * FROM journeys ORDER BY createdAt DESC")
    fun observeAllJourneys(): Flow<List<Journey>>

    @Query("SELECT * FROM journeys ORDER BY createdAt DESC")
    suspend fun getAllJourneysSnapshot(): List<Journey>

    @Query("SELECT * FROM journeys WHERE id = :journeyId LIMIT 1")
    fun observeJourneyById(journeyId: String): Flow<Journey?>

    @Query("SELECT * FROM journeys WHERE id = :journeyId LIMIT 1")
    suspend fun getJourneyById(journeyId: String): Journey?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJourney(journey: Journey)

    @Update
    suspend fun updateJourney(journey: Journey)

    @Delete
    suspend fun deleteJourney(journey: Journey)

    @Query("DELETE FROM journeys WHERE id = :journeyId")
    suspend fun deleteJourneyById(journeyId: String)

    @Query("UPDATE journeys SET coverPhotoPath = :coverPath WHERE id = :journeyId")
    suspend fun updateCoverPhoto(journeyId: String, coverPath: String?)

    @Query("UPDATE journeys SET isWishlist = :isWishlist WHERE id = :journeyId")
    suspend fun updateWishlistStatus(journeyId: String, isWishlist: Boolean)

    // Media Items
    @Query("SELECT * FROM media_items ORDER BY capturedAt DESC")
    fun observeAllMedia(): Flow<List<MediaItem>>

    @Query("SELECT * FROM media_items ORDER BY capturedAt DESC")
    suspend fun getAllMediaSnapshot(): List<MediaItem>

    @Query("SELECT * FROM media_items WHERE isReferenced = 1")
    suspend fun getAllReferencedMedia(): List<MediaItem>

    @Query("SELECT COUNT(*) FROM media_items WHERE isReferenced = 1")
    fun observeReferencedMediaCount(): Flow<Int>

    @Query("SELECT * FROM media_items WHERE journeyId = :journeyId ORDER BY capturedAt DESC")
    fun observeMediaForJourney(journeyId: String): Flow<List<MediaItem>>

    @Query("SELECT * FROM media_items WHERE journeyId = :journeyId ORDER BY capturedAt DESC")
    suspend fun getMediaForJourney(journeyId: String): List<MediaItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaItem(item: MediaItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaItems(items: List<MediaItem>)

    @Update
    suspend fun updateMediaItem(item: MediaItem)

    @Query("UPDATE media_items SET caption = :caption WHERE id = :mediaId")
    suspend fun updateMediaCaption(mediaId: String, caption: String)

    @Delete
    suspend fun deleteMediaItem(item: MediaItem)

    // Journal Notes
    @Query("SELECT * FROM journal_notes ORDER BY createdAt DESC")
    fun observeAllNotes(): Flow<List<JournalNote>>

    @Query("SELECT * FROM journal_notes ORDER BY createdAt DESC")
    suspend fun getAllNotesSnapshot(): List<JournalNote>

    @Query("SELECT * FROM journal_notes WHERE journeyId = :journeyId ORDER BY createdAt DESC")
    fun observeNotesForJourney(journeyId: String): Flow<List<JournalNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: JournalNote)

    @Update
    suspend fun updateNote(note: JournalNote)

    @Delete
    suspend fun deleteNote(note: JournalNote)
}
