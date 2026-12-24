package fr.leboncoin.androidrecruitmenttestapp.di

import fr.leboncoin.androidrecruitmenttestapp.ui.albums.AlbumsViewModel
import fr.leboncoin.androidrecruitmenttestapp.ui.detail.AlbumDetailViewModel
import fr.leboncoin.androidrecruitmenttestapp.utils.AnalyticsHelper
import fr.leboncoin.domain.usecase.ObserveAlbumByIdUseCase
import fr.leboncoin.domain.usecase.ObserveAlbumsUseCase
import fr.leboncoin.domain.usecase.RefreshAlbumsUseCase
import fr.leboncoin.domain.usecase.ToggleFavoriteUseCase
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    single { AnalyticsHelper(androidContext()) }

    factoryOf(::ObserveAlbumsUseCase)
    factoryOf(::ObserveAlbumByIdUseCase)
    factoryOf(::RefreshAlbumsUseCase)
    factoryOf(::ToggleFavoriteUseCase)

    viewModelOf(::AlbumsViewModel)
    viewModel { (itemId: Int) ->
        AlbumDetailViewModel(
            itemId = itemId,
            observeAlbumByIdUseCase = get(),
            toggleFavoriteUseCase = get(),
        )
    }
}
