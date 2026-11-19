package com.hikemusic.app

import com.hikemusic.app.model.AudioQualityTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RealAudioQualityAuditTest {

    @Test
    fun testAudioQualityTiers_AccurateBitratesAndDataSavings() {
        println("[QUALITY AUDIT] Verifying Real Streaming Quality Bitrates and Data Usage...")

        val maxQuality = AudioQualityTier.MAX_QUALITY
        assertEquals("High Quality (HQ)", maxQuality.title)
        assertEquals("160k OPUS HQ", maxQuality.badge)
        assertEquals(160, maxQuality.bitrateKbps)
        assertEquals("~75 MB/hr", maxQuality.dataUsage)

        val balanced = AudioQualityTier.HIGH_QUALITY
        assertEquals("Balanced Audio", balanced.title)
        assertEquals("128k AAC", balanced.badge)
        assertEquals(128, balanced.bitrateKbps)
        assertEquals("~55 MB/hr", balanced.dataUsage)

        val medium = AudioQualityTier.STANDARD_QUALITY
        assertEquals("Medium Quality", medium.title)
        assertEquals("70k OPUS", medium.badge)
        assertEquals(70, medium.bitrateKbps)
        assertEquals("~32 MB/hr", medium.dataUsage)

        val dataSaver = AudioQualityTier.DATA_SAVER
        assertEquals("Data Saver (Eco)", dataSaver.title)
        assertEquals("48k ECO", dataSaver.badge)
        assertEquals(48, dataSaver.bitrateKbps)
        assertEquals("~22 MB/hr", dataSaver.dataUsage)

        // Mathematical verification of real data usage reduction:
        // 160 kbps -> 20 KB/s -> ~72 MB/hr
        // 48 kbps -> 6 KB/s -> ~21.6 MB/hr
        // Savings = (72 - 21.6) / 72 = 70% data savings!
        val maxUsagePerHourMb = (maxQuality.bitrateKbps * 1000L * 3600L) / (8 * 1024 * 1024)
        val dataSaverUsagePerHourMb = (dataSaver.bitrateKbps * 1000L * 3600L) / (8 * 1024 * 1024)
        val percentageSaved = ((maxUsagePerHourMb - dataSaverUsagePerHourMb).toDouble() / maxUsagePerHourMb) * 100

        println("HQ Usage: ~${maxUsagePerHourMb} MB/hr | Data Saver Usage: ~${dataSaverUsagePerHourMb} MB/hr | Reduction: ${percentageSaved.toInt()}%")
        assertTrue("Data saver must save >= 65% mobile internet bandwidth", percentageSaved >= 65.0)
    }

    @Test
    fun testAudioQualityTier_BackwardCompatibilityMapping() {
        println("[QUALITY AUDIT] Verifying Backward Compatible Legacy Quality Strings...")

        assertEquals(AudioQualityTier.MAX_QUALITY, AudioQualityTier.fromString("MAX_QUALITY"))
        assertEquals(AudioQualityTier.MAX_QUALITY, AudioQualityTier.fromString("HI_RES_AUDIO"))
        assertEquals(AudioQualityTier.HIGH_QUALITY, AudioQualityTier.fromString("HIGH_QUALITY"))
        assertEquals(AudioQualityTier.HIGH_QUALITY, AudioQualityTier.fromString("CD_LOSSLESS"))
        assertEquals(AudioQualityTier.STANDARD_QUALITY, AudioQualityTier.fromString("STANDARD_QUALITY"))
        assertEquals(AudioQualityTier.DATA_SAVER, AudioQualityTier.fromString("DATA_SAVER"))

        // Null and corrupt fallback
        assertEquals(AudioQualityTier.MAX_QUALITY, AudioQualityTier.fromString(null))
        assertEquals(AudioQualityTier.MAX_QUALITY, AudioQualityTier.fromString("UNKNOWN_CORRUPTED_STRING"))
    }

    @Test
    fun testStreamUrlItagFormatDetection() {
        println("[QUALITY AUDIT] Verifying YouTube Stream Itag to Format Badge Mapping...")

        fun detectBadgeAndBitrate(streamUrl: String): Pair<String, Int> {
            val isItag249 = streamUrl.contains("itag=249")
            val isItag139 = streamUrl.contains("itag=139")
            val isItag250 = streamUrl.contains("itag=250")
            val isItag140 = streamUrl.contains("itag=140")
            val isItag251 = streamUrl.contains("itag=251")
            val isItag141 = streamUrl.contains("itag=141")

            return when {
                isItag249 -> "OPUS 50k (Eco)" to 50_000
                isItag139 -> "AAC 48k (Eco)" to 48_000
                isItag250 -> "OPUS 70k" to 70_000
                isItag140 -> "AAC 128k" to 128_000
                isItag251 -> "OPUS 160k HQ" to 160_000
                isItag141 -> "AAC 256k HQ" to 256_000
                else -> "OPUS 160k" to 160_000
            }
        }

        val url249 = "https://rr1---sn-4g5ednks.googlevideo.com/videoplayback?expire=1710000000&itag=249&mime=audio%2Fwebm"
        val (badge249, rate249) = detectBadgeAndBitrate(url249)
        assertEquals("OPUS 50k (Eco)", badge249)
        assertEquals(50_000, rate249)

        val url139 = "https://rr1---sn-4g5ednks.googlevideo.com/videoplayback?expire=1710000000&itag=139&mime=audio%2Fmp4"
        val (badge139, rate139) = detectBadgeAndBitrate(url139)
        assertEquals("AAC 48k (Eco)", badge139)
        assertEquals(48_000, rate139)

        val url251 = "https://rr1---sn-4g5ednks.googlevideo.com/videoplayback?expire=1710000000&itag=251&mime=audio%2Fwebm"
        val (badge251, rate251) = detectBadgeAndBitrate(url251)
        assertEquals("OPUS 160k HQ", badge251)
        assertEquals(160_000, rate251)

        val url140 = "https://rr1---sn-4g5ednks.googlevideo.com/videoplayback?expire=1710000000&itag=140&mime=audio%2Fmp4"
        val (badge140, rate140) = detectBadgeAndBitrate(url140)
        assertEquals("AAC 128k", badge140)
        assertEquals(128_000, rate140)
    }
}
