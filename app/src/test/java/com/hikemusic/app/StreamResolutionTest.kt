package com.hikemusic.app

import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Test
import java.util.concurrent.TimeUnit

class StreamResolutionTest {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    @Test
    fun testInnerTubePlayerAndroidClient() {
        val videoId = "dQw4w9WgXcQ"
        val payload = """
            {
                "context": {
                    "client": {
                        "clientName": "ANDROID",
                        "clientVersion": "20.10.38",
                        "androidSdkVersion": 30,
                        "hl": "en",
                        "gl": "US"
                    }
                },
                "videoId": "$videoId"
            }
        """.trimIndent()

        val request = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/player")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("User-Agent", "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                println("Response code: ${response.code}")
                val body = response.body?.string().orEmpty()
                val json = gson.fromJson(body, JsonObject::class.java)
                val streamingData = json.getAsJsonObject("streamingData")
                if (streamingData != null) {
                    val adaptiveFormats = streamingData.getAsJsonArray("adaptiveFormats")
                    println("Adaptive formats count: ${adaptiveFormats?.size()}")
                    adaptiveFormats?.forEach { elem ->
                        val obj = elem.asJsonObject
                        val mime = obj.get("mimeType")?.asString.orEmpty()
                        val url = obj.get("url")?.asString
                        val hasCipher = obj.has("signatureCipher") || obj.has("cipher")
                        if (mime.contains("audio")) {
                            println("Audio format: mime=$mime, bitrate=${obj.get("bitrate")}, hasUrl=${!url.isNullOrBlank()}, hasCipher=$hasCipher")
                        }
                    }
                } else {
                    println("No streamingData found in response: " + body.take(200))
                }
            }
        } catch (e: Exception) {
            println("Exception: ${e.message}")
        }
    }
}
