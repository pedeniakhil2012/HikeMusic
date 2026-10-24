package com.hikemusic.app

import com.hikemusic.app.data.tidb.TiDBManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TiDBManagerLiveTest {

    @Test
    fun testTiDBLiveConnection() = runBlocking {
        println("[AUDIT LOG] Testing Live TLS Connection to TiDB Serverless...")
        val manager = TiDBManager.getInstance()
        val result = manager.testConnection()
        println("[AUDIT LOG] Connection result: isSuccess=${result.isSuccess}, value=${result.getOrNull()}")
        assertTrue("Connection to TiDB Serverless must succeed", result.isSuccess)
        assertTrue("Ping query must return true", result.getOrNull() == true)
    }

    @Test
    fun testTiDBUserAndSearchHistoryIntegration() = runBlocking {
        println("[AUDIT LOG] Testing User creation and Search History sync...")
        val manager = TiDBManager.getInstance()

        val testEmail = "test_user_${System.currentTimeMillis()}@hikemusic.app"

        val user = manager.getOrCreateUserFromGoogle(
            googleId = "test_gid_${System.currentTimeMillis()}",
            email = testEmail,
            displayName = "Akhil Test User",
            photoUrl = "https://example.com/avatar.jpg"
        )

        assertNotNull(user)
        assertTrue("User ID must be valid", user.id > 0)
        println("[AUDIT LOG] Created test user: id=${user.id}, username=${user.username}")

        // Test search history write
        val searchSuccess = manager.addSearchQuery(user.id, "A.R. Rahman Live")
        assertTrue("Writing search query must succeed", searchSuccess)

        val history = manager.getSearchHistory(user.id)
        assertTrue("Search history must contain added query", history.any { it.queryText == "A.R. Rahman Live" })
        println("[AUDIT LOG] Verified synced search history for user ${user.id}: size=${history.size}")
    }
}
