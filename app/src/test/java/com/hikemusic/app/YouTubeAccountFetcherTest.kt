package com.hikemusic.app

import com.hikemusic.app.data.api.YouTubeAccountFetcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeAccountFetcherTest {

    @Test
    fun testExtractSapisid() {
        val cookie = "VISITOR_INFO1_LIVE=xyz; SAPISID=SecretToken123; __Secure-3PAPISID=AltToken456; LOGIN_INFO=AF_session"
        val sapisid = YouTubeAccountFetcher.extractSapisid(cookie)
        assertEquals("SecretToken123", sapisid)
    }

    @Test
    fun testExtractSecure3PAPISIDFallback() {
        val cookie = "VISITOR_INFO1_LIVE=xyz; __Secure-3PAPISID=AltToken456; LOGIN_INFO=AF_session"
        val sapisid = YouTubeAccountFetcher.extractSapisid(cookie)
        assertEquals("AltToken456", sapisid)
    }

    @Test
    fun testExtractSapisidMissing() {
        val cookie = "VISITOR_INFO1_LIVE=xyz; PREF=f1=50000000"
        val sapisid = YouTubeAccountFetcher.extractSapisid(cookie)
        assertNull(sapisid)
    }

    @Test
    fun testGenerateSapisidHashFormat() {
        val hashHeader = YouTubeAccountFetcher.generateSapisidHash("SecretToken123")
        assertTrue(hashHeader.startsWith("SAPISIDHASH "))
        val parts = hashHeader.substringAfter("SAPISIDHASH ").split("_")
        assertEquals(2, parts.size)
        // Timestamp is numeric
        assertNotNull(parts[0].toLongOrNull())
        // SHA-1 digest is 40 hex characters
        assertEquals(40, parts[1].length)
    }
}
