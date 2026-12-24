package fr.leboncoin.data.repository

import app.cash.turbine.test
import fr.leboncoin.data.local.dao.AlbumDao
import fr.leboncoin.data.local.dao.FavoriteDao
import fr.leboncoin.data.local.entity.AlbumEntity
import fr.leboncoin.data.local.entity.FavoriteEntity
import fr.leboncoin.data.local.model.AlbumWithFavorite
import fr.leboncoin.data.network.api.AlbumApiService
import fr.leboncoin.data.network.model.AlbumDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumRepositoryImplTest {

    @Test
    fun refreshAlbums_savesRemoteItemsAndPreservesFavorites() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val store = InMemoryAlbumStore(
            initialAlbums = listOf(sampleEntity(id = 1, title = "Old")),
            initialFavorites = setOf(1),
        )
        val fakeApi = object : AlbumApiService {
            override suspend fun getAlbums(): List<AlbumDto> = listOf(
                sampleDto(id = 1, title = "Updated"),
                sampleDto(id = 2, title = "New"),
            )
        }
        val repository = AlbumRepositoryImpl(fakeApi, store.albumDao, store.favoriteDao, dispatcher)

        val result = repository.refreshAlbums()

        assertTrue(result.isSuccess)
        repository.observeAlbums().test {
            val items = awaitItem()
            assertEquals(2, items.size)
            assertEquals("Updated", items[0].title)
            assertTrue("Favorite must survive remote refresh", items[0].isFavorite)
            assertFalse(items[1].isFavorite)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun refreshAlbums_whenNetworkFails_returnsFailureAndKeepsCache() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val store = InMemoryAlbumStore(
            initialAlbums = listOf(sampleEntity(id = 1, title = "Cached")),
            initialFavorites = setOf(1),
        )
        val failingApi = object : AlbumApiService {
            override suspend fun getAlbums(): List<AlbumDto> = throw IOException("offline")
        }
        val repository = AlbumRepositoryImpl(failingApi, store.albumDao, store.favoriteDao, dispatcher)

        val result = repository.refreshAlbums()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
        assertTrue(repository.hasCachedAlbums())
        repository.observeAlbums().test {
            val items = awaitItem()
            assertEquals(1, items.size)
            assertEquals("Cached", items[0].title)
            assertTrue(items[0].isFavorite)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test(expected = CancellationException::class)
    fun refreshAlbums_rethrowsCancellationException() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val store = InMemoryAlbumStore()
        val cancellingApi = object : AlbumApiService {
            override suspend fun getAlbums(): List<AlbumDto> = throw CancellationException("cancelled")
        }
        val repository = AlbumRepositoryImpl(cancellingApi, store.albumDao, store.favoriteDao, dispatcher)

        repository.refreshAlbums()
    }

    @Test
    fun toggleFavorite_updatesObservedAlbumReactively() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val store = InMemoryAlbumStore(initialAlbums = listOf(sampleEntity(id = 5, title = "Track")))
        val fakeApi = object : AlbumApiService {
            override suspend fun getAlbums(): List<AlbumDto> = emptyList()
        }
        val repository = AlbumRepositoryImpl(fakeApi, store.albumDao, store.favoriteDao, dispatcher)

        repository.observeAlbumById(5).test {
            assertFalse(requireNotNull(awaitItem()).isFavorite)

            repository.toggleFavorite(5)
            assertTrue(requireNotNull(awaitItem()).isFavorite)

            repository.toggleFavorite(5)
            assertFalse(requireNotNull(awaitItem()).isFavorite)

            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun sampleDto(id: Int, title: String) = AlbumDto(
        id = id,
        albumId = 1,
        title = title,
        url = "https://example.com/$id.png",
        thumbnailUrl = "https://example.com/thumb/$id.png",
    )

    private fun sampleEntity(id: Int, title: String) = AlbumEntity(
        id = id,
        albumId = 1,
        title = title,
        url = "https://example.com/$id.png",
        thumbnailUrl = "https://example.com/thumb/$id.png",
    )

    private class InMemoryAlbumStore(
        initialAlbums: List<AlbumEntity> = emptyList(),
        initialFavorites: Set<Int> = emptySet(),
    ) {
        private val albums = MutableStateFlow(initialAlbums)
        private val favorites = MutableStateFlow(initialFavorites)

        private val joined: Flow<List<AlbumWithFavorite>> = combine(albums, favorites) { list, favs ->
            list.sortedBy { it.id }.map { entity ->
                AlbumWithFavorite(
                    id = entity.id,
                    albumId = entity.albumId,
                    title = entity.title,
                    url = entity.url,
                    thumbnailUrl = entity.thumbnailUrl,
                    isFavorite = entity.id in favs,
                )
            }
        }

        val albumDao: AlbumDao = object : AlbumDao {
            override fun observeAlbumsWithFavorites(): Flow<List<AlbumWithFavorite>> = joined
            override fun observeAlbumWithFavorite(id: Int): Flow<AlbumWithFavorite?> =
                joined.map { list -> list.firstOrNull { it.id == id } }

            override suspend fun count(): Int = albums.value.size
            override suspend fun upsertAll(albums: List<AlbumEntity>) {
                val map = this@InMemoryAlbumStore.albums.value.associateBy { it.id }.toMutableMap()
                albums.forEach { map[it.id] = it }
                this@InMemoryAlbumStore.albums.value = map.values.toList()
            }

            override suspend fun deleteAll() {
                albums.value = emptyList()
            }
        }

        val favoriteDao: FavoriteDao = object : FavoriteDao {
            override suspend fun isFavorite(id: Int): Boolean = id in favorites.value
            override suspend fun insert(favorite: FavoriteEntity) {
                favorites.value = favorites.value + favorite.id
            }

            override suspend fun deleteById(id: Int) {
                favorites.value = favorites.value - id
            }
        }
    }
}
