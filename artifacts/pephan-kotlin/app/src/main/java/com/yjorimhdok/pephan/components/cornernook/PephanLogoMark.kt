package com.yjorimhdok.pephan.components.cornernook

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.theme.CN

/**
 * Port 1:1 từ: artifacts/pephan/src/components/corner-nook/PephanLogoMark.tsx
 *
 * Unified Corner Nook brand mark for PEPHAN:
 * Notched squircle tile with a nested Tomato circular dot and bold geometric "P".
 * Zero gradients, zero drop shadows, crisp at 16px–512px.
 */
enum class PephanLogoVariant {
    Dark,
    Light,
}

private const val SQUIRCLE_PATH_DATA =
    "M32 10 H68 C74 10 77 14 78 21 C80 35 89 44 103 46 C108 47 110 50 110 56 V88 C110 100.15 100.15 110 88 110 H32 C19.85 110 10 100.15 10 88 V32 C10 19.85 19.85 10 32 10 Z"

private const val P_GLYPH_PATH_DATA =
    "M34 43 C34 38.5817 37.5817 35 42 35 H59 C72.2548 35 81 43.1 81 55.5 C81 67.9 72.2548 76 59 76 H50 V87 C50 91.4183 46.4183 95 42 95 C37.5817 95 34 91.4183 34 87 V43 Z M50 51.5 C50 50.1193 51.1193 49 52.5 49 H58.5 C63.6 49 66.2 51.4 66.2 55.5 C66.2 59.6 63.6 62 58.5 62 H52.5 C51.1193 62 50 60.8807 50 59.5 V51.5 Z"

@Composable
fun PephanLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    variant: PephanLogoVariant = PephanLogoVariant.Dark,
) {
    val tileBg = if (variant == PephanLogoVariant.Light) Color.White else CN.ink
    val glyphFg = if (variant == PephanLogoVariant.Light) Color(0xFF15171C) else CN.inkInverse

    val squirclePath = remember {
        PathParser().parsePathString(SQUIRCLE_PATH_DATA).toPath()
    }
    val glyphPath = remember {
        PathParser().parsePathString(P_GLYPH_PATH_DATA).toPath().apply {
            fillType = PathFillType.EvenOdd
        }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "PEPHAN"
                role = Role.Image
            },
    ) {
        val sx = this.size.width / 120f
        val sy = this.size.height / 120f
        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
            // Ink/Surface squircle with concave filleted top-right corner notch
            drawPath(path = squirclePath, color = tileBg)
            // Nested Tomato dot cradled inside the top-right notch
            drawCircle(color = Color(0xFFFF5533), radius = 14f, center = Offset(96f, 24f))
            // Bold geometric rounded "P" letterform (optically centered)
            drawPath(path = glyphPath, color = glyphFg)
        }
    }
}

enum class PephanWordmarkSize {
    Sm,
    Md,
    Lg,
}

/**
 * Corner Nook PEPHAN wordmark: Nunito 900 rounded caps + Tomato period dot.
 */
@Composable
fun PephanWordmark(
    modifier: Modifier = Modifier,
    size: PephanWordmarkSize = PephanWordmarkSize.Md,
    variant: PephanLogoVariant = PephanLogoVariant.Dark,
    showMark: Boolean = false,
) {
    val fg = if (variant == PephanLogoVariant.Light) Color.White else CN.ink
    val textSize = when (size) {
        PephanWordmarkSize.Lg -> 42.sp
        PephanWordmarkSize.Sm -> 18.sp
        PephanWordmarkSize.Md -> 26.sp
    }
    val markSize = when (size) {
        PephanWordmarkSize.Lg -> 44.dp
        PephanWordmarkSize.Sm -> 32.dp
        PephanWordmarkSize.Md -> 38.dp
    }
    val dotSize = when (size) {
        PephanWordmarkSize.Lg -> 10.dp
        PephanWordmarkSize.Sm -> 5.dp
        PephanWordmarkSize.Md -> 7.dp
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp), // gap-2.5
    ) {
        if (showMark) {
            PephanLogoMark(size = markSize, variant = variant)
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp), // gap-1
        ) {
            Text(
                text = "PEPHAN",
                color = fg,
                fontSize = textSize,
                lineHeight = textSize,
                letterSpacing = textSize * 0.06f, // tracking-[0.06em]
                fontWeight = FontWeight.Black,
                fontFamily = CN.fontRounded,
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .padding(bottom = (dotSize * 0.35f)) // optically aligns with baseline
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(CN.accent),
            )
        }
    }
}
