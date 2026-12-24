package fr.leboncoin.domain.usecase

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RefreshAlbumsUseCaseTest {

    @Test
    fun invoke_whenCachedAndNotForced_skipsRefresh() = runTest {
        val fakeRepo = CountingRepository(cached = true)
        val useCase = RefreshAlbumsUseCase(fakeRepo)

        val result = useCase(force = false)

        assertTrue(result.isSuccess)
        assertEquals(0, fakeRepo.refreshCalls)
    }

    @Test
    fun invoke_whenNotCached_refreshesFromRemote() = runTest {
        val fakeRepo = CountingRepository(cached = false)
        val useCase = RefreshAlbumsUseCase(fakeRepo)

        val result = useCase(force = false)

        assertTrue(result.isSuccess)
        assertEquals(1, fakeRepo.refreshCalls)
    }

    @Test
    fun invoke_whenCachedAndForced_refreshesFromRemote() = runTest {
        val fakeRepo = CountingRepository(cached = true)
        val useCase = RefreshAlbumsUseCase(fakeRepo)

        val result = useCase(force = true)

        assertTrue(result.isSuccess)
        assertEquals(1, fakeRepo.refreshCalls)
    }

    @Test
    fun invoke_whenRepositoryFails_returnsFailure() = runTest {
        val failure = IllegalStateException("network down")
        val fakeRepo = CountingRepository(cached = false, refreshResult = Result.failure(failure))
        val useCase = RefreshAlbumsUseCase(fakeRepo)

        val result = useCase(force = false)

        assertTrue(result.isFailure)
        assertEquals(failure, result.exceptionOrNull())
    }

    private class CountingRepository(
        private val cached: Boolean,
        private val refreshResult: Result<Unit> = Result.success(Unit),
    ) : AlbumRepository {
        var refreshCalls = 0
            private set

        override fun observeAlbums(): Flow<List<Album>> = emptyFlow()
        override fun observeAlbumById(id: Int): Flow<Album?> = emptyFlow()
        override suspend fun refreshAlbums(): Result<Unit> {
            refreshCalls++
            return refreshResult
        }

        override suspend fun toggleFavorite(id: Int) = Unit
        override suspend fun hasCachedAlbums(): Boolean = cached
    }
}
