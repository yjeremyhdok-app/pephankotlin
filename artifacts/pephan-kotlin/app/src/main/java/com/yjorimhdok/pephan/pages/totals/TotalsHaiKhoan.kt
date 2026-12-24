package com.yjorimhdok.pephan.pages.totals

import android.content.SharedPreferences
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.CameraQrScannerPreview
import com.yjorimhdok.pephan.components.JobTypeBadge
import com.yjorimhdok.pephan.components.ReconcileQrCodeModal
import com.yjorimhdok.pephan.components.ReconcileQrScannerModal
import com.yjorimhdok.pephan.components.generateQrBitmap
import com.yjorimhdok.pephan.components.rememberQrImagePicker
import com.yjorimhdok.pephan.components.ui.AutoFitText
import com.yjorimhdok.pephan.components.icons.IcoCalculator
import com.yjorimhdok.pephan.components.icons.IcoCart
import com.yjorimhdok.pephan.components.icons.IcoDollar
import com.yjorimhdok.pephan.components.icons.IcoPrint
import com.yjorimhdok.pephan.components.icons.IcoScale
import com.yjorimhdok.pephan.components.icons.IcoTrophy
import com.yjorimhdok.pephan.components.icons.IconKhoan
import com.yjorimhdok.pephan.components.icons.IconLich
import com.yjorimhdok.pephan.components.icons.IconTinhTong
import com.yjorimhdok.pephan.components.ui.CornerNookDatePicker
import com.yjorimhdok.pephan.hooks.AppThemeMode
import com.yjorimhdok.pephan.hooks.DayStatus
import com.yjorimhdok.pephan.hooks.calcDayIncome
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLamCong
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.hooks.useTheme
import com.yjorimhdok.pephan.i18n.AppTranslations
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.LocalRecord
import com.yjorimhdok.pephan.lib.PrintPreviewController
import com.yjorimhdok.pephan.lib.SecondaryJobData
import com.yjorimhdok.pephan.lib.SpeechRateScope
import com.yjorimhdok.pephan.lib.SpeechReader
import com.yjorimhdok.pephan.lib.SpeechSequenceItem
import com.yjorimhdok.pephan.lib.calcSecondaryTotal
import com.yjorimhdok.pephan.lib.calcSlotsTotalIncome
import com.yjorimhdok.pephan.lib.computeAdvanceShare
import com.yjorimhdok.pephan.lib.dayDeductKeys
import com.yjorimhdok.pephan.lib.formatNumberForSpeech
import com.yjorimhdok.pephan.lib.getDayName
import com.yjorimhdok.pephan.lib.getRecordCoopCount
import com.yjorimhdok.pephan.lib.getRecordPrice
import com.yjorimhdok.pephan.lib.getRecordColBags
import com.yjorimhdok.pephan.lib.getRecordTotalBags
import com.yjorimhdok.pephan.lib.normalizeBagValue
import com.yjorimhdok.pephan.lib.getSecondaryJob
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * Port 1:1 từ HaiKhoanTotals trong: artifacts/pephan/src/pages/totals.tsx (lines 3006–6810).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HaiKhoanTotals(
    prefs: SharedPreferences,
    onDayDeductChanged: () -> Unit = {},
    onShowToast: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appState = useAppState()
    val localData = useLocalData()
    val lamCong = useLamCong()
    val t = useT()
    val isDark = useTheme().theme == AppThemeMode.Dark
    val scope = rememberCoroutineScope()

    val workerId = appState.workerId
    val gardenOwnerId = appState.gardenOwnerId
    val selectedPrice = appState.selectedPrice
    val jobType = appState.jobType
    val gardenOwners = localData.gardenOwners
    val workers = localData.workers
    val allDbRecords = localData.allRecords
    val attendance = lamCong.attendance
    val adminSalary = lamCong.adminSalary
    val overtimeRate = lamCong.overtimeRate
    val periods = lamCong.periods

    val isCustomJob = jobType != null && jobType != "hai_ca_phe" && jobType != "hai_tieu" && jobType != "lam_cong"
    val calcType = if (isCustomJob && jobType != null) totalsGetCalcTypeForJob(prefs, jobType) else null

    var expandedId by remember { mutableStateOf<String?>(null) }
    var showTotalIncome by remember { mutableStateOf(false) }
    var divideBy by remember { mutableStateOf<Int?>(null) }
    var showCustomDivide by remember { mutableStateOf(false) }
    var customDivideInput by remember { mutableStateOf("") }
    var showDeductDialog by remember { mutableStateOf(false) }
    var selectedDeductIds by remember { mutableStateOf(emptySet<String>()) }
    var showDayDeductDialog by remember { mutableStateOf(false) }
    var deductedDayKeys by remember { mutableStateOf(emptySet<String>()) }
    var deductedSecondaryKeys by remember { mutableStateOf(emptySet<String>()) }
    var deductedOvertimeKeys by remember { mutableStateOf(emptySet<String>()) }
    var customDayAmounts by remember { mutableStateOf(emptyMap<String, String>()) }
    var customAmountDialogKey by remember { mutableStateOf<String?>(null) }
    var tempCustomAmount by remember { mutableStateOf("") }
    var showPrintDialog by remember { mutableStateOf(false) }
    var printWorkerId by remember { mutableStateOf(workerId) }
    var printOwnerId by remember { mutableStateOf(gardenOwnerId) }
    var showWorkerPicker by remember { mutableStateOf(false) }
    var showOwnerPicker by remember { mutableStateOf(false) }

    var showStatsDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showRankingDialog by remember { mutableStateOf(false) }
    var rankingJobFilter by remember { mutableStateOf("hai_ca_phe") }
    var rankingOwnerId by remember { mutableStateOf<Int?>(null) }
    var rankingDateFilter by remember { mutableStateOf("today") }
    var rankingCustomDate by remember { mutableStateOf(totalsTodayYmd()) }
    var showRankingDatePicker by remember { mutableStateOf(false) }

    var showReconcileDialog by remember { mutableStateOf(false) }
    var reconcileOwnerId by remember { mutableStateOf<Int?>(null) }
    var reconcileWorkerId by remember { mutableStateOf<Int?>(null) }
    var reconcileMode by remember { mutableStateOf("kg") }
    var showReconcileOwnerPicker by remember { mutableStateOf(false) }
    var showReconcileWorkerPicker by remember { mutableStateOf(false) }
    var showAudioSettings by remember { mutableStateOf(false) }
    var showReconcileQrScan by remember { mutableStateOf(false) }
    var showReconcileQrCode by remember { mutableStateOf(false) }
    var speechRate by remember { mutableStateOf(SpeechReader.loadSpeechRate(prefs, SpeechRateScope.Reconcile)) }
    var voiceGender by remember { mutableStateOf(SpeechReader.loadVoiceGender(prefs)) }
    LaunchedEffect(Unit) {
        SpeechReader.voiceChanged.collect { gender ->
            voiceGender = gender
        }
    }
    var readingRecordId by remember { mutableStateOf<Int?>(null) }
    var isReadingAll by remember { mutableStateOf(false) }
    var activeSpeechToken by remember { mutableStateOf<String?>(null) }
    var stopSeqFn by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun showValidation(msg: String) {
        onShowToast(msg)
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    fun stopReconcileReading() {
        val fn = stopSeqFn
        if (fn != null) {
            fn()
            stopSeqFn = null
        } else {
            SpeechReader.stopSpeaking()
        }
        readingRecordId = null
        isReadingAll = false
        activeSpeechToken = null
    }

    LaunchedEffect(Unit) {
        SpeechReader.settingsChanged.collectLatest { ev ->
            if (ev.scope == SpeechRateScope.Reconcile) {
                speechRate = ev.rate
            }
        }
    }

    LaunchedEffect(showReconcileDialog) {
        if (!showReconcileDialog) {
            stopReconcileReading()
            showAudioSettings = false
            showReconcileQrScan = false
            showReconcileQrCode = false
        }
    }

    LaunchedEffect(reconcileMode) {
        stopReconcileReading()
    }

    DisposableEffect(Unit) {
        onDispose { stopReconcileReading() }
    }

    val handleChangeSpeechRate: (Double) -> Unit = { next ->
        speechRate = SpeechReader.saveSpeechRate(prefs, next, SpeechRateScope.Reconcile)
    }

    val handleChangeVoiceGender: (com.yjorimhdok.pephan.lib.SpeechVoiceGender) -> Unit = { next ->
        voiceGender = SpeechReader.saveVoiceGender(prefs, next)
    }

    val handleTestSpeechRate: () -> Unit = {
        stopReconcileReading()
        val phrase = AppTranslations.vi["audio_test_phrase"] ?: "Kiểm tra tốc độ đọc số cân ký"
        SpeechReader.speakSingle(context, prefs, phrase, speechRate, voiceGender)
    }

    fun formatDateForSpeech(ymd: String): String {
        val parts = ymd.take(10).split("-")
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null) {
                return "Ngày $d tháng $m năm $y"
            }
        }
        return "Ngày $ymd"
    }

    fun buildReconcileDaySpeechItems(r: LocalRecord, mode: String): List<SpeechSequenceItem> {
        val viSpeech = AppTranslations.vi
        val colWord = viSpeech["read_col_word"] ?: "Cột"
        val totalWord = viSpeech["read_total_word"] ?: "Tổng"
        val equalsWord = viSpeech["read_equals_word"] ?: "bằng"
        val baoUnit = viSpeech["bao_unit"] ?: "bao"

        val items = mutableListOf<SpeechSequenceItem>()
        val recBags = getRecordTotalBags(r)
        val dayKg = r.totalKg

        // Always read the full date first
        items.add(SpeechSequenceItem(formatDateForSpeech(r.date), "${r.id}-date", 280L))

        if (mode == "kg") {
            val colSums = r.columns.map { col -> col.sum() }
            if (colSums.size > 1) {
                colSums.forEachIndexed { i, s ->
                    items.add(SpeechSequenceItem("$colWord ${i + 1}: ${formatNumberForSpeech(s)} kg", "${r.id}-kg-c$i", 220L))
                }
            }
            items.add(SpeechSequenceItem("$totalWord ${formatNumberForSpeech(dayKg)} kg", "${r.id}-kg-total", 220L))
            if (recBags > 0.0) {
                items.add(SpeechSequenceItem("${formatNumberForSpeech(recBags)} $baoUnit", "${r.id}-bags", 160L))
            }
        } else {
            r.columns.forEachIndexed { colIdx, col ->
                val cells = col.filter { it != 0.0 }
                if (cells.isEmpty()) return@forEachIndexed
                val colSum = cells.sum()
                val colBag = normalizeBagValue(getRecordColBags(r).getOrNull(colIdx))
                items.add(SpeechSequenceItem("$colWord ${colIdx + 1}", "${r.id}-c$colIdx-lbl", 180L))
                cells.forEachIndexed { vi, v ->
                    items.add(SpeechSequenceItem(formatNumberForSpeech(v), "${r.id}-c$colIdx-v$vi", 160L))
                }
                items.add(SpeechSequenceItem("$equalsWord ${formatNumberForSpeech(colSum)}", "${r.id}-c$colIdx-sum", 240L))
                if (colBag > 0.0) {
                    items.add(SpeechSequenceItem("${formatNumberForSpeech(colBag)} $baoUnit", "${r.id}-c$colIdx-bag", 180L))
                }
            }
            items.add(SpeechSequenceItem("$totalWord ${formatNumberForSpeech(dayKg)} kg", "${r.id}-day-total", 220L))
            if (recBags > 0.0) {
                items.add(SpeechSequenceItem("${formatNumberForSpeech(recBags)} $baoUnit", "${r.id}-bags", 160L))
            }
        }
        return items
    }

    val handleToggleReadDay: (LocalRecord, String) -> Unit = { r, mode ->
        if (!isReadingAll && readingRecordId == r.id) {
            stopReconcileReading()
        } else {
            stopReconcileReading()
            val items = buildReconcileDaySpeechItems(r, mode)
            readingRecordId = r.id
            isReadingAll = false
            stopSeqFn = SpeechReader.speakSequence(
                context = context,
                prefs = prefs,
                items = items,
                rate = speechRate,
                gender = voiceGender,
                onItem = { key, _ -> activeSpeechToken = key },
                onDone = {
                    stopSeqFn = null
                    readingRecordId = null
                    isReadingAll = false
                    activeSpeechToken = null
                },
            )
        }
    }

    val handleToggleReadAll: (List<LocalRecord>, String) -> Unit = { list, mode ->
        if (isReadingAll) {
            stopReconcileReading()
        } else if (list.isNotEmpty()) {
            stopReconcileReading()
            val viSpeech = AppTranslations.vi
            val grandTotalWord = "Tổng cộng"
            val baoUnit = viSpeech["bao_unit"] ?: "bao"

            val items = mutableListOf<SpeechSequenceItem>()
            list.forEach { r ->
                items.addAll(buildReconcileDaySpeechItems(r, mode))
            }
            val allKg = list.sumOf { it.totalKg }
            val allBags = list.sumOf { getRecordTotalBags(it) }
            items.add(SpeechSequenceItem("$grandTotalWord ${formatNumberForSpeech(allKg)} kg", "grand-total", 260L))
            if (allBags > 0.0) {
                items.add(SpeechSequenceItem("${formatNumberForSpeech(allBags)} $baoUnit", "grand-total-bags", 160L))
            }

            isReadingAll = true
            readingRecordId = list.first().id
            stopSeqFn = SpeechReader.speakSequence(
                context = context,
                prefs = prefs,
                items = items,
                rate = speechRate,
                gender = voiceGender,
                onItem = { key, _ ->
                    activeSpeechToken = key
                    readingRecordId = if (key == null || key.startsWith("grand-total")) {
                        null
                    } else {
                        key.substringBefore("-").toIntOrNull()
                    }
                },
                onDone = {
                    stopSeqFn = null
                    readingRecordId = null
                    isReadingAll = false
                    activeSpeechToken = null
                },
            )
        }
    }

    // Sync print pair & day-deduct persistence
    var loadedDayDeductKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(workerId) {
        printWorkerId = workerId
    }
    LaunchedEffect(gardenOwnerId, workerId, jobType) {
        printOwnerId = gardenOwnerId
        selectedDeductIds = emptySet()
        val key = if (gardenOwnerId != null && workerId != null) {
            dayDeductKeys.forJob(jobType ?: "hai_ca_phe", gardenOwnerId, workerId)
        } else null
        if (key == null) {
            deductedDayKeys = emptySet()
            deductedSecondaryKeys = emptySet()
            deductedOvertimeKeys = emptySet()
            customDayAmounts = emptyMap()
            loadedDayDeductKey = null
            return@LaunchedEffect
        }
        try {
            val saved = prefs.getString(key, null)
            if (!saved.isNullOrEmpty()) {
                val obj = JSONObject(saved)
                val dk = obj.optJSONArray("dayKeys")?.let { a -> List(a.length()) { a.optString(it) }.toSet() } ?: emptySet()
                val sk = obj.optJSONArray("secKeys")?.let { a -> List(a.length()) { a.optString(it) }.toSet() } ?: emptySet()
                val ok = obj.optJSONArray("otKeys")?.let { a -> List(a.length()) { a.optString(it) }.toSet() } ?: emptySet()
                val ca = obj.optJSONObject("customAmounts")?.let { o ->
                    buildMap {
                        val ks = o.keys()
                        while (ks.hasNext()) {
                            val k = ks.next()
                            put(k, o.optString(k, ""))
                        }
                    }
                } ?: emptyMap()
                deductedDayKeys = dk
                deductedSecondaryKeys = sk
                deductedOvertimeKeys = ok
                customDayAmounts = ca
            } else {
                deductedDayKeys = emptySet()
                deductedSecondaryKeys = emptySet()
                deductedOvertimeKeys = emptySet()
                customDayAmounts = emptyMap()
            }
        } catch (_: Throwable) {
            deductedDayKeys = emptySet()
            deductedSecondaryKeys = emptySet()
            deductedOvertimeKeys = emptySet()
            customDayAmounts = emptyMap()
        }
        loadedDayDeductKey = key
    }

    LaunchedEffect(gardenOwnerId, workerId, jobType, deductedDayKeys, deductedSecondaryKeys, deductedOvertimeKeys, customDayAmounts) {
        if (gardenOwnerId == null || workerId == null) return@LaunchedEffect
        val key = dayDeductKeys.forJob(jobType ?: "hai_ca_phe", gardenOwnerId, workerId)
        if (loadedDayDeductKey != key) return@LaunchedEffect
        try {
            val obj = JSONObject().apply {
                put("dayKeys", JSONArray(deductedDayKeys.toList()))
                put("secKeys", JSONArray(deductedSecondaryKeys.toList()))
                put("otKeys", JSONArray(deductedOvertimeKeys.toList()))
                put("customAmounts", JSONObject(customDayAmounts))
            }
            prefs.edit().putString(key, obj.toString()).apply()
            onDayDeductChanged()
        } catch (_: Throwable) {}
    }

    var selectedPeriodId by remember { mutableStateOf("current") }
    LaunchedEffect(workerId, gardenOwnerId, jobType) {
        selectedPeriodId = "current"
    }

    // Filter records for active worker/garden/jobType/calcType
    val rawRecords = remember(allDbRecords, workerId, gardenOwnerId, jobType, isCustomJob, calcType) {
        if (workerId == null || gardenOwnerId == null) emptyList()
        else {
            val targetJt = jobType ?: "hai_ca_phe"
            allDbRecords.filter { r ->
                r.workerId == workerId &&
                    r.gardenOwnerId == gardenOwnerId &&
                    (r.jobType.orEmpty().ifEmpty { "hai_ca_phe" }) == targetJt &&
                    (!isCustomJob || r.calcType == calcType)
            }
        }
    }

    val allPeriodRecords = remember(rawRecords, workerId, gardenOwnerId, jobType, calcType, prefs) {
        totalsSynthesizeHoRecords(prefs, rawRecords, workerId, gardenOwnerId, jobType, calcType)
    }

    val records = remember(allPeriodRecords, periods, selectedPeriodId) {
        if (periods.isEmpty()) allPeriodRecords
        else {
            val period = if (selectedPeriodId == "current") null else periods.find { it.id == selectedPeriodId }
            val lastEnd = periods.lastOrNull()?.endDate
            allPeriodRecords.filter { r ->
                if (period != null) r.date >= period.startDate && r.date <= period.endDate
                else lastEnd == null || r.date > lastEnd
            }
        }
    }

    val getWorkerName: (Int?) -> String = { id ->
        workers.find { it.id == id }?.name ?: if (id != null) "${t("worker_label")} #$id" else t("not_selected")
    }
    val getOwnerName: (Int?) -> String = { id ->
        gardenOwners.find { it.id == id }?.name ?: if (id != null) "${t("garden_label")} #$id" else t("not_selected")
    }

    val advanceItems = remember(printOwnerId, printWorkerId, prefs) {
        totalsLoadAdvancesItemsForPair(prefs, printOwnerId, printWorkerId)
    }
    val advancesTotal = advanceItems
        .filter { selectedDeductIds.contains(it.id) }
        .sumOf { computeAdvanceShare(it.toShareLike(), printWorkerId).shareAmt }

    val price = selectedPrice ?: 0.0
    val grandTotal = records.sumOf { it.totalKg }
    val grandTotalBags = if (!totalsIsHoLike(calcType) && calcType != "sao_hecta") {
        records.sumOf { getRecordTotalBags(it) }
    } else 0.0

    val grossKhoanIncome = remember(records, calcType, price, prefs) {
        records.sumOf { totalsGetRecordDayIncome(prefs, it, calcType, price) }
    }

    val khoanBreakdownStats = remember(records, calcType, price, prefs) {
        if (calcType == null) null
        else if (totalsIsHoLike(calcType)) {
            var totalHoles = 0.0
            var totalGross = 0.0
            var maxWorkers = 0
            val priceMap = mutableMapOf<Double, Pair<Int, Double>>()
            for (r in records) {
                val ex = totalsLoadKhoanExtra(prefs, r.jobType ?: "", r.workerId, r.gardenOwnerId, r.date, calcType)
                val hc = ex.holeCount ?: r.totalKg
                val pph = ex.pricePerHole ?: 0.0
                val wc = ex.workerIds?.size?.takeIf { it > 0 } ?: ex.workerCount ?: 1
                totalHoles += hc
                totalGross += hc * pph * 1000.0
                if (wc > maxWorkers) maxWorkers = wc
                if (pph > 0.0) {
                    val prev = priceMap[pph] ?: (0 to 0.0)
                    priceMap[pph] = (prev.first + 1) to (prev.second + hc)
                }
            }
            val breakdown = priceMap.entries
                .sortedBy { it.key }
                .map { (p, v) -> TotalsHoPriceBreakdown(p, v.first, v.second) }
            TotalsKhoanBreakdownStats.Ho(totalHoles, breakdown, totalGross, maxWorkers.coerceAtLeast(1))
        } else if (calcType == "sao_hecta") {
            var totalGross = 0.0
            var maxWorkers = 0
            for (r in records) {
                val ex = totalsLoadKhoanExtra(prefs, r.jobType ?: "", r.workerId, r.gardenOwnerId, r.date, calcType)
                val p = if ((ex.pricePerArea ?: 0.0) > 0.0) ex.pricePerArea!! else price
                val wc = ex.workerCount ?: 1
                totalGross += if (p > 0.0) p * 1000.0 else 0.0
                if (wc > maxWorkers) maxWorkers = wc
            }
            TotalsKhoanBreakdownStats.SaoHecta(totalGross, maxWorkers.coerceAtLeast(1))
        } else null
    }

    val kgPriceBreakdown = remember(records, calcType, price) {
        if (totalsIsHoLike(calcType) || calcType == "sao_hecta") emptyList()
        else {
            val map = mutableMapOf<Double, TotalsKgPriceBreakdown>()
            for (r in records) {
                val p = getRecordPrice(r, price)
                if (p <= 0.0) continue
                val kg = r.totalKg
                val coopCount = getRecordCoopCount(r)
                val recIncome = ((kg * p * 1000.0) / coopCount).roundToLong().toDouble()
                val prev = map[p]
                map[p] = if (prev == null) {
                    TotalsKgPriceBreakdown(p, 1, kg, recIncome, coopCount > 1)
                } else {
                    prev.copy(days = prev.days + 1, kg = prev.kg + kg, income = prev.income + recIncome, hasCoop = prev.hasCoop || coopCount > 1)
                }
            }
            map.values.sortedBy { it.price }
        }
    }

    val kgPriceDisplay = remember(kgPriceBreakdown, price) {
        when {
            kgPriceBreakdown.size == 1 -> totalsFormatNumCompact(kgPriceBreakdown[0].price)
            kgPriceBreakdown.size > 1 -> "${totalsFormatNumCompact(kgPriceBreakdown.first().price)}–${totalsFormatNumCompact(kgPriceBreakdown.last().price)}"
            else -> totalsFormatNumCompact(price)
        }
    }

    val secJobByDate = remember(records, workerId, gardenOwnerId, prefs) {
        val map = LinkedHashMap<String, SecondaryJobData>()
        if (workerId != null && gardenOwnerId != null) {
            for (r in records) {
                val jt = r.jobType
                if (!jt.isNullOrEmpty()) {
                    val sec = getSecondaryJob(prefs, workerId, gardenOwnerId, r.date, jt)
                    if (sec != null) map[r.date] = sec
                }
            }
        }
        map
    }
    val secTotalIncome = remember(secJobByDate) {
        secJobByDate.values.sumOf { sec ->
            if (sec.price != null) calcSecondaryTotal(sec.columns) * sec.price * 1000.0 else 0.0
        }
    }
    val secTotalKg = remember(secJobByDate) {
        secJobByDate.values.sumOf { sec ->
            if (sec.price != null) calcSecondaryTotal(sec.columns) else 0.0
        }
    }
    val secAvgPrice = remember(secJobByDate, secTotalKg) {
        if (secTotalKg == 0.0) null
        else {
            val prices = secJobByDate.values.mapNotNull { it.price }.toSet()
            if (prices.size == 1) prices.first() else null
        }
    }

    val rankingData = remember(showRankingDialog, rankingJobFilter, rankingOwnerId, rankingDateFilter, rankingCustomDate, allDbRecords, workers, jobType, calcType, prefs) {
        if (!showRankingDialog) emptyList()
        else {
            val uid = totalsGetUid(prefs)
            val todayStr = totalsTodayYmd()
            val activeDate = when (rankingDateFilter) {
                "today" -> todayStr
                "custom" -> rankingCustomDate
                else -> null
            }
            if (rankingJobFilter == "lam_cong") {
                workers.mapNotNull { w ->
                    val wid = w.id.toString()
                    val att = totalsLoadAttendanceMap(prefs, prefs.getString("pephan_lc_attendance_${uid}_$wid", null))
                    val salary = prefs.getString("pephan_lc_salary_${uid}_$wid", null)?.toIntOrNull() ?: 200
                    val otRate = prefs.getString("pephan_lc_ot_${uid}_$wid", null)?.toIntOrNull() ?: 0
                    val entries = att.entries.filter { activeDate == null || it.key == activeDate }.map { it.value }
                    val days = entries.count { it.optBoolean("present", false) || it.optString("status", "") == "worked" }
                    if (days <= 0) null
                    else {
                        val otDays = entries.count { it.optBoolean("overtime", false) }
                        val income = days * salary * 1000.0 + otDays * otRate * 1000.0
                        TotalsRankingItem(w.id, w.name, days.toDouble(), income, null, true)
                    }
                }.sortedByDescending { it.income ?: 0.0 }
            } else {
                val jt = if (isCustomJob) (jobType ?: rankingJobFilter) else rankingJobFilter
                val filtered = allDbRecords.filter { r ->
                    val rjt = r.jobType.orEmpty().ifEmpty { "hai_ca_phe" }
                    val matchDate = activeDate == null || r.date == activeDate
                    rjt == jt && matchDate && (rankingOwnerId == null || r.gardenOwnerId == rankingOwnerId) && (!isCustomJob || r.calcType == calcType)
                }
                val byWorker = mutableMapOf<Int, Triple<Double, Double?, Double?>>()
                for (r in filtered) {
                    val prev = byWorker[r.workerId]
                    if (isCustomJob && (totalsIsHoLike(calcType) || calcType == "sao_hecta")) {
                        val recInc = totalsGetRecordDayIncome(prefs, r, calcType, 0.0)
                        byWorker[r.workerId] = Triple((prev?.first ?: 0.0) + r.totalKg, (prev?.second ?: 0.0) + recInc, null)
                    } else {
                        val fb = prev?.third ?: prefs.getString("pephan_price_${uid}_${r.workerId}", null)?.toDoubleOrNull()
                        val p = getRecordPrice(r, fb ?: 0.0)
                        val recInc = if (p > 0.0) ((r.totalKg * p * 1000.0) / getRecordCoopCount(r)).roundToLong().toDouble() else null
                        val nextInc = if (recInc != null) (prev?.second ?: 0.0) + recInc else prev?.second
                        byWorker[r.workerId] = Triple((prev?.first ?: 0.0) + r.totalKg, nextInc, fb)
                    }
                }
                byWorker.entries.map { (wId, agg) ->
                    val wName = workers.find { it.id == wId }?.name ?: "#$wId"
                    TotalsRankingItem(wId, wName, agg.first, agg.second, agg.third, true)
                }.sortedByDescending { it.income ?: -1.0 }
            }
        }
    }

    val reconcileData = remember(showReconcileDialog, reconcileOwnerId, reconcileWorkerId, allDbRecords, jobType, isCustomJob, calcType) {
        if (!showReconcileDialog || reconcileOwnerId == null || reconcileWorkerId == null) emptyList()
        else {
            val jt = jobType ?: "hai_ca_phe"
            allDbRecords
                .filter { r ->
                    r.gardenOwnerId == reconcileOwnerId &&
                        r.workerId == reconcileWorkerId &&
                        (r.jobType.orEmpty().ifEmpty { "hai_ca_phe" }) == jt &&
                        (!isCustomJob || r.calcType == calcType)
                }
                .sortedBy { it.date }
        }
    }

    val khoanDates = remember(records) { records.map { it.date }.toSet() }
    val ngayWorkedEntries = remember(attendance, khoanDates, jobType) {
        attendance.entries
            .filter { (d, v) -> !khoanDates.contains(d) && v.status == DayStatus.Worked && v.jobType == jobType }
            .map { it.key to it.value }
    }
    val ngayTotalIncome = remember(ngayWorkedEntries, adminSalary, overtimeRate, prefs) {
        ngayWorkedEntries.sumOf { (date, entry) ->
            val wc = entry.workerCount ?: 1
            val daySalary = entry.adminSalarySnapshot ?: adminSalary.toDouble()
            val dayOtRate = entry.overtimeRateSnapshot ?: overtimeRate.toDouble()
            val slots = calcSlotsTotalIncome(prefs, date, wc, daySalary, dayOtRate)
            if (slots > 0) slots else calcDayIncome(daySalary, dayOtRate, entry.overtimeHours, entry.customHours) * wc
        }
    }

    val sortedRecords = remember(records) { records.sortedByDescending { it.date } }

    fun getCustomEffective(key: String, computedIncome: Double): Double {
        val parsed = customDayAmounts[key]?.trim()?.toDoubleOrNull()
        return if (parsed != null && parsed > 0.0) min(parsed * 1000.0, computedIncome) else computedIncome
    }

    val deductedDayItems = remember(deductedDayKeys, deductedSecondaryKeys, deductedOvertimeKeys, sortedRecords, price, secJobByDate, ngayWorkedEntries, adminSalary, overtimeRate, customDayAmounts, calcType, prefs) {
        val items = mutableListOf<TotalsDeductedDayItem>()
        for (r in sortedRecords) {
            if (deductedDayKeys.contains(r.date)) {
                val dayIncome = totalsGetRecordDayIncome(prefs, r, calcType, price)
                val secJob = secJobByDate[r.date]
                val secKg = secJob?.let { calcSecondaryTotal(it.columns) } ?: 0.0
                val secDayIncome = if (deductedSecondaryKeys.contains(r.date) && secJob?.price != null) {
                    secKg * secJob.price * 1000.0
                } else 0.0
                val computed = dayIncome + secDayIncome
                items.add(TotalsDeductedDayItem(r.date, totalsFormatDateDmy(r.date), getCustomEffective(r.date, computed), computed, false))
            }
        }
        for ((date, entry) in ngayWorkedEntries) {
            val key = "ngay_$date"
            if (deductedDayKeys.contains(key)) {
                val wc = entry.workerCount ?: 1
                val daySalary = entry.adminSalarySnapshot ?: adminSalary.toDouble()
                val dayOtRate = entry.overtimeRateSnapshot ?: overtimeRate.toDouble()
                val slotsTotal = calcSlotsTotalIncome(prefs, date, wc, daySalary, dayOtRate)
                val computed = if (slotsTotal > 0) slotsTotal else {
                    val base = if (entry.customHours != null) (daySalary / 8.0) * entry.customHours * 1000.0 * wc else daySalary * 1000.0 * wc
                    val ot = if (entry.customHours == null && deductedOvertimeKeys.contains(key)) dayOtRate * entry.overtimeHours * 1000.0 * wc else 0.0
                    base + ot
                }
                items.add(TotalsDeductedDayItem(key, totalsFormatDateDmy(date), getCustomEffective(key, computed), computed, true))
            }
        }
        items
    }
    val dayDeductTotal = deductedDayItems.sumOf { it.income }

    val allDayDialogItems = remember(sortedRecords, ngayWorkedEntries, secJobByDate, calcType, price, adminSalary, overtimeRate, prefs, t) {
        val list = mutableListOf<TotalsDayDialogItem>()
        for (r in sortedRecords) {
            val baseIncome = totalsGetRecordDayIncome(prefs, r, calcType, price)
            val secJob = secJobByDate[r.date]
            val secKg = secJob?.let { calcSecondaryTotal(it.columns) } ?: 0.0
            val secIncome = if (secJob?.price != null) secKg * secJob.price * 1000.0 else 0.0
            list.add(
                TotalsDayDialogItem(
                    key = r.date,
                    label = totalsFormatDateDmy(r.date),
                    dayName = getDayName(totalsParseIsoDate(r.date), t),
                    isNgay = false,
                    baseIncome = baseIncome,
                    secIncome = secIncome,
                    overtimeIncome = 0.0,
                    hasSlots = false,
                    secJobName = secJob?.name,
                ),
            )
        }
        for ((date, entry) in ngayWorkedEntries) {
            val wc = entry.workerCount ?: 1
            val daySalary = entry.adminSalarySnapshot ?: adminSalary.toDouble()
            val dayOtRate = entry.overtimeRateSnapshot ?: overtimeRate.toDouble()
            val slotsTotal = calcSlotsTotalIncome(prefs, date, wc, daySalary, dayOtRate)
            val hasSlots = slotsTotal > 0
            val baseIncome = when {
                hasSlots -> slotsTotal
                entry.customHours != null -> (daySalary / 8.0) * entry.customHours * 1000.0 * wc
                else -> daySalary * 1000.0 * wc
            }
            val otIncome = if (!hasSlots && entry.customHours == null) dayOtRate * entry.overtimeHours * 1000.0 * wc else 0.0
            list.add(
                TotalsDayDialogItem(
                    key = "ngay_$date",
                    label = totalsFormatDateDmy(date),
                    dayName = getDayName(totalsParseIsoDate(date), t),
                    isNgay = true,
                    baseIncome = baseIncome,
                    secIncome = 0.0,
                    overtimeIncome = otIncome,
                    hasSlots = hasSlots,
                    overtimeHours = entry.overtimeHours,
                    otRate = dayOtRate,
                ),
            )
        }
        list.sortedByDescending { it.label }
    }

    val grossIncome = grossKhoanIncome + secTotalIncome + ngayTotalIncome
    val totalDeductions = advancesTotal + dayDeductTotal
    val netIncome = if (totalDeductions > 0.0) max(0.0, grossIncome - totalDeductions) else grossIncome
    val displayIncome = if (divideBy != null && divideBy!! > 0) (netIncome / divideBy!!).roundToLong().toDouble() else netIncome

    val handlePrint: () -> Unit = {
        when {
            printWorkerId == null || workers.none { it.id == printWorkerId } -> showValidation(t("val_need_worker_hai"))
            printOwnerId == null || gardenOwners.none { it.id == printOwnerId } -> showValidation(t("val_need_garden"))
            price <= 0.0 && !totalsIsHoLike(calcType) && calcType != "sao_hecta" -> showValidation(t("val_need_price"))
            else -> {
                val html: String? = try {
                    totalsBuildHaiKhoanPrintHtml(
                        prefs = prefs,
                        workerName = getWorkerName(printWorkerId),
                        ownerName = getOwnerName(printOwnerId),
                        jobLabel = totalsGetJobDisplayLabel(prefs, jobType),
                        isCustomJob = isCustomJob,
                        calcType = calcType,
                        price = price,
                        kgPriceDisplay = kgPriceDisplay,
                        kgPriceBreakdownCount = kgPriceBreakdown.size,
                        sortedRecords = sortedRecords,
                        secJobByDate = secJobByDate,
                        secTotalIncome = secTotalIncome,
                        ngayWorkedEntries = ngayWorkedEntries,
                        ngayTotalIncome = ngayTotalIncome,
                        adminSalary = adminSalary,
                        overtimeRate = overtimeRate,
                        deductedDayItems = deductedDayItems,
                        dayDeductTotal = dayDeductTotal,
                        grandTotal = grandTotal,
                        grandTotalBags = grandTotalBags,
                        grossKhoanIncome = grossKhoanIncome,
                        advancesTotal = advancesTotal,
                        netIncome = netIncome,
                        getWorkerName = getWorkerName,
                        t = t,
                    )
                } catch (e: Throwable) {
                    showValidation(e.message?.takeIf { it.isNotBlank() } ?: "Không thể tạo bản in")
                    null
                }
                if (html != null) {
                    showPrintDialog = false
                    showWorkerPicker = false
                    showOwnerPicker = false
                    PrintPreviewController.openPrintPreview(html, "Bảng tổng kết hái khoán")
                }
            }
        }
    }

    val tabularStyle = TextStyle(fontFeatureSettings = "tnum")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header row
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
                modifier = Modifier.weight(1f),
            )
            if (isCustomJob && !jobType.isNullOrEmpty()) {
                val customLabel = remember(prefs, jobType) {
                    totalsGetCustomJobList(prefs).find { it.key == jobType }?.label ?: jobType
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CN.surface)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconKhoan(size = 14.dp, tint = CN.ink)
                    Text(
                        text = customLabel,
                        color = CN.ink,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    )
                }
            } else {
                JobTypeBadge(jobType = jobType)
            }
        }

        // Work period pills
        if (periods.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val currentActive = selectedPeriodId == "current"
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (currentActive) CN.ink else CN.surface)
                        .clickable { selectedPeriodId = "current" }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = t("current_period_label"),
                        color = if (currentActive) CN.surface else CN.secondary,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                    )
                }
                periods.asReversed().forEachIndexed { idx, p ->
                    val actualIndex = periods.size - 1 - idx
                    val active = selectedPeriodId == p.id
                    val s = p.startDate.drop(5).replace("-", "/")
                    val e = p.endDate.drop(5).replace("-", "/")
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) CN.ink else CN.surface)
                            .clickable { selectedPeriodId = p.id }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "${t("period_label")} ${actualIndex + 1}: $s–$e",
                            color = if (active) CN.surface else CN.secondary,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            style = tabularStyle,
                        )
                    }
                }
            }
        }

        // Worker / Garden owner inline display
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CN.surface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TotalsWorkerFabIcon(prefs = prefs, active = workerId != null, workerId = workerId)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            calcType == "san_luong_kg" -> t("worker_label_khoan")
                            totalsIsHoLike(calcType) -> t("doi_label")
                            calcType == "sao_hecta" -> t("doi_lam_label")
                            else -> t(if (isCustomJob) "worker_label_khoan" else "worker_label")
                        },
                        color = CN.secondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = getWorkerName(workerId),
                        color = CN.ink,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CN.surface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TotalsOwnerFabIcon(prefs = prefs, active = gardenOwnerId != null, ownerId = gardenOwnerId)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            totalsIsHoLike(calcType) -> t("garden_label_lc")
                            calcType == "sao_hecta" -> t("lc_owner_fallback")
                            else -> t("garden_label")
                        },
                        color = CN.secondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = getOwnerName(gardenOwnerId),
                        color = CN.ink,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Empty / data states
        if (workerId == null || gardenOwnerId == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(CN.surface)
                    .padding(40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(CN.well),
                    contentAlignment = Alignment.Center,
                ) {
                    IcoCalculator(size = 28.dp, tint = CN.secondary)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = t("no_data"),
                    color = CN.secondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
            }
        } else if (records.isEmpty() && ngayWorkedEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(CN.surface)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = t("no_data_totals"),
                    color = CN.secondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        } else {
            val unitText = when {
                totalsIsHoLike(calcType) -> totalsGetHoLikeUnit(calcType, t)
                calcType == "sao_hecta" -> t("sao_unit")
                else -> "kg"
            }

            // Corner Nook Ink Hero Card — Grand Total
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(CN.ink)
                    .padding(24.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                totalsIsHoLike(calcType) -> t("total_ho_short")
                                calcType == "sao_hecta" -> t("total_sao_short")
                                else -> t("total_kg_label")
                            },
                            color = CN.surface.copy(alpha = 0.7f),
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = totalsFormatNumber(grandTotal),
                                color = CN.surface,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Black,
                                fontSize = 48.sp,
                                lineHeight = 48.sp,
                                letterSpacing = (-1).sp,
                                style = tabularStyle,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = unitText,
                                color = CN.surface.copy(alpha = 0.6f),
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                modifier = Modifier.padding(bottom = 5.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CN.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoScale(size = 24.dp, tint = CN.surface)
                    }
                }
                FlowRow(
                    modifier = Modifier.padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (grandTotalBags > 0.0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(CN.accent)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "${totalsFormatNumber(grandTotalBags)} ${t("bao_unit")}",
                                color = CN.surface,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                style = tabularStyle,
                            )
                        }
                    }
                    HeroChip("${records.size} ${t("days_unit")} ${if (isCustomJob) t("badge_lam_khoan") else t("badge_hai_khoan")}")
                    if (ngayWorkedEntries.isNotEmpty()) {
                        HeroChip("${ngayWorkedEntries.size} ${t("days_unit")} ${if (isCustomJob) t("badge_lam_ngay") else t("badge_hai_ngay")}")
                    }
                    if (calcType == "sao_hecta" && khoanBreakdownStats is TotalsKhoanBreakdownStats.SaoHecta && khoanBreakdownStats.workerCount > 1) {
                        HeroChip("${khoanBreakdownStats.workerCount} ${t("n_workers_unit")}")
                    }
                    if (totalsIsHoLike(calcType) && khoanBreakdownStats is TotalsKhoanBreakdownStats.Ho) {
                        khoanBreakdownStats.priceBreakdown.forEach { pb ->
                            HeroChip("${pb.days} ${t("days_unit")} · ${totalsFormatNumCompact(pb.price)}k/${totalsGetHoLikeUnit(calcType, t)}")
                        }
                    }
                }
            }

            // Tap-to-reveal income card + divide buttons
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(CN.surface)
                        .clickable { showTotalIncome = !showTotalIncome }
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("total_income_label"),
                            color = CN.secondary,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                        if (showTotalIncome) {
                            Text(
                                text = "${totalsFormatVnd(displayIncome)} đ",
                                color = CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Black,
                                fontSize = 30.sp,
                                style = tabularStyle,
                            )
                            if (advancesTotal > 0.0) {
                                val grossDiv = if (divideBy != null && divideBy!! > 0) (grossIncome / divideBy!!).roundToLong().toDouble() else grossIncome
                                Text(
                                    text = "(${totalsFormatVnd(grossDiv)} đ)",
                                    color = CN.tertiary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = tabularStyle,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                val khoanLinePrice = if (!totalsIsHoLike(calcType) && calcType != "sao_hecta" && kgPriceBreakdown.size <= 1) {
                                    "× $kgPriceDisplay ${t("price_unit")} "
                                } else ""
                                val bagPart = if (grandTotalBags > 0.0) " (${totalsFormatNumber(grandTotalBags)} ${t("bao_unit")})" else ""
                                Text(
                                    text = "${if (isCustomJob) t("badge_lam_khoan") else t("badge_hai_khoan")}: ${totalsFormatNumber(grandTotal)} $unitText$bagPart $khoanLinePrice= ${totalsFormatVnd(grossKhoanIncome)} đ${if (divideBy != null) " ÷ $divideBy" else ""}",
                                    color = CN.text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    style = tabularStyle,
                                )
                                if (!totalsIsHoLike(calcType) && calcType != "sao_hecta" && kgPriceBreakdown.size > 1) {
                                    kgPriceBreakdown.forEach { pb ->
                                        Text(
                                            text = "${pb.days} ${t("days_unit")}: ${totalsFormatNumber(pb.kg)} kg × ${totalsFormatNumCompact(pb.price)}k${if (pb.hasCoop) " (${t("coop_badge").lowercase()})" else ""} = ${totalsFormatVnd(pb.income)} đ",
                                            color = CN.secondary,
                                            fontSize = 12.sp,
                                            style = tabularStyle,
                                        )
                                    }
                                }
                                if (totalsIsHoLike(calcType) && khoanBreakdownStats is TotalsKhoanBreakdownStats.Ho && khoanBreakdownStats.priceBreakdown.isNotEmpty()) {
                                    khoanBreakdownStats.priceBreakdown.forEach { pb ->
                                        Text(
                                            text = "${pb.days} ${t("days_unit")}: ${totalsFormatNumber(pb.count)} ${totalsGetHoLikeUnit(calcType, t)} × ${totalsFormatNumCompact(pb.price)}k = ${totalsFormatVnd(pb.count * pb.price * 1000.0)} đ",
                                            color = CN.secondary,
                                            fontSize = 12.sp,
                                            style = tabularStyle,
                                        )
                                    }
                                    if (khoanBreakdownStats.workerCount > 1) {
                                        Text(
                                            text = "÷ ${khoanBreakdownStats.workerCount} ${t("worker_unit_person")} = ${totalsFormatVnd(grossKhoanIncome)} đ",
                                            color = CN.secondary,
                                            fontSize = 12.sp,
                                            style = tabularStyle,
                                        )
                                    }
                                }
                                if (calcType == "sao_hecta" && khoanBreakdownStats is TotalsKhoanBreakdownStats.SaoHecta && khoanBreakdownStats.totalGross > 0.0) {
                                    Text(
                                        text = "${t("tong_label")}: ${totalsFormatVnd(khoanBreakdownStats.totalGross)} đ · ${khoanBreakdownStats.workerCount} ${t("worker_unit_person")}",
                                        color = CN.secondary,
                                        fontSize = 12.sp,
                                        style = tabularStyle,
                                    )
                                    if (khoanBreakdownStats.workerCount > 1) {
                                        Text(
                                            text = "${t("per_person_label")}: ${totalsFormatVnd(grossKhoanIncome)} đ",
                                            color = CN.secondary,
                                            fontSize = 12.sp,
                                            style = tabularStyle,
                                        )
                                    }
                                }
                                if (ngayWorkedEntries.isNotEmpty()) {
                                    Text(
                                        text = "${if (isCustomJob) t("badge_lam_ngay") else t("badge_hai_ngay")}: ${ngayWorkedEntries.size} ${t("days_unit")} = +${totalsFormatVnd(ngayTotalIncome)} đ",
                                        color = CN.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        style = tabularStyle,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                    ngayWorkedEntries.sortedByDescending { it.first }.forEach { (date, entry) ->
                                        val wc = entry.workerCount ?: 1
                                        val daySalary = entry.adminSalarySnapshot ?: adminSalary.toDouble()
                                        val dayOtRate = entry.overtimeRateSnapshot ?: overtimeRate.toDouble()
                                        val otHours = entry.overtimeHours
                                        val slotsTotal = calcSlotsTotalIncome(prefs, date, wc, daySalary, dayOtRate)
                                        val dayInc = if (slotsTotal > 0) slotsTotal else calcDayIncome(daySalary, dayOtRate, otHours, entry.customHours) * wc
                                        Text(
                                            text = "${totalsFormatDateDm(date)}: ${t("salary_label")} ${totalsFormatNumCompact(daySalary)}k${if (otHours > 0) " + ${t("overtime_label")} ${totalsFormatNumCompact(otHours)}h×${totalsFormatNumCompact(dayOtRate)}k" else ""}${if (wc > 1) " ×$wc" else ""} = ${totalsFormatVnd(dayInc)} đ",
                                            color = CN.secondary,
                                            fontSize = 12.sp,
                                            style = tabularStyle,
                                            modifier = Modifier.padding(start = 8.dp),
                                        )
                                    }
                                }
                                if (secTotalIncome > 0.0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        TotalsLayersIcon(size = 12.dp, color = CN.accent)
                                        Text(
                                            text = "${t("secondary_job_label")}: ${totalsFormatNumber(secTotalKg)} kg${if (secAvgPrice != null) " × ${totalsFormatNumCompact(secAvgPrice)} ${t("price_unit")}" else ""} = +${totalsFormatVnd(secTotalIncome)} đ",
                                            color = CN.text,
                                            fontSize = 12.sp,
                                            style = tabularStyle,
                                        )
                                    }
                                }
                                if (advancesTotal > 0.0) {
                                    Text(
                                        text = "${t("deducted_label")} -${totalsFormatVnd(advancesTotal)} đ",
                                        color = CN.accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = tabularStyle,
                                    )
                                }
                                if (deductedDayItems.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier.padding(top = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CN.hairline))
                                        Row(
                                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(t("deducted_days_header"), color = CN.secondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            Text(t("deducted_and"), color = CN.tertiary, fontSize = 11.sp)
                                            Text(t("deducted_amount_header"), color = CN.secondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        deductedDayItems.forEach { item ->
                                            val hasCustom = item.income < item.originalIncome
                                            val rem = item.originalIncome - item.income
                                            val badge = if (item.isNgay) {
                                                if (isCustomJob) t("badge_lam_ngay") else t("badge_hai_ngay")
                                            } else {
                                                if (isCustomJob) t("badge_lam_khoan") else t("badge_hai_khoan")
                                            }
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                IconLich(size = 12.dp, tint = CN.secondary, modifier = Modifier.padding(top = 2.dp))
                                                Text(
                                                    text = "${item.label} ($badge): -${totalsFormatVnd(item.income)} đ${if (hasCustom) " · ${t("deducted_remaining")} ${totalsFormatVnd(rem)} đ (${t("deducted_original")}: ${totalsFormatVnd(item.originalIncome)} đ)" else ""}",
                                                    color = CN.text,
                                                    fontSize = 12.sp,
                                                    style = tabularStyle,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = t("tap_to_reveal"),
                                color = CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CN.well),
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoDollar(size = 20.dp, tint = CN.ink)
                    }
                }

                // Divide buttons row
                if (!totalsIsHoLike(calcType)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(2, 3, 4).forEach { n ->
                            val active = divideBy == n
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (active) CN.ink else CN.surface)
                                    .clickable {
                                        divideBy = if (active) null else n
                                        showCustomDivide = false
                                        customDivideInput = ""
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "÷ $n",
                                    color = if (active) CN.surface else CN.text,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    style = tabularStyle,
                                )
                            }
                        }
                        if (showCustomDivide) {
                            BasicTextField(
                                value = customDivideInput,
                                onValueChange = { customDivideInput = it.filter { ch -> ch.isDigit() } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    val v = customDivideInput.toIntOrNull()
                                    if (v != null && v >= 2) divideBy = v
                                    showCustomDivide = false
                                    customDivideInput = ""
                                }),
                                textStyle = TextStyle(
                                    color = CN.ink,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                    fontFeatureSettings = "tnum",
                                ),
                                cursorBrush = SolidColor(CN.ink),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(CN.surface)
                                    .border(2.dp, CN.ink, CircleShape)
                                    .padding(vertical = 10.dp),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.Center) {
                                        if (customDivideInput.isEmpty()) {
                                            Text("?", color = CN.tertiary, fontFamily = CN.fontRounded, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                        }
                                        inner()
                                    }
                                },
                            )
                        } else {
                            val isCustomDiv = divideBy != null && divideBy !in listOf(2, 3, 4)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (isCustomDiv) CN.ink else CN.surface)
                                    .clickable {
                                        showCustomDivide = true
                                        customDivideInput = ""
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (isCustomDiv) "÷ $divideBy" else "+",
                                    color = if (isCustomDiv) CN.surface else CN.text,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                        if (calcType != "sao_hecta") {
                            val hasDed = deductedDayItems.isNotEmpty()
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (hasDed) Color(0xFFE0F2FE) else Color(0xFFF3F4F6))
                                    .clickable { showHistoryDialog = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                IcoDollar(size = 14.dp, tint = if (hasDed) Color(0xFF0369A1) else Color(0xFF9CA3AF))
                                IconLich(size = 14.dp, tint = if (hasDed) Color(0xFF0369A1) else Color(0xFF9CA3AF))
                                if (hasDed) {
                                    Text(
                                        text = "${deductedDayItems.size}",
                                        color = Color(0xFF0284C7),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(start = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact 2-row x 3-column action & deduct grid (auto-shrinking text, zero ellipsis)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val showPrint = calcType != "bao"
                val showRanking = !totalsIsHoLike(calcType) && calcType != "sao_hecta"
                val showReconcile = !isCustomJob || (!totalsIsHoLike(calcType) && calcType != "sao_hecta")
                val showDeduct = calcType != "sao_hecta"

                // Row 1: In | Thống kê | Trừ ngày đã lấy tiền
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showPrint) {
                        Row(
                            modifier = Modifier
                                .weight(if (showDeduct) 0.84f else 1f)
                                .fillMaxHeight()
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .background(CN.ink)
                                .clickable { showPrintDialog = true }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        ) {
                            IcoPrint(size = 13.dp, tint = CN.surface)
                            AutoFitText(
                                text = t("print_btn"),
                                color = CN.surface,
                                maxFontSize = 11.5.sp,
                                minFontSize = 7.5.sp,
                                maxLines = 2,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .weight(if (showDeduct) 0.96f else 1f)
                            .fillMaxHeight()
                            .heightIn(min = 38.dp)
                            .clip(CircleShape)
                            .background(CN.surface)
                            .clickable { showStatsDialog = true }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    ) {
                        IconTinhTong(size = 13.dp, tint = CN.ink)
                        AutoFitText(
                            text = t("stats_btn"),
                            color = CN.ink,
                            maxFontSize = 11.5.sp,
                            minFontSize = 7.5.sp,
                            maxLines = 2,
                        )
                    }
                    if (showDeduct) {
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
                            IconLich(size = 13.dp, tint = CN.ink)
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
                                Text(
                                    text = "-${totalsFormatVnd(dayDeductTotal)}đ",
                                    color = CN.accent,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    style = tabularStyle,
                                )
                            } else {
                                Text(
                                    text = "${sortedRecords.size + ngayWorkedEntries.size}",
                                    color = CN.tertiary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    style = tabularStyle,
                                )
                            }
                            TotalsChevronRightIcon(size = 12.dp, color = CN.tertiary)
                        }
                    }
                }

                // Row 2: Hạng | Đối chiếu | Trừ tiền ứng
                if (showRanking || showReconcile || showDeduct) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (showRanking) {
                            Row(
                                modifier = Modifier
                                    .weight(if (showDeduct) 0.84f else 1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 38.dp)
                                    .clip(CircleShape)
                                    .background(CN.surface)
                                    .clickable {
                                        rankingDateFilter = "today"
                                        rankingCustomDate = totalsTodayYmd()
                                        showRankingDialog = true
                                    }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            ) {
                                IcoTrophy(size = 13.dp, tint = CN.accent)
                                AutoFitText(
                                    text = t("ranking_btn"),
                                    color = CN.ink,
                                    maxFontSize = 11.5.sp,
                                    minFontSize = 7.5.sp,
                                    maxLines = 2,
                                )
                            }
                        }
                        if (showReconcile) {
                            Row(
                                modifier = Modifier
                                    .weight(if (showDeduct) 0.96f else 1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 38.dp)
                                    .clip(CircleShape)
                                    .background(CN.surface)
                                    .clickable {
                                        reconcileOwnerId = gardenOwnerId
                                        reconcileWorkerId = workerId
                                        showReconcileDialog = true
                                    }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            ) {
                                IcoScale(size = 13.dp, tint = CN.ink)
                                AutoFitText(
                                    text = t("reconcile_btn"),
                                    color = CN.ink,
                                    maxFontSize = 11.5.sp,
                                    minFontSize = 7.5.sp,
                                    maxLines = 2,
                                )
                            }
                        }
                        if (showDeduct) {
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
                                IcoCart(size = 13.dp, tint = CN.accent)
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
                                    selectedDeductIds.isNotEmpty() -> {
                                        Text(
                                            text = "-${totalsFormatVnd(advancesTotal)}đ",
                                            color = CN.accent,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            style = tabularStyle,
                                        )
                                    }
                                    advanceItems.isNotEmpty() -> {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(CN.accentSoft)
                                                .padding(horizontal = 5.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = "${advanceItems.size}",
                                                color = CN.accent,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = t("no_advances"),
                                            color = CN.tertiary,
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                TotalsChevronRightIcon(size = 12.dp, color = CN.tertiary)
                            }
                        }
                    }
                }
            }

            // Per-day records list
            TotalsHkDayRecordsList(
                prefs = prefs,
                isCustomJob = isCustomJob,
                price = price,
                workers = workers,
                sortedRecords = sortedRecords,
                secJobByDate = secJobByDate,
                ngayWorkedEntries = ngayWorkedEntries,
                adminSalary = adminSalary,
                overtimeRate = overtimeRate,
                expandedId = expandedId,
                onToggleExpand = { id -> expandedId = if (expandedId == id) null else id },
                t = t,
            )
        }
    }

    // ── Bottom Sheets & Modals ────────────────────────────────────────────────
    TotalsHkHistorySheet(
        open = showHistoryDialog,
        onClose = { showHistoryDialog = false },
        isCustomJob = isCustomJob,
        deductedDayItems = deductedDayItems,
        dayDeductTotal = dayDeductTotal,
        t = t,
    )

    if (showStatsDialog) {
        TotalsStatsDialog(
            prefs = prefs,
            onClose = { showStatsDialog = false },
            workers = workers,
            gardenOwners = gardenOwners,
            price = price,
            t = t,
            jobType = jobType,
            initialWorkerId = workerId,
            initialGardenOwnerId = gardenOwnerId,
        )
    }

    TotalsHkRankingSheet(
        prefs = prefs,
        open = showRankingDialog,
        onClose = { showRankingDialog = false },
        isCustomJob = isCustomJob,
        calcType = calcType,
        gardenOwners = gardenOwners,
        rankingJobFilter = rankingJobFilter,
        onChangeJobFilter = { rankingJobFilter = it },
        rankingOwnerId = rankingOwnerId,
        onChangeOwnerId = { rankingOwnerId = it },
        rankingDateFilter = rankingDateFilter,
        onChangeDateFilter = { rankingDateFilter = it },
        rankingCustomDate = rankingCustomDate,
        onChangeCustomDate = { rankingCustomDate = it },
        showRankingDatePicker = showRankingDatePicker,
        onToggleRankingDatePicker = { showRankingDatePicker = it },
        rankingData = rankingData,
        t = t,
    )

    TotalsHkReconcileSheet(
        prefs = prefs,
        open = showReconcileDialog,
        isDark = isDark,
        onClose = {
            stopReconcileReading()
            showReconcileDialog = false
        },
        gardenOwners = gardenOwners,
        workers = workers,
        reconcileOwnerId = reconcileOwnerId,
        reconcileWorkerId = reconcileWorkerId,
        onSelectOwner = {
            reconcileOwnerId = it
            showReconcileOwnerPicker = false
        },
        onSelectWorker = {
            reconcileWorkerId = it
            showReconcileWorkerPicker = false
        },
        showOwnerPicker = showReconcileOwnerPicker,
        showWorkerPicker = showReconcileWorkerPicker,
        onToggleOwnerPicker = {
            showReconcileOwnerPicker = !showReconcileOwnerPicker
            showReconcileWorkerPicker = false
        },
        onToggleWorkerPicker = {
            showReconcileWorkerPicker = !showReconcileWorkerPicker
            showReconcileOwnerPicker = false
        },
        reconcileMode = reconcileMode,
        onChangeMode = { reconcileMode = it },
        reconcileData = reconcileData,
        showAudioSettings = showAudioSettings,
        onToggleAudioSettings = { showAudioSettings = !showAudioSettings },
        speechRate = speechRate,
        onChangeSpeechRate = handleChangeSpeechRate,
        voiceGender = voiceGender,
        onChangeVoiceGender = handleChangeVoiceGender,
        onTestSpeechRate = handleTestSpeechRate,
        readingRecordId = readingRecordId,
        isReadingAll = isReadingAll,
        activeSpeechToken = activeSpeechToken,
        onToggleReadDay = handleToggleReadDay,
        onToggleReadAll = handleToggleReadAll,
        onOpenQrScan = {
            stopReconcileReading()
            showAudioSettings = false
            showReconcileQrCode = false
            showReconcileQrScan = true
        },
        onOpenQrCode = {
            stopReconcileReading()
            showAudioSettings = false
            showReconcileQrScan = false
            showReconcileQrCode = true
        },
        t = t,
    )

    val pickReconcileQrImage = rememberQrImagePicker()

    ReconcileQrCodeModal(
        prefs = prefs,
        open = showReconcileDialog && showReconcileQrCode,
        onClose = { showReconcileQrCode = false },
        records = allDbRecords,
        workers = workers,
        gardenOwners = gardenOwners,
        jobType = jobType ?: "hai_ca_phe",
        calcType = calcType,
        defaultOwnerId = reconcileOwnerId,
        onToast = { message, isError ->
            android.widget.Toast.makeText(
                context,
                message,
                if (isError) android.widget.Toast.LENGTH_LONG else android.widget.Toast.LENGTH_SHORT,
            ).show()
        },
        qrBitmapGenerator = { encoded, sizePx ->
            generateQrBitmap(encoded, sizePx)
        },
    )
    ReconcileQrScannerModal(
        prefs = prefs,
        open = showReconcileDialog && showReconcileQrScan,
        onClose = { showReconcileQrScan = false },
        records = allDbRecords,
        workers = workers,
        gardenOwners = gardenOwners,
        jobType = jobType ?: "hai_ca_phe",
        calcType = calcType,
        defaultOwnerId = reconcileOwnerId,
        qrCameraPreviewContent = { onDecoded ->
            CameraQrScannerPreview(onDecoded = onDecoded)
        },
        onPickQrImage = pickReconcileQrImage,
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
        workerIdForShare = printWorkerId,
        advancesTotal = advancesTotal,
        t = t,
    )

    TotalsHkDayDeductSheet(
        open = showDayDeductDialog,
        onClose = { showDayDeductDialog = false },
        isCustomJob = isCustomJob,
        allDayItems = allDayDialogItems,
        deductedDayKeys = deductedDayKeys,
        deductedSecondaryKeys = deductedSecondaryKeys,
        deductedOvertimeKeys = deductedOvertimeKeys,
        customDayAmounts = customDayAmounts,
        onToggleDay = { key ->
            if (deductedDayKeys.contains(key)) {
                deductedDayKeys = deductedDayKeys - key
                deductedSecondaryKeys = deductedSecondaryKeys - key
                deductedOvertimeKeys = deductedOvertimeKeys - key
            } else {
                deductedDayKeys = deductedDayKeys + key
            }
        },
        onToggleSecondary = { key ->
            deductedSecondaryKeys = if (deductedSecondaryKeys.contains(key)) deductedSecondaryKeys - key else deductedSecondaryKeys + key
        },
        onToggleOt = { key ->
            deductedOvertimeKeys = if (deductedOvertimeKeys.contains(key)) deductedOvertimeKeys - key else deductedOvertimeKeys + key
        },
        onToggleAll = {
            if (deductedDayKeys.size == allDayDialogItems.size) {
                deductedDayKeys = emptySet()
                deductedSecondaryKeys = emptySet()
                deductedOvertimeKeys = emptySet()
                customDayAmounts = emptyMap()
            } else {
                deductedDayKeys = allDayDialogItems.map { it.key }.toSet()
            }
        },
        onOpenCustomAmount = { key, existing ->
            customAmountDialogKey = key
            tempCustomAmount = existing
        },
        t = t,
    )

    val dialogItem = customAmountDialogKey?.let { key -> allDayDialogItems.find { it.key == key } }
    TotalsHkCustomAmountDialog(
        item = dialogItem,
        secChecked = customAmountDialogKey?.let { deductedSecondaryKeys.contains(it) } ?: false,
        otChecked = customAmountDialogKey?.let { deductedOvertimeKeys.contains(it) } ?: false,
        tempAmount = tempCustomAmount,
        hasExisting = customAmountDialogKey?.let { !customDayAmounts[it].isNullOrEmpty() } ?: false,
        onChangeAmount = { tempCustomAmount = it },
        onDismiss = { customAmountDialogKey = null },
        onDelete = {
            customAmountDialogKey?.let { k -> customDayAmounts = customDayAmounts - k }
            customAmountDialogKey = null
        },
        onConfirm = {
            customAmountDialogKey?.let { k -> customDayAmounts = customDayAmounts + (k to tempCustomAmount) }
            customAmountDialogKey = null
        },
        t = t,
    )

    TotalsHkPrintSheet(
        prefs = prefs,
        open = showPrintDialog,
        onClose = {
            showPrintDialog = false
            showWorkerPicker = false
            showOwnerPicker = false
        },
        isCustomJob = isCustomJob,
        calcType = calcType,
        workers = workers,
        gardenOwners = gardenOwners,
        printWorkerId = printWorkerId,
        printOwnerId = printOwnerId,
        onSelectWorker = {
            printWorkerId = it
            showWorkerPicker = false
        },
        onSelectOwner = {
            printOwnerId = it
            showOwnerPicker = false
        },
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
        getWorkerName = getWorkerName,
        getOwnerName = getOwnerName,
        sortedRecords = sortedRecords,
        grandTotal = grandTotal,
        grandTotalBags = grandTotalBags,
        kgPriceDisplay = kgPriceDisplay,
        grossKhoanIncome = grossKhoanIncome,
        ngayWorkedEntries = ngayWorkedEntries,
        ngayTotalIncome = ngayTotalIncome,
        adminSalary = adminSalary,
        overtimeRate = overtimeRate,
        advancesTotal = advancesTotal,
        netIncome = netIncome,
        onPrint = handlePrint,
        t = t,
    )
}

@Composable
private fun HeroChip(text: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(CN.surface.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            color = CN.surface,
            fontFamily = CN.fontRounded,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}
