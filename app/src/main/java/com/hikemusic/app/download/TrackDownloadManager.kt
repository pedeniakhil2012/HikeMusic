package com.hikemusic.app.download

import android.content.Context
import android.os.Environment
import android.util.Log
import com.hikemusic.app.data.api.PipedApiClient
import com.hikemusic.app.data.local.HikeMusicDatabase
import com.hikemusic.app.data.local.entities.DownloadEntity
import com.hikemusic.app.data.local.entities.TrackEntity
import com.hikemusic.app.model.DownloadItem
import com.hikemusic.app.model.DownloadState
import com.hikemusic.app.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class TrackDownloadManager(
    private val context: Context,
    private val apiClient: PipedApiClient = PipedApiClient(),
    private val database: HikeMusicDatabase = HikeMusicDatabase.getDatabase(context)
) {

    companion object {
        private const val TAG = "TrackDownloadManager"

        @Volatile
        private var instance: TrackDownloadManager? = null

        fun getInstance(context: Context): TrackDownloadManager {
            return instance ?: synchronized(this) {
                instance ?: TrackDownloadManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val _downloadStates = MutableStateFlow<Map<String, DownloadItem>>(emptyMap())
    val downloadStates: StateFlow<Map<String, DownloadItem>> = _downloadStates.asStateFlow()

    init {
        loadExistingDownloads()
    }

    private fun loadExistingDownloads() {
        scope.launch {
            database.downloadDao().getAllDownloads().collect { list ->
                val map = list.associate { it.trackId to it.toDownloadItem() }
                _downloadStates.value = map
            }
        }
    }

    private fun getStorageDir(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
            ?: File(context.filesDir, "Music")
        val dir = File(base, "HikeDownloads")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun startDownload(track: Track) {
        val existing = _downloadStates.value[track.id]
        if (existing?.state == DownloadState.DOWNLOADING || existing?.state == DownloadState.COMPLETED) {
            return
        }

        val initialItem = DownloadItem(
            trackId = track.id,
            trackTitle = track.title,
            artist = track.artist,
            artworkUrl = track.artworkUrl,
            progress = 0.01f,
            state = DownloadState.DOWNLOADING
        )
        updateItemState(initialItem)

        val job = scope.launch {
            try {
                // 1. Resolve Audio Stream URL
                var streamUrl = track.streamUrl
                var formatBadge = track.audioFormat

                val expireMatch = Regex("[?&]expire=([0-9]+)").find(streamUrl.orEmpty())
                val expireTime = expireMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                val isExpired = expireTime > 0L && (System.currentTimeMillis() / 1000) > (expireTime - 300)

                if (streamUrl.isNullOrBlank() || !streamUrl.startsWith("http") || isExpired) {
                    val resolvedUrl = com.hikemusic.app.data.repository.AudioStreamRepository.getInstance().getPlayableAudioUrl(track.id)
                    if (!resolvedUrl.isNullOrBlank()) {
                        streamUrl = resolvedUrl
                        val isOpus = resolvedUrl.contains("opus", ignoreCase = true) || resolvedUrl.contains("audio%2Fwebm", ignoreCase = true)
                        formatBadge = if (isOpus) "OPUS 160k" else "AAC 130k"
                    } else {
                        failDownload(track.id, "Unable to resolve playable audio stream")
                        return@launch
                    }
                }

                // 2. Prepare Target File in Permanent Scoped Storage (HikeDownloads/)
                val isOpus = streamUrl.contains("opus", ignoreCase = true) || streamUrl.contains("webm", ignoreCase = true)
                val ext = if (isOpus) "webm" else "m4a"
                val safeId = track.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val targetFile = File(getStorageDir(), "$safeId.$ext")
                val downloadFile = File(getStorageDir(), "$safeId.download")

                val existingBytes = if (downloadFile.exists()) downloadFile.length() else 0L

                val requestBuilder = Request.Builder()
                    .url(streamUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8 Build/UQ1A.240205.004) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36")
                    .header("Accept", "*/*")
                    .header("Connection", "keep-alive")

                if (streamUrl.contains("googlevideo.com") || streamUrl.contains("youtube.com")) {
                    requestBuilder.header("Origin", "https://music.youtube.com")
                    requestBuilder.header("Referer", "https://music.youtube.com/")
                }

                if (existingBytes > 0) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }

                val request = requestBuilder.build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        failDownload(track.id, "HTTP Error: ${response.code}")
                        return@launch
                    }

                    val body = response.body ?: run {
                        failDownload(track.id, "Empty response body")
                        return@launch
                    }

                    val responseContentLength = body.contentLength()
                    val totalBytes = if (response.code == 206) {
                        existingBytes + responseContentLength
                    } else {
                        responseContentLength
                    }

                    var downloaded = existingBytes
                    val inputStream = body.byteStream()
                    val outputStream = FileOutputStream(downloadFile, existingBytes > 0 && response.code == 206)

                    val buffer = ByteArray(8192)
                    var read: Int
                    var lastUpdateTime = System.currentTimeMillis()

                    outputStream.use { out ->
                        while (inputStream.read(buffer).also { read = it } != -1) {
                            out.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastUpdateTime > 250 || downloaded == totalBytes) {
                                lastUpdateTime = now
                                val progress = if (totalBytes > 0) downloaded.toFloat() / totalBytes else 0.5f
                                updateItemState(
                                    initialItem.copy(
                                        progress = progress.coerceIn(0f, 1f),
                                        bytesDownloaded = downloaded,
                                        totalBytes = totalBytes,
                                        state = DownloadState.DOWNLOADING
                                    )
                                )
                            }
                        }
                    }

                    // 3. Atomic finalize: Safely handle existing file replace and cross-filesystem movements
                    if (targetFile.exists()) {
                        targetFile.delete()
                    }
                    val finalized = (downloadFile.exists() && downloadFile.renameTo(targetFile)) || try {
                        if (downloadFile.exists()) {
                            downloadFile.copyTo(targetFile, overwrite = true)
                            downloadFile.delete()
                            true
                        } else false
                    } catch (e: Exception) {
                        false
                    }

                    if (finalized && targetFile.exists() && targetFile.length() > 0) {
                        val completedItem = initialItem.copy(
                            progress = 1.0f,
                            state = DownloadState.COMPLETED,
                            bytesDownloaded = targetFile.length(),
                            totalBytes = targetFile.length(),
                            localFilePath = targetFile.absolutePath
                        )
                        updateItemState(completedItem)

                        // Strict verification: Insert into Room DB only after confirming file exists on disk
                        val downloadEntity = DownloadEntity.fromDownloadItem(completedItem)
                        database.downloadDao().insertDownload(downloadEntity)
                        val updatedTrack = track.copy(
                            localFilePath = targetFile.absolutePath,
                            isDownloaded = true,
                            audioFormat = "$formatBadge (Offline)"
                        )
                        database.trackDao().insertTrack(TrackEntity.fromTrack(updatedTrack))
                        Log.i(TAG, "Track saved to permanent scoped storage: ${targetFile.absolutePath}")

                        // Fetch and cache synchronized lyrics for offline playback
                        try {
                            com.hikemusic.app.data.lyrics.LyricsRepository.getInstance(context).downloadAndCacheLyrics(track)
                        } catch (t: Throwable) {
                            Log.w(TAG, "Offline lyrics caching failed: ${t.message}")
                        }
                    } else {
                        downloadFile.delete()
                        failDownload(track.id, "Failed to finalize downloaded file in permanent storage.")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Download failed for ${track.id}", e)
                failDownload(track.id, e.message ?: "Download interrupted")
            } finally {
                activeJobs.remove(track.id)
            }
        }

        activeJobs[track.id] = job
    }

    private fun updateItemState(item: DownloadItem) {
        _downloadStates.update { current ->
            current + (item.trackId to item)
        }
    }

    private suspend fun failDownload(trackId: String, error: String) {
        val existing = _downloadStates.value[trackId] ?: return
        val failed = existing.copy(state = DownloadState.FAILED, error = error)
        updateItemState(failed)
        database.downloadDao().insertOrUpdate(DownloadEntity.fromDownloadItem(failed))
    }

    fun cancelDownload(trackId: String) {
        activeJobs[trackId]?.cancel()
        activeJobs.remove(trackId)
        val existing = _downloadStates.value[trackId]
        if (existing != null && existing.state != DownloadState.COMPLETED) {
            val idle = existing.copy(state = DownloadState.IDLE, progress = 0f)
            updateItemState(idle)
            scope.launch {
                database.downloadDao().deleteDownload(trackId)
            }
        }
    }

    fun deleteDownload(trackId: String) {
        cancelDownload(trackId)
        scope.launch {
            val item = _downloadStates.value[trackId]
            item?.localFilePath?.let { path ->
                val file = File(path)
                if (file.exists()) file.delete()
            }
            val safeBase = trackId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            listOf("$safeBase.m4a", "$safeBase.opus", "$safeBase.download", "$safeBase.part", "$safeBase.opus.part").forEach { fname ->
                val f = File(getStorageDir(), fname)
                if (f.exists()) f.delete()
            }
            database.downloadDao().deleteDownload(trackId)
            database.trackDao().updateDownloadStatus(trackId, false, null)
            _downloadStates.update { it - trackId }
        }
    }

    fun getTotalOfflineBytes(): Long {
        val dir = getStorageDir()
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
    }

    fun clearAllOfflineStorage() {
        scope.launch {
            val dir = getStorageDir()
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
            database.downloadDao().clearAll()
            database.trackDao().deleteAllDownloadedTracks()
            _downloadStates.value = emptyMap()
        }
    }
}
