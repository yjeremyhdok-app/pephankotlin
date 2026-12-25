package com.yjorimhdok.pephan.components.cornernook

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.ui.AirmailStripeBar
import com.yjorimhdok.pephan.components.ui.PostalPostmarkStamp
import com.yjorimhdok.pephan.components.ui.TopographicContourOverlay
import com.yjorimhdok.pephan.components.ui.dashedStampBorder
import com.yjorimhdok.pephan.components.ui.liquidGlassChrome
import com.yjorimhdok.pephan.components.ui.themeAccentBrush
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.theme.AppDesignStyle
import com.yjorimhdok.pephan.theme.CN
import com.yjorimhdok.pephan.theme.CNMotion
import com.yjorimhdok.pephan.theme.getAvatarPastel
import com.yjorimhdok.pephan.theme.getInitials
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Shared signature primitives adapted across all 4 design languages:
 * Corner Nook · Ribbon Relief · Airmail Perf · iOS Liquid Glass
 */

/* ─────────────────────────────────────────────────────────────
 * PastelAvatar
 * Six pastel identity discs with dark same-hue initial.
 * ───────────────────────────────────────────────────────────── */
enum class AvatarRing {
    Unseen,
    Seen,
    White,
    None,
}

@Composable
fun PastelAvatar(
    name: String? = null,
    seed: Any? = null,
    size: Dp = 40.dp,
    ring: AvatarRing = AvatarRing.None,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
) {
    val pastel = remember(seed, name) { getAvatarPastel(seed ?: name ?: "P") }
    val initial = remember(name) { getInitials(name) }
    val fontSize = max(11, (size.value * 0.42f).roundToInt()).sp

    val accentColor = CN.accent
    val canvasColor = CN.canvas
    val hairlineColor = CN.hairline
    val surfaceColor = CN.surface

    val ringModifier = when (ring) {
        AvatarRing.Unseen -> Modifier.drawBehind {
            val outerStroke = 2.5.dp.toPx()
            val innerStroke = 2.dp.toPx()
            drawCircle(
                color = accentColor,
                radius = (this.size.minDimension / 2f) + (outerStroke / 2f),
                style = Stroke(width = outerStroke),
            )
            drawCircle(
                color = canvasColor,
                radius = (this.size.minDimension / 2f) - (innerStroke / 2f),
                style = Stroke(width = innerStroke),
            )
        }
        AvatarRing.Seen -> Modifier.drawBehind {
            val stroke = 2.dp.toPx()
            drawCircle(
                color = hairlineColor,
                radius = (this.size.minDimension / 2f) + (stroke / 2f),
                style = Stroke(width = stroke),
            )
        }
        AvatarRing.White -> Modifier.drawBehind {
            val stroke = 2.5.dp.toPx()
            drawCircle(
                color = surfaceColor,
                radius = (this.size.minDimension / 2f) + (stroke / 2f),
                style = Stroke(width = stroke),
            )
        }
        AvatarRing.None -> Modifier
    }

    Box(
        modifier = modifier
            .then(if (dimmed) Modifier.alpha(0.45f) else Modifier)
            .then(ringModifier)
            .size(size)
            .clip(CircleShape)
            .background(pastel.bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            color = pastel.fg,
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = CN.fontRounded,
            maxLines = 1,
        )
    }
}

/* ─────────────────────────────────────────────────────────────
 * NookInkCard
 * Bespoke hero ink card for each design system:
 * - Corner Nook: notched squircle + Tomato disc
 * - Ribbon Relief: pine plinth + contour rings + amber→poppy top ribbon
 * - Airmail Perf: navy parcel + diagonal airmail stripe + dashed frame + postmark
 * - iOS Liquid Glass: luminous sapphire glass gradient + specular rim + glowing orb
 * ───────────────────────────────────────────────────────────── */
@Composable
fun NookInkCard(
    modifier: Modifier = Modifier,
    badge: (@Composable BoxScope.() -> Unit)? = null,
    badgeSize: Dp = 48.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val style = CN.style
    val cardBg = CN.cardInkBg
    val cardFg = CN.cardInkFg
    val accentBrush = themeAccentBrush()

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.975f else 1f,
        animationSpec = CNMotion.PressSpring,
        label = "NookInkCardScale",
    )

    val clickModifier = if (onClick != null) {
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
    } else {
        Modifier
    }

    when (style) {
        AppDesignStyle.CornerNook -> {
            val gap = 7.dp
            val notch = badgeSize + gap
            val accentColor = CN.accent

            Box(modifier = modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawBehind {
                            val cardRadius = 30.dp.toPx()
                            val notchPx = notch.toPx()
                            val notchRadius = 24.dp.toPx()
                            val blend16 = 16.dp.toPx()
                            val blend24 = 24.dp.toPx()

                            drawRoundRect(
                                color = cardBg,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = CornerRadius(cardRadius, cardRadius),
                            )
                            drawRoundRect(
                                color = Color.Transparent,
                                topLeft = Offset(size.width - notchPx, 0f),
                                size = Size(notchPx, notchPx),
                                cornerRadius = CornerRadius(notchRadius, notchRadius),
                                blendMode = BlendMode.Clear,
                            )
                            drawRect(
                                color = Color.Transparent,
                                topLeft = Offset(size.width - (notchPx - blend16), 0f),
                                size = Size((notchPx - blend16).coerceAtLeast(0f), blend24),
                                blendMode = BlendMode.Clear,
                            )
                            drawRect(
                                color = Color.Transparent,
                                topLeft = Offset(size.width - blend24, 0f),
                                size = Size(blend24, (notchPx - blend16).coerceAtLeast(0f)),
                                blendMode = BlendMode.Clear,
                            )
                        },
                )

                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(badgeSize)
                            .clip(CircleShape)
                            .background(accentColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides Color.White) {
                            badge()
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(clickModifier)
                        .padding(20.dp),
                ) {
                    CompositionLocalProvider(LocalContentColor provides cardFg) {
                        content()
                    }
                }
            }
        }

        AppDesignStyle.RibbonRelief -> {
            val shape = RoundedCornerShape(24.dp)
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .shadow(16.dp, shape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
                    .clip(shape)
                    .background(cardBg)
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f)),
                        ),
                        shape = shape,
                    )
                    .then(clickModifier),
            ) {
                TopographicContourOverlay(
                    color = Color.White,
                    modifier = Modifier.matchParentSize(),
                )
                // Signature amber -> poppy elevation ribbon along the top edge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(Brush.horizontalGradient(listOf(CN.ribbonLow, CN.ribbonHigh)))
                        .align(Alignment.TopCenter),
                )
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 18.dp, end = 16.dp)
                            .size(badgeSize)
                            .shadow(10.dp, CircleShape, ambientColor = CN.ribbonHigh, spotColor = CN.ribbonHigh)
                            .clip(CircleShape)
                            .background(accentBrush)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides Color.White) {
                            badge()
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = if (badge != null) 20.dp else 20.dp, top = 22.dp, bottom = 20.dp),
                ) {
                    CompositionLocalProvider(LocalContentColor provides cardFg) {
                        content()
                    }
                }
            }
        }

        AppDesignStyle.AirmailPerf -> {
            val shape = RoundedCornerShape(18.dp)
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .shadow(14.dp, shape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
                    .clip(shape)
                    .background(cardBg)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                    .then(clickModifier),
            ) {
                // Classic diagonal airmail stripe bar across the top edge
                AirmailStripeBar(
                    height = 5.5.dp,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                // Inner perforated stamp frame
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(top = 5.5.dp)
                        .dashedStampBorder(
                            color = Color.White.copy(alpha = 0.22f),
                            cornerRadius = 12.dp,
                            strokeWidth = 1.dp,
                            dash = 5.dp,
                            gap = 4.dp,
                            inset = 6.dp,
                        ),
                )
                // Subtle vintage cancellation postmark stamp
                PostalPostmarkStamp(
                    color = Color.White.copy(alpha = 0.11f),
                    size = 84.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 2.dp),
                )
                if (badge != null) {
                    val sealShape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 19.dp, end = 16.dp)
                            .size(badgeSize)
                            .shadow(8.dp, sealShape, ambientColor = CN.spark, spotColor = CN.spark)
                            .clip(sealShape)
                            .background(CN.spark)
                            .border(1.dp, Color.White.copy(alpha = 0.28f), sealShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides Color.White) {
                            badge()
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
                ) {
                    CompositionLocalProvider(LocalContentColor provides cardFg) {
                        content()
                    }
                }
            }
        }

        AppDesignStyle.IosGlass -> {
            val shape = RoundedCornerShape(26.dp)
            val heroBrush = if (CN.isDark) {
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0A2E6E), Color(0xFF0E1D44), Color(0xFF231854)),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 600f),
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0E47AD), Color(0xFF0B2A72), Color(0xFF31247A)),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 600f),
                )
            }
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .shadow(22.dp, shape, ambientColor = CN.accent.copy(alpha = 0.35f), spotColor = CN.dockShadow)
                    .clip(shape)
                    .background(heroBrush)
                    .drawWithContent {
                        // Luminous cyan ambient glow near top-right
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x5548C6FF), Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.14f),
                                radius = size.maxDimension * 0.6f,
                            ),
                            radius = size.maxDimension * 0.6f,
                            center = Offset(size.width * 0.88f, size.height * 0.14f),
                        )
                        // Curved top glass sheen reflection
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.22f),
                                0.42f to Color.Transparent,
                                1.0f to Color.Transparent,
                            ),
                        )
                        drawContent()
                    }
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.48f),
                            0.45f to Color.White.copy(alpha = 0.14f),
                            1.0f to Color.White.copy(alpha = 0.06f),
                        ),
                        shape = shape,
                    )
                    .then(clickModifier),
            ) {
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 16.dp, end = 16.dp)
                            .size(badgeSize)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.12f)),
                                ),
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.58f), Color.White.copy(alpha = 0.14f)),
                                ),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides Color.White) {
                            badge()
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                ) {
                    CompositionLocalProvider(LocalContentColor provides cardFg) {
                        content()
                    }
                }
            }
        }
    }
}

/* ─────────────────────────────────────────────────────────────
 * NookCard
 * Adapts automatically across all 4 styles via Modifier.themeSurface.
 * ───────────────────────────────────────────────────────────── */
enum class NookCardRadius(val dp: Dp) {
    Card(30.dp),
    Tile(26.dp),
    Compact(22.dp),
}

enum class NookCardTone {
    Surface,
    Well,
    Ink,
}

@Composable
fun NookCard(
    modifier: Modifier = Modifier,
    radius: NookCardRadius = NookCardRadius.Card,
    tone: NookCardTone = NookCardTone.Surface,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val bgOverride: Color? = when (tone) {
        NookCardTone.Well -> CN.well
        NookCardTone.Ink -> CN.cardInkBg
        NookCardTone.Surface -> null
    }
    val fg = when (tone) {
        NookCardTone.Ink -> CN.cardInkFg
        else -> CN.text
    }

    val effectiveRadius: Dp = when (CN.style) {
        AppDesignStyle.CornerNook -> radius.dp
        else -> when (radius) {
            NookCardRadius.Card -> CN.cardRadius
            NookCardRadius.Tile -> (CN.cardRadius - 4.dp).coerceAtLeast(12.dp)
            NookCardRadius.Compact -> (CN.cardRadius - 8.dp).coerceAtLeast(10.dp)
        }
    }
    val shape = RoundedCornerShape(effectiveRadius)

    val surfaceMod = if (tone == NookCardTone.Surface) {
        modifier.themeSurface(shape = shape)
    } else {
        modifier
            .clip(shape)
            .background(bgOverride ?: CN.surface)
            .then(
                if (CN.isIos || CN.isRelief || CN.isStamp) {
                    Modifier.border(
                        width = 0.85.dp,
                        color = if (tone == NookCardTone.Ink) Color.White.copy(alpha = 0.14f) else CN.cardBorder.copy(alpha = 0.55f),
                        shape = shape,
                    )
                } else {
                    Modifier
                },
            )
    }

    Box(
        modifier = surfaceMod
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            content()
        }
    }
}

/* ─────────────────────────────────────────────────────────────
 * NookRankingBar
 * Theme-crafted progress bar for rankings & breakdowns.
 * ───────────────────────────────────────────────────────────── */
@Composable
fun NookRankingBar(
    name: String,
    valueLabel: String,
    ratio: Float, // 0..1
    isLeader: Boolean = false,
    seed: Any? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val pctTarget = (ratio * 100f).roundToInt().coerceIn(4, 100) / 100f
    val pct by animateFloatAsState(
        targetValue = pctTarget,
        animationSpec = tween(durationMillis = 460, easing = CNMotion.EaseOutExpo),
        label = "NookRankingBarWidth",
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.975f else 1f,
        animationSpec = CNMotion.PressSpring,
        label = "NookRankingBarScale",
    )

    val barHeight = when (CN.style) {
        AppDesignStyle.CornerNook -> 12.dp
        AppDesignStyle.RibbonRelief -> 10.dp
        AppDesignStyle.AirmailPerf -> 10.dp
        AppDesignStyle.IosGlass -> 8.dp
    }
    val barShape = when (CN.style) {
        AppDesignStyle.AirmailPerf -> RoundedCornerShape(4.dp)
        else -> RoundedCornerShape(percent = 50)
    }
    val leaderBrush = when (CN.style) {
        AppDesignStyle.RibbonRelief -> Brush.horizontalGradient(listOf(CN.ribbonLow, CN.ribbonHigh))
        AppDesignStyle.IosGlass -> Brush.horizontalGradient(listOf(CN.ribbonLow, CN.accent))
        else -> Brush.horizontalGradient(listOf(CN.accent, CN.accent))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick,
                        )
                } else {
                    Modifier
                },
            )
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PastelAvatar(name = name, seed = seed ?: name, size = 30.dp)

        Box(modifier = Modifier.width(80.dp)) {
            Text(
                text = name,
                color = CN.ink,
                fontSize = 13.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = CN.fontRounded,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(barHeight)
                .clip(barShape)
                .background(if (CN.isIos) CN.well.copy(alpha = 0.72f) else CN.canvas),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = pct)
                    .clip(barShape)
                    .then(
                        if (isLeader) Modifier.background(leaderBrush)
                        else Modifier.background(CN.ink),
                    ),
            )
        }

        Text(
            text = valueLabel,
            color = if (isLeader) CN.accent else CN.ink,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = CN.fontRounded,
            textAlign = TextAlign.End,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier.widthIn(min = 44.dp),
        )
    }
}

/* ─────────────────────────────────────────────────────────────
 * NookCircleButton
 * Top-bar action disc / stamp / glass orb.
 * ───────────────────────────────────────────────────────────── */
enum class NookCircleTone {
    Surface,
    Ink,
    Well,
    Accent,
}

@Composable
fun NookCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tone: NookCircleTone = NookCircleTone.Surface,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val bg = when (tone) {
        NookCircleTone.Ink -> CN.ink
        NookCircleTone.Well -> CN.well
        NookCircleTone.Accent -> CN.accent
        NookCircleTone.Surface -> CN.surface
    }
    val fg = when (tone) {
        NookCircleTone.Ink -> CN.inkInverse
        NookCircleTone.Accent -> Color.White
        else -> CN.ink
    }

    val shape = if (CN.isStamp) RoundedCornerShape(14.dp) else CircleShape
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.91f else 1f,
        animationSpec = CNMotion.PressSpring,
        label = "NookCircleButtonScale",
    )

    val themedBgModifier = when {
        tone == NookCircleTone.Surface && CN.isIos -> Modifier.liquidGlassChrome(shape, elevation = 10.dp)
        tone == NookCircleTone.Surface && CN.isRelief -> Modifier
            .shadow(8.dp, shape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
            .clip(shape)
            .background(CN.surface)
            .border(1.dp, CN.cardBorder, shape)
        tone == NookCircleTone.Surface && CN.isStamp -> Modifier
            .shadow(6.dp, shape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
            .clip(shape)
            .background(CN.surface)
            .border(1.dp, CN.cardBorder, shape)
        tone == NookCircleTone.Accent -> Modifier
            .clip(shape)
            .background(themeAccentBrush())
        else -> Modifier
            .clip(shape)
            .background(bg)
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(themedBgModifier)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            content()
        }
    }
}

/* ─────────────────────────────────────────────────────────────
 * NookPageHeader
 * Display title block with theme-matched eyebrow & live dot.
 * ───────────────────────────────────────────────────────────── */
@Composable
fun NookPageHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    liveDot: Boolean = false,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val isTechEyebrow = CN.isRelief || CN.isStamp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (!eyebrow.isNullOrEmpty()) {
                Text(
                    text = if (isTechEyebrow) eyebrow.uppercase() else eyebrow,
                    color = CN.secondary,
                    fontSize = if (isTechEyebrow) 11.5.sp else 13.5.sp,
                    lineHeight = 16.sp,
                    letterSpacing = if (isTechEyebrow) 1.1.sp else 0.sp,
                    fontWeight = if (CN.isIos) FontWeight.SemiBold else FontWeight.Bold,
                    fontFamily = CN.fontRounded,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (liveDot) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (CN.isRelief) themeAccentBrush() else Brush.linearGradient(listOf(CN.spark, CN.spark))),
                    )
                }
                Text(
                    text = title,
                    color = CN.ink,
                    fontSize = if (CN.isIos) 33.sp else 32.sp,
                    lineHeight = 34.sp,
                    letterSpacing = if (CN.isIos) (-0.6).sp else (-0.8).sp,
                    fontWeight = if (CN.isIos) FontWeight.Bold else FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (actions != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = actions,
            )
        }
    }
}
