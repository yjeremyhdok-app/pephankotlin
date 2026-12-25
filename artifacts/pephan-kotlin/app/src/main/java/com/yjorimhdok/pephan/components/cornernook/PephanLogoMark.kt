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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.yjorimhdok.pephan.theme.AIRMAIL_PERF_COLORS
import com.yjorimhdok.pephan.theme.AppDesignStyle
import com.yjorimhdok.pephan.theme.CN
import com.yjorimhdok.pephan.theme.RIBBON_RELIEF_COLORS
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Adaptive PEPHAN brand mark that automatically switches visual craft per active design style:
 * - Corner Nook: Notched squircle tile + Tomato corner dot + geometric "P"
 * - Ribbon Relief: Chalk/pine survey plinth disc with bearing ticks + amber-to-poppy ribbon "P"
 * - Airmail Perf: Tilted perforated white postage stamp + ultramarine art + vermilion spark + "P"
 */
enum class PephanLogoVariant {
    Dark,
    Light,
}

private const val SQUIRCLE_PATH_DATA =
    "M32 10 H68 C74 10 77 14 78 21 C80 35 89 44 103 46 C108 47 110 50 110 56 V88 C110 100.15 100.15 110 88 110 H32 C19.85 110 10 100.15 10 88 V32 C10 19.85 19.85 10 32 10 Z"

private const val P_GLYPH_PATH_DATA =
    "M34 43 C34 38.5817 37.5817 35 42 35 H59 C72.2548 35 81 43.1 81 55.5 C81 67.9 72.2548 76 59 76 H50 V87 C50 91.4183 46.4183 95 42 95 C37.5817 95 34 91.4183 34 87 V43 Z M50 51.5 C50 50.1193 51.1193 49 52.5 49 H58.5 C63.6 49 66.2 51.4 66.2 55.5 C66.2 59.6 63.6 62 58.5 62 H52.5 C51.1193 62 50 60.8807 50 59.5 V51.5 Z"

private fun buildPerforatedStampPath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    notchRadius: Float = 4.6f,
    notchesH: Int = 5,
    notchesV: Int = 6,
): Path {
    val path = Path()
    val w = right - left
    val h = bottom - top
    val stepX = w / (notchesH + 1)
    val stepY = h / (notchesV + 1)

    path.moveTo(left, top)
    // Top edge (left -> right)
    for (i in 1..notchesH) {
        val cx = left + i * stepX
        path.lineTo(cx - notchRadius, top)
        path.cubicTo(
            cx - notchRadius, top + notchRadius * 1.15f,
            cx + notchRadius, top + notchRadius * 1.15f,
            cx + notchRadius, top,
        )
    }
    path.lineTo(right, top)

    // Right edge (top -> bottom)
    for (i in 1..notchesV) {
        val cy = top + i * stepY
        path.lineTo(right, cy - notchRadius)
        path.cubicTo(
            right - notchRadius * 1.15f, cy - notchRadius,
            right - notchRadius * 1.15f, cy + notchRadius,
            right, cy + notchRadius,
        )
    }
    path.lineTo(right, bottom)

    // Bottom edge (right -> left)
    for (i in notchesH downTo 1) {
        val cx = left + i * stepX
        path.lineTo(cx + notchRadius, bottom)
        path.cubicTo(
            cx + notchRadius, bottom - notchRadius * 1.15f,
            cx - notchRadius, bottom - notchRadius * 1.15f,
            cx - notchRadius, bottom,
        )
    }
    path.lineTo(left, bottom)

    // Left edge (bottom -> top)
    for (i in notchesV downTo 1) {
        val cy = top + i * stepY
        path.lineTo(left, cy + notchRadius)
        path.cubicTo(
            left + notchRadius * 1.15f, cy + notchRadius,
            left + notchRadius * 1.15f, cy - notchRadius,
            left, cy - notchRadius,
        )
    }
    path.close()
    return path
}

@Composable
fun PephanLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    variant: PephanLogoVariant = PephanLogoVariant.Dark,
    designStyle: AppDesignStyle? = null,
) {
    val activeStyle = designStyle ?: CN.style
    val isDark = CN.isDark
    val cornerTileBg = if (variant == PephanLogoVariant.Light) Color.White else CN.ink
    val cornerGlyphFg = if (variant == PephanLogoVariant.Light) Color(0xFF15171C) else CN.inkInverse

    val squirclePath = remember {
        PathParser().parsePathString(SQUIRCLE_PATH_DATA).toPath()
    }
    val glyphPath = remember {
        PathParser().parsePathString(P_GLYPH_PATH_DATA).toPath().apply {
            fillType = PathFillType.EvenOdd
        }
    }
    val stampPath = remember {
        buildPerforatedStampPath(
            left = 14f,
            top = 10f,
            right = 106f,
            bottom = 110f,
            notchRadius = 4.6f,
            notchesH = 4,
            notchesV = 5,
        )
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
            when (activeStyle) {
                AppDesignStyle.CornerNook -> {
                    // Ink/Surface squircle with concave filleted top-right corner notch
                    drawPath(path = squirclePath, color = cornerTileBg)
                    // Nested Tomato dot cradled inside the top-right notch
                    drawCircle(color = Color(0xFFFF5533), radius = 14f, center = Offset(96f, 24f))
                    // Bold geometric rounded "P" letterform
                    drawPath(path = glyphPath, color = cornerGlyphFg)
                }

                AppDesignStyle.RibbonRelief -> {
                    // Survey plinth disc with blue-tinted drop shadow & bearing ticks
                    val center = Offset(60f, 60f)
                    val plinthBg = if (variant == PephanLogoVariant.Light || !isDark) Color(0xFFFFFFFF) else Color(0xFF15231F)
                    val plinthSide = if (variant == PephanLogoVariant.Light || !isDark) Color(0xFFCBD6D2) else Color(0xFF0E1B18)
                    val tickColor = if (variant == PephanLogoVariant.Light || !isDark) Color(0xFF56696A).copy(alpha = 0.55f) else Color(0xFF9DB0AC).copy(alpha = 0.5f)
                    val shadowColor = Color(0xFF12356B).copy(alpha = if (isDark) 0.45f else 0.16f)

                    // Extruded blue-tinted base shadow
                    drawCircle(color = shadowColor, radius = 53f, center = Offset(60f, 66f))
                    // Plinth side lip
                    drawCircle(color = plinthSide, radius = 52f, center = Offset(60f, 62.5f))
                    // Crisp chalk/white plinth top face
                    drawCircle(color = plinthBg, radius = 51f, center = center)
                    // Inner survey bearing ring
                    drawCircle(
                        color = tickColor.copy(alpha = 0.25f),
                        radius = 44f,
                        center = center,
                        style = Stroke(width = 1.6f),
                    )
                    // Bearing ticks around perimeter
                    for (i in 0 until 12) {
                        val angleRad = (i * 30.0) * PI / 180.0
                        val rInner = if (i % 3 == 0) 41f else 44f
                        val rOuter = 48.5f
                        drawLine(
                            color = if (i % 3 == 0) RIBBON_RELIEF_COLORS.light.ink.copy(alpha = if (isDark) 0.4f else 0.55f) else tickColor,
                            start = Offset(
                                center.x + (rInner * cos(angleRad)).toFloat(),
                                center.y + (rInner * sin(angleRad)).toFloat(),
                            ),
                            end = Offset(
                                center.x + (rOuter * cos(angleRad)).toFloat(),
                                center.y + (rOuter * sin(angleRad)).toFloat(),
                            ),
                            strokeWidth = if (i % 3 == 0) 2.6f else 1.7f,
                            cap = StrokeCap.Round,
                        )
                    }

                    // Soft cast shadow beneath the sculptural ribbon P
                    scale(scaleX = 0.86f, scaleY = 0.86f, pivot = Offset(60f, 65f)) {
                        drawPath(
                            path = glyphPath,
                            color = Color(0xFF12356B).copy(alpha = if (isDark) 0.4f else 0.14f),
                        )
                    }

                    // Extruded amber-to-poppy gradient ribbon "P"
                    val ribbonBrush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFB534), Color(0xFFFF4A26)),
                        start = Offset(32f, 94f),
                        end = Offset(86f, 32f),
                    )
                    scale(scaleX = 0.86f, scaleY = 0.86f, pivot = Offset(60f, 59f)) {
                        drawPath(path = glyphPath, brush = ribbonBrush)
                    }
                    // Tiny bright summit peak pin dot on top-right loop
                    drawCircle(color = Color(0xFFFFF4D2), radius = 4.6f, center = Offset(77f, 44f))
                    drawCircle(color = Color(0xFFFF4A26), radius = 2.3f, center = Offset(77f, 44f))
                }

                AppDesignStyle.AirmailPerf -> {
                    val isLightCard = true // Postage stamp paper stays crisp white per spec
                    val paperBg = if (isLightCard) AIRMAIL_PERF_COLORS.paper else Color(0xFF161D4A)
                    val stampArt = Color(0xFF1F3BFF)
                    val inkShadow = Color(0xFF0D1440).copy(alpha = if (isDark) 0.55f else 0.22f)

                    rotate(degrees = -5f, pivot = Offset(60f, 60f)) {
                        // Subtle album drop shadow
                        scale(scaleX = 1.0f, scaleY = 1.0f, pivot = Offset(60f, 60f)) {
                            drawRoundRect(
                                color = inkShadow,
                                topLeft = Offset(19f, 17f),
                                size = Size(86f, 94f),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                        }
                        // Perforated white postage stamp body
                        drawPath(path = stampPath, color = paperBg)
                        // Subtle perforation hairline rim
                        drawPath(
                            path = stampPath,
                            color = Color(0xFFC9D6F2).copy(alpha = 0.6f),
                            style = Stroke(width = 1.4f),
                        )
                        // Inner ultramarine stamp art field (3pt radius aesthetic)
                        drawRoundRect(
                            color = stampArt,
                            topLeft = Offset(24f, 20f),
                            size = Size(72f, 80f),
                            cornerRadius = CornerRadius(5f, 5f),
                        )
                        // Subtle sky-blue horizon accent bar inside stamp art
                        drawRoundRect(
                            color = Color(0xFF5A73FF).copy(alpha = 0.48f),
                            topLeft = Offset(24f, 70f),
                            size = Size(72f, 30f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                        // Bold crisp white rounded "P" centered inside the stamp
                        scale(scaleX = 0.80f, scaleY = 0.80f, pivot = Offset(60f, 58f)) {
                            drawPath(path = glyphPath, color = Color.White)
                        }
                        // Signature tiny Vermilion airmail spark dot (top-right corner of stamp art)
                        drawCircle(color = AIRMAIL_PERF_COLORS.vermilion, radius = 7.5f, center = Offset(86f, 30f))
                        // Subtle double-ring postmark hint overlapping bottom-right
                        val pmCenter = Offset(86f, 86f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.72f),
                            radius = 12f,
                            center = pmCenter,
                            style = Stroke(width = 1.8f),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.55f),
                            radius = 8.2f,
                            center = pmCenter,
                            style = Stroke(width = 1.0f),
                        )
                    }
                }

                AppDesignStyle.IosGlass -> {
                    // Authentic iOS 26 Liquid Glass app icon squircle
                    val iconRectTopLeft = Offset(10f, 10f)
                    val iconSize = Size(100f, 100f)
                    val r = CornerRadius(24f, 24f)

                    // Subtle blue ambient drop shadow
                    drawRoundRect(
                        color = Color(0xFF0055CC).copy(alpha = if (isDark) 0.45f else 0.24f),
                        topLeft = Offset(10f, 14f),
                        size = iconSize,
                        cornerRadius = r,
                    )
                    // Deep luminous iOS gradient fill (Cyan → System Blue → Indigo)
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF3CC2FF),
                                Color(0xFF007AFF),
                                Color(0xFF3E48E0),
                            ),
                            start = Offset(12f, 10f),
                            end = Offset(108f, 110f),
                        ),
                        topLeft = iconRectTopLeft,
                        size = iconSize,
                        cornerRadius = r,
                    )
                    // Curved upper liquid glass highlight sheen
                    val sheenPath = Path().apply {
                        moveTo(34f, 10f)
                        lineTo(86f, 10f)
                        cubicTo(99f, 10f, 110f, 21f, 110f, 34f)
                        lineTo(110f, 44f)
                        cubicTo(82f, 58f, 38f, 52f, 10f, 64f)
                        lineTo(10f, 34f)
                        cubicTo(10f, 21f, 21f, 10f, 34f, 10f)
                        close()
                    }
                    drawPath(
                        path = sheenPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.42f),
                                Color.White.copy(alpha = 0.04f),
                            ),
                            startY = 10f,
                            endY = 64f,
                        ),
                    )
                    // Crisp inner glass rim border
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.80f),
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.36f),
                            ),
                            start = Offset(10f, 10f),
                            end = Offset(110f, 110f),
                        ),
                        topLeft = iconRectTopLeft,
                        size = iconSize,
                        cornerRadius = r,
                        style = Stroke(width = 2.0f),
                    )
                    // Luminous frosted cyan-mint corner orb accent
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xCCFFFFFF),
                                Color(0x8864D2FF),
                                Color.Transparent,
                            ),
                            center = Offset(88f, 30f),
                            radius = 18f,
                        ),
                        radius = 18f,
                        center = Offset(88f, 30f),
                    )
                    // Soft cast depth shadow behind white "P"
                    scale(scaleX = 0.84f, scaleY = 0.84f, pivot = Offset(60f, 64f)) {
                        drawPath(path = glyphPath, color = Color(0xFF002D7A).copy(alpha = 0.34f))
                    }
                    // Crisp glossy white "P"
                    scale(scaleX = 0.84f, scaleY = 0.84f, pivot = Offset(60f, 60f)) {
                        drawPath(
                            path = glyphPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White, Color(0xFFEAF4FF)),
                                startY = 34f,
                                endY = 96f,
                            ),
                        )
                    }
                }
            }
        }
    }
}

enum class PephanWordmarkSize {
    Sm,
    Md,
    Lg,
}

/**
 * Adaptive PEPHAN wordmark: bold rounded caps + theme spark dot.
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
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showMark) {
            PephanLogoMark(size = markSize, variant = variant)
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "PEPHAN",
                color = fg,
                fontSize = textSize,
                lineHeight = textSize,
                letterSpacing = textSize * 0.06f,
                fontWeight = FontWeight.Black,
                fontFamily = CN.fontRounded,
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .padding(bottom = (dotSize * 0.35f))
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(CN.spark),
            )
        }
    }
}
