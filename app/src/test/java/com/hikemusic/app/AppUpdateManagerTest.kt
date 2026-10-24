package com.hikemusic.app

import com.hikemusic.app.util.AppUpdateManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    private val updateManager = AppUpdateManager()

    @Test
    fun testVersionComparison_remoteHigherThanLocal() {
        // Minor version bump
        assertTrue(updateManager.isVersionGreater("1.5.5", "1.5.4"))
        // Major version bump
        assertTrue(updateManager.isVersionGreater("2.0.0", "1.5.4"))
        // Feature version bump
        assertTrue(updateManager.isVersionGreater("1.6.0", "1.5.4"))
        // Double digit segment comparison
        assertTrue(updateManager.isVersionGreater("1.10.0", "1.5.4"))
        // Patch segment added
        assertTrue(updateManager.isVersionGreater("1.5.4.1", "1.5.4"))
    }

    @Test
    fun testVersionComparison_remoteLowerOrEqualLocal() {
        // Equal versions
        assertFalse(updateManager.isVersionGreater("1.5.4", "1.5.4"))
        // Older versions
        assertFalse(updateManager.isVersionGreater("1.5.3", "1.5.4"))
        assertFalse(updateManager.isVersionGreater("1.5.2", "1.5.4"))
        assertFalse(updateManager.isVersionGreater("1.4.7", "1.5.4"))
        assertFalse(updateManager.isVersionGreater("1.1.0", "1.5.4"))
        assertFalse(updateManager.isVersionGreater("0.9.0", "1.5.4"))
    }

    @Test
    fun testVersionComparison_differentLengths() {
        assertTrue(updateManager.isVersionGreater("1.5.4.1", "1.5.4"))
        assertFalse(updateManager.isVersionGreater("1.5.4", "1.5.4.0"))
        assertTrue(updateManager.isVersionGreater("2.0", "1.9.9.9"))
        assertFalse(updateManager.isVersionGreater("1.5", "1.5.4"))
    }

    @Test
    fun testVersionComparison_companionDirectCall() {
        assertTrue(AppUpdateManager.isVersionGreater("3.0.0", "2.9.9"))
        assertFalse(AppUpdateManager.isVersionGreater("2.9.9", "3.0.0"))
    }
}
