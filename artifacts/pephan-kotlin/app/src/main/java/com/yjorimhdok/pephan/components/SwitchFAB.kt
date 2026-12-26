package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF as AndroidRectF
import android.graphics.Typeface as AndroidTypeface
import kotlin.math.roundToInt
import com.yjorimhdok.pephan.components.icons.IcoBack
import com.yjorimhdok.pephan.components.icons.IcoCheck
import com.yjorimhdok.pephan.components.icons.IcoHopTac
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.AvatarStore
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.OWNER_AVATARS_KEY
import com.yjorimhdok.pephan.lib.SoundEngine
import com.yjorimhdok.pephan.lib.WORKER_AVATARS_KEY
import com.yjorimhdok.pephan.lib.getRecordPartnerIds
import com.yjorimhdok.pephan.lib.userKeys
import com.yjorimhdok.pephan.components.ui.nookElevatedSurface
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.theme.CN
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Port 1:1 từ: artifacts/pephan/src/components/SwitchFAB.tsx
 */
@Composable
fun rememberAvatarBitmap(dataUrl: String?): ImageBitmap? = remember(dataUrl) {
    if (dataUrl.isNullOrEmpty()) return@remember null
    try {
        val commaIdx = dataUrl.indexOf(',')
        val b64 = if (commaIdx >= 0) dataUrl.substring(commaIdx + 1) else dataUrl
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        val bmp: Bitmap? = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        bmp?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

@Composable
fun rememberWorkerAvatar(prefs: SharedPreferences, workerId: Int?): String? {
    var version by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        AvatarStore.changed.collect { key ->
            if (key == WORKER_AVATARS_KEY) version += 1
        }
    }
    return remember(prefs, workerId, version) {
        AvatarStore.getWorkerAvatar(prefs, workerId)
    }
}

@Composable
fun rememberOwnerAvatar(prefs: SharedPreferences, ownerId: Int?): String? {
    var version by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        AvatarStore.changed.collect { key ->
            if (key == OWNER_AVATARS_KEY) version += 1
        }
    }
    return remember(prefs, ownerId, version) {
        AvatarStore.getOwnerAvatar(prefs, ownerId)
    }
}

@Composable
fun WorkerSilhouetteSvg(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawCircle(color = color, radius = 4.5f, center = Offset(12f, 8f))
            val body = Path().apply {
                moveTo(4.5f, 20.5f)
                cubicTo(4.5f, 16.63f, 7.86f, 13.5f, 12f, 13.5f)
                cubicTo(16.14f, 13.5f, 19.5f, 16.63f, 19.5f, 20.5f)
            }
            drawPath(body, color = color)
        }
    }
}

@Composable
fun OwnerSilhouetteSvg(size: Dp, color: Color, accentColor: Color = CN.accent) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawCircle(color = color, radius = 4f, center = Offset(11f, 9.5f))
            val body = Path().apply {
                moveTo(4f, 20.5f)
                cubicTo(4f, 17f, 7.13f, 14f, 11f, 14f)
                cubicTo(14.87f, 14f, 18f, 17f, 18f, 20.5f)
            }
            drawPath(body, color = color)
            val crown = Path().apply {
                moveTo(15f, 7.5f)
                lineTo(16f, 5f)
                lineTo(17.8f, 6.8f)
                lineTo(19.6f, 4.5f)
                lineTo(21f, 7f)
                lineTo(21f, 10f)
                lineTo(15f, 10f)
                lineTo(15f, 7.5f)
                close()
            }
            drawPath(crown, color = accentColor)
        }
    }
}

@Composable
private fun FabCheckIcon(size: Dp, color: Color, strokeWidth: Float = 3f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(20f, 6f)
                lineTo(9f, 17f)
                lineTo(4f, 12f)
            }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun FabCloseIcon(size: Dp, color: Color, strokeWidth: Float = 2.5f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
fun WorkerAvatarIcon(
    prefs: SharedPreferences,
    size: Dp = 28.dp,
    inverted: Boolean = false,
    bgColor: Color? = null,
    iconColor: Color? = null,
    workerId: Int? = null,
    src: String? = null,
    hasExplicitSrc: Boolean = false,
) {
    val storedSrc = if (!hasExplicitSrc) rememberWorkerAvatar(prefs, workerId) else null
    val avatarSrc = if (hasExplicitSrc) src else storedSrc
    val bmp = rememberAvatarBitmap(avatarSrc)
    val iconSize = size * 0.54f
    val resolvedBg = bgColor ?: if (inverted) CN.surface else CN.ink

    if (bmp != null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(resolvedBg)
                .border(
                    width = if (inverted) 1.5.dp else 1.dp,
                    color = if (inverted) CN.surface else CN.hairline,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        return
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(resolvedBg),
        contentAlignment = Alignment.Center,
    ) {
        WorkerSilhouetteSvg(
            size = iconSize,
            color = iconColor ?: if (inverted) CN.ink else CN.inkInverse,
        )
    }
}

@Composable
fun OwnerAvatarIcon(
    prefs: SharedPreferences,
    size: Dp = 28.dp,
    onWell: Boolean = false,
    ownerId: Int? = null,
    src: String? = null,
    hasExplicitSrc: Boolean = false,
) {
    val storedSrc = if (!hasExplicitSrc) rememberOwnerAvatar(prefs, ownerId) else null
    val avatarSrc = if (hasExplicitSrc) src else storedSrc
    val bmp = rememberAvatarBitmap(avatarSrc)
    val iconSize = size * 0.54f
    val resolvedBg = if (onWell) CN.surface else CN.well

    if (bmp != null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(resolvedBg)
                .border(
                    width = 1.5.dp,
                    color = if (onWell) CN.surface else CN.accentSoft,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        return
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(resolvedBg),
        contentAlignment = Alignment.Center,
    ) {
        OwnerSilhouetteSvg(size = iconSize, color = CN.ink)
    }
}

@Composable
private fun WorkerFabButtonGraphic(prefs: SharedPreferences, workerId: Int?) {
    val src = rememberWorkerAvatar(prefs, workerId)
    val bmp = rememberAvatarBitmap(src)
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
        )
    } else {
        WorkerSilhouetteSvg(size = 22.dp, color = CN.inkInverse)
    }
}

@Composable
private fun OwnerFabButtonGraphic(prefs: SharedPreferences, ownerId: Int?) {
    val src = rememberOwnerAvatar(prefs, ownerId)
    val bmp = rememberAvatarBitmap(src)
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
        )
    } else {
        OwnerSilhouetteSvg(size = 21.dp, color = CN.ink)
    }
}

data class CombineModeConfig(
    val enabled: Boolean = false,
    val jobs: List<String> = emptyList(),
)

private fun loadCombineMode(prefs: SharedPreferences): CombineModeConfig =
    try {
        val raw = prefs.getString("pephan_combine_mode", null) ?: "{\"enabled\":false,\"jobs\":[]}"
        val obj = JSONObject(raw)
        val arr = obj.optJSONArray("jobs") ?: JSONArray()
        CombineModeConfig(
            enabled = obj.optBoolean("enabled", false),
            jobs = List(arr.length()) { arr.optString(it) }.filter { it.isNotEmpty() },
        )
    } catch (_: Throwable) {
        CombineModeConfig()
    }

private fun getCustomJobLabelFAB(prefs: SharedPreferences, key: String): String {
    return try {
        val arr = JSONArray(prefs.getString("pephan_custom_hai_khoans", "[]") ?: "[]")
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("key") == key) {
                return obj.optString("label", key)
            }
        }
        key
    } catch (_: Throwable) {
        key
    }
}

private fun getCustomJobCalcTypeFAB(prefs: SharedPreferences, key: String?): String? {
    if (key.isNullOrEmpty() || key == "lam_cong" || key == "hai_ca_phe" || key == "hai_tieu") return null
    return try {
        val arr = JSONArray(prefs.getString("pephan_custom_hai_khoans", "[]") ?: "[]")
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("key") == key) {
                return obj.optString("calcType", null)?.takeIf { it.isNotEmpty() }
            }
        }
        null
    } catch (_: Throwable) {
        null
    }
}

@Composable
fun SwitchFabInlineButton(
    prefs: SharedPreferences,
    sound: SoundEngine? = null,
    open: Boolean = false,
    hasCoop: Boolean = false,
    onClick: () -> Unit,
) {
    val appState = useAppState()
    val fabInteraction = remember { MutableInteractionSource() }
    val fabPressed by fabInteraction.collectIsPressedAsState()
    val fabScale by animateFloatAsState(
        targetValue = if (fabPressed) 0.93f else 1f,
        animationSpec = tween(80),
        label = "worker_fab_inline_scale",
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .scale(fabScale),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.24f),
                    spotColor = Color.Black.copy(alpha = 0.34f),
                )
                .nookElevatedSurface(
                    shape = CircleShape,
                    backgroundColor = CN.ink,
                    elevation = CN.dockShadowElevation,
                    borderColor = Color.White.copy(alpha = 0.20f),
                )
                .border(1.dp, CN.hairline, CircleShape)
                .clickable(
                    interactionSource = fabInteraction,
                    indication = null,
                    onClick = {
                        sound?.tap()
                        onClick()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (open) {
                FabCloseIcon(size = 20.dp, color = CN.inkInverse, strokeWidth = 2.5f)
            } else {
                WorkerFabButtonGraphic(prefs = prefs, workerId = appState.workerId)
            }
        }
        if (!open && hasCoop) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(CN.accent)
                    .border(2.dp, CN.canvas, CircleShape),
            )
        }
    }
}

@Composable
fun GardenSwitchFabInlineButton(
    prefs: SharedPreferences,
    sound: SoundEngine? = null,
    open: Boolean = false,
    onClick: () -> Unit,
) {
    val appState = useAppState()
    val fabInteraction = remember { MutableInteractionSource() }
    val fabPressed by fabInteraction.collectIsPressedAsState()
    val fabScale by animateFloatAsState(
        targetValue = if (fabPressed) 0.93f else 1f,
        animationSpec = tween(80),
        label = "garden_fab_inline_scale",
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .scale(fabScale)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.24f),
                spotColor = Color.Black.copy(alpha = 0.34f),
            )
            .themeSurface(CircleShape, elevation = 0.dp)
            .border(1.dp, CN.hairline, CircleShape)
            .clickable(
                interactionSource = fabInteraction,
                indication = null,
                onClick = {
                    sound?.tap()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (open) {
            FabCloseIcon(size = 20.dp, color = CN.ink, strokeWidth = 2.5f)
        } else {
            OwnerFabButtonGraphic(prefs = prefs, ownerId = appState.gardenOwnerId)
        }
    }
}

private object SwitchFabCoordinator {
    var activeId by mutableStateOf<String?>(null)
}

@Composable
fun SwitchFAB(
    prefs: SharedPreferences,
    sound: SoundEngine,
    currentRoute: String,
    onRecordsChanged: (() -> Unit)? = null,
    alignStart: Boolean = false,
    externalOpen: Boolean? = null,
    onExternalOpenChange: ((Boolean) -> Unit)? = null,
    showButton: Boolean = true,
    extraBottomOffsetPx: Float = 0f,
) {
    val open = externalOpen ?: (SwitchFabCoordinator.activeId == "worker")
    val setOpen: (Boolean) -> Unit = { value ->
        if (onExternalOpenChange != null) {
            if (value) SwitchFabCoordinator.activeId = null
            onExternalOpenChange(value)
        } else {
            SwitchFabCoordinator.activeId = if (value) {
                "worker"
            } else if (SwitchFabCoordinator.activeId == "worker") {
                null
            } else {
                SwitchFabCoordinator.activeId
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (externalOpen == null && SwitchFabCoordinator.activeId == "worker") {
                SwitchFabCoordinator.activeId = null
            }
        }
    }
    var coopMode by remember { mutableStateOf(false) }
    var selectedPartnerIds by remember { mutableStateOf<List<Int>>(emptyList()) }

    val t = useT()
    val appState = useAppState()
    val localData = useLocalData()

    val isOnTodayTab = currentRoute == "/"
    val isLamCong = appState.jobType == "lam_cong"
    val isHai = appState.jobType == "hai_ca_phe" || appState.jobType == "hai_tieu"
    val isKhoan = !appState.jobType.isNullOrEmpty() && !isLamCong && !isHai
    val calcType = remember(prefs, appState.jobType) { getCustomJobCalcTypeFAB(prefs, appState.jobType) }
    val isKgCoopSupported = isOnTodayTab && !isLamCong && (isHai || calcType == null || calcType == "kg")
    val normalizedJob = appState.jobType.takeUnless { it.isNullOrEmpty() } ?: "hai_ca_phe"

    val workerList = localData.workers
    val otherWorkers = remember(workerList, appState.workerId) {
        workerList.filter { it.id != appState.workerId }
    }
    val workerLabel = when {
        isLamCong -> t("worker_label_lc")
        isKhoan -> t("worker_label_khoan")
        else -> t("worker_label")
    }

    val anchorRecord = remember(
        localData.allRecords,
        appState.workerId,
        appState.gardenOwnerId,
        appState.selectedDate,
        normalizedJob,
        calcType,
        isKgCoopSupported,
    ) {
        if (appState.workerId == null || appState.gardenOwnerId == null || !isKgCoopSupported) {
            null
        } else {
            localData.allRecords.find { r ->
                r.workerId == appState.workerId &&
                    r.gardenOwnerId == appState.gardenOwnerId &&
                    r.date == appState.selectedDate &&
                    (r.jobType.takeUnless { it.isNullOrEmpty() } ?: "hai_ca_phe") == normalizedJob &&
                    r.calcType == calcType
            }
        }
    }

    val currentPartnerIds = remember(anchorRecord) {
        if (anchorRecord != null) getRecordPartnerIds(anchorRecord) else emptyList()
    }
    val hasCoop = currentPartnerIds.isNotEmpty()

    val formattedDateShort = remember(appState.selectedDate) {
        try {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
            val d = inFmt.parse(appState.selectedDate.take(10))
            if (d != null) outFmt.format(d) else appState.selectedDate
        } catch (_: Throwable) {
            appState.selectedDate
        }
    }

    LaunchedEffect(open, isOnTodayTab) {
        if (!open || !isOnTodayTab) coopMode = false
    }

    fun handleSaveCoop() {
        val wId = appState.workerId ?: return
        val gId = appState.gardenOwnerId ?: return
        if (anchorRecord == null) return
        localData.setDayCoopWorkers(
            workerId = wId,
            gardenOwnerId = gId,
            date = appState.selectedDate,
            jobType = normalizedJob,
            calcType = calcType,
            partnerIds = selectedPartnerIds,
            fallbackPricePerKg = appState.selectedPrice,
        )
        onRecordsChanged?.invoke()
        sound.select()
        coopMode = false
        setOpen(false)
    }

    fun handleClearCoop() {
        val wId = appState.workerId ?: return
        val gId = appState.gardenOwnerId ?: return
        if (anchorRecord == null) return
        localData.setDayCoopWorkers(
            workerId = wId,
            gardenOwnerId = gId,
            date = appState.selectedDate,
            jobType = normalizedJob,
            calcType = calcType,
            partnerIds = emptyList(),
            fallbackPricePerKg = appState.selectedPrice,
        )
        onRecordsChanged?.invoke()
        sound.tap()
        selectedPartnerIds = emptyList()
        coopMode = false
        setOpen(false)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (open) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(28f)
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            setOpen(false)
                            coopMode = false
                        },
                    ),
            )
        }

        if (showButton || open) {
        Column(
            modifier = Modifier
                .align(if (alignStart) Alignment.BottomStart else Alignment.BottomEnd)
                .zIndex(30f)
                .offset { IntOffset(0, -extraBottomOffsetPx.roundToInt()) }
                .navigationBarsPadding()
                .padding(
                    start = if (alignStart) 20.dp else 0.dp,
                    end = if (alignStart) 0.dp else 20.dp,
                    bottom = 82.dp,
                ), // 4dp clear above 78dp tab bar
            horizontalAlignment = if (alignStart) Alignment.Start else Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp), // gap-2.5
        ) {
            AnimatedVisibility(
                visible = open,
                enter = fadeIn(tween(150)) + slideInVertically(tween(160)) { 12 },
                exit = fadeOut(tween(120)) + slideOutVertically(tween(120)) { 12 },
            ) {
                Column(
                    modifier = Modifier
                        .width(if (coopMode) 256.dp else 240.dp) // w-64 : w-60
                        .clip(RoundedCornerShape(26.dp))
                        .background(CN.surface)
                        .border(1.dp, CN.hairline, RoundedCornerShape(26.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(12.dp), // p-3
                ) {
                    if (!coopMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, end = 6.dp, bottom = 8.dp), // px-1.5 pb-2
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = workerLabel.uppercase(),
                                color = CN.secondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isKgCoopSupported && appState.workerId != null) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (hasCoop) CN.accentSoft else CN.well)
                                        .clickable {
                                            sound.tap()
                                            selectedPartnerIds = currentPartnerIds
                                            coopMode = true
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp), // px-2 py-1
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp), // gap-1
                                ) {
                                    IcoHopTac(
                                        size = 14.dp,
                                        tint = if (hasCoop) CN.accent else CN.ink,
                                    )
                                    Text(
                                        text = t("coop_harvest_label"),
                                        color = if (hasCoop) CN.accent else CN.ink,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp) // max-h-60
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp), // space-y-1
                        ) {
                            workerList.forEach { w ->
                                val active = appState.workerId == w.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (active) CN.well else Color.Transparent)
                                        .clickable {
                                            appState.setWorkerId(w.id)
                                            setOpen(false)
                                            sound.select()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 8.dp), // px-2 py-2
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp), // gap-2.5
                                ) {
                                    WorkerAvatarIcon(prefs = prefs, size = 28.dp, workerId = w.id)
                                    Text(
                                        text = w.name,
                                        color = CN.ink,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (active) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp) // w-5 h-5
                                                .clip(CircleShape)
                                                .background(CN.ink),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            FabCheckIcon(size = 12.dp, color = CN.inkInverse, strokeWidth = 3f)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Coop mode header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 4.dp, bottom = 10.dp), // px-1 pb-2.5
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp), // gap-2
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp) // w-7 h-7
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .clickable {
                                        sound.tap()
                                        coopMode = false
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                IcoBack(size = 14.dp, tint = CN.ink)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    IcoHopTac(size = 14.dp, tint = CN.accent)
                                    Text(
                                        text = t("coop_harvest_label"),
                                        color = CN.ink,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = formattedDateShort,
                                    color = CN.secondary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = CN.fontBody,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                        }

                        if (anchorRecord == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(CN.canvas)
                                    .padding(horizontal = 12.dp, vertical = 16.dp), // px-3 py-4
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = t("coop_need_record"),
                                    color = CN.secondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = CN.fontBody,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        } else if (otherWorkers.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(CN.canvas)
                                    .padding(horizontal = 12.dp, vertical = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = t("coop_need_workers"),
                                    color = CN.secondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = CN.fontBody,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 208.dp) // max-h-52
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                otherWorkers.forEach { w ->
                                    val selected = w.id in selectedPartnerIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(if (selected) CN.accentSoft else Color.Transparent)
                                            .clickable {
                                                sound.tap()
                                                selectedPartnerIds = if (selected) {
                                                    selectedPartnerIds.filterNot { it == w.id }
                                                } else {
                                                    selectedPartnerIds + w.id
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        WorkerAvatarIcon(
                                            prefs = prefs,
                                            size = 28.dp,
                                            workerId = w.id,
                                            bgColor = if (selected) CN.accent else null,
                                            iconColor = if (selected) Color.White else null,
                                        )
                                        Text(
                                            text = w.name,
                                            color = CN.ink,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = CN.fontRounded,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) CN.accent else CN.well),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (selected) {
                                                IcoCheck(size = 12.dp, tint = Color.White)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp)) // mt-2
                            HorizontalDivider(thickness = 1.dp, color = CN.hairline)
                            Spacer(modifier = Modifier.height(10.dp)) // pt-2.5
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp), // gap-2
                            ) {
                                if (hasCoop) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp) // h-9
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(CN.well)
                                            .clickable { handleClearCoop() },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = t("coop_clear_btn"),
                                            color = CN.secondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(CN.accent)
                                        .clickable { handleSaveCoop() },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("coop_save_btn") + if (selectedPartnerIds.isNotEmpty()) " (÷${selectedPartnerIds.size + 1})" else "",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // FAB button
            if (showButton) {
            val fabInteraction = remember { MutableInteractionSource() }
            val fabPressed by fabInteraction.collectIsPressedAsState()
            val fabScale by animateFloatAsState(
                targetValue = if (fabPressed) 0.93f else 1f,
                animationSpec = tween(80),
                label = "worker_fab_scale",
            )
            Box(
                modifier = Modifier
                    .size(48.dp) // w-12 h-12
                    .scale(fabScale),
            ) {
                if (!open) {
                    val isHaiKhoan = rememberIsHaiKhoan(prefs, appState.jobType)
                    CurvedFabLabel(
                        text = if (isHaiKhoan) t("worker_label") else t("worker_label_lc"),
                        modifier = Modifier.fillMaxSize(),
                        centerAngleDeg = if (hasCoop) -98f else -90f,
                        radiusOffsetDp = 6.0.dp,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(
                            elevation = 12.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.28f),
                            spotColor = Color.Black.copy(alpha = 0.40f),
                        )
                        .nookElevatedSurface(
                            shape = CircleShape,
                            backgroundColor = CN.ink,
                            elevation = CN.dockShadowElevation,
                            borderColor = Color.White.copy(alpha = 0.20f),
                        )
                        .border(1.dp, CN.hairline, CircleShape)
                        .clickable(
                            interactionSource = fabInteraction,
                            indication = null,
                            onClick = {
                                setOpen(!open)
                                sound.tap()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (open) {
                        FabCloseIcon(size = 20.dp, color = CN.inkInverse, strokeWidth = 2.5f)
                    } else {
                        WorkerFabButtonGraphic(prefs = prefs, workerId = appState.workerId)
                    }
                }
                if (!open && hasCoop) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp) // -top-0.5 -right-0.5
                            .size(14.dp) // w-3.5 h-3.5
                            .clip(CircleShape)
                            .background(CN.accent)
                            .border(2.dp, CN.canvas, CircleShape),
                    )
                }
            }
            }
        }
        }
    }
}

@Composable
private fun rememberIsHaiKhoan(
    prefs: SharedPreferences,
    jobType: String?,
): Boolean {
    val isHai = jobType == "hai_ca_phe" || jobType == "hai_tieu"
    var modeVersion by remember { mutableIntStateOf(0) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key != null && (key.startsWith("pephan_hai_mode_") || key == KEYS.currentUid)) {
                modeVersion++
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return remember(prefs, jobType, isHai, modeVersion) {
        if (!isHai) {
            false
        } else {
            val uid = prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
            val mode = prefs.getString(userKeys.haiMode(uid, jobType), "khoan") ?: "khoan"
            mode != "ngay"
        }
    }
}

@Composable
private fun CurvedFabLabel(
    text: String,
    modifier: Modifier = Modifier,
    centerAngleDeg: Float = -90f,
    radiusOffsetDp: Dp = 6.5.dp,
) {
    val textColor = CN.ink.toArgb()
    val haloColor = CN.canvas.copy(alpha = 0.94f).toArgb()
    Canvas(modifier = modifier) {
        val radius = (size.minDimension / 2f) + radiusOffsetDp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rect = AndroidRectF(cx - radius, cy - radius, cx + radius, cy + radius)
        val sweep = 150f
        val start = centerAngleDeg - (sweep / 2f)
        val arcPath = AndroidPath().apply {
            addArc(rect, start, sweep)
        }
        val textSizePx = 9.sp.toPx()
        val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = 3.5.dp.toPx()
            strokeJoin = AndroidPaint.Join.ROUND
            strokeCap = AndroidPaint.Cap.ROUND
            color = haloColor
            textSize = textSizePx
            typeface = AndroidTypeface.create(AndroidTypeface.DEFAULT, AndroidTypeface.BOLD)
            textAlign = AndroidPaint.Align.CENTER
            letterSpacing = 0.02f
        }
        val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = textColor
            textSize = textSizePx
            typeface = AndroidTypeface.create(AndroidTypeface.DEFAULT, AndroidTypeface.BOLD)
            textAlign = AndroidPaint.Align.CENTER
            letterSpacing = 0.02f
        }
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.drawTextOnPath(text, arcPath, 0f, 0f, strokePaint)
            native.drawTextOnPath(text, arcPath, 0f, 0f, fillPaint)
        }
    }
}

@Composable
fun GardenSwitchFAB(
    prefs: SharedPreferences,
    sound: SoundEngine,
    alignStart: Boolean = false,
    externalOpen: Boolean? = null,
    onExternalOpenChange: ((Boolean) -> Unit)? = null,
    showButton: Boolean = true,
    extraBottomOffsetPx: Float = 0f,
) {
    val open = externalOpen ?: (SwitchFabCoordinator.activeId == "garden")
    val setOpen: (Boolean) -> Unit = { value ->
        if (onExternalOpenChange != null) {
            if (value) SwitchFabCoordinator.activeId = null
            onExternalOpenChange(value)
        } else {
            SwitchFabCoordinator.activeId = if (value) {
                "garden"
            } else if (SwitchFabCoordinator.activeId == "garden") {
                null
            } else {
                SwitchFabCoordinator.activeId
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (externalOpen == null && SwitchFabCoordinator.activeId == "garden") {
                SwitchFabCoordinator.activeId = null
            }
        }
    }
    val t = useT()
    val appState = useAppState()
    val localData = useLocalData()

    val isLamCong = appState.jobType == "lam_cong"
    val isHai = appState.jobType == "hai_ca_phe" || appState.jobType == "hai_tieu"
    val isCustomJob = !appState.jobType.isNullOrEmpty() && !isLamCong && !isHai
    val isKhoanSaoOrHo = remember(prefs, isCustomJob, appState.jobType) {
        if (!isCustomJob || appState.jobType.isNullOrEmpty()) {
            false
        } else {
            val ct = getCustomJobCalcTypeFAB(prefs, appState.jobType)
            ct == "sao_hecta" || ct == "ho" || ct == "bao" || ct == "san_luong_kg"
        }
    }

    val gardenList = localData.gardenOwners
    val gardenLabel = when {
        isKhoanSaoOrHo -> t("lc_owner_fallback")
        isLamCong -> t("garden_label_lc")
        else -> t("garden_label")
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (open) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(28f)
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { setOpen(false) },
                    ),
            )
        }

        if (showButton || open) {
        Column(
            modifier = Modifier
                .align(if (alignStart) Alignment.BottomStart else Alignment.BottomEnd)
                .zIndex(30f)
                .offset { IntOffset(0, -extraBottomOffsetPx.roundToInt()) }
                .navigationBarsPadding()
                .padding(
                    start = if (alignStart) 78.dp else 0.dp,
                    end = if (alignStart) 0.dp else 78.dp,
                    bottom = 82.dp,
                ), // 4dp clear above 78dp tab bar
            horizontalAlignment = if (alignStart) Alignment.Start else Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(
                visible = open,
                enter = fadeIn(tween(150)) + slideInVertically(tween(160)) { 12 },
                exit = fadeOut(tween(120)) + slideOutVertically(tween(120)) { 12 },
            ) {
                Column(
                    modifier = Modifier
                        .width(224.dp) // w-56
                        .clip(RoundedCornerShape(26.dp))
                        .background(CN.surface)
                        .border(1.dp, CN.hairline, RoundedCornerShape(26.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(12.dp),
                ) {
                    Text(
                        text = gardenLabel.uppercase(),
                        color = CN.secondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        fontFamily = CN.fontRounded,
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        gardenList.forEach { g ->
                            val active = appState.gardenOwnerId == g.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (active) CN.well else Color.Transparent)
                                    .clickable {
                                        appState.setGardenOwnerId(g.id)
                                        setOpen(false)
                                        sound.select()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OwnerAvatarIcon(prefs = prefs, size = 28.dp, onWell = active, ownerId = g.id)
                                Text(
                                    text = g.name,
                                    color = CN.ink,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (active) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(CN.ink),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        FabCheckIcon(size = 12.dp, color = CN.inkInverse, strokeWidth = 3f)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showButton) {
            val fabInteraction = remember { MutableInteractionSource() }
            val fabPressed by fabInteraction.collectIsPressedAsState()
            val fabScale by animateFloatAsState(
                targetValue = if (fabPressed) 0.93f else 1f,
                animationSpec = tween(80),
                label = "garden_fab_scale",
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .scale(fabScale),
            ) {
                if (!open) {
                    val isHaiKhoan = rememberIsHaiKhoan(prefs, appState.jobType)
                    CurvedFabLabel(
                        text = if (isHaiKhoan) t("garden_label") else t("garden_label_lc"),
                        modifier = Modifier.fillMaxSize(),
                        centerAngleDeg = -90f,
                        radiusOffsetDp = 6.0.dp,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(
                            elevation = 12.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.28f),
                            spotColor = Color.Black.copy(alpha = 0.40f),
                        )
                        .themeSurface(CircleShape, elevation = 0.dp)
                        .border(1.dp, CN.hairline, CircleShape)
                        .clickable(
                            interactionSource = fabInteraction,
                            indication = null,
                            onClick = {
                                setOpen(!open)
                                sound.tap()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (open) {
                        FabCloseIcon(size = 20.dp, color = CN.ink, strokeWidth = 2.5f)
                    } else {
                        OwnerFabButtonGraphic(prefs = prefs, ownerId = appState.gardenOwnerId)
                    }
                }
            }
            }
        }
        }
    }
}

@Composable
fun CombineModeFAB(
    prefs: SharedPreferences,
    sound: SoundEngine,
    combineVersion: Int = 0,
) {
    var open by remember { mutableStateOf(false) }
    val combineMode = remember(prefs, combineVersion) { loadCombineMode(prefs) }
    val t = useT()
    val appState = useAppState()

    if (!combineMode.enabled || combineMode.jobs.isEmpty()) return

    fun getLabel(jk: String): String = when (jk) {
        "lam_cong" -> t("badge_lam_ngay")
        "hai_ca_phe" -> t("job_hai_ca_phe")
        "hai_tieu" -> t("job_hai_tieu")
        else -> getCustomJobLabelFAB(prefs, jk)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (open) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(28f)
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { open = false },
                    ),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .zIndex(30f)
                .navigationBarsPadding()
                .padding(start = 20.dp, bottom = 82.dp), // 4dp clear above 78dp tab bar
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(
                visible = open,
                enter = fadeIn(tween(160)) + slideInVertically(tween(160)) { 10 } + scaleIn(tween(160), initialScale = 0.94f),
                exit = fadeOut(tween(160)) + slideOutVertically(tween(160)) { 10 } + scaleOut(tween(160), targetScale = 0.94f),
            ) {
                Column(
                    modifier = Modifier
                        .width(224.dp) // w-56
                        .themeSurface(RoundedCornerShape(26.dp), elevation = CN.dockShadowElevation)
                        .padding(12.dp),
                ) {
                    Text(
                        text = t("combine_today_title").uppercase(),
                        color = CN.secondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        fontFamily = CN.fontRounded,
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        combineMode.jobs.forEach { jk ->
                            val active = appState.jobType == jk
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (active) CN.well else Color.Transparent)
                                    .clickable {
                                        appState.setJobType(jk)
                                        open = false
                                        sound.select()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp), // px-3 py-2.5
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = getLabel(jk),
                                    color = CN.ink,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (active) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(CN.accent),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        FabCheckIcon(size = 12.dp, color = Color.White, strokeWidth = 3f)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val fabInteraction = remember { MutableInteractionSource() }
            val fabPressed by fabInteraction.collectIsPressedAsState()
            val fabScale by animateFloatAsState(
                targetValue = if (fabPressed) 0.93f else 1f,
                animationSpec = tween(80),
                label = "combine_fab_scale",
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .scale(fabScale)
                    .shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.28f),
                        spotColor = Color.Black.copy(alpha = 0.40f),
                    )
                    .nookElevatedSurface(
                        shape = CircleShape,
                        backgroundColor = CN.accent,
                        elevation = CN.dockShadowElevation,
                        borderColor = Color.White.copy(alpha = 0.28f),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    .clickable(
                        interactionSource = fabInteraction,
                        indication = null,
                        onClick = {
                            open = !open
                            sound.tap()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (open) {
                    FabCloseIcon(size = 20.dp, color = Color.White, strokeWidth = 2.5f)
                } else {
                    Canvas(modifier = Modifier.size(21.dp)) {
                        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
                            drawRoundRect(Color.White, Offset(4f, 4f), Size(7f, 7f), CornerRadius(2.5f, 2.5f))
                            drawRoundRect(Color.White.copy(alpha = 0.65f), Offset(13f, 4f), Size(7f, 7f), CornerRadius(2.5f, 2.5f))
                            drawRoundRect(Color.White.copy(alpha = 0.65f), Offset(4f, 13f), Size(7f, 7f), CornerRadius(2.5f, 2.5f))
                            drawRoundRect(Color.White.copy(alpha = 0.65f), Offset(13f, 13f), Size(7f, 7f), CornerRadius(2.5f, 2.5f))
                        }
                    }
                }
            }
        }
    }
}
