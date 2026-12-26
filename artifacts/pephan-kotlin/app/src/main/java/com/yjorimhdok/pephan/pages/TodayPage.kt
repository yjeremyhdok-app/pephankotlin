package com.yjorimhdok.pephan.pages

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.components.CombineModeFAB
import com.yjorimhdok.pephan.components.GardenSwitchFAB
import com.yjorimhdok.pephan.components.KhoanPeriodControls
import com.yjorimhdok.pephan.components.PinDialog
import com.yjorimhdok.pephan.components.PinDialogFlow
import com.yjorimhdok.pephan.components.SwitchFAB
import com.yjorimhdok.pephan.components.TeamRankingCard
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.theme.CNMotion
import com.yjorimhdok.pephan.components.icons.IcoBox
import com.yjorimhdok.pephan.components.icons.IcoCaPheLogo
import com.yjorimhdok.pephan.components.icons.IcoDollar
import com.yjorimhdok.pephan.components.icons.IcoEraser
import com.yjorimhdok.pephan.components.icons.IcoGear
import com.yjorimhdok.pephan.components.icons.IcoKetHop
import com.yjorimhdok.pephan.components.icons.IcoLeaf
import com.yjorimhdok.pephan.components.icons.IcoSliders
import com.yjorimhdok.pephan.components.icons.IcoTieuLogo
import com.yjorimhdok.pephan.components.icons.IcoVolumeOff
import com.yjorimhdok.pephan.components.icons.IcoVolumeOn
import com.yjorimhdok.pephan.components.icons.IconHomNay
import com.yjorimhdok.pephan.components.icons.IconLich
import com.yjorimhdok.pephan.components.icons.IconNguoi
import com.yjorimhdok.pephan.components.ui.CornerNookDatePicker
import com.yjorimhdok.pephan.components.ui.nookElevatedSurface
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.hooks.HarvestNotificationsEffect
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.i18n.AppTranslations
import com.yjorimhdok.pephan.notifications.PephanNotificationScheduler
import com.yjorimhdok.pephan.lib.RecordInput
import com.yjorimhdok.pephan.lib.SPEECH_RATE_DEFAULT
import com.yjorimhdok.pephan.lib.SecondaryJobData
import com.yjorimhdok.pephan.lib.SoundEngine
import com.yjorimhdok.pephan.lib.SpeechRateScope
import com.yjorimhdok.pephan.lib.SpeechReader
import com.yjorimhdok.pephan.lib.SpeechSequenceItem
import com.yjorimhdok.pephan.lib.SpeechVoiceGender
import com.yjorimhdok.pephan.lib.calcSecondaryTotal
import com.yjorimhdok.pephan.lib.computeColBagsFromCells
import com.yjorimhdok.pephan.components.BagTypePickerDialog
import com.yjorimhdok.pephan.components.CellBagPickerDialog
import com.yjorimhdok.pephan.lib.BagTypePreset
import com.yjorimhdok.pephan.lib.computeTotalBags
import com.yjorimhdok.pephan.lib.loadSelectedBagTypePreset
import com.yjorimhdok.pephan.lib.saveSelectedBagTypePreset
import com.yjorimhdok.pephan.lib.formatBagCount
import com.yjorimhdok.pephan.lib.formatNumberForSpeech
import com.yjorimhdok.pephan.lib.getDayName
import com.yjorimhdok.pephan.lib.getRecordCoopCount
import com.yjorimhdok.pephan.lib.getRecordPartnerIds
import com.yjorimhdok.pephan.lib.getRecordPrice
import com.yjorimhdok.pephan.lib.getSecondaryJob
import com.yjorimhdok.pephan.lib.hasPin
import com.yjorimhdok.pephan.lib.normalizeBagValue
import com.yjorimhdok.pephan.lib.normalizeColBags
import com.yjorimhdok.pephan.lib.normalizeColCellBags
import com.yjorimhdok.pephan.lib.workerKeys
import com.yjorimhdok.pephan.pages.today.DEFAULT_BAG_PRESETS
import com.yjorimhdok.pephan.pages.today.HoCount
import com.yjorimhdok.pephan.pages.today.HoSession
import com.yjorimhdok.pephan.pages.today.KhoanExtraData
import com.yjorimhdok.pephan.pages.today.PRICES_CA_PHE
import com.yjorimhdok.pephan.pages.today.PRICES_CUSTOM
import com.yjorimhdok.pephan.pages.today.PRICES_TIEU
import com.yjorimhdok.pephan.pages.today.TodayAddBagPresetDialog
import com.yjorimhdok.pephan.pages.today.TodayAudioSettingsPanel
import com.yjorimhdok.pephan.pages.today.TodayBagPresetsRow
import com.yjorimhdok.pephan.pages.today.TodayCalcTypeDialog
import com.yjorimhdok.pephan.pages.today.TodayConfirmCenterDialog
import com.yjorimhdok.pephan.pages.today.TodayDupWarnDialog
import com.yjorimhdok.pephan.pages.today.TodayDupWarnState
import com.yjorimhdok.pephan.pages.today.TodayHoLikeSection
import com.yjorimhdok.pephan.pages.today.TodayJobSwitcherDialog
import com.yjorimhdok.pephan.pages.today.TodayKgGridSection
import com.yjorimhdok.pephan.pages.today.TodayLucideChevronDown
import com.yjorimhdok.pephan.pages.today.TodayLucideChevronRight
import com.yjorimhdok.pephan.pages.today.TodayLucidePlus
import com.yjorimhdok.pephan.pages.today.TodayLucideRotateCcw
import com.yjorimhdok.pephan.pages.today.TodayLucideSquareFill
import com.yjorimhdok.pephan.pages.today.TodayPriceDialog
import com.yjorimhdok.pephan.pages.today.TodaySaoHectaSection
import com.yjorimhdok.pephan.pages.today.TodaySecondaryJobDialog
import com.yjorimhdok.pephan.pages.today.TodayValidationToast
import com.yjorimhdok.pephan.pages.today.getHaiModeKey
import com.yjorimhdok.pephan.pages.today.getHoWorkerKey
import com.yjorimhdok.pephan.pages.today.getTodayCustomJobCalcType
import com.yjorimhdok.pephan.pages.today.getTodayCustomJobList
import com.yjorimhdok.pephan.pages.today.getTodayJobLabel
import com.yjorimhdok.pephan.pages.today.hoLikePrefix
import com.yjorimhdok.pephan.pages.today.loadCustomBagPresets
import com.yjorimhdok.pephan.pages.today.loadHoCount
import com.yjorimhdok.pephan.pages.today.loadHoSession
import com.yjorimhdok.pephan.pages.today.loadKhoanExtra
import com.yjorimhdok.pephan.pages.today.loadLamChung
import com.yjorimhdok.pephan.pages.today.loadTodayCombineMode
import com.yjorimhdok.pephan.pages.today.saveCustomBagPresets
import com.yjorimhdok.pephan.pages.today.saveHoCount
import com.yjorimhdok.pephan.pages.today.saveHoSession
import com.yjorimhdok.pephan.pages.today.saveKhoanExtra
import com.yjorimhdok.pephan.pages.today.saveLamChung
import com.yjorimhdok.pephan.pages.today.updateTodayCustomJobCalcType
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/today.tsx
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HaiKhoanPage(
    prefs: SharedPreferences,
    onToggleMode: (() -> Unit)? = null,
    haiMode: String = "khoan",
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appState = useAppState()
    val localData = useLocalData()
    val t = useT()

    val workerId = appState.workerId
    val gardenOwnerId = appState.gardenOwnerId
    val selectedDate = appState.selectedDate
    val jobType = appState.jobType
    val selectedPrice = appState.selectedPrice

    var showDatePicker by remember { mutableStateOf(false) }
    val isCustomJob = jobType != null && jobType != "hai_ca_phe" && jobType != "hai_tieu" && jobType != "lam_cong"

    var calcTypeVersion by remember { mutableIntStateOf(0) }
    val calcType = remember(jobType, isCustomJob, calcTypeVersion, prefs) {
        if (isCustomJob && jobType != null) getTodayCustomJobCalcType(prefs, jobType) else null
    }

    val workers = localData.workers
    val gardenOwners = localData.gardenOwners
    val activeWorker = workers.find { it.id == workerId }
    val activeGarden = gardenOwners.find { it.id == gardenOwnerId }

    val allWorkerRecords = remember(localData.allRecords, workerId) {
        if (workerId == null) emptyList()
        else localData.allRecords.filter { it.workerId == workerId }
    }

    val records = remember(localData.allRecords, workerId, gardenOwnerId, jobType, isCustomJob, calcType) {
        if (workerId == null || gardenOwnerId == null) emptyList()
        else {
            val jt = jobType ?: "hai_ca_phe"
            localData.allRecords.filter { r ->
                r.workerId == workerId &&
                    r.gardenOwnerId == gardenOwnerId &&
                    (r.jobType.takeUnless { it.isNullOrEmpty() } ?: "hai_ca_phe") == jt &&
                    (!isCustomJob || r.calcType == calcType)
            }
        }
    }

    val todayRecord = remember(records, selectedDate) { records.find { it.date == selectedDate } }

    var columns by remember { mutableStateOf(listOf(List(5) { 0.0 })) }
    var colBags by remember { mutableStateOf(listOf(0.0)) }
    var colCellBags by remember { mutableStateOf(listOf(List(5) { 1.0 })) }
    var pendingBagWeight by remember { mutableStateOf<Double?>(null) }
    var customBagPresets by remember(prefs) { mutableStateOf(loadCustomBagPresets(prefs)) }
    var showAddBagDialog by remember { mutableStateOf(false) }
    var newBagDraft by remember { mutableStateOf("") }
    var bagPresetError by remember { mutableStateOf<String?>(null) }
    var selectedBagType by remember(prefs) { mutableStateOf<BagTypePreset?>(loadSelectedBagTypePreset(prefs)) }
    var showBagTypeDialog by remember { mutableStateOf(false) }
    var longPressCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val allBagPresets = remember(customBagPresets) { DEFAULT_BAG_PRESETS + customBagPresets }
    var focusedCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showPriceDialog by remember { mutableStateOf(false) }
    var showJobDialog by remember { mutableStateOf(false) }
    var showIncome by remember { mutableStateOf(false) }
    var divideBy by remember { mutableStateOf<Int?>(null) }
    var validationMsg by remember { mutableStateOf<String?>(null) }

    // Advanced menu & speech reader
    var showAdvMenu by remember { mutableStateOf(false) }
    var readNumbersMode by remember { mutableStateOf(false) }
    var showTodayAudioSettings by remember { mutableStateOf(false) }
    var todaySpeechRate by remember(prefs) { mutableDoubleStateOf(SpeechReader.loadSpeechRate(prefs, SpeechRateScope.Today)) }
    var todayVoiceGender by remember(prefs) { mutableStateOf(SpeechReader.loadVoiceGender(prefs)) }
    var speakingCellKey by remember { mutableStateOf<String?>(null) }
    var readingScope by remember { mutableStateOf<Any?>(null) } // null | "all" | Int | "swipe"
    var swipeHighlightKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var stopSeqFn by remember { mutableStateOf<(() -> Unit)?>(null) }
    var speakFlashJob by remember { mutableStateOf<Job?>(null) }
    var speakDebounceJob by remember { mutableStateOf<Job?>(null) }
    var pendingSpeakCell by remember { mutableStateOf<Pair<String, Double>?>(null) }

    LaunchedEffect(Unit) {
        SpeechReader.settingsChanged.collect { event ->
            if (event.scope == SpeechRateScope.Today) {
                todaySpeechRate = event.rate
            }
        }
    }
    LaunchedEffect(Unit) {
        SpeechReader.voiceChanged.collect { gender ->
            todayVoiceGender = gender
        }
    }

    fun clearPendingSpeak() {
        speakDebounceJob?.cancel()
        speakDebounceJob = null
        pendingSpeakCell = null
    }

    fun stopAllReading() {
        clearPendingSpeak()
        speakFlashJob?.cancel()
        speakFlashJob = null
        val fn = stopSeqFn
        stopSeqFn = null
        if (fn != null) fn() else SpeechReader.stopSpeaking()
        readingScope = null
        speakingCellKey = null
        swipeHighlightKeys = emptySet()
    }

    DisposableEffect(Unit) {
        onDispose { stopAllReading() }
    }

    fun flashSpeakingKey(key: String, durationMs: Long = 750L) {
        speakingCellKey = key
        speakFlashJob?.cancel()
        speakFlashJob = scope.launch {
            delay(durationMs)
            if (speakingCellKey == key) speakingCellKey = null
        }
    }

    fun speakValueNow(key: String, value: Double) {
        if (value <= 0.0) return
        stopSeqFn?.invoke()
        stopSeqFn = null
        readingScope = null
        swipeHighlightKeys = emptySet()
        flashSpeakingKey(key, 1100L)
        SpeechReader.speakSingle(
            context = context,
            prefs = prefs,
            text = formatNumberForSpeech(value),
            rate = todaySpeechRate,
            gender = todayVoiceGender,
            onEnd = { if (speakingCellKey == key) speakingCellKey = null },
        )
    }

    fun buildColumnSpeechItems(cIdx: Int, includeHeader: Boolean = true): List<SpeechSequenceItem> {
        val col = columns.getOrNull(cIdx) ?: return emptyList()
        val nonZero = col.mapIndexedNotNull { rIdx, v -> if (v > 0.0) rIdx to v else null }
        if (nonZero.isEmpty()) return emptyList()
        val items = mutableListOf<SpeechSequenceItem>()
        if (includeHeader) {
            items.add(SpeechSequenceItem("${AppTranslations.vi["read_col_word"] ?: "Cột"} ${cIdx + 1}", "col-head-$cIdx", 220L))
        }
        nonZero.forEach { (rIdx, v) ->
            items.add(SpeechSequenceItem(formatNumberForSpeech(v), "$cIdx-$rIdx", 160L))
        }
        val colSum = nonZero.sumOf { it.second }
        items.add(SpeechSequenceItem("${AppTranslations.vi["read_equals_word"] ?: "bằng"} ${formatNumberForSpeech(colSum)}", "col-sum-$cIdx", 260L))
        return items
    }

    fun runSpeechSequence(items: List<SpeechSequenceItem>, scopeTag: Any, keepHighlights: Set<String> = emptySet()) {
        stopAllReading()
        if (items.isEmpty()) return
        readingScope = scopeTag
        if (keepHighlights.isNotEmpty()) swipeHighlightKeys = keepHighlights
        stopSeqFn = SpeechReader.speakSequence(
            context = context,
            prefs = prefs,
            items = items,
            rate = todaySpeechRate,
            gender = todayVoiceGender,
            onItem = { key, _ -> speakingCellKey = key },
            onDone = {
                stopSeqFn = null
                readingScope = null
                speakingCellKey = null
                swipeHighlightKeys = emptySet()
            },
        )
    }

    fun handleToggleReadColumn(cIdx: Int) {
        if (readingScope == cIdx) {
            stopAllReading()
            return
        }
        val items = buildColumnSpeechItems(cIdx, true)
        if (items.isEmpty()) {
            validationMsg = t("read_col_empty")
            return
        }
        runSpeechSequence(items, cIdx)
    }

    fun handleToggleRereadAll() {
        if (readingScope == "all") {
            stopAllReading()
            return
        }
        val nonEmptyCount = columns.count { col -> col.any { it > 0.0 } }
        if (nonEmptyCount == 0) {
            validationMsg = t("read_no_nums")
            return
        }
        val hasMultiple = nonEmptyCount > 1
        val items = mutableListOf<SpeechSequenceItem>()
        var grandTotalKg = 0.0
        columns.forEachIndexed { cIdx, col ->
            val colItems = buildColumnSpeechItems(cIdx, hasMultiple)
            if (colItems.isNotEmpty()) {
                items.addAll(colItems)
                grandTotalKg += col.sumOf { if (it > 0.0) it else 0.0 }
            }
        }
        if (hasMultiple) {
            val totalBags = computeTotalBags(computeColBagsFromCells(columns, colCellBags))
            val bagPart = if (totalBags > 0.0) ", ${formatNumberForSpeech(totalBags)} ${AppTranslations.vi["bao_unit"] ?: "bao"}" else ""
            items.add(SpeechSequenceItem("${AppTranslations.vi["read_total_word"] ?: "Tổng"} ${formatNumberForSpeech(grandTotalKg)} ki lô gam$bagPart", "grand-total", 200L))
        }
        runSpeechSequence(items, "all")
    }

    fun flushPendingSpeak(onlyKey: String? = null) {
        val pending = pendingSpeakCell ?: return
        if (onlyKey != null && pending.first != onlyKey) return
        clearPendingSpeak()
        if (readNumbersMode && pending.second > 0.0) {
            speakValueNow(pending.first, pending.second)
        }
    }

    fun scheduleSpeakOnInput(cIdx: Int, rIdx: Int, value: Double) {
        if (!readNumbersMode) return
        val key = "$cIdx-$rIdx"
        clearPendingSpeak()
        if (value <= 0.0) return
        pendingSpeakCell = key to value
        speakDebounceJob = scope.launch {
            delay(450)
            val current = pendingSpeakCell
            clearPendingSpeak()
            if (current != null && current.first == key && current.second > 0.0) {
                speakValueNow(key, current.second)
            }
        }
    }

    // Custom mode state
    var showCalcTypeDialog by remember { mutableStateOf(false) }
    var holeCount by remember { mutableDoubleStateOf(0.0) }
    var pricePerHole by remember { mutableDoubleStateOf(0.0) }
    var areaValue by remember { mutableDoubleStateOf(0.0) }
    var areaUnit by remember { mutableStateOf("sao") }
    var pricePerArea by remember { mutableDoubleStateOf(0.0) }
    var workerCount by remember { mutableIntStateOf(1) }
    var hoWorkerIds by remember { mutableStateOf<List<Int>>(emptyList()) }
    var lamChung by remember { mutableStateOf(false) }

    // Secondary job
    var showSecondaryDialog by remember { mutableStateOf(false) }
    var secondaryJobData by remember { mutableStateOf<SecondaryJobData?>(null) }

    LaunchedEffect(workerId, gardenOwnerId, selectedDate, jobType) {
        secondaryJobData = if (workerId != null && gardenOwnerId != null && jobType != null) {
            getSecondaryJob(prefs, workerId, gardenOwnerId, selectedDate, jobType)
        } else {
            null
        }
    }

    // Dialogs & auto-save state
    var colToDelete by remember { mutableStateOf<Int?>(null) }
    var showDeleteColConfirm by remember { mutableStateOf(false) }
    var showEraseConfirm by remember { mutableStateOf(false) }
    var dupWarn by remember { mutableStateOf<TodayDupWarnState?>(null) }
    var pendingNewColFocus by remember { mutableStateOf<Int?>(null) }
    var didUserEdit by remember { mutableStateOf(false) }
    var didSaoEdit by remember { mutableStateOf(false) }
    var didHoEdit by remember { mutableStateOf(false) }
    var autoSaveStatus by remember { mutableStateOf("idle") }
    var autoSaveJob by remember { mutableStateOf<Job?>(null) }
    var hoLastTap by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var hoToast by remember { mutableStateOf<String?>(null) }

    var showPinVerify by remember { mutableStateOf(false) }
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun requirePin(action: () -> Unit) {
        if (hasPin(prefs)) {
            pendingPinAction = action
            showPinVerify = true
        } else {
            action()
        }
    }

    // Session restore for bao / san_luong_kg
    LaunchedEffect(isCustomJob, jobType, calcType, selectedDate) {
        if (!isCustomJob || jobType == null || calcType == null) return@LaunchedEffect
        if (calcType == "bao" || calcType == "san_luong_kg") {
            val session = loadHoSession(prefs, jobType, selectedDate, calcType)
            val savedLc = loadLamChung(prefs, jobType, selectedDate, calcType)
            val lc = savedLc ?: if (!session.workerIds.isNullOrEmpty() && session.gardenId != null) {
                loadKhoanExtra(prefs, jobType, session.workerIds[0], session.gardenId, selectedDate, calcType).lamChung ?: false
            } else {
                false
            }
            val sessionIds = session.workerIds.orEmpty().filter { it > 0 }
            val ids = when {
                lc && sessionIds.size > 1 -> sessionIds
                sessionIds.isNotEmpty() -> listOf(sessionIds[0])
                workerId != null -> listOf(workerId)
                else -> emptyList()
            }
            hoWorkerIds = ids
            if (ids.isNotEmpty()) {
                appState.setWorkerId(ids[0])
                workerCount = ids.size
            }
            if (session.gardenId != null) appState.setGardenOwnerId(session.gardenId)
            lamChung = lc
            if (ids.isNotEmpty()) {
                val c = loadHoCount(prefs, jobType, selectedDate, ids, calcType)
                holeCount = c.holeCount ?: 0.0
                pricePerHole = c.pricePerHole ?: 0.0
            }
        } else if (calcType == "ho") {
            val session = loadHoSession(prefs, jobType, selectedDate, calcType)
            val ids = session.workerIds.orEmpty()
            hoWorkerIds = ids
            if (ids.isNotEmpty()) {
                appState.setWorkerId(ids[0])
                workerCount = ids.size
            }
            if (session.gardenId != null) appState.setGardenOwnerId(session.gardenId)
            val count = loadHoCount(prefs, jobType, selectedDate, ids, calcType)
            holeCount = count.holeCount ?: 0.0
            pricePerHole = count.pricePerHole ?: 0.0
            val savedLc = loadLamChung(prefs, jobType, selectedDate, calcType)
            lamChung = savedLc ?: if (ids.isNotEmpty() && session.gardenId != null) {
                loadKhoanExtra(prefs, jobType, ids[0], session.gardenId, selectedDate, calcType).lamChung ?: false
            } else {
                false
            }
            if (ids.isNotEmpty() && session.gardenId != null && (count.holeCount ?: 0.0) > 0.0) {
                saveKhoanExtra(prefs, jobType, ids[0], session.gardenId, selectedDate, KhoanExtraData(holeCount = count.holeCount ?: 0.0, pricePerHole = count.pricePerHole ?: 0.0, workerCount = ids.size.coerceAtLeast(1)), calcType)
            }
        }
    }

    // Sync workerId -> hoWorkerIds for bao / san_luong_kg
    LaunchedEffect(workerId) {
        if (!isCustomJob || jobType == null || (calcType != "bao" && calcType != "san_luong_kg") || workerId == null) return@LaunchedEffect
        if (hoWorkerIds.firstOrNull() == workerId) return@LaunchedEffect
        val savedLc = loadLamChung(prefs, jobType, selectedDate, calcType)
        val savedSession = loadHoSession(prefs, jobType, selectedDate, calcType)
        val sessionIds = savedSession.workerIds.orEmpty()
        if (savedLc == true && sessionIds.size > 1 && workerId in sessionIds) return@LaunchedEffect
        val newIds = listOf(workerId)
        hoWorkerIds = newIds
        workerCount = 1
        val c = loadHoCount(prefs, jobType, selectedDate, newIds, calcType)
        holeCount = c.holeCount ?: 0.0
        pricePerHole = c.pricePerHole ?: 0.0
        if (savedLc != null) lamChung = savedLc
        didHoEdit = false
        saveHoSession(prefs, jobType, selectedDate, HoSession(workerIds = newIds, gardenId = gardenOwnerId), calcType)
    }

    // Restore sao_hecta & kg extra data
    LaunchedEffect(isCustomJob, jobType, calcType, workerId, gardenOwnerId, selectedDate) {
        if (!isCustomJob || jobType == null || calcType == "ho" || calcType == "bao" || calcType == "san_luong_kg" || workerId == null || gardenOwnerId == null) return@LaunchedEffect
        val extra = loadKhoanExtra(prefs, jobType, workerId, gardenOwnerId, selectedDate, calcType)
        holeCount = extra.holeCount ?: 0.0
        pricePerHole = extra.pricePerHole ?: 0.0
        areaValue = extra.areaValue ?: 0.0
        pricePerArea = extra.pricePerArea ?: 0.0
        workerCount = extra.workerCount ?: 1
    }

    // Sync kg grid when record/date changes
    LaunchedEffect(todayRecord?.id, selectedDate) {
        didUserEdit = false
        didSaoEdit = false
        didHoEdit = false
        autoSaveJob?.cancel()
        autoSaveStatus = "idle"
        pendingBagWeight = null
        focusedCell = null
        if (todayRecord != null) {
            val nextCols = todayRecord.columns
            val nextCellBags = normalizeColCellBags(nextCols, todayRecord.colCellBags)
            columns = nextCols
            colCellBags = nextCellBags
            colBags = computeColBagsFromCells(nextCols, nextCellBags)
        } else {
            columns = listOf(List(5) { 0.0 })
            colCellBags = listOf(List(5) { 1.0 })
            colBags = listOf(0.0)
        }
        showIncome = false
    }

    val customJobsList = remember(prefs, calcTypeVersion) { getTodayCustomJobList(prefs) }
    val allJobTypes = remember(customJobsList, t) {
        listOf("hai_ca_phe" to t("job_hai_ca_phe"), "hai_tieu" to t("job_hai_tieu")) +
            customJobsList.map { it.key to it.label } +
            listOf("lam_cong" to t("job_lam_cong"))
    }

    val isKgBasedMode = !(isCustomJob && (calcType == "ho" || calcType == "bao" || calcType == "san_luong_kg" || calcType == "sao_hecta"))
    val activeDayPrice: Double? = if (isKgBasedMode && (todayRecord?.pricePerKg ?: 0.0) > 0.0) {
        todayRecord?.pricePerKg
    } else {
        selectedPrice
    }

    // Cross-job conflict warning
    val crossJobConflict = remember(allWorkerRecords, selectedDate, jobType, workerId, gardenOwnerId, allJobTypes, prefs) {
        if (workerId == null) return@remember null
        if (jobType == "hai_ca_phe" || jobType == "hai_tieu") {
            val uid = prefs.getString("pephan_current_uid", null)?.takeIf { it.isNotEmpty() } ?: "guest"
            val gid = gardenOwnerId?.toString() ?: "none"
            val legacyObj = runCatching { JSONObject(prefs.getString(workerKeys.lcAttendance(uid, workerId.toString(), gid), "{}") ?: "{}") }.getOrNull()
            val sepObj = runCatching { JSONObject(prefs.getString(workerKeys.haiNgayAttendance(uid, workerId.toString(), gid, jobType), "{}") ?: "{}") }.getOrNull()
            val entry = sepObj?.optJSONObject(selectedDate) ?: legacyObj?.optJSONObject(selectedDate)
            if (entry != null && entry.optString("status") == "worked" && entry.optString("jobType") == jobType) {
                val baseLabel = allJobTypes.find { it.first == jobType }?.second ?: jobType
                return@remember "$baseLabel – ${t("badge_hai_ngay")}"
            }
        }
        val conflict = allWorkerRecords.find { r ->
            r.date == selectedDate &&
                r.gardenOwnerId == gardenOwnerId &&
                r.jobType != null &&
                r.jobType != (jobType ?: "hai_ca_phe") &&
                (r.totalKg > 0.0 || r.columns.flatten().sum() > 0.0)
        } ?: return@remember null
        val cjt = conflict.jobType ?: "hai_ca_phe"
        val baseLabel = allJobTypes.find { it.first == cjt }?.second
            ?: when (cjt) {
                "lam_cong" -> t("job_lam_cong")
                "hai_tieu" -> t("job_hai_tieu")
                else -> t("job_hai_ca_phe")
            }
        if (cjt == "hai_ca_phe" || cjt == "hai_tieu") "$baseLabel – ${t("badge_hai_khoan")}" else baseLabel
    }

    // Auto-save kg mode
    LaunchedEffect(columns, colBags, colCellBags) {
        if (!didUserEdit) return@LaunchedEffect
        autoSaveJob?.cancel()
        autoSaveStatus = "saving"
        val wid = workerId
        val gid = gardenOwnerId
        val date = selectedDate
        val jt = jobType
        val ct = calcType
        val rec = todayRecord
        val cols = columns
        val cellBags = colCellBags
        val priceSnap = activeDayPrice?.takeIf { it > 0.0 }
        autoSaveJob = scope.launch {
            delay(800)
            if (wid == null || gid == null) {
                autoSaveStatus = "idle"
                return@launch
            }
            val normCellBags = normalizeColCellBags(cols, cellBags)
            val computedBags = computeColBagsFromCells(cols, normCellBags)
            if (rec != null) {
                localData.updateRecord(
                    rec.id,
                    RecordInput(
                        workerId = wid,
                        gardenOwnerId = gid,
                        date = date,
                        columns = cols,
                        colBags = computedBags,
                        hasColBags = true,
                        colCellBags = normCellBags,
                        hasColCellBags = true,
                        jobType = jt,
                        hasJobType = jt != null,
                        calcType = ct,
                        hasCalcType = ct != null,
                        pricePerKg = priceSnap,
                    ),
                )
                val existingPartners = getRecordPartnerIds(rec)
                if (existingPartners.isNotEmpty()) {
                    localData.setDayCoopWorkers(wid, gid, date, jt, ct, existingPartners, priceSnap)
                }
                if (cols.flatten().sum() > 0.0) {
                    PephanNotificationScheduler.scheduleHaiKhoanRankingAfter30Min(context, date, jt, gid)
                }
            } else {
                val total = cols.flatten().sum()
                if (total == 0.0) {
                    autoSaveStatus = "idle"
                    return@launch
                }
                val conflict = allWorkerRecords.find { r ->
                    r.date == date && r.gardenOwnerId == gid && r.jobType != null && r.jobType != (jt ?: "hai_ca_phe")
                }
                if (conflict != null) {
                    val cjt = conflict.jobType ?: "hai_ca_phe"
                    val label = getTodayCustomJobList(prefs).find { it.key == cjt }?.label
                        ?: when (cjt) {
                            "lam_cong" -> t("job_lam_cong")
                            "hai_tieu" -> t("job_hai_tieu")
                            else -> t("job_hai_ca_phe")
                        }
                    dupWarn = TodayDupWarnState(date, label) {
                        localData.upsertRecord(
                            RecordInput(
                                workerId = wid,
                                gardenOwnerId = gid,
                                date = date,
                                columns = cols,
                                colBags = computedBags,
                                hasColBags = true,
                                colCellBags = normCellBags,
                                hasColCellBags = true,
                                jobType = jt,
                                hasJobType = jt != null,
                                calcType = ct,
                                hasCalcType = ct != null,
                                pricePerKg = priceSnap,
                            ),
                        )
                        PephanNotificationScheduler.scheduleHaiKhoanRankingAfter30Min(context, date, jt, gid)
                        autoSaveStatus = "saved"
                        scope.launch { delay(2000); autoSaveStatus = "idle" }
                    }
                    autoSaveStatus = "idle"
                    return@launch
                }
                localData.upsertRecord(
                    RecordInput(
                        workerId = wid,
                        gardenOwnerId = gid,
                        date = date,
                        columns = cols,
                        colBags = computedBags,
                        hasColBags = true,
                        colCellBags = normCellBags,
                        hasColCellBags = true,
                        jobType = jt,
                        hasJobType = jt != null,
                        calcType = ct,
                        hasCalcType = ct != null,
                        pricePerKg = priceSnap,
                    ),
                )
                PephanNotificationScheduler.scheduleHaiKhoanRankingAfter30Min(context, date, jt, gid)
            }
            autoSaveStatus = "saved"
            delay(2000)
            autoSaveStatus = "idle"
        }
    }

    // Auto-save sao_hecta mode
    LaunchedEffect(areaValue, areaUnit, pricePerArea, workerCount) {
        if (!didSaoEdit) return@LaunchedEffect
        autoSaveJob?.cancel()
        autoSaveStatus = "saving"
        val wid = workerId
        val gid = gardenOwnerId
        val date = selectedDate
        val jt = jobType
        val ct = calcType
        val rec = todayRecord
        val av = areaValue
        val pa = pricePerArea
        val wc = workerCount
        autoSaveJob = scope.launch {
            delay(800)
            if (wid == null || gid == null || jt == null) {
                autoSaveStatus = "idle"
                return@launch
            }
            saveKhoanExtra(prefs, jt, wid, gid, date, KhoanExtraData(areaValue = av, pricePerArea = pa, workerCount = wc), ct)
            val cols = listOf(listOf(av))
            if (rec != null) {
                localData.updateRecord(rec.id, RecordInput(wid, gid, date, cols, jobType = jt, hasJobType = true, calcType = ct, hasCalcType = ct != null))
            } else if (av == 0.0) {
                autoSaveStatus = "idle"
                return@launch
            } else {
                localData.upsertRecord(RecordInput(wid, gid, date, cols, jobType = jt, hasJobType = true, calcType = ct, hasCalcType = ct != null))
            }
            autoSaveStatus = "saved"
            delay(2000)
            autoSaveStatus = "idle"
        }
    }

    // Auto-save ho / bao / san_luong_kg modes
    LaunchedEffect(holeCount, pricePerHole, workerCount) {
        if (!didHoEdit) return@LaunchedEffect
        autoSaveJob?.cancel()
        autoSaveStatus = "saving"
        val editedJt = jobType
        val wid = workerId
        val gid = gardenOwnerId
        val date = selectedDate
        val ct = calcType
        val hc = holeCount
        val pph = pricePerHole
        val hwids = hoWorkerIds
        val lc = lamChung
        autoSaveJob = scope.launch {
            delay(800)
            if (editedJt == null || editedJt != jobType || wid == null || gid == null) {
                autoSaveStatus = "idle"
                return@launch
            }
            saveHoSession(prefs, editedJt, date, HoSession(workerIds = hwids, gardenId = gid), ct)
            saveHoCount(prefs, editedJt, date, hwids, HoCount(holeCount = hc, pricePerHole = pph), ct)
            val wc = hwids.size.coerceAtLeast(1)
            saveKhoanExtra(prefs, editedJt, wid, gid, date, KhoanExtraData(holeCount = hc, pricePerHole = pph, workerCount = wc, lamChung = lc), ct)
            saveLamChung(prefs, editedJt, date, lc, ct)
            hwids.filter { it != wid }.forEach { coId ->
                saveKhoanExtra(prefs, editedJt, coId, gid, date, KhoanExtraData(holeCount = hc, pricePerHole = pph, workerCount = wc, lamChung = true), ct)
                localData.upsertRecord(RecordInput(coId, gid, date, listOf(listOf(hc)), jobType = editedJt, hasJobType = true, calcType = ct, hasCalcType = ct != null))
            }
            if (hc == 0.0) {
                autoSaveStatus = "idle"
                return@launch
            }
            localData.upsertRecord(RecordInput(wid, gid, date, listOf(listOf(hc)), jobType = editedJt, hasJobType = true, calcType = ct, hasCalcType = ct != null))
            autoSaveStatus = "saved"
            delay(2000)
            autoSaveStatus = "idle"
        }
    }

    fun getNextEmptyCell(cols: List<List<Double>>, preferredCol: Int?): Pair<Int, Int>? {
        val startCol = if (preferredCol != null && preferredCol in cols.indices) preferredCol else cols.lastIndex
        val order = listOf(startCol) + cols.indices.filter { it != startCol }
        for (c in order) {
            val r = cols[c].indexOfFirst { it <= 0.0 }
            if (r != -1) return c to r
        }
        return null
    }

    val pendingTarget = if (pendingBagWeight != null) getNextEmptyCell(columns, focusedCell?.first) else null

    fun addColumn() {
        if (workerId == null || gardenOwnerId == null) {
            validationMsg = t(if (workerId == null) (if (isCustomJob) "val_need_worker_khoan" else "val_need_worker_hai") else "val_need_garden")
            return
        }
        didUserEdit = true
        pendingNewColFocus = columns.size
        val nextCols = columns + listOf(List(5) { 0.0 })
        val nextCellBags = normalizeColCellBags(columns, colCellBags) + listOf(List(5) { 1.0 })
        val nextColBags = normalizeColBags(columns.size, colBags) + listOf(0.0)
        columns = nextCols
        colCellBags = nextCellBags
        colBags = nextColBags
    }

    fun deleteColumn(idx: Int) {
        if (columns.size <= 1 || workerId == null || gardenOwnerId == null) return
        didUserEdit = true
        columns = columns.filterIndexed { i, _ -> i != idx }
        colCellBags = normalizeColCellBags(columns, colCellBags).filterIndexed { i, _ -> i != idx }
        colBags = normalizeColBags(columns.size, colBags).filterIndexed { i, _ -> i != idx }
    }

    fun updateCell(colIdx: Int, rowIdx: Int, value: Double) {
        if (workerId == null || gardenOwnerId == null) {
            validationMsg = t(if (workerId == null) (if (isCustomJob) "val_need_worker_khoan" else "val_need_worker_hai") else "val_need_garden")
            return
        }
        didUserEdit = true
        val prevVal = columns.getOrNull(colIdx)?.getOrNull(rowIdx) ?: 0.0
        val nextVal = if (!value.isFinite() || value < 0.0) 0.0 else value
        val newCols = columns.mapIndexed { ci, col ->
            if (ci == colIdx) col.mapIndexed { ri, v -> if (ri == rowIdx) nextVal else v } else col
        }
        val nextCellBags = normalizeColCellBags(newCols, colCellBags).mapIndexed { ci, col ->
            if (ci == colIdx) {
                col.mapIndexed { ri, w ->
                    if (ri == rowIdx) {
                        when {
                            nextVal > 0.0 && prevVal <= 0.0 && pendingBagWeight != null -> pendingBagWeight!!
                            nextVal <= 0.0 -> 1.0
                            else -> w
                        }
                    } else w
                }
            } else col
        }
        if (nextVal > 0.0 && prevVal <= 0.0 && pendingBagWeight != null) pendingBagWeight = null
        columns = newCols
        colCellBags = nextCellBags
        colBags = computeColBagsFromCells(newCols, nextCellBags)
    }

    fun setCellBagWeight(colIdx: Int, rowIdx: Int, weight: Double) {
        if (workerId == null || gardenOwnerId == null) {
            validationMsg = t(if (workerId == null) (if (isCustomJob) "val_need_worker_khoan" else "val_need_worker_hai") else "val_need_garden")
            return
        }
        val cellKg = columns.getOrNull(colIdx)?.getOrNull(rowIdx) ?: 0.0
        if (cellKg <= 0.0) {
            pendingBagWeight = if (weight == 1.0) null else weight
            return
        }
        didUserEdit = true
        val norm = normalizeBagValue(weight).let { if (it > 0.0) it else 1.0 }
        val nextCellBags = normalizeColCellBags(columns, colCellBags).mapIndexed { ci, col ->
            if (ci == colIdx) col.mapIndexed { ri, w -> if (ri == rowIdx) norm else w } else col
        }
        colCellBags = nextCellBags
        colBags = computeColBagsFromCells(columns, nextCellBags)
    }

    fun handleSelectPrice(newPrice: Double) {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val isEditingPastRecord = todayRecord != null && selectedDate < todayStr
        if (workerId != null && selectedPrice != null && selectedPrice > 0.0 && selectedPrice != newPrice) {
            localData.snapshotLegacyRecordPrices(workerId, selectedPrice, todayRecord?.id)
        }
        if (!isEditingPastRecord) {
            appState.setSelectedPrice(newPrice)
        }
        if (todayRecord != null && isKgBasedMode) {
            val normCellBags = normalizeColCellBags(todayRecord.columns, todayRecord.colCellBags)
            val computedBags = computeColBagsFromCells(todayRecord.columns, normCellBags)
            localData.updateRecord(
                todayRecord.id,
                RecordInput(
                    workerId = todayRecord.workerId,
                    gardenOwnerId = todayRecord.gardenOwnerId,
                    date = todayRecord.date,
                    columns = todayRecord.columns,
                    colBags = computedBags,
                    hasColBags = true,
                    colCellBags = normCellBags,
                    hasColCellBags = true,
                    jobType = todayRecord.jobType,
                    hasJobType = todayRecord.jobType != null,
                    calcType = todayRecord.calcType,
                    hasCalcType = todayRecord.calcType != null,
                    pricePerKg = newPrice,
                ),
            )
            val partners = getRecordPartnerIds(todayRecord)
            if (partners.isNotEmpty()) {
                localData.setDayCoopWorkers(todayRecord.workerId, todayRecord.gardenOwnerId, todayRecord.date, todayRecord.jobType, todayRecord.calcType, partners, newPrice)
            }
        }
    }

    fun formattedDate(): String = try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDate.take(10))
        if (d != null) "${getDayName(d, t)}, ${SimpleDateFormat("dd/MM/yyyy", Locale.US).format(d)}"
        else selectedDate
    } catch (_: Throwable) {
        selectedDate
    }

    val dailyTotal = columns.sumOf { col -> col.sum() }
    val computedColBags = computeColBagsFromCells(columns, colCellBags)
    val dailyTotalBags = computeTotalBags(computedColBags)
    val displayDailyTotalBags = if (pendingTarget != null && pendingBagWeight != null) {
        ((dailyTotalBags + pendingBagWeight!!) * 100.0).roundToLong() / 100.0
    } else {
        dailyTotalBags
    }
    val priceOptions = when (jobType) {
        "hai_tieu" -> PRICES_TIEU
        "hai_ca_phe" -> PRICES_CA_PHE
        else -> PRICES_CUSTOM
    }
    val secTotalKg = secondaryJobData?.let { calcSecondaryTotal(it.columns) } ?: 0.0
    val secIncome = if (secondaryJobData?.price != null) secTotalKg * (secondaryJobData?.price ?: 0.0) * 1000.0 else 0.0
    val coopPartnerIds = if (todayRecord != null) getRecordPartnerIds(todayRecord) else emptyList()
    val coopCount = if (todayRecord != null) getRecordCoopCount(todayRecord) else 1
    val coopPartnerNames = coopPartnerIds.mapNotNull { id -> workers.find { it.id == id }?.name }
    val grossRawIncome = dailyTotal * getRecordPrice(todayRecord, selectedPrice) * 1000.0
    val rawIncome = (grossRawIncome / coopCount).roundToLong()
    val combinedIncome = rawIncome + secIncome.roundToLong()
    val displayIncome = if (divideBy != null) (combinedIncome.toDouble() / divideBy!!).roundToLong() else combinedIncome
    val jobLabel = getTodayJobLabel(prefs, jobType, t)
    val missingInfo = workerId == null || gardenOwnerId == null

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 142.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Job type + Mode + Price/Date row (locked on one row, full text visible)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = t("hint_switch_job"),
                        color = CN.secondary,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                        maxLines = 2,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 38.dp)
                            .themeSurface(RoundedCornerShape(19.dp), elevation = 5.dp)
                            .clickable { showJobDialog = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        when (jobType) {
                            "hai_ca_phe" -> IcoCaPheLogo(size = 15.dp, tint = CN.ink)
                            "hai_tieu" -> IcoTieuLogo(size = 15.dp, tint = CN.ink)
                            else -> IcoLeaf(size = 14.dp, tint = CN.ink)
                        }
                        Text(
                            text = jobLabel,
                            color = CN.ink,
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CN.fontRounded,
                            maxLines = 2,
                            modifier = Modifier.weight(1f),
                        )
                        TodayLucideChevronRight(size = 12.dp, color = CN.tertiary)
                    }
                }

                if (!isCustomJob && onToggleMode != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = t("hint_switch_mode"),
                            color = CN.secondary,
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                        Row(
                            modifier = Modifier
                                .height(38.dp)
                                .nookElevatedSurface(CircleShape, CN.well, elevation = 5.dp)
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (haiMode != "ngay") CN.ink else Color.Transparent)
                                    .clickable { if (haiMode == "ngay") onToggleMode() }
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                IcoBox(size = 14.dp, tint = if (haiMode != "ngay") CN.surface else CN.tertiary)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (haiMode == "ngay") CN.ink else Color.Transparent)
                                    .clickable { if (haiMode != "ngay") onToggleMode() }
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                IconLich(size = 14.dp, tint = if (haiMode == "ngay") CN.surface else CN.tertiary)
                            }
                        }
                    }
                }

                if (!(isCustomJob && (calcType == "sao_hecta" || calcType == "ho" || calcType == "bao" || calcType == "san_luong_kg"))) {
                    Column(
                        modifier = Modifier.weight(1.18f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = t("hint_select_price"),
                            color = CN.secondary,
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 38.dp)
                                .nookElevatedSurface(
                                    shape = RoundedCornerShape(19.dp),
                                    backgroundColor = if (activeDayPrice == null) CN.accentSoft else CN.ink,
                                    elevation = 5.dp,
                                    borderColor = if (activeDayPrice == null) CN.accent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.18f),
                                )
                                .clickable { showPriceDialog = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        ) {
                            val fg = if (activeDayPrice == null) CN.accent else CN.surface
                            IcoDollar(size = 13.dp, tint = fg)
                            Text(
                                text = if (activeDayPrice == null) t("price_placeholder") else "${com.yjorimhdok.pephan.pages.today.formatTodayNum(activeDayPrice)} ${t("price_unit")}",
                                color = fg,
                                fontSize = 11.5.sp,
                                lineHeight = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            TodayLucideChevronDown(size = 11.dp, color = fg)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .themeSurface(RoundedCornerShape(19.dp), elevation = 5.dp)
                            .clickable { showDatePicker = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    ) {
                        IconHomNay(size = 13.dp, tint = CN.ink)
                        Text(
                            text = formattedDate(),
                            color = CN.ink,
                            fontSize = 11.5.sp,
                            lineHeight = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CN.fontRounded,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }
            }

            // Missing worker/garden warning
            if (missingInfo && !(isCustomJob && (calcType == "ho" || calcType == "bao" || calcType == "san_luong_kg"))) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .nookElevatedSurface(
                            shape = RoundedCornerShape(22.dp),
                            backgroundColor = CN.accentSoft,
                            elevation = 4.dp,
                            borderColor = CN.accent.copy(alpha = 0.30f),
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PephanLogoMark(size = 20.dp, variant = PephanLogoVariant.Dark)
                    Text(
                        text = if (workerId == null) t(if (isCustomJob) "warn_need_worker_khoan" else "warn_need_worker_hai") else t("warn_need_garden"),
                        color = CN.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = CN.fontBody,
                    )
                }
            }

            // Cross-job conflict warning
            if (crossJobConflict != null && !missingInfo) {
                val dayNum = selectedDate.split("-").getOrNull(2)?.toIntOrNull() ?: 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .nookElevatedSurface(
                            shape = RoundedCornerShape(22.dp),
                            backgroundColor = CN.accentSoft,
                            elevation = 4.dp,
                            borderColor = CN.accent.copy(alpha = 0.30f),
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PephanLogoMark(size = 20.dp, variant = PephanLogoVariant.Dark)
                    Text(
                        text = buildAnnotatedString {
                            append("${t("day_num")} $dayNum ${t("dup_warn_body_mid")} ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(crossJobConflict) }
                        },
                        color = CN.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = CN.fontBody,
                    )
                }
            }

            // Secondary job row
            if (!isCustomJob && jobType != "lam_cong" && workerId != null && gardenOwnerId != null) {
                val hasSec = secondaryJobData != null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (hasSec) {
                                Modifier.nookElevatedSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    backgroundColor = CN.ink,
                                    elevation = 5.dp,
                                    borderColor = Color.White.copy(alpha = 0.18f),
                                )
                            } else {
                                Modifier.themeSurface(RoundedCornerShape(22.dp), elevation = 5.dp)
                            },
                        )
                        .clickable { showSecondaryDialog = true }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (hasSec) {
                        val sec = secondaryJobData!!
                        IcoKetHop(size = 16.dp, tint = CN.surface)
                        Text(t("secondary_job_edit"), color = CN.surface, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                        Text(
                            text = sec.name?.takeIf { it.isNotEmpty() } ?: getTodayJobLabel(prefs, sec.jobType, t),
                            color = CN.surface.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${com.yjorimhdok.pephan.pages.today.formatTodayNum(calcSecondaryTotal(sec.columns))} kg",
                            color = CN.accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                    } else {
                        IcoKetHop(size = 16.dp, tint = CN.secondary)
                        Text(t("secondary_job_add"), color = CN.secondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontRounded, modifier = Modifier.weight(1f))
                        TodayLucidePlus(size = 16.dp, color = CN.ink, strokeWidth = 2.2f)
                    }
                }
            }

            // Date selector card (kg mode)
            if (!(isCustomJob && (calcType == "ho" || calcType == "sao_hecta" || calcType == "bao" || calcType == "san_luong_kg"))) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .themeSurface(RoundedCornerShape(24.dp), elevation = 6.dp)
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .nookElevatedSurface(CircleShape, CN.well, elevation = 3.dp, showTopLip = false),
                        contentAlignment = Alignment.Center,
                    ) {
                        IconHomNay(size = 16.dp, tint = CN.ink)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = formattedDate(),
                        color = CN.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        modifier = Modifier.weight(1f),
                    )
                    TodayLucideChevronRight(size = 16.dp, color = CN.tertiary)
                }
            }

            // Main Entry Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(RoundedCornerShape(30.dp), elevation = 7.dp),
            ) {
                // Card header row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left title / calc-type badge
                    val badgeLabel = when {
                        isCustomJob && calcType == "ho" -> t("calc_type_label_ho")
                        isCustomJob && calcType == "bao" -> t("calc_type_label_bao")
                        isCustomJob && calcType == "san_luong_kg" -> t("calc_type_label_sl_kg")
                        isCustomJob && calcType == "sao_hecta" -> t("calc_type_label_sao")
                        isCustomJob && calcType == "kg" -> t("calc_type_label_kg")
                        else -> null
                    }
                    if (badgeLabel != null) {
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .nookElevatedSurface(CircleShape, CN.well, elevation = 3.dp)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(badgeLabel, color = CN.ink, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded, maxLines = 1)
                        }
                    } else {
                        Box(
                            modifier = Modifier.height(28.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = t(if (isCustomJob) "kg_total_label_khoan" else "kg_total_label"),
                                color = CN.ink,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                            )
                        }
                    }

                    // Middle audio & bag cluster
                    if (!isCustomJob || calcType == "kg") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .nookElevatedSurface(
                                        shape = CircleShape,
                                        backgroundColor = if (displayDailyTotalBags > 0.0) CN.accentSoft else CN.well,
                                        elevation = 3.dp,
                                        borderColor = if (displayDailyTotalBags > 0.0) CN.accent.copy(alpha = 0.28f) else null,
                                    )
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${formatBagCount(displayDailyTotalBags)} ${t("bao_unit")}",
                                    color = if (displayDailyTotalBags > 0.0) CN.accent else CN.secondary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                            if (todayRecord?.fromScan == true) {
                                Box(
                                    modifier = Modifier
                                        .height(24.dp)
                                        .nookElevatedSurface(CircleShape, CN.well, elevation = 2.dp, showTopLip = false)
                                        .padding(horizontal = 7.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("from_scan_badge"),
                                        color = CN.ink,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                    )
                                }
                            }
                            // Split read-nums / reread button
                            val isActiveBorder = readNumbersMode || readingScope == "all"
                            Row(
                                modifier = Modifier
                                    .height(28.dp)
                                    .nookElevatedSurface(
                                        shape = CircleShape,
                                        backgroundColor = CN.well,
                                        elevation = 3.dp,
                                        borderColor = if (isActiveBorder) CN.accent else null,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(28.dp)
                                        .background(if (readNumbersMode) CN.accent else Color.Transparent)
                                        .clickable {
                                            val next = !readNumbersMode
                                            readNumbersMode = next
                                            if (!next) stopAllReading()
                                        }
                                        .padding(start = 6.dp, end = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    val iconTint = if (readNumbersMode) Color.White else CN.secondary
                                    if (readNumbersMode) IcoVolumeOn(size = 13.dp, tint = iconTint) else IcoVolumeOff(size = 13.dp, tint = iconTint)
                                    Text(t("read_nums_btn"), color = iconTint, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, fontFamily = CN.fontRounded, maxLines = 1)
                                }
                                Box(modifier = Modifier.width(1.dp).height(16.dp).background(if (readNumbersMode && readingScope == "all") Color.White.copy(alpha = 0.35f) else CN.hairline))
                                Box(
                                    modifier = Modifier
                                        .height(28.dp)
                                        .background(
                                            when {
                                                readingScope == "all" -> CN.accent
                                                readNumbersMode -> CN.accentSoft
                                                else -> Color.Transparent
                                            },
                                        )
                                        .clickable { handleToggleRereadAll() }
                                        .padding(horizontal = 5.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (readingScope == "all") {
                                        TodayLucideSquareFill(size = 10.dp, color = Color.White)
                                    } else {
                                        TodayLucideRotateCcw(size = 11.dp, color = if (readNumbersMode) CN.accent else CN.secondary)
                                    }
                                }
                            }
                            // Audio settings button (pulled close to read button, no top label)
                            Box(modifier = Modifier.size(28.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .nookElevatedSurface(
                                            shape = CircleShape,
                                            backgroundColor = if (showTodayAudioSettings) CN.ink else CN.well,
                                            elevation = 3.dp,
                                            borderColor = if (showTodayAudioSettings) Color.White.copy(alpha = 0.18f) else null,
                                            showTopLip = false,
                                        )
                                        .clickable { showTodayAudioSettings = !showTodayAudioSettings },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    IcoSliders(size = 14.dp, tint = if (showTodayAudioSettings) CN.inkInverse else CN.ink)
                                }
                                if (!showTodayAudioSettings && abs(todaySpeechRate - SPEECH_RATE_DEFAULT) > 0.01) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(CN.accent)
                                            .border(1.5.dp, CN.surface, CircleShape),
                                    )
                                }
                            }
                        }
                    }

                    // Right columns badge + gear menu button (no top label)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (isCustomJob && calcType == null) {
                            Row(
                                modifier = Modifier
                                    .height(28.dp)
                                    .nookElevatedSurface(
                                        shape = CircleShape,
                                        backgroundColor = CN.accentSoft,
                                        elevation = 3.dp,
                                        borderColor = CN.accent.copy(alpha = 0.28f),
                                    )
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                PephanLogoMark(size = 14.dp, variant = PephanLogoVariant.Dark)
                                Text(t("calc_type_choose_btn"), color = CN.accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded, maxLines = 1)
                            }
                        }
                        if (!isCustomJob || calcType == "kg" || calcType == null) {
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .nookElevatedSurface(CircleShape, CN.well, elevation = 3.dp)
                                    .padding(horizontal = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${columns.size} ${t("col_label")}",
                                    color = CN.secondary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .nookElevatedSurface(CircleShape, CN.well, elevation = 3.dp, showTopLip = false)
                                    .clickable { showAdvMenu = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                IcoGear(size = 14.dp, tint = CN.ink)
                            }
                            DropdownMenu(
                                expanded = showAdvMenu,
                                onDismissRequest = { showAdvMenu = false },
                                modifier = Modifier
                                    .width(208.dp)
                                    .background(CN.surface),
                            ) {
                                if (workerId != null && gardenOwnerId != null && jobType != null && haiMode != "ngay") {
                                    KhoanPeriodControls(
                                        prefs = prefs,
                                        recordDates = records.map { it.date },
                                        compact = true,
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), color = CN.hairline)
                                }
                                if (isCustomJob) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                showAdvMenu = false
                                                requirePin { showCalcTypeDialog = true }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        IcoGear(size = 16.dp, tint = CN.ink)
                                        Column {
                                            Text(t("change_calc_type_btn"), color = CN.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                                            if (calcType != null) {
                                                val sub = when (calcType) {
                                                    "ho" -> t("calc_type_label_ho")
                                                    "sao_hecta" -> t("calc_type_label_sao")
                                                    "bao" -> t("calc_type_bao")
                                                    "san_luong_kg" -> t("calc_type_sl_kg")
                                                    else -> t("calc_type_label_kg")
                                                }
                                                Text(sub, color = CN.secondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showAdvMenu = false
                                            showEraseConfirm = true
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    IcoEraser(size = 16.dp, tint = CN.accent)
                                    Text(t("erase_nums"), color = CN.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                                }
                            }
                        }
                    }
                }

                // Audio settings panel
                if (!isCustomJob || calcType == "kg") {
                    TodayAudioSettingsPanel(
                        visible = showTodayAudioSettings,
                        rate = todaySpeechRate,
                        onChangeRate = { next ->
                            todaySpeechRate = SpeechReader.saveSpeechRate(prefs, next, SpeechRateScope.Today)
                        },
                        voiceGender = todayVoiceGender,
                        onChangeVoice = { next ->
                            todayVoiceGender = SpeechReader.saveVoiceGender(prefs, next)
                        },
                        onTestRate = {
                            stopAllReading()
                            SpeechReader.speakSingle(
                                context,
                                prefs,
                                AppTranslations.vi["audio_test_phrase"] ?: "Một, hai, ba",
                                todaySpeechRate,
                                todayVoiceGender,
                            )
                        },
                        t = t,
                    )
                    TodayBagPresetsRow(
                        allBagPresets = allBagPresets,
                        pendingBagWeight = pendingBagWeight,
                        readNumbersMode = readNumbersMode,
                        onToggleWeight = { weight ->
                            if (workerId == null || gardenOwnerId == null) {
                                validationMsg = t(if (workerId == null) (if (isCustomJob) "val_need_worker_khoan" else "val_need_worker_hai") else "val_need_garden")
                            } else {
                                pendingBagWeight = if (pendingBagWeight == weight) null else weight
                            }
                        },
                        onOpenAdd = {
                            newBagDraft = ""
                            bagPresetError = null
                            showAddBagDialog = true
                        },
                        t = t,
                    )
                }

                // Body by calc type
                when {
                    isCustomJob && calcType == null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(CN.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                PephanLogoMark(size = 34.dp, variant = PephanLogoVariant.Dark)
                            }
                            Text(t("calc_type_required"), color = CN.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontBody, textAlign = TextAlign.Center)
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CN.accent)
                                    .clickable { requirePin { showCalcTypeDialog = true } }
                                    .padding(horizontal = 24.dp, vertical = 12.dp),
                            ) {
                                Text(t("calc_type_choose_btn"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                            }
                        }
                    }

                    isCustomJob && (calcType == "ho" || calcType == "bao" || calcType == "san_luong_kg") -> {
                        TodayHoLikeSection(
                            prefs = prefs,
                            calcType = calcType,
                            holeCount = holeCount,
                            pricePerHole = pricePerHole,
                            workers = workers,
                            gardenOwners = gardenOwners,
                            gardenOwnerId = gardenOwnerId,
                            hoWorkerIds = hoWorkerIds,
                            lamChung = lamChung,
                            autoSaveStatus = autoSaveStatus,
                            missingWorkerOrGarden = missingInfo,
                            onHoleCountChange = { v ->
                                if (missingInfo) validationMsg = t(if (workerId == null) "val_need_worker_khoan" else "val_need_garden")
                                else { didHoEdit = true; holeCount = v }
                            },
                            onPriceChange = { v ->
                                if (missingInfo) validationMsg = t(if (workerId == null) "val_need_worker_khoan" else "val_need_garden")
                                else { didHoEdit = true; pricePerHole = v }
                            },
                            onSelectGarden = { gid ->
                                appState.setGardenOwnerId(gid)
                                saveHoSession(prefs, jobType!!, selectedDate, HoSession(hoWorkerIds, gid), calcType)
                                saveHoCount(prefs, jobType, selectedDate, hoWorkerIds, HoCount(holeCount, pricePerHole), calcType)
                                if (hoWorkerIds.isNotEmpty() && holeCount > 0.0) {
                                    saveKhoanExtra(prefs, jobType, hoWorkerIds[0], gid, selectedDate, KhoanExtraData(holeCount = holeCount, pricePerHole = pricePerHole, workerCount = hoWorkerIds.size.coerceAtLeast(1)), calcType)
                                    localData.upsertRecord(RecordInput(hoWorkerIds[0], gid, selectedDate, listOf(listOf(holeCount)), jobType = jobType, hasJobType = true, calcType = calcType, hasCalcType = true))
                                }
                            },
                            onTapWorker = { wid ->
                                val sel = wid in hoWorkerIds
                                val next: List<Int> = if (lamChung) {
                                    val toggled = if (sel) hoWorkerIds.filter { it != wid } else hoWorkerIds + wid
                                    if (toggled.isEmpty()) listOf(wid) else toggled
                                } else {
                                    val now = System.currentTimeMillis()
                                    val last = hoLastTap
                                    val isDouble = last != null && last.first == wid && now - last.second < 350L
                                    hoLastTap = wid to now
                                    if (isDouble) {
                                        val toggled = if (sel) hoWorkerIds.filter { it != wid } else hoWorkerIds + wid
                                        hoToast = when {
                                            toggled.size > 1 -> "Đã chọn tốp ${toggled.size}"
                                            toggled.size == 1 -> "Chỉ 1 người"
                                            else -> "Bỏ chọn"
                                        }
                                        scope.launch { delay(2000); hoToast = null }
                                        toggled
                                    } else {
                                        listOf(wid)
                                    }
                                }
                                val c = loadHoCount(prefs, jobType!!, selectedDate, next, calcType)
                                holeCount = c.holeCount ?: 0.0
                                pricePerHole = c.pricePerHole ?: 0.0
                                didHoEdit = false
                                hoWorkerIds = next
                                appState.setWorkerId(next.firstOrNull())
                                workerCount = next.size.coerceAtLeast(1)
                                saveHoSession(prefs, jobType, selectedDate, HoSession(next, gardenOwnerId), calcType)
                                if (next.isNotEmpty() && gardenOwnerId != null && (c.holeCount ?: 0.0) > 0.0) {
                                    saveKhoanExtra(prefs, jobType, next[0], gardenOwnerId, selectedDate, KhoanExtraData(holeCount = c.holeCount ?: 0.0, pricePerHole = c.pricePerHole ?: 0.0, workerCount = next.size.coerceAtLeast(1)), calcType)
                                    localData.upsertRecord(RecordInput(next[0], gardenOwnerId, selectedDate, listOf(listOf(c.holeCount ?: 0.0)), jobType = jobType, hasJobType = true))
                                }
                            },
                            onToggleLamChung = {
                                val next = !lamChung
                                lamChung = next
                                if (jobType != null) {
                                    saveLamChung(prefs, jobType, selectedDate, next, calcType)
                                    if (hoWorkerIds.isNotEmpty() && gardenOwnerId != null) {
                                        saveKhoanExtra(prefs, jobType, hoWorkerIds[0], gardenOwnerId, selectedDate, KhoanExtraData(lamChung = next), calcType)
                                        saveHoSession(prefs, jobType, selectedDate, HoSession(hoWorkerIds, gardenOwnerId), calcType)
                                    }
                                }
                            },
                            t = t,
                        )
                    }

                    isCustomJob && calcType == "sao_hecta" -> {
                        TodaySaoHectaSection(
                            areaValue = areaValue,
                            areaUnit = areaUnit,
                            pricePerArea = pricePerArea,
                            workerCount = workerCount,
                            autoSaveStatus = autoSaveStatus,
                            missingWorkerOrGarden = missingInfo,
                            onAreaChange = { v ->
                                if (missingInfo) validationMsg = t(if (workerId == null) "val_need_worker_khoan" else "val_need_garden")
                                else { didSaoEdit = true; areaValue = v }
                            },
                            onUnitChange = { u -> if (!missingInfo) { didSaoEdit = true; areaUnit = u } },
                            onPriceChange = { v ->
                                if (missingInfo) validationMsg = t(if (workerId == null) "val_need_worker_khoan" else "val_need_garden")
                                else { didSaoEdit = true; pricePerArea = v }
                            },
                            onWorkerCountChange = { wc -> if (!missingInfo) { didSaoEdit = true; workerCount = wc } },
                            t = t,
                        )
                    }

                    else -> {
                        TodayKgGridSection(
                            columns = columns,
                            colCellBags = colCellBags,
                            pendingBagWeight = pendingBagWeight,
                            pendingTarget = pendingTarget,
                            colToDelete = colToDelete,
                            readingScope = readingScope,
                            speakingCellKey = speakingCellKey,
                            swipeHighlightKeys = swipeHighlightKeys,
                            readNumbersMode = readNumbersMode,
                            dailyTotal = dailyTotal,
                            dailyTotalBags = dailyTotalBags,
                            secondaryJobData = secondaryJobData,
                            secTotalKg = secTotalKg,
                            secIncome = secIncome,
                            coopCount = coopCount,
                            coopPartnerNames = coopPartnerNames,
                            grossRawIncome = grossRawIncome,
                            displayIncome = displayIncome,
                            activeDayPrice = activeDayPrice,
                            showIncome = showIncome,
                            divideBy = divideBy,
                            autoSaveStatus = autoSaveStatus,
                            missingWorkerOrGarden = missingInfo,
                            pendingNewColFocus = pendingNewColFocus,
                            onClearPendingNewColFocus = { pendingNewColFocus = null },
                            onUpdateCell = ::updateCell,
                            onAddColumn = ::addColumn,
                            onRequestDeleteCol = { colToDelete = it },
                            onConfirmDeleteColDialog = { showDeleteColConfirm = true },
                            onCancelDeleteCol = { colToDelete = null },
                            onLongPressEmptyCol = { cIdx -> deleteColumn(cIdx) },
                            onToggleReadColumn = ::handleToggleReadColumn,
                            onScheduleSpeakOnInput = ::scheduleSpeakOnInput,
                            onFlushPendingSpeak = ::flushPendingSpeak,
                            onFinishSwipeRead = { items, wasDragged ->
                                if (items.size == 1 && !wasDragged) {
                                    speakValueNow(items[0].first, items[0].second)
                                } else if (items.isNotEmpty()) {
                                    val seq = items.map { (k, v) -> SpeechSequenceItem(formatNumberForSpeech(v), k, 160L) }
                                    runSpeechSequence(seq, "swipe", items.map { it.first }.toSet())
                                }
                            },
                            onFocusedCellChange = { focusedCell = it },
                            onToggleIncome = {
                                if (workerId == null || activeWorker == null) validationMsg = t(if (isCustomJob) "val_need_worker_khoan" else "val_need_worker_hai")
                                else if (gardenOwnerId == null || activeGarden == null) validationMsg = t("val_need_garden")
                                else if (activeDayPrice == null) validationMsg = t("val_need_price")
                                else showIncome = !showIncome
                            },
                            onDivideByChange = { divideBy = it },
                            onSpeakDailyTotal = {
                                if (dailyTotal > 0.0) {
                                    speakValueNow("grand-total", dailyTotal)
                                }
                            },
                            onLongPressCell = { ci, ri ->
                                if (workerId == null || gardenOwnerId == null) {
                                    validationMsg = t(if (workerId == null) (if (isCustomJob) "val_need_worker_khoan" else "val_need_worker_hai") else "val_need_garden")
                                } else {
                                    longPressCell = ci to ri
                                }
                            },
                            t = t,
                        )
                    }
                }
            }

            if (!isCustomJob || calcType == "kg") {
                TeamRankingCard(
                    prefs = prefs,
                    selectedDate = selectedDate,
                    jobType = jobType,
                    calcType = if (isCustomJob) calcType else null,
                    activeWorkerId = workerId,
                    activeGardenOwnerId = gardenOwnerId,
                    liveDailyTotalKg = dailyTotal,
                    activeSelectedPrice = activeDayPrice,
                )
            }
        }

        TodayValidationToast(message = validationMsg, onDismiss = { validationMsg = null })

        // hoToast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(9990f)
                .navigationBarsPadding()
                .padding(bottom = 156.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = hoToast != null,
                enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { 30 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { 30 },
            ) {
                Row(
                    modifier = Modifier
                        .shadow(CN.dockShadowElevation, CircleShape)
                        .clip(CircleShape)
                        .background(CN.cardInkBg)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconNguoi(size = 16.dp, tint = CN.cardInkFg)
                    Text(hoToast.orEmpty(), color = CN.cardInkFg, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                }
            }
        }
    }

    CornerNookDatePicker(
        open = showDatePicker,
        value = selectedDate,
        onChange = { appState.selectedDate = it },
        onClose = { showDatePicker = false },
    )

    if (showPriceDialog) {
        TodayPriceDialog(
            prefs = prefs,
            prices = priceOptions,
            selected = activeDayPrice,
            onSelect = ::handleSelectPrice,
            onClose = { showPriceDialog = false },
            t = t,
            jobType = jobType ?: "custom",
        )
    }

    if (showSecondaryDialog && workerId != null && gardenOwnerId != null) {
        TodaySecondaryJobDialog(
            prefs = prefs,
            mainJobType = jobType,
            workerId = workerId,
            gardenOwnerId = gardenOwnerId,
            date = selectedDate,
            speechRate = todaySpeechRate,
            voiceGender = todayVoiceGender,
            customBagPresets = customBagPresets,
            onCustomBagPresetsChange = { customBagPresets = it },
            onClose = { showSecondaryDialog = false },
            onSaved = {
                if (jobType != null) {
                    secondaryJobData = getSecondaryJob(prefs, workerId, gardenOwnerId, selectedDate, jobType)
                }
            },
            t = t,
        )
    }

    if (showJobDialog) {
        TodayJobSwitcherDialog(
            jobType = jobType,
            customJobsList = customJobsList,
            onSelectJob = { appState.setJobType(it) },
            onClose = { showJobDialog = false },
            t = t,
        )
    }

    if (showCalcTypeDialog && isCustomJob) {
        TodayCalcTypeDialog(
            calcType = calcType,
            onSelect = { ct ->
                if (jobType != null) {
                    updateTodayCustomJobCalcType(prefs, jobType, ct)
                    calcTypeVersion += 1
                }
                showCalcTypeDialog = false
            },
            onClose = { showCalcTypeDialog = false },
            t = t,
        )
    }

    if (showDeleteColConfirm && colToDelete != null) {
        val idx = colToDelete!!
        TodayConfirmCenterDialog(
            title = "${t("delete_col")} ${idx + 1}?",
            body = t("delete_col_body"),
            cancelLabel = t("cancel_btn"),
            confirmLabel = t("del_job_confirm"),
            onCancel = { showDeleteColConfirm = false; colToDelete = null },
            onConfirm = {
                requirePin {
                    deleteColumn(idx)
                    showDeleteColConfirm = false
                    colToDelete = null
                }
            },
        )
    }

    if (showEraseConfirm) {
        TodayConfirmCenterDialog(
            title = "${t("erase_nums")}?",
            body = t("erase_nums_body"),
            cancelLabel = t("cancel_btn"),
            confirmLabel = t("del_job_confirm"),
            onCancel = { showEraseConfirm = false },
            onConfirm = {
                requirePin {
                    if (isCustomJob && (calcType == "ho" || calcType == "bao" || calcType == "san_luong_kg")) {
                        holeCount = 0.0
                        pricePerHole = 0.0
                        didHoEdit = false
                        val allWids = if (hoWorkerIds.isNotEmpty()) hoWorkerIds else listOfNotNull(workerId)
                        val editor = prefs.edit()
                        allWids.forEach { wid ->
                            if (gardenOwnerId != null && jobType != null) {
                                editor.remove("pephan_khoan_extra_${jobType}_${calcType}_${wid}_${gardenOwnerId}_$selectedDate")
                                editor.remove("pephan_khoan_extra_${jobType}_${wid}_${gardenOwnerId}_$selectedDate")
                            }
                        }
                        if (jobType != null) {
                            editor.remove("${hoLikePrefix(calcType)}_session_${jobType}_$selectedDate")
                            if (allWids.isNotEmpty()) {
                                editor.remove("${hoLikePrefix(calcType)}_count_${jobType}_${getHoWorkerKey(allWids)}_$selectedDate")
                            }
                        }
                        editor.apply()
                        todayRecord?.let { localData.deleteRecord(it.id) }
                        allWorkerRecords.filter { r ->
                            r.date == selectedDate && r.jobType == jobType && r.workerId != workerId && r.calcType == calcType
                        }.forEach { localData.deleteRecord(it.id) }
                    } else if (isCustomJob && calcType == "sao_hecta") {
                        areaValue = 0.0
                        pricePerArea = 0.0
                        didSaoEdit = false
                        if (workerId != null && gardenOwnerId != null && jobType != null) {
                            prefs.edit()
                                .remove("pephan_khoan_extra_${jobType}_sao_hecta_${workerId}_${gardenOwnerId}_$selectedDate")
                                .remove("pephan_khoan_extra_${jobType}_${workerId}_${gardenOwnerId}_$selectedDate")
                                .apply()
                        }
                        todayRecord?.let { localData.deleteRecord(it.id) }
                    } else {
                        columns = columns.map { List(5) { 0.0 } }
                        colCellBags = columns.map { c -> List(c.size) { 1.0 } }
                        colBags = columns.map { 0.0 }
                        pendingBagWeight = null
                        todayRecord?.let { localData.deleteRecord(it.id) }
                    }
                    showEraseConfirm = false
                }
            },
        )
    }

    dupWarn?.let { warn ->
        TodayDupWarnDialog(
            state = warn,
            onCancel = { dupWarn = null },
            onConfirm = {
                warn.pendingFn()
                dupWarn = null
            },
            t = t,
        )
    }

    if (showAddBagDialog) {
        TodayAddBagPresetDialog(
            newBagDraft = newBagDraft,
            error = bagPresetError,
            customBagPresets = customBagPresets,
            onDraftChange = {
                newBagDraft = it
                if (bagPresetError != null) bagPresetError = null
            },
            onAdd = {
                val cleaned = newBagDraft.trim().replace(',', '.')
                val parsed = cleaned.toDoubleOrNull()
                if (cleaned.isEmpty() || parsed == null || !parsed.isFinite() || parsed <= 0.0) {
                    bagPresetError = "Nhập số bao hợp lệ (lớn hơn 0)"
                    return@TodayAddBagPresetDialog
                }
                val rounded = (parsed * 100.0).roundToLong() / 100.0
                if (rounded > 50.0) {
                    bagPresetError = "Số bao tối đa là 50"
                    return@TodayAddBagPresetDialog
                }
                if (rounded in allBagPresets) {
                    bagPresetError = "Đã có mức ${formatBagCount(rounded)} bao"
                    return@TodayAddBagPresetDialog
                }
                val next = customBagPresets + rounded
                customBagPresets = next
                saveCustomBagPresets(prefs, next)
                bagPresetError = null
                newBagDraft = ""
                showAddBagDialog = false
                if (workerId != null && gardenOwnerId != null) {
                    pendingBagWeight = rounded
                }
            },
            onRemove = { value ->
                val next = customBagPresets.filter { it != value }
                customBagPresets = next
                saveCustomBagPresets(prefs, next)
                if (pendingBagWeight == value) pendingBagWeight = null
            },
            onClose = { showAddBagDialog = false },
            t = t,
        )
    }

    longPressCell?.let { (ci, ri) ->
        val cKg = columns.getOrNull(ci)?.getOrNull(ri) ?: 0.0
        val cWeight = normalizeBagValue(colCellBags.getOrNull(ci)?.getOrNull(ri)).let { if (it > 0.0) it else 1.0 }
        CellBagPickerDialog(
            colIdx = ci,
            rowIdx = ri,
            cellKg = cKg,
            currentWeight = cWeight,
            selectedPreset = selectedBagType,
            bagPresets = allBagPresets,
            onPickWeight = { w -> setCellBagWeight(ci, ri, w) },
            onOpenBagTypePicker = { showBagTypeDialog = true },
            onOpenAddPreset = {
                newBagDraft = ""
                bagPresetError = null
                showAddBagDialog = true
            },
            onDismiss = { longPressCell = null },
            t = t,
        )
    }

    if (showBagTypeDialog) {
        BagTypePickerDialog(
            selectedPreset = selectedBagType,
            onSelect = { preset ->
                selectedBagType = preset
                saveSelectedBagTypePreset(prefs, preset)
            },
            onDismiss = { showBagTypeDialog = false },
            t = t,
        )
    }

    if (showPinVerify) {
        Dialog(
            onDismissRequest = { showPinVerify = false; pendingPinAction = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            PinDialog(
                prefs = prefs,
                flow = PinDialogFlow.Verify,
                onSuccess = {
                    showPinVerify = false
                    pendingPinAction?.invoke()
                    pendingPinAction = null
                },
                onCancel = {
                    showPinVerify = false
                    pendingPinAction = null
                },
            )
        }
    }
}

@Composable
fun TodayPage(
    prefs: SharedPreferences = LocalContext.current.getSharedPreferences("pephan_prefs", Context.MODE_PRIVATE),
    sound: SoundEngine = remember { SoundEngine(prefs) },
    currentRoute: String = "/",
    onShowDynamicIsland: (message: String, durationMs: Long) -> Unit = { _, _ -> },
    combineVersion: Int = 0,
) {
    val appState = useAppState()
    val t = useT()
    val scope = rememberCoroutineScope()
    val jobType = appState.jobType
    val isHarvestJob = jobType == "hai_ca_phe" || jobType == "hai_tieu"

    HarvestNotificationsEffect(
        isActive = isHarvestJob,
        prefs = prefs,
        onShowDynamicIsland = onShowDynamicIsland,
    )

    var haiMode by remember(jobType, prefs) {
        mutableStateOf(
            if (!isHarvestJob) "khoan"
            else prefs.getString(getHaiModeKey(prefs, jobType), "khoan")?.takeIf { it == "ngay" || it == "khoan" } ?: "khoan",
        )
    }
    var modeToast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(jobType) {
        if (!isHarvestJob) {
            haiMode = "khoan"
        } else {
            haiMode = prefs.getString(getHaiModeKey(prefs, jobType), "khoan")?.takeIf { it == "ngay" || it == "khoan" } ?: "khoan"
        }
    }

    fun toggleHaiMode() {
        if (!isHarvestJob) return
        val newMode = if (haiMode == "khoan") "ngay" else "khoan"
        haiMode = newMode
        prefs.edit().putString(getHaiModeKey(prefs, jobType), newMode).apply()
        val msg = t(if (newMode == "ngay") "toast_mode_ngay" else "toast_mode_khoan")
        modeToast = msg
        scope.launch {
            delay(2200)
            if (modeToast == msg) modeToast = null
        }
    }

    val showLamCong = jobType == "lam_cong" || (isHarvestJob && haiMode == "ngay")

    Box(modifier = Modifier.fillMaxSize()) {
        if (showLamCong) {
            TodayLamCongPage(
                prefs = prefs,
                onToggleMode = if (isHarvestJob) ::toggleHaiMode else null,
                haiMode = haiMode,
                sound = sound,
            )
            SwitchFAB(prefs = prefs, sound = sound, currentRoute = currentRoute)
            GardenSwitchFAB(prefs = prefs, sound = sound)
        } else {
            HaiKhoanPage(
                prefs = prefs,
                onToggleMode = if (isHarvestJob) ::toggleHaiMode else null,
                haiMode = haiMode,
            )
            SwitchFAB(prefs = prefs, sound = sound, currentRoute = currentRoute)
            GardenSwitchFAB(prefs = prefs, sound = sound)
        }

        CombineModeFAB(prefs = prefs, sound = sound, combineVersion = combineVersion)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(9990f)
                .navigationBarsPadding()
                .padding(bottom = 156.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = modeToast != null,
                enter = fadeIn(tween(240, easing = CNMotion.EaseOutExpo)) +
                    slideInVertically(CNMotion.OffsetSpring) { 30 },
                exit = fadeOut(tween(180, easing = CNMotion.EaseOutSoft)) +
                    slideOutVertically(tween(200, easing = CNMotion.EaseOutSoft)) { 24 },
            ) {
                Row(
                    modifier = Modifier
                        .shadow(CN.dockShadowElevation, CircleShape)
                        .clip(CircleShape)
                        .background(CN.cardInkBg)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (haiMode == "ngay") IconLich(size = 16.dp, tint = CN.cardInkFg)
                    else IcoBox(size = 16.dp, tint = CN.cardInkFg)
                    Text(
                        text = modeToast.orEmpty(),
                        color = CN.cardInkFg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                    )
                }
            }
        }
    }
}
