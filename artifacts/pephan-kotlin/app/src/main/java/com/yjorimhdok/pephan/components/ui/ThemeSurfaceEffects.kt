package com.yjorimhdok.pephan.components.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yjorimhdok.pephan.theme.AIRMAIL_PERF_COLORS
import com.yjorimhdok.pephan.theme.AppDesignStyle
import com.yjorimhdok.pephan.theme.CN

/**
 * Shared craft surfaces & signature motifs for deep multi-theme styling:
 * - Corner Nook: Flat borderless mist/white surfaces
 * - Ribbon Relief: Ridge hairline borders, blue-tinted shadows, topographic contour rings, amber→poppy ribbons
 * - Airmail Perf: Crisp perforation borders, dashed inner stamp frames, red/blue diagonal chevron bars, postmarks
 * - iOS Liquid Glass: Multi-layered frosted translucency, specular top glass sheen, caustic diagonal rim refraction
 */

@Composable
fun themeAccentBrush(): Brush {
    return when (CN.style) {
        AppDesignStyle.RibbonRelief -> Brush.linearGradient(
            colors = listOf(CN.ribbonLow, CN.ribbonHigh),
        )
        AppDesignStyle.IosGlass -> Brush.verticalGradient(
            colors = listOf(CN.ribbonLow.copy(alpha = 0.92f), CN.accent),
        )
        AppDesignStyle.AirmailPerf -> SolidColor(CN.accent)
        AppDesignStyle.CornerNook -> SolidColor(CN.accent)
    }
}

@Composable
fun Modifier.liquidGlassChrome(
    shape: Shape,
    elevation: Dp = 18.dp,
    strong: Boolean = false,
): Modifier {
    val isDark = CN.isDark
    val topFill = if (isDark) {
        Color(0xFF282832).copy(alpha = if (strong) 0.80f else 0.66f)
    } else {
        Color.White.copy(alpha = if (strong) 0.86f else 0.68f)
    }
    val bottomFill = if (isDark) {
        Color(0xFF14141A).copy(alpha = if (strong) 0.72f else 0.56f)
    } else {
        Color(0xFFF0F4FC).copy(alpha = if (strong) 0.72f else 0.52f)
    }
    val rimTop = CN.rimTop
    val rimMid = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.35f)
    val rimBottom = CN.rimBottom
    val sheen = CN.glassSheen
    val shadowColor = CN.dockShadow
    val strokeWidth = if (strong) 1.25.dp else 1.dp

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = shadowColor,
            spotColor = shadowColor,
        )
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(colors = listOf(topFill, bottomFill)),
            shape = shape,
        )
        .drawWithContent {
            // Subtle upper curved liquid glass reflection sheen
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to sheen.copy(alpha = sheen.alpha * if (strong) 0.65f else 0.45f),
                    0.38f to Color.Transparent,
                    1.0f to Color.Transparent,
                ),
            )
            // Faint diagonal caustic glint
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        sheen.copy(alpha = sheen.alpha * 0.22f),
                        Color.Transparent,
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.85f, size.height),
                ),
            )
            drawContent()
        }
        .border(
            width = strokeWidth,
            brush = Brush.linearGradient(
                0.0f to rimTop,
                0.45f to rimMid,
                1.0f to rimBottom,
            ),
            shape = shape,
        )
}

@Composable
fun Modifier.themeSurface(
    shape: Shape,
    elevation: Dp = 0.dp,
    bgOverride: Color? = null,
    strongGlass: Boolean = false,
): Modifier {
    val style = CN.style
    return when (style) {
        AppDesignStyle.CornerNook -> {
            val base = if (elevation > 0.dp) this.shadow(elevation, shape) else this
            base.clip(shape).background(bgOverride ?: CN.surface)
        }
        AppDesignStyle.RibbonRelief -> {
            val sh = if (elevation > 0.dp) elevation else 8.dp
            val topLipColor = CN.glassSheen
            this
                .shadow(sh, shape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
                .clip(shape)
                .background(bgOverride ?: CN.surface)
                .border(1.dp, CN.cardBorder, shape)
                .drawBehind {
                    // Subtle sunlit top inner lip
                    drawLine(
                        color = topLipColor,
                        start = Offset(20f, 1.5f),
                        end = Offset(size.width - 20f, 1.5f),
                        strokeWidth = 2f,
                        cap = StrokeCap.Round,
                    )
                }
        }
        AppDesignStyle.AirmailPerf -> {
            val sh = if (elevation > 0.dp) elevation else 6.dp
            this
                .shadow(sh, shape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
                .clip(shape)
                .background(bgOverride ?: CN.surface)
                .border(1.dp, CN.cardBorder, shape)
        }
        AppDesignStyle.IosGlass -> {
            if (bgOverride != null) {
                this
                    .shadow(if (elevation > 0.dp) elevation else 10.dp, shape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
                    .clip(shape)
                    .background(bgOverride)
                    .border(
                        width = 0.85.dp,
                        brush = Brush.verticalGradient(listOf(CN.rimTop, CN.rimBottom)),
                        shape = shape,
                    )
            } else {
                this.liquidGlassChrome(
                    shape = shape,
                    elevation = if (elevation > 0.dp) elevation else 12.dp,
                    strong = strongGlass,
                )
            }
        }
    }
}

@Composable
fun Modifier.dashedStampBorder(
    color: Color,
    cornerRadius: Dp = 14.dp,
    strokeWidth: Dp = 1.dp,
    dash: Dp = 5.dp,
    gap: Dp = 4.dp,
    inset: Dp = 5.dp,
): Modifier = this.drawBehind {
    val insetPx = inset.toPx()
    val strokePx = strokeWidth.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(insetPx, insetPx),
        size = Size(
            width = (size.width - insetPx * 2f).coerceAtLeast(0f),
            height = (size.height - insetPx * 2f).coerceAtLeast(0f),
        ),
        cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
        style = Stroke(
            width = strokePx,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), gap.toPx()), 0f),
        ),
    )
}

/** Classic diagonal red & ultramarine airmail stripe bar */
@Composable
fun AirmailStripeBar(
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    stripeWidth: Dp = 10.dp,
    gapWidth: Dp = 7.dp,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(AIRMAIL_PERF_COLORS.paper),
    ) {
        val sw = stripeWidth.toPx()
        val gap = gapWidth.toPx()
        val period = sw + gap
        val h = size.height
        val skew = h * 0.9f
        var x = -h * 1.4f
        var i = 0
        while (x < size.width + h * 1.4f) {
            val c = if (i % 2 == 0) AIRMAIL_PERF_COLORS.vermilion else AIRMAIL_PERF_COLORS.ultramarine
            val p = Path().apply {
                moveTo(x, h)
                lineTo(x + skew, 0f)
                lineTo(x + skew + sw, 0f)
                lineTo(x + sw, h)
                close()
            }
            drawPath(p, c)
            x += period
            i++
        }
    }
}

/** Subtle dashed perforation divider line for Airmail Perf sheets & dialogs */
@Composable
fun PerforationDivider(
    color: Color = CN.hairline,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp),
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f),
        )
    }
}

/** Subtle topographic elevation contour rings for Ribbon Relief hero surfaces */
@Composable
fun TopographicContourOverlay(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.92f, h * 0.16f)
        val stroke = Stroke(width = 1.1.dp.toPx())
        listOf(0.22f, 0.36f, 0.52f, 0.68f, 0.86f).forEachIndexed { idx, factor ->
            val rx = w * factor * 0.85f
            val ry = h * factor * 1.15f
            drawOval(
                color = color.copy(alpha = (0.14f - idx * 0.018f).coerceAtLeast(0.04f)),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = stroke,
            )
        }
    }
}

/** Subtle vintage circular postmark stamp hint for Airmail Perf */
@Composable
fun PostalPostmarkStamp(
    color: Color,
    size: Dp = 74.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val rOuter = this.size.minDimension * 0.44f
        val rInner = rOuter * 0.68f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        rotate(degrees = -14f, pivot = c) {
            drawCircle(color = color, radius = rOuter, center = c, style = Stroke(1.3.dp.toPx()))
            drawCircle(color = color.copy(alpha = color.alpha * 0.7f), radius = rInner, center = c, style = Stroke(0.9.dp.toPx()))
            // Three wavy cancellation bars reaching to the left
            listOf(-6.dp.toPx(), 0f, 6.dp.toPx()).forEach { dy ->
                val y = c.y + dy
                val wave = Path().apply {
                    moveTo(c.x - rOuter * 1.45f, y)
                    quadraticTo(c.x - rOuter * 1.15f, y - 3.dp.toPx(), c.x - rOuter * 0.85f, y)
                    quadraticTo(c.x - rOuter * 0.55f, y + 3.dp.toPx(), c.x - rOuter * 0.25f, y)
                }
                drawPath(wave, color = color.copy(alpha = color.alpha * 0.55f), style = Stroke(1.dp.toPx(), cap = StrokeCap.Round))
            }
            // Inner stamp bar line
            drawLine(
                color = color.copy(alpha = color.alpha * 0.7f),
                start = Offset(c.x - rInner * 0.78f, c.y),
                end = Offset(c.x + rInner * 0.78f, c.y),
                strokeWidth = 0.8.dp.toPx(),
            )
        }
    }
}
