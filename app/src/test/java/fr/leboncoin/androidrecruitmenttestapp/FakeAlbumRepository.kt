package fr.leboncoin.androidrecruitmenttestapp

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeAlbumRepository(
    initialAlbums: List<Album> = emptyList(),
) : AlbumRepository {

    private val albumsFlow = MutableStateFlow(initialAlbums)
    var remoteAlbums: List<Album> = emptyList()
    var refreshError: Throwable? = null
    var refreshCalls: Int = 0
        private set

    override fun observeAlbums(): Flow<List<Album>> = albumsFlow

    override fun observeAlbumById(id: Int): Flow<Album?> =
        albumsFlow.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun refreshAlbums(): Result<Unit> {
        refreshCalls++
        refreshError?.let { return Result.failure(it) }
        val existingFavorites = albumsFlow.value.filter { it.isFavorite }.map { it.id }.toSet()
        albumsFlow.value = remoteAlbums.map { album ->
            album.copy(isFavorite = album.id in existingFavorites || album.isFavorite)
        }
        return Result.success(Unit)
    }

    override suspend fun toggleFavorite(id: Int) {
        albumsFlow.value = albumsFlow.value.map { album ->
            if (album.id == id) album.copy(isFavorite = !album.isFavorite) else album
        }
    }

    override suspend fun hasCachedAlbums(): Boolean = albumsFlow.value.isNotEmpty()
}
