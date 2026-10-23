package com.hikemusic.app.util

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

class DebounceHelper(private val intervalMs: Long = 300L) {
    private var lastClickTime = 0L

    fun processClick(action: () -> Unit): Boolean {
        val now = System.currentTimeMillis()
        return if (now - lastClickTime >= intervalMs) {
            lastClickTime = now
            action()
            true
        } else {
            false
        }
    }
}

@Composable
fun rememberDebouncedClick(intervalMs: Long = 300L, onClick: () -> Unit): () -> Unit {
    var lastClickTime by remember { mutableLongStateOf(0L) }
    return {
        val now = System.currentTimeMillis()
        if (now - lastClickTime >= intervalMs) {
            lastClickTime = now
            onClick()
        }
    }
}

fun Modifier.debouncedClickable(
    intervalMs: Long = 300L,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    var lastClickTime = 0L
    return this.clickable(enabled = enabled) {
        val now = System.currentTimeMillis()
        if (now - lastClickTime >= intervalMs) {
            lastClickTime = now
            onClick()
        }
    }
}
