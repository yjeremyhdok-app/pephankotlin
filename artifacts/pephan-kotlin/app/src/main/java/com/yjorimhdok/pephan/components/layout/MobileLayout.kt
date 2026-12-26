package com.yjorimhdok.pephan.components.layout

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.components.OwnerAvatarIcon
import com.yjorimhdok.pephan.components.WorkerAvatarIcon
import com.yjorimhdok.pephan.components.cornernook.NookCircleButton
import com.yjorimhdok.pephan.components.cornernook.NookCircleTone
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.components.icons.IcoCaiDat
import com.yjorimhdok.pephan.components.icons.IcoClose
import com.yjorimhdok.pephan.components.icons.IcoDockBars
import com.yjorimhdok.pephan.components.icons.IcoDockClock
import com.yjorimhdok.pephan.components.icons.IcoDockSun
import com.yjorimhdok.pephan.components.icons.IcoDockWallet
import com.yjorimhdok.pephan.components.icons.IcoMatTrang
import com.yjorimhdok.pephan.components.icons.IcoQrScan
import com.yjorimhdok.pephan.components.icons.IcoSearch
import com.yjorimhdok.pephan.components.icons.IcoSliders
import com.yjorimhdok.pephan.components.icons.IcoThongTin
import com.yjorimhdok.pephan.components.rememberAvatarBitmap
import com.yjorimhdok.pephan.components.ui.AirmailStripeBar
import com.yjorimhdok.pephan.components.ui.BottomSheet
import com.yjorimhdok.pephan.components.ui.PerforatedStampBadge
import com.yjorimhdok.pephan.components.ui.TourStepIds
import com.yjorimhdok.pephan.components.ui.dashedStampBorder
import com.yjorimhdok.pephan.components.ui.getSmartReminders
import com.yjorimhdok.pephan.components.ui.liquidGlassChrome
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.components.ui.tourStep
import com.yjorimhdok.pephan.components.ui.useDynamicIsland
import com.yjorimhdok.pephan.theme.CNMotion
import com.yjorimhdok.pephan.components.ui.useNotification
import com.yjorimhdok.pephan.hooks.AppThemeMode
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.hooks.useTheme
import com.yjorimhdok.pephan.lib.AvatarStore
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.PROFILE_AVATAR_KEY
import com.yjorimhdok.pephan.lib.SoundEngine
import com.yjorimhdok.pephan.lib.userKeys
import com.yjorimhdok.pephan.theme.AppDesignStyle
import com.yjorimhdok.pephan.theme.CN
import org.json.JSONArray

/**
 * Port 1:1 từ: artifacts/pephan/src/components/layout/MobileLayout.tsx
 */
private const val PROFILE_NAME_KEY = "pephan_nickname"
private const val SHOW_NOTIFICATIONS_BELL = false

private data class DockTab(
    val path: String,
    val label: String,
    val tour: String?,
    val icon: @Composable (size: Dp, tint: Color) -> Unit,
)

@Composable
private fun MlCheckCircleIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val stroke = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(color, radius = 10f, center = Offset(12f, 12f), style = stroke)
            val p = Path().apply {
                moveTo(9f, 12f)
                lineTo(11f, 14f)
                lineTo(15f, 10f)
            }
            drawPath(p, color, style = stroke)
        }
    }
}

@Composable
private fun MlLayoutGridIcon(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    val style = CN.style
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            when (style) {
                AppDesignStyle.IosGlass -> {
                    // SF Symbols square.grid.2x2
                    val stroke = Stroke(1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    drawRoundRect(color, Offset(3.5f, 3.5f), Size(7f, 7f), CornerRadius(2.4f, 2.4f), style = stroke)
                    drawRoundRect(color, Offset(13.5f, 3.5f), Size(7f, 7f), CornerRadius(2.4f, 2.4f), style = stroke)
                    drawRoundRect(color, Offset(13.5f, 13.5f), Size(7f, 7f), CornerRadius(2.4f, 2.4f), style = stroke)
                    drawRoundRect(color, Offset(3.5f, 13.5f), Size(7f, 7f), CornerRadius(2.4f, 2.4f), style = stroke)
                }
                AppDesignStyle.AirmailPerf -> {
                    // Flat Swiss stamp grid
                    val stroke = Stroke(2.1f, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
                    drawRoundRect(color, Offset(3.2f, 3.2f), Size(7f, 7f), CornerRadius(0.6f, 0.6f), style = stroke)
                    drawRoundRect(color, Offset(13.8f, 3.2f), Size(7f, 7f), CornerRadius(0.6f, 0.6f), style = stroke)
                    drawRoundRect(color, Offset(13.8f, 13.8f), Size(7f, 7f), CornerRadius(0.6f, 0.6f), style = stroke)
                    drawRoundRect(color, Offset(3.2f, 13.8f), Size(7f, 7f), CornerRadius(0.6f, 0.6f), style = stroke)
                }
                AppDesignStyle.RibbonRelief -> {
                    // Topographic crosshair waypoint nodes (solid summit node)
                    val stroke = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    drawCircle(color, radius = 3.2f, center = Offset(7f, 7f), style = stroke)
                    drawCircle(color, radius = 3.2f, center = Offset(17f, 7f))
                    drawCircle(color, radius = 3.2f, center = Offset(7f, 17f), style = stroke)
                    drawCircle(color, radius = 3.2f, center = Offset(17f, 17f), style = stroke)
                }
                AppDesignStyle.CornerNook -> {
                    val stroke = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    drawRoundRect(color, Offset(3f, 3f), Size(7f, 7f), CornerRadius(1.5f, 1.5f), style = stroke)
                    drawRoundRect(color, Offset(14f, 3f), Size(7f, 7f), CornerRadius(1.5f, 1.5f), style = stroke)
                    drawRoundRect(color, Offset(14f, 14f), Size(7f, 7f), CornerRadius(1.5f, 1.5f), style = stroke)
                    drawRoundRect(color, Offset(3f, 14f), Size(7f, 7f), CornerRadius(1.5f, 1.5f), style = stroke)
                }
            }
        }
    }
}

@Composable
private fun MlChevronRightIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(9f, 18f)
                lineTo(15f, 12f)
                lineTo(9f, 6f)
            }
            drawPath(p, color, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun rememberProfileAvatar(prefs: SharedPreferences): String? {
    var version by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        AvatarStore.changed.collect { key ->
            if (key == PROFILE_AVATAR_KEY) version += 1
        }
    }
    return remember(prefs, version) {
        AvatarStore.getProfileAvatar(prefs)
    }
}

private class DockScrollTracker(
    private val minScrollToHidePx: Float,
    private val topResetPx: Float,
    private val dividerThresholdPx: Float,
    private val directionDeltaPx: Float,
    private val onScrolledChange: (Boolean) -> Unit,
    private val onHiddenChange: (Boolean) -> Unit,
) : NestedScrollConnection {
    private var estimatedScrollY = 0f
    private var deltaAccum = 0f
    private var isScrolled = false
    private var isHidden = false

    fun reset() {
        estimatedScrollY = 0f
        deltaAccum = 0f
        if (isScrolled) {
            isScrolled = false
            onScrolledChange(false)
        }
        if (isHidden) {
            isHidden = false
            onHiddenChange(false)
        }
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        val dy = consumed.y
        if (dy == 0f) {
            if (available.y > 0f) {
                reset()
            }
            return Offset.Zero
        }

        // In Compose: consumed.y < 0 means scrolling down; consumed.y > 0 means scrolling up
        estimatedScrollY = (estimatedScrollY - dy).coerceAtLeast(0f)
        val nextScrolled = estimatedScrollY > dividerThresholdPx
        if (isScrolled != nextScrolled) {
            isScrolled = nextScrolled
            onScrolledChange(nextScrolled)
        }

        if (estimatedScrollY <= topResetPx) {
            deltaAccum = 0f
            if (isHidden) {
                isHidden = false
                onHiddenChange(false)
            }
            return Offset.Zero
        }

        val scrollDelta = -dy // positive = scrolling down, negative = scrolling up
        if ((scrollDelta > 0f && deltaAccum < 0f) || (scrollDelta < 0f && deltaAccum > 0f)) {
            deltaAccum = scrollDelta
        } else {
            deltaAccum += scrollDelta
        }

        if (deltaAccum > directionDeltaPx && estimatedScrollY > minScrollToHidePx) {
            if (!isHidden) {
                isHidden = true
                onHiddenChange(true)
            }
            deltaAccum = 0f
        } else if (deltaAccum < -directionDeltaPx) {
            if (isHidden) {
                isHidden = false
                onHiddenChange(false)
            }
            deltaAccum = 0f
        }

        return Offset.Zero
    }
}

@Composable
fun MobileLayout(
    prefs: SharedPreferences,
    sound: SoundEngine,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    calcTypeVersion: Int = 0,
    isModalOpen: Boolean = false,
    openWorkerSheetSignal: Int = 0,
    openGardenSheetSignal: Int = 0,
    onPickProfileAvatar: (() -> Unit)? = null,
    searchOverlayContent: @Composable (onClose: () -> Unit) -> Unit = {},
    qrSyncModalContent: (@Composable (
        open: Boolean,
        onClose: () -> Unit,
        jobType: String?,
        calcType: String?,
        workerId: Int?,
        ownerId: Int?,
    ) -> Unit)? = null,
    lamCongQrSyncModalContent: (@Composable (
        open: Boolean,
        onClose: () -> Unit,
        workerId: Int?,
        ownerId: Int?,
    ) -> Unit)? = null,
    mainScrollState: ScrollState = rememberScrollState(),
    content: @Composable () -> Unit,
) {
    val t = useT()
    val appState = useAppState()
    val localData = useLocalData()
    val themeState = useTheme()
    val island = useDynamicIsland()
    val notif = useNotification()

    var showSearchOverlay by remember { mutableStateOf(false) }
    var showQrSyncModal by remember { mutableStateOf(false) }
    var isWorkerSheetOpen by remember { mutableStateOf(false) }
    var isGardenSheetOpen by remember { mutableStateOf(false) }
    var isMenuSheetOpen by remember { mutableStateOf(false) }
    var profileName by remember { mutableStateOf(prefs.getString(PROFILE_NAME_KEY, "") ?: "") }
    var isEditingName by remember { mutableStateOf(false) }
    var editNameDraft by remember { mutableStateOf("") }

    val profileAvatar = rememberProfileAvatar(prefs)
    val profileAvatarBmp = rememberAvatarBitmap(profileAvatar)

    LaunchedEffect(openWorkerSheetSignal) {
        if (openWorkerSheetSignal > 0) isWorkerSheetOpen = true
    }
    LaunchedEffect(openGardenSheetSignal) {
        if (openGardenSheetSignal > 0) isGardenSheetOpen = true
    }

    val density = LocalDensity.current
    val minScrollToHidePx = with(density) { 48.dp.toPx() }
    val topResetPx = with(density) { 32.dp.toPx() }
    val dividerThresholdPx = with(density) { 16.dp.toPx() }
    val directionDeltaPx = with(density) { 12.dp.toPx() }

    var isScrollHidden by remember { mutableStateOf(false) }
    var nestedScrolled by remember { mutableStateOf(false) }

    val scrollTracker = remember(
        minScrollToHidePx,
        topResetPx,
        dividerThresholdPx,
        directionDeltaPx,
    ) {
        DockScrollTracker(
            minScrollToHidePx = minScrollToHidePx,
            topResetPx = topResetPx,
            dividerThresholdPx = dividerThresholdPx,
            directionDeltaPx = directionDeltaPx,
            onScrolledChange = { nestedScrolled = it },
            onHiddenChange = { isScrollHidden = it },
        )
    }

    LaunchedEffect(currentRoute) {
        isWorkerSheetOpen = false
        isGardenSheetOpen = false
        scrollTracker.reset()
        mainScrollState.scrollTo(0)
    }

    val jobType = appState.jobType
    val isLamCong = jobType == "lam_cong"
    val isHai = jobType == "hai_ca_phe" || jobType == "hai_tieu"
    val isCustomJob = !jobType.isNullOrEmpty() && !isLamCong && !isHai

    val (isKhoanSaoOrHo, khoanCalcType) = remember(prefs, isCustomJob, jobType, calcTypeVersion) {
        if (!isCustomJob || jobType.isNullOrEmpty()) {
            false to null
        } else {
            try {
                val arr = JSONArray(prefs.getString("pephan_custom_hai_khoans", "[]") ?: "[]")
                var ct: String? = null
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optString("key") == jobType) {
                        ct = obj.optString("calcType", null)?.takeIf { it.isNotEmpty() }
                        break
                    }
                }
                (ct == "sao_hecta" || ct == "ho") to ct
            } catch (_: Throwable) {
                false to null
            }
        }
    }

    val isHaiNgayMode = remember(prefs, isHai, jobType) {
        if (!isHai || jobType.isNullOrEmpty()) false
        else try {
            val uid = prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
            prefs.getString("pephan_hai_mode_${jobType}_$uid", null) == "ngay"
        } catch (_: Throwable) {
            false
        }
    }

    val isEffectiveLamCong = isLamCong || isHaiNgayMode
    val canShowQrSync = !isEffectiveLamCong && (khoanCalcType == null || khoanCalcType == "kg")
    val canShowLamCongQrSync = isLamCong && lamCongQrSyncModalContent != null

    LaunchedEffect(canShowQrSync, canShowLamCongQrSync) {
        if (!canShowQrSync && !canShowLamCongQrSync) {
            showQrSyncModal = false
        }
    }

    val wcLabel = when {
        isLamCong && appState.workerCount == 2 -> t("worker_count_pair")
        isLamCong && appState.workerCount >= 6 -> t("worker_count_group")
        isLamCong && appState.workerCount >= 3 -> "${t("worker_count_family")} ${appState.workerCount} ${t("worker_unit_person")}"
        else -> null
    }

    val workers = localData.workers
    val gardenOwners = localData.gardenOwners
    val activeWorker = workers.find { it.id == appState.workerId }
    val activeGarden = gardenOwners.find { it.id == appState.gardenOwnerId }

    LaunchedEffect(workers, appState.workerId) {
        if (appState.workerId != null && workers.isNotEmpty() && workers.none { it.id == appState.workerId }) {
            appState.setWorkerId(null)
        }
    }
    LaunchedEffect(gardenOwners, appState.gardenOwnerId) {
        if (appState.gardenOwnerId != null && gardenOwners.isNotEmpty() && gardenOwners.none { it.id == appState.gardenOwnerId }) {
            appState.setGardenOwnerId(null)
        }
    }

    // Smart reminders sync
    val inlineReminders = remember(prefs, currentRoute, t, localData.workers, localData.gardenOwners, localData.allRecords) {
        getSmartReminders(prefs, onNavigate) { key -> t(key) }
    }
    LaunchedEffect(inlineReminders) {
        notif.reminders = inlineReminders
    }

    val pendingReminderCount = remember(prefs, localData.workers, localData.gardenOwners, appState.workerId, appState.gardenOwnerId, appState.jobType) {
        try {
            val uid = prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
            var count = 0
            if (prefs.getString(userKeys.workerId(uid), null).isNullOrEmpty()) count++
            if (prefs.getString(userKeys.gardenId(uid), null).isNullOrEmpty()) count++
            if (prefs.getString(userKeys.jobType(uid), null).isNullOrEmpty()) count++
            count
        } catch (_: Throwable) {
            0
        }
    }

    val scrolled = mainScrollState.value > 32 || nestedScrolled
    val tabBarVisible = !isScrollHidden && !isModalOpen && !isMenuSheetOpen && !showSearchOverlay

    val workerHeaderLabel = when {
        isCustomJob && khoanCalcType == "sao_hecta" -> t("doi_lam_label")
        isCustomJob -> t("worker_label_khoan")
        !isLamCong -> t("worker_label")
        appState.workerCount == 2 -> t("worker_count_pair")
        appState.workerCount >= 6 -> t("worker_count_group")
        appState.workerCount >= 3 -> t("worker_count_family")
        else -> t("worker_label_lc")
    }

    val dockTabs = listOf(
        DockTab("/", t("nav_today"), null) { s, tint -> IcoDockSun(size = s, tint = tint) },
        DockTab("/history", t("nav_history"), null) { s, tint -> IcoDockClock(size = s, tint = tint) },
        DockTab("/totals", t("nav_totals"), TourStepIds.TOTALS) { s, tint -> IcoDockBars(size = s, tint = tint) },
        DockTab("/advances", t("nav_advances"), null) { s, tint -> IcoDockWallet(size = s, tint = tint) },
    )

    val hasUnread = notif.events.isNotEmpty() || pendingReminderCount > 0
    val isToday = currentRoute == "/"

    fun selectWorker(id: Int) {
        appState.setWorkerId(id)
        isWorkerSheetOpen = false
        sound.select()
        val workerName = workers.find { it.id == id }?.name.orEmpty()
        island.show("${t("toast_selected")}: $workerName", icon = {
            MlCheckCircleIcon(size = 16.dp, color = CN.accent)
        })
    }

    fun selectGarden(id: Int) {
        appState.setGardenOwnerId(id)
        isGardenSheetOpen = false
        sound.select()
        val gardenName = gardenOwners.find { it.id == id }?.name.orEmpty()
        island.show("${t("toast_selected")}: $gardenName", icon = {
            MlCheckCircleIcon(size = 16.dp, color = CN.accent)
        })
    }

    val dockOffsetY by animateDpAsState(
        targetValue = if (tabBarVisible) 0.dp else 160.dp,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 280f),
        label = "dock_offset",
    )
    val dockAlpha by animateFloatAsState(
        targetValue = if (tabBarVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = CNMotion.EaseOutExpo),
        label = "dock_alpha",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 768.dp) // max-w-3xl
                .fillMaxSize()
                .background(Color.Transparent),
        ) {
            // ── Corner Nook Top Bar ──
            if (!isModalOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Transparent)
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.clickable { onNavigate("/") },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PephanLogoMark(size = 34.dp, variant = PephanLogoVariant.Dark)
                                Text(
                                    text = "PEPHAN",
                                    color = CN.ink,
                                    fontSize = 20.sp,
                                    lineHeight = 20.sp,
                                    letterSpacing = (-0.6).sp, // -0.03em
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp), // gap-1.5
                        ) {
                            NookCircleButton(
                                onClick = { showSearchOverlay = true },
                                size = 44.dp,
                                modifier = Modifier.tourStep(TourStepIds.SEARCH),
                            ) {
                                IcoSearch(size = 19.dp, tint = CN.ink)
                            }

                            if (SHOW_NOTIFICATIONS_BELL) {
                                NookCircleButton(
                                    onClick = { notif.isOpen = true },
                                    size = 44.dp,
                                ) {
                                    Text("•", color = CN.accent)
                                }
                            }

                            NookCircleButton(
                                onClick = { themeState.toggleTheme() },
                                size = 44.dp,
                            ) {
                                if (themeState.theme == AppThemeMode.Dark) {
                                    IcoDockSun(size = 20.dp, tint = CN.ink)
                                } else {
                                    IcoMatTrang(size = 19.dp, tint = CN.ink)
                                }
                            }

                            if (canShowQrSync || canShowLamCongQrSync) {
                                NookCircleButton(
                                    onClick = { showQrSyncModal = true },
                                    size = 44.dp,
                                ) {
                                    IcoQrScan(size = 19.dp, tint = CN.ink)
                                }
                            }
                        }
                    }

                    // Row 2 on Today: Worker & Garden selector pills
                    if (isToday && !showSearchOverlay && (khoanCalcType == null || khoanCalcType == "kg" || khoanCalcType == "sao_hecta")) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp), // pt-2.5
                            horizontalArrangement = Arrangement.spacedBy(10.dp), // gap-2.5
                        ) {
                            val headerPillShape = RoundedCornerShape(CN.pillRadius)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .tourStep(TourStepIds.WORKER)
                                    .themeSurface(shape = headerPillShape, elevation = 6.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp), // px-3 py-2.5
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(modifier = Modifier.alpha(if (activeWorker != null) 1f else 0.45f)) {
                                    WorkerAvatarIcon(prefs = prefs, size = 36.dp, workerId = activeWorker?.id)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = workerHeaderLabel,
                                        color = CN.secondary,
                                        fontSize = 11.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(bottom = 4.dp),
                                    )
                                    Text(
                                        text = activeWorker?.name ?: t("not_selected"),
                                        color = if (activeWorker != null) CN.ink else CN.tertiary,
                                        fontSize = 14.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .tourStep(TourStepIds.GARDEN)
                                    .themeSurface(shape = headerPillShape, elevation = 6.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(modifier = Modifier.alpha(if (activeGarden != null) 1f else 0.45f)) {
                                    OwnerAvatarIcon(prefs = prefs, size = 36.dp, ownerId = activeGarden?.id)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            isKhoanSaoOrHo -> t("lc_owner_fallback")
                                            isEffectiveLamCong -> t("garden_label_lc")
                                            else -> t("garden_label")
                                        },
                                        color = CN.secondary,
                                        fontSize = 11.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(bottom = 4.dp),
                                    )
                                    Text(
                                        text = activeGarden?.name ?: t("not_selected"),
                                        color = if (activeGarden != null) CN.ink else CN.tertiary,
                                        fontSize = 14.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
                if (scrolled) {
                    HorizontalDivider(thickness = 1.dp, color = CN.hairline)
                }
            }

            // ── Main Scroll Area ──
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.Transparent)
                    .nestedScroll(scrollTracker),
            ) {
                content()
            }
        }

        // ── Bespoke Floating Dock across all 4 themes ──
        val activeStyle = CN.style
        val dockHeight = when (activeStyle) {
            AppDesignStyle.IosGlass -> 66.dp
            AppDesignStyle.AirmailPerf -> 68.dp
            AppDesignStyle.RibbonRelief -> 68.dp
            AppDesignStyle.CornerNook -> 64.dp
        }
        val dockShape = RoundedCornerShape(CN.dockRadius)
        val activeIndex = dockTabs.indexOfFirst { currentRoute == it.path }.coerceAtLeast(0)

        when (activeStyle) {
            AppDesignStyle.AirmailPerf -> {
                // ── Exact match to IMG_7191: single crisp bordered bar + scalloped blue postage stamp on active tab ──
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 768.dp)
                        .fillMaxWidth()
                        .offset(y = dockOffsetY)
                        .alpha(dockAlpha)
                        .zIndex(30f)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                        .height(dockHeight)
                        .shadow(
                            elevation = CN.dockShadowElevation,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = CN.dockShadow,
                            spotColor = CN.dockShadow,
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .background(CN.surface)
                        .border(1.2.dp, CN.cardBorder, RoundedCornerShape(24.dp))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dockTabs.forEach { tab ->
                        val isActive = currentRoute == tab.path
                        val labelColor = if (isActive) CN.accent else CN.secondary
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .then(if (tab.tour != null) Modifier.tourStep(tab.tour) else Modifier)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onNavigate(tab.path) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        ) {
                            if (isActive) {
                                PerforatedStampBadge(
                                    backgroundColor = CN.accent,
                                    width = 38.dp,
                                    height = 30.dp,
                                    notchesH = 3,
                                    notchesV = 2,
                                ) {
                                    tab.icon(19.dp, Color.White)
                                }
                            } else {
                                Box(
                                    modifier = Modifier.size(width = 38.dp, height = 30.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    tab.icon(21.dp, CN.secondary.copy(alpha = 0.78f))
                                }
                            }
                            Text(
                                text = tab.label,
                                color = labelColor,
                                fontSize = 10.sp,
                                lineHeight = 11.sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    // Integrated Menu tab slot (stamp badge when Menu sheet is open)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { isMenuSheetOpen = true },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    ) {
                        Box {
                            if (isMenuSheetOpen) {
                                PerforatedStampBadge(
                                    backgroundColor = CN.accent,
                                    width = 38.dp,
                                    height = 30.dp,
                                    notchesH = 3,
                                    notchesV = 2,
                                ) {
                                    MlLayoutGridIcon(size = 18.dp, color = Color.White, strokeWidth = 2.0f)
                                }
                            } else {
                                Box(
                                    modifier = Modifier.size(width = 38.dp, height = 30.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    MlLayoutGridIcon(size = 20.dp, color = CN.secondary.copy(alpha = 0.78f), strokeWidth = 1.9f)
                                }
                            }
                            if (!isMenuSheetOpen && hasUnread) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-3).dp, y = 2.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(CN.spark),
                                )
                            }
                        }
                        Text(
                            text = "Menu",
                            color = if (isMenuSheetOpen) CN.accent else CN.secondary,
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            fontWeight = if (isMenuSheetOpen) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontFamily = CN.fontRounded,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            AppDesignStyle.RibbonRelief -> {
                // ── Exact match to IMG_7192: floating pure white pill, borderless dark active tab, centered orange circle ──
                val leftTabs = dockTabs.take(2)
                val rightTabs = dockTabs.drop(2)
                val reliefCenterBrush = if (isMenuSheetOpen) {
                    SolidColor(CN.ink)
                } else {
                    Brush.linearGradient(listOf(CN.ribbonLow, CN.ribbonHigh))
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 768.dp)
                        .fillMaxWidth()
                        .offset(y = dockOffsetY)
                        .alpha(dockAlpha)
                        .zIndex(30f)
                        .navigationBarsPadding()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                        .height(dockHeight)
                        .shadow(
                            elevation = 20.dp,
                            shape = CircleShape,
                            ambientColor = CN.dockShadow,
                            spotColor = CN.dockShadow,
                        )
                        .clip(CircleShape)
                        .background(CN.surface)
                        .border(0.8.dp, CN.cardBorder.copy(alpha = 0.7f), CircleShape)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leftTabs.forEach { tab ->
                        val isActive = currentRoute == tab.path
                        val tint = if (isActive) CN.ink else CN.tertiary
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .then(if (tab.tour != null) Modifier.tourStep(tab.tour) else Modifier)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onNavigate(tab.path) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                        ) {
                            tab.icon(22.dp, tint)
                            Text(
                                text = tab.label.uppercase(),
                                color = tint,
                                fontSize = 9.5.sp,
                                lineHeight = 10.sp,
                                letterSpacing = 0.5.sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Signature centered glowing amber→poppy circular action button
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .size(52.dp)
                            .shadow(
                                elevation = 14.dp,
                                shape = CircleShape,
                                ambientColor = CN.ribbonHigh.copy(alpha = 0.45f),
                                spotColor = CN.ribbonHigh.copy(alpha = 0.55f),
                            )
                            .clip(CircleShape)
                            .background(reliefCenterBrush)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { isMenuSheetOpen = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        MlLayoutGridIcon(size = 22.dp, color = Color.White, strokeWidth = 2.1f)
                    }

                    rightTabs.forEach { tab ->
                        val isActive = currentRoute == tab.path
                        val tint = if (isActive) CN.ink else CN.tertiary
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .then(if (tab.tour != null) Modifier.tourStep(tab.tour) else Modifier)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onNavigate(tab.path) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                        ) {
                            tab.icon(22.dp, tint)
                            Text(
                                text = tab.label.uppercase(),
                                color = tint,
                                fontSize = 9.5.sp,
                                lineHeight = 10.sp,
                                letterSpacing = 0.5.sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            AppDesignStyle.IosGlass -> {
                // ── Pure colorless white Liquid Glass Tab Bar with sliding neutral glass lens ──
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 768.dp)
                        .fillMaxWidth()
                        .offset(y = dockOffsetY)
                        .alpha(dockAlpha)
                        .zIndex(30f)
                        .navigationBarsPadding()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .height(dockHeight)
                            .liquidGlassChrome(shape = CircleShape, elevation = 18.dp, strong = true)
                            .padding(5.dp),
                    ) {
                        val slotWidth = maxWidth / dockTabs.size.coerceAtLeast(1)
                        val indicatorOffset by animateDpAsState(
                            targetValue = slotWidth * activeIndex,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f),
                            label = "IosGlassLensOffset",
                        )
                        val lensColor = if (CN.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFF5F5F7)
                        Box(
                            modifier = Modifier
                                .offset(x = indicatorOffset)
                                .width(slotWidth)
                                .height(dockHeight - 10.dp)
                                .clip(CircleShape)
                                .background(lensColor)
                                .border(
                                    width = 0.75.dp,
                                    color = if (CN.isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.06f),
                                    shape = CircleShape,
                                ),
                        )
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            dockTabs.forEach { tab ->
                                val isActive = currentRoute == tab.path
                                val tint = if (isActive) CN.ink else CN.tertiary
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .then(if (tab.tour != null) Modifier.tourStep(tab.tour) else Modifier)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) { onNavigate(tab.path) }
                                        .padding(horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                                ) {
                                    tab.icon(21.dp, tint)
                                    Text(
                                        text = tab.label,
                                        color = tint,
                                        fontSize = 10.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Detached pure white frosted glass Menu orb (zero color)
                    Box(
                        modifier = Modifier
                            .size(dockHeight)
                            .liquidGlassChrome(shape = CircleShape, elevation = 18.dp, strong = true)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { isMenuSheetOpen = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        MlLayoutGridIcon(
                            size = 23.dp,
                            color = CN.ink,
                            strokeWidth = 1.9f,
                        )
                    }
                }
            }

            AppDesignStyle.CornerNook -> {
                // ── Signature Corner Nook Split Floating Dock (unchanged) ──
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 768.dp)
                        .fillMaxWidth()
                        .offset(y = dockOffsetY)
                        .alpha(dockAlpha)
                        .zIndex(30f)
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(dockHeight)
                            .shadow(
                                elevation = CN.dockShadowElevation,
                                shape = dockShape,
                                ambientColor = CN.dockShadow,
                                spotColor = CN.dockShadow,
                            )
                            .clip(dockShape)
                            .background(CN.surface)
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        dockTabs.forEach { tab ->
                            val isActive = currentRoute == tab.path
                            val tint = if (isActive) CN.ink else CN.tertiary
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .then(if (tab.tour != null) Modifier.tourStep(tab.tour) else Modifier)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (isActive) CN.canvas else Color.Transparent)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) { onNavigate(tab.path) }
                                    .padding(horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                            ) {
                                tab.icon(21.dp, tint)
                                Text(
                                    text = tab.label,
                                    color = tint,
                                    fontSize = 10.5.sp,
                                    lineHeight = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.size(dockHeight)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .shadow(elevation = CN.dockShadowElevation, shape = CircleShape)
                                .clip(CircleShape)
                                .background(if (isMenuSheetOpen) CN.accent else CN.ink)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { isMenuSheetOpen = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            MlLayoutGridIcon(size = 24.dp, color = CN.inkInverse, strokeWidth = 2.2f)
                        }
                        if (!isMenuSheetOpen) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-2).dp, y = 2.dp)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(CN.spark)
                                    .border(2.5.dp, CN.canvas, CircleShape)
                                    .alpha(if (hasUnread) 1f else 0.95f),
                            )
                        }
                    }
                }
            }
        }

        // ── Worker Sheet ──
        BottomSheet(
            open = isWorkerSheetOpen,
            onClose = { isWorkerSheetOpen = false },
            title = when {
                isEffectiveLamCong -> if (!wcLabel.isNullOrEmpty()) "${t("pick_worker_lc")} · $wcLabel" else t("pick_worker_lc")
                isCustomJob -> t("pick_worker_khoan")
                else -> t("pick_worker")
            },
        ) {
            if (workers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    workers.forEach { w ->
                        val selected = appState.workerId == w.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (selected) CN.ink else CN.canvas)
                                .clickable { selectWorker(w.id) }
                                .padding(12.dp), // p-3
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp), // gap-3.5
                        ) {
                            WorkerAvatarIcon(prefs = prefs, size = 40.dp, inverted = selected, workerId = w.id)
                            Text(
                                text = w.name,
                                color = if (selected) CN.inkInverse else CN.ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(CN.accent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    MlCheckCircleIcon(size = 16.dp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = when {
                            isEffectiveLamCong -> t("no_workers_lc")
                            isCustomJob -> t("no_workers_khoan")
                            else -> t("no_workers")
                        },
                        color = CN.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = t("add_in_settings"),
                        color = CN.secondary,
                        fontSize = 13.sp,
                        fontFamily = CN.fontBody,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // ── Garden Sheet ──
        BottomSheet(
            open = isGardenSheetOpen,
            onClose = { isGardenSheetOpen = false },
            title = if (isEffectiveLamCong) t("pick_garden_lc") else t("pick_garden"),
        ) {
            if (gardenOwners.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    gardenOwners.forEach { g ->
                        val selected = appState.gardenOwnerId == g.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (selected) CN.ink else CN.canvas)
                                .clickable { selectGarden(g.id) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            OwnerAvatarIcon(prefs = prefs, size = 40.dp, onWell = selected, ownerId = g.id)
                            Text(
                                text = g.name,
                                color = if (selected) CN.inkInverse else CN.ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(CN.accent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    MlCheckCircleIcon(size = 16.dp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (isLamCong) t("no_gardens_lc") else t("no_gardens"),
                        color = CN.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = t("add_in_settings"),
                        color = CN.secondary,
                        fontSize = 13.sp,
                        fontFamily = CN.fontBody,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // ── Menu Sheet (no animation, styled per theme) ──
        if (isMenuSheetOpen) {
            val mStyle = CN.style
            val menuScrim = if (mStyle == AppDesignStyle.IosGlass) Color.Black.copy(alpha = 0.34f) else Color(0x6115171C)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(40f)
                    .background(menuScrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { isMenuSheetOpen = false },
                    ),
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(50f),
                contentAlignment = Alignment.BottomCenter,
            ) {
                val maxMenuH = maxHeight * 0.88f
                val shape = RoundedCornerShape(topStart = CN.sheetRadius, topEnd = CN.sheetRadius)
                val sheetBgMod = when (mStyle) {
                    AppDesignStyle.IosGlass -> {
                        val gf = if (CN.isDark) Color(0xFF1C1C22).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.88f)
                        Modifier
                            .shadow(28.dp, shape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
                            .clip(shape)
                            .background(gf)
                            .border(0.9.dp, Brush.verticalGradient(listOf(CN.rimTop, Color.Transparent)), shape)
                    }
                    AppDesignStyle.RibbonRelief, AppDesignStyle.AirmailPerf -> Modifier
                        .shadow(26.dp, shape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
                        .clip(shape)
                        .background(CN.surface)
                        .border(1.dp, CN.cardBorder, shape)
                    AppDesignStyle.CornerNook -> Modifier
                        .shadow(20.dp, shape)
                        .clip(shape)
                        .background(CN.surface)
                }
                Column(
                    modifier = Modifier
                        .widthIn(max = 576.dp)
                        .fillMaxWidth()
                        .heightIn(max = maxMenuH)
                        .then(sheetBgMod)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp),
                ) {
                    if (mStyle == AppDesignStyle.AirmailPerf) {
                        AirmailStripeBar(height = 6.dp)
                    }
                    // Handle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(
                                    width = if (mStyle == AppDesignStyle.IosGlass) 36.dp else 44.dp,
                                    height = if (mStyle == AppDesignStyle.AirmailPerf) 4.dp else 5.dp,
                                )
                                .clip(RoundedCornerShape(if (mStyle == AppDesignStyle.AirmailPerf) 2.dp else 999.dp))
                                .background(
                                    when (mStyle) {
                                        AppDesignStyle.RibbonRelief -> Brush.horizontalGradient(listOf(CN.ribbonLow, CN.ribbonHigh))
                                        AppDesignStyle.AirmailPerf -> Brush.horizontalGradient(listOf(CN.ink, CN.ink))
                                        AppDesignStyle.IosGlass -> Brush.horizontalGradient(listOf(CN.tertiary.copy(alpha = 0.55f), CN.tertiary.copy(alpha = 0.55f)))
                                        AppDesignStyle.CornerNook -> Brush.horizontalGradient(listOf(CN.well, CN.well))
                                    },
                                ),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Ink Greeting Card
                        val greetShape = RoundedCornerShape(CN.cardRadius.coerceAtMost(26.dp))
                        val greetBg = Brush.linearGradient(listOf(CN.cardInkBg, CN.cardInkBg))
                        val greetBorder = if (mStyle == AppDesignStyle.IosGlass && !CN.isDark) {
                            CN.cardBorder
                        } else {
                            Color.White.copy(alpha = 0.16f)
                        }
                        val greetInputBg = if (mStyle == AppDesignStyle.IosGlass && !CN.isDark) {
                            CN.well
                        } else {
                            Color.White.copy(alpha = 0.14f)
                        }
                        val greetSaveFg = if (mStyle == AppDesignStyle.IosGlass) CN.inkInverse else Color.White
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(greetShape)
                                .background(greetBg)
                                .then(
                                    if (mStyle != AppDesignStyle.CornerNook) Modifier.border(0.9.dp, greetBorder, greetShape)
                                    else Modifier,
                                )
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(CN.cardInkFg)
                                    .clickable {
                                        sound.tap()
                                        onPickProfileAvatar?.invoke()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (profileAvatarBmp != null) {
                                    Image(
                                        bitmap = profileAvatarBmp,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    WorkerAvatarIcon(
                                        prefs = prefs,
                                        size = 48.dp,
                                        bgColor = CN.cardInkFg,
                                        iconColor = CN.cardInkBg,
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                if (isEditingName) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(greetInputBg)
                                                .padding(horizontal = 14.dp, vertical = 6.dp),
                                        ) {
                                            BasicTextField(
                                                value = editNameDraft,
                                                onValueChange = { editNameDraft = it },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = CN.cardInkFg,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = CN.fontBody,
                                                ),
                                                cursorBrush = SolidColor(CN.accent),
                                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                                keyboardActions = KeyboardActions(
                                                    onDone = {
                                                        val v = editNameDraft.trim()
                                                        prefs.edit().apply {
                                                            if (v.isNotEmpty()) putString(PROFILE_NAME_KEY, v)
                                                            else remove(PROFILE_NAME_KEY)
                                                        }.apply()
                                                        profileName = v
                                                        isEditingName = false
                                                    },
                                                ),
                                                decorationBox = { inner ->
                                                    if (editNameDraft.isEmpty()) {
                                                        Text(
                                                            text = t("profile_name_ph"),
                                                            color = CN.cardInkMuted,
                                                            fontSize = 16.sp,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                    }
                                                    inner()
                                                },
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.accent)
                                                .clickable {
                                                    val v = editNameDraft.trim()
                                                    prefs.edit().apply {
                                                        if (v.isNotEmpty()) putString(PROFILE_NAME_KEY, v)
                                                        else remove(PROFILE_NAME_KEY)
                                                    }.apply()
                                                    profileName = v
                                                    isEditingName = false
                                                }
                                                .padding(horizontal = 14.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = t("profile_name_save"),
                                                color = greetSaveFg,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                editNameDraft = profileName
                                                isEditingName = true
                                            },
                                    ) {
                                        val greeting = t("menu_greeting") +
                                            if (profileName.trim().isNotEmpty()) ", ${profileName.trim()}" else ""
                                        Text(
                                            text = greeting,
                                            color = CN.cardInkFg,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = t("menu_greeting_sub"),
                                            color = CN.cardInkMuted,
                                            fontSize = 12.5.sp,
                                            fontFamily = CN.fontBody,
                                        )
                                    }
                                }
                            }
                        }

                        // Menu items
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "/settings" to t("menu_profile"),
                                "/app-settings" to t("menu_app_settings"),
                                "/about" to t("menu_about_app"),
                            ).forEach { (path, label) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CN.canvas)
                                        .clickable {
                                            isMenuSheetOpen = false
                                            onNavigate(path)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(CN.surface),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        when (path) {
                                            "/settings" -> IcoCaiDat(size = 21.dp, tint = CN.ink)
                                            "/app-settings" -> IcoSliders(size = 21.dp, tint = CN.ink)
                                            else -> IcoThongTin(size = 21.dp, tint = CN.ink)
                                        }
                                    }
                                    Text(
                                        text = label,
                                        color = CN.ink,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        modifier = Modifier.weight(1f),
                                    )
                                    MlChevronRightIcon(size = 16.dp, color = CN.tertiary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Search Overlay ──
        AnimatedVisibility(
            visible = showSearchOverlay,
            enter = fadeIn(tween(240, easing = CNMotion.EaseOutExpo)),
            exit = fadeOut(tween(180, easing = CNMotion.EaseOutSoft)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(90f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x5C15171C))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showSearchOverlay = false },
                    ),
            )
        }
        AnimatedVisibility(
            visible = showSearchOverlay,
            enter = slideInVertically(
                CNMotion.OffsetSpring,
                initialOffsetY = { it / 6 },
            ) + fadeIn(tween(240, easing = CNMotion.EaseOutExpo)),
            exit = slideOutVertically(
                tween(200, easing = CNMotion.EaseOutSoft),
                targetOffsetY = { it / 8 },
            ) + fadeOut(tween(160, easing = CNMotion.EaseOutSoft)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(100f)
                .statusBarsPadding()
                .padding(top = 68.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                val shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
                Column(
                    modifier = Modifier
                        .widthIn(max = 768.dp)
                        .fillMaxSize()
                        .shadow(24.dp, shape)
                        .clip(shape)
                        .background(CN.canvas),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(CN.well),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CN.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                IcoSearch(size = 18.dp, tint = CN.ink)
                            }
                            Text(
                                text = t("search_placeholder"),
                                color = CN.ink,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.38).sp,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        NookCircleButton(
                            onClick = { showSearchOverlay = false },
                            size = 40.dp,
                            tone = NookCircleTone.Surface,
                        ) {
                            IcoClose(size = 17.dp, tint = CN.ink)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                    ) {
                        searchOverlayContent { showSearchOverlay = false }
                    }
                }
            }
        }

        // ── QR Data Sync & Document OCR Modal ──
        if (canShowQrSync && showQrSyncModal && qrSyncModalContent != null) {
            qrSyncModalContent(
                showQrSyncModal,
                { showQrSyncModal = false },
                jobType,
                khoanCalcType,
                appState.workerId,
                appState.gardenOwnerId,
            )
        } else if (canShowLamCongQrSync && showQrSyncModal && lamCongQrSyncModalContent != null) {
            lamCongQrSyncModalContent(
                showQrSyncModal,
                { showQrSyncModal = false },
                appState.workerId,
                appState.gardenOwnerId,
            )
        }
    }
}
