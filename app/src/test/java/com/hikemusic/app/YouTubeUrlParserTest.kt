package com.hikemusic.app

import com.hikemusic.app.util.YouTubeUrlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeUrlParserTest {

    @Test
    fun testYouTubeMusicPlaylistUrl() {
        val url = "https://music.youtube.com/playlist?list=PLrAl5QvDxTfDqE_d0pS1wB_aP0r1F"
        val id = YouTubeUrlParser.extractPlaylistId(url)
        assertEquals("PLrAl5QvDxTfDqE_d0pS1wB_aP0r1F", id)
    }

    @Test
    fun testYouTubeShortLinkWithList() {
        val url = "https://youtu.be/dQw4w9WgXcQ?list=PLofht4PTcKYnaH8w5gkDC26ASmaSf1best"
        val id = YouTubeUrlParser.extractPlaylistId(url)
        assertEquals("PLofht4PTcKYnaH8w5gkDC26ASmaSf1best", id)
    }

    @Test
    fun testSongLinkWithPlaylistParam() {
        val url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=RDCLAK5uy_kmPRjFGNNxGzNPpgGRAbPo282IlLWi8w&index=1"
        val id = YouTubeUrlParser.extractPlaylistId(url)
        assertEquals("RDCLAK5uy_kmPRjFGNNxGzNPpgGRAbPo282IlLWi8w", id)
    }

    @Test
    fun testRawPlaylistPrefixes() {
        assertEquals("PL1234567890", YouTubeUrlParser.extractPlaylistId("PL1234567890"))
        assertEquals("OLAK5uy_abcde", YouTubeUrlParser.extractPlaylistId("OLAK5uy_abcde"))
        assertEquals("RDCLAK5uy_xyz", YouTubeUrlParser.extractPlaylistId("RDCLAK5uy_xyz"))
    }

    @Test
    fun testInvalidInputs() {
        assertNull(YouTubeUrlParser.extractPlaylistId(""))
        assertNull(YouTubeUrlParser.extractPlaylistId("https://google.com/search?q=music"))
    }
}
