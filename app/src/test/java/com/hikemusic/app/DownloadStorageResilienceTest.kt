package com.hikemusic.app

import com.hikemusic.app.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DownloadStorageResilienceTest {

    @Test
    fun testSafeFilenameSanitization() {
        val trackId = "aBc-123_xYz!@#$"
        val sanitized = trackId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        assertEquals("aBc-123_xYz____", sanitized)
        assertEquals("aBc-123_xYz____.m4a", "$sanitized.m4a")
        assertEquals("aBc-123_xYz____.download", "$sanitized.download")
    }

    @Test
    fun testTrackPlaybackUriPrefersExistingLocalFile() {
        val tempDir = System.getProperty("java.io.tmpdir")
        val testFile = File(tempDir, "hike_test_track.m4a")
        testFile.writeText("dummy audio payload")

        val track = Track(
            id = "test_1",
            title = "Test Track",
            artist = "Test Artist",
            localFilePath = testFile.absolutePath,
            isDownloaded = true,
            streamUrl = "https://example.com/stream.opus"
        )

        assertTrue(track.playbackUri.startsWith("file:/"))
        assertTrue(track.playbackUri.endsWith("hike_test_track.m4a"))

        testFile.delete()
    }

    @Test
    fun testTrackPlaybackUriFallsBackToStreamUrlWhenLocalMissing() {
        val track = Track(
            id = "test_2",
            title = "Test Track 2",
            artist = "Test Artist 2",
            localFilePath = "non_existent_path.m4a",
            isDownloaded = false,
            streamUrl = "https://example.com/stream_fresh.opus"
        )

        assertEquals("https://example.com/stream_fresh.opus", track.playbackUri)
    }
}
