package fr.leboncoin.androidrecruitmenttestapp.navigation

import kotlinx.serialization.Serializable

@Serializable
data object AlbumsRoute

@Serializable
data class AlbumDetailRoute(val itemId: Int)
