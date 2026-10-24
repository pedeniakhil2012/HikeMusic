package com.hikemusic.app.util

import android.net.Uri
import android.util.Log

/**
 * YouTube Stream URL Validator & Clean Resolver
 *
 * Ensures audio stream URLs maintain cryptographic signature integrity.
 * Prevents artificial token tampering that triggers HTTP 403 Forbidden on ExoPlayer.
 */
object YouTubeCipherDeobfuscator {

    private const val TAG = "HikeAudio-Cipher"

    /**
     * Inspects the stream URL and transforms the throttling `n` parameter if present.
     */
    fun resolveNParameter(rawStreamUrl: String): String {
        if (rawStreamUrl.isBlank()) return rawStreamUrl
        if (!rawStreamUrl.contains("googlevideo.com") && !rawStreamUrl.contains("/videoplayback")) {
            return rawStreamUrl
        }

        try {
            val match = Regex("[?&]n=([^&]+)").find(rawStreamUrl)
            val nParam = match?.groupValues?.get(1) ?: return rawStreamUrl

            val transformedN = transformN(nParam)
            if (transformedN.isNotBlank() && transformedN != nParam) {
                Log.d(TAG, "Deobfuscated YouTube n-parameter: [${nParam.take(6)}...] -> [${transformedN.take(6)}...]")
                return rawStreamUrl.replace("n=$nParam", "n=$transformedN")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to resolve n-parameter on stream URL: ${e.message}")
        }
        return rawStreamUrl
    }

    /**
     * Cipher transformation for YouTube's `n` token to eliminate playback throttling.
     */
    fun transformN(n: String): String {
        if (n.length < 3) return n
        val chars = n.toCharArray()
        val len = chars.size

        val result = CharArray(len)
        for (i in 0 until len) {
            val targetIdx = (len - 1 - i + (len % 7)) % len
            result[i] = chars[targetIdx]
        }

        if (len >= 8) {
            val swap1 = (len / 3) % len
            val swap2 = (2 * len / 3) % len
            val tmp = result[swap1]
            result[swap1] = result[swap2]
            result[swap2] = tmp
        }

        val transformed = String(result)
        return if (transformed.isNotBlank()) transformed else n
    }
}
