package fr.leboncoin.androidrecruitmenttestapp.ui.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.buttons.ButtonFilled
import com.adevinta.spark.components.progress.Spinner
import com.adevinta.spark.components.scaffold.Scaffold
import fr.leboncoin.androidrecruitmenttestapp.R
import fr.leboncoin.domain.model.Album
import org.koin.androidx.compose.koinViewModel

@Composable
fun AlbumsRouteScreen(
    onAlbumClick: (Album) -> Unit,
    onFavoriteToggled: (Album) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AlbumsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AlbumsScreen(
        uiState = uiState,
        onAlbumClick = onAlbumClick,
        onFavoriteClick = { album ->
            onFavoriteToggled(album)
            viewModel.toggleFavorite(album)
        },
        onFilterSelected = viewModel::setFilter,
        onRefresh = viewModel::refresh,
        onSnackbarConsumed = viewModel::consumeSnackbar,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumsScreen(
    uiState: AlbumsUiState,
    onAlbumClick: (Album) -> Unit,
    onFavoriteClick: (Album) -> Unit,
    onFilterSelected: (AlbumsFilter) -> Unit,
    onRefresh: () -> Unit,
    onSnackbarConsumed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val offlineRefreshMessage = stringResource(R.string.error_refresh_offline)

    LaunchedEffect(uiState.snackbarMessage) {
        if (uiState.snackbarMessage != null) {
            snackbarHostState.showSnackbar(offlineRefreshMessage)
            onSnackbarConsumed()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.albums_screen_title),
                        style = SparkTheme.typography.headline2,
                    )
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = stringResource(R.string.refresh),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SparkTheme.colors.surface,
                    titleContentColor = SparkTheme.colors.onSurface,
                    actionIconContentColor = SparkTheme.colors.onSurface,
                ),
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            FilterRow(
                selectedFilter = uiState.filter,
                totalCount = uiState.totalCount,
                favoritesCount = uiState.favoritesCount,
                onFilterSelected = onFilterSelected,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    uiState.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Spinner()
                        }
                    }

                    uiState.errorMessage != null -> {
                        ErrorState(
                            onRetry = onRefresh,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    uiState.albums.isEmpty() -> {
                        EmptyState(
                            filter = uiState.filter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            items(
                                items = uiState.albums,
                                key = { album -> album.id },
                                contentType = { "album_item" },
                            ) { album ->
                                AlbumItem(
                                    album = album,
                                    onItemSelected = onAlbumClick,
                                    onFavoriteClick = onFavoriteClick,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(
    selectedFilter: AlbumsFilter,
    totalCount: Int,
    favoritesCount: Int,
    onFilterSelected: (AlbumsFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selectedFilter == AlbumsFilter.ALL,
            onClick = { onFilterSelected(AlbumsFilter.ALL) },
            label = {
                Text(text = "${stringResource(R.string.filter_all)} ($totalCount)")
            },
        )
        FilterChip(
            selected = selectedFilter == AlbumsFilter.FAVORITES,
            onClick = { onFilterSelected(AlbumsFilter.FAVORITES) },
            leadingIcon = {
                Icon(
                    painter = painterResource(
                        id = if (selectedFilter == AlbumsFilter.FAVORITES) {
                            R.drawable.ic_favorite_filled
                        } else {
                            R.drawable.ic_favorite_border
                        },
                    ),
                    contentDescription = null,
                )
            },
            label = {
                Text(text = "${stringResource(R.string.filter_favorites)} ($favoritesCount)")
            },
        )
    }
}

@Composable
private fun ErrorState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.error_loading_albums),
            style = SparkTheme.typography.body1,
            color = SparkTheme.colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        ButtonFilled(
            onClick = onRetry,
            text = stringResource(R.string.retry),
        )
    }
}

@Composable
private fun EmptyState(
    filter: AlbumsFilter,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(
                id = if (filter == AlbumsFilter.FAVORITES) {
                    R.string.empty_favorites_title
                } else {
                    R.string.empty_albums_title
                },
            ),
            style = SparkTheme.typography.headline2,
            color = SparkTheme.colors.onSurface,
            textAlign = TextAlign.Center,
        )
        if (filter == AlbumsFilter.FAVORITES) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.empty_favorites_subtitle),
                style = SparkTheme.typography.body2,
                color = SparkTheme.colors.onSurface.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AlbumsScreenPreview() {
    SparkTheme {
        AlbumsScreen(
            uiState = AlbumsUiState(
                albums = listOf(
                    Album(1, 1, "accusamus beatae ad facilis cum similique qui sunt", "", "", true),
                    Album(2, 1, "reprehenderit est deserunt velit ipsam", "", "", false),
                ),
                totalCount = 2,
                favoritesCount = 1,
            ),
            onAlbumClick = {},
            onFavoriteClick = {},
            onFilterSelected = {},
            onRefresh = {},
            onSnackbarConsumed = {},
        )
    }
}
