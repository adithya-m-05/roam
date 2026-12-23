package com.app.roam.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.app.roam.data.model.JourneySummary
import com.app.roam.data.repository.RoamRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class MapPinFilter(val label: String) {
    ALL("All"),
    VISITED("Visited"),
    WISHLIST("Wishlist")
}

data class MapUiState(
    val filter: MapPinFilter = MapPinFilter.ALL,
    val searchQuery: String = "",
    val pinnedJourneys: List<JourneySummary> = emptyList(),
    val selectedJourney: JourneySummary? = null,
    val visitedCount: Int = 0,
    val wishlistCount: Int = 0,
    val focusJourneyId: String? = null
)

class MapViewModel(
    repository: RoamRepository
) : ViewModel() {

    private val filter = MutableStateFlow(MapPinFilter.ALL)
    private val searchQuery = MutableStateFlow("")
    private val selectedJourneyId = MutableStateFlow<String?>(null)
    private val pendingFocusId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MapUiState> = combine(
        repository.observeJourneySummaries(),
        filter,
        searchQuery,
        selectedJourneyId,
        pendingFocusId
    ) { summaries, currentFilter, query, selectedId, focusId ->
        val withCoords = summaries.filter {
            it.journey.latitude != null && it.journey.longitude != null
        }
        val visited = withCoords.count { !it.journey.isWishlist }
        val wishlist = withCoords.count { it.journey.isWishlist }

        val filtered = withCoords.filter { summary ->
            val matchesFilter = when (currentFilter) {
                MapPinFilter.ALL -> true
                MapPinFilter.VISITED -> !summary.journey.isWishlist
                MapPinFilter.WISHLIST -> summary.journey.isWishlist
            }
            val matchesQuery = query.isBlank() ||
                summary.journey.title.contains(query, ignoreCase = true) ||
                summary.journey.locationName?.contains(query, ignoreCase = true) == true ||
                summary.journey.category.label.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }

        val activeId = selectedId ?: focusId
        val selected = filtered.firstOrNull { it.journey.id == activeId }

        MapUiState(
            filter = currentFilter,
            searchQuery = query,
            pinnedJourneys = filtered,
            selectedJourney = selected,
            visitedCount = visited,
            wishlistCount = wishlist,
            focusJourneyId = focusId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MapUiState()
    )

    fun setFilter(newFilter: MapPinFilter) {
        filter.value = newFilter
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectJourney(journeyId: String?) {
        selectedJourneyId.value = journeyId
    }

    fun focusJourney(journeyId: String?) {
        pendingFocusId.value = journeyId
        if (journeyId != null) {
            selectedJourneyId.value = journeyId
        }
    }

    fun clearFocusRequest() {
        pendingFocusId.value = null
    }

    class Factory(private val repository: RoamRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MapViewModel(repository) as T
        }
    }
}
