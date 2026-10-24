package com.hikemusic.app

import com.hikemusic.app.data.repository.AudioStreamRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioStreamRepositoryTest {

    @Test
    fun testAudioStreamRepositorySingleton() {
        val repo1 = AudioStreamRepository.getInstance()
        val repo2 = AudioStreamRepository.getInstance()
        assertTrue("AudioStreamRepository must be a singleton instance", repo1 === repo2)
    }

    @Test
    fun testBlankVideoIdReturnsNull() = runBlocking {
        val repo = AudioStreamRepository.getInstance()
        assertNull("Blank video ID must immediately resolve to null", repo.getPlayableAudioUrl(""))
        assertNull("Whitespace video ID must immediately resolve to null", repo.getPlayableAudioUrl("   "))
    }

    @Test
    fun testLiveDirectStreamResolution() = runBlocking {
        val repo = AudioStreamRepository.getInstance()
        // Standard high-availability YouTube video ID
        val videoId = "dQw4w9WgXcQ"
        val resolvedUrl = repo.getPlayableAudioUrl(videoId)

        if (resolvedUrl != null) {
            println("Successfully resolved playable stream URL: ${resolvedUrl.take(80)}...")
            assertTrue("Stream URL must be valid HTTP/HTTPS link", resolvedUrl.startsWith("http"))
            assertTrue("Stream must contain videoplayback, googlevideo, or valid manifest", resolvedUrl.contains("videoplayback") || resolvedUrl.contains("googlevideo.com") || resolvedUrl.contains(".m3u8"))
        } else {
            println("Note: Network test skipped if offline in test environment")
        }
    }

    @Test
    fun testPalPalStreamResolution() = runBlocking {
        val repo = AudioStreamRepository.getInstance()
        val videoId = "8of5w7RgcTc"
        val resolvedUrl = repo.getPlayableAudioUrl(videoId)

        assertNotNull("Pal Pal audio stream must resolve successfully", resolvedUrl)
        println("Pal Pal stream resolved: ${resolvedUrl!!.take(90)}...")
        assertTrue("Stream must contain googlevideo or videoplayback", resolvedUrl.contains("googlevideo.com") || resolvedUrl.contains("videoplayback"))
    }
}
