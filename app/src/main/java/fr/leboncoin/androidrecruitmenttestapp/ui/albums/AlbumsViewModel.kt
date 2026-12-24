package fr.leboncoin.androidrecruitmenttestapp.ui.albums

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.usecase.ObserveAlbumsUseCase
import fr.leboncoin.domain.usecase.RefreshAlbumsUseCase
import fr.leboncoin.domain.usecase.ToggleFavoriteUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AlbumsViewModel(
    private val savedStateHandle: SavedStateHandle,
    observeAlbumsUseCase: ObserveAlbumsUseCase,
    private val refreshAlbumsUseCase: RefreshAlbumsUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
) : ViewModel() {

    private val filterFlow: StateFlow<AlbumsFilter> = savedStateHandle.getStateFlow(
        key = KEY_FILTER,
        initialValue = AlbumsFilter.ALL,
    )

    private val refreshState = MutableStateFlow(RefreshState())

    val uiState: StateFlow<AlbumsUiState> = combine(
        observeAlbumsUseCase(),
        filterFlow,
        refreshState,
    ) { allAlbums, filter, refresh ->
        val favoritesCount = allAlbums.count { it.isFavorite }
        val displayedAlbums = when (filter) {
            AlbumsFilter.ALL -> allAlbums
            AlbumsFilter.FAVORITES -> allAlbums.filter { it.isFavorite }
        }
        val showFullError = allAlbums.isEmpty() && !refresh.isLoading && refresh.lastError != null

        AlbumsUiState(
            albums = displayedAlbums,
            totalCount = allAlbums.size,
            favoritesCount = favoritesCount,
            filter = filter,
            isLoading = refresh.isLoading && allAlbums.isEmpty(),
            isRefreshing = refresh.isRefreshing,
            errorMessage = if (showFullError) refresh.lastError else null,
            snackbarMessage = if (!showFullError) refresh.snackbarMessage else null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AlbumsUiState(isLoading = true),
    )

    init {
        loadInitialAlbums()
    }

    private fun loadInitialAlbums() {
        viewModelScope.launch {
            refreshState.update { it.copy(isLoading = true, lastError = null) }
            val result = refreshAlbumsUseCase(force = false)
            refreshState.update { current ->
                current.copy(
                    isLoading = false,
                    lastError = result.exceptionOrNull()?.let { it.message ?: DEFAULT_ERROR },
                )
            }
        }
    }

    fun refresh() {
        if (refreshState.value.isRefreshing) return
        viewModelScope.launch {
            refreshState.update {
                it.copy(isRefreshing = true, lastError = null, snackbarMessage = null)
            }
            val result = refreshAlbumsUseCase(force = true)
            refreshState.update { current ->
                val error = result.exceptionOrNull()
                current.copy(
                    isRefreshing = false,
                    lastError = error?.let { it.message ?: DEFAULT_ERROR },
                    snackbarMessage = error?.let { REFRESH_FAILED_MARKER },
                )
            }
        }
    }

    fun setFilter(filter: AlbumsFilter) {
        savedStateHandle[KEY_FILTER] = filter
    }

    fun toggleFavorite(album: Album) {
        viewModelScope.launch {
            toggleFavoriteUseCase(album.id)
        }
    }

    fun consumeSnackbar() {
        refreshState.update { it.copy(snackbarMessage = null) }
    }

    private data class RefreshState(
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val lastError: String? = null,
        val snackbarMessage: String? = null,
    )

    companion object {
        const val KEY_FILTER = "albums_filter"
        const val REFRESH_FAILED_MARKER = "REFRESH_FAILED"
        private const val DEFAULT_ERROR = "LOAD_FAILED"
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
