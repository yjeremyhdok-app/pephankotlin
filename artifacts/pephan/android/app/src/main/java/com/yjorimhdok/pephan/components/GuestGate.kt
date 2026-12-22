package com.yjorimhdok.pephan.components

import androidx.compose.runtime.Composable

/**
 * Port 1:1 từ: artifacts/pephan/src/components/GuestGate.tsx
 */
@Composable
fun GuestGate(
    feature: String? = null,
    inline: Boolean = false,
    content: @Composable () -> Unit,
) {
    content()
}
