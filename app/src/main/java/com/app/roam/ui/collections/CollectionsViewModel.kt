package com.app.roam.ui.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.app.roam.data.model.JourneyCategory
import com.app.roam.data.model.JourneySummary
import com.app.roam.data.repository.RoamRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CategoryCollection(
    val category: JourneyCategory,
    val journeyCount: Int,
    val mediaCount: Int,
    val stackPreviewPaths: List<String>,
    val latestJourneyId: String?
)

data class CollectionsUiState(
    val categories: List<CategoryCollection> = emptyList(),
    val wishlistJourneys: List<JourneySummary> = emptyList(),
    val totalActiveJourneys: Int = 0,
    val totalWishlistCount: Int = 0
)

class CollectionsViewModel(
    private val repository: RoamRepository
) : ViewModel() {

    val uiState: StateFlow<CollectionsUiState> = repository.observeJourneySummaries()
        .map { summaries ->
            val active = summaries.filter { !it.journey.isWishlist }
            val wishlist = summaries.filter { it.journey.isWishlist }

            val categoryCollections = JourneyCategory.entries.mapNotNull { cat ->
                val items = active.filter { it.journey.category == cat }
                if (items.isEmpty()) return@mapNotNull null
                val stackPaths = items.flatMap { it.previewPaths }.distinct().take(3)
                CategoryCollection(
                    category = cat,
                    journeyCount = items.size,
                    mediaCount = items.sumOf { it.mediaCount },
                    stackPreviewPaths = stackPaths,
                    latestJourneyId = items.firstOrNull()?.journey?.id
                )
            }

            CollectionsUiState(
                categories = categoryCollections,
                wishlistJourneys = wishlist,
                totalActiveJourneys = active.size,
                totalWishlistCount = wishlist.size
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CollectionsUiState()
        )

    fun convertWishlistToActive(journeyId: String) {
        viewModelScope.launch {
            repository.toggleWishlist(journeyId, isWishlist = false)
        }
    }

    class Factory(private val repository: RoamRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CollectionsViewModel(repository) as T
        }
    }
}
