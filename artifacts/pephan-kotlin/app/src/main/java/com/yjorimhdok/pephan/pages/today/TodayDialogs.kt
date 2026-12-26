package com.yjorimhdok.pephan.pages.today

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.components.BagTypePickerDialog
import com.yjorimhdok.pephan.components.CellBagPickerDialog
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.ui.consumeAndDismissKeyboard
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.components.icons.IcoBox
import com.yjorimhdok.pephan.components.icons.IcoCaPheLogo
import com.yjorimhdok.pephan.components.icons.IcoClose
import com.yjorimhdok.pephan.components.icons.IcoDollar
import com.yjorimhdok.pephan.components.icons.IcoPlus
import com.yjorimhdok.pephan.components.icons.IcoTieuLogo
import com.yjorimhdok.pephan.components.icons.IcoTinhHecta
import com.yjorimhdok.pephan.components.icons.IcoTinhHo
import com.yjorimhdok.pephan.components.icons.IcoTinhKg
import com.yjorimhdok.pephan.components.icons.IcoVolumeOff
import com.yjorimhdok.pephan.components.icons.IcoVolumeOn
import com.yjorimhdok.pephan.components.icons.IcoXoa
import com.yjorimhdok.pephan.i18n.AppTranslations
import com.yjorimhdok.pephan.lib.BagTypePreset
import com.yjorimhdok.pephan.lib.SecondaryJobData
import com.yjorimhdok.pephan.lib.SpeechRateScope
import com.yjorimhdok.pephan.lib.SpeechReader
import com.yjorimhdok.pephan.lib.SpeechSequenceItem
import com.yjorimhdok.pephan.lib.SpeechVoiceGender
import com.yjorimhdok.pephan.lib.clearSecondaryJob
import com.yjorimhdok.pephan.lib.computeColBagsFromCells
import com.yjorimhdok.pephan.lib.computeTotalBags
import com.yjorimhdok.pephan.lib.formatBagCount
import com.yjorimhdok.pephan.lib.formatNumberForSpeech
import com.yjorimhdok.pephan.lib.getLatestSecondaryJob
import com.yjorimhdok.pephan.lib.getSecondaryJob
import com.yjorimhdok.pephan.lib.hasCellSeparator
import com.yjorimhdok.pephan.lib.loadSelectedBagTypePreset
import com.yjorimhdok.pephan.lib.nextCellCoord
import com.yjorimhdok.pephan.lib.normalizeBagValue
import com.yjorimhdok.pephan.lib.normalizeColCellBags
import com.yjorimhdok.pephan.lib.saveSelectedBagTypePreset
import com.yjorimhdok.pephan.lib.setSecondaryJob
import com.yjorimhdok.pephan.lib.stripNonDigits
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToLong
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.components.ui.nookElevatedSurface
import com.yjorimhdok.pephan.components.ui.ReportModalOpen

/**
 * Port 1:1 từ các Dialog trong: artifacts/pephan/src/pages/today.tsx
 */

data class TodayDupWarnState(
    val dateStr: String,
    val jobLabel: String,
    val pendingFn: () -> Unit,
)

@Composable
fun TodayPriceDialog(
    prefs: SharedPreferences,
    prices: List<Double>,
    selected: Double?,
    onSelect: (Double) -> Unit,
    onClose: () -> Unit,
    t: (String) -> String,
    jobType: String,
) {
    val storageKey = "pephan_extra_prices_$jobType"
    var showCustom by remember { mutableStateOf(false) }
    var customVal by remember { mutableStateOf("") }
    var extraPrices by remember(storageKey) {
        mutableStateOf(
            try {
                val arr = JSONArray(prefs.getString(storageKey, "[]") ?: "[]")
                List(arr.length()) { arr.optDouble(it, Double.NaN) }.filter { it.isFinite() }
            } catch (_: Throwable) {
                emptyList()
            },
        )
    }
    var recentPrices by remember(jobType) { mutableStateOf(loadRecentPrices(prefs, jobType)) }
    val customFocus = remember { FocusRequester() }

    LaunchedEffect(showCustom) {
        if (showCustom) {
            delay(80)
            runCatching { customFocus.requestFocus() }
        }
    }

    fun handleSelect(price: Double) {
        saveRecentPrice(prefs, jobType, price)
        recentPrices = loadRecentPrices(prefs, jobType)
        onSelect(price)
        onClose()
    }

    fun confirmCustom() {
        val cleaned = customVal.trim().replace(',', '.')
        val raw = cleaned.toDoubleOrNull() ?: Double.NaN
        val value = (raw * 100.0).roundToLong() / 100.0
        if (cleaned.isNotEmpty() && raw.isFinite() && value > 0.0) {
            if (value !in prices && value !in extraPrices) {
                val updated = (extraPrices + value).sorted()
                extraPrices = updated
                val arr = JSONArray().apply { updated.forEach { put(it) } }
                prefs.edit().putString(storageKey, arr.toString()).apply()
            }
            customVal = ""
            showCustom = false
            handleSelect(value)
        }
    }

    val customOnlyPrices = extraPrices.filter { it !in prices }
    val allItems = prices.map { it to false } + customOnlyPrices.map { it to true }
    val rows = allItems.chunked(4)

    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6115171C))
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
                    .heightIn(max = 580.dp)
                    .shadow(CN.dockShadowElevation, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .consumeAndDismissKeyboard()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(CN.well),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = t("price_dialog_title"),
                        color = CN.ink,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.285).sp,
                        fontFamily = CN.fontRounded,
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoClose(size = 14.dp, tint = CN.ink)
                    }
                }
                Text(
                    text = t("price_hint"),
                    color = CN.secondary,
                    fontSize = 12.sp,
                    fontFamily = CN.fontBody,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { (price, isExtra) ->
                                val isSel = selected == price
                                val bg = when {
                                    isExtra && isSel -> CN.accent
                                    isExtra -> CN.accentSoft
                                    isSel -> CN.ink
                                    else -> CN.well
                                }
                                val fg = when {
                                    isExtra && isSel -> Color.White
                                    isExtra -> CN.accent
                                    isSel -> CN.surface
                                    else -> CN.ink
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(bg)
                                        .clickable { handleSelect(price) }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = formatTodayNum(price),
                                        color = fg,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                            repeat(4 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 1.dp, color = CN.hairline)
                Spacer(modifier = Modifier.height(12.dp))

                if (!showCustom) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(CN.canvas)
                            .border(1.dp, CN.hairline, CircleShape)
                            .clickable { showCustom = true },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        IcoPlus(size = 14.dp, tint = CN.ink)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = t("add_custom_price"),
                            color = CN.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(CN.canvas)
                            .border(1.dp, CN.hairline, CircleShape)
                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (customVal.isEmpty()) {
                                Text(
                                    text = t("custom_price_placeholder"),
                                    color = CN.tertiary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = customVal,
                                onValueChange = { customVal = it },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { confirmCustom() }),
                                textStyle = TextStyle(
                                    color = CN.ink,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CN.fontRounded,
                                    fontFeatureSettings = "tnum",
                                ),
                                cursorBrush = SolidColor(CN.ink),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(customFocus),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .themeSurface(CircleShape, elevation = 3.dp)
                                .clickable {
                                    showCustom = false
                                    customVal = ""
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoClose(size = 12.dp, tint = CN.secondary)
                        }
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(CN.accent)
                                .clickable { confirmCustom() }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = t("action_add"),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodaySecondaryJobDialog(
    prefs: SharedPreferences,
    mainJobType: String?,
    workerId: Int,
    gardenOwnerId: Int,
    date: String,
    onClose: () -> Unit,
    onSaved: () -> Unit,
    t: (String) -> String,
    speechRate: Double = SpeechReader.loadSpeechRate(prefs, SpeechRateScope.Today),
    voiceGender: SpeechVoiceGender = SpeechReader.loadVoiceGender(prefs),
    customBagPresets: List<Double> = loadCustomBagPresets(prefs),
    onCustomBagPresetsChange: (List<Double>) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customJobsList = remember(prefs) { getTodayCustomJobList(prefs) }
    val allKhoanTypes = remember(mainJobType, customJobsList) {
        (listOf(
            "hai_ca_phe" to t("job_hai_ca_phe"),
            "hai_tieu" to t("job_hai_tieu"),
        ) + customJobsList.map { it.key to it.label }).filter { it.first != mainJobType }
    }

    var selJobType by remember { mutableStateOf(allKhoanTypes.firstOrNull()?.first) }
    var columns by remember { mutableStateOf(listOf(List(5) { 0.0 })) }
    var colCellBags by remember { mutableStateOf(listOf(List(5) { 1.0 })) }
    var pendingBagWeight by remember { mutableStateOf<Double?>(null) }
    var localCustomBagPresets by remember(customBagPresets) { mutableStateOf(customBagPresets) }
    var showAddBagDialog by remember { mutableStateOf(false) }
    var newBagDraft by remember { mutableStateOf("") }
    var bagPresetError by remember { mutableStateOf<String?>(null) }
    var selectedBagType by remember(prefs) { mutableStateOf<BagTypePreset?>(loadSelectedBagTypePreset(prefs)) }
    var showBagTypeDialog by remember { mutableStateOf(false) }
    var longPressCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var focusedCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val allBagPresets = remember(localCustomBagPresets) { DEFAULT_BAG_PRESETS + localCustomBagPresets }

    var price by remember { mutableStateOf<Double?>(null) }
    var jobName by remember { mutableStateOf("") }
    var showPriceDialog by remember { mutableStateOf(false) }
    var validationMsg by remember { mutableStateOf<String?>(null) }
    val suggestions = remember(prefs) { getSecJobNameSuggestions(prefs) }
    val focusMap = remember { mutableMapOf<Pair<Int, Int>, FocusRequester>() }
    var pendingFocus by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    // Speech reader state for secondary job
    var readNumbersMode by remember { mutableStateOf(false) }
    var speakingCellKey by remember { mutableStateOf<String?>(null) }
    var readingScope by remember { mutableStateOf<Any?>(null) } // null | "all" | "total" | Int
    var stopSeqFn by remember { mutableStateOf<(() -> Unit)?>(null) }
    var speakFlashJob by remember { mutableStateOf<Job?>(null) }
    var speakDebounceJob by remember { mutableStateOf<Job?>(null) }
    var pendingSpeakCell by remember { mutableStateOf<Pair<String, Double>?>(null) }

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

    fun speakSingleText(key: String, text: String, scopeTag: Any? = null) {
        stopSeqFn?.invoke()
        stopSeqFn = null
        readingScope = scopeTag
        flashSpeakingKey(key, 1400L)
        SpeechReader.speakSingle(
            context = context,
            prefs = prefs,
            text = text,
            rate = speechRate,
            gender = voiceGender,
            onEnd = {
                if (speakingCellKey == key) speakingCellKey = null
                if (readingScope == scopeTag) readingScope = null
            },
        )
    }

    fun speakValueNow(key: String, value: Double) {
        if (value <= 0.0) return
        speakSingleText(key, formatNumberForSpeech(value), null)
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

    fun runSpeechSequence(items: List<SpeechSequenceItem>, scopeTag: Any) {
        stopAllReading()
        if (items.isEmpty()) return
        readingScope = scopeTag
        stopSeqFn = SpeechReader.speakSequence(
            context = context,
            prefs = prefs,
            items = items,
            rate = speechRate,
            gender = voiceGender,
            onItem = { key, _ -> speakingCellKey = key },
            onDone = {
                stopSeqFn = null
                readingScope = null
                speakingCellKey = null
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
            val totalBagsNow = computeTotalBags(computeColBagsFromCells(columns, colCellBags))
            val bagPart = if (totalBagsNow > 0.0) ", ${formatNumberForSpeech(totalBagsNow)} ${AppTranslations.vi["bao_unit"] ?: "bao"}" else ""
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

    LaunchedEffect(Unit) {
        if (mainJobType == null) return@LaunchedEffect
        val existing = getSecondaryJob(prefs, workerId, gardenOwnerId, date, mainJobType)
        val prefill = existing ?: getLatestSecondaryJob(prefs, workerId, gardenOwnerId, mainJobType)
        if (prefill != null) {
            selJobType = allKhoanTypes.find { it.first == prefill.jobType }?.first
                ?: allKhoanTypes.firstOrNull()?.first
            val loadedCols = if (existing != null && prefill.columns.isNotEmpty()) prefill.columns else listOf(List(5) { 0.0 })
            columns = loadedCols
            colCellBags = if (existing != null) normalizeColCellBags(loadedCols, prefill.colCellBags) else normalizeColCellBags(loadedCols, null)
            price = prefill.price
            jobName = prefill.name.orEmpty()
        }
    }

    LaunchedEffect(pendingFocus, columns.size) {
        val target = pendingFocus ?: return@LaunchedEffect
        delay(40)
        runCatching { focusMap[target]?.requestFocus() }
        pendingFocus = null
    }

    val totalKg = columns.sumOf { col -> col.sum() }
    val computedColBags = computeColBagsFromCells(columns, colCellBags)
    val totalBags = computeTotalBags(computedColBags)
    val pendingTarget = if (pendingBagWeight != null) {
        val preferredCol = focusedCell?.first
        val startCol = if (preferredCol != null && preferredCol in columns.indices) preferredCol else columns.lastIndex
        val order = listOf(startCol) + columns.indices.filter { it != startCol }
        var found: Pair<Int, Int>? = null
        for (c in order) {
            val r = columns[c].indexOfFirst { it <= 0.0 }
            if (r != -1) {
                found = c to r
                break
            }
        }
        found
    } else null
    val displayTotalBags = if (pendingTarget != null && pendingBagWeight != null) {
        ((totalBags + pendingBagWeight!!) * 100.0).roundToLong() / 100.0
    } else {
        totalBags
    }
    val income = totalKg * (price ?: 0.0) * 1000.0

    fun addColumn() {
        val nextCols = columns + listOf(List(5) { 0.0 })
        val nextCellBags = normalizeColCellBags(columns, colCellBags) + listOf(List(5) { 1.0 })
        columns = nextCols
        colCellBags = nextCellBags
    }

    fun updateCell(cIdx: Int, rIdx: Int, value: Double) {
        val prevVal = columns.getOrNull(cIdx)?.getOrNull(rIdx) ?: 0.0
        val nextVal = if (!value.isFinite() || value < 0.0) 0.0 else value
        val nextCols = columns.mapIndexed { ci, col ->
            if (ci == cIdx) col.mapIndexed { ri, v -> if (ri == rIdx) nextVal else v }
            else col
        }
        val nextCellBags = normalizeColCellBags(nextCols, colCellBags).mapIndexed { ci, col ->
            if (ci == cIdx) {
                col.mapIndexed { ri, w ->
                    if (ri == rIdx) {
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
        columns = nextCols
        colCellBags = nextCellBags
    }

    fun setCellBagWeight(cIdx: Int, rIdx: Int, weight: Double) {
        val cellKg = columns.getOrNull(cIdx)?.getOrNull(rIdx) ?: 0.0
        if (cellKg <= 0.0) {
            pendingBagWeight = if (weight == 1.0) null else weight
            return
        }
        val norm = normalizeBagValue(weight).let { if (it > 0.0) it else 1.0 }
        colCellBags = normalizeColCellBags(columns, colCellBags).mapIndexed { ci, col ->
            if (ci == cIdx) col.mapIndexed { ri, w -> if (ri == rIdx) norm else w } else col
        }
    }

    fun handleSpeakTotal() {
        if (readingScope == "total" || speakingCellKey == "grand-total") {
            stopAllReading()
            return
        }
        if (totalKg <= 0.0) {
            validationMsg = t("read_no_nums")
            return
        }
        val bagPart = if (totalBags > 0.0) ", ${formatNumberForSpeech(totalBags)} ${AppTranslations.vi["bao_unit"] ?: "bao"}" else ""
        val phrase = "${AppTranslations.vi["read_total_word"] ?: "Tổng"} ${formatNumberForSpeech(totalKg)} ki lô gam$bagPart"
        speakSingleText("grand-total", phrase, "total")
    }

    val priceOptions = when (selJobType) {
        "hai_tieu" -> PRICES_TIEU
        "hai_ca_phe" -> PRICES_CA_PHE
        else -> PRICES_CUSTOM
    }

    fun handleSave() {
        val jt = selJobType ?: return
        val mjt = mainJobType ?: return
        stopAllReading()
        if (jobName.isNotBlank()) saveSecJobNameSuggestion(prefs, jobName)
        setSecondaryJob(
            prefs = prefs,
            workerId = workerId,
            gardenOwnerId = gardenOwnerId,
            date = date,
            mainJobType = mjt,
            data = SecondaryJobData(
                jobType = jt,
                columns = columns,
                price = price,
                name = jobName.trim().takeIf { it.isNotEmpty() },
                colCellBags = normalizeColCellBags(columns, colCellBags),
            ),
        )
        onSaved()
        onClose()
    }

    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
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
                    .shadow(CN.dockShadowElevation, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .consumeAndDismissKeyboard(),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 12.dp)
                        .width(40.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(CN.well),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .nookElevatedSurface(CircleShape, CN.well, elevation = 2.dp, showTopLip = false),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoBox(size = 16.dp, tint = CN.ink)
                        }
                        Text(
                            text = t("secondary_job_title"),
                            color = CN.ink,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.285).sp,
                            fontFamily = CN.fontRounded,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .nookElevatedSurface(CircleShape, CN.well, elevation = 2.dp, showTopLip = false)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        TodayLucideX(size = 16.dp, color = CN.ink, strokeWidth = 2.4f)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Custom name + suggestions
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .nookElevatedSurface(RoundedCornerShape(24.dp), CN.canvas, elevation = 3.dp)
                            .padding(14.dp),
                    ) {
                        Text(
                            text = t("secondary_job_name_label"),
                            color = CN.secondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = CN.fontBody,
                            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .themeSurface(CircleShape, elevation = 3.dp)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            if (jobName.isEmpty()) {
                                Text(
                                    text = t("secondary_job_name_ph"),
                                    color = CN.tertiary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = CN.fontBody,
                                )
                            }
                            BasicTextField(
                                value = jobName,
                                onValueChange = { jobName = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = CN.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = CN.fontBody,
                                ),
                                cursorBrush = SolidColor(CN.ink),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (suggestions.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                suggestions.forEach { s ->
                                    val active = jobName == s
                                    Box(
                                        modifier = Modifier
                                            .nookElevatedSurface(
                                                shape = CircleShape,
                                                backgroundColor = if (active) CN.ink else CN.surface,
                                                elevation = 2.dp,
                                                borderColor = if (active) Color.White.copy(alpha = 0.18f) else null,
                                                showTopLip = !active,
                                            )
                                            .clickable { jobName = s }
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = s,
                                            color = if (active) CN.inkInverse else CN.secondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = CN.fontRounded,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Price selector row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .nookElevatedSurface(RoundedCornerShape(20.dp), CN.canvas, elevation = 3.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = t("price_placeholder"),
                            color = CN.secondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = CN.fontBody,
                        )
                        Row(
                            modifier = Modifier
                                .nookElevatedSurface(
                                    shape = CircleShape,
                                    backgroundColor = if (price == null) CN.accentSoft else CN.ink,
                                    elevation = 3.dp,
                                    borderColor = if (price == null) CN.accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.18f),
                                    showTopLip = false,
                                )
                                .clickable { showPriceDialog = true }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            IcoDollar(size = 14.dp, tint = if (price == null) CN.accent else CN.inkInverse)
                            Text(
                                text = if (price == null) t("price_placeholder") else "${formatTodayNum(price!!)} ${t("price_unit")}",
                                color = if (price == null) CN.accent else CN.inkInverse,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            )
                        }
                    }

                    // Audio read toggle + reread-all + total bags + col count toolbar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Total bags pill
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .nookElevatedSurface(
                                        shape = CircleShape,
                                        backgroundColor = if (displayTotalBags > 0.0) CN.accentSoft else CN.well,
                                        elevation = 3.dp,
                                        borderColor = if (displayTotalBags > 0.0) CN.accent.copy(alpha = 0.28f) else null,
                                    )
                                    .padding(horizontal = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${formatBagCount(displayTotalBags)} ${t("bao_unit")}",
                                    color = if (displayTotalBags > 0.0) CN.accent else CN.secondary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                )
                            }

                            // Split read-nums / reread-all pill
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
                                        .padding(start = 7.dp, end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    val iconTint = if (readNumbersMode) Color.White else CN.secondary
                                    if (readNumbersMode) IcoVolumeOn(size = 13.dp, tint = iconTint) else IcoVolumeOff(size = 13.dp, tint = iconTint)
                                    Text(
                                        text = t("read_nums_btn"),
                                        color = iconTint,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(16.dp)
                                        .background(if (readNumbersMode && readingScope == "all") Color.White.copy(alpha = 0.35f) else CN.hairline),
                                )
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
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (readingScope == "all") {
                                        TodayLucideSquareFill(size = 10.dp, color = Color.White)
                                    } else {
                                        TodayLucideRotateCcw(size = 11.dp, color = if (readNumbersMode) CN.accent else CN.secondary)
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .nookElevatedSurface(CircleShape, CN.well, elevation = 3.dp)
                                .padding(horizontal = 8.dp),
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

                    // Bag preset selector row (2, 0.5, 2.5, + custom)
                    TodayBagPresetsRow(
                        allBagPresets = allBagPresets,
                        pendingBagWeight = pendingBagWeight,
                        readNumbersMode = readNumbersMode,
                        onToggleWeight = { weight ->
                            pendingBagWeight = if (pendingBagWeight == weight) null else weight
                        },
                        onOpenAdd = {
                            newBagDraft = ""
                            bagPresetError = null
                            showAddBagDialog = true
                        },
                        t = t,
                        horizontalPadding = 0.dp,
                        bottomPadding = 2.dp,
                    )

                    // Column grid
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        columns.forEachIndexed { cIdx, col ->
                            val baseColBags = computedColBags.getOrNull(cIdx) ?: 0.0
                            val hasPendingInCol = pendingTarget?.first == cIdx && pendingBagWeight != null
                            val displayBagCount = if (hasPendingInCol && pendingBagWeight != null) {
                                ((baseColBags + pendingBagWeight!!) * 100.0).roundToLong() / 100.0
                            } else {
                                baseColBags
                            }
                            val isReadingCol = readingScope == cIdx
                            val isColHeadSpeaking = speakingCellKey == "col-head-$cIdx"
                            val isColSumSpeaking = speakingCellKey == "col-sum-$cIdx"

                            Column(
                                modifier = Modifier
                                    .width(96.dp)
                                    .fillMaxHeight()
                                    .nookElevatedSurface(RoundedCornerShape(20.dp), CN.canvas, elevation = 3.dp)
                                    .padding(6.dp),
                            ) {
                                val headerBg = when {
                                    isColHeadSpeaking -> CN.accent
                                    displayBagCount > 0.0 -> CN.accentSoft
                                    else -> CN.well
                                }
                                val headerFg = when {
                                    isColHeadSpeaking -> Color.White
                                    displayBagCount > 0.0 -> CN.accent
                                    else -> CN.secondary
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp)
                                        .height(28.dp)
                                        .nookElevatedSurface(
                                            shape = RoundedCornerShape(10.dp),
                                            backgroundColor = headerBg,
                                            elevation = 2.dp,
                                            borderWidth = if (isColHeadSpeaking || hasPendingInCol) 1.5.dp else 1.dp,
                                            borderColor = when {
                                                isColHeadSpeaking -> CN.accentSoft
                                                hasPendingInCol -> CN.accent
                                                else -> null
                                            },
                                            showTopLip = false,
                                        )
                                        .padding(start = 8.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "${formatBagCount(displayBagCount)} ${t("bao_unit")}",
                                        color = headerFg,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(
                                                when {
                                                    isReadingCol -> Color.White
                                                    isColHeadSpeaking -> Color.White.copy(alpha = 0.22f)
                                                    else -> Color.Black.copy(alpha = 0.06f)
                                                },
                                            )
                                            .clickable { handleToggleReadColumn(cIdx) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isReadingCol) {
                                            TodayLucideSquareFill(size = 10.dp, color = CN.accent)
                                        } else {
                                            TodayLucideVolume2(
                                                size = 12.dp,
                                                color = when {
                                                    isColHeadSpeaking -> Color.White
                                                    displayBagCount > 0.0 -> CN.accent
                                                    else -> CN.secondary
                                                },
                                            )
                                        }
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    col.forEachIndexed { rIdx, value ->
                                        val cellKey = "$cIdx-$rIdx"
                                        val cellWeight = normalizeBagValue(colCellBags.getOrNull(cIdx)?.getOrNull(rIdx)).let { if (it > 0.0) it else 1.0 }
                                        val isPendingCell = hasPendingInCol && pendingTarget?.second == rIdx
                                        val isSpeakingThis = speakingCellKey == cellKey
                                        val badgeWeight = when {
                                            value > 0.0 && cellWeight != 1.0 -> cellWeight
                                            isPendingCell && pendingBagWeight != null -> pendingBagWeight
                                            else -> null
                                        }
                                        val fr = focusMap.getOrPut(cIdx to rIdx) { FocusRequester() }
                                        var focused by remember { mutableStateOf(false) }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(36.dp)
                                                .then(
                                                    if (!readNumbersMode) {
                                                        Modifier.pointerInput(cIdx, rIdx) {
                                                            val longPressMs = viewConfiguration.longPressTimeoutMillis
                                                            awaitEachGesture {
                                                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                                                val startPos = down.position
                                                                var moved = false
                                                                val releasedBeforeTimeout = withTimeoutOrNull(longPressMs) {
                                                                    while (true) {
                                                                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                                                        val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                                                                        if (!change.pressed) return@withTimeoutOrNull true
                                                                        if (hypot(change.position.x - startPos.x, change.position.y - startPos.y) > viewConfiguration.touchSlop) {
                                                                            moved = true
                                                                            return@withTimeoutOrNull true
                                                                        }
                                                                    }
                                                                }
                                                                if (releasedBeforeTimeout == null && !moved) {
                                                                    longPressCell = cIdx to rIdx
                                                                }
                                                            }
                                                        }
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .nookElevatedSurface(
                                                    shape = RoundedCornerShape(11.dp),
                                                    backgroundColor = if (isSpeakingThis) CN.accentSoft else CN.surface,
                                                    elevation = 2.dp,
                                                    borderWidth = when {
                                                        isSpeakingThis || focused -> 2.dp
                                                        isPendingCell -> 1.5.dp
                                                        else -> 1.dp
                                                    },
                                                    borderColor = when {
                                                        isSpeakingThis -> CN.accent
                                                        focused -> if (isPendingCell) CN.accent else CN.ink
                                                        isPendingCell -> CN.accent
                                                        else -> null
                                                    },
                                                    showTopLip = false,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            val display = if (value == 0.0) "" else formatTodayNum(value)
                                            if (display.isEmpty() && !focused) {
                                                Text(
                                                    text = "—",
                                                    color = CN.tertiary,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = CN.fontRounded,
                                                )
                                            }
                                            BasicTextField(
                                                value = display,
                                                onValueChange = { raw ->
                                                    val digits = stripNonDigits(raw)
                                                    val nextNum = digits.toDoubleOrNull() ?: 0.0
                                                    updateCell(cIdx, rIdx, nextNum)
                                                    if (hasCellSeparator(raw)) {
                                                        flushPendingSpeak(cellKey)
                                                        val next = nextCellCoord(cIdx, rIdx, col.size, columns.size) { addColumn() }
                                                        if (next != null) pendingFocus = next.col to next.row
                                                    } else if (readNumbersMode) {
                                                        scheduleSpeakOnInput(cIdx, rIdx, nextNum)
                                                    }
                                                },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Number,
                                                    imeAction = ImeAction.Next,
                                                ),
                                                keyboardActions = KeyboardActions(onNext = {
                                                    flushPendingSpeak(cellKey)
                                                    val next = nextCellCoord(cIdx, rIdx, col.size, columns.size) { addColumn() }
                                                    if (next != null) pendingFocus = next.col to next.row
                                                }),
                                                textStyle = TextStyle(
                                                    color = if (isSpeakingThis) CN.accent else CN.ink,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = CN.fontRounded,
                                                    textAlign = TextAlign.Center,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                cursorBrush = SolidColor(CN.ink),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .focusRequester(fr)
                                                    .onFocusChanged {
                                                        if (it.isFocused) {
                                                            flushPendingSpeak(null)
                                                            focusedCell = cIdx to rIdx
                                                        } else if (focused) {
                                                            flushPendingSpeak(cellKey)
                                                        }
                                                        focused = it.isFocused
                                                    },
                                            )
                                            if (badgeWeight != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(top = 2.dp, end = 4.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isPendingCell) CN.accent else CN.accentSoft)
                                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                                ) {
                                                    Text(
                                                        text = formatBagCount(badgeWeight),
                                                        color = if (isPendingCell) Color.White else CN.accent,
                                                        fontSize = 8.sp,
                                                        lineHeight = 8.sp,
                                                        fontWeight = FontWeight.Black,
                                                        fontFamily = CN.fontRounded,
                                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                HorizontalDivider(thickness = 1.dp, color = CN.hairline)
                                Spacer(Modifier.height(6.dp))
                                val colSum = col.sum()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (isColSumSpeaking) Modifier.border(1.5.dp, CN.accent, RoundedCornerShape(8.dp)) else Modifier)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isColSumSpeaking) CN.accentSoft else Color.Transparent)
                                        .padding(vertical = 2.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(SpanStyle(color = if (isColSumSpeaking) CN.accent else CN.ink, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)) {
                                                append(formatTodayNum(colSum))
                                                append(" ")
                                            }
                                            withStyle(SpanStyle(color = if (isColSumSpeaking) CN.accent else CN.secondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)) {
                                                append("kg")
                                            }
                                        },
                                        fontFamily = CN.fontRounded,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                if (price != null && colSum > 0.0) {
                                    Text(
                                        text = "${formatTodayVnd((colSum * price!! * 1000.0).roundToLong())} đ",
                                        color = CN.accent,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                    )
                                }
                            }
                        }

                        val hairlineColor = CN.hairline
                        Column(
                            modifier = Modifier
                                .width(84.dp)
                                .fillMaxHeight()
                                .heightIn(min = 140.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .drawBehind {
                                    drawRoundRect(
                                        color = hairlineColor,
                                        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                                        style = Stroke(
                                            width = 2.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                                        ),
                                    )
                                }
                                .clickable { addColumn() }
                                .padding(horizontal = 8.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .nookElevatedSurface(CircleShape, CN.well, elevation = 3.dp, showTopLip = false),
                                contentAlignment = Alignment.Center,
                            ) {
                                TodayLucidePlus(size = 16.dp, color = CN.ink, strokeWidth = 2.5f)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = t("add_col"),
                                color = CN.secondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // Pinned Footer: Total Ink card + Speaker + Save button (always visible, never clipped)
                val isGrandTotalSpeaking = speakingCellKey == "grand-total"
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CN.surface)
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .nookElevatedSurface(
                                shape = RoundedCornerShape(22.dp),
                                backgroundColor = CN.cardInkBg,
                                elevation = 4.dp,
                                borderWidth = if (isGrandTotalSpeaking) 2.5.dp else 1.dp,
                                borderColor = if (isGrandTotalSpeaking) CN.accent else Color.White.copy(alpha = 0.18f),
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = t("secondary_job_total"),
                                    color = CN.cardInkMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = CN.fontBody,
                                )
                                if (totalBags > 0.0) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(CN.accent))
                                        Text(
                                            text = "${formatBagCount(totalBags)} ${t("bao_unit")}",
                                            color = CN.cardInkFg,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                            style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        )
                                    }
                                }
                            }
                            if (price != null && totalKg > 0.0) {
                                Text(
                                    text = "= ${formatTodayVnd(income.roundToLong())} đ",
                                    color = CN.accent,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = CN.cardInkFg, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)) {
                                        append(formatTodayNum(totalKg))
                                        append(" ")
                                    }
                                    withStyle(SpanStyle(color = CN.cardInkMuted, fontSize = 13.sp, fontWeight = FontWeight.Bold)) {
                                        append("kg")
                                    }
                                },
                                fontFamily = CN.fontRounded,
                            )
                            val canSpeakTotal = totalKg > 0.0
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isGrandTotalSpeaking -> CN.accent
                                            canSpeakTotal -> Color.White.copy(alpha = 0.14f)
                                            else -> Color.White.copy(alpha = 0.06f)
                                        },
                                    )
                                    .clickable { handleSpeakTotal() },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isGrandTotalSpeaking) {
                                    TodayLucideSquareFill(size = 11.dp, color = Color.White)
                                } else {
                                    IcoVolumeOn(
                                        size = 18.dp,
                                        tint = if (canSpeakTotal) CN.cardInkFg else CN.cardInkMuted.copy(alpha = 0.55f),
                                    )
                                }
                            }
                        }
                    }

                    val enabled = selJobType != null
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .alpha(if (enabled) 1f else 0.4f)
                            .clip(CircleShape)
                            .background(CN.accent)
                            .clickable(enabled = enabled) { handleSave() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = t("secondary_job_save"),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                }
            }

            TodayValidationToast(message = validationMsg, onDismiss = { validationMsg = null })
        }
    }

    if (showPriceDialog) {
        TodayPriceDialog(
            prefs = prefs,
            prices = priceOptions,
            selected = price,
            onSelect = { price = it },
            onClose = { showPriceDialog = false },
            t = t,
            jobType = selJobType ?: "custom",
        )
    }

    if (showAddBagDialog) {
        TodayAddBagPresetDialog(
            newBagDraft = newBagDraft,
            error = bagPresetError,
            customBagPresets = localCustomBagPresets,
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
                val next = localCustomBagPresets + rounded
                localCustomBagPresets = next
                saveCustomBagPresets(prefs, next)
                onCustomBagPresetsChange(next)
                bagPresetError = null
                newBagDraft = ""
                showAddBagDialog = false
                pendingBagWeight = rounded
            },
            onRemove = { value ->
                val next = localCustomBagPresets.filter { it != value }
                localCustomBagPresets = next
                saveCustomBagPresets(prefs, next)
                onCustomBagPresetsChange(next)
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
}

@Composable
fun TodayJobSwitcherDialog(
    jobType: String?,
    customJobsList: List<TodayCustomJobItem>,
    onSelectJob: (String) -> Unit,
    onClose: () -> Unit,
    t: (String) -> String,
) {
    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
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
                    .shadow(CN.dockShadowElevation, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .consumeAndDismissKeyboard()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(CN.well),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = t("job_dialog_title"),
                        color = CN.ink,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.285).sp,
                        fontFamily = CN.fontRounded,
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        TodayLucideX(size = 16.dp, color = CN.ink, strokeWidth = 2.2f)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    @Composable
                    fun jobRow(key: String, label: String, leading: (@Composable () -> Unit)? = null) {
                        val active = jobType == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (active) CN.ink else CN.well)
                                .clickable {
                                    onSelectJob(key)
                                    onClose()
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            leading?.invoke()
                            Text(
                                text = label,
                                color = if (active) CN.surface else CN.ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                                modifier = Modifier.weight(1f),
                            )
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(CN.accent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    jobRow("hai_ca_phe", t("job_hai_ca_phe")) {
                        IcoCaPheLogo(size = 28.dp, tint = if (jobType == "hai_ca_phe") CN.surface else CN.ink)
                    }
                    jobRow("hai_tieu", t("job_hai_tieu")) {
                        IcoTieuLogo(size = 28.dp, tint = if (jobType == "hai_tieu") CN.surface else CN.ink)
                    }
                    customJobsList.forEach { j ->
                        jobRow(j.key, j.label)
                    }
                    Spacer(Modifier.height(8.dp))
                    jobRow("lam_cong", t("job_lam_cong"))
                }
            }
        }
    }
}

@Composable
fun TodayCalcTypeDialog(
    calcType: String?,
    onSelect: (String) -> Unit,
    onClose: () -> Unit,
    t: (String) -> String,
) {
    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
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
                    .shadow(CN.dockShadowElevation, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .consumeAndDismissKeyboard()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 40.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(CN.well),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = t("calc_type_dialog_title"),
                        color = CN.ink,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.285).sp,
                        fontFamily = CN.fontRounded,
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        TodayLucideX(size = 16.dp, color = CN.ink, strokeWidth = 2.2f)
                    }
                }
                val options = listOf(
                    Triple("ho", t("calc_type_ho"), t("calc_type_ho_desc")),
                    Triple("sao_hecta", t("calc_type_sao"), t("calc_type_sao_desc")),
                    Triple("kg", t("calc_type_kg"), t("calc_type_kg_desc")),
                    Triple("bao", t("calc_type_bao"), t("calc_type_bao_desc")),
                    Triple("san_luong_kg", t("calc_type_sl_kg"), t("calc_type_sl_kg_desc")),
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    options.forEach { (key, title, desc) ->
                        val isSel = calcType == key
                        val fg = if (isSel) CN.surface else CN.ink
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (isSel) CN.ink else CN.well)
                                .clickable { onSelect(key) }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) Color.White.copy(alpha = 0.14f) else CN.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                when (key) {
                                    "ho" -> IcoTinhHo(size = 24.dp, tint = fg)
                                    "sao_hecta" -> IcoTinhHecta(size = 24.dp, tint = fg)
                                    "bao" -> IcoBox(size = 20.dp, tint = fg)
                                    else -> IcoTinhKg(size = 24.dp, tint = fg)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = title, color = fg, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                                Text(
                                    text = desc,
                                    color = fg.copy(alpha = 0.75f),
                                    fontSize = 12.sp,
                                    fontFamily = CN.fontBody,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            if (isSel) {
                                TodayLucideCheckCircle(size = 20.dp, color = CN.accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TodayConfirmCenterDialog(
    title: String,
    body: String,
    cancelLabel: String,
    confirmLabel: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.40f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCancel,
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 384.dp)
                    .fillMaxWidth()
                    .shadow(CN.dockShadowElevation, RoundedCornerShape(30.dp))
                    .clip(RoundedCornerShape(30.dp))
                    .background(CN.surface)
                    .consumeAndDismissKeyboard()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(CN.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    IcoXoa(size = 32.dp, tint = CN.accent)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = title,
                    color = CN.ink,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = body,
                    color = CN.secondary,
                    fontSize = 13.sp,
                    fontFamily = CN.fontBody,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onCancel),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(cancelLabel, color = CN.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(CN.accent)
                            .clickable(onClick = onConfirm),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(confirmLabel, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                    }
                }
            }
        }
    }
}

@Composable
fun TodayDupWarnDialog(
    state: TodayDupWarnState,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    t: (String) -> String,
) {
    val displayDate = remember(state.dateStr) {
        try {
            val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(state.dateStr.take(10))
            if (d != null) SimpleDateFormat("dd/MM/yyyy", Locale.US).format(d) else state.dateStr
        } catch (_: Throwable) {
            state.dateStr
        }
    }
    val dayNum = state.dateStr.split("-").getOrNull(2)?.toIntOrNull() ?: 0

    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.40f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCancel,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .shadow(CN.dockShadowElevation, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .consumeAndDismissKeyboard()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 40.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(CN.well),
                )
                Row(
                    modifier = Modifier.padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CN.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        PephanLogoMark(size = 24.dp, variant = PephanLogoVariant.Dark)
                    }
                    Column {
                        Text(t("dup_warn_title"), color = CN.ink, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, fontFamily = CN.fontRounded)
                        Text(displayDate, color = CN.secondary, fontSize = 12.sp, style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(CN.accentSoft)
                        .padding(16.dp),
                ) {
                    Text(
                        text = buildAnnotatedString {
                            append(t("day_num"))
                            append(" ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$dayNum") }
                            append(" ")
                            append(t("dup_warn_body_mid"))
                            append(" ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(state.jobLabel) }
                            append(".\n")
                            append(t("dup_warn_body_q"))
                        },
                        color = CN.accent,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        fontFamily = CN.fontBody,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onCancel),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(t("cancel_btn"), color = CN.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(CN.accent)
                            .clickable(onClick = onConfirm),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(t("dup_warn_confirm"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayAddBagPresetDialog(
    newBagDraft: String,
    error: String?,
    customBagPresets: List<Double>,
    onDraftChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Double) -> Unit,
    onClose: () -> Unit,
    t: (String) -> String,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80)
        runCatching { focus.requestFocus() }
    }

    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6115171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 384.dp)
                    .fillMaxWidth()
                    .shadow(CN.dockShadowElevation, RoundedCornerShape(30.dp))
                    .clip(RoundedCornerShape(30.dp))
                    .background(CN.surface)
                    .consumeAndDismissKeyboard()
                    .padding(24.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = t("custom_bag_dialog_title"),
                        color = CN.ink,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoClose(size = 14.dp, tint = CN.ink)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CN.well)
                        .then(
                            if (error != null) Modifier.border(1.5.dp, CN.accent, RoundedCornerShape(16.dp))
                            else Modifier,
                        )
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (newBagDraft.isEmpty()) {
                        Text(
                            text = t("custom_bag_example_hint"),
                            color = CN.tertiary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                    BasicTextField(
                        value = newBagDraft,
                        onValueChange = onDraftChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onAdd() }),
                        textStyle = TextStyle(
                            color = CN.ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CN.fontRounded,
                            fontFeatureSettings = "tnum",
                        ),
                        cursorBrush = SolidColor(CN.ink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focus),
                    )
                }
                if (error != null) {
                    Text(
                        text = error,
                        color = CN.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = CN.fontBody,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(t("cancel_btn"), color = CN.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(CN.accent)
                            .clickable(onClick = onAdd),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(t("add_btn"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                    }
                }
                if (customBagPresets.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    HorizontalDivider(thickness = 1.dp, color = CN.hairline)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Mức đã thêm",
                        color = CN.secondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        customBagPresets.forEach { value ->
                            Row(
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .padding(start = 12.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${formatBagCount(value)} ${t("bao_unit")}",
                                    color = CN.ink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(CN.accentSoft)
                                        .clickable { onRemove(value) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    IcoXoa(size = 12.dp, tint = CN.accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
