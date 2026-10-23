package com.hikemusic.app

import com.hikemusic.app.util.PlaylistParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistParserTest {

    @Test
    fun testMusicYouTubeUrlExtraction() {
        val url = "https://music.youtube.com/playlist?list=PLrAl5QvDxTfDqE_d0pS1wB_aP0r1F"
        val id = PlaylistParser.extractPlaylistId(url)
        assertEquals("PLrAl5QvDxTfDqE_d0pS1wB_aP0r1F", id)
        assertTrue(PlaylistParser.isValidPlaylistIdentifier(url))
    }

    @Test
    fun testStandardYouTubeUrlExtraction() {
        val url = "https://www.youtube.com/playlist?list=PLDIoUOhQQPlXr63I_vwF9GD8sAKh77dWU"
        val id = PlaylistParser.extractPlaylistId(url)
        assertEquals("PLDIoUOhQQPlXr63I_vwF9GD8sAKh77dWU", id)
    }

    @Test
    fun testWatchUrlWithListParam() {
        val url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=RDCLAK5uy_kmPRjFGNNxGzNPpgGRAbPo282IlLWi8w&index=2"
        val id = PlaylistParser.extractPlaylistId(url)
        assertEquals("RDCLAK5uy_kmPRjFGNNxGzNPpgGRAbPo282IlLWi8w", id)
    }

    @Test
    fun testShortUrlWithListParam() {
        val url = "https://youtu.be/dQw4w9WgXcQ?list=PLofht4PTcKYnaH8w5gkDC26ASmaSf1best"
        val id = PlaylistParser.extractPlaylistId(url)
        assertEquals("PLofht4PTcKYnaH8w5gkDC26ASmaSf1best", id)
    }

    @Test
    fun testRawPlaylistId() {
        val rawId = "PLyU7v80HvxU7C-R1fQc_9pS8w4qjN6v0V"
        val id = PlaylistParser.extractPlaylistId(rawId)
        assertEquals(rawId, id)
        assertTrue(PlaylistParser.isValidPlaylistIdentifier(rawId))
    }

    @Test
    fun testInvalidOrBlankInputs() {
        assertNull(PlaylistParser.extractPlaylistId(""))
        assertNull(PlaylistParser.extractPlaylistId("   "))
        assertNull(PlaylistParser.extractPlaylistId("https://google.com"))
        assertFalse(PlaylistParser.isValidPlaylistIdentifier("invalid url without list"))
    }
}
