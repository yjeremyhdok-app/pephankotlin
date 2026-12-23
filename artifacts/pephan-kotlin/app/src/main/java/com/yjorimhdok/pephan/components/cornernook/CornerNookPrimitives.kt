package com.yjorimhdok.pephan.components.cornernook

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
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
import com.yjorimhdok.pephan.theme.CN
import com.yjorimhdok.pephan.theme.CNMotion
import com.yjorimhdok.pephan.theme.getAvatarPastel
import com.yjorimhdok.pephan.theme.getInitials
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Port 1:1 từ: artifacts/pephan/src/components/corner-nook/CornerNookPrimitives.tsx
 */

/* ─────────────────────────────────────────────────────────────
 * PastelAvatar
 * Six Corner Nook pastel identity discs with dark same-hue initial.
 * Pastels are reserved exclusively for avatars per DESIGN.md.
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
            // Outer accent ring: boxShadow 0 0 0 2.5px CN.accent
            drawCircle(
                color = accentColor,
                radius = (this.size.minDimension / 2f) + (outerStroke / 2f),
                style = Stroke(width = outerStroke),
            )
            // Inner canvas separator: outline 2px solid CN.canvas, outlineOffset -2px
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
 * Signature Corner Nook dark ink hero card with top-trailing
 * concave filleted notch holding a Tomato circular badge disc.
 * ───────────────────────────────────────────────────────────── */
@Composable
fun NookInkCard(
    modifier: Modifier = Modifier,
    badge: (@Composable BoxScope.() -> Unit)? = null,
    badgeSize: Dp = 48.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    // Notch leaves a 7px gap around the circular tomato badge disc
    val gap = 7.dp
    val notch = badgeSize + gap

    val cardBg = CN.cardInkBg
    val cardFg = CN.cardInkFg
    val accentColor = CN.accent

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.975f else 1f,
        animationSpec = CNMotion.PressSpring,
        label = "NookInkCardScale",
    )

    Box(modifier = modifier.fillMaxWidth()) {
        // Offscreen masked surface matching exact SVG <mask> in CornerNookPrimitives.tsx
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
                    // Bitten top-right rounded square notch
                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(size.width - notchPx, 0f),
                        size = Size(notchPx, notchPx),
                        cornerRadius = CornerRadius(notchRadius, notchRadius),
                        blendMode = BlendMode.Clear,
                    )
                    // Blend corners flush to top & right edges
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

        // Nested tomato disc tucked neatly inside the bitten top-trailing corner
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

        // Card content
        val contentModifier = Modifier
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
            .padding(20.dp) // p-5

        Box(modifier = contentModifier) {
            CompositionLocalProvider(LocalContentColor provides cardFg) {
                content()
            }
        }
    }
}

/* ─────────────────────────────────────────────────────────────
 * NookCard
 * Borderless, shadowless white card separated by the mist/white step.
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
    val bg = when (tone) {
        NookCardTone.Well -> CN.well
        NookCardTone.Ink -> CN.cardInkBg
        NookCardTone.Surface -> CN.surface
    }
    val fg = when (tone) {
        NookCardTone.Ink -> CN.cardInkFg
        else -> CN.text
    }

    val shape = RoundedCornerShape(radius.dp)
    val baseModifier = modifier
        .clip(shape)
        .background(bg)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(contentPadding)

    Box(modifier = baseModifier) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            content()
        }
    }
}

/* ─────────────────────────────────────────────────────────────
 * NookRankingBar
 * 12px capsule bar on a canvas track inside a white card.
 * Leader bar is Tomato #FF5533, remaining bars are Ink #15171C.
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
            .padding(vertical = 6.dp), // py-1.5
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp), // gap-2.5
    ) {
        PastelAvatar(name = name, seed = seed ?: name, size = 30.dp)

        Box(modifier = Modifier.width(80.dp)) { // w-20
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
                .height(12.dp) // h-3
                .clip(RoundedCornerShape(percent = 50))
                .background(CN.canvas),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = pct)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(if (isLeader) CN.accent else CN.ink),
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
 * 44px circular white disc on canvas for top-bar actions.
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

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.91f else 1f,
        animationSpec = CNMotion.PressSpring,
        label = "NookCircleButtonScale",
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bg)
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
 * Heavy rounded display title block with eyebrow above & optional live dot.
 * ───────────────────────────────────────────────────────────── */
@Composable
fun NookPageHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    liveDot: Boolean = false,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp), // px-5 pt-2 pb-1
        verticalAlignment = Alignment.Bottom, // items-end
        horizontalArrangement = Arrangement.spacedBy(12.dp), // gap-3
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (!eyebrow.isNullOrEmpty()) {
                Text(
                    text = eyebrow,
                    color = CN.secondary,
                    fontSize = 13.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CN.fontRounded,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 2.dp), // mb-0.5
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp), // gap-2
            ) {
                if (liveDot) {
                    Box(
                        modifier = Modifier
                            .size(8.dp) // w-2 h-2
                            .clip(CircleShape)
                            .background(CN.accent),
                    )
                }
                Text(
                    text = title,
                    color = CN.ink,
                    fontSize = 32.sp,
                    lineHeight = 33.6.sp, // 1.05 * 32
                    letterSpacing = (-0.8).sp, // -0.025em
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (actions != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp), // gap-2
                content = actions,
            )
        }
    }
}
