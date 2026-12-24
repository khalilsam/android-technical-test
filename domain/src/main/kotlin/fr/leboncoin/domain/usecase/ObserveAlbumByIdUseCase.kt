package fr.leboncoin.domain.usecase

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.Flow

class ObserveAlbumByIdUseCase(
    private val repository: AlbumRepository,
) {
    operator fun invoke(id: Int): Flow<Album?> = repository.observeAlbumById(id)
}
