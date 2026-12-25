package com.yjorimhdok.pephan.components.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.theme.AppDesignStyle
import com.yjorimhdok.pephan.theme.CN
import kotlin.math.roundToInt

/**
 * Themed BottomSheet across all 4 design languages:
 * - Corner Nook: clean monochrome rounded sheet
 * - Ribbon Relief: ridge hairline border + amber→poppy gradient grab handle
 * - Airmail Perf: top diagonal airmail stripe bar + navy handle + perforation divider
 * - iOS Liquid Glass: frosted translucent glass sheet + specular top rim + SF grabber
 */
@Composable
fun BottomSheet(
    open: Boolean,
    onClose: () -> Unit,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val config = LocalConfiguration.current
    val maxSheetHeight = (config.screenHeightDp * 0.88f).dp
    var dragOffsetY by remember(open) { mutableFloatStateOf(0f) }

    val scrimColor = when {
        CN.isIos -> Color.Black.copy(alpha = 0.34f)
        CN.isStamp -> Color(0xFF0A102E).copy(alpha = 0.44f)
        else -> Color(0x6115171C)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = open,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.zIndex(40f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = onClose,
                    ),
            )
        }

        AnimatedVisibility(
            visible = open,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f),
                initialOffsetY = { it },
            ),
            exit = slideOutVertically(
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f),
                targetOffsetY = { it },
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(50f),
        ) {
            val style = CN.style
            val shape = RoundedCornerShape(topStart = CN.sheetRadius, topEnd = CN.sheetRadius)

            val sheetSurfaceModifier = when (style) {
                AppDesignStyle.CornerNook -> Modifier
                    .shadow(32.dp, shape, ambientColor = Color(0x1F15171C), spotColor = Color(0x1F15171C))
                    .clip(shape)
                    .background(CN.surface)

                AppDesignStyle.RibbonRelief -> Modifier
                    .shadow(28.dp, shape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
                    .clip(shape)
                    .background(CN.surface)
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(listOf(CN.rimTop, CN.cardBorder)),
                        shape = shape,
                    )

                AppDesignStyle.AirmailPerf -> Modifier
                    .shadow(26.dp, shape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
                    .clip(shape)
                    .background(CN.surface)
                    .border(1.dp, CN.cardBorder, shape)

                AppDesignStyle.IosGlass -> {
                    val glassFill = if (CN.isDark) {
                        Color(0xFF1C1C22).copy(alpha = 0.90f)
                    } else {
                        Color.White.copy(alpha = 0.88f)
                    }
                    Modifier
                        .shadow(30.dp, shape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
                        .clip(shape)
                        .background(glassFill)
                        .border(
                            width = 0.9.dp,
                            brush = Brush.verticalGradient(
                                0.0f to CN.rimTop,
                                0.35f to CN.rimBottom.copy(alpha = 0.35f),
                                1.0f to Color.Transparent,
                            ),
                            shape = shape,
                        )
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 576.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .offset { IntOffset(0, dragOffsetY.roundToInt().coerceAtLeast(0)) }
                    .then(sheetSurfaceModifier)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetY > 100f) onClose()
                                dragOffsetY = 0f
                            },
                            onDragCancel = { dragOffsetY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                            },
                        )
                    },
            ) {
                if (style == AppDesignStyle.AirmailPerf) {
                    AirmailStripeBar(height = 6.dp)
                }

                // Grab handle crafted per theme
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = if (style == AppDesignStyle.AirmailPerf) 10.dp else 11.dp,
                            bottom = 8.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when (style) {
                        AppDesignStyle.RibbonRelief -> Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(CN.ribbonLow, CN.ribbonHigh))),
                        )
                        AppDesignStyle.AirmailPerf -> Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(CN.ink.copy(alpha = 0.72f)),
                        )
                        AppDesignStyle.IosGlass -> Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(CN.tertiary.copy(alpha = 0.55f)),
                        )
                        AppDesignStyle.CornerNook -> Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(CN.well),
                        )
                    }
                }

                if (!title.isNullOrEmpty()) {
                    Text(
                        text = title,
                        color = CN.ink,
                        fontFamily = CN.fontRounded,
                        fontWeight = if (style == AppDesignStyle.IosGlass) FontWeight.Bold else FontWeight.ExtraBold,
                        fontSize = if (style == AppDesignStyle.IosGlass) 17.sp else 18.sp,
                        letterSpacing = if (style == AppDesignStyle.IosGlass) (-0.25).sp else (-0.36).sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .padding(bottom = 12.dp),
                    )
                    when (style) {
                        AppDesignStyle.AirmailPerf -> PerforationDivider(
                            color = CN.hairline,
                            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp),
                        )
                        AppDesignStyle.IosGlass -> HorizontalDivider(
                            thickness = 0.5.dp,
                            color = CN.hairline.copy(alpha = 0.55f),
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                        else -> Unit
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 32.dp),
                    content = content,
                )
            }
        }
    }
}
