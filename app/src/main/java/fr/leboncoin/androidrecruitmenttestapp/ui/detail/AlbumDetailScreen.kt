package fr.leboncoin.androidrecruitmenttestapp.ui.detail

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.adevinta.spark.ExperimentalSparkApi
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.card.Card
import com.adevinta.spark.components.progress.Spinner
import com.adevinta.spark.components.scaffold.Scaffold
import fr.leboncoin.androidrecruitmenttestapp.R
import fr.leboncoin.domain.model.Album
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AlbumDetailRouteScreen(
    itemId: Int,
    onNavigateBack: () -> Unit,
    onFavoriteToggled: (Album) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AlbumDetailViewModel = koinViewModel(parameters = { parametersOf(itemId) }),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AlbumDetailScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onFavoriteClick = { album ->
            onFavoriteToggled(album)
            viewModel.toggleFavorite()
        },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(
    uiState: AlbumDetailUiState,
    onNavigateBack: () -> Unit,
    onFavoriteClick: (Album) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentAlbum = (uiState as? AlbumDetailUiState.Success)?.album
    val heartTint by animateColorAsState(
        targetValue = if (currentAlbum?.isFavorite == true) {
            SparkTheme.colors.error
        } else {
            SparkTheme.colors.onSurface
        },
        label = "detail_favorite_tint",
    )

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.detail_screen_title),
                        style = SparkTheme.typography.headline2,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                actions = {
                    if (currentAlbum != null) {
                        IconButton(onClick = { onFavoriteClick(currentAlbum) }) {
                            Icon(
                                painter = painterResource(
                                    id = if (currentAlbum.isFavorite) {
                                        R.drawable.ic_favorite_filled
                                    } else {
                                        R.drawable.ic_favorite_border
                                    },
                                ),
                                contentDescription = stringResource(
                                    id = if (currentAlbum.isFavorite) {
                                        R.string.remove_from_favorites
                                    } else {
                                        R.string.add_to_favorites
                                    },
                                ),
                                tint = heartTint,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SparkTheme.colors.surface,
                    titleContentColor = SparkTheme.colors.onSurface,
                    navigationIconContentColor = SparkTheme.colors.onSurface,
                ),
            )
        },
    ) { contentPadding ->
        when (uiState) {
            AlbumDetailUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Spinner()
                }
            }

            AlbumDetailUiState.NotFound -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.detail_not_found),
                        style = SparkTheme.typography.body1,
                        color = SparkTheme.colors.onSurface,
                    )
                }
            }

            is AlbumDetailUiState.Success -> {
                AlbumDetailContent(
                    album = uiState.album,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                )
            }
        }
    }
}

@Composable
private fun AlbumDetailContent(
    album: Album,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AsyncImage(
            model = album.url,
            placeholder = painterResource(id = R.drawable.ic_image_placeholder),
            error = painterResource(id = R.drawable.ic_image_placeholder),
            contentDescription = stringResource(R.string.album_cover_description, album.title),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Crop,
        )

        Text(
            text = album.title,
            style = SparkTheme.typography.headline1,
            color = SparkTheme.colors.onSurface,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetadataCard(
                label = stringResource(R.string.detail_album_label),
                value = "#${album.albumId}",
                modifier = Modifier.weight(1f),
            )
            MetadataCard(
                label = stringResource(R.string.detail_track_label),
                value = "#${album.id}",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalSparkApi::class)
@Composable
private fun MetadataCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = SparkTheme.typography.caption,
                color = SparkTheme.colors.onSurface.copy(alpha = 0.7f),
            )
            Text(
                text = value,
                style = SparkTheme.typography.headline2,
                color = SparkTheme.colors.onSurface,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AlbumDetailScreenPreview() {
    SparkTheme {
        AlbumDetailScreen(
            uiState = AlbumDetailUiState.Success(
                album = Album(
                    id = 42,
                    albumId = 1,
                    title = "accusamus beatae ad facilis cum similique qui sunt",
                    url = "https://placehold.co/600x600/92c952/white/png",
                    thumbnailUrl = "https://placehold.co/150x150/92c952/white/png",
                    isFavorite = true,
                ),
            ),
            onNavigateBack = {},
            onFavoriteClick = {},
        )
    }
}
