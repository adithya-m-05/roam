package com.app.roam.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.app.roam.data.model.JourneyCategory
import com.app.roam.data.model.JourneySummary
import com.app.roam.data.repository.RoamRepository
import com.app.roam.data.settings.JourneySortOrder
import com.app.roam.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeFilter(val label: String) {
    ALL("All"),
    DRIVES("Drives"),
    CAFES("Cafes"),
    VIEWPOINTS("Viewpoints"),
    PHOTO_SPOTS("Photo Spots"),
    TRIPS("Trips"),
    WISHLIST("Wishlist"),
    OTHER("Other")
}

fun filterJourneys(summaries: List<JourneySummary>, filter: HomeFilter): List<JourneySummary> =
    when (filter) {
        HomeFilter.ALL -> summaries
        HomeFilter.DRIVES -> summaries.filter { it.journey.category == JourneyCategory.DRIVE }
        HomeFilter.CAFES -> summaries.filter { it.journey.category == JourneyCategory.CAFE }
        HomeFilter.VIEWPOINTS -> summaries.filter { it.journey.category == JourneyCategory.VIEWPOINT }
        HomeFilter.PHOTO_SPOTS -> summaries.filter { it.journey.category == JourneyCategory.PHOTO_SPOT }
        HomeFilter.TRIPS -> summaries.filter { it.journey.category == JourneyCategory.TRIP }
        HomeFilter.WISHLIST -> summaries.filter { it.journey.isWishlist }
        HomeFilter.OTHER -> summaries.filter { it.journey.category == JourneyCategory.OTHER }
    }

data class HomeUiState(
    val selectedFilter: HomeFilter = HomeFilter.ALL,
    val allJourneys: List<JourneySummary> = emptyList(),
    val filteredJourneys: List<JourneySummary> = emptyList(),
    val totalJourneys: Int = 0,
    val totalPhotos: Int = 0,
    val totalWishlist: Int = 0,
    val isCreateSheetOpen: Boolean = false
)

class HomeViewModel(
    private val repository: RoamRepository,
    private val settingsRepo: SettingsRepository
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(HomeFilter.ALL)
    private val isCreateSheetOpen = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeJourneySummaries(),
        settingsRepo.settings,
        selectedFilter,
        isCreateSheetOpen
    ) { summaries, settings, filter, sheetOpen ->
        val sorted = when (settings.journeySortOrder) {
            JourneySortOrder.NEWEST -> summaries.sortedByDescending { it.journey.createdAt }
            JourneySortOrder.OLDEST -> summaries.sortedBy { it.journey.createdAt }
            JourneySortOrder.TRIP_DATE -> summaries.sortedByDescending { it.journey.startDate }
            JourneySortOrder.TITLE_AZ -> summaries.sortedBy { it.journey.title.lowercase() }
        }
        val filtered = filterJourneys(sorted, filter)
        HomeUiState(
            selectedFilter = filter,
            allJourneys = sorted,
            filteredJourneys = filtered,
            totalJourneys = sorted.size,
            totalPhotos = sorted.sumOf { it.mediaCount },
            totalWishlist = sorted.count { it.journey.isWishlist },
            isCreateSheetOpen = sheetOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun selectFilter(filter: HomeFilter) {
        selectedFilter.value = filter
    }

    fun setSortOrder(order: JourneySortOrder) {
        settingsRepo.setJourneySortOrder(order)
    }

    fun setCreateSheetOpen(open: Boolean) {
        isCreateSheetOpen.value = open
    }

    fun createJourney(
        title: String,
        description: String,
        category: JourneyCategory,
        isWishlist: Boolean,
        latitude: Double?,
        longitude: Double?,
        locationName: String?,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val created = repository.createJourney(
                title = title,
                description = description,
                category = category,
                isWishlist = isWishlist,
                latitude = latitude,
                longitude = longitude,
                locationName = locationName
            )
            isCreateSheetOpen.value = false
            onCreated(created.id)
        }
    }

    class Factory(
        private val repository: RoamRepository,
        private val settingsRepo: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository, settingsRepo) as T
        }
    }
}
