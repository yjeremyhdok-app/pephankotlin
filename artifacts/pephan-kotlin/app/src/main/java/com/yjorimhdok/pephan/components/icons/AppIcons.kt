package com.yjorimhdok.pephan.components.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yjorimhdok.pephan.theme.AppDesignStyle
import com.yjorimhdok.pephan.theme.CN

/**
 * Adaptive Icon System for PEPHAN across 4 distinct visual languages:
 * - Corner Nook: Chunky rounded monochrome duotone with Tomato spark accents
 * - Ribbon Relief: Bold cartographic technical outline icons with amber/poppy accents
 * - Airmail Perf: Sharp Swiss editorial monoline postage icons with vermilion/ultramarine accents
 * - iOS Liquid Glass: Airy SF Symbols-inspired hierarchical rounded icons with soft translucent fills
 */

@Composable
fun IcoDevCode(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val lines = rememberSvgPath("M9 10l-2.5 2 2.5 2M15 10l2.5 2-2.5 2M13 9.2l-2 5.6")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotoneRoundRect(3f, 4.5f, 18f, 15f, 3.2f, tint, 0.12f, 2f)
        strokeRounded(lines, tint, 2f)
    }
}

@Composable
fun IcoNguoi(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val body = rememberSvgPath("M4.2 20.2C4.2 16.05 7.69 13 12 13C16.31 13 19.8 16.05 19.8 20.2C19.8 20.64 19.44 21 19 21H5C4.56 21 4.2 20.64 4.2 20.2Z")
    Svg24Canvas(size = size, modifier = modifier) {
        drawCircle(tint, 4.3f, Offset(12f, 8.1f))
        drawPath(body, tint)
    }
}

@Composable
fun IcoThemNguoi(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val body = rememberSvgPath("M2.6 20.2C2.6 16.2 5.7 13.2 9.6 13.2C13.5 13.2 16.6 16.2 16.6 20.2C16.6 20.64 16.24 21 15.8 21H3.4C2.96 21 2.6 20.64 2.6 20.2Z")
    val plus = rememberSvgPath("M18.8 7.6v6M15.8 10.6h6")
    Svg24Canvas(size = size, modifier = modifier) {
        drawCircle(tint, 4.1f, Offset(9.6f, 8.2f))
        drawPath(body, tint)
        strokeRounded(plus, tint, 2.6f)
    }
}

@Composable
fun IcoThemChu(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val spark = CN.spark
    val body = rememberSvgPath("M3.2 20.4C3.2 16.6 6.3 13.8 10.2 13.8C14.1 13.8 17.2 16.6 17.2 20.4C17.2 20.73 16.93 21 16.6 21H3.8C3.47 21 3.2 20.73 3.2 20.4Z")
    val crown = rememberSvgPath("M14.4 7.2L15.4 4.2L17.4 6.1L19.4 3.6L21.2 6.8V10H14.4V7.2Z")
    Svg24Canvas(size = size, modifier = modifier) {
        drawCircle(tint, 4f, Offset(10.2f, 9.4f))
        drawPath(body, tint)
        drawPath(crown, spark)
    }
}

@Composable
fun IcoCaiDat(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val spark = CN.spark
    when (style) {
        AppDesignStyle.CornerNook -> {
            Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
                drawCircle(tint, 7.5f, Offset(12f, 12f))
                listOf(0f, 45f, 90f, 135f).forEach { deg ->
                    rotate(deg, Offset(12f, 12f)) {
                        drawRoundRect(tint, Offset(9.6f, 2.2f), Size(4.8f, 19.6f), CornerRadius(1.9f, 1.9f))
                    }
                }
                drawCircle(Color.Transparent, 3.4f, Offset(12f, 12f), blendMode = BlendMode.Clear)
            }
        }
        AppDesignStyle.RibbonRelief -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint, 6.4f, Offset(12f, 12f), style = Stroke(2.2f))
                drawCircle(spark, 2.2f, Offset(12f, 12f))
                for (i in 0 until 8) {
                    rotate(i * 45f, Offset(12f, 12f)) {
                        drawLine(tint, Offset(12f, 2.4f), Offset(12f, 5.2f), 2.2f, StrokeCap.Round)
                    }
                }
            }
        }
        AppDesignStyle.AirmailPerf -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawRoundRect(tint, Offset(3.5f, 3.5f), Size(17f, 17f), CornerRadius(3.5f, 3.5f), style = Stroke(1.8f))
                drawCircle(tint, 4.4f, Offset(12f, 12f), style = Stroke(1.8f))
                drawCircle(spark, 1.6f, Offset(12f, 12f))
                listOf(0f, 90f, 180f, 270f).forEach { deg ->
                    rotate(deg, Offset(12f, 12f)) {
                        drawLine(tint, Offset(12f, 5.8f), Offset(12f, 7.6f), 1.8f, StrokeCap.Square)
                    }
                }
            }
        }
        AppDesignStyle.IosGlass -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint.copy(alpha = tint.alpha * 0.14f), 6.5f, Offset(12f, 12f))
                drawCircle(tint, 6.3f, Offset(12f, 12f), style = Stroke(1.75f))
                drawCircle(tint, 2.8f, Offset(12f, 12f), style = Stroke(1.75f))
                for (i in 0 until 8) {
                    rotate(i * 45f, Offset(12f, 12f)) {
                        drawLine(tint, Offset(12f, 2.8f), Offset(12f, 5.4f), 1.9f, StrokeCap.Round)
                    }
                }
            }
        }
    }
}

@Composable
fun IcoThongTin(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val spark = CN.spark
    when (style) {
        AppDesignStyle.CornerNook -> {
            Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
                drawCircle(tint, 9.4f, Offset(12f, 12f))
                drawCircle(Color.Transparent, 1.45f, Offset(12f, 7.9f), blendMode = BlendMode.Clear)
                drawRoundRect(Color.Transparent, Offset(10.7f, 11f), Size(2.6f, 5.8f), CornerRadius(1.3f, 1.3f), blendMode = BlendMode.Clear)
            }
        }
        AppDesignStyle.RibbonRelief -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint, 8.8f, Offset(12f, 12f), style = Stroke(2.1f))
                drawCircle(spark, 1.4f, Offset(12f, 7.8f))
                drawLine(tint, Offset(12f, 11.2f), Offset(12f, 16.5f), 2.3f, StrokeCap.Round)
            }
        }
        AppDesignStyle.AirmailPerf -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawRoundRect(tint, Offset(3.5f, 3.5f), Size(17f, 17f), CornerRadius(3.5f, 3.5f), style = Stroke(1.8f))
                drawCircle(spark, 1.35f, Offset(12f, 8.1f))
                drawLine(tint, Offset(12f, 11.2f), Offset(12f, 16.4f), 2f, StrokeCap.Square)
            }
        }
        AppDesignStyle.IosGlass -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint.copy(alpha = tint.alpha * 0.14f), 9.2f, Offset(12f, 12f))
                drawCircle(tint, 9.0f, Offset(12f, 12f), style = Stroke(1.75f))
                drawCircle(tint, 1.25f, Offset(12f, 8f))
                drawLine(tint, Offset(12f, 11.2f), Offset(12f, 16.2f), 1.9f, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun IcoBaoMat(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val shield = rememberSvgPath("M12 2.8l7.4 2.8c.55.21.9.74.9 1.32v4.95c0 4.65-3.15 8.2-7.82 9.48a1.85 1.85 0 0 1-.96 0C6.85 20.07 3.7 16.52 3.7 11.87V6.92c0-.58.35-1.11.9-1.32L12 2.8Z")
    val check = rememberSvgPath("M8.8 11.9l2.2 2.2 4.3-4.3")
    when (style) {
        AppDesignStyle.CornerNook -> Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
            drawPath(shield, tint)
            drawPath(check, Color.Transparent, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
        }
        AppDesignStyle.RibbonRelief, AppDesignStyle.AirmailPerf, AppDesignStyle.IosGlass -> {
            val w = if (style == AppDesignStyle.AirmailPerf) 1.8f else 1.9f
            val checkColor = if (style == AppDesignStyle.RibbonRelief) CN.spark else tint
            Svg24Canvas(size = size, modifier = modifier) {
                drawPath(shield, tint.copy(alpha = tint.alpha * if (style == AppDesignStyle.IosGlass) 0.16f else 0.10f))
                strokeRounded(shield, tint, w)
                strokeRounded(check, checkColor, w + 0.15f)
            }
        }
    }
}

@Composable
fun IcoBaomatOff(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val shield = rememberSvgPath("M12 2.8l7.4 2.8c.55.21.9.74.9 1.32v4.95c0 4.65-3.15 8.2-7.82 9.48a1.85 1.85 0 0 1-.96 0C6.85 20.07 3.7 16.52 3.7 11.87V6.92c0-.58.35-1.11.9-1.32L12 2.8Z")
    val slashMask = rememberSvgPath("M3.2 3.2L20.8 20.8")
    val slash = rememberSvgPath("M4.2 4.2L19.8 19.8")
    Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
        drawPath(shield, tint)
        drawPath(slashMask, Color.Transparent, style = Stroke(4.4f, cap = StrokeCap.Round), blendMode = BlendMode.Clear)
        strokeRounded(slash, tint, 2.4f)
    }
}

@Composable
fun IcoLichSu(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val arc = rememberSvgPath("M3.8 12a8.2 8.2 0 1 0 2.4-5.8L4 8.4")
    val arrow = rememberSvgPath("M4 4.5v3.9h3.9")
    val hand = rememberSvgPath("M12 7.8v4.4l2.8 1.8")
    Svg24Canvas(size = size, modifier = modifier) {
        drawCircle(tint.copy(alpha = tint.alpha * 0.1f), 8.5f, Offset(12f, 12f))
        strokeRounded(arc, tint, 2f)
        strokeRounded(arrow, tint, 2f)
        strokeRounded(hand, tint, 2f)
    }
}

@Composable
fun IcoTinhTong(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotoneRoundRect(3.5f, 13.5f, 4.2f, 7f, 1.6f, tint, 0.16f, 2f)
        drawDuotoneRoundRect(9.9f, 8.5f, 4.2f, 12f, 1.6f, tint, 0.22f, 2f)
        drawDuotoneRoundRect(16.3f, 4f, 4.2f, 16.5f, 1.6f, tint, 0.85f, 2f)
    }
}

@Composable
fun IcoNha(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val body = rememberSvgPath("M3.5 10.6L12 3.5l8.5 7.1V19a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2v-8.4Z")
    val door = rememberSvgPath("M9.5 21v-5.2a2.5 2.5 0 0 1 5 0V21")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotonePath(body, tint, 0.14f, 2f)
        drawDuotonePath(door, tint, 0.2f, 2f)
    }
}

@Composable
fun IcoMenu(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val lines = rememberSvgPath("M4.5 7h15M4.5 12h15M4.5 17h10.5")
    Svg24Canvas(size = size, modifier = modifier) {
        strokeRounded(lines, tint, 2.2f)
    }
}

@Composable
fun IcoHomNay(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val line = rememberSvgPath("M3.5 9.8h17")
    val rings = rememberSvgPath("M8.5 3.2v3.3M15.5 3.2v3.3")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotoneRoundRect(3.5f, 5f, 17f, 15.5f, 3.2f, tint, 0.12f, 2f)
        strokeRounded(line, tint, 2f)
        strokeRounded(rings, tint, 2f)
        drawCircle(tint, 2.2f, Offset(12f, 15f))
    }
}

@Composable
fun IcoLich(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    IconLich(size = size, tint = tint, modifier = modifier)
}

@Composable
fun IcoXuatDuLieu(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val w = when (CN.style) {
        AppDesignStyle.CornerNook -> 2.8f
        AppDesignStyle.RibbonRelief -> 2.25f
        AppDesignStyle.AirmailPerf -> 1.85f
        AppDesignStyle.IosGlass -> 1.9f
    }
    val tray = rememberSvgPath("M4.6 13.8v3.1c0 2.05 1.65 3.7 3.7 3.7h7.4c2.05 0 3.7-1.65 3.7-3.7v-3.1")
    val arrow = rememberSvgPath("M12 14.5V5.2M7.8 9L12 4.8 16.2 9")
    Svg24Canvas(size = size, modifier = modifier) {
        strokeRounded(tray, tint, w)
        strokeRounded(arrow, tint, w)
    }
}

@Composable
fun IcoNhapDuLieu(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val w = when (CN.style) {
        AppDesignStyle.CornerNook -> 2.8f
        AppDesignStyle.RibbonRelief -> 2.25f
        AppDesignStyle.AirmailPerf -> 1.85f
        AppDesignStyle.IosGlass -> 1.9f
    }
    val tray = rememberSvgPath("M4.6 13.8v3.1c0 2.05 1.65 3.7 3.7 3.7h7.4c2.05 0 3.7-1.65 3.7-3.7v-3.1")
    val arrow = rememberSvgPath("M12 4.8v9.3M7.8 10.6L12 14.8l4.2-4.2")
    Svg24Canvas(size = size, modifier = modifier) {
        strokeRounded(tray, tint, w)
        strokeRounded(arrow, tint, w)
    }
}

@Composable
fun IcoCongViec(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val handle = rememberSvgPath("M8.6 7.8V5.6C8.6 4.495 9.495 3.6 10.6 3.6H13.4C14.505 3.6 15.4 4.495 15.4 5.6V7.8")
    when (style) {
        AppDesignStyle.CornerNook -> Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
            strokeRounded(handle, tint, 2.6f)
            drawRoundRect(tint, Offset(2.8f, 7.2f), Size(18.4f, 13.2f), CornerRadius(3.8f, 3.8f))
            drawRect(Color.Transparent, Offset(2.2f, 11.6f), Size(19.6f, 1.5f), blendMode = BlendMode.Clear)
            drawRoundRect(Color.Transparent, Offset(9.6f, 10.6f), Size(4.8f, 3.5f), CornerRadius(1.2f, 1.2f), blendMode = BlendMode.Clear)
            drawRoundRect(tint, Offset(10.5f, 11.5f), Size(3f, 1.8f), CornerRadius(0.8f, 0.8f))
        }
        AppDesignStyle.RibbonRelief, AppDesignStyle.AirmailPerf, AppDesignStyle.IosGlass -> {
            val w = if (style == AppDesignStyle.AirmailPerf) 1.8f else 1.9f
            val r = if (style == AppDesignStyle.AirmailPerf) 2.2f else 3.4f
            val claspColor = if (style == AppDesignStyle.RibbonRelief) CN.spark else tint
            Svg24Canvas(size = size, modifier = modifier) {
                strokeRounded(handle, tint, w)
                drawDuotoneRoundRect(3.2f, 7.5f, 17.6f, 12.6f, r, tint, if (style == AppDesignStyle.IosGlass) 0.16f else 0.10f, w)
                drawLine(tint, Offset(3.2f, 12.4f), Offset(20.8f, 12.4f), w * 0.85f)
                drawRoundRect(claspColor, Offset(10.4f, 11.2f), Size(3.2f, 2.4f), CornerRadius(0.8f, 0.8f))
            }
        }
    }
}

@Composable
fun IcoKetHop(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
        drawCircle(tint.copy(alpha = tint.alpha * 0.48f), 5.9f, Offset(15.4f, 12f))
        drawCircle(Color.Transparent, 7.2f, Offset(8.6f, 12f), blendMode = BlendMode.Clear)
        drawCircle(tint, 5.9f, Offset(8.6f, 12f))
    }
}

@Composable
fun IcoKhoa(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val shackle = rememberSvgPath("M8.1 10.5V7.7a3.9 3.9 0 0 1 7.8 0v2.8")
    when (style) {
        AppDesignStyle.CornerNook -> Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
            strokeRounded(shackle, tint, 2.7f)
            drawRoundRect(tint, Offset(4.5f, 10.2f), Size(15f, 10.8f), CornerRadius(3.8f, 3.8f))
            drawCircle(Color.Transparent, 1.75f, Offset(12f, 14.7f), blendMode = BlendMode.Clear)
            drawRoundRect(Color.Transparent, Offset(11f, 15.3f), Size(2f, 2.8f), CornerRadius(1f, 1f), blendMode = BlendMode.Clear)
        }
        AppDesignStyle.RibbonRelief, AppDesignStyle.AirmailPerf, AppDesignStyle.IosGlass -> {
            val w = if (style == AppDesignStyle.AirmailPerf) 1.8f else 1.9f
            val r = if (style == AppDesignStyle.AirmailPerf) 2.2f else 3.6f
            Svg24Canvas(size = size, modifier = modifier) {
                strokeRounded(shackle, tint, w)
                drawDuotoneRoundRect(4.8f, 10.4f, 14.4f, 10.2f, r, tint, if (style == AppDesignStyle.IosGlass) 0.16f else 0.10f, w)
                drawCircle(tint, 1.55f, Offset(12f, 14.8f))
                drawLine(tint, Offset(12f, 15.4f), Offset(12f, 17.6f), 1.6f, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun IcoMatTroi(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val spark = CN.spark
    val rays = rememberSvgPath("M12 2.8v2.2M12 19v2.2M2.8 12H5M19 12h2.2M5.5 5.5l1.5 1.5M17 17l1.5 1.5M18.5 5.5L17 7M7 17l-1.5 1.5")
    when (style) {
        AppDesignStyle.CornerNook -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint.copy(alpha = tint.alpha * 0.18f), 4.2f, Offset(12f, 12f))
                drawCircle(tint, 4.2f, Offset(12f, 12f), style = Stroke(2f))
                strokeRounded(rays, tint, 2f)
            }
        }
        AppDesignStyle.RibbonRelief -> {
            val ribbonLow = CN.ribbonLow
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(ribbonLow.copy(alpha = 0.25f), 5.0f, Offset(12f, 12f))
                drawCircle(tint, 4.2f, Offset(12f, 12f), style = Stroke(2.2f))
                strokeRounded(rays, tint, 2.2f)
                drawCircle(spark, 1.3f, Offset(12f, 12f))
            }
        }
        AppDesignStyle.AirmailPerf -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint, 4.4f, Offset(12f, 12f), style = Stroke(1.8f))
                strokeRounded(rays, tint, 1.75f)
            }
        }
        AppDesignStyle.IosGlass -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint.copy(alpha = tint.alpha * 0.16f), 4.5f, Offset(12f, 12f))
                drawCircle(tint, 4.4f, Offset(12f, 12f), style = Stroke(1.75f))
                strokeRounded(rays, tint, 1.85f)
            }
        }
    }
}

@Composable
fun IcoMatTrang(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val moon = rememberSvgPath("M20.3 14.35A8.6 8.6 0 1 1 9.65 3.7a.85.85 0 0 1 1.03 1.06 6.65 6.65 0 0 0 8.56 8.56.85.85 0 0 1 1.06 1.03Z")
    when (style) {
        AppDesignStyle.CornerNook -> {
            Svg24Canvas(size = size, modifier = modifier) { drawPath(moon, tint) }
        }
        AppDesignStyle.RibbonRelief -> {
            val starColor = CN.ribbonLow
            Svg24Canvas(size = size, modifier = modifier) {
                strokeRounded(moon, tint, 2.15f)
                drawCircle(starColor, 1.5f, Offset(17.5f, 6.2f))
            }
        }
        AppDesignStyle.AirmailPerf -> {
            val starColor = CN.spark
            Svg24Canvas(size = size, modifier = modifier) {
                drawPath(moon, tint.copy(alpha = tint.alpha * 0.12f))
                strokeRounded(moon, tint, 1.8f)
                drawCircle(starColor, 1.25f, Offset(17.6f, 6.4f))
            }
        }
        AppDesignStyle.IosGlass -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawPath(moon, tint.copy(alpha = tint.alpha * 0.22f))
                strokeRounded(moon, tint, 1.75f)
            }
        }
    }
}

@Composable
fun IcoMauSac(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val palette = rememberSvgPath("M12 3.2a8.8 8.8 0 1 0 0 17.6c1.2 0 2-.8 2-1.8 0-.5-.2-1-.5-1.3-.3-.4-.5-.8-.5-1.3 0-1 .8-1.8 1.9-1.8h2.2a3.7 3.7 0 0 0 3.7-3.7c0-4.3-4-7.7-8.8-7.7Z")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotonePath(palette, tint, 0.12f, 2f)
        drawCircle(tint, 1.2f, Offset(8f, 11f))
        drawCircle(tint, 1.2f, Offset(10.8f, 7.8f))
        drawCircle(tint, 1.2f, Offset(15.2f, 8.6f))
    }
}

@Composable
fun IcoCayNong(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val rightLeaf = rememberSvgPath("M12 12.2C12 7.2 15.8 3.6 20.4 3.6C20.4 8.6 16.6 12.2 12 12.2Z")
    val leftLeaf = rememberSvgPath("M12 14.6C12 10.4 8.6 7.4 4.2 7.4C4.2 11.6 7.6 14.6 12 14.6Z")
    Svg24Canvas(size = size, modifier = modifier) {
        drawRoundRect(tint, Offset(10.75f, 10.5f), Size(2.5f, 10.2f), CornerRadius(1.25f, 1.25f))
        drawPath(rightLeaf, tint)
        drawPath(leftLeaf, tint.copy(alpha = tint.alpha * 0.55f))
    }
}

@Composable
fun IcoViTri(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val pin = rememberSvgPath("M12 21s6.5-5.8 6.5-10.8a6.5 6.5 0 1 0-13 0C5.5 15.2 12 21 12 21Z")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotonePath(pin, tint, 0.14f, 2f)
        drawCircle(tint.copy(alpha = tint.alpha * 0.28f), 2.3f, Offset(12f, 10f))
        drawCircle(tint, 2.3f, Offset(12f, 10f), style = Stroke(2f))
    }
}

@Composable
fun IcoDollar(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val sym = rememberSvgPath("M12 6.3v11.4M14.7 9.3c0-1.15-1.15-1.95-2.7-1.95s-2.7.75-2.7 1.9c0 1.25 1.05 1.72 2.7 2.15 1.65.43 2.7.95 2.7 2.25 0 1.2-1.15 2-2.7 2s-2.7-.8-2.7-1.95")
    when (style) {
        AppDesignStyle.CornerNook -> {
            Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
                drawCircle(tint, 9.5f, Offset(12f, 12f))
                drawPath(sym, Color.Transparent, style = Stroke(2.05f, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
            }
        }
        AppDesignStyle.RibbonRelief -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint, 9f, Offset(12f, 12f), style = Stroke(2.1f))
                strokeRounded(sym, tint, 2f)
            }
        }
        AppDesignStyle.AirmailPerf -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawRoundRect(tint, Offset(3.5f, 3.5f), Size(17f, 17f), CornerRadius(3.5f, 3.5f), style = Stroke(1.8f))
                strokeRounded(sym, tint, 1.85f)
            }
        }
        AppDesignStyle.IosGlass -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint.copy(alpha = tint.alpha * 0.14f), 9.2f, Offset(12f, 12f))
                drawCircle(tint, 9.0f, Offset(12f, 12f), style = Stroke(1.7f))
                strokeRounded(sym, tint, 1.8f)
            }
        }
    }
}

@Composable
fun IcoDockSun(size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    when (style) {
        AppDesignStyle.CornerNook -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint, 4.6f, Offset(12f, 12f))
                drawRoundRect(tint, Offset(10.8f, 2.2f), Size(2.4f, 3.2f), CornerRadius(1.2f, 1.2f))
                drawRoundRect(tint, Offset(10.8f, 18.6f), Size(2.4f, 3.2f), CornerRadius(1.2f, 1.2f))
                drawRoundRect(tint, Offset(2.2f, 10.8f), Size(3.2f, 2.4f), CornerRadius(1.2f, 1.2f))
                drawRoundRect(tint, Offset(18.6f, 10.8f), Size(3.2f, 2.4f), CornerRadius(1.2f, 1.2f))
                rotate(-45f, Offset(5.8f, 6.5f)) { drawRoundRect(tint, Offset(4.6f, 4.9f), Size(2.4f, 3.2f), CornerRadius(1.2f, 1.2f)) }
                rotate(-45f, Offset(18.2f, 17.5f)) { drawRoundRect(tint, Offset(17f, 15.9f), Size(2.4f, 3.2f), CornerRadius(1.2f, 1.2f)) }
                rotate(-45f, Offset(17.5f, 5.8f)) { drawRoundRect(tint, Offset(15.9f, 4.6f), Size(3.2f, 2.4f), CornerRadius(1.2f, 1.2f)) }
                rotate(-45f, Offset(6.5f, 18.2f)) { drawRoundRect(tint, Offset(4.9f, 17f), Size(3.2f, 2.4f), CornerRadius(1.2f, 1.2f)) }
            }
        }
        AppDesignStyle.RibbonRelief -> {
            // Topographic sunrise over twin mountain ridge
            val ridge = rememberSvgPath("M3 18.2L8.8 12.2L12.6 15.8L16.2 11.4L21 18.2")
            val sunArc = rememberSvgPath("M7.6 12.2A4.4 4.4 0 0 1 16.4 12.2")
            Svg24Canvas(size = size, modifier = modifier) {
                drawLine(tint, Offset(12f, 3.4f), Offset(12f, 5.6f), 2.1f, StrokeCap.Round)
                drawLine(tint, Offset(6.2f, 5.8f), Offset(7.6f, 7.2f), 2.0f, StrokeCap.Round)
                drawLine(tint, Offset(17.8f, 5.8f), Offset(16.4f, 7.2f), 2.0f, StrokeCap.Round)
                drawPath(sunArc, tint.copy(alpha = tint.alpha * 0.28f))
                strokeRounded(sunArc, tint, 2.1f)
                strokeRounded(ridge, tint, 2.2f)
                drawLine(tint, Offset(3f, 19.6f), Offset(21f, 19.6f), 1.8f, StrokeCap.Round)
            }
        }
        AppDesignStyle.AirmailPerf -> {
            // Sharp Swiss editorial compass sun inside framed stamp outline
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint, 4.2f, Offset(12f, 12f), style = Stroke(1.9f))
                drawCircle(tint, 1.4f, Offset(12f, 12f))
                for (i in 0 until 8) {
                    rotate(i * 45f, Offset(12f, 12f)) {
                        val yEnd = if (i % 2 == 0) 5.8f else 6.8f
                        drawLine(tint, Offset(12f, 2.8f), Offset(12f, yEnd), 1.8f, StrokeCap.Square)
                    }
                }
            }
        }
        AppDesignStyle.IosGlass -> {
            // Authentic SF Symbols sun.max hierarchical style
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint.copy(alpha = tint.alpha * 0.20f), 4.6f, Offset(12f, 12f))
                drawCircle(tint, 4.4f, Offset(12f, 12f), style = Stroke(1.85f))
                for (i in 0 until 8) {
                    rotate(i * 45f, Offset(12f, 12f)) {
                        drawLine(tint, Offset(12f, 2.8f), Offset(12f, 5.2f), 1.95f, StrokeCap.Round)
                    }
                }
            }
        }
    }
}

@Composable
fun IcoDockClock(size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val hands = rememberSvgPath("M12 7.2v5l3.2 2")
    when (style) {
        AppDesignStyle.CornerNook -> {
            Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
                drawCircle(tint, 9.3f, Offset(12f, 12f))
                drawPath(hands, Color.Transparent, style = Stroke(2.25f, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
            }
        }
        AppDesignStyle.RibbonRelief -> {
            // Survey chronometer stopwatch ring
            Svg24Canvas(size = size, modifier = modifier) {
                drawLine(tint, Offset(9.5f, 2.8f), Offset(14.5f, 2.8f), 2.1f, StrokeCap.Round)
                drawLine(tint, Offset(12f, 2.8f), Offset(12f, 4.8f), 2.0f, StrokeCap.Round)
                drawCircle(tint.copy(alpha = tint.alpha * 0.14f), 8.2f, Offset(12f, 13f))
                drawCircle(tint, 8.2f, Offset(12f, 13f), style = Stroke(2.1f))
                strokeRounded(hands, tint, 2.1f)
            }
        }
        AppDesignStyle.AirmailPerf -> {
            // Crisp Swiss rounded-square postal clock
            Svg24Canvas(size = size, modifier = modifier) {
                drawRoundRect(tint.copy(alpha = tint.alpha * 0.08f), Offset(3.4f, 3.4f), Size(17.2f, 17.2f), CornerRadius(4.2f, 4.2f))
                drawRoundRect(tint, Offset(3.4f, 3.4f), Size(17.2f, 17.2f), CornerRadius(4.2f, 4.2f), style = Stroke(1.85f))
                strokeRounded(hands, tint, 1.9f)
                drawCircle(tint, 1.3f, Offset(12f, 12.2f))
            }
        }
        AppDesignStyle.IosGlass -> {
            // Authentic SF Symbols clock hierarchical style
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint.copy(alpha = tint.alpha * 0.16f), 9.0f, Offset(12f, 12f))
                drawCircle(tint, 8.8f, Offset(12f, 12f), style = Stroke(1.85f))
                strokeRounded(hands, tint, 1.9f)
            }
        }
    }
}

@Composable
fun IcoDockBars(size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    when (style) {
        AppDesignStyle.CornerNook -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawRoundRect(tint, Offset(3.2f, 12.6f), Size(4.4f, 8f), CornerRadius(2f, 2f))
                drawRoundRect(tint, Offset(9.8f, 3.4f), Size(4.4f, 17.2f), CornerRadius(2f, 2f))
                drawRoundRect(tint, Offset(16.4f, 8.4f), Size(4.4f, 12.2f), CornerRadius(2f, 2f))
            }
        }
        AppDesignStyle.RibbonRelief -> {
            // Topographic elevation chart with baseline
            Svg24Canvas(size = size, modifier = modifier) {
                drawLine(tint, Offset(3f, 20f), Offset(21f, 20f), 2.0f, StrokeCap.Round)
                drawRoundRect(tint.copy(alpha = tint.alpha * 0.25f), Offset(3.6f, 12f), Size(4f, 8f), CornerRadius(1.4f, 1.4f))
                drawRoundRect(tint, Offset(3.6f, 12f), Size(4f, 8f), CornerRadius(1.4f, 1.4f), style = Stroke(1.9f))
                drawRoundRect(tint, Offset(10f, 4.4f), Size(4f, 15.6f), CornerRadius(1.4f, 1.4f))
                drawRoundRect(tint.copy(alpha = tint.alpha * 0.25f), Offset(16.4f, 8.8f), Size(4f, 11.2f), CornerRadius(1.4f, 1.4f))
                drawRoundRect(tint, Offset(16.4f, 8.8f), Size(4f, 11.2f), CornerRadius(1.4f, 1.4f), style = Stroke(1.9f))
            }
        }
        AppDesignStyle.AirmailPerf -> {
            // Crisp Swiss ledger bar chart with flat caps
            Svg24Canvas(size = size, modifier = modifier) {
                drawLine(tint, Offset(2.8f, 20f), Offset(21.2f, 20f), 1.85f, StrokeCap.Square)
                drawRect(tint.copy(alpha = tint.alpha * 0.22f), Offset(3.8f, 12f), Size(3.8f, 8f))
                drawRect(tint, Offset(3.8f, 12f), Size(3.8f, 8f), style = Stroke(1.65f))
                drawRect(tint, Offset(10.1f, 4.2f), Size(3.8f, 15.8f))
                drawRect(tint.copy(alpha = tint.alpha * 0.22f), Offset(16.4f, 8.8f), Size(3.8f, 11.2f))
                drawRect(tint, Offset(16.4f, 8.8f), Size(3.8f, 11.2f), style = Stroke(1.65f))
            }
        }
        AppDesignStyle.IosGlass -> {
            // Authentic SF Symbols chart.bar.xaxis style
            Svg24Canvas(size = size, modifier = modifier) {
                drawLine(tint.copy(alpha = tint.alpha * 0.45f), Offset(3f, 20f), Offset(21f, 20f), 1.6f, StrokeCap.Round)
                drawRoundRect(tint.copy(alpha = tint.alpha * 0.32f), Offset(3.6f, 11.8f), Size(4.2f, 6.2f), CornerRadius(1.5f, 1.5f))
                drawRoundRect(tint, Offset(9.9f, 4.2f), Size(4.2f, 13.8f), CornerRadius(1.5f, 1.5f))
                drawRoundRect(tint.copy(alpha = tint.alpha * 0.62f), Offset(16.2f, 8.2f), Size(4.2f, 9.8f), CornerRadius(1.5f, 1.5f))
            }
        }
    }
}

@Composable
fun IcoDockWallet(size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val flap = rememberSvgPath("M5.6 6.8L16.3 4.2C17.5 3.9 18.6 4.7 18.9 5.9L19.1 6.8H5.6Z")
    when (style) {
        AppDesignStyle.CornerNook -> {
            Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
                drawPath(flap, tint.copy(alpha = tint.alpha * 0.5f))
                drawRoundRect(tint, Offset(2.8f, 6.8f), Size(18.4f, 13.2f), CornerRadius(3.8f, 3.8f))
                drawRoundRect(Color.Transparent, Offset(14.6f, 11.2f), Size(6.8f, 4.2f), CornerRadius(2.1f, 2.1f), blendMode = BlendMode.Clear)
                drawCircle(tint, 1.15f, Offset(16.8f, 13.3f))
            }
        }
        AppDesignStyle.RibbonRelief -> {
            // Trail stitched outdoor wallet outline
            Svg24Canvas(size = size, modifier = modifier) {
                drawRoundRect(tint.copy(alpha = tint.alpha * 0.14f), Offset(3.0f, 6.2f), Size(18f, 13f), CornerRadius(3.4f, 3.4f))
                drawRoundRect(tint, Offset(3.0f, 6.2f), Size(18f, 13f), CornerRadius(3.4f, 3.4f), style = Stroke(2.1f))
                drawRoundRect(tint, Offset(14.2f, 10.6f), Size(6.8f, 4.2f), CornerRadius(2.0f, 2.0f), style = Stroke(1.9f))
                drawCircle(tint, 1.1f, Offset(16.6f, 12.7f))
                drawLine(tint.copy(alpha = tint.alpha * 0.55f), Offset(6f, 9.2f), Offset(11.6f, 9.2f), 1.6f, StrokeCap.Round)
            }
        }
        AppDesignStyle.AirmailPerf -> {
            // Sharp Swiss airmail ledger envelope/wallet
            val env = rememberSvgPath("M3.4 7.6L12 13.2L20.6 7.6")
            Svg24Canvas(size = size, modifier = modifier) {
                drawRoundRect(tint.copy(alpha = tint.alpha * 0.08f), Offset(3.0f, 5.6f), Size(18f, 13.2f), CornerRadius(2.4f, 2.4f))
                drawRoundRect(tint, Offset(3.0f, 5.6f), Size(18f, 13.2f), CornerRadius(2.4f, 2.4f), style = Stroke(1.85f))
                strokeRounded(env, tint, 1.75f)
                drawCircle(tint, 1.3f, Offset(18.2f, 15.8f))
            }
        }
        AppDesignStyle.IosGlass -> {
            // Authentic SF Symbols wallet.pass / creditcard hierarchical style
            Svg24Canvas(size = size, modifier = modifier) {
                drawRoundRect(tint.copy(alpha = tint.alpha * 0.16f), Offset(2.8f, 5.6f), Size(18.4f, 13.0f), CornerRadius(3.6f, 3.6f))
                drawRoundRect(tint, Offset(2.8f, 5.6f), Size(18.4f, 13.0f), CornerRadius(3.6f, 3.6f), style = Stroke(1.8f))
                drawLine(tint, Offset(2.8f, 9.8f), Offset(21.2f, 9.8f), 2.1f)
                drawRoundRect(tint, Offset(5.6f, 13.4f), Size(4.6f, 2.4f), CornerRadius(1.1f, 1.1f))
            }
        }
    }
}

@Composable
fun IcoPrint(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val top = rememberSvgPath("M7.5 8V4.2h9V8")
    Svg24Canvas(size = size, modifier = modifier) {
        strokeRounded(top, tint, 2f)
        drawDuotoneRoundRect(3.8f, 8f, 16.4f, 8f, 2.4f, tint, 0.14f, 2f)
        drawDuotoneRoundRect(7.5f, 13.5f, 9f, 6.5f, 1.4f, tint, 0.2f, 2f)
        drawCircle(tint, 0.9f, Offset(16.5f, 11.2f))
    }
}

@Composable
fun IcoTrophy(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val leftH = rememberSvgPath("M6.8 6.5H4.9C3.85 6.5 3 7.35 3 8.4C3 10.6 4.75 12.4 7 12.4")
    val rightH = rememberSvgPath("M17.2 6.5H19.1C20.15 6.5 21 7.35 21 8.4C21 10.6 19.25 12.4 17 12.4")
    val cup = rememberSvgPath("M6.8 4.4C6.8 3.96 7.16 3.6 7.6 3.6H16.4C16.84 3.6 17.2 3.96 17.2 4.4V10.1C17.2 12.97 14.87 15.3 12 15.3C9.13 15.3 6.8 12.97 6.8 10.1V4.4Z")
    when (style) {
        AppDesignStyle.CornerNook -> Svg24Canvas(size = size, modifier = modifier) {
            strokeRounded(leftH, tint, 2.3f)
            strokeRounded(rightH, tint, 2.3f)
            drawPath(cup, tint)
            drawRect(tint, Offset(10.6f, 14.2f), Size(2.8f, 4.8f))
            drawRoundRect(tint, Offset(7.4f, 18.1f), Size(9.2f, 2.7f), CornerRadius(1.35f, 1.35f))
        }
        AppDesignStyle.RibbonRelief, AppDesignStyle.AirmailPerf, AppDesignStyle.IosGlass -> {
            val w = if (style == AppDesignStyle.AirmailPerf) 1.75f else 1.9f
            Svg24Canvas(size = size, modifier = modifier) {
                strokeRounded(leftH, tint, w)
                strokeRounded(rightH, tint, w)
                drawPath(cup, tint.copy(alpha = tint.alpha * if (style == AppDesignStyle.IosGlass) 0.18f else 0.10f))
                strokeRounded(cup, tint, w)
                drawLine(tint, Offset(12f, 15.3f), Offset(12f, 19.2f), w, StrokeCap.Round)
                drawLine(tint, Offset(8f, 19.4f), Offset(16f, 19.4f), w + 0.2f, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun IcoScale(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val needle = rememberSvgPath("M12 13.2l2.2-1.8")
    Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
        drawRoundRect(tint.copy(alpha = tint.alpha * 0.55f), Offset(8.2f, 2.8f), Size(7.6f, 2.6f), CornerRadius(1.3f, 1.3f))
        drawRect(tint.copy(alpha = tint.alpha * 0.55f), Offset(10.7f, 4.5f), Size(2.6f, 3f))
        drawRoundRect(tint, Offset(3.5f, 6.6f), Size(17f, 14.2f), CornerRadius(4f, 4f))
        drawCircle(Color.Transparent, 4.1f, Offset(12f, 13.2f), blendMode = BlendMode.Clear)
        strokeRounded(needle, tint, 2.1f)
        drawCircle(tint, 1.25f, Offset(12f, 13.2f))
    }
}

@Composable
fun IcoCart(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val handle = rememberSvgPath("M3.2 4.8H5.4C5.85 4.8 6.24 5.12 6.32 5.56L6.7 7.6")
    val basket = rememberSvgPath("M5.9 7.2H20.1C20.85 7.2 21.38 7.93 21.15 8.65L19.45 14.15C19.16 15.07 18.31 15.7 17.34 15.7H9.12C8.08 15.7 7.19 14.97 6.97 13.95L5.9 7.2Z")
    Svg24Canvas(size = size, modifier = modifier) {
        strokeRounded(handle, tint, 2.4f)
        drawPath(basket, tint)
        drawCircle(tint, 1.9f, Offset(9.6f, 19.1f))
        drawCircle(tint, 1.9f, Offset(17.1f, 19.1f))
    }
}

@Composable
fun IcoWallet(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val pocket = rememberSvgPath("M14.5 11.2h6v3.6h-6a1.8 1.8 0 0 1 0-3.6Z")
    val flap = rememberSvgPath("M6.8 6.2l8.5-2.2a1.5 1.5 0 0 1 1.9 1.4v.8")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotoneRoundRect(3.5f, 6.2f, 17f, 12.8f, 3f, tint, 0.14f, 2f)
        drawDuotonePath(pocket, tint, 0.22f, 2f)
        strokeRounded(flap, tint.copy(alpha = tint.alpha * 0.6f), 2f)
    }
}

@Composable
fun IcoCuoc(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val shaft = rememberSvgPath("M5.2 19.2L15.6 8.8")
    val blade = rememberSvgPath("M9.6 4.6C12.8 3.2 16.8 4 19 6.8C19.8 7.8 20.1 9.1 20 10.4C18.7 10.7 17.5 11.4 16.6 12.3L11.7 7.4C10.9 6.6 10.2 5.6 9.6 4.6Z")
    val tip = rememberSvgPath("M15.4 6.1L18.1 3.4")
    Svg24Canvas(size = size, modifier = modifier) {
        strokeRounded(shaft, tint, 3.1f)
        drawPath(blade, tint)
        strokeRounded(tip, tint, 2.6f)
    }
}

@Composable
fun IcoGear(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    IcoCaiDat(size = size, tint = tint, modifier = modifier)
}

@Composable
fun IcoBox(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val top = rememberSvgPath("M12 2.8L20.3 7.4L12 12L3.7 7.4L12 2.8Z")
    val left = rememberSvgPath("M3.7 7.4L12 12V21.2L3.7 16.6V7.4Z")
    val right = rememberSvgPath("M20.3 7.4L12 12V21.2L20.3 16.6V7.4Z")
    val cut = rememberSvgPath("M3.2 7.2L12 12L20.8 7.2M12 12V21.6")
    val outline = rememberSvgPath("M12 3.2L20 7.6V16.4L12 20.8L4 16.4V7.6L12 3.2Z")
    val inner = rememberSvgPath("M4 7.6L12 12L20 7.6M12 12V20.8")
    when (style) {
        AppDesignStyle.CornerNook -> {
            Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
                drawPath(top, tint)
                drawPath(left, tint.copy(alpha = tint.alpha * 0.76f))
                drawPath(right, tint.copy(alpha = tint.alpha * 0.5f))
                drawPath(cut, Color.Transparent, style = Stroke(1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
            }
        }
        AppDesignStyle.RibbonRelief, AppDesignStyle.AirmailPerf -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawPath(outline, tint.copy(alpha = tint.alpha * 0.12f))
                strokeRounded(outline, tint, if (style == AppDesignStyle.AirmailPerf) 1.8f else 2.05f)
                strokeRounded(inner, tint, 1.75f)
            }
        }
        AppDesignStyle.IosGlass -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawPath(top, tint.copy(alpha = tint.alpha * 0.22f))
                drawPath(left, tint.copy(alpha = tint.alpha * 0.10f))
                strokeRounded(outline, tint, 1.75f)
                strokeRounded(inner, tint, 1.6f)
            }
        }
    }
}

@Composable
fun IcoCoffee(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val cup = rememberSvgPath("M4.5 9.5h11.5v5.8a4.2 4.2 0 0 1-4.2 4.2H8.7a4.2 4.2 0 0 1-4.2-4.2V9.5Z")
    val handle = rememberSvgPath("M16 11h1.8a2.3 2.3 0 0 1 0 4.6H16")
    val steam = rememberSvgPath("M8 5.2v1.8M12 4.2v2.8")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotonePath(cup, tint, 0.14f, 2f)
        strokeRounded(handle, tint, 2f)
        strokeRounded(steam, tint.copy(alpha = tint.alpha * 0.65f), 2f)
    }
}

@Composable
fun IcoSprout(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val stem = rememberSvgPath("M12 20v-7.5")
    val right = rememberSvgPath("M12 13.5C12 9.5 15 6.8 19 6.8c0 4-2.8 6.7-7 6.7Z")
    val left = rememberSvgPath("M12 15.5c0-3.2-2.4-5.7-5.7-5.7 0 3.3 2.5 5.7 5.7 5.7Z")
    Svg24Canvas(size = size, modifier = modifier) {
        strokeRounded(stem, tint, 2f)
        drawDuotonePath(right, tint, 0.18f, 2f)
        drawDuotonePath(left, tint, 0.12f, 2f)
    }
}

@Composable
fun IcoLeaf(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val stem = rememberSvgPath("M4.8 19.2L7.4 16.6")
    val body = rememberSvgPath("M5.6 18.4C5.6 10.2 10.8 4.4 19.4 4.4C19.4 13 13.8 18.4 5.6 18.4Z")
    val vein = rememberSvgPath("M5.8 18.2L13.6 10.4")
    Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
        strokeRounded(stem, tint, 2.6f)
        drawPath(body, tint)
        drawPath(vein, Color.Transparent, style = Stroke(2f, cap = StrokeCap.Round), blendMode = BlendMode.Clear)
    }
}

@Composable
fun IcoTrendingUp(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val line = rememberSvgPath("M3.5 16.5l5.5-5.5 4 4 7-7")
    val head = rememberSvgPath("M15.2 8h4.8v4.8")
    val w = when (style) {
        AppDesignStyle.CornerNook -> 2.2f
        AppDesignStyle.RibbonRelief -> 2.3f
        AppDesignStyle.AirmailPerf -> 1.85f
        AppDesignStyle.IosGlass -> 1.9f
    }
    Svg24Canvas(size = size, modifier = modifier) {
        strokeRounded(line, tint, w)
        strokeRounded(head, tint, w)
    }
}

@Composable
fun IcoInbox(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val body = rememberSvgPath("M5.4 5.2C5.82 4.17 6.82 3.5 7.93 3.5H16.07C17.18 3.5 18.18 4.17 18.6 5.2L20.85 10.7C21.02 11.12 21.1 11.57 21.1 12.02V17.2C21.1 19.02 19.62 20.5 17.8 20.5H6.2C4.38 20.5 2.9 19.02 2.9 17.2V12.02C2.9 11.57 2.98 11.12 3.15 10.7L5.4 5.2Z")
    val cut = rememberSvgPath("M5.5 11.4L7.2 6.8C7.42 6.22 7.98 5.83 8.6 5.83H15.4C16.02 5.83 16.58 6.22 16.8 6.8L18.5 11.4H15.2C14.72 11.4 14.32 11.74 14.23 12.21C14.04 13.16 13.18 13.85 12 13.85C10.82 13.85 9.96 13.16 9.77 12.21C9.68 11.74 9.28 11.4 8.8 11.4H5.5Z")
    Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
        drawPath(body, tint)
        drawPath(cut, Color.Transparent, blendMode = BlendMode.Clear)
    }
}

@Composable
fun IcoBookOpen(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val left = rememberSvgPath("M3.5 5.8c3.2-.5 6.4.3 8.5 2v12c-2.1-1.6-5.3-2.4-8.5-2V5.8Z")
    val right = rememberSvgPath("M20.5 5.8c-3.2-.5-6.4.3-8.5 2v12c2.1-1.6 5.3-2.4 8.5-2V5.8Z")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotonePath(left, tint, 0.14f, 2f)
        drawDuotonePath(right, tint, 0.1f, 2f)
    }
}

@Composable
fun IcoGlobe(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val lines = rememberSvgPath("M3.8 12h16.4M5 8h14M5 16h14")
    Svg24Canvas(size = size, modifier = modifier) {
        drawCircle(tint.copy(alpha = tint.alpha * 0.12f), 8.6f, Offset(12f, 12f))
        drawCircle(tint, 8.6f, Offset(12f, 12f), style = Stroke(2f))
        drawOval(tint, Offset(8.2f, 3.4f), Size(7.6f, 17.2f), style = Stroke(2f))
        strokeRounded(lines, tint.copy(alpha = tint.alpha * 0.7f), 2f)
    }
}

@Composable
fun IcoEraser(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val body = rememberSvgPath("M14.3 3.7L20.3 9.7C21.2 10.6 21.2 12.1 20.3 13L12.6 20.7H7.4L3.7 17C2.8 16.1 2.8 14.6 3.7 13.7L11 3.7C11.9 2.8 13.4 2.8 14.3 3.7Z")
    val line = rememberSvgPath("M7.6 10.6L14.2 17.2")
    Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
        drawPath(body, tint)
        drawPath(line, Color.Transparent, style = Stroke(1.75f, cap = StrokeCap.Round), blendMode = BlendMode.Clear)
        drawRoundRect(tint, Offset(11.2f, 18.6f), Size(9.4f, 2.2f), CornerRadius(1.1f, 1.1f))
    }
}

@Composable
fun IcoAlertCircle(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val bar = rememberSvgPath("M12 7.8v5.2")
    Svg24Canvas(size = size, modifier = modifier) {
        drawCircle(tint.copy(alpha = tint.alpha * 0.14f), 8.8f, Offset(12f, 12f))
        drawCircle(tint, 8.8f, Offset(12f, 12f), style = Stroke(2f))
        strokeRounded(bar, tint, 2.2f)
        drawCircle(tint, 1.1f, Offset(12f, 16.2f))
    }
}

@Composable
fun IcoTinhHo(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val arrow = rememberSvgPath("M12 3.4v7.6M8.6 8l3.4 3.4L15.4 8")
    Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
        drawOval(tint, Offset(3.4f, 10.2f), Size(17.2f, 10f))
        drawOval(Color.Transparent, Offset(7.2f, 12f), Size(9.6f, 4.4f), blendMode = BlendMode.Clear)
        drawOval(tint.copy(alpha = tint.alpha * 0.35f), Offset(7.4f, 12.6f), Size(9.2f, 3.8f))
        strokeRounded(arrow, tint, 2.4f)
    }
}

@Composable
fun IcoTinhKg(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val bag = rememberSvgPath("M7.5 8.5h9l1.8 10.2a1.8 1.8 0 0 1-1.8 2.1H7.5a1.8 1.8 0 0 1-1.8-2.1L7.5 8.5Z")
    val handle = rememberSvgPath("M9.2 8.5a2.8 2.8 0 1 1 5.6 0")
    val mark = rememberSvgPath("M9.5 14.5h5")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotonePath(bag, tint, 0.16f, 2f)
        strokeRounded(handle, tint, 2f)
        strokeRounded(mark, tint.copy(alpha = tint.alpha * 0.75f), 2f)
    }
}

@Composable
fun IcoTinhHecta(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val grid = rememberSvgPath("M3.5 10.5h17M9.2 5v14M14.8 10.5V19")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotoneRoundRect(3.5f, 5f, 17f, 14f, 2.6f, tint, 0.12f, 2f)
        strokeRounded(grid, tint.copy(alpha = tint.alpha * 0.75f), 2f)
    }
}

@Composable
fun IcoSearch(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val handle = rememberSvgPath("M15.6 15.6L20 20")
    when (style) {
        AppDesignStyle.CornerNook -> {
            Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
                strokeRounded(handle, tint, 3.1f)
                drawCircle(tint, 7.5f, Offset(10.7f, 10.7f))
                drawCircle(Color.Transparent, 4.5f, Offset(10.7f, 10.7f), blendMode = BlendMode.Clear)
            }
        }
        AppDesignStyle.RibbonRelief -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint, 6.6f, Offset(10.6f, 10.6f), style = Stroke(2.25f))
                strokeRounded(handle, tint, 2.4f)
            }
        }
        AppDesignStyle.AirmailPerf -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint, 6.5f, Offset(10.5f, 10.5f), style = Stroke(1.9f))
                drawLine(tint, Offset(15.2f, 15.2f), Offset(20f, 20f), 2.1f, StrokeCap.Square)
            }
        }
        AppDesignStyle.IosGlass -> {
            Svg24Canvas(size = size, modifier = modifier) {
                drawCircle(tint.copy(alpha = tint.alpha * 0.12f), 6.6f, Offset(10.6f, 10.6f))
                drawCircle(tint, 6.6f, Offset(10.6f, 10.6f), style = Stroke(1.85f))
                strokeRounded(handle, tint, 2.0f)
            }
        }
    }
}

@Composable
fun IcoNhom(size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val back = rememberSvgPath("M15.1 13.75C15.55 13.6 16.05 13.5 16.55 13.5C19.65 13.5 22 15.85 22 19.2C22 19.65 21.65 20 21.2 20H16.95C16.75 17.55 16.05 15.35 15.1 13.75Z")
    val front = rememberSvgPath("M2.2 20C2.2 16.15 5.25 13.25 9 13.25C12.75 13.25 15.8 16.15 15.8 20H2.2Z")
    Svg24Canvas(size = size, modifier = modifier) {
        drawCircle(tint.copy(alpha = tint.alpha * 0.55f), 2.9f, Offset(16.4f, 9.2f))
        drawPath(back, tint.copy(alpha = tint.alpha * 0.55f))
        drawCircle(tint, 3.9f, Offset(9f, 8.2f))
        drawPath(front, tint)
    }
}

@Composable
fun IcoXoa(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val bin = rememberSvgPath("M6.1 8.8H17.9L17.15 18.6C17.04 19.96 15.9 21 14.54 21H9.46C8.1 21 6.96 19.96 6.85 18.6L6.1 8.8Z")
    when (style) {
        AppDesignStyle.CornerNook -> Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
            drawRoundRect(tint, Offset(8.8f, 3f), Size(6.4f, 2.4f), CornerRadius(1.2f, 1.2f))
            drawRoundRect(tint, Offset(4f, 5.6f), Size(16f, 2.6f), CornerRadius(1.3f, 1.3f))
            drawPath(bin, tint)
            drawRoundRect(Color.Transparent, Offset(9.1f, 11f), Size(1.95f, 6.2f), CornerRadius(0.975f, 0.975f), blendMode = BlendMode.Clear)
            drawRoundRect(Color.Transparent, Offset(12.95f, 11f), Size(1.95f, 6.2f), CornerRadius(0.975f, 0.975f), blendMode = BlendMode.Clear)
        }
        AppDesignStyle.RibbonRelief, AppDesignStyle.AirmailPerf, AppDesignStyle.IosGlass -> {
            val w = if (style == AppDesignStyle.AirmailPerf) 1.75f else 1.85f
            Svg24Canvas(size = size, modifier = modifier) {
                drawLine(tint, Offset(4.5f, 6.6f), Offset(19.5f, 6.6f), w, StrokeCap.Round)
                drawLine(tint, Offset(9.2f, 3.8f), Offset(14.8f, 3.8f), w, StrokeCap.Round)
                drawPath(bin, tint.copy(alpha = tint.alpha * if (style == AppDesignStyle.IosGlass) 0.12f else 0.06f))
                strokeRounded(bin, tint, w)
                drawLine(tint, Offset(10.2f, 11.4f), Offset(10.4f, 17.2f), w * 0.9f, StrokeCap.Round)
                drawLine(tint, Offset(13.8f, 11.4f), Offset(13.6f, 17.2f), w * 0.9f, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun IcoSua(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val pen = rememberSvgPath("M15.1 4.1C16.05 3.15 17.6 3.15 18.55 4.1L19.9 5.45C20.85 6.4 20.85 7.95 19.9 8.9L10.35 18.45C9.97 18.83 9.49 19.09 8.97 19.2L4.95 20.05C4.3 20.19 3.74 19.63 3.88 18.98L4.73 14.96C4.84 14.44 5.1 13.96 5.48 13.58L15.1 4.1Z")
    val cut = rememberSvgPath("M12.2 6.2L17.8 11.8")
    when (style) {
        AppDesignStyle.CornerNook -> Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
            drawPath(pen, tint)
            drawPath(cut, Color.Transparent, style = Stroke(1.9f, cap = StrokeCap.Round), blendMode = BlendMode.Clear)
        }
        AppDesignStyle.RibbonRelief, AppDesignStyle.AirmailPerf, AppDesignStyle.IosGlass -> {
            val w = if (style == AppDesignStyle.AirmailPerf) 1.75f else 1.85f
            Svg24Canvas(size = size, modifier = modifier) {
                drawPath(pen, tint.copy(alpha = tint.alpha * if (style == AppDesignStyle.IosGlass) 0.14f else 0.08f))
                strokeRounded(pen, tint, w)
                strokeRounded(cut, tint, w * 0.9f)
            }
        }
    }
}

@Composable
fun IcoCaPheLogo(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val spark = CN.spark
    val leaf = rememberSvgPath("M24.8 12.2 C26.2 6.2 31.8 4 37.8 5 C37 11 32.8 14.8 26.8 14.2 C25.9 14.1 25.2 13.3 24.8 12.2 Z")
    val stem = rememberSvgPath("M23.5 14.5 C23.5 10.6 25.2 8 27.8 6.4")
    val seam = rememberSvgPath("M24 19.2 C20.4 23.2 27.6 30.2 24 35.2")
    Svg24Canvas(size = size, modifier = modifier, viewBoxSize = 48f, useOffscreenMask = true) {
        drawPath(leaf, tint)
        strokeRounded(stem, tint, 3.2f)
        drawRoundRect(spark, Offset(10.5f, 13f), Size(27f, 29f), CornerRadius(13.5f, 13.5f))
        drawPath(seam, Color.Transparent, style = Stroke(3.4f, cap = StrokeCap.Round), blendMode = BlendMode.Clear)
    }
}

@Composable
fun IcoTieuLogo(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val spark = CN.spark
    val stem = rememberSvgPath("M24 6.5 C25 16.5 25 27.5 24 39.5")
    val b1 = rememberSvgPath("M24.4 16 L14.5 17.8")
    val b2 = rememberSvgPath("M24.8 22.8 L34.2 21")
    val b3 = rememberSvgPath("M24.2 31 L14.8 31.6")
    Svg24Canvas(size = size, modifier = modifier, viewBoxSize = 48f) {
        val stemColor = tint.copy(alpha = tint.alpha * 0.5f)
        strokeRounded(stem, stemColor, 3.8f)
        strokeRounded(b1, stemColor, 3.4f)
        strokeRounded(b2, stemColor, 3.4f)
        strokeRounded(b3, stemColor, 3.4f)
        drawCircle(tint, 6f, Offset(13.5f, 18f))
        drawCircle(spark, 6.3f, Offset(34.8f, 20.8f))
        drawCircle(tint, 6f, Offset(14.2f, 31.8f))
        drawCircle(tint, 5.8f, Offset(24.5f, 40.5f))
        drawCircle(tint.copy(alpha = tint.alpha * 0.62f), 4.2f, Offset(31.2f, 10.5f))
    }
}

@Composable
fun IcoXinChao(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val spark = CN.spark
    val hand = rememberSvgPath("M17.5 11.5l1.2-1.2a1.6 1.6 0 0 1 2.2 2.2l-5.8 6.3a6.5 6.5 0 0 1-9.2 0 6.5 6.5 0 0 1 0-9.2L11 4.5a1.6 1.6 0 0 1 2.3 2.2L9.8 10.2")
    val f1 = rememberSvgPath("M12.5 7.5l2.8-2.8a1.6 1.6 0 0 1 2.2 2.2l-2.6 2.6")
    val f2 = rememberSvgPath("M15 9.8l2.5-2.5a1.6 1.6 0 0 1 2.2 2.2l-2.2 2.2")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotonePath(hand, tint, 0.14f, 2f)
        strokeRounded(f1, tint, 2f)
        strokeRounded(f2, tint, 2f)
        drawCircle(spark, 1.4f, Offset(5.2f, 5.2f))
    }
}

@Composable
fun IcoTinhBao(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val body = rememberSvgPath("M7.5 8.5h9l2 10.2a2.4 2.4 0 0 1-2.4 2.8H7.9a2.4 2.4 0 0 1-2.4-2.8l2-10.2Z")
    val top = rememberSvgPath("M9 8.5L7.5 4.8h9L15 8.5")
    val mark = rememberSvgPath("M9.5 14.5h5")
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotonePath(body, tint, 0.16f, 2f)
        drawDuotonePath(top, tint, 0.1f, 2f)
        strokeRounded(mark, tint.copy(alpha = tint.alpha * 0.75f), 2f)
    }
}

@Composable
fun IcoBack(size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val pArrow = rememberSvgPath("M11.6 5.2L5 11.8a.3.3 0 0 0 0 .4l6.6 6.6M5.5 12H19")
    val pIosChevron = rememberSvgPath("M14.8 5L7.8 12l7 7")
    when (style) {
        AppDesignStyle.IosGlass -> {
            // Iconic thin rounded iOS back chevron
            Svg24Canvas(size = size, modifier = modifier) { strokeRounded(pIosChevron, tint, 2.3f) }
        }
        AppDesignStyle.AirmailPerf -> {
            Svg24Canvas(size = size, modifier = modifier) { strokeRounded(pArrow, tint, 2.0f) }
        }
        else -> {
            Svg24Canvas(size = size, modifier = modifier) { strokeRounded(pArrow, tint, 2.8f) }
        }
    }
}

@Composable
fun IcoSliders(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val spark = CN.spark
    when (style) {
        AppDesignStyle.CornerNook -> {
            Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
                drawRoundRect(tint, Offset(3f, 5.9f), Size(18f, 2.6f), CornerRadius(1.3f, 1.3f))
                drawRoundRect(tint, Offset(3f, 10.7f), Size(18f, 2.6f), CornerRadius(1.3f, 1.3f))
                drawRoundRect(tint, Offset(3f, 15.5f), Size(18f, 2.6f), CornerRadius(1.3f, 1.3f))
                drawCircle(Color.Transparent, 4.1f, Offset(8.4f, 7.2f), blendMode = BlendMode.Clear)
                drawCircle(Color.Transparent, 4.1f, Offset(15.6f, 12f), blendMode = BlendMode.Clear)
                drawCircle(Color.Transparent, 4.1f, Offset(9.8f, 16.8f), blendMode = BlendMode.Clear)
                drawCircle(tint, 2.75f, Offset(8.4f, 7.2f))
                drawCircle(tint, 2.75f, Offset(15.6f, 12f))
                drawCircle(tint, 2.75f, Offset(9.8f, 16.8f))
            }
        }
        AppDesignStyle.RibbonRelief, AppDesignStyle.AirmailPerf, AppDesignStyle.IosGlass -> {
            val w = if (style == AppDesignStyle.AirmailPerf) 1.75f else 1.85f
            val knobBg = CN.surface
            val midKnobColor = if (style == AppDesignStyle.IosGlass) tint else spark
            Svg24Canvas(size = size, modifier = modifier) {
                drawLine(tint, Offset(3.5f, 7.2f), Offset(20.5f, 7.2f), w, StrokeCap.Round)
                drawLine(tint, Offset(3.5f, 12f), Offset(20.5f, 12f), w, StrokeCap.Round)
                drawLine(tint, Offset(3.5f, 16.8f), Offset(20.5f, 16.8f), w, StrokeCap.Round)
                drawCircle(knobBg, 2.9f, Offset(8.4f, 7.2f))
                drawCircle(tint, 2.35f, Offset(8.4f, 7.2f), style = Stroke(w))
                drawCircle(midKnobColor, 2.35f, Offset(15.6f, 12f))
                drawCircle(knobBg, 2.9f, Offset(9.8f, 16.8f))
                drawCircle(tint, 2.35f, Offset(9.8f, 16.8f), style = Stroke(w))
            }
        }
    }
}

@Composable
fun IcoChecklist(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val check = rememberSvgPath("M8.4 11.4l1.5 1.5 2.7-2.7")
    Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
        drawRoundRect(tint, Offset(4f, 4.8f), Size(16f, 16.4f), CornerRadius(3.8f, 3.8f))
        drawPath(check, Color.Transparent, style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
        drawRoundRect(Color.Transparent, Offset(14.2f, 10.8f), Size(3.2f, 1.8f), CornerRadius(0.9f, 0.9f), blendMode = BlendMode.Clear)
        drawRoundRect(Color.Transparent, Offset(8.2f, 15.3f), Size(8.6f, 1.9f), CornerRadius(0.95f, 0.95f), blendMode = BlendMode.Clear)
        drawRoundRect(tint, Offset(8.4f, 2.4f), Size(7.2f, 3.8f), CornerRadius(1.9f, 1.9f))
    }
}

@Composable
fun IcoCalculator(size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
        drawRoundRect(tint, Offset(4.2f, 2.6f), Size(15.6f, 18.8f), CornerRadius(4f, 4f))
        drawRoundRect(Color.Transparent, Offset(7f, 5.6f), Size(10f, 3.6f), CornerRadius(1.2f, 1.2f), blendMode = BlendMode.Clear)
        listOf(8.4f, 12f, 15.6f).forEach { cx ->
            drawCircle(Color.Transparent, 1.25f, Offset(cx, 12.6f), blendMode = BlendMode.Clear)
        }
        drawCircle(Color.Transparent, 1.25f, Offset(8.4f, 16.4f), blendMode = BlendMode.Clear)
        drawCircle(Color.Transparent, 1.25f, Offset(12f, 16.4f), blendMode = BlendMode.Clear)
        drawRoundRect(Color.Transparent, Offset(14.3f, 15.1f), Size(2.6f, 2.6f), CornerRadius(1.1f, 1.1f), blendMode = BlendMode.Clear)
    }
}

@Composable
fun IcoPlus(size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val p = rememberSvgPath("M12 5v14M5 12h14")
    val w = when (style) {
        AppDesignStyle.CornerNook -> 3.1f
        AppDesignStyle.RibbonRelief -> 2.4f
        AppDesignStyle.AirmailPerf -> 2.0f
        AppDesignStyle.IosGlass -> 2.1f
    }
    Svg24Canvas(size = size, modifier = modifier) { strokeRounded(p, tint, w) }
}

@Composable
fun IcoClose(size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val p = rememberSvgPath("M6.8 6.8l10.4 10.4M17.2 6.8L6.8 17.2")
    val w = when (style) {
        AppDesignStyle.CornerNook -> 3.0f
        AppDesignStyle.RibbonRelief -> 2.4f
        AppDesignStyle.AirmailPerf -> 2.0f
        AppDesignStyle.IosGlass -> 2.15f
    }
    Svg24Canvas(size = size, modifier = modifier) { strokeRounded(p, tint, w) }
}

@Composable
fun IcoCheck(size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val style = CN.style
    val p = rememberSvgPath("M5.5 12.6L9.9 17L18.5 7.6")
    val w = when (style) {
        AppDesignStyle.CornerNook -> 3.2f
        AppDesignStyle.RibbonRelief -> 2.55f
        AppDesignStyle.AirmailPerf -> 2.2f
        AppDesignStyle.IosGlass -> 2.25f
    }
    Svg24Canvas(size = size, modifier = modifier) { strokeRounded(p, tint, w) }
}

@Composable
fun IcoHopTac(size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val body = rememberSvgPath("M2.1 19.6C2.1 16.05 4.45 13.45 7.4 13.45C9.45 13.45 11.2 14.7 12 16.55C12.8 14.7 14.55 13.45 16.6 13.45C19.55 13.45 21.9 16.05 21.9 19.6C21.9 20.1 21.5 20.5 21 20.5H3C2.5 20.5 2.1 20.1 2.1 19.6Z")
    val plus = rememberSvgPath("M10.45 16h3.1M12 14.45v3.1")
    Svg24Canvas(size = size, modifier = modifier, useOffscreenMask = true) {
        drawCircle(tint, 3.45f, Offset(7.4f, 7.8f))
        drawPath(body, tint)
        drawCircle(tint.copy(alpha = tint.alpha * 0.76f), 3.45f, Offset(16.6f, 7.8f))
        drawCircle(Color.Transparent, 4.15f, Offset(12f, 16f), blendMode = BlendMode.Clear)
        drawCircle(tint, 3.2f, Offset(12f, 16f))
        drawPath(plus, Color.Transparent, style = Stroke(1.65f, cap = StrokeCap.Round), blendMode = BlendMode.Clear)
    }
}

@Composable
fun IcoVolumeOn(size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val spk = rememberSvgPath("M11.6 5.2C11.6 4.35 10.6 3.9 9.95 4.46L6.4 7.5H3.8C2.92 7.5 2.2 8.22 2.2 9.1V14.9C2.2 15.78 2.92 16.5 3.8 16.5H6.4L9.95 19.54C10.6 20.1 11.6 19.65 11.6 18.8V5.2Z")
    val w1 = rememberSvgPath("M15.1 8.8C16.25 9.75 16.95 10.8 16.95 12C16.95 13.2 16.25 14.25 15.1 15.2")
    val w2 = rememberSvgPath("M18 6C19.95 7.6 21.1 9.65 21.1 12C21.1 14.35 19.95 16.4 18 18")
    Svg24Canvas(size = size, modifier = modifier) {
        drawPath(spk, tint)
        strokeRounded(w1, tint, 2.35f)
        strokeRounded(w2, tint.copy(alpha = tint.alpha * 0.78f), 2.35f)
    }
}

@Composable
fun IcoVolumeOff(size: Dp = 20.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val spk = rememberSvgPath("M11.6 5.2C11.6 4.35 10.6 3.9 9.95 4.46L6.4 7.5H3.8C2.92 7.5 2.2 8.22 2.2 9.1V14.9C2.2 15.78 2.92 16.5 3.8 16.5H6.4L9.95 19.54C10.6 20.1 11.6 19.65 11.6 18.8V5.2Z")
    val x = rememberSvgPath("M15.2 9.4L20.4 14.6M20.4 9.4L15.2 14.6")
    Svg24Canvas(size = size, modifier = modifier) {
        drawPath(spk, tint)
        strokeRounded(x, tint, 2.4f)
    }
}

@Composable
fun IcoStopSquare(size: Dp = 16.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    Svg24Canvas(size = size, modifier = modifier) {
        drawRoundRect(tint, Offset(5f, 5f), Size(14f, 14f), CornerRadius(3.4f, 3.4f))
    }
}

/**
 * Adaptive payment confirmation mark matching the active design style.
 */
@Composable
fun IcoPaidBadge(
    variant: String = "confirm",
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val style = CN.style
    val isUndo = variant == "undo"
    val tileBg = if (isUndo) CN.well else CN.cardInkBg
    val glyphFg = if (isUndo) CN.ink else CN.cardInkFg
    val dotBg = if (isUndo) CN.secondary else CN.spark
    val ribbonLow = CN.ribbonLow
    val ribbonHigh = CN.ribbonHigh
    val accent = CN.accent

    val tilePath = rememberSvgPath(
        "M32 10 H68 C74 10 77 14 78 21 C80 35 89 44 103 46 C108 47 110 50 110 56 V88 C110 100.15 100.15 110 88 110 H32 C19.85 110 10 100.15 10 88 V32 C10 19.85 19.85 10 32 10 Z",
    )
    val undoBody = rememberSvgPath("M40 53 H64 C74.5 53 82 60.5 82 70.5 C82 80.5 74.5 88 64 88 H52")
    val undoHead = rememberSvgPath("M51 40 L37 53 L51 66")
    val checkPath = rememberSvgPath("M36 65 L52 80.5 L83 47")

    Canvas(modifier = modifier.size(size)) {
        val scale = this.size.minDimension / 120f
        withTransform({ scale(scale, scale, Offset.Zero) }) {
            when (style) {
                AppDesignStyle.CornerNook -> {
                    drawPath(tilePath, tileBg)
                    drawCircle(dotBg, 14f, Offset(96f, 24f))
                }
                AppDesignStyle.RibbonRelief -> {
                    val brush = if (isUndo) Brush.linearGradient(listOf(tileBg, tileBg))
                    else Brush.linearGradient(listOf(ribbonLow, ribbonHigh))
                    drawCircle(brush = brush, radius = 50f, center = Offset(60f, 60f))
                    drawCircle(Color.White.copy(alpha = 0.25f), radius = 42f, center = Offset(60f, 60f), style = Stroke(2.2f))
                }
                AppDesignStyle.AirmailPerf -> {
                    drawRoundRect(
                        color = if (isUndo) tileBg else accent,
                        topLeft = Offset(12f, 12f),
                        size = Size(96f, 96f),
                        cornerRadius = CornerRadius(20f, 20f),
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (isUndo) 0.35f else 0.5f),
                        topLeft = Offset(20f, 20f),
                        size = Size(80f, 80f),
                        cornerRadius = CornerRadius(14f, 14f),
                        style = Stroke(2f),
                    )
                    if (!isUndo) drawCircle(dotBg, 11f, Offset(94f, 26f))
                }
                AppDesignStyle.IosGlass -> {
                    val brush = if (isUndo) Brush.verticalGradient(listOf(tileBg, tileBg))
                    else Brush.verticalGradient(listOf(ribbonLow, accent))
                    drawCircle(brush = brush, radius = 50f, center = Offset(60f, 60f))
                    drawCircle(Color.White.copy(alpha = 0.6f), radius = 49f, center = Offset(60f, 60f), style = Stroke(2.4f))
                }
            }
            val fg = if (isUndo) glyphFg else Color.White
            if (isUndo) {
                strokeRounded(undoBody, fg, 10.5f)
                strokeRounded(undoHead, fg, 10.5f)
            } else {
                strokeRounded(checkPath, fg, 12.5f)
            }
        }
    }
}

@Composable
fun IcoQrScan(
    size: Dp = 20.dp,
    tint: Color = LocalContentColor.current,
    accentTint: Color = CN.spark,
    modifier: Modifier = Modifier,
) {
    val style = CN.style
    val corners = rememberSvgPath("M3.6 8.4V6.8A3.2 3.2 0 0 1 6.8 3.6h1.6M15.6 3.6h1.6a3.2 3.2 0 0 1 3.2 3.2v1.6M20.4 15.6v1.6a3.2 3.2 0 0 1-3.2 3.2h-1.6M8.4 20.4H6.8a3.2 3.2 0 0 1-3.2-3.2v-1.6")
    val strokeW = when (style) {
        AppDesignStyle.CornerNook -> 2.25f
        AppDesignStyle.RibbonRelief -> 2.1f
        AppDesignStyle.AirmailPerf -> 1.85f
        AppDesignStyle.IosGlass -> 1.85f
    }
    Svg24Canvas(size = size, modifier = modifier) {
        if (style != AppDesignStyle.AirmailPerf) {
            drawRoundRect(
                color = tint.copy(alpha = tint.alpha * 0.10f),
                topLeft = Offset(5.6f, 5.6f),
                size = Size(12.8f, 12.8f),
                cornerRadius = CornerRadius(3.2f, 3.2f),
            )
        }
        strokeRounded(corners, tint, strokeW)
        drawRoundRect(tint, Offset(7.2f, 7.2f), Size(3.8f, 3.8f), CornerRadius(if (style == AppDesignStyle.AirmailPerf) 0.5f else 1.25f, if (style == AppDesignStyle.AirmailPerf) 0.5f else 1.25f))
        drawRoundRect(tint, Offset(13f, 7.2f), Size(3.8f, 3.8f), CornerRadius(if (style == AppDesignStyle.AirmailPerf) 0.5f else 1.25f, if (style == AppDesignStyle.AirmailPerf) 0.5f else 1.25f))
        drawRoundRect(tint, Offset(7.2f, 13f), Size(3.8f, 3.8f), CornerRadius(if (style == AppDesignStyle.AirmailPerf) 0.5f else 1.25f, if (style == AppDesignStyle.AirmailPerf) 0.5f else 1.25f))
        drawCircle(accentTint, 1.85f, Offset(15.1f, 15.1f))
        drawLine(accentTint, Offset(5.2f, 12f), Offset(18.8f, 12f), 1.8f, StrokeCap.Round)
    }
}

@Composable
fun IcoQrGenerate(
    size: Dp = 20.dp,
    tint: Color = LocalContentColor.current,
    accentTint: Color = CN.spark,
    modifier: Modifier = Modifier,
) {
    Svg24Canvas(size = size, modifier = modifier) {
        drawDuotoneRoundRect(3.2f, 3.2f, 7.4f, 7.4f, 2.4f, tint, 0.16f, 2.0f)
        drawRoundRect(tint, Offset(5.7f, 5.7f), Size(2.4f, 2.4f), CornerRadius(0.85f, 0.85f))
        drawDuotoneRoundRect(13.4f, 3.2f, 7.4f, 7.4f, 2.4f, tint, 0.16f, 2.0f)
        drawRoundRect(tint, Offset(15.9f, 5.7f), Size(2.4f, 2.4f), CornerRadius(0.85f, 0.85f))
        drawDuotoneRoundRect(3.2f, 13.4f, 7.4f, 7.4f, 2.4f, tint, 0.16f, 2.0f)
        drawRoundRect(tint, Offset(5.7f, 15.9f), Size(2.4f, 2.4f), CornerRadius(0.85f, 0.85f))
        drawRoundRect(tint, Offset(13.4f, 13.4f), Size(3.2f, 3.2f), CornerRadius(1.0f, 1.0f))
        drawRoundRect(tint, Offset(17.7f, 13.4f), Size(2.9f, 2.9f), CornerRadius(0.95f, 0.95f))
        drawRoundRect(tint, Offset(13.4f, 17.7f), Size(2.9f, 2.9f), CornerRadius(0.95f, 0.95f))
        drawCircle(accentTint, 1.85f, Offset(19.15f, 19.15f))
    }
}

@Composable
fun IcoDocScan(
    size: Dp = 20.dp,
    tint: Color = LocalContentColor.current,
    accentTint: Color = CN.spark,
    modifier: Modifier = Modifier,
) {
    val corners = rememberSvgPath("M3.4 8.2V6.6A3.2 3.2 0 0 1 6.6 3.4h1.6M15.8 3.4h1.6a3.2 3.2 0 0 1 3.2 3.2v1.6M20.6 15.8v1.6a3.2 3.2 0 0 1-3.2 3.2h-1.6M8.2 20.6H6.6a3.2 3.2 0 0 1-3.2-3.2v-1.6")
    val lines = rememberSvgPath("M9.4 10.1h5.2M9.4 13.0h5.2M9.4 15.8h3.0")
    val sparkle = rememberSvgPath("M18.6 2.8l0.6 1.8 1.8 0.6-1.8 0.6-0.6 1.8-0.6-1.8-1.8-0.6 1.8-0.6Z")
    Svg24Canvas(size = size, modifier = modifier) {
        strokeRounded(corners, tint, 2.15f)
        drawDuotoneRoundRect(6.9f, 6.2f, 10.2f, 11.6f, 2.6f, tint, 0.16f, 1.95f)
        strokeRounded(lines, tint, 1.85f)
        drawPath(sparkle, accentTint)
    }
}
