package com.yjorimhdok.pephan.pages

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.theme.CN

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/about.tsx
 */
private const val DEVELOPER_NAME = "Jeremy S.M Hendrawan"

@Composable
private fun DeveloperAvatarIcon(size: Dp = 46.dp) {
    val iconSize = size * 0.54f
    val badgeSize = size * 0.42f
    val badgeIconSize = badgeSize * 0.58f

    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(CN.ink),
            contentAlignment = Alignment.Center,
        ) {
            val iconColor = CN.inkInverse
            Canvas(modifier = Modifier.size(iconSize)) {
                scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
                    drawCircle(color = iconColor, radius = 4.5f, center = Offset(12f, 8f))
                    val body = Path().apply {
                        moveTo(4.5f, 20.5f)
                        cubicTo(4.5f, 16.63f, 7.86f, 13.5f, 12f, 13.5f)
                        cubicTo(16.14f, 13.5f, 19.5f, 16.63f, 19.5f, 20.5f)
                    }
                    drawPath(body, color = iconColor)
                }
            }
        }

        Box(
            modifier = Modifier
                .size(badgeSize)
                .align(Alignment.BottomEnd)
                .offset(x = 2.dp, y = 2.dp)
                .clip(CircleShape)
                .background(CN.accent)
                .border(2.5.dp, CN.surface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(badgeIconSize)) {
                scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
                    val st = Stroke(2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val left = Path().apply {
                        moveTo(8.5f, 7.5f)
                        lineTo(4f, 12f)
                        lineTo(8.5f, 16.5f)
                    }
                    val right = Path().apply {
                        moveTo(15.5f, 7.5f)
                        lineTo(20f, 12f)
                        lineTo(15.5f, 16.5f)
                    }
                    drawPath(left, color = Color.White, style = st)
                    drawPath(right, color = Color.White, style = st)
                }
            }
        }
    }
}

@Composable
fun AboutPage() {
    val t = useT()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero App Card: App Name + Version
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(CN.cardInkBg)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PephanLogoMark(size = 68.dp, variant = PephanLogoVariant.Light)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "PEPHAN",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 32.sp,
                    letterSpacing = (-0.96).sp,
                    fontFamily = CN.fontRounded,
                    color = CN.cardInkFg,
                    textAlign = TextAlign.Center,
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x24FFFFFF))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = t("about_version"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        color = CN.cardInkFg,
                    )
                }
            }
        }

        // Developer Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(CN.surface)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DeveloperAvatarIcon(size = 46.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = t("about_author_role"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = CN.fontBody,
                    color = CN.secondary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = DEVELOPER_NAME,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CN.fontRounded,
                    color = CN.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
