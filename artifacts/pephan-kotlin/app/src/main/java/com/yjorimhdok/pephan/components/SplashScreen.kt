package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.components.cornernook.PephanWordmark
import com.yjorimhdok.pephan.components.cornernook.PephanWordmarkSize
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Port 1:1 từ: artifacts/pephan/src/components/SplashScreen.tsx
 */
@Composable
fun SplashScreen(
    prefs: SharedPreferences? = null,
    onDone: () -> Unit,
) {
    var phase by remember { mutableStateOf("in") }
    val t = useT()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val easeOutExpo = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    // Logo block animations
    val blockAlpha = remember { Animatable(0f) }
    val blockScale = remember { Animatable(0.86f) }
    val blockOffsetY = remember { Animatable(16f) }

    // Mark animations
    val markScale = remember { Animatable(0.8f) }
    val markAlpha = remember { Animatable(0f) }

    // Wordmark animations
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkOffsetY = remember { Animatable(6f) }

    // Tagline animations
    val taglineAlpha = remember { Animatable(0f) }
    val taglineOffsetY = remember { Animatable(4f) }

    // Welcome animations
    val welcomeAlpha = remember { Animatable(0f) }
    val welcomeOffsetY = remember { Animatable(4f) }

    // Loading dots container
    val dotsAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { blockAlpha.animateTo(1f, tween(480, easing = easeOutExpo)) }
        launch { blockScale.animateTo(1f, tween(480, easing = easeOutExpo)) }
        launch { blockOffsetY.animateTo(0f, tween(480, easing = easeOutExpo)) }

        launch {
            delay(80)
            launch { markAlpha.animateTo(1f, tween(300)) }
            launch {
                markScale.animateTo(
                    1f,
                    spring(
                        stiffness = 260f,
                        dampingRatio = 22f / (2f * kotlin.math.sqrt(260f)),
                    ),
                )
            }
        }

        launch {
            delay(140)
            launch { wordmarkAlpha.animateTo(1f, tween(400)) }
            launch { wordmarkOffsetY.animateTo(0f, tween(400)) }
        }

        launch {
            delay(240)
            launch { taglineAlpha.animateTo(1f, tween(400)) }
            launch { taglineOffsetY.animateTo(0f, tween(400)) }
        }

        launch {
            delay(340)
            launch { welcomeAlpha.animateTo(1f, tween(400)) }
            launch { welcomeOffsetY.animateTo(0f, tween(400)) }
        }

        launch {
            delay(550)
            dotsAlpha.animateTo(1f, tween(350))
        }
    }

    LaunchedEffect(onDone) {
        launch {
            delay(400)
            phase = "hold"
        }
        launch {
            delay(1400)
            phase = "out"
        }
        launch {
            delay(1900)
            onDone()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_dots")

    AnimatedVisibility(
        visible = phase != "out",
        exit = fadeOut(animationSpec = tween(400, easing = FastOutSlowInEasing)),
        modifier = Modifier
            .fillMaxSize()
            .zIndex(9999f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CN.canvas),
            contentAlignment = Alignment.Center,
        ) {
            SeasonalOverlay(isSplash = true, prefs = prefs)

            // Logo block
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .graphicsLayer {
                        alpha = blockAlpha.value
                        scaleX = blockScale.value
                        scaleY = blockScale.value
                        translationY = blockOffsetY.value.dp.toPx()
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp), // gap-5
            ) {
                // Corner Nook notched Ink squircle brand mark
                Box(
                    modifier = Modifier.graphicsLayer {
                        alpha = markAlpha.value
                        scaleX = markScale.value
                        scaleY = markScale.value
                    },
                ) {
                    PephanLogoMark(size = 104.dp, variant = PephanLogoVariant.Dark)
                }

                // App name
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            alpha = wordmarkAlpha.value
                            translationY = wordmarkOffsetY.value.dp.toPx()
                        },
                    ) {
                        PephanWordmark(
                            size = PephanWordmarkSize.Lg,
                            variant = PephanLogoVariant.Dark,
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp)) // mt-2

                    Text(
                        text = t("app_tagline"),
                        color = CN.secondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = CN.fontBody,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            alpha = taglineAlpha.value
                            translationY = taglineOffsetY.value.dp.toPx()
                        },
                    )

                    Spacer(modifier = Modifier.height(16.dp)) // mt-4

                    Text(
                        text = t("welcome").uppercase(),
                        color = CN.tertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 11.sp * 0.16f, // tracking-[0.16em]
                        fontFamily = CN.fontRounded,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            alpha = welcomeAlpha.value
                            translationY = welcomeOffsetY.value.dp.toPx()
                        },
                    )
                }
            }

            // Subtle loading dots
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (isLandscape) 16.dp else 56.dp) // bottom-14 landscape:bottom-4
                    .alpha(dotsAlpha.value),
                horizontalArrangement = Arrangement.spacedBy(8.dp), // gap-2
                verticalAlignment = Alignment.CenterVertically,
            ) {
                (0..2).forEach { i ->
                    val delayMs = i * 180
                    val dotOpacity by infiniteTransition.animateFloat(
                        initialValue = 0.25f,
                        targetValue = 0.25f,
                        animationSpec = infiniteRepeatable(
                            animation = keyframes {
                                durationMillis = 900
                                0.25f at 0 using FastOutSlowInEasing
                                1f at 450 using FastOutSlowInEasing
                                0.25f at 900
                            },
                            repeatMode = RepeatMode.Restart,
                            initialStartOffset = androidx.compose.animation.core.StartOffset(delayMs),
                        ),
                        label = "dot_opacity_$i",
                    )
                    val dotOffsetY by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 0f,
                        animationSpec = infiniteRepeatable(
                            animation = keyframes {
                                durationMillis = 900
                                0f at 0 using FastOutSlowInEasing
                                -4f at 450 using FastOutSlowInEasing
                                0f at 900
                            },
                            repeatMode = RepeatMode.Restart,
                            initialStartOffset = androidx.compose.animation.core.StartOffset(delayMs),
                        ),
                        label = "dot_y_$i",
                    )

                    Box(
                        modifier = Modifier
                            .offset(y = dotOffsetY.dp)
                            .alpha(dotOpacity)
                            .size(8.dp) // w-2 h-2
                            .clip(CircleShape)
                            .background(if (i == 1) CN.accent else CN.ink),
                    )
                }
            }
        }
    }
}
