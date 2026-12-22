package com.yjorimhdok.pephan.components.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Port 1:1 từ: artifacts/pephan/src/components/icons.tsx
 * Corner Nook Navigation & Core Icon Set — crisp rounded monochrome duotone SVGs.
 */

@Composable
internal fun rememberSvgPath(pathData: String): Path =
    remember(pathData) { PathParser().parsePathString(pathData).toPath() }

@Composable
internal fun Svg24Canvas(
    size: Dp = 24.dp,
    modifier: Modifier = Modifier,
    viewBoxSize: Float = 24f,
    useOffscreenMask: Boolean = false,
    onDraw: DrawScope.(scale: Float) -> Unit,
) {
    val baseModifier = modifier.size(size)
    val finalModifier = if (useOffscreenMask) {
        baseModifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    } else {
        baseModifier
    }
    Canvas(modifier = finalModifier) {
        val scale = this.size.minDimension / viewBoxSize
        withTransform({ scale(scale, scale, Offset.Zero) }) {
            onDraw(scale)
        }
    }
}

internal fun DrawScope.strokeRounded(
    path: Path,
    color: Color,
    strokeWidth: Float = 2.1f,
) {
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

internal fun DrawScope.drawDuotonePath(
    path: Path,
    color: Color,
    fillAlpha: Float,
    strokeWidth: Float = 2.1f,
) {
    drawPath(path = path, color = color.copy(alpha = color.alpha * fillAlpha))
    strokeRounded(path = path, color = color, strokeWidth = strokeWidth)
}

internal fun DrawScope.drawDuotoneRoundRect(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    rx: Float,
    color: Color,
    fillAlpha: Float,
    strokeWidth: Float = 2.1f,
) {
    drawRoundRect(
        color = color.copy(alpha = color.alpha * fillAlpha),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(rx, rx),
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(rx, rx),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

// ─── Nhà (House) ─────────────────────────────────────────────────────────────
@Composable
fun IconNha(
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
) {
    val body = rememberSvgPath("M3.5 10.6L12 3.5l8.5 7.1V19a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2v-8.4Z")
    val door = rememberSvgPath("M9.5 21v-5.2a2.5 2.5 0 0 1 5 0V21")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotonePath(body, tint, 0.14f, 2.1f)
        drawDuotonePath(door, tint, 0.22f, 2.1f)
    }
}

// ─── Người (Person) ───────────────────────────────────────────────────────────
@Composable
fun IconNguoi(
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
) {
    val shoulders = rememberSvgPath("M4.5 20a7.5 7.5 0 0 1 15 0")
    Svg24Canvas(size = size, modifier = modifier) {
        drawCircle(color = tint.copy(alpha = tint.alpha * 0.16f), radius = 4f, center = Offset(12f, 8f))
        drawCircle(color = tint, radius = 4f, center = Offset(12f, 8f), style = Stroke(2.1f))
        drawDuotonePath(shoulders, tint, 0.14f, 2.1f)
    }
}

// ─── Thêm người (Add Person) ──────────────────────────────────────────────────
@Composable
fun IconThemNguoi(
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
) {
    val shoulders = rememberSvgPath("M3 20a6.5 6.5 0 0 1 13 0")
    val plus = rememberSvgPath("M19 8v6M16 11h6")
    Svg24Canvas(size = size, modifier = modifier) {
        drawCircle(color = tint.copy(alpha = tint.alpha * 0.16f), radius = 3.6f, center = Offset(9.5f, 8.2f))
        drawCircle(color = tint, radius = 3.6f, center = Offset(9.5f, 8.2f), style = Stroke(2.1f))
        drawDuotonePath(shoulders, tint, 0.14f, 2.1f)
        strokeRounded(plus, tint, 2.2f)
    }
}

// ─── Thêm chủ (Add Owner / Person + Crown) ────────────────────────────────────
@Composable
fun IconThemChu(
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
) {
    val shoulders = rememberSvgPath("M3.5 20.5a7 7 0 0 1 14 0")
    val crown = rememberSvgPath("M15 8.5l1-3.2 2 1.6 2-1.8 1 3.4H15Z")
    Svg24Canvas(size = size, modifier = modifier) {
        drawCircle(color = tint.copy(alpha = tint.alpha * 0.16f), radius = 3.6f, center = Offset(10.5f, 9.2f))
        drawCircle(color = tint, radius = 3.6f, center = Offset(10.5f, 9.2f), style = Stroke(2.1f))
        drawDuotonePath(shoulders, tint, 0.14f, 2.1f)
        drawDuotonePath(crown, tint, 0.22f, 1.7f)
    }
}

// ─── Lịch sử (History Clock) ──────────────────────────────────────────────────
@Composable
fun IconLichSu(
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
) {
    val arc = rememberSvgPath("M3.8 12a8.2 8.2 0 1 0 2.4-5.8L4 8.4")
    val arrow = rememberSvgPath("M4 4.5v3.9h3.9")
    val hand = rememberSvgPath("M12 7.8v4.4l2.8 1.8")
    Svg24Canvas(size = size, modifier = modifier) {
        drawCircle(color = tint.copy(alpha = tint.alpha * 0.1f), radius = 8.5f, center = Offset(12f, 12f))
        strokeRounded(arc, tint, 2.1f)
        strokeRounded(arrow, tint, 2.1f)
        strokeRounded(hand, tint, 2.1f)
    }
}

// ─── Tính tổng (Bar Chart) ────────────────────────────────────────────────────
@Composable
fun IconTinhTong(
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
) {
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotoneRoundRect(3.5f, 13.5f, 4.2f, 7f, 1.6f, tint, 0.16f, 2.1f)
        drawDuotoneRoundRect(9.9f, 8.5f, 4.2f, 12f, 1.6f, tint, 0.2f, 2.1f)
        drawDuotoneRoundRect(16.3f, 4f, 4.2f, 16.5f, 1.6f, tint, 0.9f, 2.1f)
    }
}

// ─── Menu ─────────────────────────────────────────────────────────────────────
@Composable
fun IconMenu(
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
) {
    val p1 = rememberSvgPath("M4.5 7h15")
    val p2 = rememberSvgPath("M4.5 12h15")
    val p3 = rememberSvgPath("M4.5 17h10.5")
    Svg24Canvas(size = size, modifier = modifier) {
        strokeRounded(p1, tint, 2.3f)
        strokeRounded(p2, tint, 2.3f)
        strokeRounded(p3, tint, 2.3f)
    }
}

// ─── Hôm nay (Today Calendar) ────────────────────────────────────────────────
@Composable
fun IconHomNay(
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
) {
    val line = rememberSvgPath("M3.5 9.8h17")
    val rings = rememberSvgPath("M8.5 3.2v3.3M15.5 3.2v3.3")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotoneRoundRect(3.5f, 5f, 17f, 15.5f, 3.2f, tint, 0.12f, 2.1f)
        strokeRounded(line, tint, 2.1f)
        strokeRounded(rings, tint, 2.1f)
        drawCircle(color = tint, radius = 2.2f, center = Offset(12f, 15f))
    }
}

// ─── Lịch (Calendar with grid dots) ──────────────────────────────────────────
@Composable
fun IconLich(
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
) {
    Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
        drawRoundRect(tint, Offset(7.2f, 2.8f), Size(2.5f, 4.2f), CornerRadius(1.25f, 1.25f))
        drawRoundRect(tint, Offset(14.3f, 2.8f), Size(2.5f, 4.2f), CornerRadius(1.25f, 1.25f))
        drawRoundRect(tint, Offset(3.2f, 5f), Size(17.6f, 16f), CornerRadius(4f, 4f))
        // Knock-out mask
        drawRect(Color.Transparent, Offset(2.5f, 9.2f), Size(19f, 1.5f), blendMode = BlendMode.Clear)
        listOf(8.2f, 12f, 15.8f).forEach { cx ->
            drawCircle(Color.Transparent, 1.25f, Offset(cx, 14f), blendMode = BlendMode.Clear)
            drawCircle(Color.Transparent, 1.25f, Offset(cx, 17.6f), blendMode = BlendMode.Clear)
        }
    }
}

// ─── Khoán (Harvest basket) ───────────────────────────────────────────────────
@Composable
fun IconKhoan(
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
) {
    val handle = rememberSvgPath("M7.5 11.5C7.5 6.8 16.5 6.8 16.5 11.5")
    val weave = rememberSvgPath("M4.2 15.8h15.6")
    Svg24Canvas(size = size, modifier = modifier) {
        strokeRounded(handle, tint, 2.1f)
        drawDuotoneRoundRect(3.8f, 11.5f, 16.4f, 8.5f, 2.8f, tint, 0.16f, 2.1f)
        strokeRounded(weave, tint.copy(alpha = tint.alpha * 0.55f), 2.1f)
    }
}

// ─── Lịch (Calendar with check) ──────────────────────────────────────────────
@Composable
fun IconLichCheck(
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
) {
    val line = rememberSvgPath("M3.5 9.8h17")
    val rings = rememberSvgPath("M8.5 3.2v3.3M15.5 3.2v3.3")
    val check = rememberSvgPath("M8.6 15.2l2.3 2.3 4.5-4.5")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotoneRoundRect(3.5f, 5f, 17f, 15.5f, 3.2f, tint, 0.12f, 2.1f)
        strokeRounded(line, tint, 2.1f)
        strokeRounded(rings, tint, 2.1f)
        strokeRounded(check, tint, 2.2f)
    }
}
