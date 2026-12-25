package com.yjorimhdok.pephan.pages

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.components.GardenSwitchFabInlineButton
import com.yjorimhdok.pephan.components.PinDialog
import com.yjorimhdok.pephan.components.PinDialogFlow
import com.yjorimhdok.pephan.components.SwitchFabInlineButton
import com.yjorimhdok.pephan.components.WorkerAvatarIcon
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.components.ui.AutoFitText
import com.yjorimhdok.pephan.theme.CNMotion
import com.yjorimhdok.pephan.components.icons.IcoAlertCircle
import com.yjorimhdok.pephan.components.icons.IcoBox
import com.yjorimhdok.pephan.components.icons.IcoCaPheLogo
import com.yjorimhdok.pephan.components.icons.IcoCoffee
import com.yjorimhdok.pephan.components.icons.IcoCongViec
import com.yjorimhdok.pephan.components.icons.IcoDollar
import com.yjorimhdok.pephan.components.icons.IcoEraser
import com.yjorimhdok.pephan.components.icons.IcoGear
import com.yjorimhdok.pephan.components.icons.IcoLich
import com.yjorimhdok.pephan.components.icons.IcoNhom
import com.yjorimhdok.pephan.components.icons.IcoSprout
import com.yjorimhdok.pephan.components.icons.IcoTieuLogo
import com.yjorimhdok.pephan.components.icons.IcoXoa
import com.yjorimhdok.pephan.hooks.DayRecord
import com.yjorimhdok.pephan.hooks.DayStatus
import com.yjorimhdok.pephan.hooks.calcDayIncome
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLamCong
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.PeriodDateRange
import com.yjorimhdok.pephan.lib.SoundEngine
import com.yjorimhdok.pephan.lib.WorkerSlot
import com.yjorimhdok.pephan.lib.calcSlotIncome
import com.yjorimhdok.pephan.lib.calcSlotsTotalIncome
import com.yjorimhdok.pephan.lib.dayDeductKeys
import com.yjorimhdok.pephan.lib.getPeriodIndexForDate
import com.yjorimhdok.pephan.lib.hasPin
import com.yjorimhdok.pephan.lib.loadSlots
import com.yjorimhdok.pephan.lib.userKeys
import com.yjorimhdok.pephan.lib.workerKeys
import com.yjorimhdok.pephan.theme.CN
import com.yjorimhdok.pephan.theme.CornerNookFonts
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/today-lam-cong.tsx
 */
private val DEFAULT_SLOT = WorkerSlot(name = "", hours = 8.0, overtimeHours = 0.0)
private val ADMIN_SALARIES = listOf(200, 220, 230, 250, 270, 290, 300, 320, 340, 350, 400)
private val OVERTIME_RATES = listOf(30, 35, 40, 45, 50)
private val OT_HOURS = listOf(1.0, 2.0, 3.0, 4.0)
private val BASE_HOUR_OPTIONS = listOf(1.0, 2.0, 3.0, 4.0, 6.0, 7.0, 8.0, 9.0, 10.0)
private val BASE_OT_OPTIONS = listOf(0.0, 1.0, 2.0, 3.0, 4.0)

private const val KEY_SLOT_EXTRA_HOURS = "pephan_slot_extra_hours"
private const val KEY_SLOT_EXTRA_OT = "pephan_slot_extra_ot"
private const val KEY_CUSTOM_SALARIES = "pephan_custom_salaries"
private const val KEY_CUSTOM_RATES = "pephan_custom_rates"
private const val KEY_CUSTOM_OT_HOURS = "pephan_custom_ot_hours"
private const val KEY_CUSTOM_HAI_KHOANS = "pephan_custom_hai_khoans"

private fun padMondayFirst(sunBasedDayOfWeek: Int): Int = (sunBasedDayOfWeek + 6) % 7

private fun makeSalaryKey(workerId: Int?, gardenOwnerId: Int?): String? {
    if (workerId == null || gardenOwnerId == null || workerId <= 0 || gardenOwnerId <= 0) return null
    return "pephan_lc_salary_${workerId}_${gardenOwnerId}"
}

private fun saveSlots(prefs: SharedPreferences, dateStr: String, slots: List<WorkerSlot>) {
    try {
        val uid = prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
        val wid = prefs.getString(userKeys.workerId(uid), null)?.takeIf { it.isNotEmpty() } ?: "none"
        val key = workerKeys.wslots(uid, wid, dateStr)
        val arr = JSONArray()
        slots.forEach { slot ->
            arr.put(
                JSONObject().apply {
                    put("name", slot.name)
                    put("hours", slot.hours)
                    put("overtimeHours", slot.overtimeHours)
                },
            )
        }
        prefs.edit().putString(key, arr.toString()).apply()
    } catch (_: Throwable) {
    }
}

private fun loadDoubleList(prefs: SharedPreferences, key: String): List<Double> =
    try {
        val raw = prefs.getString(key, "[]") ?: "[]"
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val v = arr.optDouble(i, Double.NaN)
                if (v.isFinite()) add(v)
            }
        }
    } catch (_: Throwable) {
        emptyList()
    }

private fun saveDoubleList(prefs: SharedPreferences, key: String, values: List<Double>) {
    val arr = JSONArray()
    values.forEach { arr.put(it) }
    prefs.edit().putString(key, arr.toString()).apply()
}

private fun loadIntList(prefs: SharedPreferences, key: String): List<Int> =
    try {
        val raw = prefs.getString(key, "[]") ?: "[]"
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val v = arr.optInt(i, Int.MIN_VALUE)
                if (v != Int.MIN_VALUE) add(v)
            }
        }
    } catch (_: Throwable) {
        emptyList()
    }

private fun saveIntList(prefs: SharedPreferences, key: String, values: List<Int>) {
    val arr = JSONArray()
    values.forEach { arr.put(it) }
    prefs.edit().putString(key, arr.toString()).apply()
}

private fun fmtVi(value: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN")).apply {
        maximumFractionDigits = 3
    }
    return nf.format(value)
}

private fun fmtViInt(value: Double): String =
    NumberFormat.getNumberInstance(Locale("vi", "VN")).format(round(value).toLong())

private fun fmtCompactNumber(value: Double): String {
    if (!value.isFinite()) return "0"
    val rounded = round(value * 100.0) / 100.0
    return if (abs(rounded - floor(rounded)) < 1e-9) {
        rounded.toLong().toString()
    } else {
        rounded.toString()
    }
}

private fun fmtOneDecVi(value: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN")).apply {
        maximumFractionDigits = 1
        minimumFractionDigits = 0
    }
    return nf.format(value)
}

private fun fmtDmy(dateStr: String): String {
    val parts = dateStr.take(10).split("-")
    return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else dateStr
}

private fun daysInMonthFor(year: Int, monthZeroBased: Int): Int {
    val cal = Calendar.getInstance()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, monthZeroBased)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
}

private fun firstDayOfWeekMondayFirst(year: Int, monthZeroBased: Int): Int {
    val cal = Calendar.getInstance()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, monthZeroBased)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    val jsDay = cal.get(Calendar.DAY_OF_WEEK) - 1 // Sunday = 0
    return padMondayFirst(jsDay)
}

private data class PaidDayState(
    val keys: Set<String> = emptySet(),
    val amounts: Map<String, String> = emptyMap(),
    val otKeys: Set<String> = emptySet(),
)

private data class JobTypeOption(val key: String, val label: String)

private data class DupWarnState(
    val dateStr: String,
    val jobLabel: String,
    val pendingFn: () -> Unit,
)

private data class RateBucket(val units: Double, val income: Double)

// ── Small Lucide vector icons (exact stroke geometry) ──

@Composable
private fun LcChevronLeft(size: Dp = 16.dp, tint: Color, strokeWidth: Float = 2.2f, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val p = Path().apply {
            moveTo(15f * s, 18f * s)
            lineTo(9f * s, 12f * s)
            lineTo(15f * s, 6f * s)
        }
        drawPath(p, color = tint, style = Stroke(width = strokeWidth * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun LcChevronRight(size: Dp = 16.dp, tint: Color, strokeWidth: Float = 2.2f, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val p = Path().apply {
            moveTo(9f * s, 18f * s)
            lineTo(15f * s, 12f * s)
            lineTo(9f * s, 6f * s)
        }
        drawPath(p, color = tint, style = Stroke(width = strokeWidth * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun LcCheck(size: Dp = 16.dp, tint: Color, strokeWidth: Float = 2.5f) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val p = Path().apply {
            moveTo(20f * s, 6f * s)
            lineTo(9f * s, 17f * s)
            lineTo(4f * s, 12f * s)
        }
        drawPath(p, color = tint, style = Stroke(width = strokeWidth * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun LcCheckCircle(size: Dp = 14.dp, tint: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawCircle(color = tint, radius = 10f * s, center = Offset(12f * s, 12f * s), style = Stroke(width = strokeWidth * s))
        val p = Path().apply {
            moveTo(9f * s, 12f * s)
            lineTo(11f * s, 14f * s)
            lineTo(15f * s, 10f * s)
        }
        drawPath(p, color = tint, style = Stroke(width = strokeWidth * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun LcX(size: Dp = 16.dp, tint: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawLine(tint, Offset(18f * s, 6f * s), Offset(6f * s, 18f * s), strokeWidth * s, StrokeCap.Round)
        drawLine(tint, Offset(6f * s, 6f * s), Offset(18f * s, 18f * s), strokeWidth * s, StrokeCap.Round)
    }
}

@Composable
private fun LcPlus(size: Dp = 16.dp, tint: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawLine(tint, Offset(12f * s, 5f * s), Offset(12f * s, 19f * s), strokeWidth * s, StrokeCap.Round)
        drawLine(tint, Offset(5f * s, 12f * s), Offset(19f * s, 12f * s), strokeWidth * s, StrokeCap.Round)
    }
}

@Composable
private fun LcDivide(size: Dp = 16.dp, tint: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawCircle(tint, radius = 1.6f * s, center = Offset(12f * s, 6f * s))
        drawLine(tint, Offset(5f * s, 12f * s), Offset(19f * s, 12f * s), strokeWidth * s, StrokeCap.Round)
        drawCircle(tint, radius = 1.6f * s, center = Offset(12f * s, 18f * s))
    }
}

@Composable
private fun LcEdit2(size: Dp = 14.dp, tint: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val p = Path().apply {
            moveTo(17f * s, 3f * s)
            cubicTo(17.55f * s, 2.45f * s, 18.45f * s, 2.45f * s, 19f * s, 3f * s)
            lineTo(21f * s, 5f * s)
            cubicTo(21.55f * s, 5.55f * s, 21.55f * s, 6.45f * s, 21f * s, 7f * s)
            lineTo(7.5f * s, 20.5f * s)
            lineTo(2f * s, 22f * s)
            lineTo(3.5f * s, 16.5f * s)
            close()
        }
        drawPath(p, tint, style = Stroke(width = strokeWidth * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun FilledPersonGlyph(size: Dp = 18.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawCircle(color = tint, radius = 4.5f * s, center = Offset(12f * s, 8f * s))
        val p = Path().apply {
            moveTo(4.5f * s, 20.5f * s)
            cubicTo(4.5f * s, 16.63f * s, 7.86f * s, 13.5f * s, 12f * s, 13.5f * s)
            cubicTo(16.14f * s, 13.5f * s, 19.5f * s, 16.63f * s, 19.5f * s, 20.5f * s)
            close()
        }
        drawPath(p, color = tint)
    }
}

@Composable
private fun BottomSheetFrame(
    onDismiss: () -> Unit,
    scrimAlpha: Float = 0.35f,
    bottomPadding: Dp = 32.dp,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF15171C).copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 448.dp)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomPadding),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(CN.well),
                )
                Spacer(Modifier.height(14.dp))
                content()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkerSlotDialog(
    prefs: SharedPreferences,
    slotIdx: Int,
    activeDate: String,
    slot: WorkerSlot,
    onSave: (WorkerSlot) -> Unit,
    onClose: () -> Unit,
    t: (String) -> String,
) {
    var name by remember(slotIdx, activeDate, slot.name, slot.hours, slot.overtimeHours) { mutableStateOf(slot.name) }
    var hours by remember(slotIdx, activeDate, slot.name, slot.hours, slot.overtimeHours) {
        mutableDoubleStateOf(if (slot.hours > 0.0) slot.hours else 8.0)
    }
    var overtimeHours by remember(slotIdx, activeDate, slot.name, slot.hours, slot.overtimeHours) {
        mutableDoubleStateOf(slot.overtimeHours)
    }

    var extraHours by remember { mutableStateOf(loadDoubleList(prefs, KEY_SLOT_EXTRA_HOURS)) }
    var extraOt by remember { mutableStateOf(loadDoubleList(prefs, KEY_SLOT_EXTRA_OT)) }

    var showHourInput by remember { mutableStateOf(false) }
    var showOtInput by remember { mutableStateOf(false) }
    var hourInputVal by remember { mutableStateOf("") }
    var otInputVal by remember { mutableStateOf("") }

    val hourFocus = remember { FocusRequester() }
    val otFocus = remember { FocusRequester() }

    LaunchedEffect(showHourInput) {
        if (showHourInput) {
            delay(60)
            runCatching { hourFocus.requestFocus() }
        }
    }
    LaunchedEffect(showOtInput) {
        if (showOtInput) {
            delay(60)
            runCatching { otFocus.requestFocus() }
        }
    }

    val confirmHour = {
        val v = hourInputVal.replace(",", ".").toDoubleOrNull()
        if (v != null && v > 0.0) {
            if (v !in BASE_HOUR_OPTIONS && v !in extraHours) {
                val updated = (extraHours + v).sorted()
                extraHours = updated
                saveDoubleList(prefs, KEY_SLOT_EXTRA_HOURS, updated)
            }
            hours = v
        }
        hourInputVal = ""
        showHourInput = false
    }

    val confirmOt = {
        val v = otInputVal.replace(",", ".").toDoubleOrNull()
        if (v != null && v >= 0.0) {
            if (v !in BASE_OT_OPTIONS && v !in extraOt) {
                val updated = (extraOt + v).sorted()
                extraOt = updated
                saveDoubleList(prefs, KEY_SLOT_EXTRA_OT, updated)
            }
            overtimeHours = v
        }
        otInputVal = ""
        showOtInput = false
    }

    val allHourOptions = remember(extraHours) {
        (BASE_HOUR_OPTIONS + extraHours.filter { it !in BASE_HOUR_OPTIONS }).sorted()
    }
    val allOtOptions = remember(extraOt) {
        (BASE_OT_OPTIONS + extraOt.filter { it !in BASE_OT_OPTIONS }).sorted()
    }

    val handleSaveAndClose = {
        onSave(WorkerSlot(name = name, hours = hours, overtimeHours = overtimeHours))
        onClose()
    }

    BottomSheetFrame(onDismiss = handleSaveAndClose, scrimAlpha = 0.42f) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WorkerAvatarIcon(prefs = prefs, size = 36.dp)
                val dateBadge = remember(activeDate) {
                    val parts = activeDate.split("-")
                    if (parts.size == 3) "${parts[2]}/${parts[1]}" else activeDate
                }
                Text(
                    text = "${slotIdx + 1}",
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = CN.ink,
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CN.well)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = dateBadge,
                        fontFamily = CornerNookFonts.Rounded,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = CN.secondary,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(CN.well)
                    .clickable(onClick = handleSaveAndClose),
                contentAlignment = Alignment.Center,
            ) {
                LcX(size = 16.dp, tint = CN.secondary, strokeWidth = 2.4f)
            }
        }

        Spacer(Modifier.height(16.dp))

        // Name input
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(CN.canvas)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (name.isEmpty()) {
                Text(
                    text = t("worker_name_ph"),
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = CN.tertiary,
                )
            }
            BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = CN.ink,
                ),
                cursorBrush = SolidColor(CN.ink),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(20.dp))

        // Select hours
        Text(
            text = t("select_hours_label").uppercase(Locale.getDefault()),
            fontFamily = CornerNookFonts.Rounded,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            letterSpacing = 0.6.sp,
            color = CN.secondary,
            modifier = Modifier.padding(start = 2.dp, bottom = 10.dp),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            allHourOptions.forEach { h ->
                val active = abs(hours - h) < 1e-6
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) CN.ink else CN.canvas)
                        .clickable { hours = h }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "${fmtCompactNumber(h)}h",
                        fontFamily = CornerNookFonts.Rounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = if (active) CN.inkInverse else CN.text,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (showHourInput) CN.ink else CN.well)
                    .clickable { showHourInput = !showHourInput },
                contentAlignment = Alignment.Center,
            ) {
                LcPlus(size = 16.dp, tint = if (showHourInput) CN.inkInverse else CN.secondary)
            }
        }
        AnimatedVisibility(visible = showHourInput, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(CN.canvas)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (hourInputVal.isEmpty()) {
                        Text("Nhập giờ...", fontFamily = CornerNookFonts.Rounded, fontSize = 13.sp, color = CN.tertiary)
                    }
                    BasicTextField(
                        value = hourInputVal,
                        onValueChange = { hourInputVal = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { confirmHour() }),
                        textStyle = TextStyle(
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = CN.ink,
                            textAlign = TextAlign.Center,
                        ),
                        cursorBrush = SolidColor(CN.ink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(hourFocus),
                    )
                }
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(CN.ink)
                        .clickable { confirmHour() }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("OK", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = CN.inkInverse)
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Overtime
        Text(
            text = t("overtime_btn").uppercase(Locale.getDefault()),
            fontFamily = CornerNookFonts.Rounded,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            letterSpacing = 0.6.sp,
            color = CN.secondary,
            modifier = Modifier.padding(start = 2.dp, bottom = 10.dp),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            allOtOptions.forEach { h ->
                val active = abs(overtimeHours - h) < 1e-6
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) CN.accent else CN.canvas)
                        .clickable { overtimeHours = h }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (h == 0.0) "—" else "${fmtCompactNumber(h)}h",
                        fontFamily = CornerNookFonts.Rounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = if (active) Color.White else CN.text,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (showOtInput) CN.accentSoft else CN.well)
                    .clickable { showOtInput = !showOtInput },
                contentAlignment = Alignment.Center,
            ) {
                LcPlus(size = 16.dp, tint = if (showOtInput) CN.accent else CN.secondary)
            }
        }
        AnimatedVisibility(visible = showOtInput, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(CN.canvas)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (otInputVal.isEmpty()) {
                        Text("Nhập giờ tăng ca...", fontFamily = CornerNookFonts.Rounded, fontSize = 13.sp, color = CN.tertiary)
                    }
                    BasicTextField(
                        value = otInputVal,
                        onValueChange = { otInputVal = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { confirmOt() }),
                        textStyle = TextStyle(
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = CN.ink,
                            textAlign = TextAlign.Center,
                        ),
                        cursorBrush = SolidColor(CN.ink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(otFocus),
                    )
                }
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(CN.accent)
                        .clickable { confirmOt() }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("OK", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color.White)
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .background(CN.ink)
                .clickable(onClick = handleSaveAndClose),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = t("save_data"),
                fontFamily = CornerNookFonts.Rounded,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.5.sp,
                color = CN.inkInverse,
            )
        }
    }
}

@Composable
private fun WorkerSlotsPopup(
    prefs: SharedPreferences,
    count: Int,
    slots: List<WorkerSlot>,
    onClose: () -> Unit,
    onEditSlot: (Int) -> Unit,
    t: (String) -> String,
    adminSalary: Int,
    overtimeRate: Int,
) {
    val total = remember(count, slots, adminSalary, overtimeRate) {
        (0 until count).sumOf { i ->
            val slot = slots.getOrNull(i) ?: DEFAULT_SLOT
            calcSlotIncome(
                slot = slot.copy(hours = if (slot.hours > 0.0) slot.hours else 8.0),
                adminSalary = adminSalary.toDouble(),
                overtimeRate = overtimeRate.toDouble(),
            )
        }
    }

    BottomSheetFrame(onDismiss = onClose, scrimAlpha = 0.42f) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WorkerAvatarIcon(prefs = prefs, size = 34.dp)
                Text(
                    text = t("worker_slots_popup_title"),
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = CN.ink,
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(CN.well)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                LcX(size = 16.dp, tint = CN.secondary, strokeWidth = 2.4f)
            }
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (i in 0 until count) {
                val slot = slots.getOrNull(i) ?: DEFAULT_SLOT
                val h = if (slot.hours > 0.0) slot.hours else 8.0
                val ot = slot.overtimeHours
                val income = calcSlotIncome(
                    slot = slot.copy(hours = h, overtimeHours = ot),
                    adminSalary = adminSalary.toDouble(),
                    overtimeRate = overtimeRate.toDouble(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(CN.canvas)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(CN.ink),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${i + 1}",
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = CN.inkInverse,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slot.name.ifEmpty { "${t("worker_name_ph")} ${i + 1}" },
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = CN.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${fmtCompactNumber(h)}h" + if (ot > 0.0) " · ${t("overtime_btn")} ${fmtCompactNumber(ot)}h" else "",
                            fontFamily = CornerNookFonts.Body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = CN.secondary,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${fmtVi(income / 1000.0)}k",
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = CN.ink,
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(CN.surface)
                                .clickable { onEditSlot(i) },
                            contentAlignment = Alignment.Center,
                        ) {
                            LcEdit2(size = 14.dp, tint = CN.ink)
                        }
                    }
                }
            }
        }

        if (count > 1) {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CN.cardInkBg)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = t("slots_total"),
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = CN.cardInkMuted,
                )
                Text(
                    text = "${fmtVi(total / 1000.0)}k",
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = CN.cardInkFg,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkerCountIcons(
    count: Int,
    onChange: (Int) -> Unit,
    slots: List<WorkerSlot>,
    onLongPress: (Int) -> Unit,
    onOpenSlots: () -> Unit,
    t: (String) -> String,
) {
    val maxSlots = 15
    var displayCount by remember { mutableIntStateOf(maxOf(count, 7)) }
    var deleteRevealIdx by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(count) {
        if (count > displayCount) displayCount = count
    }

    val currentCount by rememberUpdatedState(count)
    val currentOnChange by rememberUpdatedState(onChange)
    val currentOnLongPress by rememberUpdatedState(onLongPress)

    val handleRemoveSlot: (Int) -> Unit = { idx ->
        if (currentCount > idx) currentOnChange(idx)
        displayCount = maxOf(7, displayCount - 1)
    }

    val label = when {
        count == 2 -> t("worker_count_pair")
        count >= 6 -> t("worker_count_group")
        count >= 3 -> "${t("worker_count_family")} $count ${t("worker_unit_person")}"
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            for (i in 0 until displayCount) {
                val isActive = i < count
                val slot = slots.getOrNull(i)
                val showDelete = deleteRevealIdx == i
                val scale by animateFloatAsState(if (showDelete) 1.06f else 1f, label = "slotScale")

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .scale(scale)
                            .clip(CircleShape)
                            .background(
                                when {
                                    showDelete -> CN.accentSoft
                                    isActive -> CN.ink
                                    else -> CN.well
                                },
                            )
                            .pointerInput(i) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    var fired = false
                                    val timerJob: Job = scope.launch {
                                        if (i < 7) {
                                            delay(450)
                                            fired = true
                                            currentOnLongPress(i)
                                        } else {
                                            delay(400)
                                            fired = true
                                            deleteRevealIdx = i
                                        }
                                    }
                                    waitForUpOrCancellation()
                                    timerJob.cancel()
                                    if (deleteRevealIdx == i) {
                                        deleteRevealIdx = null
                                        handleRemoveSlot(i)
                                    } else if (!fired) {
                                        val n = i + 1
                                        if (n > currentCount) {
                                            currentOnChange(n)
                                        } else if (n == currentCount && currentCount > 1) {
                                            currentOnChange(currentCount - 1)
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (showDelete) {
                            LcX(size = 16.dp, tint = CN.accent, strokeWidth = 2.5f)
                        } else {
                            FilledPersonGlyph(
                                size = 18.dp,
                                tint = if (isActive) CN.inkInverse else CN.tertiary,
                            )
                        }
                    }
                    if (isActive && !slot?.name.isNullOrEmpty() && !showDelete) {
                        Text(
                            text = slot!!.name,
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp,
                            lineHeight = 10.sp,
                            color = CN.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(max = 40.dp)
                                .clickable(onClick = onOpenSlots),
                        )
                    }
                    if (isActive && slot != null && !showDelete && (slot.hours > 0.0 && abs(slot.hours - 8.0) > 1e-6)) {
                        Text(
                            text = "${fmtCompactNumber(slot.hours)}h",
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            lineHeight = 9.sp,
                            color = CN.accent,
                            maxLines = 1,
                            modifier = Modifier.clickable(onClick = onOpenSlots),
                        )
                    }
                }
            }
            if (displayCount < maxSlots) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(CN.canvas)
                        .clickable { displayCount += 1 },
                    contentAlignment = Alignment.Center,
                ) {
                    LcPlus(size = 16.dp, tint = CN.secondary, strokeWidth = 2.4f)
                }
            }
        }
        if (label != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(CN.accentSoft)
                    .clickable(onClick = onOpenSlots)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
                Text(
                    text = label,
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = CN.accent,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayLamCongPage(
    prefs: SharedPreferences = LocalContext.current.getSharedPreferences("pephan_prefs", Context.MODE_PRIVATE),
    onToggleMode: (() -> Unit)? = null,
    haiMode: String? = null, // "khoan" | "ngay"
    dayDeductSyncTick: Int = 0,
    workerChangeTick: Int = 0,
    onToast: ((String) -> Unit)? = null,
    sound: SoundEngine? = null,
    workerFabOpen: Boolean = false,
    gardenFabOpen: Boolean = false,
    onToggleWorkerFab: (() -> Unit)? = null,
    onToggleGardenFab: (() -> Unit)? = null,
    onFabSlotBottomY: ((Float?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val todayCal = remember { Calendar.getInstance() }
    val todayYear = todayCal.get(Calendar.YEAR)
    val todayMonth = todayCal.get(Calendar.MONTH)
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
    val todayStr = remember {
        "%04d-%02d-%02d".format(todayYear, todayMonth + 1, todayDay)
    }

    val t = useT()
    val lamCong = useLamCong()
    val appState = useAppState()
    val localData = useLocalData()
    val scope = rememberCoroutineScope()

    val attendance = lamCong.attendance
    val adminSalary = lamCong.adminSalary
    val overtimeRate = lamCong.overtimeRate
    val periods = lamCong.periods
    val jobType = appState.jobType
    val workerId = appState.workerId
    val gardenOwnerId = appState.gardenOwnerId
    val workerCount = appState.workerCount

    val isHaiNgayMode = onToggleMode != null
    val filteredAttendance = remember(attendance, isHaiNgayMode, jobType) {
        if (isHaiNgayMode) {
            attendance.filterValues { it.jobType == jobType }
        } else {
            attendance.filterValues { it.jobType.isNullOrEmpty() || it.jobType == "lam_cong" }
        }
    }

    val weekLabels = remember(t) {
        listOf("day_mon_s", "day_tue_s", "day_wed_s", "day_thu_s", "day_fri_s", "day_sat_s", "day_sun_s").map { t(it) }
    }

    val workers = localData.workers
    val gardenOwners = localData.gardenOwners
    val workersFetched = true
    val gardensFetched = true
    val activeWorker = remember(workers, workerId) { workers.find { it.id == workerId } }
    val activeGarden = remember(gardenOwners, gardenOwnerId) { gardenOwners.find { it.id == gardenOwnerId } }
    val allWorkerRecords = remember(localData.allRecords, workerId) {
        if (workerId == null) emptyList() else localData.allRecords.filter { it.workerId == workerId }
    }

    val customJobsLC = remember(prefs) {
        try {
            val raw = prefs.getString(KEY_CUSTOM_HAI_KHOANS, "[]") ?: "[]"
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val k = obj.optString("key", "")
                    val l = obj.optString("label", "")
                    if (k.isNotEmpty()) add(JobTypeOption(k, l))
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    val allJobTypes = remember(t, customJobsLC) {
        listOf(
            JobTypeOption("hai_ca_phe", t("job_hai_ca_phe")),
            JobTypeOption("hai_tieu", t("job_hai_tieu")),
        ) + customJobsLC + listOf(
            JobTypeOption("lam_cong", t("job_lam_cong")),
        )
    }

    var viewYear by remember { mutableIntStateOf(todayYear) }
    var viewMonth by remember { mutableIntStateOf(todayMonth) }

    var showAdminDialog by remember { mutableStateOf(false) }
    var showJobDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showPinVerify by remember { mutableStateOf(false) }
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val requirePin: (() -> Unit) -> Unit = { action ->
        if (hasPin(prefs)) {
            pendingPinAction = action
            showPinVerify = true
        } else {
            action()
        }
    }

    var showOtMenu by remember { mutableStateOf(false) }
    var showEndPeriodConfirm by remember { mutableStateOf(false) }
    var autoWorkerSaveStatus by remember { mutableStateOf("idle") } // "idle" | "saving" | "saved"
    var workerSaveJob by remember { mutableStateOf<Job?>(null) }
    var statusResetJob by remember { mutableStateOf<Job?>(null) }
    var showIncome by remember { mutableStateOf(false) }
    var divideBy by remember { mutableStateOf<Int?>(null) }
    var showCustomDivide by remember { mutableStateOf(false) }
    var customDivideInput by remember { mutableStateOf("") }
    var selectedDay by remember { mutableStateOf<String?>(null) }

    val effectiveAdminSalary = remember(filteredAttendance, selectedDay, todayStr, adminSalary) {
        filteredAttendance[selectedDay ?: todayStr]?.adminSalarySnapshot?.toInt() ?: adminSalary
    }
    val effectiveOvertimeRate = remember(filteredAttendance, selectedDay, todayStr, overtimeRate) {
        filteredAttendance[selectedDay ?: todayStr]?.overtimeRateSnapshot?.toInt() ?: overtimeRate
    }

    fun loadPaidDayState(): PaidDayState = try {
        if (isHaiNgayMode) {
            if (gardenOwnerId == null || workerId == null) {
                PaidDayState()
            } else {
                val raw = prefs.getString(dayDeductKeys.forJob(jobType ?: "hai_ca_phe", gardenOwnerId, workerId), null)
                if (raw.isNullOrEmpty()) {
                    PaidDayState()
                } else {
                    val obj = JSONObject(raw)
                    val dk = buildSet {
                        val arr = obj.optJSONArray("dayKeys")
                        if (arr != null) for (i in 0 until arr.length()) add(arr.optString(i))
                    }
                    val amts = buildMap {
                        val ca = obj.optJSONObject("customAmounts")
                        if (ca != null) {
                            val it = ca.keys()
                            while (it.hasNext()) {
                                val k = it.next()
                                put(k, ca.optString(k, ""))
                            }
                        }
                    }
                    val ok = buildSet {
                        val arr = obj.optJSONArray("otKeys")
                        if (arr != null) for (i in 0 until arr.length()) add(arr.optString(i))
                    }
                    PaidDayState(keys = dk, amounts = amts, otKeys = ok)
                }
            }
        } else {
            val pairKey = "w${workerId ?: 0}_g${gardenOwnerId ?: 0}"
            val rawKeys = prefs.getString("pephan_day_deduct_keys_$pairKey", "[]") ?: "[]"
            val rawAmts = prefs.getString("pephan_day_deduct_amounts_$pairKey", "{}") ?: "{}"
            val keysSet = buildSet {
                val arr = JSONArray(rawKeys)
                for (i in 0 until arr.length()) add(arr.optString(i))
            }
            val amtsMap = buildMap {
                val obj = JSONObject(rawAmts)
                val it = obj.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    put(k, obj.optString(k, ""))
                }
            }
            PaidDayState(keys = keysSet, amounts = amtsMap, otKeys = emptySet())
        }
    } catch (_: Throwable) {
        PaidDayState()
    }

    var paidDayState by remember(isHaiNgayMode, gardenOwnerId, workerId, jobType, dayDeductSyncTick) {
        mutableStateOf(loadPaidDayState())
    }

    // Listen to SharedPreferences changes for live paid-day sync
    DisposableEffect(prefs, isHaiNgayMode, gardenOwnerId, workerId, jobType) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changedKey ->
            if (changedKey != null && (changedKey.startsWith("pephan_day_deduct_") || changedKey.contains("deduct"))) {
                paidDayState = loadPaidDayState()
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val workerRowUid = prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
    val workerRowOpenKey = "pephan_lc_worker_row_open_${workerRowUid}_${workerId ?: 0}_${gardenOwnerId ?: 0}_${jobType ?: "lam_cong"}"
    var groupCardExpanded by remember { mutableStateOf(false) }
    var workerRowOpen by remember(workerRowOpenKey) {
        val initial = if (prefs.contains(workerRowOpenKey)) {
            prefs.getBoolean(workerRowOpenKey, false)
        } else {
            (filteredAttendance[todayStr]?.workerCount ?: workerCount) > 1
        }
        mutableStateOf(initial)
    }
    var dupWarn by remember { mutableStateOf<DupWarnState?>(null) }

    val tryMarkWorked: (String, () -> Unit) -> Unit = { dateStr, doMark ->
        val conflict = allWorkerRecords.find { it.date == dateStr }
        if (conflict != null) {
            val conflictJobType = conflict.jobType.orEmpty().ifEmpty { "hai_ca_phe" }
            val baseLabel = allJobTypes.find { it.key == conflictJobType }?.label ?: conflictJobType
            val jobLabel = if (conflictJobType == "hai_ca_phe" || conflictJobType == "hai_tieu") {
                "$baseLabel – hái khoán"
            } else {
                baseLabel
            }
            dupWarn = DupWarnState(dateStr, jobLabel, doMark)
        } else {
            doMark()
        }
    }

    var showOtPanel by remember { mutableStateOf(false) }
    var panelHours by remember { mutableDoubleStateOf(1.0) }
    var showRateDialog by remember { mutableStateOf(false) }
    var validationMsg by remember { mutableStateOf<String?>(null) }
    var validationJob by remember { mutableStateOf<Job?>(null) }

    val showValidation: (String) -> Unit = { msg ->
        validationMsg = msg
        validationJob?.cancel()
        validationJob = scope.launch {
            delay(2500)
            validationMsg = null
        }
    }

    // Worker slots state
    val activeDate = selectedDay ?: todayStr
    var slots by remember(activeDate, workerId, workerChangeTick) { mutableStateOf(loadSlots(prefs, activeDate)) }
    var editingSlotIdx by remember { mutableStateOf<Int?>(null) }
    var showWorkerSlotsPopup by remember { mutableStateOf(false) }

    val updateSlot: (Int, WorkerSlot) -> Unit = { idx, slot ->
        val next = slots.toMutableList()
        while (next.size <= idx) next.add(DEFAULT_SLOT)
        next[idx] = slot
        slots = next
        saveSlots(prefs, activeDate, next)
    }

    // Custom salary / rate / OT hours lists
    var showCustomSalaryInput by remember { mutableStateOf(false) }
    var customSalaryVal by remember { mutableStateOf("") }
    var customSalaries by remember { mutableStateOf(loadIntList(prefs, KEY_CUSTOM_SALARIES)) }

    var showCustomRateInput by remember { mutableStateOf(false) }
    var customRateVal by remember { mutableStateOf("") }
    var customRates by remember { mutableStateOf(loadIntList(prefs, KEY_CUSTOM_RATES)) }

    var showCustomOtHours by remember { mutableStateOf(false) }
    var customOtHoursVal by remember { mutableStateOf("") }
    var customOtHoursList by remember { mutableStateOf(loadDoubleList(prefs, KEY_CUSTOM_OT_HOURS)) }

    var showCustomHoursDialog by remember { mutableStateOf(false) }
    var customHoursDay by remember { mutableStateOf<String?>(null) }
    var customHoursInput by remember { mutableIntStateOf(6) }

    // Per-date tap counter state for 1/2/3/4+ taps
    val tapCounts = remember { mutableMapOf<String, Int>() }
    val tapJobs = remember { mutableMapOf<String, Job>() }

    // Load per-pair admin salary when worker/garden changes
    LaunchedEffect(workerId, gardenOwnerId) {
        val key = makeSalaryKey(workerId, gardenOwnerId)
        if (key != null) {
            val saved = prefs.getString(key, null)?.toIntOrNull()
            if (saved != null) lamCong.setAdminSalary(saved)
        }
    }

    // Sync workerCount when selected day changes (only override when day has a saved record)
    LaunchedEffect(selectedDay, workerId, gardenOwnerId, jobType) {
        val targetDay = selectedDay ?: todayStr
        val rec = filteredAttendance[targetDay]
        if (rec != null) {
            val saved = (rec.workerCount ?: 1).coerceAtLeast(1)
            appState.setWorkerCount(saved)
            if (selectedDay != null && saved > 1) {
                workerRowOpen = true
                prefs.edit().putBoolean(workerRowOpenKey, true).apply()
            }
        }
    }

    val flashSaved: () -> Unit = {
        autoWorkerSaveStatus = "saved"
        statusResetJob?.cancel()
        statusResetJob = scope.launch {
            delay(2000)
            autoWorkerSaveStatus = "idle"
        }
    }

    val handleWorkerCountChange: (Int) -> Unit = { newCount ->
        appState.setWorkerCount(newCount)
        if (newCount > 1) {
            workerRowOpen = true
            prefs.edit().putBoolean(workerRowOpenKey, true).apply()
        }
        workerSaveJob?.cancel()
        val targetDay = selectedDay ?: todayStr
        lamCong.updateDayWorkerCount(targetDay, newCount)
        flashSaved()
    }

    val validateBeforeAttendance: () -> Boolean = {
        when {
            !workersFetched || !gardensFetched -> {
                showValidation(t("val_loading"))
                false
            }
            workerId == null || activeWorker == null -> {
                showValidation(t("val_need_worker_lc"))
                false
            }
            gardenOwnerId == null || activeGarden == null -> {
                showValidation(t("val_need_garden_lc"))
                false
            }
            else -> true
        }
    }

    val daysInMonth = remember(viewYear, viewMonth) { daysInMonthFor(viewYear, viewMonth) }
    val firstDayOfWeek = remember(viewYear, viewMonth) { firstDayOfWeekMondayFirst(viewYear, viewMonth) }

    val makeDateStr: (Int) -> String = { day ->
        "%04d-%02d-%02d".format(viewYear, viewMonth + 1, day)
    }

    val saveSalaryPreset: () -> Unit = {
        val key = makeSalaryKey(workerId, gardenOwnerId)
        if (key != null) {
            prefs.edit().putString(key, adminSalary.toString()).apply()
            showValidation(t("admin_salary_saved"))
        } else {
            showValidation(t("admin_salary_need_sel"))
        }
        showAdminDialog = false
    }

    val targetForOt = selectedDay ?: todayStr
    val targetForOtRec = filteredAttendance[targetForOt]
    val targetOtActive = targetForOtRec?.status == DayStatus.Worked && (targetForOtRec.overtimeHours) > 0.0
    val targetIsCustomHours = targetForOtRec?.customHours != null

    val monthPrefix = "%04d-%02d".format(viewYear, viewMonth + 1)
    val monthEntries = remember(filteredAttendance, monthPrefix) {
        filteredAttendance.entries.filter { it.key.startsWith(monthPrefix) }
    }
    val workedCount = remember(monthEntries) { monthEntries.count { it.value.status == DayStatus.Worked } }
    val workedDays = remember(monthEntries) {
        monthEntries.sumOf { (_, v) ->
            when {
                v.status != DayStatus.Worked -> 0.0
                v.customHours == null -> 1.0
                v.customHours == 4.0 -> 0.5
                else -> v.customHours / 8.0
            }
        }
    }
    val workedDaysDisplay = remember(workedDays) { round(workedDays * 100.0) / 100.0 }
    val hasPartialDays = workedDaysDisplay != workedCount.toDouble()
    val absentDays = remember(monthEntries) { monthEntries.count { it.value.status == DayStatus.Absent } }
    val totalOtHours = remember(monthEntries) {
        monthEntries.sumOf { (_, v) ->
            if (v.status == DayStatus.Worked && v.customHours == null) v.overtimeHours else 0.0
        }
    }

    val totalIncome = remember(monthEntries, adminSalary, overtimeRate, prefs) {
        monthEntries.sumOf { (date, v) ->
            if (v.status != DayStatus.Worked) 0.0
            else {
                val wc = v.workerCount ?: 1
                val daySalary = v.adminSalarySnapshot ?: adminSalary.toDouble()
                val dayOtRate = v.overtimeRateSnapshot ?: overtimeRate.toDouble()
                val slotsTotal = calcSlotsTotalIncome(prefs, date, wc, daySalary, dayOtRate)
                if (slotsTotal > 0.0) slotsTotal
                else calcDayIncome(daySalary, dayOtRate, v.overtimeHours, v.customHours) * wc
            }
        }
    }

    val baseIncome = remember(monthEntries, adminSalary, overtimeRate, prefs) {
        monthEntries.sumOf { (date, v) ->
            if (v.status != DayStatus.Worked) 0.0
            else {
                val wc = v.workerCount ?: 1
                val daySalary = v.adminSalarySnapshot ?: adminSalary.toDouble()
                val dayOtRate = v.overtimeRateSnapshot ?: overtimeRate.toDouble()
                val slotsTotal = calcSlotsTotalIncome(prefs, date, wc, daySalary, dayOtRate)
                when {
                    slotsTotal > 0.0 -> slotsTotal
                    v.customHours != null -> (daySalary / 8.0) * v.customHours * 1000.0 * wc
                    else -> daySalary * 1000.0 * wc
                }
            }
        }
    }
    val otIncome = totalIncome - baseIncome

    val baseByRate = remember(monthEntries, adminSalary, overtimeRate, prefs) {
        val map = linkedMapOf<Double, RateBucket>()
        monthEntries.forEach { (date, v) ->
            if (v.status != DayStatus.Worked) return@forEach
            val wc = v.workerCount ?: 1
            val daySalary = v.adminSalarySnapshot ?: adminSalary.toDouble()
            val dayOtRate = v.overtimeRateSnapshot ?: overtimeRate.toDouble()
            val slotsTotal = calcSlotsTotalIncome(prefs, date, wc, daySalary, dayOtRate)
            val prev = map[daySalary] ?: RateBucket(0.0, 0.0)
            map[daySalary] = when {
                slotsTotal > 0.0 -> RateBucket(prev.units + 1.0, prev.income + slotsTotal)
                v.customHours != null -> RateBucket(
                    prev.units + v.customHours / 8.0,
                    prev.income + (daySalary / 8.0) * v.customHours * 1000.0 * wc,
                )
                else -> RateBucket(prev.units + 1.0, prev.income + daySalary * 1000.0 * wc)
            }
        }
        map
    }

    val otByRate = remember(monthEntries, overtimeRate) {
        val map = linkedMapOf<Double, RateBucket>()
        monthEntries.forEach { (_, v) ->
            if (v.status != DayStatus.Worked || v.overtimeHours <= 0.0 || v.customHours != null) return@forEach
            val wc = v.workerCount ?: 1
            val dayOtRate = v.overtimeRateSnapshot ?: overtimeRate.toDouble()
            val prev = map[dayOtRate] ?: RateBucket(0.0, 0.0)
            map[dayOtRate] = RateBucket(
                prev.units + v.overtimeHours,
                prev.income + dayOtRate * v.overtimeHours * 1000.0 * wc,
            )
        }
        map
    }

    val multiBaseRates = baseByRate.size > 1
    val multiOtRates = otByRate.size > 1

    val isCurrentMonth = viewYear == todayYear && viewMonth == todayMonth
    val todayWorked = filteredAttendance[todayStr]?.status == DayStatus.Worked
    val displayIncome = if (divideBy != null && divideBy!! > 0) round(totalIncome / divideBy!!) else totalIncome

    val effectivePanelHours = if (showCustomOtHours) {
        customOtHoursVal.replace(",", ".").toDoubleOrNull() ?: 0.0
    } else {
        panelHours
    }

    val periodRanges = remember(periods) {
        periods.map { PeriodDateRange(it.startDate, it.endDate) }
    }

    val currentFilteredAttendance by rememberUpdatedState(filteredAttendance)
    val currentWorkerCount by rememberUpdatedState(workerCount)
    val currentActiveWorker by rememberUpdatedState(activeWorker)
    val currentActiveGarden by rememberUpdatedState(activeGarden)
    val currentEffSalary by rememberUpdatedState(effectiveAdminSalary)
    val currentEffOtRate by rememberUpdatedState(effectiveOvertimeRate)
    val currentJobType by rememberUpdatedState(jobType)

    val handleDayTap: (Int) -> Unit = { day ->
        val dateStr = makeDateStr(day)
        tapJobs[dateStr]?.cancel()
        val nextCount = (tapCounts[dateStr] ?: 0) + 1
        tapCounts[dateStr] = nextCount
        tapJobs[dateStr] = scope.launch {
            delay(380)
            val count = tapCounts[dateStr] ?: 0
            tapCounts[dateStr] = 0
            tapJobs.remove(dateStr)

            when (count) {
                1 -> selectedDay = if (selectedDay == dateStr) null else dateStr
                2 -> {
                    if (!validateBeforeAttendance()) return@launch
                    val cur = currentFilteredAttendance[dateStr]
                    val isFullDay = cur?.status == DayStatus.Worked && cur.customHours == null
                    if (isFullDay) {
                        lamCong.unmarkDay(dateStr)
                    } else {
                        tryMarkWorked(dateStr) {
                            lamCong.markDay(
                                date = dateStr,
                                status = DayStatus.Worked,
                                overtimeHours = 0.0,
                                workerCount = currentWorkerCount,
                                customHours = null,
                                workerName = currentActiveWorker?.name,
                                gardenOwnerName = currentActiveGarden?.name,
                                salarySnap = currentEffSalary.toDouble(),
                                otRateSnap = currentEffOtRate.toDouble(),
                                jobTypeArg = if (isHaiNgayMode) currentJobType else "lam_cong",
                            )
                        }
                    }
                    flashSaved()
                    selectedDay = null
                }
                3 -> {
                    if (!validateBeforeAttendance()) return@launch
                    tryMarkWorked(dateStr) {
                        lamCong.markDay(
                            date = dateStr,
                            status = DayStatus.Worked,
                            overtimeHours = 0.0,
                            workerCount = currentWorkerCount,
                            customHours = 4.0,
                            workerName = currentActiveWorker?.name,
                            gardenOwnerName = currentActiveGarden?.name,
                            salarySnap = currentEffSalary.toDouble(),
                            otRateSnap = currentEffOtRate.toDouble(),
                            jobTypeArg = if (isHaiNgayMode) currentJobType else "lam_cong",
                        )
                    }
                    flashSaved()
                    selectedDay = null
                }
                else -> {
                    if (!validateBeforeAttendance()) return@launch
                    customHoursDay = dateStr
                    customHoursInput = 6
                    showCustomHoursDialog = true
                    selectedDay = null
                }
            }
        }
    }

    val incomeChevronAngle by animateFloatAsState(if (showIncome) 90f else 0f, label = "incomeChevron")

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top control row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(if (onToggleMode != null) 4.dp else 7.dp),
            ) {
                val topLabelBandH = 22.dp
                // Job switcher chip (takes remaining width so sibling pills never move or shrink)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Box(
                        modifier = Modifier
                            .height(topLabelBandH)
                            .padding(start = 4.dp),
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        Text(
                            text = t("hint_switch_job"),
                            fontFamily = CornerNookFonts.Body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 8.2.sp,
                            lineHeight = 9.2.sp,
                            color = CN.secondary,
                            maxLines = 2,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(CN.surface)
                            .clickable { showJobDialog = true }
                            .padding(horizontal = if (isHaiNgayMode) 9.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isHaiNgayMode) {
                            when (jobType) {
                                "hai_ca_phe" -> IcoCaPheLogo(size = 15.dp, tint = CN.ink)
                                "hai_tieu" -> IcoTieuLogo(size = 15.dp, tint = CN.ink)
                                else -> IcoCongViec(size = 14.dp, tint = CN.ink)
                            }
                            val haiNgayJobName = when (jobType) {
                                "hai_ca_phe" -> t("job_hai_ca_phe")
                                "hai_tieu" -> t("job_hai_tieu")
                                else -> t("lc_label")
                            }
                            AutoFitText(
                                text = haiNgayJobName,
                                color = CN.ink,
                                fontFamily = CornerNookFonts.Rounded,
                                fontWeight = FontWeight.Bold,
                                maxFontSize = 11.5.sp,
                                minFontSize = 7.5.sp,
                                maxLines = 1,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        } else {
                            when (jobType) {
                                "hai_ca_phe" -> IcoCoffee(size = 14.dp, tint = CN.ink)
                                "hai_tieu" -> IcoSprout(size = 14.dp, tint = CN.ink)
                                else -> IcoCongViec(size = 14.dp, tint = CN.ink)
                            }
                            Text(
                                text = t("lc_label"),
                                fontFamily = CornerNookFonts.Rounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = CN.ink,
                                maxLines = 1,
                            )
                        }
                        LcChevronRight(size = 12.dp, tint = CN.tertiary)
                    }
                }

                // Mode toggle (only in Hái ngày mode)
                if (onToggleMode != null) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.height(topLabelBandH),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Text(
                                text = t("hint_switch_mode"),
                                fontFamily = CornerNookFonts.Body,
                                fontWeight = FontWeight.Medium,
                                fontSize = 8.2.sp,
                                lineHeight = 9.2.sp,
                                color = CN.secondary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val khoanActive = haiMode != "ngay"
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (khoanActive) CN.ink else Color.Transparent)
                                    .clickable { if (haiMode == "ngay") onToggleMode() },
                                contentAlignment = Alignment.Center,
                            ) {
                                IcoBox(size = 14.dp, tint = if (khoanActive) CN.surface else CN.tertiary)
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (!khoanActive) CN.ink else Color.Transparent)
                                    .clickable { if (haiMode != "ngay") onToggleMode() },
                                contentAlignment = Alignment.Center,
                            ) {
                                IcoLich(size = 14.dp, tint = if (!khoanActive) CN.surface else CN.tertiary)
                            }
                        }
                    }
                }

                // Salary pill
                val rightLabelMaxW = if (onToggleMode != null) 58.dp else 72.dp
                val pillPadH = if (onToggleMode != null) 8.dp else 11.dp
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .height(topLabelBandH)
                            .widthIn(max = rightLabelMaxW),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Text(
                            text = t("hint_lc_salary"),
                            fontFamily = CornerNookFonts.Body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 8.2.sp,
                            lineHeight = 9.2.sp,
                            color = CN.secondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(CN.surface)
                            .clickable {
                                showAdminDialog = true
                                showCustomSalaryInput = false
                                customSalaryVal = ""
                            }
                            .padding(horizontal = pillPadH),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        IcoDollar(size = 13.dp, tint = CN.ink)
                        Text(
                            text = "${effectiveAdminSalary}k",
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = CN.ink,
                            maxLines = 1,
                        )
                    }
                }

                // Overtime rate pill
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .height(topLabelBandH)
                            .widthIn(max = rightLabelMaxW),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Text(
                            text = t("hint_lc_overtime_rate"),
                            fontFamily = CornerNookFonts.Body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 8.2.sp,
                            lineHeight = 9.2.sp,
                            color = CN.secondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(CN.surface)
                            .clickable {
                                showRateDialog = true
                                showCustomRateInput = false
                                customRateVal = ""
                            }
                            .padding(horizontal = pillPadH),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+${effectiveOvertimeRate}k",
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = CN.ink,
                            maxLines = 1,
                        )
                    }
                }

                // Gear menu button
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .height(topLabelBandH)
                            .widthIn(max = 46.dp),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Text(
                            text = t("hint_reset"),
                            fontFamily = CornerNookFonts.Body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 8.2.sp,
                            lineHeight = 9.2.sp,
                            color = CN.secondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable { showOtMenu = !showOtMenu },
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoGear(size = 15.dp, tint = CN.ink)
                    }
                }
            }

            // Missing worker/garden warning
            if (workerId == null || gardenOwnerId == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(CN.accentSoft)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PephanLogoMark(size = 20.dp, variant = PephanLogoVariant.Dark)
                    Text(
                        text = if (workerId == null) t("warn_need_worker_lc") else t("warn_need_garden_lc"),
                        fontFamily = CornerNookFonts.Body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = CN.accent,
                    )
                }
            }

            // Month Wall Calendar card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 550.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(30.dp))
                    .background(CN.surface)
                    .padding(20.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable {
                                if (viewMonth == 0) {
                                    viewYear -= 1
                                    viewMonth = 11
                                } else {
                                    viewMonth -= 1
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        LcChevronLeft(size = 16.dp, tint = CN.ink)
                    }
                    Text(
                        text = "${t("month_word")} ${viewMonth + 1} · $viewYear",
                        fontFamily = CornerNookFonts.Rounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        letterSpacing = (-0.3).sp,
                        color = CN.ink,
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable {
                                if (viewMonth == 11) {
                                    viewYear += 1
                                    viewMonth = 0
                                } else {
                                    viewMonth += 1
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        LcChevronRight(size = 16.dp, tint = CN.ink)
                    }
                }

                // Weekday headers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                ) {
                    weekLabels.forEach { d ->
                        Text(
                            text = d,
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = CN.tertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 4.dp),
                        )
                    }
                }

                // Calendar grid (7 columns)
                val lastEndedDate = remember(periods) {
                    periods.maxOfOrNull { it.endDate }
                }
                val activePeriodStartDate = remember(isHaiNgayMode, filteredAttendance, lastEndedDate) {
                    if (isHaiNgayMode) null
                    else filteredAttendance.keys.filter { lastEndedDate == null || it > lastEndedDate }.minOrNull()
                }

                val totalCells = firstDayOfWeek + daysInMonth
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (row in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (col in 0 until 7) {
                                val cellIndex = row * 7 + col
                                val day = cellIndex - firstDayOfWeek + 1
                                if (day < 1 || day > daysInMonth) {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f),
                                    )
                                } else {
                                    val dateStr = makeDateStr(day)
                                    val record = filteredAttendance[dateStr]
                                    val isToday = dateStr == todayStr
                                    val isWorked = record?.status == DayStatus.Worked
                                    val isAbsent = record?.status == DayStatus.Absent
                                    val isHalf = isWorked && record?.customHours == 4.0
                                    val isCustom = isWorked && record?.customHours != null && record.customHours != 4.0
                                    val hasOt = isWorked && record?.customHours == null && (record?.overtimeHours ?: 0.0) > 0.0
                                    val isSelected = selectedDay == dateStr

                                    val periodIdx = if (!isHaiNgayMode) getPeriodIndexForDate(periodRanges, dateStr) else -1
                                    val inPeriod = periodIdx >= 0
                                    val isPeriodEnd = !isHaiNgayMode && periods.any { it.endDate == dateStr }
                                    val isPeriodStart = !isHaiNgayMode && (periods.any { it.startDate == dateStr } || dateStr == activePeriodStartDate)

                                    val tileBg = when {
                                        isWorked && !isHalf && !isCustom -> CN.ink
                                        isHalf -> CN.well
                                        isCustom -> CN.text
                                        isAbsent -> CN.accentSoft
                                        isToday -> CN.accent
                                        else -> CN.canvas
                                    }
                                    val tileFg = when {
                                        isWorked && !isHalf && !isCustom -> CN.surface
                                        isHalf -> CN.ink
                                        isCustom -> CN.surface
                                        isAbsent -> CN.accent
                                        isToday -> Color.White
                                        else -> CN.secondary
                                    }
                                    val tileAlpha = if (isWorked && !isHalf && !isCustom && inPeriod) 0.86f else 1f
                                    val ringWidth = if (isSelected) 2.5.dp else if (isToday && record != null) 2.dp else 0.dp

                                    val deductKey = if (isHaiNgayMode) "ngay_$dateStr" else dateStr
                                    val isMarkedPaid = isWorked && deductKey in paidDayState.keys
                                    var isPaidFull = false
                                    var isPaidPartial = false
                                    var partialLabel = ""
                                    if (isMarkedPaid && record != null) {
                                        val wc = record.workerCount ?: 1
                                        val daySalary = record.adminSalarySnapshot ?: adminSalary.toDouble()
                                        val dayOtRate = record.overtimeRateSnapshot ?: overtimeRate.toDouble()
                                        val slotsTotal = calcSlotsTotalIncome(prefs, dateStr, wc, daySalary, dayOtRate)
                                        val fullWage = if (isHaiNgayMode) {
                                            if (slotsTotal > 0.0) slotsTotal
                                            else {
                                                val base = if (record.customHours != null) {
                                                    (daySalary / 8.0) * record.customHours * 1000.0 * wc
                                                } else {
                                                    daySalary * 1000.0 * wc
                                                }
                                                val ot = if (record.customHours == null && deductKey in paidDayState.otKeys) {
                                                    dayOtRate * record.overtimeHours * 1000.0 * wc
                                                } else 0.0
                                                base + ot
                                            }
                                        } else {
                                            if (slotsTotal > 0.0) slotsTotal
                                            else calcDayIncome(daySalary, dayOtRate, record.overtimeHours, record.customHours) * wc
                                        }
                                        val customStr = paidDayState.amounts[deductKey] ?: ""
                                        val customNum = customStr.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                                        val customVnd = if (customNum != null && customNum > 0.0) customNum * 1000.0 else null
                                        if (fullWage > 0.0 && customVnd != null && customVnd < fullWage) {
                                            isPaidPartial = true
                                            val kVal = round((customVnd / 1000.0) * 10.0) / 10.0
                                            partialLabel = "${fmtOneDecVi(kVal)}k"
                                        } else {
                                            isPaidFull = true
                                        }
                                    }

                                    val slashColor = if (isToday && !isWorked) Color.White else CN.accent

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .alpha(tileAlpha)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(tileBg)
                                            .then(
                                                if (ringWidth > 0.dp) {
                                                    Modifier.border(ringWidth, CN.accent, RoundedCornerShape(11.dp))
                                                } else Modifier,
                                            )
                                            .pointerInput(dateStr) {
                                                awaitEachGesture {
                                                    awaitFirstDown(requireUnconsumed = false)
                                                    var longPressFired = false
                                                    var dialogShown = false
                                                    var dialogJob: Job? = null
                                                    val longPressJob = scope.launch {
                                                        delay(600)
                                                        if (!validateBeforeAttendance()) return@launch
                                                        val cur = currentFilteredAttendance[dateStr]
                                                        longPressFired = true
                                                        if (cur?.status == DayStatus.Absent) {
                                                            lamCong.unmarkDay(dateStr)
                                                            longPressFired = false
                                                        } else {
                                                            dialogJob = scope.launch {
                                                                delay(150)
                                                                dialogShown = true
                                                                customHoursDay = dateStr
                                                                customHoursInput = 6
                                                                showCustomHoursDialog = true
                                                            }
                                                        }
                                                    }
                                                    waitForUpOrCancellation()
                                                    longPressJob.cancel()
                                                    dialogJob?.cancel()
                                                    if (longPressFired && !dialogShown) {
                                                        lamCong.markDay(
                                                            date = dateStr,
                                                            status = DayStatus.Absent,
                                                            overtimeHours = 0.0,
                                                            jobTypeArg = if (isHaiNgayMode) currentJobType else "lam_cong",
                                                        )
                                                    } else if (!longPressFired && !dialogShown) {
                                                        handleDayTap(day)
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = "$day",
                                                fontFamily = CornerNookFonts.Rounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                lineHeight = 13.sp,
                                                color = tileFg,
                                                modifier = Modifier.alpha(if (isPaidFull) 0.7f else 1f),
                                            )
                                            if (isPaidPartial) {
                                                Text(
                                                    text = partialLabel,
                                                    fontFamily = CornerNookFonts.Rounded,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 8.5.sp,
                                                    lineHeight = 9.sp,
                                                    color = CN.accent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp),
                                                )
                                            } else {
                                                if (isHalf) {
                                                    Text(
                                                        text = "½",
                                                        fontFamily = CornerNookFonts.Rounded,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 8.sp,
                                                        lineHeight = 8.sp,
                                                        color = tileFg,
                                                        modifier = Modifier
                                                            .padding(top = 2.dp)
                                                            .alpha(if (isPaidFull) 0.55f else 0.8f),
                                                    )
                                                }
                                                if (isCustom && record?.customHours != null) {
                                                    Text(
                                                        text = "${fmtCompactNumber(record.customHours)}h",
                                                        fontFamily = CornerNookFonts.Rounded,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 8.sp,
                                                        lineHeight = 8.sp,
                                                        color = tileFg,
                                                        modifier = Modifier
                                                            .padding(top = 2.dp)
                                                            .alpha(if (isPaidFull) 0.55f else 0.8f),
                                                    )
                                                }
                                                if (hasOt && record != null) {
                                                    Text(
                                                        text = "+${fmtCompactNumber(record.overtimeHours)}h",
                                                        fontFamily = CornerNookFonts.Rounded,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 8.sp,
                                                        lineHeight = 8.sp,
                                                        color = CN.accent,
                                                        modifier = Modifier
                                                            .padding(top = 2.dp)
                                                            .alpha(if (isPaidFull) 0.65f else 1f),
                                                    )
                                                }
                                            }
                                        }

                                        if (isPaidFull) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                drawLine(
                                                    color = slashColor,
                                                    start = Offset(size.width * 0.14f, size.height * 0.86f),
                                                    end = Offset(size.width * 0.86f, size.height * 0.14f),
                                                    strokeWidth = size.minDimension * 0.09f,
                                                    cap = StrokeCap.Round,
                                                )
                                            }
                                        }
                                        if (isPeriodStart) {
                                            LcChevronLeft(
                                                size = 12.dp,
                                                tint = if (isToday && record == null) Color.White else CN.accent,
                                                strokeWidth = 3f,
                                                modifier = Modifier
                                                    .align(Alignment.CenterStart)
                                                    .padding(start = 1.dp),
                                            )
                                        }
                                        if (isPeriodEnd) {
                                            LcChevronRight(
                                                size = 12.dp,
                                                tint = if (isToday && record == null) Color.White else CN.accent,
                                                strokeWidth = 3f,
                                                modifier = Modifier
                                                    .align(Alignment.CenterEnd)
                                                    .padding(end = 1.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Legend
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LegendDot(color = CN.ink, label = t("legend_worked"))
                    LegendDot(color = CN.well, label = t("legend_half"))
                    LegendDot(color = CN.accentSoft, label = t("legend_absent"))
                    LegendDot(color = CN.accent, label = t("legend_today"))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(CN.ink),
                        ) {
                            val accentColor = CN.accent
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawLine(
                                    color = accentColor,
                                    start = Offset(size.width * 0.15f, size.height * 0.85f),
                                    end = Offset(size.width * 0.85f, size.height * 0.15f),
                                    strokeWidth = size.minDimension * 0.18f,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                        Text(t("legend_paid_full"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = CN.secondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CN.ink)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text("xxk", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 9.sp, color = CN.accent)
                        }
                        Text(t("legend_paid_partial"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = CN.secondary)
                    }
                }
                Text(
                    text = t("legend_hint"),
                    fontFamily = CornerNookFonts.Body,
                    fontSize = 11.sp,
                    color = CN.tertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                )
            }

            // Check-in status + Overtime buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isCurrentMonth) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(CircleShape)
                            .background(if (todayWorked) CN.ink else CN.surface),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (todayWorked) {
                            LcCheck(size = 20.dp, tint = CN.accent, strokeWidth = 2.5f)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = t("already_marked"),
                                fontFamily = CornerNookFonts.Rounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = CN.surface,
                            )
                        } else {
                            IcoAlertCircle(size = 20.dp, tint = CN.tertiary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = t("not_marked"),
                                fontFamily = CornerNookFonts.Rounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = CN.secondary,
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .then(if (!isCurrentMonth) Modifier.weight(1f) else Modifier)
                        .height(56.dp)
                        .alpha(if (targetIsCustomHours) 0.5f else 1f)
                        .clip(CircleShape)
                        .background(
                            when {
                                showOtPanel -> CN.accent
                                targetOtActive -> CN.accentSoft
                                else -> CN.surface
                            },
                        )
                        .clickable {
                            if (targetIsCustomHours) showValidation(t("ot_blocked_custom"))
                            else showOtPanel = !showOtPanel
                        }
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val otFg = when {
                        showOtPanel -> Color.White
                        targetOtActive -> CN.accent
                        else -> CN.ink
                    }
                    Text(
                        text = t("overtime_btn"),
                        fontFamily = CornerNookFonts.Rounded,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        lineHeight = 13.sp,
                        color = otFg,
                    )
                    if (selectedDay != null) {
                        Text(
                            text = "${t("day_num")} ${selectedDay!!.split("-")[2].toInt()}",
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            lineHeight = 10.sp,
                            color = otFg.copy(alpha = 0.75f),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            // Inline Overtime Panel
            AnimatedVisibility(
                visible = showOtPanel,
                enter = fadeIn(tween(180)) + expandVertically(tween(180)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(180)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(CN.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = t("ot_hours_label"),
                        fontFamily = CornerNookFonts.Body,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = CN.secondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OT_HOURS.forEach { h ->
                            val active = abs(panelHours - h) < 1e-6 && !showCustomOtHours
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .background(if (active) CN.ink else CN.well)
                                    .clickable {
                                        panelHours = h
                                        showCustomOtHours = false
                                        customOtHoursVal = ""
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${fmtCompactNumber(h)}h",
                                    fontFamily = CornerNookFonts.Rounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (active) CN.surface else CN.ink,
                                )
                            }
                        }
                        customOtHoursList.forEach { h ->
                            val active = abs(panelHours - h) < 1e-6 && !showCustomOtHours
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .background(if (active) CN.accent else CN.accentSoft)
                                    .clickable {
                                        panelHours = h
                                        showCustomOtHours = false
                                        customOtHoursVal = ""
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${fmtCompactNumber(h)}h",
                                    fontFamily = CornerNookFonts.Rounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (active) Color.White else CN.accent,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (showCustomOtHours) CN.ink else CN.well)
                                .clickable { showCustomOtHours = !showCustomOtHours }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            LcPlus(size = 14.dp, tint = if (showCustomOtHours) CN.surface else CN.secondary)
                            Text(
                                text = t("custom_hours_btn"),
                                fontFamily = CornerNookFonts.Rounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (showCustomOtHours) CN.surface else CN.secondary,
                            )
                        }
                    }

                    AnimatedVisibility(visible = showCustomOtHours, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        val addCustomOtHour = {
                            val v = customOtHoursVal.replace(",", ".").toDoubleOrNull()
                            if (v != null && v > 0.0) {
                                if (v !in OT_HOURS && v !in customOtHoursList) {
                                    val updated = (customOtHoursList + v).sorted()
                                    customOtHoursList = updated
                                    saveDoubleList(prefs, KEY_CUSTOM_OT_HOURS, updated)
                                }
                                panelHours = v
                                showCustomOtHours = false
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (customOtHoursVal.isEmpty()) {
                                    Text(t("custom_hours_placeholder"), fontFamily = CornerNookFonts.Rounded, fontSize = 13.sp, color = CN.tertiary)
                                }
                                BasicTextField(
                                    value = customOtHoursVal,
                                    onValueChange = { customOtHoursVal = it },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { addCustomOtHour() }),
                                    textStyle = TextStyle(
                                        fontFamily = CornerNookFonts.Rounded,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = CN.ink,
                                        textAlign = TextAlign.Center,
                                    ),
                                    cursorBrush = SolidColor(CN.ink),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Text(t("hour_label"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CN.secondary)
                            Box(
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(CircleShape)
                                    .background(CN.ink)
                                    .clickable { addCustomOtHour() }
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(t("action_add"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.surface)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(CN.canvas)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${t("salary_label").replace(":", "")} ${effectiveAdminSalary * workerCount}k + ${t("overtime_label").replace(":", "")} ${effectiveOvertimeRate}k × ${fmtCompactNumber(effectivePanelHours)}${t("ot_hour_unit")}",
                            fontFamily = CornerNookFonts.Body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = CN.secondary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${fmtCompactNumber((effectiveAdminSalary + effectiveOvertimeRate * effectivePanelHours) * workerCount)}k",
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = CN.ink,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(CN.accent)
                            .clickable {
                                if (!validateBeforeAttendance()) return@clickable
                                val targetDate = selectedDay ?: todayStr
                                val targetRec = filteredAttendance[targetDate]
                                if (targetRec?.customHours != null) {
                                    showValidation(t("ot_blocked_custom"))
                                    return@clickable
                                }
                                val hours = if (showCustomOtHours) (customOtHoursVal.replace(",", ".").toDoubleOrNull() ?: 0.0) else panelHours
                                tryMarkWorked(targetDate) {
                                    lamCong.markDay(
                                        date = targetDate,
                                        status = DayStatus.Worked,
                                        overtimeHours = hours,
                                        workerCount = workerCount,
                                        customHours = null,
                                        workerName = activeWorker?.name,
                                        gardenOwnerName = activeGarden?.name,
                                        salarySnap = effectiveAdminSalary.toDouble(),
                                        otRateSnap = effectiveOvertimeRate.toDouble(),
                                        jobTypeArg = if (isHaiNgayMode) jobType else "lam_cong",
                                    )
                                }
                                selectedDay = null
                                showOtPanel = false
                                showCustomOtHours = false
                                customOtHoursVal = ""
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (selectedDay != null) "${t("confirm_day")} ${selectedDay!!.split("-")[2].toInt()}" else t("confirm_today"),
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White,
                        )
                    }
                }
            }

            // 3-Stat row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(CN.surface)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "$workedCount",
                        fontFamily = CornerNookFonts.Rounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp,
                        lineHeight = 28.sp,
                        color = CN.ink,
                    )
                    if (hasPartialDays) {
                        Text(
                            text = "(${fmtCompactNumber(workedDaysDisplay)})",
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            lineHeight = 10.sp,
                            color = CN.secondary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Text(
                        text = t("worked_stat"),
                        fontFamily = CornerNookFonts.Body,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = CN.secondary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(CN.surface)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "$absentDays",
                        fontFamily = CornerNookFonts.Rounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp,
                        lineHeight = 28.sp,
                        color = if (absentDays > 0) CN.accent else CN.ink,
                    )
                    Text(
                        text = t("absent_stat"),
                        fontFamily = CornerNookFonts.Body,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = CN.secondary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(CN.surface)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = fmtCompactNumber(totalOtHours),
                        fontFamily = CornerNookFonts.Rounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp,
                        lineHeight = 28.sp,
                        color = CN.ink,
                    )
                    Text(
                        text = t("ot_stat"),
                        fontFamily = CornerNookFonts.Body,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = CN.secondary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }

            // Collapsible group work toggle card (default hidden, always shows worker count status)
            val groupCardChevron by animateFloatAsState(if (groupCardExpanded) 90f else 0f, label = "groupCardChevron")
            val groupCountStatusText = when {
                workerCount == 2 -> t("worker_count_pair")
                workerCount >= 6 -> "${t("worker_count_group")} ($workerCount)"
                workerCount >= 3 -> "${t("worker_count_family")} ($workerCount)"
                else -> "1 ${t("worker_unit_person")}"
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(CN.surface),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { groupCardExpanded = !groupCardExpanded }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(CN.ink),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoNhom(size = 18.dp, tint = CN.inkInverse)
                        }
                        Text(
                            text = t("group_work_toggle"),
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = CN.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (workerCount > 1) CN.accentSoft else CN.well)
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (workerCount > 1) {
                                IcoNhom(size = 13.dp, tint = CN.accent)
                            } else {
                                FilledPersonGlyph(size = 12.dp, tint = CN.secondary)
                            }
                            Text(
                                text = groupCountStatusText,
                                fontFamily = CornerNookFonts.Rounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (workerCount > 1) CN.accent else CN.secondary,
                                maxLines = 1,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(CN.well),
                            contentAlignment = Alignment.Center,
                        ) {
                            LcChevronRight(
                                size = 14.dp,
                                tint = CN.ink,
                                modifier = Modifier.rotate(groupCardChevron),
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = groupCardExpanded,
                    enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(200)) + fadeOut(tween(200)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = groupCountStatusText,
                                fontFamily = CornerNookFonts.Body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = CN.secondary,
                            )
                            Switch(
                                checked = workerRowOpen,
                                onCheckedChange = { checked ->
                                    workerRowOpen = checked
                                    prefs.edit().putBoolean(workerRowOpenKey, checked).apply()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CN.surface,
                                    checkedTrackColor = CN.ink,
                                    uncheckedThumbColor = CN.surface,
                                    uncheckedTrackColor = CN.well,
                                    uncheckedBorderColor = Color.Transparent,
                                ),
                            )
                        }
                        AnimatedVisibility(
                            visible = workerRowOpen,
                            enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                            exit = shrinkVertically(tween(200)) + fadeOut(tween(200)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                WorkerCountIcons(
                                    count = workerCount,
                                    onChange = handleWorkerCountChange,
                                    slots = slots,
                                    onLongPress = { idx -> editingSlotIdx = idx },
                                    onOpenSlots = { showWorkerSlotsPopup = true },
                                    t = t,
                                )
                                if (autoWorkerSaveStatus == "saving" || autoWorkerSaveStatus == "saved") {
                                    Row(
                                        modifier = Modifier.padding(top = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (autoWorkerSaveStatus == "saving") {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                color = CN.ink,
                                                trackColor = CN.well,
                                                strokeWidth = 2.dp,
                                            )
                                            Text(
                                                text = t("auto_saving"),
                                                fontFamily = CornerNookFonts.Body,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.sp,
                                                color = CN.secondary,
                                            )
                                        } else {
                                            LcCheckCircle(size = 14.dp, tint = CN.ink)
                                            Text(
                                                text = t("auto_saved"),
                                                fontFamily = CornerNookFonts.Rounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = CN.ink,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Collapsible dark income breakdown card
            val incomeDisabled = workedCount == 0 && absentDays == 0
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(CN.surface),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (incomeDisabled) 0.4f else 1f)
                        .clickable(enabled = !incomeDisabled) {
                            if (!validateBeforeAttendance()) return@clickable
                            showIncome = !showIncome
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(CN.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoDollar(size = 16.dp, tint = CN.accent)
                        }
                        Text(
                            text = t("calc_month_income"),
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = CN.ink,
                        )
                    }
                    LcChevronRight(
                        size = 16.dp,
                        tint = CN.tertiary,
                        modifier = Modifier.rotate(incomeChevronAngle),
                    )
                }

                AnimatedVisibility(visible = showIncome, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(CN.cardInkBg)
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (multiBaseRates) {
                                baseByRate.entries.sortedByDescending { it.key }.forEach { (rate, bucket) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${fmtCompactNumber(bucket.units)} ${t("days_unit")} × ${fmtCompactNumber(rate)}k",
                                            fontFamily = CornerNookFonts.Body,
                                            fontSize = 12.sp,
                                            color = CN.cardInkMuted,
                                        )
                                        Text(
                                            text = "${fmtViInt(bucket.income)} đ",
                                            fontFamily = CornerNookFonts.Rounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = CN.cardInkFg,
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${fmtCompactNumber(workedDaysDisplay)} ${t("days_unit")} × ${effectiveAdminSalary}k",
                                        fontFamily = CornerNookFonts.Body,
                                        fontSize = 12.sp,
                                        color = CN.cardInkMuted,
                                    )
                                    Text(
                                        text = "${fmtViInt(baseIncome)} đ",
                                        fontFamily = CornerNookFonts.Rounded,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = CN.cardInkFg,
                                    )
                                }
                            }

                            if (otIncome > 0.0) {
                                if (multiOtRates) {
                                    otByRate.entries.sortedByDescending { it.key }.forEach { (rate, bucket) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "${fmtCompactNumber(bucket.units)}h ${t("ot_hours_short")} × ${fmtCompactNumber(rate)}k",
                                                fontFamily = CornerNookFonts.Body,
                                                fontSize = 12.sp,
                                                color = CN.cardInkMuted,
                                            )
                                            Text(
                                                text = "+${fmtViInt(bucket.income)} đ",
                                                fontFamily = CornerNookFonts.Rounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = CN.cardInkFg,
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${fmtCompactNumber(totalOtHours)}h ${t("ot_hours_short")} × ${effectiveOvertimeRate}k",
                                            fontFamily = CornerNookFonts.Body,
                                            fontSize = 12.sp,
                                            color = CN.cardInkMuted,
                                        )
                                        Text(
                                            text = "+${fmtViInt(otIncome)} đ",
                                            fontFamily = CornerNookFonts.Rounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = CN.cardInkFg,
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.12f)),
                            )
                            Column {
                                Text(
                                    text = t("month_income"),
                                    fontFamily = CornerNookFonts.Body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = CN.cardInkMuted,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                                Text(
                                    text = "${fmtViInt(displayIncome)} đ",
                                    fontFamily = CornerNookFonts.Rounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 32.sp,
                                    lineHeight = 32.sp,
                                    letterSpacing = (-0.6).sp,
                                    color = CN.accent,
                                )
                            }
                        }

                        // Divide by pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LcDivide(size = 16.dp, tint = CN.secondary)
                            Text(
                                text = t("divide_label"),
                                fontFamily = CornerNookFonts.Body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = CN.secondary,
                            )
                            listOf(2, 3, 4).forEach { n ->
                                val active = divideBy == n
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) CN.ink else CN.well)
                                        .clickable {
                                            divideBy = if (active) null else n
                                            showCustomDivide = false
                                            customDivideInput = ""
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = "$n",
                                        fontFamily = CornerNookFonts.Rounded,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (active) CN.surface else CN.ink,
                                    )
                                }
                            }
                            if (showCustomDivide) {
                                val divFocus = remember { FocusRequester() }
                                LaunchedEffect(Unit) { runCatching { divFocus.requestFocus() } }
                                val commitDivide = {
                                    val v = customDivideInput.toIntOrNull()
                                    if (v != null && v >= 2) divideBy = v
                                    showCustomDivide = false
                                    customDivideInput = ""
                                }
                                Box(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .height(34.dp)
                                        .clip(CircleShape)
                                        .background(CN.well)
                                        .border(2.dp, CN.ink, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicTextField(
                                        value = customDivideInput,
                                        onValueChange = { customDivideInput = it.filter(Char::isDigit) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { commitDivide() }),
                                        textStyle = TextStyle(
                                            fontFamily = CornerNookFonts.Rounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = CN.ink,
                                            textAlign = TextAlign.Center,
                                        ),
                                        cursorBrush = SolidColor(CN.ink),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(divFocus),
                                    )
                                }
                            } else {
                                val isCustomDiv = divideBy != null && divideBy !in listOf(2, 3, 4)
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isCustomDiv) CN.ink else CN.well)
                                        .clickable {
                                            showCustomDivide = true
                                            customDivideInput = ""
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = if (isCustomDiv) "$divideBy" else "+",
                                        fontFamily = CornerNookFonts.Rounded,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (isCustomDiv) CN.surface else CN.ink,
                                    )
                                }
                            }
                            if (divideBy != null) {
                                Spacer(Modifier.weight(1f))
                                Box(
                                    modifier = Modifier
                                        .clickable {
                                            divideBy = null
                                            showCustomDivide = false
                                            customDivideInput = ""
                                        }
                                        .padding(4.dp),
                                ) {
                                    LcX(size = 16.dp, tint = CN.tertiary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Gear dropdown popup
        if (showOtMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showOtMenu = false },
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 60.dp, end = 20.dp)
                        .width(224.dp)
                        .shadow(16.dp, RoundedCornerShape(22.dp))
                        .clip(RoundedCornerShape(22.dp))
                        .background(CN.surface)
                        .padding(vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showOtMenu = false
                                showEndPeriodConfirm = true
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(CN.well),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoLich(size = 16.dp, tint = CN.ink)
                        }
                        Text(
                            text = t("end_period_menu"),
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = CN.ink,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .height(1.dp)
                            .background(CN.hairline),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showOtMenu = false
                                showResetConfirm = true
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(CN.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoEraser(size = 16.dp, tint = CN.accent)
                        }
                        Text(
                            text = t("reset_month"),
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = CN.accent,
                        )
                    }
                }
            }
        }

        // Validation Toast
        AnimatedVisibility(
            visible = validationMsg != null,
            enter = fadeIn(tween(240, easing = CNMotion.EaseOutExpo)) +
                slideInVertically(CNMotion.OffsetSpring) { it / 2 },
            exit = fadeOut(tween(180, easing = CNMotion.EaseOutSoft)) +
                slideOutVertically(tween(200, easing = CNMotion.EaseOutSoft)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 142.dp, start = 16.dp, end = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .shadow(16.dp, CircleShape)
                    .clip(CircleShape)
                    .background(CN.cardInkBg)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PephanLogoMark(size = 18.dp, variant = PephanLogoVariant.Light)
                Text(
                    text = validationMsg ?: "",
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = CN.cardInkFg,
                )
            }
        }
    }

    // ── Dialogs / Bottom Sheets ──

    if (editingSlotIdx != null) {
        val idx = editingSlotIdx!!
        val latestSlot = loadSlots(prefs, activeDate).getOrNull(idx) ?: slots.getOrNull(idx) ?: DEFAULT_SLOT
        WorkerSlotDialog(
            prefs = prefs,
            slotIdx = idx,
            activeDate = activeDate,
            slot = latestSlot,
            onSave = { updateSlot(idx, it) },
            onClose = { editingSlotIdx = null },
            t = t,
        )
    }

    if (showWorkerSlotsPopup) {
        WorkerSlotsPopup(
            prefs = prefs,
            count = workerCount,
            slots = slots,
            onClose = { showWorkerSlotsPopup = false },
            onEditSlot = { idx ->
                showWorkerSlotsPopup = false
                editingSlotIdx = idx
            },
            t = t,
            adminSalary = effectiveAdminSalary,
            overtimeRate = effectiveOvertimeRate,
        )
    }

    if (showEndPeriodConfirm) {
        Dialog(onDismissRequest = { showEndPeriodConfirm = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showEndPeriodConfirm = false }
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 384.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(CN.surface)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(CN.well),
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoLich(size = 32.dp, tint = CN.ink)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(t("end_period_confirm_title"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = CN.ink, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(4.dp))
                    Text(t("end_period_confirm_body"), fontFamily = CornerNookFonts.Body, fontSize = 13.sp, color = CN.secondary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(20.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable { showEndPeriodConfirm = false }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(t("cancel_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CN.ink)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(CN.ink)
                                .clickable {
                                    requirePin {
                                        val ok = lamCong.endPeriod(selectedDay ?: todayStr)
                                        showEndPeriodConfirm = false
                                        if (!ok) {
                                            val msg = t("end_period_no_data")
                                            if (onToast != null) onToast(msg) else showValidation(msg)
                                        }
                                    }
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(t("end_period_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CN.surface)
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        Dialog(onDismissRequest = { showResetConfirm = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showResetConfirm = false }
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 384.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(CN.surface)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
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
                    Text(t("reset_confirm_title"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = CN.ink, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(4.dp))
                    Text(t("reset_confirm_body"), fontFamily = CornerNookFonts.Body, fontSize = 13.sp, color = CN.secondary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(20.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable { showResetConfirm = false }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(t("cancel_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CN.ink)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(CN.accent)
                                .clickable {
                                    requirePin {
                                        lamCong.resetAll()
                                        showResetConfirm = false
                                    }
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(t("reset_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showJobDialog) {
        BottomSheetFrame(onDismiss = { showJobDialog = false }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t("job_dialog_title"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = CN.ink)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CN.well)
                        .clickable { showJobDialog = false },
                    contentAlignment = Alignment.Center,
                ) {
                    LcX(size = 16.dp, tint = CN.ink, strokeWidth = 2.2f)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                allJobTypes.forEach { j ->
                    val isSel = jobType == j.key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (isSel) CN.ink else CN.well)
                            .clickable {
                                appState.setJobType(j.key)
                                showJobDialog = false
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (j.key) {
                            "hai_ca_phe" -> IcoCaPheLogo(size = 24.dp, tint = if (isSel) CN.surface else CN.ink)
                            "hai_tieu" -> IcoTieuLogo(size = 24.dp, tint = if (isSel) CN.surface else CN.ink)
                        }
                        Text(
                            text = j.label,
                            fontFamily = CornerNookFonts.Rounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (isSel) CN.surface else CN.ink,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSel) {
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
            }
        }
    }

    if (showAdminDialog) {
        BottomSheetFrame(onDismiss = { showAdminDialog = false }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t("admin_salary_label"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = CN.ink)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CN.well)
                        .clickable { showAdminDialog = false },
                    contentAlignment = Alignment.Center,
                ) {
                    LcX(size = 16.dp, tint = CN.ink, strokeWidth = 2.2f)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${t("salary_label")} (k)", fontFamily = CornerNookFonts.Body, fontSize = 12.sp, color = CN.secondary)
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CN.well)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${effectiveAdminSalary}k · 1h = ${fmtCompactNumber(effectiveAdminSalary / 8.0)}k",
                        fontFamily = CornerNookFonts.Rounded,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = CN.ink,
                    )
                }
            }
            // 4-column grid
            val salaryItems = buildList {
                ADMIN_SALARIES.forEach { add(it to false) }
                customSalaries.forEach { add(it to true) }
            }
            val totalSalaryCells = salaryItems.size + 1
            val salaryRows = (totalSalaryCells + 3) / 4
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0 until salaryRows) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in 0 until 4) {
                            val idx = r * 4 + c
                            when {
                                idx < salaryItems.size -> {
                                    val (v, isCustom) = salaryItems[idx]
                                    val isSel = if (isCustom) {
                                        effectiveAdminSalary == v && !showCustomSalaryInput
                                    } else {
                                        effectiveAdminSalary == v && v !in customSalaries && !showCustomSalaryInput
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                when {
                                                    isCustom && isSel -> CN.accent
                                                    isCustom -> CN.accentSoft
                                                    isSel -> CN.ink
                                                    else -> CN.well
                                                },
                                            )
                                            .clickable {
                                                lamCong.setAdminSalary(v)
                                                showAdminDialog = false
                                            }
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${v}k",
                                            fontFamily = CornerNookFonts.Rounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = when {
                                                isCustom && isSel -> Color.White
                                                isCustom -> CN.accent
                                                isSel -> CN.surface
                                                else -> CN.ink
                                            },
                                        )
                                    }
                                }
                                idx == salaryItems.size -> {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (showCustomSalaryInput) CN.ink else CN.well)
                                            .clickable { showCustomSalaryInput = !showCustomSalaryInput }
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        LcPlus(size = 20.dp, tint = if (showCustomSalaryInput) CN.surface else CN.secondary)
                                    }
                                }
                                else -> Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(visible = showCustomSalaryInput, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                val addSalary = {
                    val v = customSalaryVal.toIntOrNull()
                    if (v != null && v > 0) {
                        if (v !in ADMIN_SALARIES && v !in customSalaries) {
                            val updated = (customSalaries + v).sorted()
                            customSalaries = updated
                            saveIntList(prefs, KEY_CUSTOM_SALARIES, updated)
                        }
                        lamCong.setAdminSalary(v)
                        customSalaryVal = ""
                        showCustomSalaryInput = false
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (customSalaryVal.isEmpty()) {
                            Text(t("custom_salary_placeholder"), fontFamily = CornerNookFonts.Rounded, fontSize = 13.sp, color = CN.tertiary)
                        }
                        BasicTextField(
                            value = customSalaryVal,
                            onValueChange = { customSalaryVal = it.filter(Char::isDigit) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { addSalary() }),
                            textStyle = TextStyle(
                                fontFamily = CornerNookFonts.Rounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = CN.ink,
                                textAlign = TextAlign.Center,
                            ),
                            cursorBrush = SolidColor(CN.ink),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Text("k", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CN.secondary)
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(CN.accent)
                            .clickable { addSalary() }
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(t("action_add"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(CN.ink)
                    .clickable(onClick = saveSalaryPreset)
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LcCheck(size = 16.dp, tint = CN.surface, strokeWidth = 2.4f)
                Spacer(Modifier.width(8.dp))
                Text(t("save_salary_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CN.surface)
            }
        }
    }

    if (showCustomHoursDialog && customHoursDay != null) {
        val targetDayStr = customHoursDay!!
        BottomSheetFrame(onDismiss = { showCustomHoursDialog = false }, bottomPadding = 40.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t("custom_hours_title"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = CN.ink)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CN.well)
                        .clickable { showCustomHoursDialog = false },
                    contentAlignment = Alignment.Center,
                ) {
                    LcX(size = 16.dp, tint = CN.ink, strokeWidth = 2.2f)
                }
            }
            Text(
                text = "${t("day_num")} ${targetDayStr.split("-")[2].toInt()} — 1${t("ot_hour_unit")} = ${fmtCompactNumber(effectiveAdminSalary / 8.0)}k",
                fontFamily = CornerNookFonts.Body,
                fontSize = 12.sp,
                color = CN.secondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                (1..7).forEach { h ->
                    val sel = customHoursInput == h
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) CN.ink else CN.well)
                            .clickable { customHoursInput = h }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${h}h", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (sel) CN.surface else CN.ink)
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(CN.canvas)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$customHoursInput${t("ot_hour_unit")} × ${fmtCompactNumber(effectiveAdminSalary / 8.0)}k" + if (workerCount > 1) " × $workerCount" else "",
                    fontFamily = CornerNookFonts.Body,
                    fontSize = 13.sp,
                    color = CN.secondary,
                )
                Text(
                    text = "${fmtVi((effectiveAdminSalary / 8.0) * customHoursInput * workerCount)}k",
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = CN.ink,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(CN.well)
                        .clickable { showCustomHoursDialog = false }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(t("cancel_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CN.ink)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(CN.accent)
                        .clickable {
                            if (!validateBeforeAttendance()) return@clickable
                            tryMarkWorked(targetDayStr) {
                                lamCong.markDay(
                                    date = targetDayStr,
                                    status = DayStatus.Worked,
                                    overtimeHours = 0.0,
                                    workerCount = workerCount,
                                    customHours = customHoursInput.toDouble(),
                                    workerName = activeWorker?.name,
                                    gardenOwnerName = activeGarden?.name,
                                    salarySnap = effectiveAdminSalary.toDouble(),
                                    otRateSnap = effectiveOvertimeRate.toDouble(),
                                    jobTypeArg = if (isHaiNgayMode) jobType else "lam_cong",
                                )
                            }
                            showCustomHoursDialog = false
                            customHoursDay = null
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(t("confirm_today"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                }
            }
        }
    }

    if (showRateDialog) {
        BottomSheetFrame(onDismiss = { showRateDialog = false }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t("ot_rate_label"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = CN.ink)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CN.well)
                        .clickable { showRateDialog = false },
                    contentAlignment = Alignment.Center,
                ) {
                    LcX(size = 16.dp, tint = CN.ink, strokeWidth = 2.2f)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CN.well)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text("1h = ${effectiveOvertimeRate}k", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.ink)
                }
            }
            val rateItems = buildList {
                OVERTIME_RATES.forEach { add(it to false) }
                customRates.forEach { add(it to true) }
            }
            val totalRateCells = rateItems.size + 1
            val rateRows = (totalRateCells + 3) / 4
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0 until rateRows) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in 0 until 4) {
                            val idx = r * 4 + c
                            when {
                                idx < rateItems.size -> {
                                    val (v, isCustom) = rateItems[idx]
                                    val isSel = if (isCustom) {
                                        effectiveOvertimeRate == v && !showCustomRateInput
                                    } else {
                                        effectiveOvertimeRate == v && v !in customRates && !showCustomRateInput
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                when {
                                                    isCustom && isSel -> CN.accent
                                                    isCustom -> CN.accentSoft
                                                    isSel -> CN.ink
                                                    else -> CN.well
                                                },
                                            )
                                            .clickable {
                                                lamCong.setOvertimeRate(v)
                                                showRateDialog = false
                                            }
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${v}k",
                                            fontFamily = CornerNookFonts.Rounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = when {
                                                isCustom && isSel -> Color.White
                                                isCustom -> CN.accent
                                                isSel -> CN.surface
                                                else -> CN.ink
                                            },
                                        )
                                    }
                                }
                                idx == rateItems.size -> {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (showCustomRateInput) CN.ink else CN.well)
                                            .clickable { showCustomRateInput = !showCustomRateInput }
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        LcPlus(size = 20.dp, tint = if (showCustomRateInput) CN.surface else CN.secondary)
                                    }
                                }
                                else -> Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(visible = showCustomRateInput, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                val addRate = {
                    val v = customRateVal.toIntOrNull()
                    if (v != null && v > 0) {
                        if (v !in OVERTIME_RATES && v !in customRates) {
                            val updated = (customRates + v).sorted()
                            customRates = updated
                            saveIntList(prefs, KEY_CUSTOM_RATES, updated)
                        }
                        lamCong.setOvertimeRate(v)
                        customRateVal = ""
                        showCustomRateInput = false
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (customRateVal.isEmpty()) {
                            Text(t("custom_rate_placeholder"), fontFamily = CornerNookFonts.Rounded, fontSize = 13.sp, color = CN.tertiary)
                        }
                        BasicTextField(
                            value = customRateVal,
                            onValueChange = { customRateVal = it.filter(Char::isDigit) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { addRate() }),
                            textStyle = TextStyle(
                                fontFamily = CornerNookFonts.Rounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = CN.ink,
                                textAlign = TextAlign.Center,
                            ),
                            cursorBrush = SolidColor(CN.ink),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Text("k", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CN.secondary)
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(CN.accent)
                            .clickable { addRate() }
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(t("action_add"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                    }
                }
            }
        }
    }

    if (showPinVerify) {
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

    if (dupWarn != null) {
        val warn = dupWarn!!
        BottomSheetFrame(onDismiss = { dupWarn = null }, scrimAlpha = 0.4f, bottomPadding = 40.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(bottom = 16.dp),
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
                    Text(t("dup_warn_title"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = CN.ink)
                    Text(fmtDmy(warn.dateStr), fontFamily = CornerNookFonts.Body, fontSize = 12.sp, color = CN.secondary)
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
                    text = "${t("day_num")} ${warn.dateStr.split("-")[2].toInt()} ${t("dup_warn_body_mid")} ${warn.jobLabel}.\n${t("dup_warn_body_q")}",
                    fontFamily = CornerNookFonts.Body,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = CN.accent,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(CN.well)
                        .clickable { dupWarn = null }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(t("cancel_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CN.ink)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(CN.accent)
                        .clickable {
                            warn.pendingFn()
                            dupWarn = null
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(t("dup_warn_confirm"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color),
        )
        Text(label, fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = CN.secondary)
    }
}
