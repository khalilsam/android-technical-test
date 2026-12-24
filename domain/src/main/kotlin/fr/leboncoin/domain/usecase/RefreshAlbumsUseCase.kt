package fr.leboncoin.domain.usecase

import fr.leboncoin.domain.repository.AlbumRepository

class RefreshAlbumsUseCase(
    private val repository: AlbumRepository,
) {
    suspend operator fun invoke(force: Boolean = false): Result<Unit> {
        if (!force && repository.hasCachedAlbums()) {
            return Result.success(Unit)
        }
        return repository.refreshAlbums()
    }
}
