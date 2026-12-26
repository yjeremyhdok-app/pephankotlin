package com.yjorimhdok.pephan.pages

import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.CloudIcon
import com.yjorimhdok.pephan.components.WorkerAvatarIcon
import com.yjorimhdok.pephan.components.icons.IcoCaiDat
import com.yjorimhdok.pephan.components.icons.IcoSliders
import com.yjorimhdok.pephan.components.icons.IcoThongTin
import com.yjorimhdok.pephan.components.rememberAvatarBitmap
import com.yjorimhdok.pephan.components.ui.AirmailStripeBar
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.AutoFileBackupUiState
import com.yjorimhdok.pephan.lib.AvatarStore
import com.yjorimhdok.pephan.lib.DriveSyncUiState
import com.yjorimhdok.pephan.lib.PROFILE_AVATAR_KEY
import com.yjorimhdok.pephan.lib.SoundEngine
import com.yjorimhdok.pephan.theme.AppDesignStyle
import com.yjorimhdok.pephan.theme.CN
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/menu.tsx
 */
@Composable
private fun MenuChevronRight(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawPath(
                Path().apply {
                    moveTo(9f, 18f)
                    lineTo(15f, 12f)
                    lineTo(9f, 6f)
                },
                color = color,
                style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

private const val SHOW_GOOGLE_DRIVE_BACKUP_MENU = false

private data class MenuItemSpec(
    val icon: @Composable () -> Unit,
    val label: String,
    val subtitle: String,
    val path: String,
)

@Composable
fun MenuPage(
    prefs: SharedPreferences,
    sound: SoundEngine,
    onNavigate: (String) -> Unit,
    onPickProfileAvatar: (() -> Unit)? = null,
    nicknameVersion: Int = 0,
    driveState: DriveSyncUiState = DriveSyncUiState(),
    autoBackupState: AutoFileBackupUiState = AutoFileBackupUiState(),
) {
    val t = useT()
    val nickname = remember(prefs, nicknameVersion) {
        try {
            prefs.getString("pephan_nickname", null)
        } catch (_: Throwable) {
            null
        }
    }

    var avatarVersion by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        AvatarStore.changed.collect { key ->
            if (key == PROFILE_AVATAR_KEY) avatarVersion += 1
        }
    }
    val profileAvatar = remember(prefs, avatarVersion) {
        AvatarStore.getProfileAvatar(prefs)
    }
    val profileBmp = rememberAvatarBitmap(profileAvatar)

    val menuItems = buildList {
        if (SHOW_GOOGLE_DRIVE_BACKUP_MENU) {
            add(
                MenuItemSpec(
                    icon = { CloudIcon(size = 22.dp, color = if (driveState.isSignedIn) Color(0xFF16A34A) else CN.accent, strokeWidth = 2.1f) },
                    label = "Sao lưu Google Drive",
                    subtitle = if (driveState.isSignedIn && driveState.account != null) {
                        "Đã kết nối: ${driveState.account.email}"
                    } else {
                        "Kết nối để tự động sao lưu"
                    },
                    path = "/app-settings",
                ),
            )
        }
        add(
            MenuItemSpec(
                icon = { IcoCaiDat(size = 24.dp, tint = CN.ink) },
                label = t("menu_profile"),
                subtitle = t("settings_title").ifEmpty { "Tùy chỉnh hồ sơ" },
                path = "/settings",
            ),
        )
        add(
            MenuItemSpec(
                icon = { IcoSliders(size = 24.dp, tint = CN.ink) },
                label = t("menu_app_settings"),
                subtitle = t("app_settings_title").ifEmpty { "Giao diện & ngôn ngữ" },
                path = "/app-settings",
            ),
        )
        add(
            MenuItemSpec(
                icon = { IcoThongTin(size = 24.dp, tint = CN.ink) },
                label = t("menu_about_app"),
                subtitle = "Phiên bản & thông tin",
                path = "/about",
            ),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ── Greeting card (Ink surface, styled per theme) ──
        val greetCardShape = RoundedCornerShape(CN.cardRadius)
        val greetBg = Brush.linearGradient(listOf(CN.cardInkBg, CN.cardInkBg))
        val greetBorder = Color.White.copy(alpha = 0.18f)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, greetCardShape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
                .clip(greetCardShape)
                .background(greetBg)
                .border(CN.borderWidth, greetBorder, greetCardShape)
                .clickable {
                    sound.tap()
                    onNavigate("/settings")
                },
        ) {
            if (CN.isStamp) {
                AirmailStripeBar(height = 5.dp)
            }
            if (CN.isRelief) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(Brush.horizontalGradient(listOf(CN.ribbonLow, CN.ribbonHigh))),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CN.cardInkFg)
                    .clickable {
                        sound.tap()
                        onPickProfileAvatar?.invoke()
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (profileBmp != null) {
                    Image(
                        bitmap = profileBmp,
                        contentDescription = t("avatar_pick_photo"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    WorkerAvatarIcon(
                        prefs = prefs,
                        size = 56.dp,
                        bgColor = CN.cardInkFg,
                        iconColor = CN.cardInkBg,
                        hasExplicitSrc = true,
                        src = null,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = t("menu_greeting") + if (!nickname.isNullOrEmpty()) ", $nickname" else "",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.28).sp,
                    fontFamily = CN.fontRounded,
                    color = CN.cardInkFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (SHOW_GOOGLE_DRIVE_BACKUP_MENU) {
                        if (driveState.isSignedIn && driveState.account != null) {
                            driveState.account.email
                        } else {
                            "Chưa kết nối Google Drive"
                        }
                    } else {
                        t("app_tagline")
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = CN.fontBody,
                    color = CN.cardInkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0x1FFFFFFF))
                    .border(CN.borderWidth, Color.White.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                MenuChevronRight(size = 18.dp, color = CN.cardInkFg)
            }
            }
        }

        // ── Menu items ──
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            menuItems.forEach { item ->
                val itemShape = RoundedCornerShape((CN.cardRadius - 4.dp).coerceAtLeast(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .themeSurface(itemShape)
                        .clickable {
                            sound.tap()
                            onNavigate(item.path)
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .border(CN.borderWidth, CN.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        item.icon()
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.label,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.subtitle,
                            fontSize = 13.sp,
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
                            .background(CN.canvas)
                            .border(CN.borderWidth, CN.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        MenuChevronRight(size = 16.dp, color = CN.secondary)
                    }
                }
            }
        }
    }
}
