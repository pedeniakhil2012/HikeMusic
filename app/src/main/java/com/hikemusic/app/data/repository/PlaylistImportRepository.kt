package com.hikemusic.app.data.repository

import android.content.Context
import com.google.gson.Gson
import com.hikemusic.app.data.api.PipedApiClient
import com.hikemusic.app.data.local.HikeMusicDatabase
import com.hikemusic.app.data.local.dao.PlaylistDao
import com.hikemusic.app.data.local.dao.TrackDao
import com.hikemusic.app.data.local.entities.PlaylistEntity
import com.hikemusic.app.data.local.entities.TrackEntity
import com.hikemusic.app.model.Playlist
import com.hikemusic.app.util.PlaylistParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Universal YouTube & YouTube Music Playlist Importer.
 * Resolves full URLs, shortlinks, tracking links, and raw IDs,
 * fetches track items in resilient batches, and persists them into Room DB.
 */
class PlaylistImportRepository(
    private val pipedClient: PipedApiClient,
    private val playlistDao: PlaylistDao,
    private val trackDao: TrackDao,
    private val gson: Gson = Gson()
) {

    suspend fun importFromUrl(url: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val playlist = importPlaylist(url).getOrThrow()
            playlist.title
        }
    }

    suspend fun importPlaylist(url: String): Result<Playlist> = withContext(Dispatchers.IO) {
        runCatching {
            val playlistId = PlaylistParser.parsePlaylistId(url)
                ?: throw IllegalArgumentException("Invalid YouTube playlist URL or ID.")

            val remotePlaylist = pipedClient.getPlaylist(playlistId)
                ?: throw IllegalStateException("Could not fetch playlist from backend. Please verify your connection.")

            if (remotePlaylist.tracks.isEmpty()) {
                throw IllegalStateException("Playlist contains 0 tracks or is private.")
            }

            // 1. Save Playlist metadata entity
            val playlistEntity = PlaylistEntity(
                id = if (remotePlaylist.id.startsWith("yt_")) remotePlaylist.id else "yt_${remotePlaylist.id}",
                title = remotePlaylist.title.ifBlank { "Imported YouTube Playlist" },
                description = remotePlaylist.description.ifBlank { "Imported from YouTube Music" },
                coverUrl = remotePlaylist.coverUrl,
                trackCount = remotePlaylist.tracks.size,
                tracksJson = gson.toJson(remotePlaylist.tracks)
            )
            playlistDao.insertPlaylist(playlistEntity)

            // 2. Batch insert track items into tracks table
            val trackEntities = remotePlaylist.tracks.map { track ->
                TrackEntity.fromTrack(track)
            }
            trackDao.insertTracks(trackEntities)

            // Return saved playlist object
            remotePlaylist.copy(id = playlistEntity.id)
        }
    }

    companion object {
        @Volatile
        private var instance: PlaylistImportRepository? = null

        fun getInstance(context: Context): PlaylistImportRepository {
            return instance ?: synchronized(this) {
                val db = HikeMusicDatabase.getDatabase(context.applicationContext)
                instance ?: PlaylistImportRepository(
                    pipedClient = PipedApiClient(),
                    playlistDao = db.playlistDao(),
                    trackDao = db.trackDao()
                ).also { instance = it }
            }
        }
    }
}
