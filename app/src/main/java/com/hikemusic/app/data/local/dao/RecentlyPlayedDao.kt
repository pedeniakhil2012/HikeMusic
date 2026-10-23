package com.hikemusic.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hikemusic.app.data.local.entities.RecentlyPlayedEntity
import com.hikemusic.app.data.local.entities.TrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentlyPlayedDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordPlayed(entry: RecentlyPlayedEntity)

    @Query("""
        SELECT t.* FROM tracks t
        INNER JOIN recently_played r ON t.id = r.trackId
        ORDER BY r.playedAt DESC
        LIMIT :limit
    """)
    fun getRecentlyPlayedTracks(limit: Int = 20): Flow<List<TrackEntity>>

    @Query("""
        SELECT t.* FROM tracks t
        INNER JOIN recently_played r ON t.id = r.trackId
        ORDER BY r.playedAt DESC
        LIMIT :limit
    """)
    suspend fun getRecentlyPlayedTracksSync(limit: Int = 20): List<TrackEntity>

    @Query("DELETE FROM recently_played WHERE trackId = :trackId")
    suspend fun deleteRecentlyPlayed(trackId: String)

    @Query("DELETE FROM recently_played")
    suspend fun clearRecentlyPlayed()
}
