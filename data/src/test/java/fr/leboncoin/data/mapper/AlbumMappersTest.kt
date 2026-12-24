package fr.leboncoin.data.mapper

import fr.leboncoin.data.local.model.AlbumWithFavorite
import fr.leboncoin.data.network.model.AlbumDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumMappersTest {

    @Test
    fun dtoToEntity_mapsAllFieldsAccurately() {
        val dto = AlbumDto(
            id = 42,
            albumId = 3,
            title = "Sample album title",
            url = "https://example.com/600.png",
            thumbnailUrl = "https://example.com/150.png",
        )

        val entity = dto.toEntity()

        assertEquals(42, entity.id)
        assertEquals(3, entity.albumId)
        assertEquals("Sample album title", entity.title)
        assertEquals("https://example.com/600.png", entity.url)
        assertEquals("https://example.com/150.png", entity.thumbnailUrl)
    }

    @Test
    fun albumWithFavoriteToDomain_preservesFavoriteState() {
        val projection = AlbumWithFavorite(
            id = 7,
            albumId = 1,
            title = "Favorite item",
            url = "https://example.com/600.png",
            thumbnailUrl = "https://example.com/150.png",
            isFavorite = true,
        )

        val domain = projection.toDomain()

        assertEquals(7, domain.id)
        assertEquals(1, domain.albumId)
        assertEquals("Favorite item", domain.title)
        assertEquals("https://example.com/600.png", domain.url)
        assertEquals("https://example.com/150.png", domain.thumbnailUrl)
        assertTrue(domain.isFavorite)
    }
}
