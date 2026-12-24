package fr.leboncoin.androidrecruitmenttestapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import fr.leboncoin.androidrecruitmenttestapp.ui.albums.AlbumsRouteScreen
import fr.leboncoin.androidrecruitmenttestapp.ui.detail.AlbumDetailRouteScreen
import fr.leboncoin.androidrecruitmenttestapp.utils.AnalyticsHelper

@Composable
fun AppNavHost(
    analyticsHelper: AnalyticsHelper,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = AlbumsRoute,
        modifier = modifier,
    ) {
        composable<AlbumsRoute> {
            LaunchedEffect(Unit) {
                analyticsHelper.trackScreenView("Albums")
            }
            AlbumsRouteScreen(
                onAlbumClick = { album ->
                    analyticsHelper.trackSelection(album.id)
                    navController.navigate(AlbumDetailRoute(itemId = album.id))
                },
                onFavoriteToggled = { album ->
                    analyticsHelper.trackFavoriteToggle(album.id, !album.isFavorite)
                },
            )
        }

        composable<AlbumDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<AlbumDetailRoute>()
            LaunchedEffect(route.itemId) {
                analyticsHelper.trackScreenView("Details")
            }
            AlbumDetailRouteScreen(
                itemId = route.itemId,
                onNavigateBack = { navController.popBackStack() },
                onFavoriteToggled = { album ->
                    analyticsHelper.trackFavoriteToggle(album.id, !album.isFavorite)
                },
            )
        }
    }
}
