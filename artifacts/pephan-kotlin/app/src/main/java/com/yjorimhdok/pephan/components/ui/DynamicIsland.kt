package com.yjorimhdok.pephan.components.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.lib.SoundEngine
import com.yjorimhdok.pephan.theme.AppDesignStyle
import com.yjorimhdok.pephan.theme.CN
import com.yjorimhdok.pephan.theme.CNMotion
import kotlinx.coroutines.delay

/**
 * Theme-crafted Dynamic Island pill:
 * - Corner Nook: sleek monochrome ink pill
 * - Ribbon Relief: pine survey pill with subtle rim + amber→poppy dot
 * - Airmail Perf: navy dispatch pill (14.dp rounded square) + vermilion dot
 * - iOS Liquid Glass: authentic pitch-black Apple Dynamic Island capsule
 */
@Stable
class DynamicIslandController(private val sound: SoundEngine? = null) {
    var message: String by mutableStateOf("")
        private set
    var icon: (@Composable () -> Unit)? by mutableStateOf(null)
        private set
    var visible: Boolean by mutableStateOf(false)
        private set
    var durationMs: Long by mutableLongStateOf(2500L)
        private set
    var token: Long by mutableLongStateOf(0L)
        private set

    fun show(
        message: String,
        icon: (@Composable () -> Unit)? = null,
        durationMs: Long = 2500L,
    ) {
        this.message = message
        this.icon = icon
        this.durationMs = durationMs
        this.visible = true
        this.token = System.nanoTime()
        sound?.success()
    }

    fun hide() {
        visible = false
    }
}

val LocalDynamicIsland = staticCompositionLocalOf<DynamicIslandController> {
    error("useDynamicIsland must be used within DynamicIslandProvider")
}

@Composable
fun DynamicIslandProvider(
    controller: DynamicIslandController = remember { DynamicIslandController() },
    content: @Composable () -> Unit,
) {
    LaunchedEffect(controller.token, controller.visible) {
        if (controller.visible) {
            delay(controller.durationMs)
            controller.hide()
        }
    }

    CompositionLocalProvider(LocalDynamicIsland provides controller) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()

            AnimatedVisibility(
                visible = controller.visible,
                enter = fadeIn(tween(260, easing = CNMotion.EaseOutExpo)) +
                    slideInVertically(CNMotion.OffsetSpring) { -it } +
                    scaleIn(tween(300, easing = CNMotion.EaseOutExpo), initialScale = 0.88f),
                exit = fadeOut(tween(180, easing = CNMotion.EaseOutSoft)) +
                    slideOutVertically(tween(220, easing = CNMotion.EaseOutSoft)) { -it } +
                    scaleOut(tween(200, easing = CNMotion.EaseOutSoft), targetScale = 0.90f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 14.dp)
                    .zIndex(120f),
            ) {
                val style = CN.style
                val shape = when (style) {
                    AppDesignStyle.AirmailPerf -> RoundedCornerShape(14.dp)
                    else -> RoundedCornerShape(999.dp)
                }
                val bg = when (style) {
                    AppDesignStyle.IosGlass -> CN.surface
                    else -> CN.cardInkBg
                }
                val fg = when (style) {
                    AppDesignStyle.IosGlass -> CN.ink
                    else -> CN.cardInkFg
                }
                val borderMod = when (style) {
                    AppDesignStyle.IosGlass -> Modifier.border(0.9.dp, CN.cardBorder, shape)
                    AppDesignStyle.RibbonRelief -> Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), shape)
                    AppDesignStyle.AirmailPerf -> Modifier.border(1.dp, Color.White.copy(alpha = 0.22f), shape)
                    AppDesignStyle.CornerNook -> Modifier
                }

                Row(
                    modifier = Modifier
                        .widthIn(min = 160.dp)
                        .shadow(
                            elevation = CN.dockShadowElevation,
                            shape = shape,
                            ambientColor = CN.dockShadow,
                            spotColor = CN.dockShadow,
                        )
                        .clip(shape)
                        .background(bg)
                        .then(borderMod)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    val ic = controller.icon
                    if (ic != null) {
                        ic()
                    } else if (style == AppDesignStyle.RibbonRelief) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(CN.ribbonLow, CN.ribbonHigh))),
                        )
                    } else if (style == AppDesignStyle.AirmailPerf) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(CN.spark),
                        )
                    } else {
                        val logoVariant = if (style == AppDesignStyle.IosGlass && !CN.isDark) {
                            PephanLogoVariant.Dark
                        } else {
                            PephanLogoVariant.Light
                        }
                        PephanLogoMark(size = 18.dp, variant = logoVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = controller.message,
                        color = fg,
                        fontFamily = CN.fontRounded,
                        fontWeight = if (style == AppDesignStyle.IosGlass) FontWeight.SemiBold else FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun useDynamicIsland(): DynamicIslandController = LocalDynamicIsland.current
