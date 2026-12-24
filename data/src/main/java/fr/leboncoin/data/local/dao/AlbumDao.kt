package fr.leboncoin.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import fr.leboncoin.data.local.entity.AlbumEntity
import fr.leboncoin.data.local.model.AlbumWithFavorite
import kotlinx.coroutines.flow.Flow

@Dao
interface AlbumDao {

    @Query(
        """
        SELECT a.id, a.album_id, a.title, a.url, a.thumbnail_url,
               CASE WHEN f.id IS NOT NULL THEN 1 ELSE 0 END AS is_favorite
        FROM albums a
        LEFT JOIN favorites f ON a.id = f.id
        ORDER BY a.id ASC
        """
    )
    fun observeAlbumsWithFavorites(): Flow<List<AlbumWithFavorite>>

    @Query(
        """
        SELECT a.id, a.album_id, a.title, a.url, a.thumbnail_url,
               CASE WHEN f.id IS NOT NULL THEN 1 ELSE 0 END AS is_favorite
        FROM albums a
        LEFT JOIN favorites f ON a.id = f.id
        WHERE a.id = :id
        LIMIT 1
        """
    )
    fun observeAlbumWithFavorite(id: Int): Flow<AlbumWithFavorite?>

    @Query("SELECT COUNT(*) FROM albums")
    suspend fun count(): Int

    @Upsert
    suspend fun upsertAll(albums: List<AlbumEntity>)

    @Query("DELETE FROM albums")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(albums: List<AlbumEntity>) {
        deleteAll()
        upsertAll(albums)
    }
}
