package fr.leboncoin.androidrecruitmenttestapp.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.leboncoin.domain.usecase.ObserveAlbumByIdUseCase
import fr.leboncoin.domain.usecase.ToggleFavoriteUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlbumDetailViewModel(
    private val itemId: Int,
    observeAlbumByIdUseCase: ObserveAlbumByIdUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
) : ViewModel() {

    val uiState: StateFlow<AlbumDetailUiState> = observeAlbumByIdUseCase(itemId)
        .map { album ->
            if (album != null) {
                AlbumDetailUiState.Success(album)
            } else {
                AlbumDetailUiState.NotFound
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AlbumDetailUiState.Loading,
        )

    fun toggleFavorite() {
        viewModelScope.launch {
            toggleFavoriteUseCase(itemId)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
