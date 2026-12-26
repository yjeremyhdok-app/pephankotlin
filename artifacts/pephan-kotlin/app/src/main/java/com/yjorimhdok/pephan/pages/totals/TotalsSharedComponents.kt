package com.yjorimhdok.pephan.pages.totals

import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.components.icons.IcoCart
import com.yjorimhdok.pephan.components.icons.IconTinhTong
import com.yjorimhdok.pephan.components.rememberAvatarBitmap
import com.yjorimhdok.pephan.components.rememberOwnerAvatar
import com.yjorimhdok.pephan.components.rememberWorkerAvatar
import com.yjorimhdok.pephan.components.ui.AnimatedCounter
import com.yjorimhdok.pephan.components.ui.CornerNookDatePicker
import com.yjorimhdok.pephan.components.ui.formatDisplayDate
import com.yjorimhdok.pephan.hooks.calcDayIncome
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.lib.LocalGardenOwner
import com.yjorimhdok.pephan.lib.LocalWorker
import com.yjorimhdok.pephan.lib.calcSlotsTotalIncome
import com.yjorimhdok.pephan.lib.computeAdvanceShare
import com.yjorimhdok.pephan.lib.getRecordTotalBags
import com.yjorimhdok.pephan.lib.workerKeys
import com.yjorimhdok.pephan.theme.CN
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Port 1:1 từ shared components trong: artifacts/pephan/src/pages/totals.tsx
 * (WorkerFabIcon, OwnerFabIcon, DeductAdvanceSheet, StatsDialog, ValidationToast)
 */
@Composable
internal fun TotalsWorkerFabIcon(
    prefs: SharedPreferences,
    active: Boolean,
    size: Dp = 36.dp,
    workerId: Int? = null,
) {
    val src = rememberWorkerAvatar(prefs, workerId)
    val bmp = rememberAvatarBitmap(src)
    val iconSize = (size.value * 0.52f).coerceAtLeast(12f).dp
    if (bmp != null) {
        Box(
            modifier = Modifier
                .size(size)
                .alpha(if (active) 1f else 0.45f)
                .clip(CircleShape)
                .background(CN.ink)
                .border(1.dp, CN.hairline, CircleShape),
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
            .alpha(if (active) 1f else 0.45f)
            .clip(CircleShape)
            .background(CN.ink),
        contentAlignment = Alignment.Center,
    ) {
        val fg = CN.inkInverse
        Canvas(modifier = Modifier.size(iconSize)) {
            scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
                drawCircle(fg, radius = 4.5f, center = Offset(12f, 8f))
                val p = Path().apply {
                    moveTo(4.5f, 20.5f)
                    cubicTo(4.5f, 16.63f, 7.86f, 13.5f, 12f, 13.5f)
                    cubicTo(16.14f, 13.5f, 19.5f, 16.63f, 19.5f, 20.5f)
                }
                drawPath(p, color = fg)
            }
        }
    }
}

@Composable
internal fun TotalsOwnerFabIcon(
    prefs: SharedPreferences,
    active: Boolean,
    size: Dp = 36.dp,
    ownerId: Int? = null,
    onWell: Boolean = false,
) {
    val src = rememberOwnerAvatar(prefs, ownerId)
    val bmp = rememberAvatarBitmap(src)
    val iconSize = (size.value * 0.5f).coerceAtLeast(12f).dp
    if (bmp != null) {
        Box(
            modifier = Modifier
                .size(size)
                .alpha(if (active) 1f else 0.45f)
                .clip(CircleShape)
                .background(if (onWell) CN.surface else CN.well)
                .border(1.dp, if (onWell) CN.surface else CN.accentSoft, CircleShape),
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
            .alpha(if (active) 1f else 0.45f)
            .clip(CircleShape)
            .background(if (onWell) CN.surface else CN.well),
        contentAlignment = Alignment.Center,
    ) {
        val fg = CN.ink
        val accent = CN.accent
        Canvas(modifier = Modifier.size(iconSize)) {
            scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
                drawCircle(fg, radius = 4f, center = Offset(11f, 9.5f))
                val body = Path().apply {
                    moveTo(4f, 20.5f)
                    cubicTo(4f, 17f, 7.13f, 14f, 11f, 14f)
                    cubicTo(14.87f, 14f, 18f, 17f, 18f, 20.5f)
                }
                drawPath(body, color = fg)
                val crown = Path().apply {
                    moveTo(15f, 7.5f)
                    lineTo(16f, 5f)
                    lineTo(17.8f, 6.8f)
                    lineTo(19.6f, 4.5f)
                    lineTo(21f, 7f)
                    lineTo(21f, 10f)
                    lineTo(15f, 10f)
                    close()
                }
                drawPath(crown, color = accent)
            }
        }
    }
}

@Composable
internal fun TotalsValidationToast(
    message: String?,
    modifier: Modifier = Modifier,
) {
    if (message.isNullOrEmpty()) return
    Box(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .shadow(16.dp, CircleShape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
            .clip(CircleShape)
            .background(CN.ink)
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PephanLogoMark(size = 18.dp, variant = PephanLogoVariant.Light)
            Text(
                text = message,
                color = CN.surface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = CN.fontRounded,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun TotalsDeductAdvanceSheet(
    open: Boolean,
    onClose: () -> Unit,
    advanceItems: List<TotalsAdvanceItem>,
    selectedDeductIds: Set<String>,
    toggleDeductItem: (String) -> Unit,
    toggleAllDeduct: () -> Unit,
    workerIdForShare: Int?,
    advancesTotal: Double,
    t: (String) -> String,
) {
    if (!open) return
    val allSelected = advanceItems.isNotEmpty() && selectedDeductIds.size == advanceItems.size

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6615171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 36.dp),
            ) {
                // Grab handle
                Box(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(modifier = Modifier.width(40.dp).height(6.dp).clip(CircleShape).background(CN.well))
                }
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(CN.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            TotalsCheckIcon(16.dp, CN.accent, strokeWidth = 3f)
                        }
                        Text(
                            text = t("pick_deduct_title"),
                            color = CN.ink,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.5.sp,
                            letterSpacing = (-0.28).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        TotalsXIcon(16.dp, CN.ink)
                    }
                }
                Text(
                    text = t("pick_deduct_hint"),
                    color = CN.secondary,
                    fontFamily = CN.fontBody,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 42.dp, bottom = 16.dp),
                )

                if (advanceItems.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(CN.canvas)
                            .padding(vertical = 36.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(2.dp, CN.hairline, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoCart(modifier = Modifier.size(24.dp), tint = CN.tertiary)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = t("no_advance_items"),
                            color = CN.secondary,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    // Select all row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(CN.canvas)
                            .clickable(onClick = toggleAllDeduct)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (allSelected) CN.ink else CN.surface)
                                    .then(if (!allSelected) Modifier.border(1.5.dp, CN.hairline, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (allSelected) TotalsCheckIcon(12.dp, CN.inkInverse, strokeWidth = 3f)
                            }
                            Text(
                                text = if (allSelected) t("deselect_all") else t("select_all"),
                                color = CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(CN.surface)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${selectedDeductIds.size}/${advanceItems.size}",
                                color = CN.secondary,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                            )
                        }
                    }

                    // Item list
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        advanceItems.forEach { item ->
                            val checked = selectedDeductIds.contains(item.id)
                            val share = computeAdvanceShare(item.toShareLike(), workerIdForShare)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (checked) CN.accentSoft else CN.canvas)
                                    .clickable { toggleDeductItem(item.id) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (checked) CN.accent else CN.surface)
                                        .then(if (!checked) Modifier.border(1.5.dp, CN.hairline, CircleShape) else Modifier),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (checked) TotalsCheckIcon(14.dp, Color.White, strokeWidth = 3f)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = item.name + if (item.quantity > 1.0) " ×${totalsFormatNumCompact(item.quantity)}" else "",
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (share.isShared) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(if (checked) CN.surface else CN.well)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = if (share.hasWeights) "${share.workerParts}/${share.totalParts}" else "÷${share.totalParts}",
                                                    color = if (checked) CN.accent else CN.secondary,
                                                    fontFamily = CN.fontRounded,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.5.sp,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = item.date,
                                        color = CN.secondary,
                                        fontFamily = CN.fontBody,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${totalsFormatK(share.shareAmt)}k",
                                        color = if (checked) CN.accent else CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp,
                                    )
                                    if (share.isShared) {
                                        Text(
                                            text = "${totalsFormatK(item.price, 0)}k",
                                            color = CN.tertiary,
                                            fontFamily = CN.fontBody,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 11.sp,
                                            textDecoration = TextDecoration.LineThrough,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Summary total bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.cardInkBg)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${t("total_deduct")} (${selectedDeductIds.size} ${t("advances_count")})",
                            color = CN.cardInkMuted,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${totalsFormatVnd(advancesTotal)} đ",
                            color = CN.cardInkFg,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(CN.accent)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = t("confirm_deduct"),
                        color = Color.White,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TotalsStatsDialog(
    prefs: SharedPreferences,
    onClose: () -> Unit,
    workers: List<LocalWorker>,
    gardenOwners: List<LocalGardenOwner>,
    price: Double,
    t: (String) -> String,
    jobType: String?,
    initialWorkerId: Int?,
    initialGardenOwnerId: Int?,
) {
    val isCustomJob = jobType != null && jobType != "hai_ca_phe" && jobType != "hai_tieu" && jobType != "lam_cong"
    val allRecords = useLocalData().allRecords
    val currentJt = jobType.orEmpty().ifEmpty { "hai_ca_phe" }
    val calcType = if (isCustomJob && jobType != null) totalsGetCalcTypeForJob(prefs, jobType) else null
    val todayStr = remember { totalsTodayYmd() }

    var statsTab by remember { mutableStateOf(if (jobType == "lam_cong") "ngay" else "khoan") }
    var dateFilter by remember { mutableStateOf("today") } // today | all | custom
    var customDate by remember { mutableStateOf(todayStr) }
    var showCustomDatePicker by remember { mutableStateOf(false) }
    val activeDate = when (dateFilter) {
        "today" -> todayStr
        "custom" -> customDate
        else -> null
    }
    var selWorkers by remember { mutableStateOf(if (initialWorkerId != null) setOf(initialWorkerId) else emptySet()) }
    var selOwners by remember { mutableStateOf(if (initialGardenOwnerId != null) setOf(initialGardenOwnerId) else emptySet()) }
    var showDeductDialog by remember { mutableStateOf(false) }
    var selectedDeductIds by remember { mutableStateOf(emptySet<String>()) }
    var divideBy by remember { mutableIntStateOf(1) }
    var showCustomDivide by remember { mutableStateOf(false) }
    var customDivideInput by remember { mutableStateOf("") }

    val uid = remember(prefs) { totalsGetUid(prefs) }
    val computedNgayStats = remember(selWorkers, selOwners, jobType, currentJt, activeDate, uid) {
        var totalDays = 0
        var totalIncome = 0.0
        var totalOvertime = 0.0
        for (wid in selWorkers) {
            for (gid in selOwners) {
                val salary = prefs.getString(workerKeys.adminSalary(uid, wid.toString()), null)?.toDoubleOrNull() ?: 200.0
                val otRate = prefs.getString(workerKeys.overtimeRate(uid, wid.toString()), null)?.toDoubleOrNull() ?: 30.0
                val statsJt = if (jobType == "lam_cong") "lam_cong" else currentJt
                val att = totalsLoadAttendanceForJob(prefs, uid, wid, gid, statsJt)
                for ((date, v) in att) {
                    val status = v.optString("status", "")
                    val entryJt = v.optString("jobType", "").ifEmpty { null }
                    if (status != "worked") continue
                    if (!totalsAttendanceBelongsToJob(entryJt, statsJt)) continue
                    if (activeDate != null && date != activeDate) continue
                    val wc = v.optInt("workerCount", 1).coerceAtLeast(1)
                    val daySalary = if (v.has("adminSalarySnapshot") && !v.isNull("adminSalarySnapshot")) v.optDouble("adminSalarySnapshot") else salary
                    val dayOtRate = if (v.has("overtimeRateSnapshot") && !v.isNull("overtimeRateSnapshot")) v.optDouble("overtimeRateSnapshot") else otRate
                    val otHours = v.optDouble("overtimeHours", 0.0)
                    val customHours = if (v.has("customHours") && !v.isNull("customHours")) v.optDouble("customHours") else null
                    val slotsTotal = calcSlotsTotalIncome(prefs, date, wc, daySalary, dayOtRate)
                    val inc = if (slotsTotal > 0) slotsTotal else calcDayIncome(daySalary, dayOtRate, otHours, customHours) * wc
                    totalDays++
                    totalIncome += inc
                    if (slotsTotal <= 0.0) {
                        totalOvertime += otHours * dayOtRate * 1000.0 * wc
                    }
                }
            }
        }
        Triple(totalDays, totalIncome, totalOvertime)
    }

    val synthRecords = remember(allRecords, selWorkers, selOwners, calcType, jobType, currentJt, isCustomJob) {
        totalsSynthesizeHoRecordsMulti(prefs, allRecords, selWorkers, selOwners, jobType, currentJt, isCustomJob, calcType)
    }
    val effectiveRecords = remember(allRecords, synthRecords) { allRecords + synthRecords }
    val matchingRecords = remember(effectiveRecords, selWorkers, selOwners, currentJt, isCustomJob, calcType, activeDate) {
        if (selWorkers.isEmpty() || selOwners.isEmpty()) emptyList()
        else effectiveRecords.filter { r ->
            selWorkers.contains(r.workerId) &&
                selOwners.contains(r.gardenOwnerId) &&
                (r.jobType.orEmpty().ifEmpty { "hai_ca_phe" }) == currentJt &&
                (!isCustomJob || r.calcType == calcType) &&
                (activeDate == null || r.date == activeDate)
        }
    }
    val totalKg = remember(matchingRecords) { matchingRecords.sumOf { it.totalKg } }
    val totalBags = remember(matchingRecords, calcType) {
        if (totalsIsHoLike(calcType) || calcType == "sao_hecta") 0.0
        else matchingRecords.sumOf { getRecordTotalBags(it) }
    }
    val totalIncome = remember(matchingRecords, calcType, price) {
        matchingRecords.sumOf { totalsGetRecordDayIncome(prefs, it, calcType, price) }
    }
    val hasSelection = selWorkers.isNotEmpty() && selOwners.isNotEmpty()

    val singleWorkerId = if (selWorkers.size == 1) selWorkers.first() else null
    val singleOwnerId = if (selOwners.size == 1) selOwners.first() else null
    val advanceItems = remember(singleOwnerId, singleWorkerId) {
        if (singleWorkerId != null && singleOwnerId != null) {
            totalsLoadAdvancesItemsForPair(prefs, singleOwnerId, singleWorkerId)
        } else emptyList()
    }
    val advancesTotal = advanceItems
        .filter { selectedDeductIds.contains(it.id) }
        .sumOf { computeAdvanceShare(it.toShareLike(), singleWorkerId).shareAmt }
    val netIncome = if (advancesTotal > 0) max(0.0, totalIncome - advancesTotal) else totalIncome
    val baseDisplayedIncome = if (advancesTotal > 0) netIncome else totalIncome
    val displayedIncome = if (divideBy > 1) (baseDisplayedIncome / divideBy).roundToLong().toDouble() else baseDisplayedIncome

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6615171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 36.dp),
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
                    Box(modifier = Modifier.width(40.dp).height(6.dp).clip(CircleShape).background(CN.well))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(CN.well),
                            contentAlignment = Alignment.Center,
                        ) {
                            IconTinhTong(modifier = Modifier.size(16.dp), tint = CN.ink)
                        }
                        Text(
                            text = t("stats_btn"),
                            color = CN.ink,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.5.sp,
                            letterSpacing = (-0.28).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(CN.well).clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        TotalsXIcon(16.dp, CN.ink)
                    }
                }

                if (!isCustomJob && jobType != "lam_cong") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .clip(CircleShape)
                            .background(CN.canvas)
                            .padding(4.dp),
                    ) {
                        listOf("khoan" to t("badge_hai_khoan"), "ngay" to t("badge_hai_ngay")).forEach { (tab, label) ->
                            val active = statsTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (active) CN.ink else Color.Transparent)
                                    .clickable { statsTab = tab }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) CN.inkInverse else CN.secondary,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Worker selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = when {
                                    statsTab == "ngay" -> t(if (jobType == "lam_cong") "worker_label_lc" else "worker_label")
                                    calcType == "sao_hecta" -> t("doi_lam_label")
                                    else -> t(if (isCustomJob) "worker_label_khoan" else "worker_label")
                                },
                                color = CN.secondary,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                            Text(
                                text = if (selWorkers.size == workers.size && workers.isNotEmpty()) t("stats_deselect") else t("stats_select_all"),
                                color = CN.secondary,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable {
                                    selWorkers = if (selWorkers.size == workers.size) emptySet() else workers.map { it.id }.toSet()
                                },
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            workers.forEach { w ->
                                val active = selWorkers.contains(w.id)
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) CN.ink else CN.canvas)
                                        .clickable {
                                            selWorkers = if (active) selWorkers - w.id else selWorkers + w.id
                                        }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = w.name,
                                        color = if (active) CN.inkInverse else CN.text,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    }

                    // Owner selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (statsTab == "ngay") t(if (jobType == "lam_cong") "garden_label_lc" else "garden_label") else t("garden_label"),
                                color = CN.secondary,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                            Text(
                                text = if (selOwners.size == gardenOwners.size && gardenOwners.isNotEmpty()) t("stats_deselect") else t("stats_select_all"),
                                color = CN.secondary,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable {
                                    selOwners = if (selOwners.size == gardenOwners.size) emptySet() else gardenOwners.map { it.id }.toSet()
                                },
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            gardenOwners.forEach { g ->
                                val active = selOwners.contains(g.id)
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) CN.ink else CN.canvas)
                                        .clickable {
                                            selOwners = if (active) selOwners - g.id else selOwners + g.id
                                        }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = g.name,
                                        color = if (active) CN.inkInverse else CN.text,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    }

                    // Date Filter Bar
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(CN.well)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf("today" to t("nav_today"), "all" to t("ranking_filter_all"), "custom" to (if (dateFilter == "custom") totalsFormatDateShortYy(customDate) else t("ranking_filter_pick_date"))).forEach { (key, label) ->
                                val active = dateFilter == key
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(if (active) Modifier.shadow(1.dp, CircleShape) else Modifier)
                                        .clip(CircleShape)
                                        .background(if (active) CN.surface else Color.Transparent)
                                        .clickable { dateFilter = key }
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                ) {
                                    if (key == "custom") {
                                        TotalsCalendarIcon(14.dp, if (active) CN.ink else CN.secondary)
                                    }
                                    Text(
                                        text = label,
                                        color = if (active) CN.ink else CN.secondary,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (dateFilter == "custom") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(CN.canvas)
                                    .clickable { showCustomDatePicker = true }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TotalsCalendarIcon(14.dp, CN.accent)
                                    Text(
                                        text = t("ranking_filter_view_date"),
                                        color = CN.secondary,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = formatDisplayDate(customDate),
                                        color = CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                    )
                                    TotalsChevronRightIcon(14.dp, CN.tertiary)
                                }
                            }
                        }
                    }

                    // Results section
                    if (statsTab == "ngay") {
                        val (ngayDays, ngayInc, ngayOt) = computedNgayStats
                        when {
                            !hasSelection || ngayDays == 0 -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(CN.canvas)
                                        .padding(vertical = 32.dp, horizontal = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(15.dp))
                                            .border(2.dp, CN.hairline, RoundedCornerShape(15.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IconTinhTong(modifier = Modifier.size(20.dp), tint = CN.tertiary)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = t(if (!hasSelection) "stats_no_data" else "reconcile_no_data"),
                                        color = CN.secondary,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                            else -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(CN.cardInkBg)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(t(if (jobType == "lam_cong") "badge_lam_ngay" else "badge_hai_ngay"), color = CN.cardInkMuted, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text("$ngayDays ${t("days_unit")}", color = CN.cardInkFg, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                    }
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(CN.cardInkMuted.copy(alpha = 0.25f)))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(t("stats_total_income"), color = CN.cardInkMuted, fontFamily = CN.fontBody, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        Text("${totalsFormatVnd(ngayInc)} đ", color = CN.cardInkFg, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                                    }
                                    if (ngayOt > 0) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(t("overtime_total_label").ifEmpty { "Tổng tăng ca" }, color = CN.cardInkMuted, fontFamily = CN.fontBody, fontWeight = FontWeight.Medium, fontSize = 12.sp)
                                            Text("+${totalsFormatVnd(ngayOt)} đ", color = CN.accent, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(CN.cardInkMuted.copy(alpha = 0.25f)))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(t("total_income_label").ifEmpty { "Thu nhập hái ngày" }, color = CN.cardInkMuted, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("${totalsFormatVnd(ngayInc)} đ", color = CN.cardInkFg, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (hasSelection) CN.cardInkBg else CN.canvas)
                                .padding(16.dp),
                        ) {
                            if (!hasSelection) {
                                Text(
                                    text = t("stats_no_data"),
                                    color = CN.secondary,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                )
                            } else {
                                val unitStr = when {
                                    totalsIsHoLike(calcType) -> totalsGetHoLikeUnit(calcType, t)
                                    calcType == "sao_hecta" -> t("sao_unit")
                                    else -> "kg"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(t("stats_total_kg"), color = CN.cardInkMuted, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Spacer(Modifier.height(4.dp))
                                        AnimatedCounter(
                                            value = totalKg,
                                            suffix = " $unitStr",
                                            style = TextStyle(color = CN.cardInkFg, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp),
                                        )
                                        if (totalBags > 0) {
                                            Spacer(Modifier.height(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(CN.accentSoft)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = "${totalsFormatNumber(totalBags)} ${t("bao_unit")}",
                                                    color = CN.accent,
                                                    fontFamily = CN.fontRounded,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 11.sp,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "${selWorkers.size} ${t("stat_worker_unit")} × ${selOwners.size} ${t("stat_garden_unit")}",
                                            color = CN.cardInkMuted,
                                            fontFamily = CN.fontBody,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 11.5.sp,
                                        )
                                    }

                                    if (price > 0 || totalsIsHoLike(calcType) || calcType == "sao_hecta") {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .fillMaxHeight()
                                                .background(CN.cardInkMuted.copy(alpha = 0.25f)),
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                text = if (divideBy > 1) t("per_person_label") else t("stats_total_income"),
                                                color = CN.cardInkMuted,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            AnimatedCounter(
                                                value = displayedIncome,
                                                suffix = " đ",
                                                style = TextStyle(color = CN.cardInkFg, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp),
                                            )
                                            if (divideBy > 1) {
                                                Text(
                                                    text = "${totalsFormatVnd(baseDisplayedIncome)} đ ÷ $divideBy",
                                                    color = CN.cardInkMuted,
                                                    fontFamily = CN.fontBody,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.sp,
                                                )
                                            }
                                            if (advancesTotal > 0) {
                                                Text(
                                                    text = "-${totalsFormatK(advancesTotal)}k ${t("deducted_label")}",
                                                    color = CN.accent,
                                                    fontFamily = CN.fontRounded,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                )
                                            }
                                            if (!totalsIsHoLike(calcType) && calcType != "sao_hecta") {
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = "${totalsFormatNumCompact(price)} ${t("price_unit")}",
                                                    color = CN.cardInkMuted,
                                                    fontFamily = CN.fontBody,
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 11.5.sp,
                                                )
                                            }
                                            // Divide chips
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                listOf(1, 2, 3, 4).forEach { n ->
                                                    val active = divideBy == n && !showCustomDivide
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(28.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (active) CN.cardInkFg
                                                                else if (CN.isIos && !CN.isDark) CN.well
                                                                else Color(0x1FFFFFFF),
                                                            )
                                                            .clickable {
                                                                divideBy = n
                                                                showCustomDivide = false
                                                                customDivideInput = ""
                                                            },
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Text(
                                                            text = n.toString(),
                                                            color = if (active) CN.cardInkBg else CN.cardInkFg,
                                                            fontFamily = CN.fontRounded,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 11.5.sp,
                                                        )
                                                    }
                                                }
                                                if (showCustomDivide) {
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(28.dp)
                                                            .clip(CircleShape)
                                                            .background(CN.cardInkFg),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        BasicTextField(
                                                            value = customDivideInput,
                                                            onValueChange = { customDivideInput = it.filter { c -> c.isDigit() } },
                                                            singleLine = true,
                                                            textStyle = TextStyle(
                                                                color = CN.cardInkBg,
                                                                fontFamily = CN.fontRounded,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = 11.5.sp,
                                                                textAlign = TextAlign.Center,
                                                            ),
                                                            cursorBrush = SolidColor(CN.cardInkBg),
                                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                                            keyboardActions = KeyboardActions(onDone = {
                                                                val v = customDivideInput.toIntOrNull()
                                                                if (v != null && v >= 1) divideBy = v
                                                                showCustomDivide = false
                                                                customDivideInput = ""
                                                            }),
                                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                                        )
                                                    }
                                                } else {
                                                    val customActive = divideBy > 4
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(28.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (customActive) CN.cardInkFg
                                                                else if (CN.isIos && !CN.isDark) CN.well
                                                                else Color(0x1FFFFFFF),
                                                            )
                                                            .clickable {
                                                                showCustomDivide = true
                                                                customDivideInput = ""
                                                            },
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Text(
                                                            text = if (customActive) divideBy.toString() else "+",
                                                            color = if (customActive) CN.cardInkBg else CN.cardInkFg,
                                                            fontFamily = CN.fontRounded,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 11.5.sp,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (singleWorkerId != null && singleOwnerId != null && price > 0) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 14.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(CN.surface)
                                            .clickable { showDeductDialog = true }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            IcoCart(modifier = Modifier.size(16.dp), tint = CN.ink)
                                            Text(t("deduct_btn"), color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                        }
                                        when {
                                            advancesTotal > 0 -> Text(
                                                "-${totalsFormatK(advancesTotal)}k",
                                                color = CN.accent,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp,
                                            )
                                            advanceItems.isNotEmpty() -> Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(CN.accentSoft)
                                                    .padding(horizontal = 10.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    "${advanceItems.size} ${t("adv_count_found")}",
                                                    color = CN.accent,
                                                    fontFamily = CN.fontRounded,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 11.sp,
                                                )
                                            }
                                            else -> Text(
                                                t("no_advances"),
                                                color = CN.tertiary,
                                                fontFamily = CN.fontBody,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    CornerNookDatePicker(
        open = showCustomDatePicker,
        value = customDate,
        onChange = { customDate = it },
        onClose = { showCustomDatePicker = false },
    )

    TotalsDeductAdvanceSheet(
        open = showDeductDialog,
        onClose = { showDeductDialog = false },
        advanceItems = advanceItems,
        selectedDeductIds = selectedDeductIds,
        toggleDeductItem = { id ->
            selectedDeductIds = if (selectedDeductIds.contains(id)) selectedDeductIds - id else selectedDeductIds + id
        },
        toggleAllDeduct = {
            selectedDeductIds = if (selectedDeductIds.size == advanceItems.size) emptySet() else advanceItems.map { it.id }.toSet()
        },
        workerIdForShare = singleWorkerId,
        advancesTotal = advancesTotal,
        t = t,
    )
}
