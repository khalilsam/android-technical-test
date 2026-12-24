package fr.leboncoin.androidrecruitmenttestapp

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import fr.leboncoin.androidrecruitmenttestapp.ui.albums.AlbumsFilter
import fr.leboncoin.androidrecruitmenttestapp.ui.albums.AlbumsViewModel
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.usecase.ObserveAlbumsUseCase
import fr.leboncoin.domain.usecase.RefreshAlbumsUseCase
import fr.leboncoin.domain.usecase.ToggleFavoriteUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class AlbumsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun init_whenCacheEmpty_fetchesAndEmitsAlbums() = runTest {
        val repository = FakeAlbumRepository().apply {
            remoteAlbums = listOf(
                Album(1, 1, "First", "u1", "t1", isFavorite = false),
                Album(2, 1, "Second", "u2", "t2", isFavorite = true),
            )
        }
        val vm = createViewModel(repository)

        vm.uiState.test {
            val state = awaitItem()
            assertEquals(2, state.albums.size)
            assertEquals(2, state.totalCount)
            assertEquals(1, state.favoritesCount)
            assertNull(state.errorMessage)
            assertEquals(1, repository.refreshCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun init_whenCachePopulated_skipsRedundantNetworkFetch() = runTest {
        val cached = listOf(Album(1, 1, "Cached", "u1", "t1"))
        val repository = FakeAlbumRepository(initialAlbums = cached)
        val vm = createViewModel(repository)

        vm.uiState.test {
            val state = awaitItem()
            assertEquals(cached, state.albums)
            assertEquals(0, repository.refreshCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun init_whenEmptyAndNetworkFails_showsErrorAndRecoversOnRetry() = runTest {
        val repository = FakeAlbumRepository().apply {
            refreshError = IOException("no network")
        }
        val vm = createViewModel(repository)

        vm.uiState.test {
            val errorState = awaitItem()
            assertNotNull(errorState.errorMessage)
            assertTrue(errorState.albums.isEmpty())

            repository.refreshError = null
            repository.remoteAlbums = listOf(Album(1, 1, "Recovered", "u", "t"))
            vm.refresh()

            val recoveredState = awaitItem()
            assertEquals(1, recoveredState.albums.size)
            assertNull(recoveredState.errorMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun refresh_whenCachedAndNetworkFails_keepsDataAndEmitsSnackbar() = runTest {
        val repository = FakeAlbumRepository(
            initialAlbums = listOf(Album(1, 1, "Cached", "u", "t")),
        )
        val vm = createViewModel(repository)

        vm.uiState.test {
            val initial = awaitItem()
            assertEquals(1, initial.albums.size)

            repository.refreshError = IOException("timeout")
            vm.refresh()

            val failedRefresh = awaitItem()
            assertEquals(1, failedRefresh.albums.size)
            assertNull(failedRefresh.errorMessage)
            assertEquals(AlbumsViewModel.REFRESH_FAILED_MARKER, failedRefresh.snackbarMessage)

            vm.consumeSnackbar()
            assertNull(awaitItem().snackbarMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun filterAndToggleFavorite_updateDisplayedItemsAndCounts() = runTest {
        val album1 = Album(1, 1, "One", "u1", "t1", isFavorite = false)
        val album2 = Album(2, 1, "Two", "u2", "t2", isFavorite = false)
        val savedStateHandle = SavedStateHandle()
        val repository = FakeAlbumRepository(initialAlbums = listOf(album1, album2))
        val vm = createViewModel(repository, savedStateHandle)

        vm.uiState.test {
            assertEquals(2, awaitItem().albums.size)

            vm.toggleFavorite(album1)
            val afterFav = awaitItem()
            assertEquals(1, afterFav.favoritesCount)
            assertTrue(afterFav.albums.first { it.id == 1 }.isFavorite)

            vm.setFilter(AlbumsFilter.FAVORITES)
            val filtered = awaitItem()
            assertEquals(AlbumsFilter.FAVORITES, filtered.filter)
            assertEquals(listOf(1), filtered.albums.map { it.id })
            assertEquals(AlbumsFilter.FAVORITES, savedStateHandle[AlbumsViewModel.KEY_FILTER])

            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun createViewModel(
        repository: FakeAlbumRepository,
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ): AlbumsViewModel = AlbumsViewModel(
        savedStateHandle = savedStateHandle,
        observeAlbumsUseCase = ObserveAlbumsUseCase(repository),
        refreshAlbumsUseCase = RefreshAlbumsUseCase(repository),
        toggleFavoriteUseCase = ToggleFavoriteUseCase(repository),
    )
}
