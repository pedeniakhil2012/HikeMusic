package com.hikemusic.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.hikemusic.app.data.local.dao.DownloadDao
import com.hikemusic.app.data.local.dao.FavoriteDao
import com.hikemusic.app.data.local.dao.PlaybackStateDao
import com.hikemusic.app.data.local.dao.PlaylistDao
import com.hikemusic.app.data.local.dao.RecentlyPlayedDao
import com.hikemusic.app.data.local.dao.SearchHistoryDao
import com.hikemusic.app.data.local.dao.TrackDao
import com.hikemusic.app.data.local.entities.DownloadEntity
import com.hikemusic.app.data.local.entities.FavoriteEntity
import com.hikemusic.app.data.local.entities.PlaybackStateEntity
import com.hikemusic.app.data.local.entities.PlaylistEntity
import com.hikemusic.app.data.local.entities.RecentlyPlayedEntity
import com.hikemusic.app.data.local.entities.SearchHistoryEntity
import com.hikemusic.app.data.local.entities.TrackEntity

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        DownloadEntity::class,
        PlaybackStateEntity::class,
        SearchHistoryEntity::class,
        RecentlyPlayedEntity::class,
        FavoriteEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class HikeMusicDatabase : RoomDatabase() {

    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun downloadDao(): DownloadDao
    abstract fun playbackStateDao(): PlaybackStateDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun recentlyPlayedDao(): RecentlyPlayedDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        @Volatile
        private var INSTANCE: HikeMusicDatabase? = null

        fun getDatabase(context: Context): HikeMusicDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HikeMusicDatabase::class.java,
                    "hike_music_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
