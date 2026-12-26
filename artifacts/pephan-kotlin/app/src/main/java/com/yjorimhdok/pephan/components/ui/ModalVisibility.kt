package com.yjorimhdok.pephan.components.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Tracks how many dialogs / modal sheets are currently open so MobileLayout
 * can hide both the top bar and bottom tab bar whenever any dialog appears.
 */
class ModalTracker {
    var openCount by mutableIntStateOf(0)
        private set

    val isAnyOpen: Boolean
        get() = openCount > 0

    fun acquire() {
        openCount += 1
    }

    fun release() {
        openCount = (openCount - 1).coerceAtLeast(0)
    }
}

val LocalModalTracker = staticCompositionLocalOf<ModalTracker?> { null }

@Composable
fun ReportModalOpen(active: Boolean = true) {
    val tracker = LocalModalTracker.current ?: return
    DisposableEffect(tracker, active) {
        if (active) tracker.acquire()
        onDispose {
            if (active) tracker.release()
        }
    }
}
