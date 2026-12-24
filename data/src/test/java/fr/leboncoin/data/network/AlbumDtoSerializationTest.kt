package fr.leboncoin.data.network

import fr.leboncoin.data.network.model.AlbumDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumDtoSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Test
    fun decodeAlbums_parsesValidPayloadAndIgnoresUnknownKeys() {
        val payload = """
            [
              {
                "albumId": 1,
                "id": 1,
                "title": "accusamus beatae ad facilis cum similique qui sunt",
                "url": "https://placehold.co/600x600/92c952/white/png",
                "thumbnailUrl": "https://placehold.co/150x150/92c952/white/png",
                "extraField": "ignored"
              }
            ]
        """.trimIndent()

        val result = json.decodeFromString<List<AlbumDto>>(payload)

        assertEquals(1, result.size)
        assertEquals(1, result[0].id)
        assertEquals(1, result[0].albumId)
        assertEquals("accusamus beatae ad facilis cum similique qui sunt", result[0].title)
    }
}
