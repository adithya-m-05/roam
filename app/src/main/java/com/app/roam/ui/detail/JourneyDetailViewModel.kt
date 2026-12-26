package com.app.roam.ui.detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.app.roam.data.model.JournalNote
import com.app.roam.data.model.Journey
import com.app.roam.data.model.JourneyCategory
import com.app.roam.data.model.MediaItem
import com.app.roam.data.repository.RoamRepository
import com.app.roam.data.settings.SettingsRepository
import com.app.roam.media.LocationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class DetailTab(val label: String) {
    PHOTOS("Photos"),
    NOTES("Notes"),
    DETAILS("Details")
}

data class JourneyDetailUiState(
    val journey: Journey? = null,
    val mediaItems: List<MediaItem> = emptyList(),
    val notes: List<JournalNote> = emptyList(),
    val folderSizeBytes: Long = 0L,
    val selectedTab: DetailTab = DetailTab.PHOTOS,
    val isImporting: Boolean = false,
    val isSavingToGallery: Boolean = false,
    val statusMessage: String? = null,
    val isTaggingLocation: Boolean = false
)

class JourneyDetailViewModel(
    private val journeyId: String,
    private val repository: RoamRepository,
    private val locationHelper: LocationHelper,
    private val settingsRepo: SettingsRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(DetailTab.PHOTOS)
    private val isImporting = MutableStateFlow(false)
    private val isSavingToGallery = MutableStateFlow(false)
    private val isTaggingLocation = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val folderSizeBytes = MutableStateFlow(0L)

    init {
        refreshFolderSize()
    }

    val uiState: StateFlow<JourneyDetailUiState> = combine(
        repository.observeJourney(journeyId),
        repository.observeMedia(journeyId),
        repository.observeNotes(journeyId),
        selectedTab,
        combine(
            isImporting,
            isSavingToGallery,
            isTaggingLocation,
            statusMessage,
            folderSizeBytes
        ) { imp, sav, tag, msg, size ->
            listOf(imp, sav, tag, msg, size)
        }
    ) { journey, media, notes, tab, extra ->
        JourneyDetailUiState(
            journey = journey,
            mediaItems = media,
            notes = notes,
            folderSizeBytes = extra[4] as Long,
            selectedTab = tab,
            isImporting = extra[0] as Boolean,
            isSavingToGallery = extra[1] as Boolean,
            isTaggingLocation = extra[2] as Boolean,
            statusMessage = extra[3] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = JourneyDetailUiState()
    )

    private fun refreshFolderSize() {
        viewModelScope.launch(Dispatchers.IO) {
            folderSizeBytes.value = repository.mediaStorage.getJourneyFolderSizeBytes(journeyId)
        }
    }

    fun selectTab(tab: DetailTab) {
        selectedTab.value = tab
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun createPhotoOutputFile(): File = repository.mediaStorage.createPhotoOutputFile(journeyId)

    fun onPhotoCaptured(file: File) {
        viewModelScope.launch {
            val shouldTag = settingsRepo.settings.value.autoTagGps
            val location = if (shouldTag && locationHelper.hasLocationPermission()) {
                locationHelper.getCurrentLocation(reverseGeocode = false)
            } else {
                null
            }
            repository.addCapturedPhoto(
                journeyId = journeyId,
                file = file,
                latitude = location?.latitude,
                longitude = location?.longitude
            )
            // If journey doesn't have coordinates yet, auto-pin it from the captured photo
            val currentJourney = uiState.value.journey
            if (currentJourney != null && currentJourney.latitude == null && location != null) {
                repository.updateJourney(
                    currentJourney.copy(
                        latitude = location.latitude,
                        longitude = location.longitude
                    )
                )
            }
            refreshFolderSize()
            statusMessage.value = "Photo saved to journey folder"
        }
    }

    fun importMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val settings = settingsRepo.settings.value
        viewModelScope.launch {
            isImporting.value = true
            val count = withContext(Dispatchers.IO) {
                repository.importMediaFromUris(
                    journeyId = journeyId,
                    uris = uris,
                    importMode = settings.mediaImportMode,
                    imageQuality = settings.imageQuality
                )
            }
            isImporting.value = false
            refreshFolderSize()
            val verb = if (settings.mediaImportMode == com.app.roam.data.settings.MediaImportMode.REFERENCE) {
                "Linked"
            } else {
                "Imported"
            }
            statusMessage.value = when (count) {
                0 -> "Couldn't import selected media"
                1 -> "$verb 1 item"
                else -> "$verb $count items"
            }
        }
    }

    fun saveCopyInApp(items: List<MediaItem>, onDone: () -> Unit = {}) {
        val referenced = items.filter { it.isReferenced }
        if (referenced.isEmpty()) return
        viewModelScope.launch {
            isSavingToGallery.value = true
            val count = withContext(Dispatchers.IO) {
                repository.promoteReferencedToLocal(
                    items = referenced,
                    imageQuality = settingsRepo.settings.value.imageQuality
                )
            }
            isSavingToGallery.value = false
            refreshFolderSize()
            statusMessage.value = when (count) {
                0 -> "Couldn't copy linked item"
                1 -> "Saved copy in Roam folder"
                else -> "Saved $count copies in Roam folder"
            }
            onDone()
        }
    }

    fun setCoverPhoto(item: MediaItem) {
        viewModelScope.launch {
            repository.setCoverPhoto(journeyId, item.filePath)
            statusMessage.value = "Cover photo updated"
        }
    }

    fun updateCaption(item: MediaItem, caption: String) {
        viewModelScope.launch {
            repository.updateMediaCaption(item.id, caption)
        }
    }

    fun deleteMedia(item: MediaItem) {
        viewModelScope.launch {
            repository.deleteMediaItem(item)
            refreshFolderSize()
            statusMessage.value = "Removed from folder"
        }
    }

    fun deleteMediaItems(items: List<MediaItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            repository.deleteMediaItems(items)
            refreshFolderSize()
            statusMessage.value = if (items.size == 1) {
                "Deleted 1 item"
            } else {
                "Deleted ${items.size} items"
            }
        }
    }

    fun saveMediaToGallery(items: List<MediaItem>, onDone: () -> Unit = {}) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            isSavingToGallery.value = true
            val savedCount = withContext(Dispatchers.IO) {
                repository.saveMediaItemsToGallery(items)
            }
            isSavingToGallery.value = false
            statusMessage.value = when (savedCount) {
                0 -> "Couldn't save to Gallery"
                1 -> "Saved 1 item to Roam album"
                else -> "Saved $savedCount items to Roam album"
            }
            onDone()
        }
    }

    fun addNote(title: String, content: String) {
        viewModelScope.launch {
            repository.addNote(journeyId, title, content)
            statusMessage.value = "Note added"
        }
    }

    fun deleteNote(note: JournalNote) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    fun updateJourney(
        title: String,
        description: String,
        category: JourneyCategory,
        isWishlist: Boolean,
        latitude: Double?,
        longitude: Double?,
        locationName: String?
    ) {
        val current = uiState.value.journey ?: return
        viewModelScope.launch {
            repository.updateJourney(
                current.copy(
                    title = title,
                    description = description,
                    category = category,
                    isWishlist = isWishlist,
                    latitude = latitude,
                    longitude = longitude,
                    locationName = locationName
                )
            )
            statusMessage.value = "Journey updated"
        }
    }

    fun toggleWishlist() {
        val current = uiState.value.journey ?: return
        viewModelScope.launch {
            val next = !current.isWishlist
            repository.toggleWishlist(journeyId, next)
            statusMessage.value = if (next) "Moved to Wishlist" else "Marked as Visited Journey"
        }
    }

    fun tagCurrentLocation() {
        val current = uiState.value.journey ?: return
        viewModelScope.launch {
            isTaggingLocation.value = true
            val loc = locationHelper.getCurrentLocation(reverseGeocode = true)
            isTaggingLocation.value = false
            if (loc != null) {
                repository.updateJourney(
                    current.copy(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        locationName = current.locationName?.takeIf { it.isNotBlank() }
                            ?: loc.locationName
                    )
                )
                statusMessage.value = "Location pinned to map"
            } else {
                statusMessage.value = "Couldn't fetch GPS coordinates"
            }
        }
    }

    fun deleteJourney(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteJourney(journeyId)
            onDeleted()
        }
    }

    class Factory(
        private val journeyId: String,
        private val repository: RoamRepository,
        private val locationHelper: LocationHelper,
        private val settingsRepo: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return JourneyDetailViewModel(journeyId, repository, locationHelper, settingsRepo) as T
        }
    }
}
