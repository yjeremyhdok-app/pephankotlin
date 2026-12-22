package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.scale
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

    var current by remember { mutableIntStateOf(0) }
    var exiting by remember { mutableStateOf(false) }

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
            delay(360)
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
        exit = fadeOut(tween(360)),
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
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = if (isLandscape) 12.dp else 40.dp, // pt-10 landscape:pt-3
                        bottom = if (isLandscape) 4.dp else 12.dp, // pb-3 landscape:pb-1
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PephanWordmark(
                    size = PephanWordmarkSize.Sm,
                    variant = PephanLogoVariant.Dark,
                    showMark = true,
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(CN.well)
                        .clickable { handleDone() }
                        .padding(horizontal = 16.dp, vertical = 6.dp), // px-4 py-1.5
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
                        (fadeIn(tween(300)) + slideInVertically(tween(300)) { with(density) { 20.dp.roundToPx() } })
                            .togetherWith(fadeOut(tween(300)) + slideOutVertically(tween(300)) { with(density) { -16.dp.roundToPx() } })
                    },
                    label = "intro_slide",
                ) { slideIdx ->
                    val slide = slides[slideIdx]
                    val iconScale = remember(slide.id) { Animatable(0.85f) }
                    val iconAlpha = remember(slide.id) { Animatable(0f) }

                    LaunchedEffect(slide.id) {
                        delay(80)
                        launch { iconAlpha.animateTo(1f, tween(320)) }
                        launch {
                            iconScale.animateTo(
                                1f,
                                spring(stiffness = 260f, dampingRatio = 22f / (2f * kotlin.math.sqrt(260f))),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .widthIn(max = 384.dp) // max-w-sm
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(30.dp))
                            .background(CN.surface)
                            .padding(if (isLandscape) 20.dp else 28.dp), // p-7 landscape:p-5
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Icon tile
                        if (!isLandscape) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 20.dp) // mb-5
                                    .graphicsLayer {
                                        alpha = iconAlpha.value
                                        scaleX = iconScale.value
                                        scaleY = iconScale.value
                                    }
                                    .size(64.dp) // w-16 h-16
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                slide.icon(32.dp, CN.ink) // w-8 h-8
                            }
                        }

                        // Label
                        Box(
                            modifier = Modifier
                                .padding(bottom = if (isLandscape) 8.dp else 12.dp) // mb-3 landscape:mb-2
                                .clip(RoundedCornerShape(999.dp))
                                .background(CN.accentSoft)
                                .padding(horizontal = 12.dp, vertical = 4.dp), // px-3 py-1
                        ) {
                            Text(
                                text = t("intro_overview_label").uppercase(),
                                color = CN.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 11.sp * 0.14f, // tracking-[0.14em]
                                fontFamily = CN.fontRounded,
                            )
                        }

                        // Title
                        Text(
                            text = slide.title,
                            color = CN.ink,
                            fontSize = if (isLandscape) 24.sp else 30.sp, // text-3xl landscape:text-2xl
                            fontWeight = FontWeight.Black,
                            letterSpacing = (if (isLandscape) 24.sp else 30.sp) * -0.025f,
                            fontFamily = CN.fontRounded,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 8.dp), // mb-2
                        )

                        Text(
                            text = slide.subtitle,
                            color = CN.secondary,
                            fontSize = 14.sp,
                            lineHeight = 22.sp, // leading-relaxed
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = if (isLandscape) 12.dp else 24.dp), // mb-6 landscape:mb-3
                        )

                        // Bullets
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 10.dp), // space-y-2.5 landscape:space-y-1.5
                        ) {
                            slide.bullets.forEachIndexed { i, bullet ->
                                val bAlpha = remember(slide.id, i) { Animatable(0f) }
                                val bOffsetX = remember(slide.id, i) { Animatable(-12f) }
                                LaunchedEffect(slide.id, i) {
                                    delay(160L + i * 70L)
                                    launch { bAlpha.animateTo(1f, tween(250)) }
                                    launch { bOffsetX.animateTo(0f, tween(250)) }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            alpha = bAlpha.value
                                            translationX = bOffsetX.value.dp.toPx()
                                        }
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(CN.well)
                                        .padding(
                                            horizontal = 12.dp,
                                            vertical = if (isLandscape) 8.dp else 10.dp, // px-3 py-2.5 landscape:py-2
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp), // gap-3
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp) // w-9 h-9
                                            .clip(CircleShape)
                                            .background(CN.surface),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        bullet.icon(18.dp, CN.ink) // w-[18px] h-[18px]
                                    }
                                    Text(
                                        text = bullet.text,
                                        color = CN.ink,
                                        fontSize = 14.sp,
                                        lineHeight = 19.sp, // leading-snug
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
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 16.dp), // gap-4 landscape:gap-2
            ) {
                // Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp), // gap-2
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    slides.indices.forEach { i ->
                        val dotWidth by animateDpAsState(
                            targetValue = if (i == current) 22.dp else 7.dp,
                            animationSpec = tween(220),
                            label = "intro_dot_$i",
                        )
                        Box(
                            modifier = Modifier
                                .clickable { current = i }
                                .padding(4.dp), // p-1
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(dotWidth)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (i == current) CN.accent else CN.tertiary),
                            )
                        }
                    }
                }

                // Next / Start button
                val nextInteraction = remember { MutableInteractionSource() }
                val nextPressed by nextInteraction.collectIsPressedAsState()
                val nextScale by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (nextPressed) 0.98f else 1f,
                    animationSpec = tween(80),
                    label = "intro_next_scale",
                )
                Box(
                    modifier = Modifier
                        .widthIn(max = 384.dp)
                        .fillMaxWidth()
                        .scale(nextScale)
                        .clip(RoundedCornerShape(999.dp))
                        .background(CN.ink)
                        .clickable(
                            interactionSource = nextInteraction,
                            indication = null,
                            onClick = ::handleNext,
                        )
                        .padding(vertical = 16.dp), // py-4
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isLast) t("intro_start") else t("intro_next"),
                        color = CN.inkInverse,
                        fontSize = 16.sp, // text-base
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                    )
                }
            }
        }
    }
}
