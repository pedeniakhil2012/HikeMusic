package com.hikemusic.app

import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class StreamResolutionTest {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    @Test
    fun testDirectItag18Selection() {
        val testTracks = listOf(
            "1SajA9LKPDc" to "EVA",
            "A_RV2H2F9jw" to "Basinga Balaalu"
        )

        for ((id, title) in testTracks) {
            val payload = """
                {
                    "context": {
                        "client": {
                            "clientName": "ANDROID",
                            "clientVersion": "20.10.38",
                            "androidSdkVersion": 34,
                            "hl": "en",
                            "gl": "IN"
                        }
                    },
                    "videoId": "$id"
                }
            """.trimIndent()

            val request = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/player")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("User-Agent", "com.google.android.youtube/20.10.38 (Linux; U; Android 14; Pixel 8) gzip")
                .build()

            client.newCall(request).execute().use { resp ->
                val json = gson.fromJson(resp.body!!.string(), JsonObject::class.java)
                val streamingData = json.getAsJsonObject("streamingData")
                val muxed = streamingData.getAsJsonArray("formats")
                val itag18Obj = muxed.firstOrNull { it.asJsonObject.get("itag")?.asInt == 18 }?.asJsonObject
                assertNotNull("Track $title ($id) should have itag 18", itag18Obj)
                val itag18Url = itag18Obj!!.get("url").asString
                assertTrue("itag 18 url should be non-blank", itag18Url.isNotBlank())
                println("SUCCESS: Track $title ($id) has valid itag 18 stream: ${itag18Url.take(70)}...")
            }
        }
    }
}
