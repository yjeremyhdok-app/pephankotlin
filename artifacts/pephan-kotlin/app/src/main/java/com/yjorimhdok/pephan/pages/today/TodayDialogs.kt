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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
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
import com.yjorimhdok.pephan.components.icons.IcoXoa
import com.yjorimhdok.pephan.lib.SecondaryJobData
import com.yjorimhdok.pephan.lib.clearSecondaryJob
import com.yjorimhdok.pephan.lib.formatBagCount
import com.yjorimhdok.pephan.lib.getLatestSecondaryJob
import com.yjorimhdok.pephan.lib.getSecondaryJob
import com.yjorimhdok.pephan.lib.hasCellSeparator
import com.yjorimhdok.pephan.lib.nextCellCoord
import com.yjorimhdok.pephan.lib.setSecondaryJob
import com.yjorimhdok.pephan.lib.stripNonDigits
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.delay
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToLong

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
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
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
                                .clip(CircleShape)
                                .background(CN.surface)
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
) {
    val customJobsList = remember(prefs) { getTodayCustomJobList(prefs) }
    val allKhoanTypes = remember(mainJobType, customJobsList) {
        (listOf(
            "hai_ca_phe" to t("job_hai_ca_phe"),
            "hai_tieu" to t("job_hai_tieu"),
        ) + customJobsList.map { it.key to it.label }).filter { it.first != mainJobType }
    }

    var selJobType by remember { mutableStateOf(allKhoanTypes.firstOrNull()?.first) }
    var columns by remember { mutableStateOf(listOf(List(5) { 0.0 })) }
    var price by remember { mutableStateOf<Double?>(null) }
    var jobName by remember { mutableStateOf("") }
    var showPriceDialog by remember { mutableStateOf(false) }
    val suggestions = remember(prefs) { getSecJobNameSuggestions(prefs) }
    val focusMap = remember { mutableMapOf<Pair<Int, Int>, FocusRequester>() }
    var pendingFocus by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    LaunchedEffect(Unit) {
        if (mainJobType == null) return@LaunchedEffect
        val existing = getSecondaryJob(prefs, workerId, gardenOwnerId, date, mainJobType)
        val prefill = existing ?: getLatestSecondaryJob(prefs, workerId, gardenOwnerId, mainJobType)
        if (prefill != null) {
            selJobType = allKhoanTypes.find { it.first == prefill.jobType }?.first
                ?: allKhoanTypes.firstOrNull()?.first
            columns = if (existing != null) prefill.columns else listOf(List(5) { 0.0 })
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
    val income = totalKg * (price ?: 0.0) * 1000.0

    fun addColumn() {
        columns = columns + listOf(List(5) { 0.0 })
    }

    fun updateCell(cIdx: Int, rIdx: Int, value: Double) {
        columns = columns.mapIndexed { ci, col ->
            if (ci == cIdx) col.mapIndexed { ri, v -> if (ri == rIdx) (if (value.isFinite()) value else 0.0) else v }
            else col
        }
    }

    val priceOptions = when (selJobType) {
        "hai_tieu" -> PRICES_TIEU
        "hai_ca_phe" -> PRICES_CA_PHE
        else -> PRICES_CUSTOM
    }

    fun handleSave() {
        val jt = selJobType ?: return
        val mjt = mainJobType ?: return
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
            ),
        )
        onSaved()
        onClose()
    }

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
                    .heightIn(max = 680.dp)
                    .shadow(CN.dockShadowElevation, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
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
                                .clip(CircleShape)
                                .background(CN.well),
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
                            .clip(CircleShape)
                            .background(CN.well)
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
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Custom name + suggestions
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(CN.canvas)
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
                                .clip(CircleShape)
                                .background(CN.surface)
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
                                            .clip(CircleShape)
                                            .background(if (active) CN.ink else CN.surface)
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
                            .clip(RoundedCornerShape(20.dp))
                            .background(CN.canvas)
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
                                .clip(CircleShape)
                                .background(if (price == null) CN.accentSoft else CN.ink)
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
                            Column(
                                modifier = Modifier
                                    .width(92.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(CN.canvas)
                                    .padding(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CN.well)
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${t("col_label")} ${cIdx + 1}",
                                        color = CN.ink,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    col.forEachIndexed { rIdx, value ->
                                        val fr = focusMap.getOrPut(cIdx to rIdx) { FocusRequester() }
                                        var focused by remember { mutableStateOf(false) }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(36.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(CN.surface)
                                                .then(
                                                    if (focused) Modifier.border(2.dp, CN.ink, RoundedCornerShape(11.dp))
                                                    else Modifier,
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
                                                    updateCell(cIdx, rIdx, digits.toDoubleOrNull() ?: 0.0)
                                                    if (hasCellSeparator(raw)) {
                                                        val next = nextCellCoord(cIdx, rIdx, col.size, columns.size) { addColumn() }
                                                        if (next != null) pendingFocus = next.col to next.row
                                                    }
                                                },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Number,
                                                    imeAction = ImeAction.Next,
                                                ),
                                                keyboardActions = KeyboardActions(onNext = {
                                                    val next = nextCellCoord(cIdx, rIdx, col.size, columns.size) { addColumn() }
                                                    if (next != null) pendingFocus = next.col to next.row
                                                }),
                                                textStyle = TextStyle(
                                                    color = CN.ink,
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
                                                    .onFocusChanged { focused = it.isFocused },
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                HorizontalDivider(thickness = 1.dp, color = CN.hairline)
                                Spacer(Modifier.height(6.dp))
                                val colSum = col.sum()
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = CN.ink, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)) {
                                            append(formatTodayNum(colSum))
                                            append(" ")
                                        }
                                        withStyle(SpanStyle(color = CN.secondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)) {
                                            append("kg")
                                        }
                                    },
                                    fontFamily = CN.fontRounded,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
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
                                    .clip(CircleShape)
                                    .background(CN.well),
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

                // Pinned Footer: Total Ink card + Save button (always visible, never clipped)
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
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.cardInkBg)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("secondary_job_total"),
                                color = CN.cardInkMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = CN.fontBody,
                            )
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
}

@Composable
fun TodayJobSwitcherDialog(
    jobType: String?,
    customJobsList: List<TodayCustomJobItem>,
    onSelectJob: (String) -> Unit,
    onClose: () -> Unit,
    t: (String) -> String,
) {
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
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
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
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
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
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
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
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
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
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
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
