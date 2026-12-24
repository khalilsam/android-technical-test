package fr.leboncoin.androidrecruitmenttestapp.ui.albums

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.adevinta.spark.ExperimentalSparkApi
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.card.Card
import com.adevinta.spark.components.chips.ChipTinted
import fr.leboncoin.androidrecruitmenttestapp.R
import fr.leboncoin.domain.model.Album

@OptIn(ExperimentalSparkApi::class)
@Composable
fun AlbumItem(
    album: Album,
    onItemSelected: (Album) -> Unit,
    onFavoriteClick: (Album) -> Unit,
    modifier: Modifier = Modifier,
) {
    val heartTint by animateColorAsState(
        targetValue = if (album.isFavorite) {
            SparkTheme.colors.error
        } else {
            SparkTheme.colors.onSurface.copy(alpha = 0.6f)
        },
        label = "favorite_tint",
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp),
        onClick = { onItemSelected(album) },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = album.thumbnailUrl,
                placeholder = painterResource(id = R.drawable.ic_image_placeholder),
                error = painterResource(id = R.drawable.ic_image_placeholder),
                contentDescription = stringResource(R.string.album_cover_description, album.title),
                modifier = Modifier
                    .size(120.dp)
                    .aspectRatio(1f),
                contentScale = ContentScale.Crop,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = album.title,
                        style = SparkTheme.typography.body2,
                        color = SparkTheme.colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 4.dp),
                    )

                    IconButton(
                        onClick = { onFavoriteClick(album) },
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (album.isFavorite) {
                                    R.drawable.ic_favorite_filled
                                } else {
                                    R.drawable.ic_favorite_border
                                },
                            ),
                            contentDescription = stringResource(
                                id = if (album.isFavorite) {
                                    R.string.remove_from_favorites
                                } else {
                                    R.string.add_to_favorites
                                },
                            ),
                            tint = heartTint,
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f, fill = false))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChipTinted(
                        text = stringResource(R.string.album_badge, album.albumId),
                    )
                    ChipTinted(
                        text = stringResource(R.string.track_badge, album.id),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AlbumItemPreview() {
    SparkTheme {
        AlbumItem(
            album = Album(
                id = 1,
                albumId = 1,
                title = "accusamus beatae ad facilis cum similique qui sunt",
                url = "https://placehold.co/600x600/92c952/white/png",
                thumbnailUrl = "https://placehold.co/150x150/92c952/white/png",
                isFavorite = true,
            ),
            onItemSelected = {},
            onFavoriteClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
