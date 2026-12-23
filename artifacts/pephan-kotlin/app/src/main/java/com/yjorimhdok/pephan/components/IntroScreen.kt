package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.components.cornernook.PephanWordmark
import com.yjorimhdok.pephan.components.cornernook.PephanWordmarkSize
import com.yjorimhdok.pephan.components.icons.IcoBox
import com.yjorimhdok.pephan.components.icons.IcoChecklist
import com.yjorimhdok.pephan.components.icons.IcoDockBars
import com.yjorimhdok.pephan.components.icons.IcoDockClock
import com.yjorimhdok.pephan.components.icons.IcoDollar
import com.yjorimhdok.pephan.components.icons.IcoLeaf
import com.yjorimhdok.pephan.components.icons.IcoLich
import com.yjorimhdok.pephan.components.icons.IcoNhom
import com.yjorimhdok.pephan.components.icons.IcoScale
import com.yjorimhdok.pephan.components.icons.IcoTinhHo
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.markIntroSeen
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Port 1:1 từ: artifacts/pephan/src/components/IntroScreen.tsx
 * Motion language aligned with SplashScreen.kt (easeOutExpo + damped spring + GPU-only graphicsLayer).
 */
private data class IntroBullet(
    val icon: @Composable (size: Dp, tint: Color) -> Unit,
    val text: String,
)

private data class IntroSlide(
    val id: String,
    val icon: @Composable (size: Dp, tint: Color) -> Unit,
    val title: String,
    val subtitle: String,
    val bullets: List<IntroBullet>,
)

@Composable
fun IntroScreen(
    prefs: SharedPreferences,
    onDone: () -> Unit,
) {
    val t = useT()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val easeOutExpo = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    var current by remember { mutableIntStateOf(0) }
    var exiting by remember { mutableStateOf(false) }

    // Mount entrance animations (GPU-only graphicsLayer, matches SplashScreen feel)
    val headerAlpha = remember { Animatable(0f) }
    val headerOffsetY = remember { Animatable(-10f) }
    val stageAlpha = remember { Animatable(0f) }
    val stageScale = remember { Animatable(0.95f) }
    val stageOffsetY = remember { Animatable(18f) }
    val footerAlpha = remember { Animatable(0f) }
    val footerOffsetY = remember { Animatable(14f) }

    LaunchedEffect(Unit) {
        launch {
            headerAlpha.animateTo(1f, tween(460, easing = easeOutExpo))
        }
        launch {
            headerOffsetY.animateTo(0f, tween(480, easing = easeOutExpo))
        }
        launch {
            delay(50)
            launch { stageAlpha.animateTo(1f, tween(480, easing = easeOutExpo)) }
            launch { stageScale.animateTo(1f, tween(520, easing = easeOutExpo)) }
            launch { stageOffsetY.animateTo(0f, tween(520, easing = easeOutExpo)) }
        }
        launch {
            delay(160)
            launch { footerAlpha.animateTo(1f, tween(460, easing = easeOutExpo)) }
            launch { footerOffsetY.animateTo(0f, tween(480, easing = easeOutExpo)) }
        }
    }

    val slides = listOf(
        IntroSlide(
            id = "hai_khoan",
            icon = { s, tint -> IcoScale(size = s, tint = tint) },
            title = t("intro_slide1_title"),
            subtitle = t("intro_slide1_sub"),
            bullets = listOf(
                IntroBullet({ s, tint -> IcoLeaf(size = s, tint = tint) }, t("intro_slide1_b1")),
                IntroBullet({ s, tint -> IcoLich(size = s, tint = tint) }, t("intro_slide1_b2")),
                IntroBullet({ s, tint -> IcoDollar(size = s, tint = tint) }, t("intro_slide1_b3")),
            ),
        ),
        IntroSlide(
            id = "lam_khoan",
            icon = { s, tint -> IcoBox(size = s, tint = tint) },
            title = t("intro_slide2_title"),
            subtitle = t("intro_slide2_sub"),
            bullets = listOf(
                IntroBullet({ s, tint -> IcoTinhHo(size = s, tint = tint) }, t("intro_slide2_b1")),
                IntroBullet({ s, tint -> IcoBox(size = s, tint = tint) }, t("intro_slide2_b2")),
                IntroBullet({ s, tint -> IcoNhom(size = s, tint = tint) }, t("intro_slide2_b3")),
            ),
        ),
        IntroSlide(
            id = "lam_cong",
            icon = { s, tint -> IcoLich(size = s, tint = tint) },
            title = t("intro_slide3_title"),
            subtitle = t("intro_slide3_sub"),
            bullets = listOf(
                IntroBullet({ s, tint -> IcoChecklist(size = s, tint = tint) }, t("intro_slide3_b1")),
                IntroBullet({ s, tint -> IcoDockClock(size = s, tint = tint) }, t("intro_slide3_b2")),
                IntroBullet({ s, tint -> IcoDockBars(size = s, tint = tint) }, t("intro_slide3_b3")),
            ),
        ),
    )

    fun handleDone() {
        if (exiting) return
        markIntroSeen(prefs)
        exiting = true
        scope.launch {
            delay(420)
            onDone()
        }
    }

    fun handleNext() {
        if (current < slides.lastIndex) {
            current += 1
        } else {
            handleDone()
        }
    }

    val isLast = current == slides.lastIndex

    AnimatedVisibility(
        visible = !exiting,
        exit = fadeOut(tween(400, easing = FastOutSlowInEasing)) +
            scaleOut(tween(400, easing = FastOutSlowInEasing), targetScale = 0.98f),
        modifier = Modifier
            .fillMaxSize()
            .zIndex(9990f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CN.canvas),
        ) {
            // Header: brand mark + skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = headerAlpha.value
                        translationY = headerOffsetY.value.dp.toPx()
                    }
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = if (isLandscape) 12.dp else 40.dp,
                        bottom = if (isLandscape) 4.dp else 12.dp,
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PephanWordmark(
                    size = PephanWordmarkSize.Sm,
                    variant = PephanLogoVariant.Dark,
                    showMark = true,
                )

                val skipInteraction = remember { MutableInteractionSource() }
                val skipPressed by skipInteraction.collectIsPressedAsState()
                val skipScale by animateFloatAsState(
                    targetValue = if (skipPressed) 0.94f else 1f,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 480f),
                    label = "intro_skip_scale",
                )
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = skipScale
                            scaleY = skipScale
                        }
                        .clip(RoundedCornerShape(999.dp))
                        .background(CN.well)
                        .clickable(
                            interactionSource = skipInteraction,
                            indication = null,
                            onClick = ::handleDone,
                        )
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = t("intro_skip"),
                        color = CN.secondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                    )
                }
            }

            // Slide content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = stageAlpha.value
                        scaleX = stageScale.value
                        scaleY = stageScale.value
                        translationY = stageOffsetY.value.dp.toPx()
                    }
                    .then(if (isLandscape) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = if (isLandscape) 8.dp else 0.dp,
                        bottom = if (isLandscape) 8.dp else 16.dp,
                    ),
                contentAlignment = if (isLandscape) Alignment.TopCenter else Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = current,
                    transitionSpec = {
                        val forward = targetState > initialState
                        val enter = fadeIn(tween(420, easing = easeOutExpo)) +
                            slideInVertically(tween(460, easing = easeOutExpo)) {
                                with(density) { (if (forward) 18 else -18).dp.roundToPx() }
                            } +
                            scaleIn(tween(460, easing = easeOutExpo), initialScale = 0.95f)
                        val exit = fadeOut(tween(220, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(260, easing = FastOutSlowInEasing)) {
                                with(density) { (if (forward) -12 else 12).dp.roundToPx() }
                            } +
                            scaleOut(tween(260, easing = FastOutSlowInEasing), targetScale = 0.97f)
                        (enter togetherWith exit).using(SizeTransform(clip = false))
                    },
                    label = "intro_slide",
                ) { slideIdx ->
                    val slide = slides[slideIdx]
                    val iconScale = remember(slide.id) { Animatable(0.8f) }
                    val iconAlpha = remember(slide.id) { Animatable(0f) }
                    val badgeAlpha = remember(slide.id) { Animatable(0f) }
                    val badgeOffsetY = remember(slide.id) { Animatable(6f) }
                    val titleAlpha = remember(slide.id) { Animatable(0f) }
                    val titleOffsetY = remember(slide.id) { Animatable(8f) }
                    val subAlpha = remember(slide.id) { Animatable(0f) }
                    val subOffsetY = remember(slide.id) { Animatable(6f) }

                    LaunchedEffect(slide.id) {
                        launch {
                            delay(60)
                            launch { iconAlpha.animateTo(1f, tween(320, easing = easeOutExpo)) }
                            launch {
                                iconScale.animateTo(
                                    1f,
                                    spring(
                                        stiffness = 260f,
                                        dampingRatio = 22f / (2f * kotlin.math.sqrt(260f)),
                                    ),
                                )
                            }
                        }
                        launch {
                            delay(100)
                            launch { badgeAlpha.animateTo(1f, tween(380, easing = easeOutExpo)) }
                            launch { badgeOffsetY.animateTo(0f, tween(400, easing = easeOutExpo)) }
                        }
                        launch {
                            delay(150)
                            launch { titleAlpha.animateTo(1f, tween(400, easing = easeOutExpo)) }
                            launch { titleOffsetY.animateTo(0f, tween(420, easing = easeOutExpo)) }
                        }
                        launch {
                            delay(210)
                            launch { subAlpha.animateTo(1f, tween(400, easing = easeOutExpo)) }
                            launch { subOffsetY.animateTo(0f, tween(420, easing = easeOutExpo)) }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .widthIn(max = 384.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(30.dp))
                            .background(CN.surface)
                            .padding(if (isLandscape) 20.dp else 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Icon tile
                        if (!isLandscape) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 20.dp)
                                    .graphicsLayer {
                                        alpha = iconAlpha.value
                                        scaleX = iconScale.value
                                        scaleY = iconScale.value
                                    }
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                slide.icon(32.dp, CN.ink)
                            }
                        }

                        // Label
                        Box(
                            modifier = Modifier
                                .padding(bottom = if (isLandscape) 8.dp else 12.dp)
                                .graphicsLayer {
                                    alpha = badgeAlpha.value
                                    translationY = badgeOffsetY.value.dp.toPx()
                                }
                                .clip(RoundedCornerShape(999.dp))
                                .background(CN.accentSoft)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = t("intro_overview_label").uppercase(),
                                color = CN.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 11.sp * 0.14f,
                                fontFamily = CN.fontRounded,
                            )
                        }

                        // Title
                        Text(
                            text = slide.title,
                            color = CN.ink,
                            fontSize = if (isLandscape) 24.sp else 30.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (if (isLandscape) 24.sp else 30.sp) * -0.025f,
                            fontFamily = CN.fontRounded,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(bottom = 8.dp)
                                .graphicsLayer {
                                    alpha = titleAlpha.value
                                    translationY = titleOffsetY.value.dp.toPx()
                                },
                        )

                        Text(
                            text = slide.subtitle,
                            color = CN.secondary,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(bottom = if (isLandscape) 12.dp else 24.dp)
                                .graphicsLayer {
                                    alpha = subAlpha.value
                                    translationY = subOffsetY.value.dp.toPx()
                                },
                        )

                        // Bullets
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 10.dp),
                        ) {
                            slide.bullets.forEachIndexed { i, bullet ->
                                val bAlpha = remember(slide.id, i) { Animatable(0f) }
                                val bOffsetX = remember(slide.id, i) { Animatable(-10f) }
                                val bOffsetY = remember(slide.id, i) { Animatable(4f) }
                                LaunchedEffect(slide.id, i) {
                                    delay(250L + i * 70L)
                                    launch { bAlpha.animateTo(1f, tween(360, easing = easeOutExpo)) }
                                    launch { bOffsetX.animateTo(0f, tween(400, easing = easeOutExpo)) }
                                    launch { bOffsetY.animateTo(0f, tween(400, easing = easeOutExpo)) }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            alpha = bAlpha.value
                                            translationX = bOffsetX.value.dp.toPx()
                                            translationY = bOffsetY.value.dp.toPx()
                                        }
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(CN.well)
                                        .padding(
                                            horizontal = 12.dp,
                                            vertical = if (isLandscape) 8.dp else 10.dp,
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(CN.surface),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        bullet.icon(18.dp, CN.ink)
                                    }
                                    Text(
                                        text = bullet.text,
                                        color = CN.ink,
                                        fontSize = 14.sp,
                                        lineHeight = 19.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = CN.fontBody,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = footerAlpha.value
                        translationY = footerOffsetY.value.dp.toPx()
                    }
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 16.dp),
            ) {
                // Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    slides.indices.forEach { i ->
                        val active = i == current
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 24.dp else 7.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                            label = "intro_dot_$i",
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (active) CN.accent else CN.tertiary,
                            animationSpec = tween(280, easing = easeOutExpo),
                            label = "intro_dot_color_$i",
                        )
                        Box(
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { current = i }
                                .padding(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(dotWidth)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(dotColor),
                            )
                        }
                    }
                }

                // Next / Start button
                val nextInteraction = remember { MutableInteractionSource() }
                val nextPressed by nextInteraction.collectIsPressedAsState()
                val nextScale by animateFloatAsState(
                    targetValue = if (nextPressed) 0.96f else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
                    label = "intro_next_scale",
                )
                Box(
                    modifier = Modifier
                        .widthIn(max = 384.dp)
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = nextScale
                            scaleY = nextScale
                        }
                        .clip(RoundedCornerShape(999.dp))
                        .background(CN.ink)
                        .clickable(
                            interactionSource = nextInteraction,
                            indication = null,
                            onClick = ::handleNext,
                        )
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = isLast,
                        transitionSpec = {
                            (fadeIn(tween(240, easing = easeOutExpo)) +
                                slideInVertically(tween(260, easing = easeOutExpo)) { it / 3 })
                                .togetherWith(
                                    fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                                        slideOutVertically(tween(160, easing = FastOutSlowInEasing)) { -it / 3 },
                                )
                        },
                        label = "intro_next_label",
                    ) { last ->
                        Text(
                            text = if (last) t("intro_start") else t("intro_next"),
                            color = CN.inkInverse,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                }
            }
        }
    }
}
