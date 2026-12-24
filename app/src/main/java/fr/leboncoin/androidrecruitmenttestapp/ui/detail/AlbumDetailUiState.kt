package fr.leboncoin.androidrecruitmenttestapp.ui.detail

import androidx.compose.runtime.Immutable
import fr.leboncoin.domain.model.Album

@Immutable
sealed interface AlbumDetailUiState {
    data object Loading : AlbumDetailUiState
    data object NotFound : AlbumDetailUiState
    data class Success(val album: Album) : AlbumDetailUiState
}
