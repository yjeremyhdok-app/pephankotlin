package com.yjorimhdok.pephan.pages.totals

import android.content.SharedPreferences
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.GuestGate
import com.yjorimhdok.pephan.components.JobTypeBadge
import com.yjorimhdok.pephan.components.icons.IcoCart
import com.yjorimhdok.pephan.components.icons.IcoDollar
import com.yjorimhdok.pephan.components.icons.IcoPrint
import com.yjorimhdok.pephan.components.icons.IcoTrophy
import com.yjorimhdok.pephan.components.icons.IconLich
import com.yjorimhdok.pephan.components.icons.IconLichSu
import com.yjorimhdok.pephan.components.WorkerSilhouetteSvg
import com.yjorimhdok.pephan.components.icons.IconTinhTong
import com.yjorimhdok.pephan.components.ui.AnimatedCounter
import com.yjorimhdok.pephan.components.ui.AutoFitText
import com.yjorimhdok.pephan.components.ui.DayTypeFilter
import com.yjorimhdok.pephan.components.ui.DayTypeFilterButton
import com.yjorimhdok.pephan.components.ui.DayTypeFilterCounts
import com.yjorimhdok.pephan.components.ui.DayTypeFilterDialog
import com.yjorimhdok.pephan.components.ui.FilterFunnelIcon
import com.yjorimhdok.pephan.components.ui.LamCongDayFilters
import com.yjorimhdok.pephan.components.ui.matchesLamCongFilter
import com.yjorimhdok.pephan.hooks.AppThemeMode
import com.yjorimhdok.pephan.hooks.DayStatus
import com.yjorimhdok.pephan.hooks.calcDayIncome
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLamCong
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.hooks.useTheme
import com.yjorimhdok.pephan.lib.PrintPreviewController
import com.yjorimhdok.pephan.lib.calcSlotsTotalIncome
import com.yjorimhdok.pephan.lib.computeAdvanceShare
import com.yjorimhdok.pephan.lib.getDayName
import com.yjorimhdok.pephan.lib.getSlotBreakdown
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/**
 * Port 1:1 từ LamCongTotals trong: artifacts/pephan/src/pages/totals.tsx
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LamCongTotals(
    prefs: SharedPreferences,
    onDayDeductChanged: () -> Unit = {},
    onShowToast: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val lamCong = useLamCong()
    val appState = useAppState()
    val localData = useLocalData()
    val t = useT()
    val isDark = useTheme().theme == AppThemeMode.Dark
    val scope = rememberCoroutineScope()

    val attendance = lamCong.attendance
    val adminSalary = lamCong.adminSalary
    val overtimeRate = lamCong.overtimeRate
    val periods = lamCong.periods
    val gardenOwnerId = appState.gardenOwnerId
    val workerId = appState.workerId
    val jobType = appState.jobType
    val gardenOwners = localData.gardenOwners
    val workers = localData.workers

    var selectedPeriodId by remember { mutableStateOf("current") }
    var expandedDate by remember { mutableStateOf<String?>(null) }
    var expandedSlotDate by remember { mutableStateOf<String?>(null) }
    var selectedDayFilters by remember { mutableStateOf<Set<DayTypeFilter>>(emptySet()) }
    var showDayFilterDialog by remember { mutableStateOf(false) }
    var showDeductDialog by remember { mutableStateOf(false) }
    var selectedDeductIds by remember { mutableStateOf(emptySet<String>()) }
    var showPrintDialog by remember { mutableStateOf(false) }
    var printWorkerId by remember { mutableStateOf(workerId) }
    var printOwnerId by remember { mutableStateOf(gardenOwnerId) }
    var showWorkerPicker by remember { mutableStateOf(false) }
    var showOwnerPicker by remember { mutableStateOf(false) }

    var showStatsDialog by remember { mutableStateOf(false) }
    var showRankingDialog by remember { mutableStateOf(false) }
    var rankingDateFilter by remember { mutableStateOf("all") }
    var rankingCustomDate by remember { mutableStateOf(totalsTodayYmd()) }
    var showRankingDatePicker by remember { mutableStateOf(false) }
    var showDayDeductDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var deductedDayKeys by remember { mutableStateOf(emptySet<String>()) }
    var customDayAmounts by remember { mutableStateOf(emptyMap<String, String>()) }
    var customAmountDialogKey by remember { mutableStateOf<String?>(null) }
    var tempCustomAmount by remember { mutableStateOf("") }
    var loadedPairKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(workerId) { printWorkerId = workerId }
    LaunchedEffect(gardenOwnerId) {
        printOwnerId = gardenOwnerId
        selectedDeductIds = emptySet()
    }

    val dayDeductPairKey = "w${workerId ?: 0}_g${gardenOwnerId ?: 0}"
    LaunchedEffect(dayDeductPairKey) {
        val keysKey = "pephan_day_deduct_keys_$dayDeductPairKey"
        val amtsKey = "pephan_day_deduct_amounts_$dayDeductPairKey"
        val keysSet = try {
            val arr = JSONArray(prefs.getString(keysKey, "[]") ?: "[]")
            (0 until arr.length()).mapNotNull { arr.optString(it, "").takeIf { s -> s.isNotEmpty() } }.toSet()
        } catch (_: Throwable) { emptySet() }
        val amtsMap = try {
            val o = JSONObject(prefs.getString(amtsKey, "{}") ?: "{}")
            val m = mutableMapOf<String, String>()
            val ks = o.keys()
            while (ks.hasNext()) {
                val k = ks.next()
                m[k] = o.optString(k, "")
            }
            m
        } catch (_: Throwable) { emptyMap() }
        deductedDayKeys = keysSet
        customDayAmounts = amtsMap
        loadedPairKey = dayDeductPairKey
    }

    LaunchedEffect(deductedDayKeys, dayDeductPairKey) {
        if (loadedPairKey != dayDeductPairKey) return@LaunchedEffect
        val keysKey = "pephan_day_deduct_keys_$dayDeductPairKey"
        val arr = JSONArray()
        deductedDayKeys.forEach { arr.put(it) }
        prefs.edit().putString(keysKey, arr.toString()).apply()
        onDayDeductChanged()
    }

    LaunchedEffect(customDayAmounts, dayDeductPairKey) {
        if (loadedPairKey != dayDeductPairKey) return@LaunchedEffect
        val amtsKey = "pephan_day_deduct_amounts_$dayDeductPairKey"
        val o = JSONObject()
        customDayAmounts.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString(amtsKey, o.toString()).apply()
        onDayDeductChanged()
    }

    val context = LocalContext.current

    fun showValidation(msg: String) {
        onShowToast(msg)
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    fun getWorkerName(id: Int?): String =
        workers.find { it.id == id }?.name ?: if (id != null) "${t("lc_worker_fallback")} #$id" else t("not_selected")

    fun getOwnerName(id: Int?): String =
        gardenOwners.find { it.id == id }?.name ?: if (id != null) "${t("lc_owner_fallback")} #$id" else t("not_selected")

    val advanceItems = remember(printOwnerId, printWorkerId) {
        totalsLoadAdvancesItemsForPair(prefs, printOwnerId, printWorkerId)
    }
    val advancesTotal = advanceItems
        .filter { selectedDeductIds.contains(it.id) }
        .sumOf { computeAdvanceShare(it.toShareLike(), printWorkerId).shareAmt }

    val entries = remember(attendance) {
        attendance.entries
            .sortedByDescending { it.key }
            .map { (date, rec) ->
                TotalsAttendanceEntry(
                    date = date,
                    status = rec.status,
                    overtimeHours = rec.overtimeHours,
                    workerCount = rec.workerCount,
                    customHours = rec.customHours,
                    adminSalarySnapshot = rec.adminSalarySnapshot,
                    overtimeRateSnapshot = rec.overtimeRateSnapshot,
                    jobType = rec.jobType,
                )
            }
    }

    val lamCongEntries = remember(entries) {
        entries.filter { totalsAttendanceBelongsToJob(it.jobType, "lam_cong") }
    }

    val activeEntries = remember(lamCongEntries, periods, selectedPeriodId) {
        if (periods.isEmpty() || selectedPeriodId == "current") {
            val maxEnd = periods.lastOrNull()?.endDate
            if (maxEnd != null) lamCongEntries.filter { it.date > maxEnd } else lamCongEntries
        } else {
            val period = periods.find { it.id == selectedPeriodId }
            if (period == null) lamCongEntries
            else lamCongEntries.filter { it.date >= period.startDate && it.date <= period.endDate }
        }
    }

    val dayFilterCounts = remember(activeEntries) {
        var halfDay = 0
        var belowAdminHours = 0
        var noOvertime = 0
        var hasOvertime = 0
        activeEntries.forEach { e ->
            if (e.status == DayStatus.Worked) {
                if (e.customHours == 4.0) halfDay++
                if (e.customHours != null && e.customHours < 8.0) belowAdminHours++
                if (e.overtimeHours <= 0.0) noOvertime++
                if (e.overtimeHours > 0.0) hasOvertime++
            }
        }
        DayTypeFilterCounts(
            halfDay = halfDay,
            belowAdminHours = belowAdminHours,
            noOvertime = noOvertime,
            hasOvertime = hasOvertime,
        )
    }

    val displayedEntries = remember(activeEntries, selectedDayFilters) {
        if (selectedDayFilters.isEmpty()) activeEntries
        else activeEntries.filter { e ->
            matchesLamCongFilter(
                isWorked = e.status == DayStatus.Worked,
                customHours = e.customHours,
                overtimeHours = e.overtimeHours,
                selected = selectedDayFilters,
            )
        }
    }

    val workedEntries = remember(activeEntries) { activeEntries.filter { it.status == DayStatus.Worked } }
    val actualWorkedDays = remember(workedEntries) {
        workedEntries.sumOf { e ->
            when {
                e.customHours == null -> 1.0
                e.customHours == 4.0 -> 0.5
                else -> e.customHours / 8.0
            }
        }
    }
    val actualWorkedDaysDisplay = remember(actualWorkedDays) { round(actualWorkedDays * 100.0) / 100.0 }
    val hasPartialDays = actualWorkedDaysDisplay != workedEntries.size.toDouble()
    val actualDaysText = remember(actualWorkedDaysDisplay) { totalsFormatNumber(actualWorkedDaysDisplay, 2) }
    val absentCount = remember(activeEntries) { activeEntries.count { it.status == DayStatus.Absent } }
    val totalOtHours = remember(workedEntries) { workedEntries.sumOf { it.overtimeHours } }
    val grossIncome = remember(workedEntries, adminSalary, overtimeRate) {
        workedEntries.sumOf { e ->
            val wc = (e.workerCount ?: 1).coerceAtLeast(1)
            val daySalary = e.adminSalarySnapshot ?: adminSalary.toDouble()
            val dayOtRate = e.overtimeRateSnapshot ?: overtimeRate.toDouble()
            val slotsTotal = calcSlotsTotalIncome(prefs, e.date, wc, daySalary, dayOtRate)
            if (slotsTotal > 0) slotsTotal else calcDayIncome(daySalary, dayOtRate, e.overtimeHours, e.customHours) * wc
        }
    }

    val dayDeductTotal = remember(deductedDayKeys, workedEntries, adminSalary, overtimeRate, customDayAmounts) {
        workedEntries.sumOf { e ->
            if (!deductedDayKeys.contains(e.date)) return@sumOf 0.0
            val wc = (e.workerCount ?: 1).coerceAtLeast(1)
            val daySalary = e.adminSalarySnapshot ?: adminSalary.toDouble()
            val dayOtRate = e.overtimeRateSnapshot ?: overtimeRate.toDouble()
            val slotsTotal = calcSlotsTotalIncome(prefs, e.date, wc, daySalary, dayOtRate)
            val fullIncome = if (slotsTotal > 0) slotsTotal else calcDayIncome(daySalary, dayOtRate, e.overtimeHours, e.customHours) * wc
            val customNum = customDayAmounts[e.date]?.trim()?.toDoubleOrNull()
            val customVnd = if (customNum != null && customNum > 0) min(customNum * 1000.0, fullIncome) else null
            customVnd ?: fullIncome
        }
    }

    val deductedDayItems = remember(deductedDayKeys, workedEntries, adminSalary, overtimeRate, customDayAmounts) {
        workedEntries.filter { deductedDayKeys.contains(it.date) }.map { e ->
            val wc = (e.workerCount ?: 1).coerceAtLeast(1)
            val daySalary = e.adminSalarySnapshot ?: adminSalary.toDouble()
            val dayOtRate = e.overtimeRateSnapshot ?: overtimeRate.toDouble()
            val slotsTotal = calcSlotsTotalIncome(prefs, e.date, wc, daySalary, dayOtRate)
            val fullIncome = if (slotsTotal > 0) slotsTotal else calcDayIncome(daySalary, dayOtRate, e.overtimeHours, e.customHours) * wc
            val customNum = customDayAmounts[e.date]?.trim()?.toDoubleOrNull()
            val customVnd = if (customNum != null && customNum > 0) min(customNum * 1000.0, fullIncome) else null
            TotalsDeductedDayItem(
                key = e.date,
                label = totalsFormatDateDmy(e.date),
                income = customVnd ?: fullIncome,
                originalIncome = fullIncome,
                isNgay = true,
            )
        }
    }

    val netIncome = remember(grossIncome, advancesTotal, dayDeductTotal) {
        var net = grossIncome
        if (advancesTotal > 0) net = max(0.0, net - advancesTotal)
        if (dayDeductTotal > 0) net = max(0.0, net - dayDeductTotal)
        net
    }

    val rankingData = remember(showRankingDialog, rankingDateFilter, rankingCustomDate, workers, gardenOwners, adminSalary, overtimeRate) {
        if (!showRankingDialog) return@remember emptyList<TotalsLamCongRankingItem>()
        val uid = totalsGetUid(prefs)
        val todayStr = totalsTodayYmd()
        val activeDate = when (rankingDateFilter) {
            "today" -> todayStr
            "custom" -> rankingCustomDate
            else -> null
        }
        workers.map { w ->
            var totalDays = 0
            var totalIncome = 0.0
            val salary = prefs.getString("pephan_lc_admin_salary_${uid}_w${w.id}", null)?.toDoubleOrNull() ?: adminSalary.toDouble()
            val otRate = prefs.getString("pephan_lc_overtime_rate_${uid}_w${w.id}", null)?.toDoubleOrNull() ?: overtimeRate.toDouble()
            for (g in gardenOwners) {
                val att = totalsLoadAttendanceMap(prefs, prefs.getString("pephan_lc_attendance_${uid}_w${w.id}_g${g.id}", null))
                for ((date, v) in att) {
                    if (v.optString("status", "") != "worked") continue
                    val entryJt = v.optString("jobType", "").ifEmpty { null }
                    if (!totalsAttendanceBelongsToJob(entryJt, "lam_cong")) continue
                    if (activeDate != null && date != activeDate) continue
                    totalDays++
                    val wc = v.optInt("workerCount", 1).coerceAtLeast(1)
                    val ds = if (v.has("adminSalarySnapshot") && !v.isNull("adminSalarySnapshot")) v.optDouble("adminSalarySnapshot") else salary
                    val dr = if (v.has("overtimeRateSnapshot") && !v.isNull("overtimeRateSnapshot")) v.optDouble("overtimeRateSnapshot") else otRate
                    val otH = v.optDouble("overtimeHours", 0.0)
                    val customH = if (v.has("customHours") && !v.isNull("customHours")) v.optDouble("customHours") else null
                    val st = calcSlotsTotalIncome(prefs, date, wc, ds, dr)
                    totalIncome += if (st > 0) st else calcDayIncome(ds, dr, otH, customH) * wc
                }
            }
            TotalsLamCongRankingItem(workerId = w.id, workerName = w.name, days = totalDays, income = totalIncome)
        }.filter { it.days > 0 }.sortedByDescending { it.income }
    }

    fun handlePrint() {
        if (printWorkerId == null || workers.none { it.id == printWorkerId }) {
            showValidation(t("val_need_worker_lc"))
            return
        }
        if (printOwnerId == null || gardenOwners.none { it.id == printOwnerId }) {
            showValidation(t("val_need_garden_lc"))
            return
        }
        val html = try {
            totalsBuildLamCongPrintHtml(
                wName = getWorkerName(printWorkerId),
                oName = getOwnerName(printOwnerId),
                adminSalary = adminSalary,
                overtimeRate = overtimeRate,
                activeEntries = activeEntries,
                workedEntries = workedEntries,
                absentCount = absentCount,
                totalOtHours = totalOtHours,
                grossIncome = grossIncome,
                advancesTotal = advancesTotal,
                netIncome = netIncome,
                t = t,
            )
        } catch (e: Throwable) {
            showValidation(e.message?.takeIf { it.isNotBlank() } ?: "Không thể tạo bản in")
            return
        }
        showPrintDialog = false
        showWorkerPicker = false
        showOwnerPicker = false
        PrintPreviewController.openPrintPreview(html, "Bảng tính công")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 672.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = t("totals_title"),
                color = CN.ink,
                fontFamily = CN.fontRounded,
                fontWeight = FontWeight.Black,
                fontSize = 28.sp,
                letterSpacing = (-0.5).sp,
            )
            JobTypeBadge(jobType = jobType)
        }

        // Period selector
        if (periods.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val curActive = selectedPeriodId == "current"
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (curActive) CN.ink else CN.surface)
                        .clickable { selectedPeriodId = "current" }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = t("current_period_label"),
                        color = if (curActive) CN.surface else CN.secondary,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                    )
                }
                periods.reversed().forEachIndexed { revIdx, p ->
                    val actualIdx = periods.size - 1 - revIdx
                    val isActive = selectedPeriodId == p.id
                    val startFmt = p.startDate.drop(5).replace("-", "/")
                    val endFmt = p.endDate.drop(5).replace("-", "/")
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isActive) CN.ink else CN.surface)
                            .clickable { selectedPeriodId = p.id }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "${t("period_label")} ${actualIdx + 1}: $startFmt–$endFmt",
                            color = if (isActive) CN.surface else CN.secondary,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        // Inline worker / owner display
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(CN.surface).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TotalsWorkerFabIcon(prefs = prefs, active = workerId != null, workerId = workerId)
                Column(modifier = Modifier.weight(1f)) {
                    Text(t("worker_picker"), color = CN.secondary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(getWorkerName(workerId), color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(CN.surface).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TotalsOwnerFabIcon(prefs = prefs, active = gardenOwnerId != null, ownerId = gardenOwnerId)
                Column(modifier = Modifier.weight(1f)) {
                    Text(t("owner_picker"), color = CN.secondary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(getOwnerName(gardenOwnerId), color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Hero Ink Card — Worked Days
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(CN.ink).padding(24.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(t("worked_days_label"), color = CN.surface.copy(alpha = 0.7f), fontFamily = CN.fontRounded, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontSize = 48.sp, fontWeight = FontWeight.Black, color = CN.surface)) { append("${workedEntries.size} ") }
                            withStyle(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CN.surface.copy(alpha = 0.6f))) { append(t("days_unit")) }
                        },
                        fontFamily = CN.fontRounded,
                        lineHeight = 48.sp,
                    )
                    if (hasPartialDays) {
                        Text(
                            text = "($actualDaysText)",
                            color = CN.surface.copy(alpha = 0.7f),
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                Box(Modifier.size(48.dp).clip(CircleShape).background(CN.accent), contentAlignment = Alignment.Center) {
                    IconLich(modifier = Modifier.size(24.dp), tint = CN.surface)
                }
            }
            Spacer(Modifier.height(16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.clip(CircleShape).background(CN.surface.copy(alpha = 0.14f)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("$absentCount ${t("absent_days")}", color = CN.surface, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Box(Modifier.clip(CircleShape).background(CN.surface.copy(alpha = 0.14f)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("${totalsFormatNumCompact(totalOtHours)}${t("ot_hours_short")}", color = CN.surface, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Total Income Card (GuestGate)
        GuestGate(feature = "Tính thu nhập") {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(CN.surface).padding(20.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t("total_income"), color = CN.secondary, fontFamily = CN.fontRounded, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(Modifier.height(4.dp))
                        AnimatedCounter(
                            value = netIncome,
                            suffix = " đ",
                            style = TextStyle(color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.Black, fontSize = 32.sp),
                        )
                        if (advancesTotal > 0) {
                            Text("(${totalsFormatVnd(grossIncome)} đ)", color = CN.tertiary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                    Box(Modifier.size(44.dp).clip(CircleShape).background(CN.well), contentAlignment = Alignment.Center) {
                        IcoDollar(modifier = Modifier.size(20.dp), tint = CN.ink)
                    }
                }
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 12.dp, vertical = 4.dp)) {
                        Text(
                            text = "${t("salary_label")} ${workedEntries.size} ${t("days_unit")}${if (hasPartialDays) " ($actualDaysText)" else ""} × ${adminSalary}k",
                            color = CN.text,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                    Box(Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 12.dp, vertical = 4.dp)) {
                        Text("${t("overtime_label")} ${totalsFormatNumCompact(totalOtHours)}h × ${overtimeRate}k", color = CN.text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                if (advancesTotal > 0) {
                    Text(
                        text = "${t("deducted_label")} -${totalsFormatVnd(advancesTotal)} đ",
                        color = CN.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                if (deductedDayItems.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(top = 10.dp, bottom = 10.dp), color = CN.hairline)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                        Text(t("deducted_days_header"), color = CN.secondary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text(t("deducted_and"), color = CN.tertiary, fontSize = 11.sp)
                        Text(t("deducted_amount_header"), color = CN.secondary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        deductedDayItems.forEach { item ->
                            val hasCustom = item.income < item.originalIncome
                            val remaining = item.originalIncome - item.income
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                                IconLich(modifier = Modifier.size(12.dp).padding(top = 2.dp), tint = CN.secondary)
                                Text(
                                    text = buildAnnotatedString {
                                        append("${item.label} (${t("badge_lam_ngay")}): ")
                                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("-${totalsFormatVnd(item.income)} đ") }
                                        if (hasCustom) {
                                            withStyle(SpanStyle(color = CN.secondary)) {
                                                append(" · ${t("deducted_remaining")} ${totalsFormatVnd(remaining)} đ ")
                                                withStyle(SpanStyle(color = CN.secondary.copy(alpha = 0.7f))) {
                                                    append("(${t("deducted_original")}: ${totalsFormatVnd(item.originalIncome)} đ)")
                                                }
                                            }
                                        }
                                    },
                                    color = CN.text,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact 2-row action & deduct grid (auto-shrinking text, zero ellipsis)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Row 1: In | Thống kê | Trừ ngày đã lấy tiền
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(modifier = Modifier.weight(0.84f).fillMaxHeight()) {
                    GuestGate(feature = "In phiếu", inline = true) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .background(CN.ink)
                                .clickable { showPrintDialog = true }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        ) {
                            IcoPrint(modifier = Modifier.size(13.dp), tint = CN.surface)
                            AutoFitText(
                                text = t("print_btn"),
                                color = CN.surface,
                                maxFontSize = 11.5.sp,
                                minFontSize = 7.5.sp,
                                maxLines = 2,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(0.96f)
                        .fillMaxHeight()
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .background(CN.surface)
                        .clickable { showStatsDialog = true }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                ) {
                    IconTinhTong(modifier = Modifier.size(13.dp), tint = CN.ink)
                    AutoFitText(
                        text = t("stats_btn"),
                        color = CN.ink,
                        maxFontSize = 11.5.sp,
                        minFontSize = 7.5.sp,
                        maxLines = 2,
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1.42f)
                        .fillMaxHeight()
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(CN.surface)
                        .clickable { showDayDeductDialog = true }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconLich(modifier = Modifier.size(13.dp), tint = CN.ink)
                    AutoFitText(
                        text = t("deduct_day_btn"),
                        color = CN.ink,
                        fontWeight = FontWeight.Bold,
                        maxFontSize = 11.sp,
                        minFontSize = 7.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.weight(1f),
                    )
                    if (deductedDayKeys.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(CN.accentSoft)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${deductedDayKeys.size}",
                                color = CN.accent,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                maxLines = 1,
                            )
                        }
                    }
                    TotalsChevronRightIcon(12.dp, CN.tertiary)
                }
            }

            // Row 2: Hạng | Trừ tiền ứng
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1.80f)
                        .fillMaxHeight()
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .background(CN.surface)
                        .clickable { showRankingDialog = true }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                ) {
                    IcoTrophy(modifier = Modifier.size(13.dp), tint = CN.accent)
                    AutoFitText(
                        text = t("ranking_btn"),
                        color = CN.ink,
                        maxFontSize = 11.5.sp,
                        minFontSize = 7.5.sp,
                        maxLines = 2,
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1.42f)
                        .fillMaxHeight()
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(CN.surface)
                        .clickable { showDeductDialog = true }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IcoCart(modifier = Modifier.size(13.dp), tint = CN.accent)
                    AutoFitText(
                        text = t("deduct_btn"),
                        color = CN.ink,
                        fontWeight = FontWeight.Bold,
                        maxFontSize = 11.sp,
                        minFontSize = 7.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.weight(1f),
                    )
                    when {
                        selectedDeductIds.isNotEmpty() -> Text("-${totalsFormatVnd(advancesTotal)}đ", color = CN.accent, fontWeight = FontWeight.ExtraBold, fontSize = 9.5.sp, maxLines = 1)
                        advanceItems.isNotEmpty() -> Box(Modifier.clip(CircleShape).background(CN.accentSoft).padding(horizontal = 5.dp, vertical = 2.dp)) {
                            Text("${advanceItems.size}", color = CN.accent, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, maxLines = 1)
                        }
                        else -> Text(t("no_advances"), color = CN.tertiary, fontSize = 9.sp, maxLines = 1)
                    }
                    TotalsChevronRightIcon(12.dp, CN.tertiary)
                }
            }
        }

        // Day details list
        if (activeEntries.isNotEmpty()) {
            val absentBg = if (isDark) Color(0x29EF4444) else Color(0xFFFEE2E2)
            val absentFg = if (isDark) Color(0xFFF87171) else Color(0xFFEF4444)
            val halfBg = if (isDark) Color(0x290EA5E9) else Color(0xFFE0F2FE)
            val halfFg = if (isDark) Color(0xFF38BDF8) else Color(0xFF0369A1)
            val otBg = if (isDark) Color(0x29A855F7) else Color(0xFFF3E8FF)
            val otFg = if (isDark) Color(0xFFC084FC) else Color(0xFF9333EA)
            val wcBg = if (isDark) Color(0x29EC4899) else Color(0xFFFDF2F8)
            val wcBorder = if (isDark) Color(0x40EC4899) else Color(0xFFFBCFE8)
            val wcFg = if (isDark) Color(0xFFF472B6) else Color(0xFFDB2777)
            val salFg = if (isDark) Color(0xFF34D399) else Color(0xFF059669)
            val namedFg = if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857)
            val amtFg = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
            val slotChipBg = if (isDark) Color(0x29F59E0B) else Color(0xFFFEF3C7)
            val slotChipBorder = if (isDark) Color(0x40F59E0B) else Color(0xFFFDE68A)
            val slotChipFg = if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = t("day_detail"),
                        color = CN.secondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f),
                    )
                    DayTypeFilterButton(
                        activeCount = selectedDayFilters.size,
                        onClick = { showDayFilterDialog = true },
                        t = t,
                    )
                }
                if (selectedDayFilters.isNotEmpty() && displayedEntries.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(CN.surface)
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterFunnelIcon(size = 24.dp, tint = CN.secondary)
                        Text(
                            text = t("no_data"),
                            color = CN.secondary,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                        )
                    }
                }
                displayedEntries.forEach { entry ->
                    val dateObj = totalsParseIsoDate(entry.date)
                    val isWorked = entry.status == DayStatus.Worked
                    val isExpanded = expandedDate == entry.date
                    val wc = (entry.workerCount ?: 1).coerceAtLeast(1)
                    val daySalary = entry.adminSalarySnapshot ?: adminSalary.toDouble()
                    val dayOtRate = entry.overtimeRateSnapshot ?: overtimeRate.toDouble()
                    val slotsTotal = if (isWorked) calcSlotsTotalIncome(prefs, entry.date, wc, daySalary, dayOtRate) else 0.0
                    val dayIncome = if (isWorked) {
                        if (slotsTotal > 0) slotsTotal else calcDayIncome(daySalary, dayOtRate, entry.overtimeHours, entry.customHours) * wc
                    } else 0.0
                    val rot by animateFloatAsState(if (isExpanded) 180f else 0f, label = "lcExp")

                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(CN.surface),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedDate = if (isExpanded) null else entry.date }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(totalsFormatDateDmy(entry.date), color = CN.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(getDayName(dateObj, t), color = CN.secondary, fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isWorked) CN.ink else absentBg)
                                        .padding(horizontal = if (isWorked) 10.dp else 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = t(if (isWorked) "status_worked_short" else "status_absent_short"),
                                        color = if (isWorked) CN.surface else absentFg,
                                        fontWeight = if (isWorked) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                    )
                                }
                                if (isWorked && entry.customHours != null) {
                                    val isHalf = entry.customHours == 4.0
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (isHalf) halfBg else CN.ink)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = if (isHalf) "½" else "${totalsFormatNumCompact(entry.customHours)}h",
                                            color = if (isHalf) halfFg else CN.surface,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                                if (isWorked && entry.overtimeHours > 0 && slotsTotal <= 0 && entry.customHours == null) {
                                    Box(
                                        modifier = Modifier.clip(CircleShape).background(otBg).padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text("${t("ot_abbr")} ${totalsFormatNumCompact(entry.overtimeHours)}h", color = otFg, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    }
                                }
                                if (isWorked && wc > 1) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(wcBg)
                                            .border(1.dp, wcBorder, CircleShape)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        WorkerSilhouetteSvg(size = 12.dp, color = wcFg)
                                        Text("$wc", color = wcFg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                                if (isWorked) {
                                    Text("${totalsFormatVnd(dayIncome)} đ", color = amtFg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                TotalsChevronDownIcon(16.dp, CN.tertiary, modifier = Modifier.rotate(rot))
                            }
                        }

                        AnimatedVisibility(visible = isExpanded && isWorked) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CN.canvas)
                                    .border(1.dp, CN.hairline)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (wc > 1) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        WorkerSilhouetteSvg(size = 13.dp, color = wcFg)
                                        Text("$wc ${t("n_workers_unit")}", color = wcFg, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    }
                                }
                                when {
                                    slotsTotal > 0 -> {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    buildAnnotatedString {
                                                        append("${t("admin_salary_row")} ")
                                                        withStyle(SpanStyle(color = salFg, fontWeight = FontWeight.Bold)) { append("${totalsFormatNumCompact(daySalary)}k") }
                                                        append(" × $wc")
                                                    },
                                                    color = CN.secondary,
                                                    fontSize = 14.sp,
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(slotChipBg)
                                                        .border(1.dp, slotChipBorder, CircleShape)
                                                        .clickable { expandedSlotDate = if (expandedSlotDate == entry.date) null else entry.date }
                                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                                ) {
                                                    Text(if (expandedSlotDate == entry.date) "▲" else "···", color = slotChipFg, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                                }
                                            }
                                            Text("${totalsFormatVnd(slotsTotal)} đ", color = CN.ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        }
                                        AnimatedVisibility(visible = expandedSlotDate == entry.date) {
                                            val groups = remember(entry.date, wc, daySalary, dayOtRate) {
                                                getSlotBreakdown(prefs, entry.date, wc, daySalary, dayOtRate)
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp)
                                                    .border(width = 0.dp, color = Color.Transparent)
                                                    .padding(start = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                groups.forEach { g ->
                                                    val standard = g.hours == 8.0 && g.overtimeHours == 0.0
                                                    val namedSingle = g.count == 1 && g.names.firstOrNull()?.isNotEmpty() == true
                                                    val workerLabel = when {
                                                        namedSingle -> g.names.first()
                                                        standard -> "${g.count} ${t("n_workers_other")}"
                                                        else -> "${g.count} ${t("n_workers_unit")}"
                                                    }
                                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = buildAnnotatedString {
                                                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = if (namedSingle) namedFg else if (standard) CN.secondary else wcFg)) {
                                                                    append("$workerLabel ")
                                                                }
                                                                if (g.hours != 8.0) {
                                                                    append("× ${totalsFormatNumCompact(g.hours)}h × ")
                                                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = salFg)) { append("${totalsFormatNumber(daySalary / 8.0, 4)}k") }
                                                                } else {
                                                                    append("× ")
                                                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = salFg)) { append("${totalsFormatNumCompact(daySalary)}k") }
                                                                }
                                                                if (g.overtimeHours > 0) {
                                                                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = otFg)) {
                                                                        append(" + ${totalsFormatNumCompact(g.overtimeHours)}h ${t("overtime_btn")} × ${totalsFormatNumCompact(dayOtRate)}k")
                                                                    }
                                                                }
                                                            },
                                                            color = CN.secondary,
                                                            fontSize = 12.sp,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                        Text("${totalsFormatVnd(g.total)} đ", color = CN.ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    entry.customHours != null -> {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                buildAnnotatedString {
                                                    append("${t("admin_salary_row")} ")
                                                    withStyle(SpanStyle(color = salFg, fontWeight = FontWeight.Bold)) { append("${totalsFormatNumCompact(daySalary)}k") }
                                                    if (wc > 1) append(" × $wc")
                                                },
                                                color = CN.secondary,
                                                fontSize = 14.sp,
                                            )
                                            Text("${totalsFormatVnd(daySalary * 1000.0 * wc)} đ", color = CN.secondary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                IconLichSu(modifier = Modifier.size(14.dp), tint = CN.secondary)
                                                val hLabel = if (entry.customHours == 4.0) "½ ${t("days_unit")} (4h)" else "${totalsFormatNumCompact(entry.customHours)}h"
                                                Text("$hLabel × ${totalsFormatNumber(daySalary / 8.0, 4)}k${if (wc > 1) " × $wc" else ""}", color = CN.secondary, fontSize = 14.sp)
                                            }
                                            Text("${totalsFormatVnd(dayIncome)} đ", color = CN.ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        }
                                    }
                                    else -> {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                buildAnnotatedString {
                                                    append("${t("admin_salary_row")} ")
                                                    withStyle(SpanStyle(color = salFg, fontWeight = FontWeight.Bold)) { append("${totalsFormatNumCompact(daySalary)}k") }
                                                    if (wc > 1) append(" × $wc")
                                                },
                                                color = CN.secondary,
                                                fontSize = 14.sp,
                                            )
                                            Text("${totalsFormatVnd(daySalary * 1000.0 * wc)} đ", color = CN.ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        }
                                        if (entry.overtimeHours > 0) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    IconLichSu(modifier = Modifier.size(14.dp), tint = otFg)
                                                    Text(
                                                        buildAnnotatedString {
                                                            append("${t("overtime_btn")} ${totalsFormatNumCompact(entry.overtimeHours)}h × ")
                                                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${totalsFormatNumCompact(dayOtRate)}k") }
                                                            if (wc > 1) append(" × $wc")
                                                        },
                                                        color = otFg,
                                                        fontSize = 14.sp,
                                                    )
                                                }
                                                Text("${totalsFormatVnd(dayOtRate * entry.overtimeHours * 1000.0 * wc)} đ", color = otFg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            }
                                        } else {
                                            Text(t("no_ot_row"), color = CN.tertiary, fontSize = 14.sp, fontStyle = FontStyle.Italic)
                                        }
                                    }
                                }
                                HorizontalDivider(color = CN.hairline)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(t("day_total"), color = CN.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("${totalsFormatVnd(dayIncome)} đ", color = amtFg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    TotalsDeductAdvanceSheet(
        open = showDeductDialog,
        onClose = { showDeductDialog = false },
        advanceItems = advanceItems,
        selectedDeductIds = selectedDeductIds,
        toggleDeductItem = { id -> selectedDeductIds = if (selectedDeductIds.contains(id)) selectedDeductIds - id else selectedDeductIds + id },
        toggleAllDeduct = { selectedDeductIds = if (selectedDeductIds.size == advanceItems.size) emptySet() else advanceItems.map { it.id }.toSet() },
        workerIdForShare = printWorkerId,
        advancesTotal = advancesTotal,
        t = t,
    )

    if (showStatsDialog) {
        TotalsStatsDialog(
            prefs = prefs,
            onClose = { showStatsDialog = false },
            workers = workers,
            gardenOwners = gardenOwners,
            price = 0.0,
            t = t,
            jobType = "lam_cong",
            initialWorkerId = workerId,
            initialGardenOwnerId = gardenOwnerId,
        )
    }

    TotalsLcRankingSheet(
        prefs = prefs,
        open = showRankingDialog,
        onClose = { showRankingDialog = false },
        dateFilter = rankingDateFilter,
        onDateFilterChange = { rankingDateFilter = it },
        customDate = rankingCustomDate,
        onCustomDateChange = { rankingCustomDate = it },
        showDatePicker = showRankingDatePicker,
        onShowDatePickerChange = { showRankingDatePicker = it },
        rankingData = rankingData,
        t = t,
    )

    TotalsLcDayDeductSheet(
        prefs = prefs,
        open = showDayDeductDialog,
        onClose = { showDayDeductDialog = false },
        workedEntries = workedEntries,
        adminSalary = adminSalary,
        overtimeRate = overtimeRate,
        deductedDayKeys = deductedDayKeys,
        customDayAmounts = customDayAmounts,
        dayDeductTotal = dayDeductTotal,
        onToggleAll = {
            if (deductedDayKeys.size == workedEntries.size) {
                deductedDayKeys = emptySet()
                customDayAmounts = emptyMap()
            } else {
                deductedDayKeys = workedEntries.map { it.date }.toSet()
            }
        },
        onToggleDay = { key ->
            deductedDayKeys = if (deductedDayKeys.contains(key)) deductedDayKeys - key else deductedDayKeys + key
        },
        onOpenCustomAmount = { key, currentK ->
            customAmountDialogKey = key
            tempCustomAmount = currentK
        },
        t = t,
    )

    TotalsLcCustomAmountDialog(
        prefs = prefs,
        dialogKey = customAmountDialogKey,
        tempAmount = tempCustomAmount,
        onTempAmountChange = { tempCustomAmount = it },
        workedEntries = workedEntries,
        adminSalary = adminSalary,
        overtimeRate = overtimeRate,
        onDismiss = { customAmountDialogKey = null },
        onClear = { key ->
            customDayAmounts = customDayAmounts - key
            customAmountDialogKey = null
        },
        onSave = { key, validVal ->
            customDayAmounts = if (validVal == null) customDayAmounts - key else customDayAmounts + (key to totalsFormatNumCompact(validVal))
            customAmountDialogKey = null
        },
        t = t,
    )

    TotalsLcHistorySheet(
        open = showHistoryDialog,
        onClose = { showHistoryDialog = false },
        items = deductedDayItems,
        dayDeductTotal = dayDeductTotal,
        t = t,
    )

    TotalsLcPrintSheet(
        prefs = prefs,
        open = showPrintDialog,
        onClose = {
            showPrintDialog = false
            showWorkerPicker = false
            showOwnerPicker = false
        },
        workers = workers,
        gardenOwners = gardenOwners,
        printWorkerId = printWorkerId,
        printOwnerId = printOwnerId,
        showWorkerPicker = showWorkerPicker,
        showOwnerPicker = showOwnerPicker,
        onToggleWorkerPicker = {
            showWorkerPicker = !showWorkerPicker
            showOwnerPicker = false
        },
        onToggleOwnerPicker = {
            showOwnerPicker = !showOwnerPicker
            showWorkerPicker = false
        },
        onSelectWorker = {
            printWorkerId = it
            showWorkerPicker = false
        },
        onSelectOwner = {
            printOwnerId = it
            showOwnerPicker = false
        },
        getWorkerName = ::getWorkerName,
        getOwnerName = ::getOwnerName,
        workedDaysCount = workedEntries.size,
        totalOtHours = totalOtHours,
        adminSalary = adminSalary,
        overtimeRate = overtimeRate,
        advancesTotal = advancesTotal,
        netIncome = netIncome,
        onPrint = ::handlePrint,
        t = t,
    )

    if (showDayFilterDialog) {
        DayTypeFilterDialog(
            selected = selectedDayFilters,
            counts = dayFilterCounts,
            onToggle = { filter ->
                selectedDayFilters = if (filter in selectedDayFilters) {
                    selectedDayFilters - filter
                } else {
                    selectedDayFilters + filter
                }
            },
            onClear = { selectedDayFilters = emptySet() },
            onDismiss = { showDayFilterDialog = false },
            t = t,
            availableOptions = LamCongDayFilters,
        )
    }
}
