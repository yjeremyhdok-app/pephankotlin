package com.yjorimhdok.pephan.components.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.yjorimhdok.pephan.theme.AppDesignStyle
import com.yjorimhdok.pephan.theme.CN

/**
 * Adaptive app-shell background driven by the active design style:
 * - Corner Nook: Flat cool mist-grey / charcoal canvas
 * - Ribbon Relief: Morning sky wash over chalk canvas + cream radial sun bloom top-right
 * - Airmail Perf: Vertical ice-blue / midnight sky gradient + soft atmospheric glow top-right
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val style = CN.style
    val canvas = CN.canvas
    val canvasTop = CN.canvasTop
    val canvasBottom = CN.canvasBottom
    val sunGlow = CN.sunGlow

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvas)
            .drawBehind {
                when (style) {
                    AppDesignStyle.CornerNook -> Unit
                    AppDesignStyle.RibbonRelief -> {
                        // Top sky wash fading into chalk canvas
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to canvasTop,
                                0.48f to canvas,
                                1.0f to canvasBottom,
                            ),
                        )
                        // Radial morning sun bloom in top-right corner
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(sunGlow, Color.Transparent),
                                center = Offset(size.width * 0.92f, size.height * 0.06f),
                                radius = size.width * 0.72f,
                            ),
                            radius = size.width * 0.72f,
                            center = Offset(size.width * 0.92f, size.height * 0.06f),
                        )
                    }
                    AppDesignStyle.AirmailPerf -> {
                        // Full-height graded ice-blue / midnight sky
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to canvasTop,
                                0.45f to canvas,
                                1.0f to canvasBottom,
                            ),
                        )
                        // Soft white atmospheric glow in upper right
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(sunGlow, Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.08f),
                                radius = size.width * 0.68f,
                            ),
                            radius = size.width * 0.68f,
                            center = Offset(size.width * 0.88f, size.height * 0.08f),
                        )
                    }
                }
            },
        content = content,
    )
}
