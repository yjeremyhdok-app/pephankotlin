package com.yjorimhdok.pephan.components.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.yjorimhdok.pephan.theme.AppDesignStyle
import com.yjorimhdok.pephan.theme.CN

/**
 * Adaptive app-shell background driven by the active design style:
 * - Corner Nook: Flat cool mist-grey / charcoal canvas
 * - Ribbon Relief: Morning sky wash over chalk canvas + cream radial sun bloom + faint topographic contours
 * - Airmail Perf: Vertical ice-blue / midnight sky gradient + subtle postal grid & cancellation watermark
 * - iOS Liquid Glass: Luminous multi-orb atmospheric mesh sky so frosted glass surfaces glow realistically
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val style = CN.style
    val isDark = CN.isDark
    val canvas = CN.canvas
    val canvasTop = CN.canvasTop
    val canvasBottom = CN.canvasBottom
    val sunGlow = CN.sunGlow
    val orbSecondary = CN.orbSecondary
    val orbTertiary = CN.orbTertiary
    val hairline = CN.hairline

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvas)
            .drawBehind {
                when (style) {
                    AppDesignStyle.CornerNook -> Unit

                    AppDesignStyle.RibbonRelief -> {
                        // Top sky wash fading smoothly into warm chalk canvas
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to canvasTop,
                                0.44f to canvas,
                                1.0f to canvasBottom,
                            ),
                        )
                        // Radial morning sun bloom in top-right corner
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(sunGlow, Color.Transparent),
                                center = Offset(size.width * 0.90f, size.height * 0.06f),
                                radius = size.width * 0.78f,
                            ),
                            radius = size.width * 0.78f,
                            center = Offset(size.width * 0.90f, size.height * 0.06f),
                        )
                        // Subtle pine horizon glow bottom-left
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(orbSecondary, Color.Transparent),
                                center = Offset(size.width * 0.08f, size.height * 0.88f),
                                radius = size.width * 0.65f,
                            ),
                            radius = size.width * 0.65f,
                            center = Offset(size.width * 0.08f, size.height * 0.88f),
                        )
                        // Delicate topographic elevation contour arcs in upper sky
                        val contourColor = if (isDark) Color.White.copy(alpha = 0.055f) else Color(0xFF0E2A26).copy(alpha = 0.05f)
                        val cOrigin = Offset(size.width * 0.98f, size.height * 0.02f)
                        val contourStroke = Stroke(width = 1.dp.toPx())
                        listOf(0.26f, 0.40f, 0.56f, 0.74f, 0.94f).forEach { f ->
                            drawOval(
                                color = contourColor,
                                topLeft = Offset(cOrigin.x - size.width * f * 0.9f, cOrigin.y - size.width * f * 0.68f),
                                size = Size(size.width * f * 1.8f, size.width * f * 1.36f),
                                style = contourStroke,
                            )
                        }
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
                                center = Offset(size.width * 0.86f, size.height * 0.08f),
                                radius = size.width * 0.70f,
                            ),
                            radius = size.width * 0.70f,
                            center = Offset(size.width * 0.86f, size.height * 0.08f),
                        )
                        // Faint drafting/postal grid in top quarter
                        val gridColor = if (isDark) Color.White.copy(alpha = 0.04f) else Color(0xFF1F3BFF).copy(alpha = 0.045f)
                        val step = 36.dp.toPx()
                        var gx = step
                        while (gx < size.width) {
                            drawLine(
                                color = gridColor,
                                start = Offset(gx, 0f),
                                end = Offset(gx, size.height * 0.34f),
                                strokeWidth = 0.8.dp.toPx(),
                            )
                            gx += step
                        }
                        var gy = step
                        while (gy < size.height * 0.34f) {
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 0.8.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 6.dp.toPx()), 0f),
                            )
                            gy += step
                        }
                        // Faint oversized postmark ring watermark top-right
                        val wmColor = if (isDark) Color.White.copy(alpha = 0.045f) else Color(0xFF0D1440).copy(alpha = 0.04f)
                        val wmCenter = Offset(size.width * 0.90f, size.height * 0.13f)
                        rotate(degrees = -14f, pivot = wmCenter) {
                            drawCircle(wmColor, radius = 84.dp.toPx(), center = wmCenter, style = Stroke(1.6.dp.toPx()))
                            drawCircle(wmColor, radius = 62.dp.toPx(), center = wmCenter, style = Stroke(1.dp.toPx()))
                        }
                    }

                    AppDesignStyle.IosGlass -> {
                        // Luminous iOS 26 multi-orb ambient mesh sky backdrop
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to canvasTop,
                                0.52f to canvas,
                                1.0f to canvasBottom,
                            ),
                        )
                        // Top-right cyan atmospheric glow
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(sunGlow, Color.Transparent),
                                center = Offset(size.width * 0.86f, size.height * 0.10f),
                                radius = size.width * 0.82f,
                            ),
                            radius = size.width * 0.82f,
                            center = Offset(size.width * 0.86f, size.height * 0.10f),
                        )
                        // Top-left periwinkle glow
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(orbTertiary, Color.Transparent),
                                center = Offset(size.width * 0.12f, size.height * 0.28f),
                                radius = size.width * 0.72f,
                            ),
                            radius = size.width * 0.72f,
                            center = Offset(size.width * 0.12f, size.height * 0.28f),
                        )
                        // Bottom-right soft rose pearl glow (shines through the Liquid Glass tab bar!)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(orbSecondary, Color.Transparent),
                                center = Offset(size.width * 0.78f, size.height * 0.86f),
                                radius = size.width * 0.85f,
                            ),
                            radius = size.width * 0.85f,
                            center = Offset(size.width * 0.78f, size.height * 0.86f),
                        )
                        // Subtle bottom-left cool blue wash behind floating dock
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(sunGlow.copy(alpha = sunGlow.alpha * 0.55f), Color.Transparent),
                                center = Offset(size.width * 0.18f, size.height * 0.92f),
                                radius = size.width * 0.70f,
                            ),
                            radius = size.width * 0.70f,
                            center = Offset(size.width * 0.18f, size.height * 0.92f),
                        )
                    }
                }
            },
        content = content,
    )
}
