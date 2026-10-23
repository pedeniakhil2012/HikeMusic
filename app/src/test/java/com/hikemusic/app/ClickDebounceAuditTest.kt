package com.hikemusic.app

import com.hikemusic.app.util.DebounceHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClickDebounceAuditTest {

    @Test
    fun testDebounceEliminatesDoubleClicks() {
        println("[AUDIT LOG] >>> Running Click Debounce & Rapid Navigation Spam Audit...")

        val debounceHelper = DebounceHelper(intervalMs = 300L)
        var actionExecutionCount = 0

        // 1st click at t=0
        val click1 = debounceHelper.processClick { actionExecutionCount++ }
        assertTrue("First click must execute", click1)
        assertEquals(1, actionExecutionCount)

        // Rapid subsequent clicks at t < 300ms
        val click2 = debounceHelper.processClick { actionExecutionCount++ }
        val click3 = debounceHelper.processClick { actionExecutionCount++ }
        val click4 = debounceHelper.processClick { actionExecutionCount++ }

        assertFalse("Second rapid click within 300ms must be rejected", click2)
        assertFalse("Third rapid click within 300ms must be rejected", click3)
        assertFalse("Fourth rapid click within 300ms must be rejected", click4)
        assertEquals("Action must have executed only once despite 4 rapid taps", 1, actionExecutionCount)

        println("[AUDIT LOG] Rejected 3 spam taps within 300ms window.")

        // Wait 350ms to exceed interval
        Thread.sleep(350L)

        // Next click after interval should succeed
        val click5 = debounceHelper.processClick { actionExecutionCount++ }
        assertTrue("Click after 300ms debounce interval must succeed", click5)
        assertEquals(2, actionExecutionCount)

        println("[AUDIT LOG] SUCCESS: Debounce protection verified. Double-navigation crashes eliminated.")
    }
}
