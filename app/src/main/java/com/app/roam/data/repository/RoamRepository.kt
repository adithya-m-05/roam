package com.app.roam.data.repository

import android.net.Uri
import com.app.roam.data.db.RoamDao
import com.app.roam.data.model.JournalNote
import com.app.roam.data.model.Journey
import com.app.roam.data.model.JourneyCategory
import com.app.roam.data.model.JourneySummary
import com.app.roam.data.model.MediaItem
import com.app.roam.data.model.MediaType
import com.app.roam.data.settings.ImageQuality
import com.app.roam.data.settings.MediaImportMode
import com.app.roam.media.JourneyMediaStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.io.File
import java.util.UUID

class RoamRepository(
    private val dao: RoamDao,
    val mediaStorage: JourneyMediaStorage
) {

    fun observeJourneySummaries(): Flow<List<JourneySummary>> = combine(
        dao.observeAllJourneys(),
        dao.observeAllMedia(),
        dao.observeAllNotes()
    ) { journeys, allMedia, allNotes ->
        val mediaByJourney = allMedia.groupBy { it.journeyId }
        val notesByJourney = allNotes.groupBy { it.journeyId }

        journeys.map { journey ->
            val media = mediaByJourney[journey.id].orEmpty()
            val notes = notesByJourney[journey.id].orEmpty()
            val photoCount = media.count { it.type == MediaType.PHOTO }
            val videoCount = media.count { it.type == MediaType.VIDEO }
            val previews = buildList {
                journey.coverPhotoPath?.let { add(it) }
                media.forEach { if (it.filePath !in this) add(it.filePath) }
            }.take(4)

            JourneySummary(
                journey = journey,
                mediaCount = media.size,
                photoCount = photoCount,
                videoCount = videoCount,
                noteCount = notes.size,
                previewPaths = previews
            )
        }
    }

    fun observeJourney(journeyId: String): Flow<Journey?> = dao.observeJourneyById(journeyId)

    fun observeMedia(journeyId: String): Flow<List<MediaItem>> =
        dao.observeMediaForJourney(journeyId)

    fun observeNotes(journeyId: String): Flow<List<JournalNote>> =
        dao.observeNotesForJourney(journeyId)

    fun observeReferencedMediaCount(): Flow<Int> = dao.observeReferencedMediaCount()

    suspend fun createJourney(
        title: String,
        description: String,
        category: JourneyCategory,
        isWishlist: Boolean,
        latitude: Double?,
        longitude: Double?,
        locationName: String?,
        startDate: Long = System.currentTimeMillis()
    ): Journey {
        val journey = Journey(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            description = description.trim(),
            category = category,
            startDate = startDate,
            latitude = latitude,
            longitude = longitude,
            locationName = locationName?.trim()?.takeIf { it.isNotEmpty() },
            isWishlist = isWishlist,
            createdAt = System.currentTimeMillis()
        )
        mediaStorage.getJourneyDir(journey.id)
        dao.insertJourney(journey)
        return journey
    }

    suspend fun updateJourney(journey: Journey) {
        dao.updateJourney(journey)
    }

    suspend fun toggleWishlist(journeyId: String, isWishlist: Boolean) {
        dao.updateWishlistStatus(journeyId, isWishlist)
    }

    suspend fun setCoverPhoto(journeyId: String, filePath: String?) {
        dao.updateCoverPhoto(journeyId, filePath)
    }

    suspend fun deleteJourney(journeyId: String) {
        dao.deleteJourneyById(journeyId)
        mediaStorage.deleteJourneyFolder(journeyId)
    }

    suspend fun addCapturedPhoto(
        journeyId: String,
        file: File,
        latitude: Double?,
        longitude: Double?,
        caption: String = ""
    ): MediaItem {
        val item = MediaItem(
            id = UUID.randomUUID().toString(),
            journeyId = journeyId,
            filePath = file.absolutePath,
            type = MediaType.PHOTO,
            caption = caption,
            latitude = latitude,
            longitude = longitude,
            capturedAt = System.currentTimeMillis(),
            isReferenced = false
        )
        dao.insertMediaItem(item)

        val journey = dao.getJourneyById(journeyId)
        if (journey != null && journey.coverPhotoPath.isNullOrBlank()) {
            dao.updateCoverPhoto(journeyId, file.absolutePath)
        }
        return item
    }

    suspend fun importMediaFromUris(
        journeyId: String,
        uris: List<Uri>,
        importMode: MediaImportMode,
        imageQuality: ImageQuality
    ): Int {
        val imported = mutableListOf<MediaItem>()
        val refOnly = importMode == MediaImportMode.REFERENCE
        for (uri in uris) {
            val meta = mediaStorage.importMediaFromUri(
                journeyId = journeyId,
                uri = uri,
                referenceOnly = refOnly,
                imageQuality = imageQuality
            ) ?: continue
            imported += MediaItem(
                id = UUID.randomUUID().toString(),
                journeyId = journeyId,
                filePath = meta.pathOrUri,
                type = meta.type,
                caption = "",
                latitude = meta.latitude,
                longitude = meta.longitude,
                capturedAt = meta.capturedAt,
                isReferenced = meta.isReferenced
            )
        }
        if (imported.isNotEmpty()) {
            dao.insertMediaItems(imported)
            val journey = dao.getJourneyById(journeyId)
            if (journey != null) {
                var updated = journey
                var changed = false
                if (updated.coverPhotoPath.isNullOrBlank()) {
                    val firstCover = imported.firstOrNull { it.type == MediaType.PHOTO }
                        ?: imported.first()
                    updated = updated.copy(coverPhotoPath = firstCover.filePath)
                    changed = true
                }
                if (updated.latitude == null && updated.longitude == null) {
                    val withGps = imported.firstOrNull { it.latitude != null && it.longitude != null }
                    if (withGps != null) {
                        updated = updated.copy(
                            latitude = withGps.latitude,
                            longitude = withGps.longitude
                        )
                        changed = true
                    }
                }
                if (changed) dao.updateJourney(updated)
            }
        }
        return imported.size
    }

    /**
     * Converts referenced Gallery URI items into isolated local copies inside their
     * respective journey folders, updating cover paths if needed.
     */
    suspend fun promoteReferencedToLocal(
        items: List<MediaItem>,
        imageQuality: ImageQuality
    ): Int {
        var converted = 0
        for (item in items) {
            if (!item.isReferenced) continue
            val localFile = mediaStorage.promoteReferencedToLocal(item, imageQuality) ?: continue
            val updated = item.copy(
                filePath = localFile.absolutePath,
                isReferenced = false
            )
            dao.updateMediaItem(updated)

            val journey = dao.getJourneyById(item.journeyId)
            if (journey != null && journey.coverPhotoPath == item.filePath) {
                dao.updateCoverPhoto(item.journeyId, localFile.absolutePath)
            }
            converted += 1
        }
        return converted
    }

    suspend fun promoteAllReferencedToLocal(imageQuality: ImageQuality): Int {
        val referenced = dao.getAllReferencedMedia()
        return promoteReferencedToLocal(referenced, imageQuality)
    }

    suspend fun updateMediaCaption(mediaId: String, caption: String) {
        dao.updateMediaCaption(mediaId, caption.trim())
    }

    suspend fun deleteMediaItem(item: MediaItem) {
        deleteMediaItems(listOf(item))
    }

    suspend fun deleteMediaItems(items: List<MediaItem>) {
        if (items.isEmpty()) return
        val journeyId = items.first().journeyId
        val deletedPaths = items.map { it.filePath }.toSet()

        items.forEach { item ->
            dao.deleteMediaItem(item)
            if (!item.isReferenced) {
                mediaStorage.deleteMediaFile(item.filePath)
            }
        }

        val journey = dao.getJourneyById(journeyId)
        if (journey != null && journey.coverPhotoPath in deletedPaths) {
            val remaining = dao.getMediaForJourney(journeyId)
            val nextCover = remaining.firstOrNull { it.type == MediaType.PHOTO }?.filePath
                ?: remaining.firstOrNull()?.filePath
            dao.updateCoverPhoto(journeyId, nextCover)
        }
    }

    suspend fun saveMediaItemsToGallery(items: List<MediaItem>): Int {
        var saved = 0
        items.forEach { item ->
            if (mediaStorage.saveMediaToGallery(item)) saved += 1
        }
        return saved
    }

    suspend fun exportAllToZip(outputUri: Uri): Boolean {
        val journeys = dao.getAllJourneysSnapshot()
        val media = dao.getAllMediaSnapshot()
        val notes = dao.getAllNotesSnapshot()
        return mediaStorage.exportBackupZip(outputUri, journeys, media, notes)
    }

    suspend fun addNote(journeyId: String, title: String, content: String) {
        if (title.isBlank() && content.isBlank()) return
        dao.insertNote(
            JournalNote(
                id = UUID.randomUUID().toString(),
                journeyId = journeyId,
                title = title.trim().ifBlank { "Journal Entry" },
                content = content.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteNote(note: JournalNote) {
        dao.deleteNote(note)
    }
}
