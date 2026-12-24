package fr.leboncoin.androidrecruitmenttestapp.ui.albums

import androidx.compose.runtime.Immutable
import fr.leboncoin.domain.model.Album

enum class AlbumsFilter {
    ALL,
    FAVORITES,
}

@Immutable
data class AlbumsUiState(
    val albums: List<Album> = emptyList(),
    val totalCount: Int = 0,
    val favoritesCount: Int = 0,
    val filter: AlbumsFilter = AlbumsFilter.ALL,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
)
