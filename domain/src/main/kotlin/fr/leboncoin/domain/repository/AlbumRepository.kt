package fr.leboncoin.domain.repository

import fr.leboncoin.domain.model.Album
import kotlinx.coroutines.flow.Flow

interface AlbumRepository {
    fun observeAlbums(): Flow<List<Album>>
    fun observeAlbumById(id: Int): Flow<Album?>
    suspend fun refreshAlbums(): Result<Unit>
    suspend fun toggleFavorite(id: Int)
    suspend fun hasCachedAlbums(): Boolean
}
