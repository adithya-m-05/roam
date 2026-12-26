package com.app.roam.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.app.roam.data.repository.RoamRepository
import com.app.roam.data.settings.CoordinateFormat
import com.app.roam.data.settings.GridDensity
import com.app.roam.data.settings.ImageQuality
import com.app.roam.data.settings.MapLayer
import com.app.roam.data.settings.MediaImportMode
import com.app.roam.data.settings.RoamSettings
import com.app.roam.data.settings.SettingsRepository
import com.app.roam.data.settings.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class StorageBreakdown(
    val journeysBytes: Long = 0L,
    val mapCacheBytes: Long = 0L,
    val imageCacheBytes: Long = 0L
)

data class SettingsUiState(
    val settings: RoamSettings = RoamSettings(),
    val storage: StorageBreakdown = StorageBreakdown(),
    val referencedMediaCount: Int = 0,
    val totalJourneys: Int = 0,
    val totalMedia: Int = 0,
    val isBusy: Boolean = false,
    val statusMessage: String? = null
)

class SettingsViewModel(
    private val settingsRepo: SettingsRepository,
    private val repository: RoamRepository
) : ViewModel() {

    private val storage = MutableStateFlow(StorageBreakdown())
    private val isBusy = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)

    init {
        refreshStorage()
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepo.settings,
        storage,
        repository.observeReferencedMediaCount(),
        repository.observeJourneySummaries(),
        combine(isBusy, statusMessage) { b, m -> b to m }
    ) { s, st, refCount, summaries, busyAndMsg ->
        SettingsUiState(
            settings = s,
            storage = st,
            referencedMediaCount = refCount,
            totalJourneys = summaries.size,
            totalMedia = summaries.sumOf { it.mediaCount },
            isBusy = busyAndMsg.first,
            statusMessage = busyAndMsg.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(settings = settingsRepo.settings.value)
    )

    fun refreshStorage() {
        viewModelScope.launch(Dispatchers.IO) {
            storage.value = StorageBreakdown(
                journeysBytes = repository.mediaStorage.getTotalJourneysStorageBytes(),
                mapCacheBytes = repository.mediaStorage.getMapTileCacheBytes(),
                imageCacheBytes = repository.mediaStorage.getImageCacheBytes()
            )
        }
    }

    fun clearStatus() {
        statusMessage.value = null
    }

    fun setThemeMode(mode: ThemeMode) = settingsRepo.setThemeMode(mode)
    fun setMediaImportMode(mode: MediaImportMode) = settingsRepo.setMediaImportMode(mode)
    fun setImageQuality(quality: ImageQuality) = settingsRepo.setImageQuality(quality)
    fun setShowLinkedBadge(show: Boolean) = settingsRepo.setShowLinkedBadge(show)
    fun setDefaultMapLayer(layer: MapLayer) = settingsRepo.setDefaultMapLayer(layer)
    fun setAutoTagGps(enabled: Boolean) = settingsRepo.setAutoTagGps(enabled)
    fun setCoordinateFormat(format: CoordinateFormat) = settingsRepo.setCoordinateFormat(format)
    fun setHapticsEnabled(enabled: Boolean) = settingsRepo.setHapticsEnabled(enabled)
    fun setGridDensity(density: GridDensity) = settingsRepo.setGridDensity(density)
    fun setAppLockEnabled(enabled: Boolean) = settingsRepo.setAppLockEnabled(enabled)

    fun clearMapCache() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.mediaStorage.clearMapTileCache()
            refreshStorage()
            statusMessage.value = "Map tile cache cleared"
        }
    }

    fun clearImageCache() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.mediaStorage.clearImageCache()
            refreshStorage()
            statusMessage.value = "Image cache cleared"
        }
    }

    fun convertAllReferencedToLocal() {
        viewModelScope.launch {
            isBusy.value = true
            val count = withContext(Dispatchers.IO) {
                repository.promoteAllReferencedToLocal(settingsRepo.settings.value.imageQuality)
            }
            isBusy.value = false
            refreshStorage()
            statusMessage.value = when (count) {
                0 -> "No linked items could be copied"
                1 -> "Saved 1 linked item into Roam"
                else -> "Saved $count linked items into Roam"
            }
        }
    }

    fun exportBackup(outputUri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            val ok = withContext(Dispatchers.IO) {
                repository.exportAllToZip(outputUri)
            }
            isBusy.value = false
            statusMessage.value = if (ok) {
                "Backup ZIP exported successfully"
            } else {
                "Failed to export backup ZIP"
            }
        }
    }

    class Factory(
        private val settingsRepo: SettingsRepository,
        private val repository: RoamRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(settingsRepo, repository) as T
        }
    }
}
