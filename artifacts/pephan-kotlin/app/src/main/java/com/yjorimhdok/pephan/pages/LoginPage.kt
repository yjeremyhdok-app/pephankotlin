package com.yjorimhdok.pephan.pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.yjorimhdok.pephan.components.CloudIcon
import com.yjorimhdok.pephan.components.DevicePhoneIcon
import com.yjorimhdok.pephan.components.GoogleLogoCanvas
import com.yjorimhdok.pephan.components.SyncRefreshIcon
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.components.cornernook.PephanWordmark
import com.yjorimhdok.pephan.components.cornernook.PephanWordmarkSize
import com.yjorimhdok.pephan.components.icons.IcoAlertCircle
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.theme.CN
import com.yjorimhdok.pephan.components.ui.themeSurface

@Composable
private fun LoginArrowRight(color: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawLine(color, Offset(5f, 12f), Offset(19f, 12f), 2.4f, StrokeCap.Round)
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
private fun LoginFeatureTile(
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    label: String,
) {
    Column(
        modifier = modifier
            .themeSurface(RoundedCornerShape(22.dp), elevation = 4.dp)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(CN.well),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
        Text(
            text = label,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = CN.fontRounded,
            color = CN.ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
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
    val accentDotColor = CN.accent
    val ringColor = CN.hairline

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CN.canvas),
    ) {
        // Subtle Corner Nook architectural backdrop echoing the notched squircle logo
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = accentDotColor.copy(alpha = 0.08f),
                radius = size.minDimension * 0.34f,
                center = Offset(size.width * 0.92f, size.height * 0.08f),
            )
            drawRoundRect(
                color = ringColor.copy(alpha = 0.65f),
                topLeft = Offset(-size.width * 0.28f, size.height * 0.72f),
                size = Size(size.width * 0.72f, size.width * 0.72f),
                cornerRadius = CornerRadius(96f, 96f),
                style = Stroke(width = 2.5f),
            )
            drawCircle(
                color = accentDotColor.copy(alpha = 0.14f),
                radius = 12f,
                center = Offset(size.width * 0.16f, size.height * 0.17f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(12.dp))

            // ── Hero Brand Header ──
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(36.dp))
                        .background(CN.surface)
                        .border(1.dp, CN.hairline, RoundedCornerShape(36.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    PephanLogoMark(size = 82.dp, variant = PephanLogoVariant.Dark)
                }

                Spacer(Modifier.height(20.dp))
                PephanWordmark(size = PephanWordmarkSize.Lg, variant = PephanLogoVariant.Dark)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = t("login_sub"),
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = CN.fontBody,
                    color = CN.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )

                Spacer(Modifier.height(24.dp))

                // ── 3 Feature Highlights (Corner Nook vector tiles) ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LoginFeatureTile(
                        modifier = Modifier.weight(1f),
                        icon = { CloudIcon(size = 20.dp, color = CN.ink, strokeWidth = 2f) },
                        label = t("login_feat_drive"),
                    )
                    LoginFeatureTile(
                        modifier = Modifier.weight(1f),
                        icon = { SyncRefreshIcon(size = 20.dp, color = CN.accent, strokeWidth = 2.1f) },
                        label = t("login_feat_auto"),
                    )
                    LoginFeatureTile(
                        modifier = Modifier.weight(1f),
                        icon = { DevicePhoneIcon(size = 20.dp, color = CN.ink, strokeWidth = 2f) },
                        label = t("login_feat_sync"),
                    )
                }

                Spacer(Modifier.height(22.dp))

                // ── Primary Auth Card ──
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(elevation = CN.dockShadowElevation, shape = RoundedCornerShape(30.dp))
                        .clip(RoundedCornerShape(30.dp))
                        .background(CN.surface)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Official-style Sign in with Google action button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (authLoading) 0.7f else 1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.ink)
                            .clickable(enabled = !authLoading, onClick = onSignInWithGoogle)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (authLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color(0xFF15171C),
                                    strokeWidth = 2.2.dp,
                                )
                            } else {
                                GoogleLogoCanvas(modifier = Modifier.size(22.dp))
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (authLoading) t("login_google_loading") else t("login_google_title"),
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.inkInverse,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = t("login_google_drive_sub"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                                color = CN.cardInkMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(CN.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            LoginArrowRight(color = Color.White)
                        }
                    }

                    // Error notice banner
                    AnimatedVisibility(
                        visible = !error.isNullOrEmpty(),
                        enter = fadeIn() + slideInVertically { -it / 2 },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(CN.accentSoft)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IcoAlertCircle(size = 18.dp, tint = CN.accent)
                            Text(
                                text = error.orEmpty(),
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = CN.fontBody,
                                color = CN.accent,
                            )
                        }
                    }

                    // Divider
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(CN.hairline),
                        )
                        Text(
                            text = t("login_or").uppercase(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            fontFamily = CN.fontRounded,
                            color = CN.tertiary,
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(CN.hairline),
                        )
                    }

                    // Guest mode button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.canvas)
                            .clickable(enabled = !authLoading, onClick = onEnterGuestMode)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CN.well),
                            contentAlignment = Alignment.Center,
                        ) {
                            DevicePhoneIcon(size = 19.dp, color = CN.ink, strokeWidth = 2f)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("login_guest_title"),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.ink,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = t("login_guest_local_short"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                                color = CN.secondary,
                            )
                        }
                        LoginArrowRight(color = CN.secondary)
                    }

                    // Honest warning about local-only data loss on uninstall
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(CN.accentSoft.copy(alpha = 0.72f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IcoAlertCircle(
                            size = 16.dp,
                            tint = CN.accent,
                            modifier = Modifier.padding(top = 1.dp),
                        )
                        Text(
                            text = t("login_guest_warning"),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = CN.fontBody,
                            color = CN.accent,
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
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
}
