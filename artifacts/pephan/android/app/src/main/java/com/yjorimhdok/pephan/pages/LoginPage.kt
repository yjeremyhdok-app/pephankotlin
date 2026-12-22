package com.yjorimhdok.pephan.pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.components.cornernook.PephanWordmark
import com.yjorimhdok.pephan.components.cornernook.PephanWordmarkSize
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.theme.CN

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/login.tsx
 */
@Composable
private fun GoogleLogoSvg(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawPath(
                Path().apply {
                    moveTo(22.56f, 12.25f)
                    cubicTo(22.56f, 11.47f, 22.49f, 10.72f, 22.36f, 10f)
                    lineTo(12f, 10f)
                    lineTo(12f, 14.26f)
                    lineTo(17.92f, 14.26f)
                    cubicTo(17.66f, 15.63f, 16.88f, 16.79f, 15.71f, 17.57f)
                    lineTo(15.71f, 20.34f)
                    lineTo(19.28f, 20.34f)
                    cubicTo(21.36f, 18.42f, 22.56f, 15.6f, 22.56f, 12.25f)
                    close()
                },
                color = Color(0xFF4285F4),
            )
            drawPath(
                Path().apply {
                    moveTo(12f, 23f)
                    cubicTo(14.97f, 23f, 17.46f, 22.02f, 19.28f, 20.34f)
                    lineTo(15.71f, 17.57f)
                    cubicTo(14.73f, 18.23f, 13.48f, 18.63f, 12f, 18.63f)
                    cubicTo(9.14f, 18.63f, 6.71f, 16.7f, 5.84f, 14.1f)
                    lineTo(2.18f, 14.1f)
                    lineTo(2.18f, 16.94f)
                    cubicTo(3.99f, 20.53f, 7.7f, 23f, 12f, 23f)
                    close()
                },
                color = Color(0xFF34A853),
            )
            drawPath(
                Path().apply {
                    moveTo(5.84f, 14.09f)
                    cubicTo(5.62f, 13.43f, 5.49f, 12.73f, 5.49f, 12f)
                    cubicTo(5.49f, 11.27f, 5.62f, 10.57f, 5.84f, 9.91f)
                    lineTo(5.84f, 7.07f)
                    lineTo(2.18f, 7.07f)
                    cubicTo(1.43f, 8.55f, 1f, 10.22f, 1f, 12f)
                    cubicTo(1f, 13.78f, 1.43f, 15.45f, 2.18f, 16.93f)
                    lineTo(5.84f, 14.09f)
                    close()
                },
                color = Color(0xFFFBBC05),
            )
            drawPath(
                Path().apply {
                    moveTo(12f, 5.38f)
                    cubicTo(13.62f, 5.38f, 15.06f, 5.94f, 16.21f, 7.02f)
                    lineTo(19.36f, 3.87f)
                    cubicTo(17.45f, 2.09f, 14.97f, 1f, 12f, 1f)
                    cubicTo(7.7f, 1f, 3.99f, 3.47f, 2.18f, 7.07f)
                    lineTo(5.84f, 9.91f)
                    cubicTo(6.71f, 7.31f, 9.14f, 5.38f, 12f, 5.38f)
                    close()
                },
                color = Color(0xFFEA4335),
            )
        }
    }
}

@Composable
private fun LoginArrowRight(color: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawLine(color, Offset(5f, 12f), Offset(19f, 12f), 2.2f, StrokeCap.Round)
            drawPath(
                Path().apply {
                    moveTo(12f, 5f)
                    lineTo(19f, 12f)
                    lineTo(12f, 19f)
                },
                color = color,
                style = st,
            )
        }
    }
}

@Composable
fun LoginPage(
    onSignInWithGoogle: () -> Unit,
    onEnterGuestMode: () -> Unit,
    error: String? = null,
    authLoading: Boolean = false,
) {
    val t = useT()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CN.canvas)
            .padding(horizontal = 20.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Brand mark & Wordmark
        Column(
            modifier = Modifier.padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PephanLogoMark(size = 80.dp, variant = PephanLogoVariant.Dark)
            PephanWordmark(size = PephanWordmarkSize.Lg, variant = PephanLogoVariant.Dark)
            Text(
                text = t("login_sub"),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = CN.fontBody,
                color = CN.secondary,
                textAlign = TextAlign.Center,
            )
        }

        // Sign-in card
        Column(
            modifier = Modifier
                .widthIn(max = 384.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (authLoading) 0.6f else 1f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(CN.surface)
                    .clickable(enabled = !authLoading, onClick = onSignInWithGoogle)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(CN.canvas),
                    contentAlignment = Alignment.Center,
                ) {
                    if (authLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = CN.ink,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        GoogleLogoSvg(modifier = Modifier.size(20.dp))
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("login_google_title"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        color = CN.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = t("login_google_sub"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                        color = CN.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CN.ink),
                    contentAlignment = Alignment.Center,
                ) {
                    LoginArrowRight(color = CN.inkInverse)
                }
            }

            AnimatedVisibility(
                visible = !error.isNullOrEmpty(),
                enter = fadeIn() + slideInVertically { -it / 2 },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(CN.accentSoft)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(CN.accent),
                    )
                    Text(
                        text = error.orEmpty(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                        color = CN.accent,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = t("login_guest_title"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = CN.fontRounded,
                    color = CN.secondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onEnterGuestMode)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        Spacer(Modifier.height(40.dp))
        Text(
            text = "Y Jorim Hdok · PEPHAN v1.0",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = CN.fontBody,
            color = CN.tertiary,
            textAlign = TextAlign.Center,
        )
    }
}
