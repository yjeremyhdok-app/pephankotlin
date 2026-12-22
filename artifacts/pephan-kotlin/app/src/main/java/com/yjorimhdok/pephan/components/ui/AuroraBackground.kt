package com.yjorimhdok.pephan.components.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yjorimhdok.pephan.theme.CN

/**
 * Port 1:1 từ: artifacts/pephan/src/components/ui/AuroraBackground.tsx
 * Flat cool mist-grey canvas per Corner Nook DESIGN.md (zero blurred blobs).
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CN.canvas),
        content = content,
    )
}
