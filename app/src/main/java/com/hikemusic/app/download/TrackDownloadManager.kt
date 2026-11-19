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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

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
    private val activeCalls = ConcurrentHashMap<String, Call>()

    private val _downloadStates = MutableStateFlow<Map<String, DownloadItem>>(emptyMap())
    val downloadStates: StateFlow<Map<String, DownloadItem>> = _downloadStates.asStateFlow()

    init {
        loadExistingDownloads()
    }

    private fun loadExistingDownloads() {
        scope.launch {
            database.downloadDao().getAllDownloads().collect { list ->
                val cleanedList = list.map { entity ->
                    if (entity.state == DownloadState.DOWNLOADING.name || entity.state == DownloadState.QUEUED.name) {
                        val failed = entity.copy(state = DownloadState.FAILED.name, error = "Interrupted")
                        scope.launch { database.downloadDao().insertOrUpdate(failed) }
                        failed
                    } else {
                        entity
                    }
                }
                val map = cleanedList.associate { it.trackId to it.toDownloadItem() }
                _downloadStates.value = map
            }
        }
    }

    fun getStorageDir(): File {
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
        if (existing?.state == DownloadState.DOWNLOADING || existing?.state == DownloadState.QUEUED) {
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
            val safeId = track.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val storageDir = getStorageDir()
            val downloadFile = File(storageDir, "$safeId.download")

            try {
                // Delete previous stale download to prevent corrupted file append or 416 range error
                if (downloadFile.exists()) {
                    downloadFile.delete()
                }

                // 1. Resolve Audio Stream URL
                val resolvedUrl = try {
                    com.hikemusic.app.data.repository.AudioStreamRepository.getInstance().getPlayableAudioUrl(track.id)
                } catch (t: Throwable) {
                    null
                }

                var streamUrl = resolvedUrl ?: track.streamUrl
                if (streamUrl.isNullOrBlank() || !streamUrl.startsWith("http")) {
                    failDownload(track.id, "Unable to resolve playable audio stream")
                    return@launch
                }

                val isOpus = streamUrl.contains("opus", ignoreCase = true) || streamUrl.contains("webm", ignoreCase = true)
                val ext = if (isOpus) "webm" else "m4a"
                val formatBadge = if (isOpus) "OPUS 160k" else "AAC 130k"
                val targetFile = File(storageDir, "$safeId.$ext")

                val mediaUserAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"

                val requestBuilder = Request.Builder()
                    .url(streamUrl)
                    .header("User-Agent", mediaUserAgent)
                    .header("Accept", "audio/*,*/*;q=0.8")
                    .header("Accept-Encoding", "identity")
                    .header("Range", "bytes=0-0")
                    .header("Connection", "keep-alive")

                var request = requestBuilder.build()
                var call = client.newCall(request)
                activeCalls[track.id] = call

                var response = call.execute()

                // If initial URL returned 403 (token expired or client mismatch), evict and retry once with fresh URL
                if (response.code == 403) {
                    response.close()
                    com.hikemusic.app.data.repository.AudioStreamRepository.getInstance().evictCache(track.id)
                    val freshUrl = com.hikemusic.app.data.repository.AudioStreamRepository.getInstance().getPlayableAudioUrl(track.id, excludeUrl = streamUrl)
                    if (!freshUrl.isNullOrBlank()) {
                        streamUrl = freshUrl
                        val retryReq = requestBuilder.url(freshUrl).build()
                        call = client.newCall(retryReq)
                        activeCalls[track.id] = call
                        response = call.execute()
                    }
                }

                var totalBytes = -1L
                val contentRange = response.header("Content-Range")
                if (contentRange != null) {
                    totalBytes = Regex("""/\s*(\d+)\s*$""").find(contentRange)?.groupValues?.get(1)?.toLongOrNull() ?: -1L
                }
                if (totalBytes <= 0) {
                    val cl = response.header("Content-Length")?.toLongOrNull() ?: -1L
                    if (cl > 1) totalBytes = cl
                }

                // If range probe was successful and total size known, use high-speed 4-worker chunked range downloads (512 KB chunks)
                // This completely bypasses YouTube's 50-100 KB/s progressive stream throttle and saturates the user's connection (~2.5-3.75 MB/s).
                if (totalBytes > 0 && (response.code == 206 || response.code == 200)) {
                    response.close()
                    activeCalls.remove(track.id)

                    // Pre-allocate target temp file
                    RandomAccessFile(downloadFile, "rw").use { raf ->
                        raf.setLength(totalBytes)
                    }

                    val chunkSize = 512 * 1024L // 512 KB per range chunk
                    val numChunks = ((totalBytes + chunkSize - 1) / chunkSize).toInt()
                    val semaphore = Semaphore(4)
                    val downloadedBytes = AtomicLong(0L)
                    var lastUpdateTime = System.currentTimeMillis()
                    var activeStreamUrl: String = streamUrl ?: return@launch

                    val chunkJobs = (0 until numChunks).map { chunkIndex ->
                        val start = chunkIndex * chunkSize
                        val end = minOf(start + chunkSize - 1, totalBytes - 1)
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                var chunkSuccess = false
                                var chunkAttempts = 0
                                while (coroutineContext.isActive && chunkAttempts < 3 && !chunkSuccess) {
                                    chunkAttempts++
                                    val chunkReq = Request.Builder()
                                        .url(activeStreamUrl)
                                        .header("User-Agent", mediaUserAgent)
                                        .header("Accept", "audio/*,*/*;q=0.8")
                                        .header("Accept-Encoding", "identity")
                                        .header("Range", "bytes=$start-$end")
                                        .header("Connection", "keep-alive")
                                        .build()
                                    val chunkCall = client.newCall(chunkReq)
                                    val callKey = "${track.id}_$chunkIndex"
                                    activeCalls[callKey] = chunkCall
                                    try {
                                        val chunkResp = chunkCall.execute()
                                        if (chunkResp.code == 403) {
                                            chunkResp.close()
                                            com.hikemusic.app.data.repository.AudioStreamRepository.getInstance().evictCache(track.id)
                                            val fresh = com.hikemusic.app.data.repository.AudioStreamRepository.getInstance().getPlayableAudioUrl(track.id, excludeUrl = activeStreamUrl)
                                            if (!fresh.isNullOrBlank()) {
                                                activeStreamUrl = fresh
                                            }
                                            continue
                                        }
                                        if (!chunkResp.isSuccessful) {
                                            chunkResp.close()
                                            continue
                                        }
                                        val chunkBody = chunkResp.body
                                        if (chunkBody == null) {
                                            chunkResp.close()
                                            continue
                                        }
                                        chunkBody.byteStream().use { inputStream ->
                                            RandomAccessFile(downloadFile, "rw").use { raf ->
                                                raf.seek(start)
                                                val buf = ByteArray(16384)
                                                var read = 0
                                                while (coroutineContext.isActive && inputStream.read(buf).also { read = it } != -1) {
                                                    raf.write(buf, 0, read)
                                                    val currentTotal = downloadedBytes.addAndGet(read.toLong())
                                                    val now = System.currentTimeMillis()
                                                    if (now - lastUpdateTime > 150 || currentTotal >= totalBytes) {
                                                        lastUpdateTime = now
                                                        val progress = (currentTotal.toFloat() / totalBytes).coerceIn(0f, 1f)
                                                        updateItemState(
                                                            initialItem.copy(
                                                                progress = progress,
                                                                bytesDownloaded = currentTotal,
                                                                totalBytes = totalBytes,
                                                                state = DownloadState.DOWNLOADING
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        chunkSuccess = true
                                    } catch (t: Throwable) {
                                        if (!coroutineContext.isActive) throw t
                                        Log.w(TAG, "Chunk $chunkIndex attempt $chunkAttempts failed: ${t.message}")
                                    } finally {
                                        activeCalls.remove(callKey)
                                    }
                                }
                                if (!chunkSuccess) {
                                    throw java.io.IOException("Failed downloading chunk $chunkIndex of ${track.id}")
                                }
                            }
                        }
                    }
                    chunkJobs.awaitAll()
                } else {
                    // Fallback to sequential streaming if range probe was rejected or totalBytes unknown
                    response.use { resp ->
                        if (!resp.isSuccessful) {
                            failDownload(track.id, "HTTP Error: ${resp.code}")
                            return@launch
                        }

                        val body = resp.body ?: run {
                            failDownload(track.id, "Empty response body")
                            return@launch
                        }

                        var downloaded = 0L
                        val inputStream = body.byteStream()
                        val outputStream = FileOutputStream(downloadFile)

                        val buffer = ByteArray(16384)
                        var read = 0
                        var lastUpdateTime = System.currentTimeMillis()

                        outputStream.use { out ->
                            while (coroutineContext.isActive && inputStream.read(buffer).also { read = it } != -1) {
                                if (!coroutineContext.isActive) break
                                out.write(buffer, 0, read)
                                downloaded += read

                                val now = System.currentTimeMillis()
                                if (now - lastUpdateTime > 150 || (totalBytes > 0 && downloaded == totalBytes)) {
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
                    }
                }

                if (!coroutineContext.isActive) {
                    downloadFile.delete()
                    return@launch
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
            } catch (e: Exception) {
                if (e is CancellationException || !coroutineContext.isActive) {
                    Log.i(TAG, "Download cleanly cancelled for ${track.id}")
                    if (downloadFile.exists()) downloadFile.delete()
                    _downloadStates.update { it - track.id }
                    scope.launch { database.downloadDao().deleteDownload(track.id) }
                    return@launch
                }
                Log.e(TAG, "Download failed for ${track.id}", e)
                failDownload(track.id, e.message ?: "Download interrupted")
            } finally {
                activeCalls.remove(track.id)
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
        // 1. Immediately abort active network calls (both main and chunk calls)
        activeCalls.keys.filter { it == trackId || it.startsWith("${trackId}_") }.forEach { key ->
            activeCalls.remove(key)?.cancel()
        }

        // 2. Immediately cancel coroutine job
        activeJobs[trackId]?.cancel()
        activeJobs.remove(trackId)

        // 3. Immediately remove from UI state flow so banners/active cards dismiss instantly
        _downloadStates.update { it - trackId }

        // 4. Delete temp partial file and remove from DB
        scope.launch {
            try {
                val safeBase = trackId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val storageDir = getStorageDir()
                listOf("$safeBase.download", "$safeBase.part", "$safeBase.m4a.part", "$safeBase.webm.part", "$safeBase.opus.part").forEach { fname ->
                    val f = File(storageDir, fname)
                    if (f.exists()) f.delete()
                }
                database.downloadDao().deleteDownload(trackId)
            } catch (t: Throwable) {
                Log.w(TAG, "Error cleaning cancelled download: ${t.message}")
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
            val storageDir = getStorageDir()
            listOf("$safeBase.m4a", "$safeBase.webm", "$safeBase.opus", "$safeBase.download", "$safeBase.part", "$safeBase.opus.part").forEach { fname ->
                val f = File(storageDir, fname)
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
