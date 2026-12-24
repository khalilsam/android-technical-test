package fr.leboncoin.data.local.model

import androidx.room.ColumnInfo

data class AlbumWithFavorite(
    val id: Int,
    @ColumnInfo(name = "album_id") val albumId: Int,
    val title: String,
    val url: String,
    @ColumnInfo(name = "thumbnail_url") val thumbnailUrl: String,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean,
)
