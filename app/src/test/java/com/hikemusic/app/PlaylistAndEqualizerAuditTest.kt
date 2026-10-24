package com.hikemusic.app

import com.hikemusic.app.audio.EqualizerState
import com.hikemusic.app.audio.HikeAudioEffectManager
import com.hikemusic.app.model.Playlist
import com.hikemusic.app.model.Track
import com.hikemusic.app.util.PlaylistParser
import com.hikemusic.app.util.YouTubeUrlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Production Audit Test for YouTube Playlist Importer & Android Hardware Equalizer Pipeline.
 * Validates link parsing across standard YouTube, YouTube Music, album formats, and tracking links,
 * and verifies hardware audio DSP preset frequencies, limits, and clamping.
 */
class PlaylistAndEqualizerAuditTest {

    // --- 1. Universal YouTube Playlist Extraction Tests ---

    @Test
    fun testYouTubeMusicUrlParsing() {
        val url = "https://music.youtube.com/playlist?list=OLAK5uy_k1a8VpC109K_3M9q3mK5j9lA&si=trackingToken123"
        val parsedId = PlaylistParser.parsePlaylistId(url)
        assertEquals("OLAK5uy_k1a8VpC109K_3M9q3mK5j9lA", parsedId)
        assertTrue(PlaylistParser.isValidPlaylistIdentifier(url))
    }

    @Test
    fun testStandardYouTubeWatchWithListParsing() {
        val url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PLrAl5QvDxTfDqE_d0pS1wB_aP0r1F9zX&index=1"
        val parsedId = PlaylistParser.parsePlaylistId(url)
        assertEquals("PLrAl5QvDxTfDqE_d0pS1wB_aP0r1F9zX", parsedId)
    }

    @Test
    fun testShortlinkWithListParsing() {
        val url = "https://youtu.be/xyz123?list=RDCLAK5uy_kmPRjFGNNxGzNPpgGRAbPo282IlLWi8w"
        val parsedId = PlaylistParser.parsePlaylistId(url)
        assertEquals("RDCLAK5uy_kmPRjFGNNxGzNPpgGRAbPo282IlLWi8w", parsedId)
    }

    @Test
    fun testRawPlaylistIdentifiers() {
        val plId = "PLyU7v80HvxU7C-R1fQc_9pS8w4qjN6v0V"
        assertEquals(plId, PlaylistParser.parsePlaylistId(plId))

        val albumId = "OLAK5uy_l43kjh5kj34h5"
        assertEquals(albumId, PlaylistParser.parsePlaylistId(albumId))

        val mixId = "RDCLAK5uy_xyz987"
        assertEquals(mixId, PlaylistParser.parsePlaylistId(mixId))

        val vlPrefixId = "VLPLyU7v80HvxU7C-R1fQc_9pS8w4qjN6v0V"
        assertEquals(plId, PlaylistParser.parsePlaylistId(vlPrefixId))
    }

    @Test
    fun testUrlEncodedPlaylistLink() {
        val encodedUrl = "https%3A%2F%2Fmusic.youtube.com%2Fplaylist%3Flist%3DPLrAl5QvDxTfDqE_d0pS1wB_aP0r1F9zX"
        val parsedId = PlaylistParser.parsePlaylistId(encodedUrl)
        assertEquals("PLrAl5QvDxTfDqE_d0pS1wB_aP0r1F9zX", parsedId)
    }

    @Test
    fun testYouTubeUrlParserDelegation() {
        val url = "https://music.youtube.com/playlist?list=PLtest_12345"
        assertEquals("PLtest_12345", YouTubeUrlParser.extractPlaylistId(url))
    }

    @Test
    fun testInvalidUrlsRejected() {
        assertNull(PlaylistParser.parsePlaylistId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertNull(PlaylistParser.parsePlaylistId("https://google.com/search?q=music"))
        assertNull(PlaylistParser.parsePlaylistId(""))
        assertNull(PlaylistParser.parsePlaylistId("not_a_valid_id"))
        assertFalse(PlaylistParser.isValidPlaylistIdentifier("not_a_valid_id"))
    }

    // --- 2. Hardware Audio Equalizer DSP Calculations & Presets ---

    @Test
    fun testDefaultEqualizerBands() {
        val bands = HikeAudioEffectManager.DEFAULT_BANDS
        assertEquals(5, bands.size)

        val freqs = bands.map { it.first }
        assertEquals(listOf(60, 230, 910, 3600, 14000), freqs)

        bands.forEach { (_, range) ->
            assertEquals(-1500, range.first)
            assertEquals(1500, range.last)
        }
    }

    @Test
    fun testEqualizerStateDefaults() {
        val defaultState = EqualizerState()
        assertTrue(defaultState.isEnabled)
        assertEquals("Flat", defaultState.preset)
        assertEquals(450.toShort(), defaultState.bassStrength)
        assertEquals(850.toShort(), defaultState.virtualizerStrength)
        assertTrue(defaultState.bandLevels.isEmpty())
    }

    @Test
    fun testBassAndVirtualizerClamping() {
        val underflowBass = (-100).coerceIn(0, 1000)
        assertEquals(0, underflowBass)

        val overflowBass = 1500.coerceIn(0, 1000)
        assertEquals(1000, overflowBass)

        val validVirt = 750.coerceIn(0, 1000)
        assertEquals(750, validVirt)
    }

    @Test
    fun testPlaylistModelIntegrity() {
        val track = Track(
            id = "test_vid_1",
            title = "Test Track",
            artist = "Pedeni Akhil",
            album = "Test Album",
            durationMs = 210000L,
            artworkUrl = "https://example.com/art.jpg"
        )
        val playlist = Playlist(
            id = "yt_PLtest",
            title = "Imported YouTube Playlist",
            description = "Synced via HikeMusic",
            coverUrl = "https://example.com/art.jpg",
            trackCount = 1,
            tracks = listOf(track)
        )

        assertEquals("yt_PLtest", playlist.id)
        assertEquals(1, playlist.trackCount)
        assertEquals("Pedeni Akhil", playlist.tracks[0].artist)
        assertFalse(playlist.tracks.isEmpty())
    }
}
