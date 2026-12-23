package com.yjorimhdok.pephan.pages.today

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.theme.CN
import com.yjorimhdok.pephan.theme.CNMotion
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Port 1:1 từ helpers & icons trong: artifacts/pephan/src/pages/today.tsx
 */
const val SHOW_TODAY_BAG_BADGE = false

val DEFAULT_BAG_PRESETS: List<Double> = listOf(2.0, 0.5, 2.5)
const val CUSTOM_BAG_PRESETS_KEY = "pephan_custom_bag_presets"
const val RECENT_PRICES_MAX = 4
const val CUSTOM_JOBS_KEY = "pephan_custom_hai_khoans"
const val COMBINE_KEY = "pephan_combine_mode"
const val SEC_NAMES_KEY = "pephan_sec_job_names"

val DEFAULT_SEC_SUGGESTIONS: List<String> = listOf(
    "Làm cỏ", "Tưới cây", "Bón phân", "Phun thuốc", "Cưa nhánh", "Gom cành", "Đào hố", "Trồng cây",
)

val PRICES_CA_PHE: List<Double> = List(31) { i -> ((1.0 + i * 0.1) * 10.0).roundToLong() / 10.0 }
val PRICES_TIEU: List<Double> = List(101) { i -> ((2.0 + i * 0.1) * 10.0).roundToLong() / 10.0 }
val PRICES_CUSTOM: List<Double> = List(91) { i -> (10 + i) / 10.0 }

private val TODAY_VI_LOCALE = Locale("vi", "VN")

fun formatTodayVnd(amount: Number): String {
    val nf = NumberFormat.getNumberInstance(TODAY_VI_LOCALE)
    nf.maximumFractionDigits = 0
    return nf.format(amount)
}

fun formatTodayNum(value: Double): String {
    if (!value.isFinite()) return "0"
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        val rounded = (value * 100.0).roundToLong() / 100.0
        if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
    }
}

fun loadCustomBagPresets(prefs: SharedPreferences): List<Double> =
    try {
        val arr = JSONArray(prefs.getString(CUSTOM_BAG_PRESETS_KEY, "[]") ?: "[]")
        val seen = DEFAULT_BAG_PRESETS.toMutableSet()
        val out = mutableListOf<Double>()
        for (i in 0 until arr.length()) {
            val raw = arr.optDouble(i, Double.NaN)
            val n = (raw * 100.0).roundToLong() / 100.0
            if (raw.isFinite() && n > 0.0 && n <= 50.0 && seen.add(n)) {
                out.add(n)
            }
        }
        out
    } catch (_: Throwable) {
        emptyList()
    }

fun saveCustomBagPresets(prefs: SharedPreferences, list: List<Double>) {
    try {
        val arr = JSONArray().apply { list.forEach { put(it) } }
        prefs.edit().putString(CUSTOM_BAG_PRESETS_KEY, arr.toString()).apply()
    } catch (_: Throwable) {}
}

fun recentPricesKey(jobType: String): String = "pephan_recent_prices_$jobType"

fun loadRecentPrices(prefs: SharedPreferences, jobType: String): List<Double> =
    try {
        val arr = JSONArray(prefs.getString(recentPricesKey(jobType), "[]") ?: "[]")
        List(arr.length()) { arr.optDouble(it, Double.NaN) }.filter { it.isFinite() }
    } catch (_: Throwable) {
        emptyList()
    }

fun saveRecentPrice(prefs: SharedPreferences, jobType: String, price: Double) {
    val list = (listOf(price) + loadRecentPrices(prefs, jobType).filter { it != price })
        .take(RECENT_PRICES_MAX)
    try {
        val arr = JSONArray().apply { list.forEach { put(it) } }
        prefs.edit().putString(recentPricesKey(jobType), arr.toString()).apply()
    } catch (_: Throwable) {}
}

data class TodayCustomJobItem(
    val key: String,
    val label: String,
    val calcType: String? = null,
)

fun getTodayCustomJobList(prefs: SharedPreferences): List<TodayCustomJobItem> =
    try {
        val arr = JSONArray(prefs.getString(CUSTOM_JOBS_KEY, "[]") ?: "[]")
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("key", "")
                if (key.isEmpty()) continue
                add(
                    TodayCustomJobItem(
                        key = key,
                        label = o.optString("label", key),
                        calcType = o.optString("calcType", "").takeIf { it.isNotEmpty() },
                    ),
                )
            }
        }
    } catch (_: Throwable) {
        emptyList()
    }

data class TodayCombineMode(
    val enabled: Boolean = false,
    val jobs: List<String> = emptyList(),
)

fun loadTodayCombineMode(prefs: SharedPreferences): TodayCombineMode =
    try {
        val obj = JSONObject(prefs.getString(COMBINE_KEY, "{\"enabled\":false,\"jobs\":[]}") ?: "{}")
        val arr = obj.optJSONArray("jobs") ?: JSONArray()
        TodayCombineMode(
            enabled = obj.optBoolean("enabled", false),
            jobs = List(arr.length()) { arr.optString(it) }.filter { it.isNotEmpty() },
        )
    } catch (_: Throwable) {
        TodayCombineMode()
    }

fun getTodayCustomJobLabel(prefs: SharedPreferences, key: String): String =
    getTodayCustomJobList(prefs).find { it.key == key }?.label ?: key

fun getTodayCustomJobCalcType(prefs: SharedPreferences, key: String): String? =
    getTodayCustomJobList(prefs).find { it.key == key }?.calcType

fun updateTodayCustomJobCalcType(prefs: SharedPreferences, key: String, calcType: String) {
    try {
        val arr = JSONArray(prefs.getString(CUSTOM_JOBS_KEY, "[]") ?: "[]")
        val next = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("key") == key) {
                o.put("calcType", calcType)
            }
            next.put(o)
        }
        prefs.edit().putString(CUSTOM_JOBS_KEY, next.toString()).apply()
    } catch (_: Throwable) {}
}

data class KhoanExtraData(
    val holeCount: Double? = null,
    val pricePerHole: Double? = null,
    val areaValue: Double? = null,
    val pricePerArea: Double? = null,
    val workerCount: Int? = null,
    val lamChung: Boolean? = null,
)

fun khoanExtraKey(jt: String, wid: Int, gid: Int, date: String, ct: String? = null): String =
    if (!ct.isNullOrEmpty()) "pephan_khoan_extra_${jt}_${ct}_${wid}_${gid}_$date"
    else "pephan_khoan_extra_${jt}_${wid}_${gid}_$date"

fun loadKhoanExtra(
    prefs: SharedPreferences,
    jt: String,
    wid: Int,
    gid: Int,
    date: String,
    ct: String? = null,
): KhoanExtraData =
    try {
        val obj = JSONObject(prefs.getString(khoanExtraKey(jt, wid, gid, date, ct), "{}") ?: "{}")
        KhoanExtraData(
            holeCount = if (obj.has("holeCount") && !obj.isNull("holeCount")) obj.optDouble("holeCount") else null,
            pricePerHole = if (obj.has("pricePerHole") && !obj.isNull("pricePerHole")) obj.optDouble("pricePerHole") else null,
            areaValue = if (obj.has("areaValue") && !obj.isNull("areaValue")) obj.optDouble("areaValue") else null,
            pricePerArea = if (obj.has("pricePerArea") && !obj.isNull("pricePerArea")) obj.optDouble("pricePerArea") else null,
            workerCount = if (obj.has("workerCount") && !obj.isNull("workerCount")) obj.optInt("workerCount") else null,
            lamChung = if (obj.has("lamChung") && !obj.isNull("lamChung")) obj.optBoolean("lamChung") else null,
        )
    } catch (_: Throwable) {
        KhoanExtraData()
    }

fun saveKhoanExtra(
    prefs: SharedPreferences,
    jt: String,
    wid: Int,
    gid: Int,
    date: String,
    data: KhoanExtraData,
    ct: String? = null,
) {
    try {
        val key = khoanExtraKey(jt, wid, gid, date, ct)
        val obj = try {
            JSONObject(prefs.getString(key, "{}") ?: "{}")
        } catch (_: Throwable) {
            JSONObject()
        }
        data.holeCount?.let { obj.put("holeCount", it) }
        data.pricePerHole?.let { obj.put("pricePerHole", it) }
        data.areaValue?.let { obj.put("areaValue", it) }
        data.pricePerArea?.let { obj.put("pricePerArea", it) }
        data.workerCount?.let { obj.put("workerCount", it) }
        data.lamChung?.let { obj.put("lamChung", it) }
        prefs.edit().putString(key, obj.toString()).apply()
    } catch (_: Throwable) {}
}

fun hoLikePrefix(ct: String? = null): String = when (ct) {
    "bao" -> "pephan_bao"
    "san_luong_kg" -> "pephan_slkg"
    else -> "pephan_ho"
}

fun saveLamChung(prefs: SharedPreferences, jt: String, date: String, value: Boolean, ct: String? = null) {
    val k = "${hoLikePrefix(ct)}_lam_chung_${jt}_$date"
    try {
        prefs.edit().putString(k, if (value) "true" else "false").apply()
    } catch (_: Throwable) {}
}

fun loadLamChung(prefs: SharedPreferences, jt: String, date: String, ct: String? = null): Boolean? {
    val k = "${hoLikePrefix(ct)}_lam_chung_${jt}_$date"
    return try {
        val v = prefs.getString(k, null) ?: return null
        when (v.trim().lowercase(Locale.US)) {
            "true" -> true
            "false" -> false
            else -> null
        }
    } catch (_: Throwable) {
        null
    }
}

fun getHoWorkerKey(workerIds: List<Int>): String =
    workerIds.sorted().joinToString("-")

data class HoSession(
    val workerIds: List<Int>? = null,
    val gardenId: Int? = null,
)

data class HoCount(
    val holeCount: Double? = null,
    val pricePerHole: Double? = null,
)

fun loadHoSession(prefs: SharedPreferences, jt: String, date: String, ct: String? = null): HoSession =
    try {
        val k = "${hoLikePrefix(ct)}_session_${jt}_$date"
        val obj = JSONObject(prefs.getString(k, "{}") ?: "{}")
        val arr = obj.optJSONArray("workerIds")
        val ids = if (arr != null) List(arr.length()) { arr.optInt(it, 0) }.filter { it > 0 } else null
        val gid = if (obj.has("gardenId") && !obj.isNull("gardenId")) obj.optInt("gardenId", 0).takeIf { it > 0 } else null
        HoSession(workerIds = ids, gardenId = gid)
    } catch (_: Throwable) {
        HoSession()
    }

fun saveHoSession(prefs: SharedPreferences, jt: String, date: String, data: HoSession, ct: String? = null) {
    val k = "${hoLikePrefix(ct)}_session_${jt}_$date"
    try {
        val obj = JSONObject().apply {
            if (data.workerIds != null) {
                put("workerIds", JSONArray().apply { data.workerIds.forEach { put(it) } })
            }
            if (data.gardenId != null) put("gardenId", data.gardenId)
        }
        prefs.edit().putString(k, obj.toString()).apply()
    } catch (_: Throwable) {}
}

fun loadHoCount(
    prefs: SharedPreferences,
    jt: String,
    date: String,
    workerIds: List<Int>,
    ct: String? = null,
): HoCount {
    if (workerIds.isEmpty()) return HoCount()
    val wk = getHoWorkerKey(workerIds)
    val k = "${hoLikePrefix(ct)}_count_${jt}_${wk}_$date"
    return try {
        val obj = JSONObject(prefs.getString(k, "{}") ?: "{}")
        HoCount(
            holeCount = if (obj.has("holeCount") && !obj.isNull("holeCount")) obj.optDouble("holeCount") else null,
            pricePerHole = if (obj.has("pricePerHole") && !obj.isNull("pricePerHole")) obj.optDouble("pricePerHole") else null,
        )
    } catch (_: Throwable) {
        HoCount()
    }
}

fun saveHoCount(
    prefs: SharedPreferences,
    jt: String,
    date: String,
    workerIds: List<Int>,
    data: HoCount,
    ct: String? = null,
) {
    if (workerIds.isEmpty()) return
    val wk = getHoWorkerKey(workerIds)
    val k = "${hoLikePrefix(ct)}_count_${jt}_${wk}_$date"
    try {
        val obj = JSONObject().apply {
            data.holeCount?.let { put("holeCount", it) }
            data.pricePerHole?.let { put("pricePerHole", it) }
        }
        prefs.edit().putString(k, obj.toString()).apply()
    } catch (_: Throwable) {}
}

fun getSecJobNameSuggestions(prefs: SharedPreferences): List<String> =
    try {
        val arr = JSONArray(prefs.getString(SEC_NAMES_KEY, "[]") ?: "[]")
        List(arr.length()) { arr.optString(it) }.filter { it.isNotEmpty() }
    } catch (_: Throwable) {
        emptyList()
    }

fun saveSecJobNameSuggestion(prefs: SharedPreferences, name: String) {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return
    val updated = (listOf(trimmed) + getSecJobNameSuggestions(prefs).filter { it != trimmed }).take(8)
    try {
        val arr = JSONArray().apply { updated.forEach { put(it) } }
        prefs.edit().putString(SEC_NAMES_KEY, arr.toString()).apply()
    } catch (_: Throwable) {}
}

fun getTodayJobLabel(prefs: SharedPreferences, jobType: String?, t: (String) -> String): String =
    when (jobType) {
        "hai_ca_phe" -> t("job_hai_ca_phe")
        "hai_tieu" -> t("job_hai_tieu")
        null, "" -> ""
        else -> getTodayCustomJobLabel(prefs, jobType)
    }

fun getHaiModeKey(prefs: SharedPreferences, jobType: String?): String {
    val uid = try {
        prefs.getString("pephan_current_uid", null)?.takeIf { it.isNotEmpty() } ?: "guest"
    } catch (_: Throwable) {
        "guest"
    }
    return "pephan_hai_mode_${jobType}_$uid"
}

@Composable
fun TodayValidationToast(
    message: String?,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(message) {
        if (message != null) {
            delay(2500)
            onDismiss()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(9990f)
            .navigationBarsPadding()
            .padding(bottom = 156.dp), // max(14px, safe-bottom) + 142px
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn(tween(240, easing = CNMotion.EaseOutExpo)) +
                slideInVertically(CNMotion.OffsetSpring) { 24 },
            exit = fadeOut(tween(180, easing = CNMotion.EaseOutSoft)) +
                slideOutVertically(tween(200, easing = CNMotion.EaseOutSoft)) { 20 },
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .shadow(CN.dockShadowElevation, RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .background(CN.cardInkBg)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PephanLogoMark(size = 18.dp, variant = PephanLogoVariant.Light)
                Text(
                    text = message.orEmpty(),
                    color = CN.cardInkFg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CN.fontRounded,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// ── Small Lucide 24x24 Canvas icons matching today.tsx ──────────────────────

@Composable
fun TodayLucideChevronRight(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply { moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f) }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun TodayLucideChevronDown(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun TodayLucidePlus(size: Dp, color: Color, strokeWidth: Float = 2.5f) {
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(12f, 5f), Offset(12f, 19f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(5f, 12f), Offset(19f, 12f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
fun TodayLucideX(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
fun TodayLucideCheck(size: Dp, color: Color, strokeWidth: Float = 2.6f) {
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply { moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f) }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun TodayLucideCheckCircle(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(color, radius = 10f, center = Offset(12f, 12f), style = st)
            val p = Path().apply { moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15f, 10f) }
            drawPath(p, color, style = st)
        }
    }
}

@Composable
fun TodayLucideDivide(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawCircle(color, radius = 1.4f, center = Offset(12f, 6f))
            drawLine(color, Offset(5f, 12f), Offset(19f, 12f), strokeWidth, StrokeCap.Round)
            drawCircle(color, radius = 1.4f, center = Offset(12f, 18f))
        }
    }
}

@Composable
fun TodayLucideTrash(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawLine(color, Offset(3f, 6f), Offset(21f, 6f), strokeWidth, StrokeCap.Round)
            val body = Path().apply {
                moveTo(19f, 6f); lineTo(19f, 20f)
                cubicTo(19f, 21f, 18f, 22f, 17f, 22f)
                lineTo(7f, 22f)
                cubicTo(6f, 22f, 5f, 21f, 5f, 20f)
                lineTo(5f, 6f)
            }
            drawPath(body, color, style = st)
            val lid = Path().apply {
                moveTo(8f, 6f); lineTo(8f, 4f)
                cubicTo(8f, 3f, 9f, 2f, 10f, 2f)
                lineTo(14f, 2f)
                cubicTo(15f, 2f, 16f, 3f, 16f, 4f)
                lineTo(16f, 6f)
            }
            drawPath(lid, color, style = st)
            drawLine(color, Offset(10f, 11f), Offset(10f, 17f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(14f, 11f), Offset(14f, 17f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
fun TodayLucideRotateCcw(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val arc = Path().apply {
                moveTo(3f, 12f)
                cubicTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
                cubicTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
                cubicTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
                cubicTo(9.48f, 3f, 7.21f, 4.04f, 5.6f, 5.7f)
                lineTo(3f, 8f)
            }
            drawPath(arc, color, style = st)
            val arrow = Path().apply { moveTo(3f, 3f); lineTo(3f, 8f); lineTo(8f, 8f) }
            drawPath(arrow, color, style = st)
        }
    }
}

@Composable
fun TodayLucideSquareFill(size: Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawRoundRect(color, Offset(3f, 3f), Size(18f, 18f), CornerRadius(3f, 3f))
        }
    }
}

@Composable
fun TodayLucideVolume2(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val body = Path().apply {
                moveTo(11f, 5f); lineTo(6f, 9f); lineTo(2f, 9f)
                lineTo(2f, 15f); lineTo(6f, 15f); lineTo(11f, 19f); close()
            }
            drawPath(body, color, style = st)
            val w1 = Path().apply { moveTo(15.54f, 8.46f); cubicTo(17.49f, 10.41f, 17.49f, 13.59f, 15.54f, 15.54f) }
            val w2 = Path().apply { moveTo(19.07f, 4.93f); cubicTo(22.97f, 8.83f, 22.97f, 15.17f, 19.07f, 19.07f) }
            drawPath(w1, color, style = st)
            drawPath(w2, color, style = st)
        }
    }
}
