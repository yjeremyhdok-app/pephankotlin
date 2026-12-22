package com.yjorimhdok.pephan.pages

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.components.GardenSwitchFAB
import com.yjorimhdok.pephan.components.JobTypeBadge
import com.yjorimhdok.pephan.components.PinDialog
import com.yjorimhdok.pephan.components.PinDialogFlow
import com.yjorimhdok.pephan.components.SwitchFAB
import com.yjorimhdok.pephan.components.icons.IcoCaPheLogo
import com.yjorimhdok.pephan.components.icons.IcoHopTac
import com.yjorimhdok.pephan.components.icons.IcoInbox
import com.yjorimhdok.pephan.components.icons.IcoTieuLogo
import com.yjorimhdok.pephan.components.icons.IcoTrendingUp
import com.yjorimhdok.pephan.components.icons.IconKhoan
import com.yjorimhdok.pephan.components.icons.IconLich
import com.yjorimhdok.pephan.components.icons.IconLichSu
import com.yjorimhdok.pephan.components.icons.IconNguoi
import com.yjorimhdok.pephan.components.rememberAvatarBitmap
import com.yjorimhdok.pephan.components.rememberOwnerAvatar
import com.yjorimhdok.pephan.components.rememberWorkerAvatar
import com.yjorimhdok.pephan.components.ui.EmptyState
import com.yjorimhdok.pephan.hooks.DayRecord
import com.yjorimhdok.pephan.hooks.DayStatus
import com.yjorimhdok.pephan.hooks.WorkPeriod
import com.yjorimhdok.pephan.hooks.calcDayIncome
import com.yjorimhdok.pephan.hooks.periodContainsDate
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLamCong
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.LocalGardenOwner
import com.yjorimhdok.pephan.lib.LocalRecord
import com.yjorimhdok.pephan.lib.LocalWorker
import com.yjorimhdok.pephan.lib.MAX_COL_BAGS
import com.yjorimhdok.pephan.lib.PERIOD_RAINBOW
import com.yjorimhdok.pephan.lib.RecordInput
import com.yjorimhdok.pephan.lib.SecondaryJobData
import com.yjorimhdok.pephan.lib.SoundEngine
import com.yjorimhdok.pephan.lib.calcSecondaryTotal
import com.yjorimhdok.pephan.lib.calcSlotsTotalIncome
import com.yjorimhdok.pephan.lib.computeTotalBags
import com.yjorimhdok.pephan.lib.copyTextNative
import com.yjorimhdok.pephan.lib.formatBagCount
import com.yjorimhdok.pephan.lib.getAllSecondaryJobs
import com.yjorimhdok.pephan.lib.getDayName
import com.yjorimhdok.pephan.lib.getRecordCoopCount
import com.yjorimhdok.pephan.lib.getRecordPartnerIds
import com.yjorimhdok.pephan.lib.getRecordPrice
import com.yjorimhdok.pephan.lib.getRecordTotalBags
import com.yjorimhdok.pephan.lib.getSecondaryJob
import com.yjorimhdok.pephan.lib.hasPin
import com.yjorimhdok.pephan.lib.normalizeBagValue
import com.yjorimhdok.pephan.lib.normalizeColBagValue
import com.yjorimhdok.pephan.lib.normalizeColBags
import com.yjorimhdok.pephan.lib.setSecondaryJob
import com.yjorimhdok.pephan.theme.CN
import com.yjorimhdok.pephan.theme.CornerNookFonts
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/history.tsx
 */
private const val HIST_CUSTOM_JOBS_KEY = "pephan_custom_hai_khoans"
private const val HIST_COMBINE_KEY = "pephan_combine_mode"

private data class HistCustomJob(val key: String, val label: String, val calcType: String? = null)
private data class HistCombineMode(val enabled: Boolean = false, val jobs: List<String> = emptyList())

private data class HistKhoanExtra(
    val holeCount: Double? = null,
    val pricePerHole: Double? = null,
    val areaValue: Double? = null,
    val pricePerArea: Double? = null,
    val workerCount: Int? = null,
    val lamChung: Boolean = false,
    val workerIds: List<Int> = emptyList(),
)

private data class HistHoSession(val workerIds: List<Int> = emptyList(), val gardenId: Int? = null)

private data class HistLcEntry(
    val date: String,
    val status: String,
    val overtimeHours: Double,
    val workerCount: Int? = null,
    val customHours: Double? = null,
    val adminSalarySnapshot: Double? = null,
    val overtimeRateSnapshot: Double? = null,
    val workerName: String? = null,
    val gardenOwnerName: String? = null,
    val jobType: String? = null,
)

private sealed class HistMergedEntry(val date: String, val key: String) {
    class Khoan(val record: LocalRecord, val secIncome: Double) :
        HistMergedEntry(record.date, "khoan-${record.id}")
    class Ngay(date: String, val entry: DayRecord) :
        HistMergedEntry(date, "ngay-$date")
    class SecOnly(date: String, val secJob: SecondaryJobData) :
        HistMergedEntry(date, "sec-$date")
}

private data class HistBreakdownRow(
    val date: String,
    val valueStr: String,
    val income: Double,
    val type: String, // "khoan" | "ngay" | "sec_only"
)

private data class HistCombineEntry(
    val date: String,
    val jobType: String,
    val income: Double,
    val isNgay: Boolean = false,
    val salary: Double? = null,
    val workerCount: Int? = null,
    val overtimeHours: Double? = null,
    val customHours: Double? = null,
    val totalKg: Double? = null,
    val totalBags: Double? = null,
    val pricePerKg: Double? = null,
    val holeCount: Double? = null,
    val pricePerHole: Double? = null,
    val areaValue: Double? = null,
    val pricePerArea: Double? = null,
)

private fun histGetCustomJobList(prefs: SharedPreferences): List<HistCustomJob> = try {
    val raw = prefs.getString(HIST_CUSTOM_JOBS_KEY, "[]") ?: "[]"
    val arr = JSONArray(raw)
    buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val k = obj.optString("key", "")
            val l = obj.optString("label", "")
            val ct = if (obj.has("calcType") && !obj.isNull("calcType")) obj.optString("calcType") else null
            if (k.isNotEmpty()) add(HistCustomJob(k, l, ct))
        }
    }
} catch (_: Throwable) {
    emptyList()
}

private fun histGetCustomJobLabel(prefs: SharedPreferences, key: String): String =
    histGetCustomJobList(prefs).find { it.key == key }?.label ?: key

private fun histGetCalcTypeForJob(prefs: SharedPreferences, key: String): String? =
    histGetCustomJobList(prefs).find { it.key == key }?.calcType

private fun histLoadCombineMode(prefs: SharedPreferences): HistCombineMode = try {
    val raw = prefs.getString(HIST_COMBINE_KEY, """{"enabled":false,"jobs":[]}""") ?: "{}"
    val obj = JSONObject(raw)
    val enabled = obj.optBoolean("enabled", false)
    val arr = obj.optJSONArray("jobs") ?: JSONArray()
    val jobs = List(arr.length()) { arr.optString(it) }.filter { it.isNotEmpty() }
    HistCombineMode(enabled, jobs)
} catch (_: Throwable) {
    HistCombineMode()
}

private fun histHoLikePrefix(ct: String?): String = when (ct) {
    "bao" -> "pephan_bao"
    "san_luong_kg" -> "pephan_slkg"
    else -> "pephan_ho"
}

private fun histLoadHoSession(prefs: SharedPreferences, jt: String, date: String, ct: String?): HistHoSession = try {
    val raw = prefs.getString("${histHoLikePrefix(ct)}_session_${jt}_${date}", "{}") ?: "{}"
    val obj = JSONObject(raw)
    val arr = obj.optJSONArray("workerIds")
    val ids = if (arr != null) List(arr.length()) { arr.optInt(it) }.filter { it > 0 } else emptyList()
    val gid = if (obj.has("gardenId") && !obj.isNull("gardenId")) obj.optInt("gardenId") else null
    HistHoSession(ids, gid)
} catch (_: Throwable) {
    HistHoSession()
}

private fun parseKhoanExtraObj(raw: String?): HistKhoanExtra {
    if (raw.isNullOrEmpty()) return HistKhoanExtra()
    return try {
        val o = JSONObject(raw)
        val idsArr = o.optJSONArray("workerIds")
        val ids = if (idsArr != null) List(idsArr.length()) { idsArr.optInt(it) }.filter { it > 0 } else emptyList()
        HistKhoanExtra(
            holeCount = if (o.has("holeCount") && !o.isNull("holeCount")) o.optDouble("holeCount").takeIf { it.isFinite() } else null,
            pricePerHole = if (o.has("pricePerHole") && !o.isNull("pricePerHole")) o.optDouble("pricePerHole").takeIf { it.isFinite() } else null,
            areaValue = if (o.has("areaValue") && !o.isNull("areaValue")) o.optDouble("areaValue").takeIf { it.isFinite() } else null,
            pricePerArea = if (o.has("pricePerArea") && !o.isNull("pricePerArea")) o.optDouble("pricePerArea").takeIf { it.isFinite() } else null,
            workerCount = if (o.has("workerCount") && !o.isNull("workerCount")) o.optInt("workerCount") else null,
            lamChung = o.optBoolean("lamChung", false),
            workerIds = ids,
        )
    } catch (_: Throwable) {
        HistKhoanExtra()
    }
}

private fun histLoadKhoanExtra(
    prefs: SharedPreferences,
    jt: String,
    wid: Int,
    gid: Int,
    date: String,
    ct: String?,
): HistKhoanExtra {
    if (ct != null) {
        return parseKhoanExtraObj(prefs.getString("pephan_khoan_extra_${jt}_${ct}_${wid}_${gid}_${date}", null))
    }
    val old = parseKhoanExtraObj(prefs.getString("pephan_khoan_extra_${jt}_${wid}_${gid}_${date}", null))
    if (old.holeCount != null || old.areaValue != null) return old
    val hoData = parseKhoanExtraObj(prefs.getString("pephan_ho_data_${jt}_${date}", null))
    if (hoData.holeCount != null || hoData.pricePerHole != null) return hoData
    return old
}

private fun histCalcKhoanIncome(extra: HistKhoanExtra, calcType: String?, fallbackPrice: Double?): Double {
    if (calcType == "ho" || calcType == "bao" || calcType == "san_luong_kg") {
        val hc = extra.holeCount ?: 0.0
        val pph = extra.pricePerHole ?: 0.0
        val wc = extra.workerCount ?: 1
        return (hc * pph * 1000.0) / max(1, wc)
    }
    if (calcType == "sao_hecta") {
        val ppa = extra.pricePerArea ?: 0.0
        val wc = max(1, extra.workerCount ?: 1)
        val price = if (ppa > 0.0) ppa else (fallbackPrice ?: 0.0)
        return if (price > 0.0) round((price * 1000.0) / wc) else 0.0
    }
    return 0.0
}

private fun histGetJobShortLabel(prefs: SharedPreferences, jt: String, t: (String) -> String): String = when (jt) {
    "lam_cong" -> t("badge_lam_ngay")
    "hai_ca_phe" -> t("job_hai_ca_phe")
    "hai_tieu" -> t("job_hai_tieu")
    else -> histGetCustomJobLabel(prefs, jt)
}

private fun histFmtVnd(value: Double): String =
    NumberFormat.getNumberInstance(Locale("vi", "VN")).format(round(value).toLong())

private fun histFmtNum(value: Double): String {
    if (!value.isFinite()) return "0"
    return if (abs(value - floor(value)) < 1e-9) value.toLong().toString() else String.format(Locale.US, "%.1f", value)
}

private fun histParseDate(dateStr: String): Date = try {
    SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr.take(10)) ?: Date()
} catch (_: Throwable) {
    Date()
}

private fun histFmtDmy(dateStr: String): String {
    val p = dateStr.take(10).split("-")
    return if (p.size == 3) "${p[2]}/${p[1]}/${p[0]}" else dateStr
}

private fun histFmtDm(dateStr: String): String {
    val p = dateStr.take(10).split("-")
    return if (p.size == 3) "${p[2]}/${p[1]}" else dateStr
}

private fun histAddMonths(year: Int, monthZero: Int, delta: Int): Pair<Int, Int> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZero)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, delta)
    }
    return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
}

private fun histYmKey(year: Int, monthZero: Int): String = "%04d-%02d".format(year, monthZero + 1)

// ── Inline icons ──

@Composable
private fun WorkerFabIcon(prefs: SharedPreferences, size: Dp = 20.dp, workerId: Int?) {
    val bmp = rememberAvatarBitmap(rememberWorkerAvatar(prefs, workerId))
    val iconSize = max(11, (size.value * 0.56f).roundToInt()).dp
    if (bmp != null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(CN.ink)
                .border(1.dp, CN.hairline, CircleShape),
        ) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(CN.ink),
            contentAlignment = Alignment.Center,
        ) {
            val iconColor = CN.inkInverse
            Canvas(modifier = Modifier.size(iconSize)) {
                val s = this.size.minDimension / 24f
                drawCircle(iconColor, radius = 4.5f * s, center = Offset(12f * s, 8f * s))
                val p = Path().apply {
                    moveTo(4.5f * s, 20.5f * s)
                    cubicTo(4.5f * s, 16.63f * s, 7.86f * s, 13.5f * s, 12f * s, 13.5f * s)
                    cubicTo(16.14f * s, 13.5f * s, 19.5f * s, 16.63f * s, 19.5f * s, 20.5f * s)
                    close()
                }
                drawPath(p, iconColor)
            }
        }
    }
}

@Composable
private fun OwnerFabIcon(prefs: SharedPreferences, size: Dp = 20.dp, onWell: Boolean = false, ownerId: Int?) {
    val bmp = rememberAvatarBitmap(rememberOwnerAvatar(prefs, ownerId))
    val iconSize = max(11, (size.value * 0.56f).roundToInt()).dp
    if (bmp != null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (onWell) CN.surface else CN.well)
                .border(1.dp, if (onWell) CN.surface else CN.accentSoft, CircleShape),
        ) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (onWell) CN.surface else CN.well),
            contentAlignment = Alignment.Center,
        ) {
            val inkColor = CN.ink
            val accentColor = CN.accent
            Canvas(modifier = Modifier.size(iconSize)) {
                val s = this.size.minDimension / 24f
                drawCircle(inkColor, radius = 4f * s, center = Offset(11f * s, 9.5f * s))
                val body = Path().apply {
                    moveTo(4f * s, 20.5f * s)
                    cubicTo(4f * s, 17f * s, 7.13f * s, 14f * s, 11f * s, 14f * s)
                    cubicTo(14.87f * s, 14f * s, 18f * s, 17f * s, 18f * s, 20.5f * s)
                    close()
                }
                drawPath(body, inkColor)
                val crown = Path().apply {
                    moveTo(15f * s, 7.5f * s)
                    lineTo(16f * s, 5f * s)
                    lineTo(17.8f * s, 6.8f * s)
                    lineTo(19.6f * s, 4.5f * s)
                    lineTo(21f * s, 7f * s)
                    lineTo(21f * s, 10f * s)
                    lineTo(15f * s, 10f * s)
                    close()
                }
                drawPath(crown, accentColor)
            }
        }
    }
}

@Composable
private fun HChevronLeft(size: Dp = 16.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val p = Path().apply { moveTo(15f * s, 18f * s); lineTo(9f * s, 12f * s); lineTo(15f * s, 6f * s) }
        drawPath(p, tint, style = Stroke(2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HChevronRight(size: Dp = 16.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val p = Path().apply { moveTo(9f * s, 18f * s); lineTo(15f * s, 12f * s); lineTo(9f * s, 6f * s) }
        drawPath(p, tint, style = Stroke(2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HChevronDown(size: Dp = 16.dp, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val p = Path().apply { moveTo(6f * s, 9f * s); lineTo(12f * s, 15f * s); lineTo(18f * s, 9f * s) }
        drawPath(p, tint, style = Stroke(2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HCheck(size: Dp = 14.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val p = Path().apply { moveTo(20f * s, 6f * s); lineTo(9f * s, 17f * s); lineTo(4f * s, 12f * s) }
        drawPath(p, tint, style = Stroke(2.4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HCheckCircle(size: Dp = 12.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawCircle(tint, 10f * s, Offset(12f * s, 12f * s), style = Stroke(2.2f * s))
        val p = Path().apply { moveTo(9f * s, 12f * s); lineTo(11f * s, 14f * s); lineTo(15f * s, 10f * s) }
        drawPath(p, tint, style = Stroke(2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HX(size: Dp = 14.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawLine(tint, Offset(18f * s, 6f * s), Offset(6f * s, 18f * s), 2.2f * s, StrokeCap.Round)
        drawLine(tint, Offset(6f * s, 6f * s), Offset(18f * s, 18f * s), 2.2f * s, StrokeCap.Round)
    }
}

@Composable
private fun HPlus(size: Dp = 12.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawLine(tint, Offset(12f * s, 5f * s), Offset(12f * s, 19f * s), 2.6f * s, StrokeCap.Round)
        drawLine(tint, Offset(5f * s, 12f * s), Offset(19f * s, 12f * s), 2.6f * s, StrokeCap.Round)
    }
}

@Composable
private fun HMinus(size: Dp = 12.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawLine(tint, Offset(5f * s, 12f * s), Offset(19f * s, 12f * s), 2.6f * s, StrokeCap.Round)
    }
}

@Composable
private fun HArrowUp(size: Dp = 10.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawLine(tint, Offset(12f * s, 19f * s), Offset(12f * s, 5f * s), 2.6f * s, StrokeCap.Round)
        val p = Path().apply { moveTo(5f * s, 12f * s); lineTo(12f * s, 5f * s); lineTo(19f * s, 12f * s) }
        drawPath(p, tint, style = Stroke(2.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HArrowDown(size: Dp = 10.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawLine(tint, Offset(12f * s, 5f * s), Offset(12f * s, 19f * s), 2.6f * s, StrokeCap.Round)
        val p = Path().apply { moveTo(19f * s, 12f * s); lineTo(12f * s, 19f * s); lineTo(5f * s, 12f * s) }
        drawPath(p, tint, style = Stroke(2.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HEdit2(size: Dp = 14.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val p = Path().apply {
            moveTo(17f * s, 3f * s); lineTo(21f * s, 7f * s); lineTo(7.5f * s, 20.5f * s)
            lineTo(2f * s, 22f * s); lineTo(3.5f * s, 16.5f * s); close()
        }
        drawPath(p, tint, style = Stroke(2.1f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HTrash2(size: Dp = 14.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawLine(tint, Offset(3f * s, 6f * s), Offset(21f * s, 6f * s), 2.1f * s, StrokeCap.Round)
        val p = Path().apply {
            moveTo(19f * s, 6f * s); lineTo(18f * s, 20f * s)
            lineTo(6f * s, 20f * s); lineTo(5f * s, 6f * s)
        }
        drawPath(p, tint, style = Stroke(2.1f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val lid = Path().apply {
            moveTo(8f * s, 6f * s); lineTo(8f * s, 4f * s)
            lineTo(16f * s, 4f * s); lineTo(16f * s, 6f * s)
        }
        drawPath(lid, tint, style = Stroke(2.1f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HFileText(size: Dp = 14.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val p = Path().apply {
            moveTo(14f * s, 2f * s); lineTo(6f * s, 2f * s); lineTo(6f * s, 22f * s)
            lineTo(18f * s, 22f * s); lineTo(18f * s, 8f * s); close()
        }
        drawPath(p, tint, style = Stroke(2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(14f * s, 2f * s), Offset(14f * s, 8f * s), 2f * s, StrokeCap.Round)
        drawLine(tint, Offset(14f * s, 8f * s), Offset(18f * s, 8f * s), 2f * s, StrokeCap.Round)
        drawLine(tint, Offset(9f * s, 13f * s), Offset(15f * s, 13f * s), 1.9f * s, StrokeCap.Round)
        drawLine(tint, Offset(9f * s, 17f * s), Offset(15f * s, 17f * s), 1.9f * s, StrokeCap.Round)
    }
}

@Composable
private fun HCopy(size: Dp = 16.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawRoundRect(
            color = tint,
            topLeft = Offset(9f * s, 9f * s),
            size = androidx.compose.ui.geometry.Size(13f * s, 13f * s),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * s),
            style = Stroke(2f * s),
        )
        val p = Path().apply {
            moveTo(5f * s, 15f * s); lineTo(4f * s, 15f * s)
            lineTo(4f * s, 4f * s); lineTo(15f * s, 4f * s); lineTo(15f * s, 5f * s)
        }
        drawPath(p, tint, style = Stroke(2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun HUsers(size: Dp = 12.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawCircle(tint, 3.5f * s, Offset(9f * s, 7.5f * s), style = Stroke(2f * s))
        val p1 = Path().apply {
            moveTo(3f * s, 20f * s); cubicTo(3f * s, 16f * s, 5.5f * s, 14f * s, 9f * s, 14f * s)
            cubicTo(12.5f * s, 14f * s, 15f * s, 16f * s, 15f * s, 20f * s)
        }
        drawPath(p1, tint, style = Stroke(2f * s, cap = StrokeCap.Round))
        drawCircle(tint, 2.8f * s, Offset(17f * s, 8.5f * s), style = Stroke(2f * s))
        val p2 = Path().apply { moveTo(17f * s, 14.5f * s); cubicTo(19.5f * s, 14.5f * s, 21f * s, 16.5f * s, 21f * s, 20f * s) }
        drawPath(p2, tint, style = Stroke(2f * s, cap = StrokeCap.Round))
    }
}

@Composable
private fun HUser(size: Dp = 12.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawCircle(tint, 4f * s, Offset(12f * s, 7f * s), style = Stroke(2f * s))
        val p = Path().apply {
            moveTo(4f * s, 21f * s); cubicTo(4f * s, 16.5f * s, 7.5f * s, 14f * s, 12f * s, 14f * s)
            cubicTo(16.5f * s, 14f * s, 20f * s, 16.5f * s, 20f * s, 21f * s)
        }
        drawPath(p, tint, style = Stroke(2f * s, cap = StrokeCap.Round))
    }
}

@Composable
private fun HLayers(size: Dp = 12.dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val top = Path().apply {
            moveTo(12f * s, 2f * s); lineTo(2f * s, 7f * s); lineTo(12f * s, 12f * s); lineTo(22f * s, 7f * s); close()
        }
        drawPath(top, tint, style = Stroke(2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val mid = Path().apply { moveTo(2f * s, 12f * s); lineTo(12f * s, 17f * s); lineTo(22f * s, 12f * s) }
        drawPath(mid, tint, style = Stroke(2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val bot = Path().apply { moveTo(2f * s, 17f * s); lineTo(12f * s, 22f * s); lineTo(22f * s, 17f * s) }
        drawPath(bot, tint, style = Stroke(2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

// ── MonthlySummaryCard ──

@Composable
private fun MonthlySummaryCard(
    prefs: SharedPreferences,
    mode: String, // "lam_cong" | "harvest"
    lcEntries: List<HistLcEntry>? = null,
    harvestEntries: List<HistMergedEntry>? = null,
    adminSalary: Int,
    overtimeRate: Int,
    selectedPrice: Double? = null,
    showKg: Boolean = false,
    showOnlyKgAndIncome: Boolean = false,
    jobType: String? = null,
    workerId: Int? = null,
    gardenOwnerId: Int? = null,
    onTargetMonthChange: ((String) -> Unit)? = null,
) {
    val t = useT()
    val nowCal = remember { Calendar.getInstance() }
    val nowYear = nowCal.get(Calendar.YEAR)
    val nowMonth = nowCal.get(Calendar.MONTH)
    var monthOffset by remember { mutableIntStateOf(0) }
    var showBreakdown by remember { mutableStateOf(false) }
    var autoNavigated by remember { mutableStateOf(false) }

    val allDates = remember(mode, lcEntries, harvestEntries) {
        if (mode == "lam_cong") lcEntries?.map { it.date }.orEmpty()
        else harvestEntries?.map { it.date }.orEmpty()
    }

    LaunchedEffect(allDates) {
        if (autoNavigated || allDates.isEmpty()) return@LaunchedEffect
        autoNavigated = true
        val cur = histYmKey(nowYear, nowMonth)
        if (allDates.none { it.startsWith(cur) }) {
            val mostRecent = allDates.maxOrNull()
            if (mostRecent != null && mostRecent.length >= 7) {
                val ry = mostRecent.substring(0, 4).toIntOrNull() ?: nowYear
                val rm = (mostRecent.substring(5, 7).toIntOrNull() ?: (nowMonth + 1)) - 1
                val diff = (ry - nowYear) * 12 + (rm - nowMonth)
                if (diff < 0) monthOffset = diff
            }
        }
    }

    val (baseYear, baseMonth) = remember(monthOffset) { histAddMonths(nowYear, nowMonth, monthOffset) }
    val targetMonth = histYmKey(baseYear, baseMonth)
    val (prevYear, prevMonthIdx) = histAddMonths(baseYear, baseMonth, -1)
    val prevMonth = histYmKey(prevYear, prevMonthIdx)
    val displayLabel = "${t("month_word")} ${baseMonth + 1}/$baseYear"

    LaunchedEffect(targetMonth) { onTargetMonthChange?.invoke(targetMonth) }

    val stats = remember(mode, lcEntries, harvestEntries, targetMonth, prevMonth, adminSalary, overtimeRate, selectedPrice, showKg, jobType, workerId, gardenOwnerId) {
        var worked = 0
        var absent = 0
        var income = 0.0
        var totalKg: Double? = null
        var prevKg: Double? = null
        var totalBags = 0.0

        if (mode == "lam_cong" && lcEntries != null) {
            val month = lcEntries.filter { it.date.startsWith(targetMonth) }
            worked = month.count { it.status == "worked" }
            absent = month.count { it.status == "absent" }
            income = month.sumOf { e ->
                if (e.status != "worked") 0.0
                else {
                    val wc = e.workerCount ?: 1
                    val sal = e.adminSalarySnapshot ?: adminSalary.toDouble()
                    val ot = e.overtimeRateSnapshot ?: overtimeRate.toDouble()
                    val st = calcSlotsTotalIncome(prefs, e.date, wc, sal, ot)
                    if (st > 0.0) st else calcDayIncome(sal, ot, e.overtimeHours, e.customHours) * wc
                }
            }
        } else if (mode == "harvest" && harvestEntries != null) {
            val ct = jobType?.let { histGetCalcTypeForJob(prefs, it) }
            var kgAcc = 0.0
            for (e in harvestEntries.filter { it.date.startsWith(targetMonth) }) {
                when (e) {
                    is HistMergedEntry.Khoan -> {
                        worked++
                        val isHoLike = ct == "ho" || ct == "bao" || ct == "san_luong_kg"
                        if (isHoLike && jobType != null && workerId != null && gardenOwnerId != null) {
                            val ex = histLoadKhoanExtra(prefs, jobType, workerId, gardenOwnerId, e.date, ct)
                            kgAcc += ex.holeCount ?: e.record.totalKg
                        } else if (ct == "sao_hecta" && jobType != null && workerId != null && gardenOwnerId != null) {
                            val ex = histLoadKhoanExtra(prefs, jobType, workerId, gardenOwnerId, e.date, ct)
                            kgAcc += ex.areaValue ?: e.record.totalKg
                        } else {
                            kgAcc += e.record.totalKg
                            totalBags += getRecordTotalBags(e.record)
                        }
                        if (isHoLike || ct == "sao_hecta") {
                            val ex = if (jobType != null && workerId != null && gardenOwnerId != null) {
                                histLoadKhoanExtra(prefs, jobType, workerId, gardenOwnerId, e.date, ct)
                            } else HistKhoanExtra()
                            income += histCalcKhoanIncome(ex, ct, selectedPrice)
                        } else if (e.record.totalKg > 0.0) {
                            val p = getRecordPrice(e.record, selectedPrice)
                            if (p > 0.0) income += round((e.record.totalKg * p * 1000.0) / getRecordCoopCount(e.record))
                        }
                        income += e.secIncome
                    }
                    is HistMergedEntry.Ngay -> {
                        val entry = e.entry
                        if (entry.status == DayStatus.Worked) {
                            worked++
                            val wc = entry.workerCount ?: 1
                            val sal = entry.adminSalarySnapshot ?: adminSalary.toDouble()
                            val ot = entry.overtimeRateSnapshot ?: overtimeRate.toDouble()
                            val st = calcSlotsTotalIncome(prefs, e.date, wc, sal, ot)
                            income += if (st > 0.0) st else calcDayIncome(sal, ot, entry.overtimeHours, entry.customHours) * wc
                        } else absent++
                    }
                    is HistMergedEntry.SecOnly -> {
                        val sec = e.secJob
                        if (sec.price != null) {
                            val kg = calcSecondaryTotal(sec.columns)
                            if (kg > 0.0) income += kg * sec.price * 1000.0
                        }
                    }
                }
            }
            if (showKg && kgAcc > 0.0) totalKg = kgAcc
            if (showKg) {
                prevKg = harvestEntries.filter { it.date.startsWith(prevMonth) && it is HistMergedEntry.Khoan }
                    .sumOf { (it as HistMergedEntry.Khoan).record.totalKg }
            }
        }
        arrayOf(worked, absent, income, totalKg, prevKg, totalBags)
    }

    val worked = stats[0] as Int
    val absent = stats[1] as Int
    val income = stats[2] as Double
    val totalKg = stats[3] as Double?
    val prevKg = stats[4] as Double?
    val totalBags = stats[5] as Double

    val breakdownRows = remember(showBreakdown, mode, harvestEntries, targetMonth, jobType, workerId, gardenOwnerId, selectedPrice, adminSalary, overtimeRate) {
        if (!showBreakdown || mode != "harvest" || harvestEntries == null) emptyList()
        else {
            val ct = jobType?.let { histGetCalcTypeForJob(prefs, it) }
            harvestEntries.filter { it.date.startsWith(targetMonth) }.mapNotNull { e ->
                when (e) {
                    is HistMergedEntry.Khoan -> {
                        val extra = if (jobType != null && workerId != null && gardenOwnerId != null) {
                            histLoadKhoanExtra(prefs, jobType, workerId, gardenOwnerId, e.date, ct)
                        } else HistKhoanExtra()
                        val inc: Double
                        val valStr: String
                        if (ct == "ho" || ct == "bao" || ct == "san_luong_kg") {
                            val hc = extra.holeCount ?: e.record.totalKg
                            inc = histCalcKhoanIncome(extra, ct, selectedPrice) + e.secIncome
                            val hoUnit = when (ct) { "bao" -> t("bao_unit"); "san_luong_kg" -> "kg"; else -> t("ho_unit") }
                            valStr = "${histFmtNum(hc)} $hoUnit"
                        } else if (ct == "sao_hecta") {
                            val wc = extra.workerCount ?: 1
                            inc = histCalcKhoanIncome(extra, ct, selectedPrice) + e.secIncome
                            valStr = "$wc ${t("worker_unit_person")}"
                        } else {
                            val p = getRecordPrice(e.record, selectedPrice)
                            val cc = getRecordCoopCount(e.record)
                            inc = (if (p > 0.0) round((e.record.totalKg * p * 1000.0) / cc) else 0.0) + e.secIncome
                            val bags = getRecordTotalBags(e.record)
                            valStr = "${histFmtNum(e.record.totalKg)} kg" +
                                (if (bags > 0.0) " · ${formatBagCount(bags)} ${t("bao_unit")}" else "") +
                                (if (cc > 1) " · ÷$cc" else "")
                        }
                        HistBreakdownRow(e.date, valStr, inc, "khoan")
                    }
                    is HistMergedEntry.Ngay -> {
                        val entry = e.entry
                        if (entry.status != DayStatus.Worked) null
                        else {
                            val wc = entry.workerCount ?: 1
                            val sal = entry.adminSalarySnapshot ?: adminSalary.toDouble()
                            val ot = entry.overtimeRateSnapshot ?: overtimeRate.toDouble()
                            val inc = calcSlotsTotalIncome(prefs, e.date, wc, sal, ot).takeIf { it > 0.0 }
                                ?: (calcDayIncome(sal, ot, entry.overtimeHours, entry.customHours) * wc)
                            HistBreakdownRow(e.date, if (wc > 1) "$wc ${t("worker_unit_person")}" else "", inc, "ngay")
                        }
                    }
                    is HistMergedEntry.SecOnly -> {
                        val sec = e.secJob
                        if (sec.price == null) null
                        else {
                            val kg = calcSecondaryTotal(sec.columns)
                            HistBreakdownRow(e.date, "${histFmtNum(kg)} kg", kg * sec.price * 1000.0, "sec_only")
                        }
                    }
                }
            }.sortedBy { it.date }
        }
    }

    val chevronAngle by animateFloatAsState(if (showBreakdown) 180f else 0f, label = "histSumChev")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(CN.ink),
    ) {
        // Month nav
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(CN.surface.copy(alpha = 0.14f))
                    .clickable { monthOffset -= 1 },
                contentAlignment = Alignment.Center,
            ) {
                HChevronLeft(16.dp, CN.surface)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IcoTrendingUp(size = 16.dp, tint = CN.accent)
                Text(
                    text = displayLabel,
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = CN.surface,
                )
            }
            val canNext = monthOffset < 0
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .alpha(if (canNext) 1f else 0.3f)
                    .clip(CircleShape)
                    .background(CN.surface.copy(alpha = 0.14f))
                    .clickable(enabled = canNext) { monthOffset = minOf(0, monthOffset + 1) },
                contentAlignment = Alignment.Center,
            ) {
                HChevronRight(16.dp, CN.surface)
            }
        }

        // Stats row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!showOnlyKgAndIncome) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(CN.surface.copy(alpha = 0.09f))
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("$worked", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 24.sp, lineHeight = 24.sp, color = CN.surface)
                    Text(t("month_summary_worked"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = CN.surface.copy(alpha = 0.7f), textAlign = TextAlign.Center)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(CN.surface.copy(alpha = 0.09f))
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("$absent", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 24.sp, lineHeight = 24.sp, color = CN.accent)
                    Text(t("month_summary_absent"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = CN.surface.copy(alpha = 0.7f), textAlign = TextAlign.Center)
                }
            }
            if (showOnlyKgAndIncome || totalKg != null) {
                val kgVal = totalKg ?: 0.0
                val prevVal = prevKg ?: 0.0
                val pct = if (prevVal > 0.0) (((kgVal - prevVal) / prevVal) * 100.0).roundToInt() else null
                val up = pct != null && pct >= 0
                val ct = jobType?.let { histGetCalcTypeForJob(prefs, it) }
                val kgLabel = when (ct) {
                    "ho" -> t("total_hole_label")
                    "sao_hecta" -> t("total_area_label")
                    "bao" -> t("total_bag_label_hist")
                    "san_luong_kg" -> t("total_sl_kg_label_hist")
                    else -> t("total_kg_label")
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(CN.surface.copy(alpha = 0.09f))
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(histFmtNum(kgVal), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 20.sp, lineHeight = 22.sp, color = CN.surface)
                    Text(kgLabel, fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = CN.surface.copy(alpha = 0.7f), textAlign = TextAlign.Center)
                    if (totalBags > 0.0) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clip(CircleShape)
                                .background(CN.surface.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text("${formatBagCount(totalBags)} ${t("bao_unit")}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = CN.surface)
                        }
                    }
                    if (pct != null) {
                        Row(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clip(CircleShape)
                                .background(if (up) CN.accent else CN.surface.copy(alpha = 0.18f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (up) HArrowUp(10.dp, CN.surface) else HArrowDown(10.dp, CN.surface)
                            Text("${abs(pct)}%", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = CN.surface)
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(CN.surface.copy(alpha = 0.12f))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = if (income > 0.0) "${histFmtVnd(income)} đ" else "—",
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    color = CN.surface,
                    textAlign = TextAlign.Center,
                )
                Text(t("month_summary_income"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = CN.surface.copy(alpha = 0.7f), textAlign = TextAlign.Center)
            }
        }

        // Breakdown toggle — harvest mode only
        if (mode == "harvest" && income > 0.0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CN.surface.copy(alpha = 0.07f))
                    .clickable { showBreakdown = !showBreakdown }
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HChevronDown(14.dp, CN.surface, Modifier.rotate(chevronAngle))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (showBreakdown) t("monthly_breakdown_hide") else t("monthly_breakdown_toggle"),
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = CN.surface.copy(alpha = 0.85f),
                )
            }
            AnimatedVisibility(visible = showBreakdown, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(modifier = Modifier.fillMaxWidth().background(CN.surface)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CN.well)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(t("monthly_breakdown_date_col"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.secondary)
                        Text(t("monthly_breakdown_income_col"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.secondary)
                    }
                    if (breakdownRows.isEmpty()) {
                        Text(t("no_data"), fontSize = 12.sp, color = CN.tertiary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
                    } else {
                        breakdownRows.forEachIndexed { rIdx, row ->
                            if (rIdx > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(CN.hairline))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(histFmtDm(row.date), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CN.ink)
                                    if (row.valueStr.isNotEmpty()) {
                                        Box(Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                            Text(row.valueStr, fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = CN.text)
                                        }
                                    }
                                    if (row.type == "ngay") {
                                        Box(Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                            Text(t("badge_lam_ngay"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = CN.secondary)
                                        }
                                    }
                                    if (row.type == "sec_only") {
                                        Box(Modifier.clip(CircleShape).background(CN.accentSoft).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                            Text(t("secondary_job_label"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = CN.accent)
                                        }
                                    }
                                }
                                Text(
                                    text = if (row.income > 0.0) "${histFmtVnd(row.income)} đ" else "—",
                                    fontFamily = CornerNookFonts.Rounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = if (row.income > 0.0) CN.ink else CN.tertiary,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CN.well)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(t("monthly_breakdown_total"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = CN.ink)
                            Text("${histFmtVnd(income)} đ", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 14.sp, color = CN.ink)
                        }
                    }
                }
            }
        }
    }
}

// ── PeriodHistorySection (Làm công closed period accordion) ──

@Composable
private fun PeriodHistorySection(
    prefs: SharedPreferences,
    period: WorkPeriod,
    periodIndex: Int,
    entries: List<HistLcEntry>,
    adminSalary: Int,
    overtimeRate: Int,
    t: (String) -> String,
) {
    var open by remember { mutableStateOf(false) }
    val pColor = PERIOD_RAINBOW[periodIndex % PERIOD_RAINBOW.size]
    val periodEntries = remember(period, entries) { entries.filter { periodContainsDate(period, it.date) } }
    val workedCount = periodEntries.count { it.status == "worked" }
    val chevronAngle by animateFloatAsState(if (open) 180f else 0f, label = "pChev")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(CN.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (open) CN.ink else CN.surface)
                .clickable { open = !open }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (open) CN.accent else pColor.border))
                Text(
                    text = "${t("period_label")} ${periodIndex + 1}",
                    fontFamily = CornerNookFonts.Rounded,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = if (open) CN.surface else CN.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${histFmtDmy(period.startDate)} – ${histFmtDmy(period.endDate)}",
                    fontFamily = CornerNookFonts.Body,
                    fontSize = 12.sp,
                    color = (if (open) CN.surface else CN.ink).copy(alpha = 0.65f),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (open) CN.surface.copy(alpha = 0.16f) else CN.well)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "$workedCount ${t("period_days_count")}",
                        fontFamily = CornerNookFonts.Rounded,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (open) CN.surface else CN.text,
                    )
                }
                HChevronDown(16.dp, if (open) CN.surface else CN.ink, Modifier.rotate(chevronAngle))
            }
        }
        AnimatedVisibility(visible = open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CN.surface)
                    .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (periodEntries.isEmpty()) {
                    Text(t("no_data"), fontSize = 12.sp, color = CN.tertiary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
                } else {
                    periodEntries.forEach { entry ->
                        val dateObj = histParseDate(entry.date)
                        val isWorked = entry.status == "worked"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isWorked) 1f else 0.75f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(CN.well)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(getDayName(dateObj, t), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = CN.ink)
                                Text(histFmtDmy(entry.date), fontFamily = CornerNookFonts.Body, fontSize = 12.sp, color = CN.secondary)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (isWorked) {
                                    Box(Modifier.clip(CircleShape).background(CN.ink).padding(horizontal = 10.dp, vertical = 2.dp)) {
                                        Text("✓ ${t("status_worked")}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.surface)
                                    }
                                    if (entry.customHours != null) {
                                        Box(Modifier.clip(CircleShape).background(CN.surface).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                            Text(
                                                text = if (entry.customHours == 4.0) "½ ${t("days_unit")}" else "${histFmtNum(entry.customHours)}${t("ot_hour_unit")} ${t("ot_hour_unit_plural")}",
                                                fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.ink,
                                            )
                                        }
                                    } else if (entry.overtimeHours > 0.0) {
                                        Row(
                                            modifier = Modifier.clip(CircleShape).background(CN.surface).padding(horizontal = 8.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            IconLichSu(size = 12.dp, tint = CN.ink)
                                            Text("${histFmtNum(entry.overtimeHours)}${t("ot_hour_unit")} ${t("overtime_btn")}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.ink)
                                        }
                                    }
                                    val wc = entry.workerCount ?: 1
                                    if (wc > 1) {
                                        Row(
                                            modifier = Modifier.clip(CircleShape).background(CN.surface).padding(horizontal = 8.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            IconNguoi(size = 12.dp, tint = CN.secondary)
                                            Text(
                                                text = when {
                                                    wc == 2 -> t("worker_count_pair")
                                                    wc >= 6 -> t("worker_count_group")
                                                    else -> "${t("worker_count_family")} $wc ${t("worker_unit_person")}"
                                                },
                                                fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = CN.secondary,
                                            )
                                        }
                                    }
                                    val sal = entry.adminSalarySnapshot ?: adminSalary.toDouble()
                                    val ot = entry.overtimeRateSnapshot ?: overtimeRate.toDouble()
                                    val st = calcSlotsTotalIncome(prefs, entry.date, wc, sal, ot)
                                    val inc = if (st > 0.0) st else calcDayIncome(sal, ot, entry.overtimeHours, entry.customHours) * wc
                                    Text("${histFmtVnd(inc)} đ", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 12.sp, color = CN.ink)
                                } else {
                                    Box(Modifier.clip(CircleShape).background(CN.accentSoft).padding(horizontal = 10.dp, vertical = 2.dp)) {
                                        Text(t("status_absent"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.accent)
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

// ── HarvestPeriodEntryPreview ──

@Composable
private fun HarvestPeriodEntryPreview(
    prefs: SharedPreferences,
    item: HistMergedEntry,
    isCustomJob: Boolean,
    selectedPrice: Double?,
    gardenOwners: List<LocalGardenOwner>,
    workers: List<LocalWorker>,
    t: (String) -> String,
) {
    val dateObj = histParseDate(item.date)
    when (item) {
        is HistMergedEntry.Ngay -> {
            val entry = item.entry
            val worked = entry.status == DayStatus.Worked
            val wc = entry.workerCount ?: 1
            val sal = entry.adminSalarySnapshot ?: 0.0
            val ot = entry.overtimeRateSnapshot ?: 0.0
            val inc = if (worked) {
                calcSlotsTotalIncome(prefs, item.date, wc, sal, ot).takeIf { it > 0.0 }
                    ?: (calcDayIncome(sal, ot, entry.overtimeHours, entry.customHours) * wc)
            } else 0.0
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CN.well).padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(getDayName(dateObj, t), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = CN.ink)
                    Text(histFmtDmy(item.date), fontFamily = CornerNookFonts.Body, fontSize = 12.sp, color = CN.secondary)
                    if (!entry.workerName.isNullOrEmpty()) {
                        Text(entry.workerName, fontFamily = CornerNookFonts.Body, fontSize = 12.sp, color = CN.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.clip(CircleShape).background(if (worked) CN.ink else CN.accentSoft).padding(horizontal = 10.dp, vertical = 2.dp)) {
                        Text(if (worked) t("status_worked") else t("status_absent"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (worked) CN.surface else CN.accent)
                    }
                    if (worked && inc > 0.0) {
                        Text("${histFmtVnd(inc)} đ", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 12.sp, color = CN.ink)
                    }
                }
            }
        }
        is HistMergedEntry.SecOnly -> {
            val sec = item.secJob
            val total = calcSecondaryTotal(sec.columns)
            val inc = if (sec.price != null && total > 0.0) total * sec.price * 1000.0 else 0.0
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CN.well).padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(getDayName(dateObj, t), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = CN.ink)
                    Text(histFmtDmy(item.date), fontFamily = CornerNookFonts.Body, fontSize = 12.sp, color = CN.secondary)
                    Row(
                        modifier = Modifier.padding(top = 4.dp).clip(CircleShape).background(CN.surface).padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        HLayers(12.dp, CN.ink)
                        Text(sec.name?.takeIf { it.isNotEmpty() } ?: t("secondary_job_label"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.ink)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${histFmtNum(total)} kg", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 18.sp, color = CN.ink)
                    if (inc > 0.0) Text("${histFmtVnd(inc)} đ", fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.secondary)
                }
            }
        }
        is HistMergedEntry.Khoan -> {
            val record = item.record
            val gardenName = gardenOwners.find { it.id == record.gardenOwnerId }?.name ?: t("not_selected")
            val workerName = workers.find { it.id == record.workerId }?.name
            val recJobType = record.jobType.orEmpty()
            val calcType = if (isCustomJob && recJobType.isNotEmpty()) {
                histGetCalcTypeForJob(prefs, recJobType) ?: record.calcType
            } else record.calcType
            val extra = if (recJobType.isNotEmpty()) {
                histLoadKhoanExtra(prefs, recJobType, record.workerId, record.gardenOwnerId, record.date, calcType)
            } else HistKhoanExtra()
            val displayValue = when (calcType) {
                "sao_hecta" -> extra.areaValue ?: record.totalKg
                "ho", "bao", "san_luong_kg" -> extra.holeCount ?: record.totalKg
                else -> record.totalKg
            }
            val displayUnit = when (calcType) {
                "sao_hecta" -> t("sao_unit")
                "ho" -> t("ho_unit")
                "bao" -> t("bao_unit")
                else -> "kg"
            }
            val dayPrice = getRecordPrice(record, selectedPrice)
            val coopPartnerIds = getRecordPartnerIds(record)
            val coopCount = getRecordCoopCount(record)
            val coopNames = coopPartnerIds.mapNotNull { id -> workers.find { it.id == id }?.name }
            val grossIncome = if (dayPrice > 0.0 && displayValue > 0.0) displayValue * dayPrice * 1000.0 else 0.0
            val income = if (isCustomJob && calcType != null) histCalcKhoanIncome(extra, calcType, selectedPrice) else round(grossIncome / coopCount)

            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CN.well).padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(getDayName(dateObj, t), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = CN.ink)
                        Text(histFmtDmy(item.date), fontFamily = CornerNookFonts.Body, fontSize = 12.sp, color = CN.secondary)
                        if (workerName != null) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                WorkerFabIcon(prefs, 18.dp, record.workerId)
                                Text(workerName, fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OwnerFabIcon(prefs, 18.dp, onWell = true, ownerId = record.gardenOwnerId)
                            Text(gardenName, fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (coopCount > 1) {
                            Row(
                                modifier = Modifier.clip(CircleShape).background(CN.accentSoft).padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IcoHopTac(size = 12.dp, tint = CN.accent)
                                Text(
                                    text = t("coop_badge") + (if (coopNames.isNotEmpty()) ": ${coopNames.joinToString(", ")}" else "") + " (÷$coopCount)",
                                    fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp, color = CN.accent,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.clip(CircleShape).background(CN.surface).padding(horizontal = 10.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IconKhoan(size = 12.dp, tint = CN.ink)
                            Text(if (isCustomJob) t("badge_lam_khoan") else t("badge_hai_khoan"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.ink)
                        }
                        Text("${histFmtNum(displayValue)} $displayUnit", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 20.sp, color = CN.ink)
                        val bags = getRecordTotalBags(record)
                        if ((!isCustomJob || calcType == "kg") && bags > 0.0) {
                            Box(Modifier.clip(CircleShape).background(CN.accentSoft).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                Text("${formatBagCount(bags)} ${t("bao_unit")}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = CN.accent)
                            }
                        }
                        if (coopCount > 1 && grossIncome > 0.0) {
                            Text("${t("coop_gross_label")}: ${histFmtVnd(grossIncome)} đ", fontSize = 10.5.sp, color = CN.tertiary)
                        }
                        if (income > 0.0) {
                            Text("${histFmtVnd(income)} đ", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.secondary)
                        }
                    }
                }
                if (record.columns.isNotEmpty()) {
                    Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        record.columns.forEachIndexed { ci, col ->
                            val colBag = normalizeBagValue(record.colBags?.getOrNull(ci))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("${ci + 1}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.secondary, modifier = Modifier.width(16.dp), textAlign = TextAlign.Center)
                                col.forEach { v ->
                                    Box(
                                        modifier = Modifier.width(36.dp).height(28.dp).clip(RoundedCornerShape(10.dp)).background(CN.surface),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(if (v > 0.0) histFmtNum(v) else "-", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.ink)
                                    }
                                }
                                if ((!isCustomJob || calcType == "kg") && colBag > 0.0) {
                                    Box(
                                        modifier = Modifier.height(28.dp).clip(RoundedCornerShape(10.dp)).background(CN.accentSoft).padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("${formatBagCount(colBag)} ${t("bao_unit")}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = CN.accent)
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

// ── LamCongHistory ──

@Composable
private fun LamCongHistory(prefs: SharedPreferences) {
    val lamCong = useLamCong()
    val appState = useAppState()
    val localData = useLocalData()
    val t = useT()

    val employerName = localData.gardenOwners.find { it.id == appState.gardenOwnerId }?.name ?: t("not_selected")
    val workerName = localData.workers.find { it.id == appState.workerId }?.name ?: t("not_selected")

    val entries = remember(lamCong.attendance) {
        lamCong.attendance.entries
            .filter { it.value.jobType.isNullOrEmpty() || it.value.jobType == "lam_cong" }
            .sortedByDescending { it.key }
            .map { (d, r) ->
                HistLcEntry(
                    date = d,
                    status = r.status.raw,
                    overtimeHours = r.overtimeHours,
                    workerCount = r.workerCount,
                    customHours = r.customHours,
                    adminSalarySnapshot = r.adminSalarySnapshot,
                    overtimeRateSnapshot = r.overtimeRateSnapshot,
                    workerName = r.workerName,
                    gardenOwnerName = r.gardenOwnerName,
                    jobType = r.jobType,
                )
            }
    }

    val maxClosedDate = lamCong.periods.lastOrNull()?.endDate
    val currentEntries = remember(entries, maxClosedDate) {
        if (maxClosedDate != null) entries.filter { it.date > maxClosedDate } else entries
    }

    if (entries.isEmpty() && lamCong.periods.isEmpty()) {
        EmptyState(variant = "records", title = t("no_data"), description = t("attendance_start_hint"))
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MonthlySummaryCard(
            prefs = prefs,
            mode = "lam_cong",
            lcEntries = currentEntries,
            adminSalary = lamCong.adminSalary,
            overtimeRate = lamCong.overtimeRate,
        )

        if (lamCong.periods.isNotEmpty()) {
            Text(t("period_history_section"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.secondary, modifier = Modifier.padding(horizontal = 4.dp))
            lamCong.periods.reversed().forEachIndexed { idx, period ->
                PeriodHistorySection(
                    prefs = prefs,
                    period = period,
                    periodIndex = lamCong.periods.size - 1 - idx,
                    entries = entries,
                    adminSalary = lamCong.adminSalary,
                    overtimeRate = lamCong.overtimeRate,
                    t = t,
                )
            }
        }

        if (lamCong.periods.isNotEmpty() && currentEntries.isNotEmpty()) {
            Text(t("current_period_label"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.secondary, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp))
        }

        currentEntries.forEach { entry ->
            val dateObj = histParseDate(entry.date)
            val isWorked = entry.status == "worked"
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(CN.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(getDayName(dateObj, t), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = CN.ink)
                        Text(histFmtDmy(entry.date), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CN.secondary)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isWorked) {
                            Row(
                                modifier = Modifier.clip(CircleShape).background(CN.ink).padding(horizontal = 10.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                HCheckCircle(12.dp, CN.surface)
                                Text(t("status_worked"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.surface)
                            }
                            if (entry.customHours != null) {
                                Box(Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 10.dp, vertical = 2.dp)) {
                                    Text(
                                        text = if (entry.customHours == 4.0) "½ ${t("days_unit")}" else "${histFmtNum(entry.customHours)}${t("ot_hour_unit")} ${t("ot_hour_unit_plural")}",
                                        fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.ink,
                                    )
                                }
                            } else if (entry.overtimeHours > 0.0) {
                                Row(
                                    modifier = Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 10.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    IconLichSu(size = 12.dp, tint = CN.ink)
                                    Text("${histFmtNum(entry.overtimeHours)}${t("ot_hour_unit")} ${t("overtime_btn")}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.ink)
                                }
                            } else {
                                Box(Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 10.dp, vertical = 2.dp)) {
                                    Text(t("no_overtime"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = CN.secondary)
                                }
                            }
                            val wc = entry.workerCount ?: 1
                            if (wc > 1) {
                                Row(
                                    modifier = Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 10.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    IconNguoi(size = 12.dp, tint = CN.text)
                                    Text(
                                        text = when {
                                            wc == 2 -> t("worker_count_pair")
                                            wc >= 6 -> t("worker_count_group")
                                            else -> "${t("worker_count_family")} $wc ${t("worker_unit_person")}"
                                        },
                                        fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.text,
                                    )
                                }
                            }
                        } else {
                            Box(Modifier.clip(CircleShape).background(CN.accentSoft).padding(horizontal = 10.dp, vertical = 2.dp)) {
                                Text(t("status_absent"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.accent)
                            }
                        }
                    }
                }
                if (isWorked) {
                    val wc = entry.workerCount ?: 1
                    val sal = entry.adminSalarySnapshot ?: lamCong.adminSalary.toDouble()
                    val ot = entry.overtimeRateSnapshot ?: lamCong.overtimeRate.toDouble()
                    val st = calcSlotsTotalIncome(prefs, entry.date, wc, sal, ot)
                    val inc = if (st > 0.0) st else calcDayIncome(sal, ot, entry.overtimeHours, entry.customHours) * wc
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(CN.well)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WorkerFabIcon(prefs, 20.dp, appState.workerId)
                                Text(workerName, fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OwnerFabIcon(prefs, 20.dp, onWell = true, ownerId = appState.gardenOwnerId)
                                Text(employerName, fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Text("${histFmtVnd(inc)} đ", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 15.sp, color = CN.ink)
                    }
                }
            }
        }
    }
}

// ── CombineHistory ──

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CombineHistory(prefs: SharedPreferences, combineMode: HistCombineMode) {
    val appState = useAppState()
    val lamCong = useLamCong()
    val localData = useLocalData()
    val t = useT()

    val workerName = localData.workers.find { it.id == appState.workerId }?.name ?: t("not_selected")
    val gardenName = localData.gardenOwners.find { it.id == appState.gardenOwnerId }?.name ?: t("not_selected")

    val entries = remember(combineMode.jobs, lamCong.attendance, localData.allRecords, appState.workerId, appState.gardenOwnerId, appState.selectedPrice, lamCong.adminSalary, lamCong.overtimeRate) {
        val result = mutableListOf<HistCombineEntry>()
        for (jt in combineMode.jobs) {
            if (jt == "lam_cong") {
                lamCong.attendance.entries
                    .filter { it.value.status == DayStatus.Worked && (it.value.jobType.isNullOrEmpty() || it.value.jobType == "lam_cong") }
                    .forEach { (date, v) ->
                        val wc = v.workerCount ?: 1
                        val sal = v.adminSalarySnapshot ?: lamCong.adminSalary.toDouble()
                        val ot = v.overtimeRateSnapshot ?: lamCong.overtimeRate.toDouble()
                        val inc = calcSlotsTotalIncome(prefs, date, wc, sal, ot).takeIf { it > 0.0 }
                            ?: (calcDayIncome(sal, ot, v.overtimeHours, v.customHours) * wc)
                        result.add(HistCombineEntry(date, jt, inc, salary = sal, workerCount = wc, overtimeHours = v.overtimeHours, customHours = v.customHours))
                    }
            } else {
                val recs = localData.allRecords.filter {
                    it.workerId == appState.workerId &&
                        it.gardenOwnerId == appState.gardenOwnerId &&
                        (it.jobType.orEmpty().ifEmpty { "hai_ca_phe" } == jt)
                }
                val recDates = mutableSetOf<String>()
                for (r in recs) {
                    recDates.add(r.date)
                    val ct = histGetCalcTypeForJob(prefs, jt)
                    if (ct == "ho" || ct == "bao" || ct == "san_luong_kg") {
                        val ex = histLoadKhoanExtra(prefs, jt, r.workerId, r.gardenOwnerId, r.date, ct)
                        result.add(HistCombineEntry(r.date, jt, histCalcKhoanIncome(ex, ct, appState.selectedPrice), holeCount = ex.holeCount, pricePerHole = ex.pricePerHole))
                    } else if (ct == "sao_hecta") {
                        val ex = histLoadKhoanExtra(prefs, jt, r.workerId, r.gardenOwnerId, r.date, ct)
                        result.add(HistCombineEntry(r.date, jt, histCalcKhoanIncome(ex, ct, appState.selectedPrice), areaValue = ex.areaValue, pricePerArea = ex.pricePerArea))
                    } else {
                        val kg = r.totalKg
                        val bags = getRecordTotalBags(r)
                        val price = getRecordPrice(r, appState.selectedPrice)
                        val inc = if (price > 0.0) round((kg * price * 1000.0) / getRecordCoopCount(r)) else 0.0
                        result.add(HistCombineEntry(r.date, jt, inc, totalKg = kg, totalBags = if (bags > 0.0) bags else null, pricePerKg = price))
                    }
                }
                if (jt == "hai_ca_phe" || jt == "hai_tieu") {
                    lamCong.attendance.entries
                        .filter { it.key !in recDates && it.value.jobType == jt }
                        .forEach { (date, v) ->
                            val wc = v.workerCount ?: 1
                            val sal = v.adminSalarySnapshot ?: lamCong.adminSalary.toDouble()
                            val ot = v.overtimeRateSnapshot ?: lamCong.overtimeRate.toDouble()
                            val inc = calcSlotsTotalIncome(prefs, date, wc, sal, ot).takeIf { it > 0.0 }
                                ?: (calcDayIncome(sal, ot, v.overtimeHours, v.customHours) * wc)
                            result.add(HistCombineEntry(date, jt, inc, isNgay = true, salary = sal, workerCount = wc, overtimeHours = v.overtimeHours, customHours = v.customHours))
                        }
                }
            }
        }
        result.sortedByDescending { it.date }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WorkerFabIcon(prefs, 20.dp, appState.workerId)
                Text(workerName, fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CN.secondary)
            }
            Text("·", color = CN.secondary, fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OwnerFabIcon(prefs, 20.dp, ownerId = appState.gardenOwnerId)
                Text(gardenName, fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CN.secondary)
            }
        }

        if (entries.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(CN.surface).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(CN.well), contentAlignment = Alignment.Center) {
                    IconLich(size = 28.dp, tint = CN.secondary)
                }
                Spacer(Modifier.height(12.dp))
                Text(t("no_data"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = CN.secondary)
            }
        } else {
            entries.forEach { entry ->
                val dateObj = histParseDate(entry.date)
                val badgeBg = when (entry.jobType) {
                    "lam_cong" -> CN.ink
                    "hai_ca_phe", "hai_tieu" -> CN.well
                    else -> CN.accentSoft
                }
                val badgeFg = when (entry.jobType) {
                    "lam_cong" -> CN.surface
                    "hai_ca_phe", "hai_tieu" -> CN.ink
                    else -> CN.accent
                }
                val isHarvestEntry = entry.jobType == "hai_ca_phe" || entry.jobType == "hai_tieu"
                val detailChips = buildList {
                    if (entry.jobType == "lam_cong" || (isHarvestEntry && entry.isNgay)) {
                        entry.salary?.let { add("${histFmtVnd(it)} đ/ngày") }
                        entry.workerCount?.takeIf { it > 1 }?.let { add("$it ${t("worker_unit_person")}") }
                        if (entry.customHours != null) add("${histFmtNum(entry.customHours)}h")
                        else entry.overtimeHours?.takeIf { it > 0.0 }?.let { add("+${histFmtNum(it)}h OT") }
                    } else if (entry.holeCount != null) {
                        val ct = histGetCalcTypeForJob(prefs, entry.jobType)
                        val hoUnit = when (ct) { "bao" -> "bao"; "san_luong_kg" -> "kg sl"; else -> "hố" }
                        add("${histFmtNum(entry.holeCount)} $hoUnit")
                        entry.pricePerHole?.let { add("${histFmtVnd(it)} đ/$hoUnit") }
                    } else if (entry.areaValue != null) {
                        add("${histFmtNum(entry.areaValue)} sào")
                        entry.pricePerArea?.let { add("${histFmtVnd(it)} đ/sào") }
                    } else if (entry.totalKg != null) {
                        add("${histFmtNum(entry.totalKg)} kg")
                        entry.totalBags?.takeIf { it > 0.0 }?.let { add("${formatBagCount(it)} ${t("bao_unit")}") }
                        entry.pricePerKg?.takeIf { it > 0.0 }?.let { add("${histFmtVnd(it)} đ/kg") }
                    }
                }
                Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(CN.surface)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column {
                            Text(getDayName(dateObj, t), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = CN.ink)
                            Text(histFmtDmy(entry.date), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CN.secondary)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.clip(CircleShape).background(badgeBg).padding(horizontal = 10.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (entry.jobType == "hai_ca_phe") IcoCaPheLogo(size = 14.dp, tint = badgeFg)
                                if (entry.jobType == "hai_tieu") IcoTieuLogo(size = 14.dp, tint = badgeFg)
                                Text(histGetJobShortLabel(prefs, entry.jobType, t), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = badgeFg)
                            }
                            if (isHarvestEntry) {
                                Box(Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 10.dp, vertical = 2.dp)) {
                                    Text(if (entry.isNgay) t("badge_hai_ngay") else t("badge_hai_khoan"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (entry.isNgay) CN.ink else CN.secondary)
                                }
                            }
                            if (entry.income > 0.0) {
                                Text("${histFmtVnd(entry.income)} đ", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 15.sp, color = CN.ink)
                            }
                        }
                    }
                    if (detailChips.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            detailChips.forEach { chip ->
                                Box(Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 10.dp, vertical = 4.dp)) {
                                    Text(chip, fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = CN.text)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Main HistoryPage ──

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryPage(
    prefs: SharedPreferences = LocalContext.current.getSharedPreferences("pephan_prefs", Context.MODE_PRIVATE),
    sound: SoundEngine = remember(prefs) { SoundEngine(prefs) },
    combineChangeTick: Int = 0,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appState = useAppState()
    val localData = useLocalData()
    val lamCong = useLamCong()
    val t = useT()
    val scope = rememberCoroutineScope()

    val workerId = appState.workerId
    val gardenOwnerId = appState.gardenOwnerId
    val jobType = appState.jobType
    val selectedPrice = appState.selectedPrice
    val isCustomJob = jobType != null && jobType != "hai_ca_phe" && jobType != "hai_tieu" && jobType != "lam_cong"
    val isHarvestJob = jobType == "hai_ca_phe" || jobType == "hai_tieu"

    val combineMode = remember(prefs, combineChangeTick) { histLoadCombineMode(prefs) }

    val sortedRecords = remember(localData.allRecords, workerId, gardenOwnerId, jobType) {
        if (workerId == null || jobType == "lam_cong") emptyList()
        else localData.allRecords.filter { r ->
            r.workerId == workerId &&
                (gardenOwnerId == null || r.gardenOwnerId == gardenOwnerId) &&
                (jobType == null || r.jobType.orEmpty().ifEmpty { "hai_ca_phe" } == jobType)
        }.sortedByDescending { it.date }
    }

    var editingId by remember { mutableStateOf<Int?>(null) }
    var draftColumns by remember { mutableStateOf<List<List<Double>>>(emptyList()) }
    var draftColBags by remember { mutableStateOf<List<Double>>(emptyList()) }
    var editingSecId by remember { mutableStateOf<Int?>(null) }
    var draftSecColumns by remember { mutableStateOf<List<List<Double>>>(emptyList()) }
    var secVersion by remember { mutableIntStateOf(0) }

    val mergedEntries = remember(isHarvestJob, sortedRecords, lamCong.attendance, jobType, workerId, gardenOwnerId, secVersion) {
        val khoanDates = sortedRecords.map { it.date }.toSet()
        val khoanItems = sortedRecords.map { r ->
            val sec = if (workerId != null && gardenOwnerId != null && jobType != null) {
                getSecondaryJob(prefs, workerId, gardenOwnerId, r.date, jobType)
            } else null
            val secKg = if (sec != null) calcSecondaryTotal(sec.columns) else 0.0
            val secInc = if (sec?.price != null && secKg > 0.0) secKg * sec.price * 1000.0 else 0.0
            HistMergedEntry.Khoan(r, secInc)
        }
        val secOnlyItems = if (workerId != null && gardenOwnerId != null && jobType != null) {
            getAllSecondaryJobs(prefs, workerId, gardenOwnerId, jobType)
                .filter { it.date !in khoanDates }
                .map { HistMergedEntry.SecOnly(it.date, it.data) }
        } else emptyList()

        val list = if (!isHarvestJob) {
            khoanItems + secOnlyItems
        } else {
            val ngayItems = lamCong.attendance.entries
                .filter { (d, v) -> d !in khoanDates && (v.jobType == jobType || v.jobType.isNullOrEmpty()) }
                .map { (d, v) -> HistMergedEntry.Ngay(d, v) }
            khoanItems + ngayItems + secOnlyItems
        }
        list.sortedByDescending { it.date }
    }

    var selectedPeriodId by remember { mutableStateOf("current") }
    LaunchedEffect(workerId, gardenOwnerId, jobType) { selectedPeriodId = "current" }
    LaunchedEffect(lamCong.periods) {
        if (lamCong.periods.isNotEmpty() && selectedPeriodId == "current") {
            selectedPeriodId = lamCong.periods.last().id
        }
    }

    val visibleMergedEntries = remember(mergedEntries, lamCong.periods, selectedPeriodId) {
        if (lamCong.periods.isEmpty()) mergedEntries
        else {
            val selected = if (selectedPeriodId == "current") null else lamCong.periods.find { it.id == selectedPeriodId }
            val lastEnd = lamCong.periods.lastOrNull()?.endDate
            mergedEntries.filter { item ->
                if (selected != null) periodContainsDate(selected, item.date)
                else lastEnd == null || item.date.take(10) > lastEnd.take(10)
            }
        }
    }

    var pendingDeleteId by remember { mutableStateOf<Int?>(null) }
    var showPinVerify by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }
    var reportText by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }
    var reportMonthKey by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM", Locale.US).format(Date()))
    }

    val workerName = localData.workers.find { it.id == workerId }?.name ?: "—"
    val ownerName = localData.gardenOwners.find { it.id == gardenOwnerId }?.name ?: "—"

    val handleExport: () -> Unit = {
        val parts = reportMonthKey.split("-")
        val rYear = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val rMonth = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val jobLabel = when {
            isCustomJob && jobType != null -> histGetCustomJobLabel(prefs, jobType)
            jobType == "hai_tieu" -> "Hái tiêu"
            else -> "Hái cà phê"
        }
        val ct = if (isCustomJob && jobType != null) histGetCalcTypeForJob(prefs, jobType) else null
        val monthItems = visibleMergedEntries.filter { it.date.startsWith(reportMonthKey) }.sortedBy { it.date }
        var totalVal = 0.0
        var totalBagsExp = 0.0
        var totalInc = 0.0
        var workedDays = 0

        var teamCount = 1
        if (ct == "sao_hecta" && isCustomJob && jobType != null) {
            val fk = monthItems.filterIsInstance<HistMergedEntry.Khoan>().firstOrNull()
            if (fk != null) {
                teamCount = histLoadKhoanExtra(prefs, jobType, fk.record.workerId, fk.record.gardenOwnerId, fk.record.date, ct).workerCount ?: 1
            }
        }

        val lines = mutableListOf(
            "📋 BÁO CÁO THÁNG $rMonth/$rYear",
            "👷 Công nhân: ${if (ct == "sao_hecta") "Đội $teamCount người" else workerName}",
            "🌿 ${if (isCustomJob) "Chủ làm" else "Chủ vườn"}: $ownerName",
            "💼 Công việc: $jobLabel",
            "─────────────────",
        )

        for (item in monthItems) {
            val dStr = histFmtDm(item.date)
            when (item) {
                is HistMergedEntry.Khoan -> {
                    val rec = item.record
                    val extra = if (isCustomJob && jobType != null) histLoadKhoanExtra(prefs, jobType, rec.workerId, rec.gardenOwnerId, rec.date, ct) else HistKhoanExtra()
                    var valStr = ""
                    var dayInc = 0.0
                    var extraLine: String? = null
                    if (isCustomJob && (ct == "ho" || ct == "bao" || ct == "san_luong_kg")) {
                        val hc = extra.holeCount ?: rec.totalKg
                        val hoUnit = when (ct) { "bao" -> "bao"; "san_luong_kg" -> "kg"; else -> "hố" }
                        dayInc = histCalcKhoanIncome(extra, ct, selectedPrice)
                        valStr = "${histFmtNum(hc)} $hoUnit"
                        totalVal += hc
                    } else if (isCustomJob && ct == "sao_hecta") {
                        val av = extra.areaValue ?: rec.totalKg
                        val ppa = extra.pricePerArea ?: 0.0
                        val wc = max(1, extra.workerCount ?: 1)
                        val per = histCalcKhoanIncome(extra, ct, selectedPrice)
                        val gross = per * wc
                        dayInc = gross
                        valStr = "${histFmtNum(av)} sào · ${if (ppa > 0.0) histFmtNum(ppa) else "?"}k/sào · $wc người"
                        totalVal += av
                        if (gross > 0.0) {
                            extraLine = "   Tổng: ${histFmtVnd(gross / 1000.0)}k đ · Mỗi người: ${histFmtVnd(per / 1000.0)}k đ"
                        }
                    } else {
                        val p = getRecordPrice(rec, selectedPrice)
                        val cc = getRecordCoopCount(rec)
                        val pNames = getRecordPartnerIds(rec).mapNotNull { id -> localData.workers.find { it.id == id }?.name }
                        dayInc = if (p > 0.0) round((rec.totalKg * p * 1000.0) / cc) else 0.0
                        val recBags = getRecordTotalBags(rec)
                        valStr = "${histFmtNum(rec.totalKg)} kg" +
                            (if (recBags > 0.0) " (${formatBagCount(recBags)} ${t("bao_unit")})" else "") +
                            (if (cc > 1) " · Hợp tác${if (pNames.isNotEmpty()) " cùng ${pNames.joinToString(", ")}" else ""} (÷$cc)" else "")
                        totalVal += rec.totalKg
                        totalBagsExp += recBags
                    }
                    workedDays++
                    totalInc += dayInc + item.secIncome
                    val incStr = if (dayInc > 0.0 && extraLine == null) " · ${histFmtVnd(dayInc / 1000.0)}k đ" else ""
                    lines.add("✅ $dStr: $valStr$incStr")
                    if (extraLine != null) lines.add(extraLine)
                }
                is HistMergedEntry.Ngay -> {
                    val entry = item.entry
                    if (entry.status == DayStatus.Worked) {
                        val wc = entry.workerCount ?: 1
                        val sal = entry.adminSalarySnapshot ?: lamCong.adminSalary.toDouble()
                        val ot = entry.overtimeRateSnapshot ?: lamCong.overtimeRate.toDouble()
                        val inc = calcSlotsTotalIncome(prefs, item.date, wc, sal, ot).takeIf { it > 0.0 }
                            ?: (calcDayIncome(sal, ot, entry.overtimeHours, entry.customHours) * wc)
                        workedDays++
                        totalInc += inc
                        lines.add("✅ $dStr: ${histFmtVnd(inc / 1000.0)}k đ")
                    } else {
                        lines.add("❌ $dStr: Nghỉ")
                    }
                }
                is HistMergedEntry.SecOnly -> {}
            }
        }
        if (ct != "sao_hecta") {
            lines.add("─────────────────")
            lines.add("📅 Ngày làm: $workedDays ngày")
            if (totalVal > 0.0) {
                val unit = when (ct) { "bao" -> "bao"; "ho" -> "hố"; else -> "kg" }
                lines.add("📦 Tổng: ${histFmtNum(totalVal)} $unit" + if (totalBagsExp > 0.0) " · ${formatBagCount(totalBagsExp)} ${t("bao_unit")}" else "")
            }
            if (totalInc > 0.0) lines.add("💰 Thu nhập: ${histFmtVnd(totalInc / 1000.0)}k đ")
        }
        reportText = lines.joinToString("\n")
        showReport = true
    }

    val doDelete: (Int) -> Unit = { id ->
        localData.deleteRecord(id)
        pendingDeleteId = null
    }

    val handleDelete: (Int) -> Unit = { id ->
        pendingDeleteId = id
        if (hasPin(prefs)) showPinVerify = true else doDelete(id)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                combineMode.enabled && combineMode.jobs.isNotEmpty() -> {
                    Text(t("combine_section"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 28.sp, color = CN.ink, modifier = Modifier.padding(horizontal = 4.dp))
                    CombineHistory(prefs, combineMode)
                }
                jobType == "lam_cong" -> {
                    Text(t("history_title_lc"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 28.sp, color = CN.ink, modifier = Modifier.padding(horizontal = 4.dp))
                    LamCongHistory(prefs)
                }
                workerId == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 384.dp)
                                .clip(RoundedCornerShape(30.dp))
                                .background(CN.surface)
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(Modifier.size(64.dp).clip(CircleShape).background(CN.well), contentAlignment = Alignment.Center) {
                                IcoInbox(size = 32.dp, tint = CN.secondary)
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(if (isCustomJob) t("no_worker_title_khoan") else t("no_worker_title"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 20.sp, color = CN.ink, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(8.dp))
                            Text(if (isCustomJob) t("no_worker_body_khoan") else t("no_worker_body"), fontFamily = CornerNookFonts.Body, fontSize = 14.sp, color = CN.secondary, textAlign = TextAlign.Center)
                        }
                    }
                }
                else -> {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column {
                            Text(if (isCustomJob) t("history_title_lc") else t("history_title_hai"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 28.sp, lineHeight = 32.sp, color = CN.ink)
                            if (visibleMergedEntries.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .clip(CircleShape)
                                        .background(CN.ink)
                                        .clickable(onClick = handleExport)
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    HFileText(14.dp, CN.surface)
                                    Text(t("export_report_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = CN.surface)
                                }
                            }
                        }
                        if (isCustomJob && jobType != null) {
                            Row(
                                modifier = Modifier.padding(top = 4.dp).clip(CircleShape).background(CN.surface).padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                IconKhoan(size = 14.dp, tint = CN.ink)
                                Text(histGetCustomJobLabel(prefs, jobType), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.ink)
                            }
                        } else if (isHarvestJob) {
                            Box(modifier = Modifier.padding(top = 4.dp)) {
                                JobTypeBadge(jobType = jobType)
                            }
                        }
                    }

                    // Monthly summary card
                    if (!(isCustomJob && jobType != null && histGetCalcTypeForJob(prefs, jobType) == "sao_hecta")) {
                        MonthlySummaryCard(
                            prefs = prefs,
                            mode = "harvest",
                            harvestEntries = visibleMergedEntries,
                            adminSalary = lamCong.adminSalary,
                            overtimeRate = lamCong.overtimeRate,
                            selectedPrice = selectedPrice,
                            showKg = isHarvestJob || isCustomJob,
                            showOnlyKgAndIncome = isCustomJob,
                            jobType = jobType,
                            workerId = workerId,
                            gardenOwnerId = gardenOwnerId,
                            onTargetMonthChange = { reportMonthKey = it },
                        )
                    }

                    // Closed periods
                    if (lamCong.periods.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(t("period_history_section"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.secondary, modifier = Modifier.padding(horizontal = 4.dp))
                            lamCong.periods.reversed().forEach { period ->
                                val periodEntries = mergedEntries.filter { periodContainsDate(period, it.date) }
                                val isOpen = selectedPeriodId == period.id
                                val chevronAngle by animateFloatAsState(if (isOpen) 180f else 0f, label = "hpChev")
                                Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(CN.surface)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (isOpen) CN.ink else CN.surface)
                                            .clickable { selectedPeriodId = if (isOpen) "current" else period.id }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(Modifier.size(10.dp).clip(CircleShape).background(if (isOpen) CN.accent else CN.secondary))
                                            Text(
                                                text = "${histFmtDmy(period.startDate)} – ${histFmtDmy(period.endDate)}",
                                                fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
                                                color = if (isOpen) CN.surface else CN.ink,
                                            )
                                        }
                                        HChevronDown(16.dp, if (isOpen) CN.surface else CN.ink, Modifier.rotate(chevronAngle))
                                    }
                                    if (isOpen) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            if (periodEntries.isEmpty()) {
                                                Text(t("no_data"), fontSize = 12.sp, color = CN.tertiary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
                                            } else {
                                                periodEntries.forEach { item ->
                                                    HarvestPeriodEntryPreview(
                                                        prefs = prefs,
                                                        item = item,
                                                        isCustomJob = isCustomJob,
                                                        selectedPrice = selectedPrice,
                                                        gardenOwners = localData.gardenOwners,
                                                        workers = localData.workers,
                                                        t = t,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (lamCong.periods.isNotEmpty() && selectedPeriodId == "current") {
                        Text(t("this_period_label"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.secondary, modifier = Modifier.padding(horizontal = 4.dp))
                    }

                    if (lamCong.periods.isEmpty() || selectedPeriodId == "current") {
                        if (visibleMergedEntries.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(CN.surface).padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(Modifier.size(56.dp).clip(CircleShape).background(CN.well), contentAlignment = Alignment.Center) {
                                    IconLich(size = 28.dp, tint = CN.secondary)
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(t("no_data"), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = CN.secondary)
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                visibleMergedEntries.forEach { item ->
                                    when (item) {
                                        is HistMergedEntry.SecOnly -> {
                                            val dateObj = histParseDate(item.date)
                                            val sec = item.secJob
                                            val secTotal = calcSecondaryTotal(sec.columns)
                                            val secInc = if (sec.price != null && secTotal > 0.0) secTotal * sec.price * 1000.0 else 0.0
                                            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(CN.surface)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.Top,
                                                ) {
                                                    Column {
                                                        Text(getDayName(dateObj, t), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = CN.ink)
                                                        Text(histFmtDmy(item.date), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CN.secondary)
                                                    }
                                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.clip(CircleShape).background(CN.accentSoft).padding(horizontal = 10.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        ) {
                                                            HLayers(12.dp, CN.accent)
                                                            Text(sec.name?.takeIf { it.isNotEmpty() } ?: t("secondary_job_label"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.accent)
                                                        }
                                                        Text("${histFmtNum(secTotal)} kg", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 24.sp, color = CN.ink)
                                                        if (secInc > 0.0) Text("${histFmtVnd(secInc)} đ", fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.secondary)
                                                    }
                                                }
                                                Column(
                                                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp).clip(RoundedCornerShape(20.dp)).background(CN.well).padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    sec.columns.forEachIndexed { ci, col ->
                                                        Row(
                                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        ) {
                                                            Text("${ci + 1}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.secondary, modifier = Modifier.width(16.dp), textAlign = TextAlign.Center)
                                                            col.forEach { v ->
                                                                Box(Modifier.width(36.dp).height(28.dp).clip(RoundedCornerShape(10.dp)).background(CN.surface), contentAlignment = Alignment.Center) {
                                                                    Text(if (v > 0.0) histFmtNum(v) else "-", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.ink)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        is HistMergedEntry.Ngay -> {
                                            val entry = item.entry
                                            val isWorked = entry.status == DayStatus.Worked
                                            val dateObj = histParseDate(item.date)
                                            val wc = entry.workerCount ?: 1
                                            val sal = entry.adminSalarySnapshot ?: lamCong.adminSalary.toDouble()
                                            val ot = entry.overtimeRateSnapshot ?: lamCong.overtimeRate.toDouble()
                                            val inc = if (isWorked) {
                                                calcSlotsTotalIncome(prefs, item.date, wc, sal, ot).takeIf { it > 0.0 }
                                                    ?: (calcDayIncome(sal, ot, entry.overtimeHours, entry.customHours) * wc)
                                            } else 0.0
                                            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(CN.surface)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.Top,
                                                ) {
                                                    Column {
                                                        Text(getDayName(dateObj, t), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = CN.ink)
                                                        Text(histFmtDmy(item.date), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CN.secondary)
                                                    }
                                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Row(
                                                            modifier = Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 10.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        ) {
                                                            IconLich(size = 12.dp, tint = CN.ink)
                                                            Text(if (isCustomJob) t("badge_lam_ngay") else t("badge_hai_ngay"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.ink)
                                                        }
                                                        if (isWorked) {
                                                            Row(
                                                                modifier = Modifier.clip(CircleShape).background(CN.ink).padding(horizontal = 10.dp, vertical = 2.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            ) {
                                                                HCheckCircle(12.dp, CN.surface)
                                                                Text(t("status_worked"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.surface)
                                                            }
                                                        } else {
                                                            Box(Modifier.clip(CircleShape).background(CN.accentSoft).padding(horizontal = 10.dp, vertical = 2.dp)) {
                                                                Text(t("status_absent"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.accent)
                                                            }
                                                        }
                                                    }
                                                }
                                                if (isWorked) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp).clip(RoundedCornerShape(20.dp)).background(CN.well).padding(horizontal = 14.dp, vertical = 12.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            if (!entry.workerName.isNullOrEmpty()) {
                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                    WorkerFabIcon(prefs, 20.dp, workerId)
                                                                    Text(entry.workerName, fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.ink)
                                                                }
                                                            }
                                                            if (!entry.gardenOwnerName.isNullOrEmpty()) {
                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                    OwnerFabIcon(prefs, 20.dp, onWell = true, ownerId = gardenOwnerId)
                                                                    Text(entry.gardenOwnerName, fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.ink)
                                                                }
                                                            }
                                                            if (entry.overtimeHours > 0.0) {
                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                    IconLichSu(size = 12.dp, tint = CN.secondary)
                                                                    Text("${histFmtNum(entry.overtimeHours)}${t("ot_hour_unit")} ${t("overtime_btn")}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CN.secondary)
                                                                }
                                                            }
                                                        }
                                                        Text("${histFmtVnd(inc)} đ", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 15.sp, color = CN.ink)
                                                    }
                                                }
                                            }
                                        }
                                        is HistMergedEntry.Khoan -> {
                                            val record = item.record
                                            val dateObj = histParseDate(record.date)
                                            val gName = localData.gardenOwners.find { it.id == record.gardenOwnerId }?.name ?: t("not_selected")
                                            val wName = localData.workers.find { it.id == record.workerId }?.name
                                            val isEditing = editingId == record.id
                                            val activeCols = if (isEditing) draftColumns else record.columns
                                            val activeColBags = if (isEditing) normalizeColBags(draftColumns.size, draftColBags) else normalizeColBags(record.columns.size, record.colBags)
                                            val draftTotalKg = if (isEditing) draftColumns.sumOf { it.sum() } else record.totalKg
                                            val draftTotalBags = if (isEditing) computeTotalBags(activeColBags) else getRecordTotalBags(record)

                                            val recJobType = record.jobType.orEmpty()
                                            var ct: String? = if (isCustomJob && recJobType.isNotEmpty()) {
                                                histGetCalcTypeForJob(prefs, recJobType) ?: record.calcType
                                            } else record.calcType
                                            if (ct == null && recJobType.isNotEmpty()) {
                                                for (ctTry in listOf("san_luong_kg", "bao", "ho", "sao_hecta")) {
                                                    if (prefs.contains("pephan_khoan_extra_${recJobType}_${ctTry}_${record.workerId}_${record.gardenOwnerId}_${record.date}")) {
                                                        ct = ctTry
                                                        break
                                                    }
                                                }
                                            }
                                            val extra = if ((isCustomJob || ct != null) && recJobType.isNotEmpty()) {
                                                histLoadKhoanExtra(prefs, recJobType, record.workerId, record.gardenOwnerId, record.date, ct)
                                            } else HistKhoanExtra()
                                            val dayPrice = getRecordPrice(record, selectedPrice)
                                            val coopCount = getRecordCoopCount(record)
                                            val coopPartnerIds = getRecordPartnerIds(record)
                                            val coopPartnerNames = coopPartnerIds.mapNotNull { id -> localData.workers.find { it.id == id }?.name }
                                            val grossKgIncome = if (dayPrice > 0.0) draftTotalKg * dayPrice * 1000.0 else 0.0
                                            val income = if (isCustomJob && ct != null) histCalcKhoanIncome(extra, ct, selectedPrice) else round(grossKgIncome / coopCount)
                                            val hoWorkers = if (ct == "ho" || ct == "bao" || ct == "san_luong_kg") {
                                                max(1, extra.workerIds.size.takeIf { it > 0 } ?: extra.workerCount ?: 1)
                                            } else 1
                                            val saoWorkers = if (ct == "sao_hecta") max(1, extra.workerCount ?: 1) else 1
                                            val saoPrice = if (ct == "sao_hecta") extra.pricePerArea else null
                                            val pph = if (ct == "ho" || ct == "bao" || ct == "san_luong_kg") extra.pricePerHole else null

                                            val coWorkerNames = if (extra.lamChung && recJobType.isNotEmpty()) {
                                                histLoadHoSession(prefs, recJobType, record.date, ct).workerIds
                                                    .filter { it != record.workerId }
                                                    .mapNotNull { id -> localData.workers.find { it.id == id }?.name }
                                            } else emptyList()

                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(28.dp))
                                                    .background(CN.surface)
                                                    .then(if (isEditing) Modifier.border(2.dp, CN.ink, RoundedCornerShape(28.dp)) else Modifier),
                                            ) {
                                                // Top header
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.Top,
                                                ) {
                                                    Column {
                                                        Text(getDayName(dateObj, t), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = CN.ink)
                                                        Text(histFmtDmy(record.date), fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = CN.secondary)
                                                        if (coopCount > 1) {
                                                            Row(
                                                                modifier = Modifier.padding(top = 6.dp).clip(CircleShape).background(CN.accentSoft).padding(horizontal = 10.dp, vertical = 2.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            ) {
                                                                IcoHopTac(size = 12.dp, tint = CN.accent)
                                                                Text("${t("coop_badge")} · ÷$coopCount", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp, color = CN.accent)
                                                            }
                                                        }
                                                    }
                                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 10.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        ) {
                                                            IconKhoan(size = 12.dp, tint = CN.ink)
                                                            Text(if (isCustomJob) t("badge_lam_khoan") else t("badge_hai_khoan"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.ink)
                                                        }
                                                        if (isCustomJob && ct != null) {
                                                            val labelKey = when (ct) {
                                                                "ho" -> "calc_type_label_ho"
                                                                "sao_hecta" -> "calc_type_label_sao"
                                                                "bao" -> "calc_type_label_bao"
                                                                "san_luong_kg" -> "calc_type_label_sl_kg"
                                                                else -> "calc_type_label_kg"
                                                            }
                                                            Box(Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 10.dp, vertical = 2.dp)) {
                                                                Text(t(labelKey), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.secondary)
                                                            }
                                                        }
                                                        when (ct) {
                                                            "ho", "bao", "san_luong_kg" -> {
                                                                val hc = extra.holeCount ?: draftTotalKg
                                                                val hoUnit = when (ct) { "bao" -> t("bao_unit"); "san_luong_kg" -> "kg"; else -> t("ho_unit") }
                                                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                    Text(histFmtNum(hc), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 26.sp, lineHeight = 26.sp, color = CN.ink)
                                                                    Text(hoUnit, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CN.secondary)
                                                                }
                                                            }
                                                            "sao_hecta" -> {
                                                                val av = extra.areaValue ?: draftTotalKg
                                                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                    Text(histFmtNum(av), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 26.sp, lineHeight = 26.sp, color = CN.ink)
                                                                    Text(t("sao_unit"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CN.secondary)
                                                                }
                                                            }
                                                            else -> {
                                                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                    Text(histFmtNum(draftTotalKg), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 26.sp, lineHeight = 26.sp, color = CN.ink)
                                                                    Text("kg", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CN.secondary)
                                                                }
                                                                if (draftTotalBags > 0.0) {
                                                                    Box(Modifier.clip(CircleShape).background(CN.accentSoft).padding(horizontal = 10.dp, vertical = 2.dp)) {
                                                                        Text("${formatBagCount(draftTotalBags)} ${t("bao_unit")}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = CN.accent)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        if ((ct == "ho" || ct == "bao" || ct == "san_luong_kg") && pph != null && pph > 0.0) {
                                                            val hoUnit = when (ct) { "bao" -> t("bao_unit"); "san_luong_kg" -> "kg"; else -> t("ho_unit") }
                                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                Box(Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 10.dp, vertical = 2.dp)) {
                                                                    Text("1 $hoUnit = ${histFmtNum(pph)}k", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.text)
                                                                }
                                                                if (hoWorkers > 1) {
                                                                    Row(
                                                                        modifier = Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 10.dp, vertical = 2.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                    ) {
                                                                        HUsers(12.dp, CN.ink)
                                                                        Text("${t("lam_chung_badge")} · $hoWorkers ${t("worker_unit_person")}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.ink)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        if (ct == "sao_hecta" && saoPrice != null && saoPrice > 0.0) {
                                                            Text("${histFmtNum(saoPrice)}k/${t("sao_unit")} · $saoWorkers ${t("n_workers_unit")}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CN.secondary)
                                                        }
                                                        if (ct == "sao_hecta" && saoPrice != null && saoPrice > 0.0 && saoWorkers > 1) {
                                                            Text("${t("tong_label")}: ${histFmtVnd(income * saoWorkers)} đ", fontSize = 12.sp, color = CN.tertiary)
                                                        }
                                                        if ((ct == "ho" || ct == "bao" || ct == "san_luong_kg") && hoWorkers > 1 && income > 0.0) {
                                                            Text("${t("tong_label")}: ${histFmtVnd(income * hoWorkers)} đ", fontSize = 12.sp, color = CN.tertiary)
                                                        }
                                                        if ((!isCustomJob || ct == "kg" || ct == null) && coopCount > 1 && grossKgIncome > 0.0) {
                                                            Text("${t("coop_gross_label")}: ${histFmtVnd(grossKgIncome)} đ ÷ $coopCount", fontSize = 12.sp, color = CN.tertiary)
                                                        }
                                                        if (income > 0.0) {
                                                            val showPerPerson = (ct == "sao_hecta" && saoWorkers > 1) ||
                                                                ((ct == "ho" || ct == "bao" || ct == "san_luong_kg") && hoWorkers > 1) ||
                                                                ((!isCustomJob || ct == "kg" || ct == null) && coopCount > 1)
                                                            Text(
                                                                text = (if (showPerPerson) "${t("per_person_label")}: " else "") + "${histFmtVnd(income)} đ",
                                                                fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 15.sp, color = CN.ink,
                                                            )
                                                        }
                                                    }
                                                }

                                                // Body
                                                Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
                                                    if (wName != null) {
                                                        FlowRow(
                                                            modifier = Modifier.padding(bottom = 8.dp),
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                                        ) {
                                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                WorkerFabIcon(prefs, 24.dp, workerId)
                                                                val lbl = when {
                                                                    ct == "sao_hecta" -> t("doi_lam_label")
                                                                    isCustomJob -> t("worker_label_khoan")
                                                                    else -> t("worker_label")
                                                                }
                                                                Text("$lbl: $wName", fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CN.ink)
                                                            }
                                                            if (extra.lamChung) {
                                                                Row(
                                                                    modifier = Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 10.dp, vertical = 2.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                ) {
                                                                    HUsers(12.dp, CN.ink)
                                                                    Text(t("lam_chung_badge"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.ink)
                                                                }
                                                            }
                                                            coWorkerNames.forEach { name ->
                                                                Row(
                                                                    modifier = Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 8.dp, vertical = 2.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                ) {
                                                                    HUser(12.dp, CN.text)
                                                                    Text(name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = CN.text)
                                                                }
                                                            }
                                                            if (coopPartnerNames.isNotEmpty()) {
                                                                Row(
                                                                    modifier = Modifier.clip(CircleShape).background(CN.accentSoft).padding(horizontal = 10.dp, vertical = 2.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                ) {
                                                                    IcoHopTac(size = 12.dp, tint = CN.accent)
                                                                    Text("${t("coop_with_label")} ${coopPartnerNames.joinToString(", ")} (÷${coopPartnerIds.size + 1})", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.accent)
                                                                }
                                                            }
                                                        }
                                                    }

                                                    Row(
                                                        modifier = Modifier.padding(bottom = 12.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        OwnerFabIcon(prefs, 24.dp, ownerId = gardenOwnerId)
                                                        val oLbl = if (isCustomJob && recJobType.isNotEmpty() && histGetCalcTypeForJob(prefs, recJobType) != "kg") "${t("lc_owner_fallback")}:" else t("garden_owner_label")
                                                        Text("$oLbl $gName", fontFamily = CornerNookFonts.Body, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CN.ink)
                                                    }

                                                    // Columns grid (hidden for sao_hecta / ho / bao / san_luong_kg)
                                                    val hideGrid = isCustomJob && ct in listOf("sao_hecta", "ho", "bao", "san_luong_kg")
                                                    if (!hideGrid) {
                                                        Column(modifier = Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                            activeCols.forEachIndexed { cIdx, col ->
                                                                val colBag = activeColBags.getOrNull(cIdx) ?: 0.0
                                                                Column(
                                                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CN.well).padding(12.dp),
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                    ) {
                                                                        Text("${t("col_label")} ${cIdx + 1}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = CN.secondary)
                                                                        if (isEditing) {
                                                                            Row(
                                                                                modifier = Modifier.clip(CircleShape).background(CN.surface).padding(horizontal = 4.dp, vertical = 2.dp),
                                                                                verticalAlignment = Alignment.CenterVertically,
                                                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                            ) {
                                                                                Box(
                                                                                    modifier = Modifier.size(24.dp).alpha(if (colBag <= 0.0) 0.35f else 1f).clip(CircleShape).background(CN.well).clickable(enabled = colBag > 0.0) {
                                                                                        val next = normalizeColBags(draftColumns.size, draftColBags).toMutableList()
                                                                                        next[cIdx] = normalizeColBagValue(next[cIdx] - 0.5)
                                                                                        draftColBags = next
                                                                                    },
                                                                                    contentAlignment = Alignment.Center,
                                                                                ) { HMinus(12.dp, CN.ink) }
                                                                                Text("${formatBagCount(colBag)} ${t("bao_unit")}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 11.sp, color = if (colBag > 0.0) CN.accent else CN.secondary, modifier = Modifier.padding(horizontal = 4.dp))
                                                                                Box(
                                                                                    modifier = Modifier.size(24.dp).alpha(if (colBag >= MAX_COL_BAGS) 0.35f else 1f).clip(CircleShape).background(CN.ink).clickable(enabled = colBag < MAX_COL_BAGS) {
                                                                                        val next = normalizeColBags(draftColumns.size, draftColBags).toMutableList()
                                                                                        next[cIdx] = normalizeColBagValue(next[cIdx] + 0.5)
                                                                                        draftColBags = next
                                                                                    },
                                                                                    contentAlignment = Alignment.Center,
                                                                                ) { HPlus(12.dp, CN.surface) }
                                                                            }
                                                                        } else if (colBag > 0.0) {
                                                                            Box(Modifier.clip(CircleShape).background(CN.accentSoft).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                                                                Text("${formatBagCount(colBag)} ${t("bao_unit")}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = CN.accent)
                                                                            }
                                                                        }
                                                                    }
                                                                    // 5-col grid of cells
                                                                    val rows = (col.size + 4) / 5
                                                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                        for (r in 0 until rows) {
                                                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                                for (k in 0 until 5) {
                                                                                    val rIdx = r * 5 + k
                                                                                    if (rIdx >= col.size) {
                                                                                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                                                                                    } else {
                                                                                        val v = col[rIdx]
                                                                                        if (isEditing) {
                                                                                            val txt = if (v > 0.0) histFmtNum(v) else ""
                                                                                            Box(
                                                                                                modifier = Modifier
                                                                                                    .weight(1f)
                                                                                                    .aspectRatio(1f)
                                                                                                    .clip(RoundedCornerShape(12.dp))
                                                                                                    .background(CN.surface)
                                                                                                    .border(2.dp, CN.ink, RoundedCornerShape(12.dp)),
                                                                                                contentAlignment = Alignment.Center,
                                                                                            ) {
                                                                                                BasicTextField(
                                                                                                    value = txt,
                                                                                                    onValueChange = { raw ->
                                                                                                        val digits = raw.filter(Char::isDigit)
                                                                                                        val next = draftColumns.map { it.toMutableList() }
                                                                                                        next[cIdx][rIdx] = digits.toDoubleOrNull() ?: 0.0
                                                                                                        draftColumns = next
                                                                                                    },
                                                                                                    singleLine = true,
                                                                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                                                                    textStyle = TextStyle(fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 12.sp, color = CN.ink, textAlign = TextAlign.Center),
                                                                                                    cursorBrush = SolidColor(CN.ink),
                                                                                                    modifier = Modifier.fillMaxWidth(),
                                                                                                )
                                                                                            }
                                                                                        } else {
                                                                                            Box(
                                                                                                modifier = Modifier
                                                                                                    .weight(1f)
                                                                                                    .aspectRatio(1f)
                                                                                                    .clip(RoundedCornerShape(12.dp))
                                                                                                    .background(CN.surface),
                                                                                                contentAlignment = Alignment.Center,
                                                                                            ) {
                                                                                                Text(if (v > 0.0) histFmtNum(v) else "-", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.ink)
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
                                                    }

                                                    // Edit / Delete buttons
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                                    ) {
                                                        if (isEditing) {
                                                            Row(
                                                                modifier = Modifier.clip(CircleShape).background(CN.well).clickable {
                                                                    editingId = null
                                                                    draftColumns = emptyList()
                                                                    draftColBags = emptyList()
                                                                }.padding(horizontal = 16.dp, vertical = 10.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            ) {
                                                                HX(14.dp, CN.text)
                                                                Text(t("cancel_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CN.text)
                                                            }
                                                            Row(
                                                                modifier = Modifier.clip(CircleShape).background(CN.accent).clickable {
                                                                    localData.updateRecord(
                                                                        id = record.id,
                                                                        input = RecordInput(
                                                                            workerId = record.workerId,
                                                                            gardenOwnerId = record.gardenOwnerId,
                                                                            date = record.date,
                                                                            columns = draftColumns,
                                                                            colBags = normalizeColBags(draftColumns.size, draftColBags),
                                                                            jobType = record.jobType,
                                                                        ),
                                                                    )
                                                                    val partners = getRecordPartnerIds(record)
                                                                    if (partners.isNotEmpty()) {
                                                                        localData.setDayCoopWorkers(
                                                                            workerId = record.workerId,
                                                                            gardenOwnerId = record.gardenOwnerId,
                                                                            date = record.date,
                                                                            jobType = record.jobType,
                                                                            calcType = record.calcType,
                                                                            partnerIds = partners,
                                                                            fallbackPricePerKg = selectedPrice,
                                                                        )
                                                                    }
                                                                    editingId = null
                                                                    draftColumns = emptyList()
                                                                    draftColBags = emptyList()
                                                                }.padding(horizontal = 20.dp, vertical = 10.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            ) {
                                                                HCheck(14.dp, CN.surface)
                                                                Text(t("update_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = CN.surface)
                                                            }
                                                        } else {
                                                            val ct2 = if (isCustomJob && recJobType.isNotEmpty()) histGetCalcTypeForJob(prefs, recJobType) else null
                                                            if (ct2 !in listOf("ho", "sao_hecta", "bao", "san_luong_kg")) {
                                                                Row(
                                                                    modifier = Modifier.clip(CircleShape).background(CN.well).clickable {
                                                                        editingId = record.id
                                                                        draftColumns = record.columns.map { it.toList() }
                                                                        draftColBags = normalizeColBags(record.columns.size, record.colBags)
                                                                    }.padding(horizontal = 16.dp, vertical = 8.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                ) {
                                                                    HEdit2(14.dp, CN.ink)
                                                                    Text(t("edit_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CN.ink)
                                                                }
                                                                Row(
                                                                    modifier = Modifier.clip(CircleShape).background(CN.accentSoft).clickable { handleDelete(record.id) }.padding(horizontal = 16.dp, vertical = 8.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                ) {
                                                                    HTrash2(14.dp, CN.accent)
                                                                    Text(t("delete_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CN.accent)
                                                                }
                                                            }
                                                        }
                                                    }

                                                    // Secondary job (Việc phụ)
                                                    val secJob = remember(secVersion, workerId, record.gardenOwnerId, record.date, recJobType) {
                                                        if (recJobType.isNotEmpty()) getSecondaryJob(prefs, workerId, record.gardenOwnerId, record.date, recJobType) else null
                                                    }
                                                    if (secJob != null) {
                                                        val isEditingSec = editingSecId == record.id
                                                        val activeSecCols = if (isEditingSec) draftSecColumns else secJob.columns
                                                        val secTotal = calcSecondaryTotal(activeSecCols)
                                                        val secInc = if (secJob.price != null && secTotal > 0.0) secTotal * secJob.price * 1000.0 else 0.0
                                                        Column(
                                                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(CN.well).padding(14.dp),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                    HLayers(14.dp, CN.accent)
                                                                    Text(secJob.name?.takeIf { it.isNotEmpty() } ?: t("secondary_job_label"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = CN.ink)
                                                                }
                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                    if (secInc > 0.0) Text("${histFmtVnd(secInc)} đ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CN.secondary)
                                                                    Text("${histFmtNum(secTotal)} kg", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 14.sp, color = CN.ink)
                                                                    if (!isEditingSec && !isEditing) {
                                                                        Box(
                                                                            modifier = Modifier.size(28.dp).clip(CircleShape).background(CN.surface).clickable {
                                                                                editingSecId = record.id
                                                                                draftSecColumns = secJob.columns.map { it.toList() }
                                                                            },
                                                                            contentAlignment = Alignment.Center,
                                                                        ) { HEdit2(12.dp, CN.ink) }
                                                                    }
                                                                }
                                                            }
                                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                activeSecCols.forEachIndexed { ci, col ->
                                                                    Row(
                                                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                    ) {
                                                                        Text("${ci + 1}", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CN.secondary, modifier = Modifier.width(16.dp), textAlign = TextAlign.Center)
                                                                        col.forEachIndexed { ri, v ->
                                                                            if (isEditingSec) {
                                                                                Box(
                                                                                    modifier = Modifier.width(40.dp).height(36.dp).clip(RoundedCornerShape(12.dp)).background(CN.surface).border(2.dp, CN.ink, RoundedCornerShape(12.dp)),
                                                                                    contentAlignment = Alignment.Center,
                                                                                ) {
                                                                                    BasicTextField(
                                                                                        value = if (v > 0.0) histFmtNum(v) else "",
                                                                                        onValueChange = { raw ->
                                                                                            val digits = raw.filter(Char::isDigit)
                                                                                            val next = draftSecColumns.map { it.toMutableList() }
                                                                                            next[ci][ri] = digits.toDoubleOrNull() ?: 0.0
                                                                                            draftSecColumns = next
                                                                                        },
                                                                                        singleLine = true,
                                                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                                                        textStyle = TextStyle(fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 14.sp, color = CN.ink, textAlign = TextAlign.Center),
                                                                                        cursorBrush = SolidColor(CN.ink),
                                                                                        modifier = Modifier.fillMaxWidth(),
                                                                                    )
                                                                                }
                                                                            } else {
                                                                                Box(Modifier.width(36.dp).height(28.dp).clip(RoundedCornerShape(10.dp)).background(CN.surface), contentAlignment = Alignment.Center) {
                                                                                    Text(if (v > 0.0) histFmtNum(v) else "-", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.ink)
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            if (isEditingSec) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.clip(CircleShape).background(CN.surface).clickable {
                                                                            draftSecColumns = draftSecColumns + listOf(listOf(0.0, 0.0, 0.0, 0.0, 0.0))
                                                                        }.padding(horizontal = 12.dp, vertical = 6.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                    ) {
                                                                        HPlus(12.dp, CN.ink)
                                                                        Text(t("col_label"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.ink)
                                                                    }
                                                                    Row(
                                                                        modifier = Modifier.clip(CircleShape).background(CN.surface).clickable {
                                                                            editingSecId = null
                                                                            draftSecColumns = emptyList()
                                                                        }.padding(horizontal = 14.dp, vertical = 6.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                    ) {
                                                                        HX(12.dp, CN.text)
                                                                        Text(t("cancel_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CN.text)
                                                                    }
                                                                    Row(
                                                                        modifier = Modifier.clip(CircleShape).background(CN.accent).clickable {
                                                                            setSecondaryJob(prefs, workerId, record.gardenOwnerId, record.date, recJobType, secJob.copy(columns = draftSecColumns))
                                                                            editingSecId = null
                                                                            draftSecColumns = emptyList()
                                                                            secVersion += 1
                                                                        }.padding(horizontal = 16.dp, vertical = 6.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                    ) {
                                                                        HCheck(12.dp, CN.surface)
                                                                        Text(t("update_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = CN.surface)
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
                            }
                        }
                    }
                }
            }
        }

        SwitchFAB(prefs = prefs, sound = sound, currentRoute = "/history")
        GardenSwitchFAB(prefs = prefs, sound = sound)
    }

    if (showPinVerify) {
        PinDialog(
            prefs = prefs,
            flow = PinDialogFlow.Verify,
            onSuccess = {
                showPinVerify = false
                pendingDeleteId?.let { doDelete(it) }
            },
            onCancel = {
                showPinVerify = false
                pendingDeleteId = null
            },
        )
    }

    if (showReport) {
        Dialog(onDismissRequest = { showReport = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showReport = false },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 600.dp)
                        .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                        .background(CN.surface)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(20.dp),
                ) {
                    Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).clip(CircleShape).background(CN.well))
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(36.dp).clip(CircleShape).background(CN.well), contentAlignment = Alignment.Center) {
                                HFileText(16.dp, CN.ink)
                            }
                            Text(t("export_report_btn"), fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.Black, fontSize = 18.sp, color = CN.ink)
                        }
                        Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(CN.well).clickable { showReport = false },
                            contentAlignment = Alignment.Center,
                        ) { HX(16.dp, CN.text) }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.well)
                            .padding(16.dp),
                    ) {
                        Text(reportText, fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 20.sp, color = CN.ink)
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(if (copied) CN.accent else CN.ink)
                            .clickable {
                                if (copyTextNative(context, reportText, "Báo cáo PEPHAN")) {
                                    copied = true
                                    scope.launch {
                                        delay(2000)
                                        copied = false
                                    }
                                }
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HCopy(16.dp, CN.surface)
                        Spacer(Modifier.width(8.dp))
                        Text(if (copied) t("copy_success") else "Sao chép", fontFamily = CornerNookFonts.Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = CN.surface)
                    }
                }
            }
        }
    }
}
