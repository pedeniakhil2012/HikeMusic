package com.hikemusic.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hikemusic.app.data.local.entities.FavoriteEntity
import com.hikemusic.app.data.local.entities.TrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entry: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE trackId = :trackId")
    suspend fun removeFavorite(trackId: String)

    @Query("SELECT COUNT(*) > 0 FROM favorites WHERE trackId = :trackId")
    fun isFavoriteFlow(trackId: String): Flow<Boolean>

    @Query("SELECT COUNT(*) > 0 FROM favorites WHERE trackId = :trackId")
    suspend fun isFavoriteSync(trackId: String): Boolean

    @Query("SELECT trackId FROM favorites")
    fun getAllFavoriteIdsFlow(): Flow<List<String>>

    @Query("""
        SELECT t.* FROM tracks t
        INNER JOIN favorites f ON t.id = f.trackId
        ORDER BY f.addedAt DESC
    """)
    fun getFavoriteTracks(): Flow<List<TrackEntity>>

    @Query("""
        SELECT t.* FROM tracks t
        INNER JOIN favorites f ON t.id = f.trackId
        ORDER BY f.addedAt DESC
    """)
    suspend fun getFavoriteTracksSync(): List<TrackEntity>

    @Query("DELETE FROM favorites")
    suspend fun clearAllFavorites()
}
