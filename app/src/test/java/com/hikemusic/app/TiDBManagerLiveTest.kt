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

    @Test
    fun testHikeAccountRegisterAndLoginFlow() = runBlocking {
        println("[AUDIT LOG] Testing Hike Account Registration and Login via TiDB...")
        val manager = TiDBManager.getInstance()
        val suffix = System.currentTimeMillis() % 100000
        val testUser = "akhil_test_$suffix"
        val testEmail = "akhil_$suffix@hikemusic.app"
        val testPass = "secretPass123"

        // 1. Register User
        val regResult = manager.registerUser(
            username = testUser,
            fullName = "Pedeni Akhil",
            email = testEmail,
            phoneNumber = "+919876543210",
            passwordHash = testPass
        )
        assertTrue("Registration must succeed: ${regResult.exceptionOrNull()?.message}", regResult.isSuccess)
        val newUserId = regResult.getOrThrow()
        assertTrue("Generated user ID must be > 0", newUserId > 0)
        println("[AUDIT LOG] Registered user ID: $newUserId")

        // 2. Login via Email
        val emailLogin = manager.loginUser(testEmail, testPass)
        assertTrue("Login via email must succeed: ${emailLogin.exceptionOrNull()?.message}", emailLogin.isSuccess)
        val userFromEmail = emailLogin.getOrThrow()
        assertTrue("Username must match", userFromEmail.username == testUser)
        println("[AUDIT LOG] Verified login via email: ${userFromEmail.email}")

        // 3. Login via Username
        val usernameLogin = manager.loginUser(testUser, testPass)
        assertTrue("Login via username must succeed: ${usernameLogin.exceptionOrNull()?.message}", usernameLogin.isSuccess)
        println("[AUDIT LOG] Verified login via username: ${usernameLogin.getOrThrow().username}")

        // 4. Login with Wrong Password (Should fail with clear message)
        val wrongLogin = manager.loginUser(testUser, "wrongPassword")
        assertTrue("Login with wrong password must fail", wrongLogin.isFailure)
        println("[AUDIT LOG] Correctly rejected wrong password: ${wrongLogin.exceptionOrNull()?.message}")
    }
}
