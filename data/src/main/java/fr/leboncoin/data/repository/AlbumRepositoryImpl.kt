package fr.leboncoin.data.repository

import fr.leboncoin.data.local.dao.AlbumDao
import fr.leboncoin.data.local.dao.FavoriteDao
import fr.leboncoin.data.mapper.toDomain
import fr.leboncoin.data.mapper.toEntity
import fr.leboncoin.data.network.api.AlbumApiService
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AlbumRepositoryImpl(
    private val apiService: AlbumApiService,
    private val albumDao: AlbumDao,
    private val favoriteDao: FavoriteDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AlbumRepository {

    override fun observeAlbums(): Flow<List<Album>> =
        albumDao.observeAlbumsWithFavorites()
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(ioDispatcher)

    override fun observeAlbumById(id: Int): Flow<Album?> =
        albumDao.observeAlbumWithFavorite(id)
            .map { it?.toDomain() }
            .flowOn(ioDispatcher)

    override suspend fun refreshAlbums(): Result<Unit> = withContext(ioDispatcher) {
        try {
            val remoteAlbums = apiService.getAlbums()
            albumDao.replaceAll(remoteAlbums.map { it.toEntity() })
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun toggleFavorite(id: Int) = withContext(ioDispatcher) {
        favoriteDao.toggle(id)
    }

    override suspend fun hasCachedAlbums(): Boolean = withContext(ioDispatcher) {
        albumDao.count() > 0
    }
}
