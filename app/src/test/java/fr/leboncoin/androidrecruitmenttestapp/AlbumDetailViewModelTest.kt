package fr.leboncoin.androidrecruitmenttestapp

import app.cash.turbine.test
import fr.leboncoin.androidrecruitmenttestapp.ui.detail.AlbumDetailUiState
import fr.leboncoin.androidrecruitmenttestapp.ui.detail.AlbumDetailViewModel
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.usecase.ObserveAlbumByIdUseCase
import fr.leboncoin.domain.usecase.ToggleFavoriteUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AlbumDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun emitsAlbumAndTogglesFavorite() = runTest {
        val repository = FakeAlbumRepository(
            initialAlbums = listOf(Album(42, 3, "Detail Track", "u", "t", isFavorite = false)),
        )
        val vm = AlbumDetailViewModel(
            itemId = 42,
            observeAlbumByIdUseCase = ObserveAlbumByIdUseCase(repository),
            toggleFavoriteUseCase = ToggleFavoriteUseCase(repository),
        )

        vm.uiState.test {
            val initial = awaitItem() as AlbumDetailUiState.Success
            assertEquals(42, initial.album.id)
            assertFalse(initial.album.isFavorite)

            vm.toggleFavorite()
            val updated = awaitItem() as AlbumDetailUiState.Success
            assertTrue(updated.album.isFavorite)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun emitsNotFound_whenAlbumMissing() = runTest {
        val repository = FakeAlbumRepository()
        val vm = AlbumDetailViewModel(
            itemId = 999,
            observeAlbumByIdUseCase = ObserveAlbumByIdUseCase(repository),
            toggleFavoriteUseCase = ToggleFavoriteUseCase(repository),
        )

        vm.uiState.test {
            assertEquals(AlbumDetailUiState.NotFound, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
