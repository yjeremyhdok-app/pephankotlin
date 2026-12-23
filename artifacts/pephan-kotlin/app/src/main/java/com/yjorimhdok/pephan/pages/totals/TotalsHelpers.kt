package com.yjorimhdok.pephan.pages.totals

import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yjorimhdok.pephan.hooks.DayRecord
import com.yjorimhdok.pephan.hooks.DayStatus
import com.yjorimhdok.pephan.hooks.calcDayIncome
import com.yjorimhdok.pephan.lib.AdvanceShareLike
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.LocalRecord
import com.yjorimhdok.pephan.lib.SecondaryJobData
import com.yjorimhdok.pephan.lib.calcSecondaryTotal
import com.yjorimhdok.pephan.lib.calcSlotsTotalIncome
import com.yjorimhdok.pephan.lib.formatBagCount
import com.yjorimhdok.pephan.lib.getDayName
import com.yjorimhdok.pephan.lib.getRecordCoopCount
import com.yjorimhdok.pephan.lib.getRecordPartnerIds
import com.yjorimhdok.pephan.lib.getRecordPrice
import com.yjorimhdok.pephan.lib.getRecordTotalBags
import com.yjorimhdok.pephan.lib.getSlotBreakdown
import com.yjorimhdok.pephan.lib.normalizeBagValue
import com.yjorimhdok.pephan.lib.workerKeys
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Port 1:1 từ helpers & icons trong: artifacts/pephan/src/pages/totals.tsx
 */
internal data class TotalsAdvanceItem(
    val id: String,
    val name: String,
    val quantity: Double,
    val price: Double,
    val date: String,
    val sharedWorkerIds: List<Int>? = null,
    val sharedWorkerCounts: Map<Int, Int>? = null,
    val paid: Boolean = false,
    val paidAt: String? = null,
) {
    fun toShareLike(): AdvanceShareLike = AdvanceShareLike(
        price = price,
        sharedWorkerIds = sharedWorkerIds,
        sharedWorkerCounts = sharedWorkerCounts,
    )
}

internal data class TotalsKhoanExtra(
    val holeCount: Double? = null,
    val pricePerHole: Double? = null,
    val areaValue: Double? = null,
    val pricePerArea: Double? = null,
    val workerCount: Int? = null,
    val workerIds: List<Int>? = null,
)

internal data class TotalsHoSession(
    val workerIds: List<Int> = emptyList(),
    val gardenId: Int? = null,
)

internal data class TotalsCustomJob(
    val key: String,
    val label: String,
    val calcType: String? = null,
)

internal data class TotalsCombineMode(
    val enabled: Boolean = false,
    val jobs: List<String> = emptyList(),
)

internal data class TotalsKgPriceBreakdown(
    val price: Double,
    val days: Int,
    val kg: Double,
    val income: Double,
    val hasCoop: Boolean,
)

internal data class TotalsHoPriceBreakdown(
    val price: Double,
    val days: Int,
    val count: Double,
)

internal sealed class TotalsKhoanBreakdownStats {
    data class Ho(
        val totalHoles: Double,
        val priceBreakdown: List<TotalsHoPriceBreakdown>,
        val totalGross: Double,
        val workerCount: Int,
    ) : TotalsKhoanBreakdownStats()

    data class SaoHecta(
        val totalGross: Double,
        val workerCount: Int,
    ) : TotalsKhoanBreakdownStats()
}

internal data class TotalsDeductedDayItem(
    val key: String,
    val label: String,
    val income: Double,
    val originalIncome: Double,
    val isNgay: Boolean = false,
)

internal data class TotalsRankingItem(
    val workerId: Int,
    val workerName: String,
    val totalKg: Double,
    val income: Double?,
    val price: Double?,
    val hasData: Boolean,
)

internal data class TotalsLamCongRankingItem(
    val workerId: Int,
    val workerName: String,
    val days: Int,
    val income: Double,
)

internal data class TotalsCombineBreakdownItem(
    val jobType: String,
    val label: String,
    val income: Double,
    val days: Int,
    val detail: String,
)

internal data class TotalsDayDialogItem(
    val key: String,
    val label: String,
    val dayName: String,
    val isNgay: Boolean,
    val baseIncome: Double,
    val secIncome: Double,
    val overtimeIncome: Double,
    val hasSlots: Boolean,
    val secJobName: String? = null,
    val overtimeHours: Double = 0.0,
    val otRate: Double = 0.0,
)

internal data class TotalsAttendanceEntry(
    val date: String,
    val status: DayStatus,
    val overtimeHours: Double,
    val workerCount: Int?,
    val customHours: Double?,
    val adminSalarySnapshot: Double?,
    val overtimeRateSnapshot: Double?,
    val jobType: String?,
)

// ── Formatting helpers ───────────────────────────────────────────────────────

internal fun totalsFormatVnd(value: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN")).apply {
        maximumFractionDigits = 0
    }
    return nf.format(value.roundToLong())
}

internal fun totalsFormatNumber(value: Double, maxFractionDigits: Int = 2): String {
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN")).apply {
        minimumFractionDigits = 0
        this.maximumFractionDigits = maxFractionDigits
    }
    return nf.format(value)
}

internal fun totalsFormatK(vnd: Double, maxFractionDigits: Int = 1): String {
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN")).apply {
        minimumFractionDigits = 0
        this.maximumFractionDigits = maxFractionDigits
    }
    return nf.format(vnd / 1000.0)
}

internal fun totalsFormatNumCompact(value: Double): String {
    return if (value.isFinite() && value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        value.toString()
    }
}

internal fun totalsTodayYmd(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

internal fun totalsParseIsoDate(ymd: String): Date =
    try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(ymd.take(10)) ?: Date()
    } catch (_: Throwable) {
        Date()
    }

internal fun totalsFormatDateDmy(ymd: String): String =
    try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(ymd.take(10))
        if (d != null) SimpleDateFormat("dd/MM/yyyy", Locale.US).format(d) else ymd
    } catch (_: Throwable) {
        ymd
    }

internal fun totalsFormatDateDm(ymd: String): String =
    try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(ymd.take(10))
        if (d != null) SimpleDateFormat("dd/MM", Locale.US).format(d) else ymd
    } catch (_: Throwable) {
        ymd
    }

internal fun totalsFormatDateShortYy(ymd: String): String =
    try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(ymd.take(10))
        if (d != null) SimpleDateFormat("dd/MM/yy", Locale.US).format(d) else ymd
    } catch (_: Throwable) {
        ymd
    }

internal fun totalsEscHtml(s: String?): String =
    (s ?: "")
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

// ── Storage & domain helpers ─────────────────────────────────────────────────

internal fun totalsGetUid(prefs: SharedPreferences): String =
    prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"

internal fun totalsGetCustomJobList(prefs: SharedPreferences): List<TotalsCustomJob> =
    try {
        val raw = prefs.getString(KEYS.customJobs, null) ?: "[]"
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.optJSONObject(i)
            TotalsCustomJob(
                key = o?.optString("key", "") ?: "",
                label = o?.optString("label", "") ?: "",
                calcType = o?.optString("calcType", null)?.takeIf { it.isNotEmpty() && it != "null" },
            )
        }.filter { it.key.isNotEmpty() }
    } catch (_: Throwable) {
        emptyList()
    }

internal fun totalsGetCalcTypeForJob(prefs: SharedPreferences, key: String?): String? {
    if (key.isNullOrEmpty()) return null
    return totalsGetCustomJobList(prefs).find { it.key == key }?.calcType
}

internal fun totalsGetJobDisplayLabel(prefs: SharedPreferences, jobType: String?): String = when (jobType) {
    "hai_ca_phe" -> "Hái cà phê"
    "hai_tieu" -> "Hái tiêu"
    "lam_cong" -> "Làm công"
    null, "" -> "Hái khoán"
    else -> totalsGetCustomJobList(prefs).find { it.key == jobType }?.label ?: "Công việc làm khoán"
}

internal fun totalsLoadCombineMode(prefs: SharedPreferences): TotalsCombineMode =
    try {
        val raw = prefs.getString(KEYS.combineMode, null) ?: "{\"enabled\":false,\"jobs\":[]}"
        val o = JSONObject(raw)
        val arr = o.optJSONArray("jobs") ?: JSONArray()
        TotalsCombineMode(
            enabled = o.optBoolean("enabled", false),
            jobs = List(arr.length()) { i -> arr.optString(i, "") }.filter { it.isNotEmpty() },
        )
    } catch (_: Throwable) {
        TotalsCombineMode()
    }

internal fun totalsHoLikePrefix(ct: String?): String = when (ct) {
    "bao" -> "pephan_bao"
    "san_luong_kg" -> "pephan_slkg"
    else -> "pephan_ho"
}

internal fun totalsIsHoLike(ct: String?): Boolean =
    ct == "ho" || ct == "bao" || ct == "san_luong_kg"

internal fun totalsGetHoLikeUnit(ct: String?, t: (String) -> String): String = when (ct) {
    "bao" -> t("bao_unit")
    "san_luong_kg" -> "kg"
    else -> t("ho_unit")
}

private fun parseKhoanExtra(raw: String?): TotalsKhoanExtra {
    if (raw.isNullOrEmpty()) return TotalsKhoanExtra()
    return try {
        val o = JSONObject(raw)
        val wIdsArr = o.optJSONArray("workerIds")
        val wIds = if (wIdsArr != null) {
            List(wIdsArr.length()) { i -> wIdsArr.optInt(i) }.filter { it > 0 }
        } else null
        TotalsKhoanExtra(
            holeCount = if (o.has("holeCount") && !o.isNull("holeCount")) o.optDouble("holeCount") else null,
            pricePerHole = if (o.has("pricePerHole") && !o.isNull("pricePerHole")) o.optDouble("pricePerHole") else null,
            areaValue = if (o.has("areaValue") && !o.isNull("areaValue")) o.optDouble("areaValue") else null,
            pricePerArea = if (o.has("pricePerArea") && !o.isNull("pricePerArea")) o.optDouble("pricePerArea") else null,
            workerCount = if (o.has("workerCount") && !o.isNull("workerCount")) o.optInt("workerCount") else null,
            workerIds = wIds,
        )
    } catch (_: Throwable) {
        TotalsKhoanExtra()
    }
}

internal fun totalsLoadHoSession(
    prefs: SharedPreferences,
    jt: String,
    date: String,
    ct: String? = null,
): TotalsHoSession {
    val k = "${totalsHoLikePrefix(ct)}_session_${jt}_$date"
    return try {
        val raw = prefs.getString(k, null) ?: return TotalsHoSession()
        val o = JSONObject(raw)
        val arr = o.optJSONArray("workerIds")
        val ids = if (arr != null) List(arr.length()) { i -> arr.optInt(i) }.filter { it > 0 } else emptyList()
        val gId = if (o.has("gardenId") && !o.isNull("gardenId")) o.optInt("gardenId") else null
        TotalsHoSession(workerIds = ids, gardenId = gId)
    } catch (_: Throwable) {
        TotalsHoSession()
    }
}

internal fun totalsLoadKhoanExtra(
    prefs: SharedPreferences,
    jt: String,
    wid: Int,
    gid: Int,
    date: String,
    ct: String? = null,
): TotalsKhoanExtra {
    return try {
        if (!ct.isNullOrEmpty()) {
            val specific = parseKhoanExtra(prefs.getString("pephan_khoan_extra_${jt}_${ct}_${wid}_${gid}_$date", null))
            if (specific.holeCount != null || specific.areaValue != null) return specific
            val session = totalsLoadHoSession(prefs, jt, date, ct)
            val workerIds = if (session.workerIds.isNotEmpty()) session.workerIds else if (wid > 0) listOf(wid) else emptyList()
            if (workerIds.isNotEmpty()) {
                val wk = workerIds.sorted().joinToString("-")
                val hoData = parseKhoanExtra(prefs.getString("${totalsHoLikePrefix(ct)}_count_${jt}_${wk}_$date", null))
                if (hoData.holeCount != null || hoData.pricePerHole != null) {
                    return hoData.copy(workerCount = hoData.workerCount ?: workerIds.size)
                }
            }
            return specific
        }
        val old = parseKhoanExtra(prefs.getString("pephan_khoan_extra_${jt}_${wid}_${gid}_$date", null))
        if (old.holeCount != null || old.areaValue != null) return old
        for (ctTry in listOf("san_luong_kg", "bao", "ho", "sao_hecta")) {
            val specific = parseKhoanExtra(prefs.getString("pephan_khoan_extra_${jt}_${ctTry}_${wid}_${gid}_$date", null))
            if (specific.holeCount != null || specific.areaValue != null) return specific
        }
        val session = totalsLoadHoSession(prefs, jt, date, null)
        val workerIds = if (session.workerIds.isNotEmpty()) session.workerIds else if (wid > 0) listOf(wid) else emptyList()
        if (workerIds.isNotEmpty()) {
            val wk = workerIds.sorted().joinToString("-")
            val hoData = parseKhoanExtra(prefs.getString("pephan_ho_count_${jt}_${wk}_$date", null))
            if (hoData.holeCount != null || hoData.pricePerHole != null) {
                return hoData.copy(workerCount = hoData.workerCount ?: workerIds.size)
            }
        }
        old
    } catch (_: Throwable) {
        TotalsKhoanExtra()
    }
}

internal fun totalsCalcKhoanIncome(
    extra: TotalsKhoanExtra,
    calcType: String?,
    fallbackPrice: Double,
): Double {
    if (totalsIsHoLike(calcType)) {
        val hc = extra.holeCount ?: 0.0
        val pph = extra.pricePerHole ?: 0.0
        val gross = hc * pph * 1000.0
        val wc = (extra.workerCount ?: 1).coerceAtLeast(1)
        return gross / wc
    }
    if (calcType == "sao_hecta") {
        val ppa = extra.pricePerArea ?: 0.0
        val wc = (extra.workerCount ?: 1).coerceAtLeast(1)
        val p = if (ppa > 0.0) ppa else fallbackPrice
        return if (p > 0.0) ((p * 1000.0) / wc).roundToLong().toDouble() else 0.0
    }
    return 0.0
}

internal fun totalsGetRecordDayIncome(
    prefs: SharedPreferences,
    r: LocalRecord,
    calcType: String?,
    fallbackPrice: Double,
): Double {
    if (totalsIsHoLike(calcType) || calcType == "sao_hecta") {
        val extra = totalsLoadKhoanExtra(prefs, r.jobType ?: "", r.workerId, r.gardenOwnerId, r.date, calcType)
        return totalsCalcKhoanIncome(extra, calcType, fallbackPrice)
    }
    val p = getRecordPrice(r, fallbackPrice)
    return ((r.totalKg * p * 1000.0) / getRecordCoopCount(r)).roundToLong().toDouble()
}

internal fun totalsAttendanceBelongsToJob(recordJobType: String?, jobType: String): Boolean =
    if (jobType == "lam_cong") {
        recordJobType.isNullOrEmpty() || recordJobType == "lam_cong"
    } else {
        recordJobType == jobType
    }

internal fun totalsLoadAttendanceMap(
    prefs: SharedPreferences,
    raw: String?,
): Map<String, JSONObject> {
    if (raw.isNullOrEmpty()) return emptyMap()
    return try {
        val obj = JSONObject(raw)
        val out = LinkedHashMap<String, JSONObject>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optJSONObject(k)
            if (v != null) out[k] = v
        }
        out
    } catch (_: Throwable) {
        emptyMap()
    }
}

internal fun totalsLoadAttendanceForJob(
    prefs: SharedPreferences,
    uid: String,
    wid: Int,
    gid: Int,
    jobType: String,
): Map<String, JSONObject> {
    val legacyKey = workerKeys.lcAttendance(uid, wid.toString(), gid.toString())
    val legacy = totalsLoadAttendanceMap(prefs, prefs.getString(legacyKey, null))
    if (jobType == "lam_cong") return legacy
    val separateKey = workerKeys.haiNgayAttendance(uid, wid.toString(), gid.toString(), jobType)
    val separate = totalsLoadAttendanceMap(prefs, prefs.getString(separateKey, null))
    val out = LinkedHashMap<String, JSONObject>()
    for ((k, v) in legacy) {
        if (v.optString("jobType", "") == jobType) out[k] = v
    }
    for ((k, v) in separate) out[k] = v
    return out
}

internal fun totalsLoadAdvancesItemsForPair(
    prefs: SharedPreferences,
    ownerId: Int?,
    workerId: Int?,
): List<TotalsAdvanceItem> {
    return try {
        val key = "pephan_advances_${ownerId ?: 0}_${workerId ?: 0}"
        val saved = prefs.getString(key, null) ?: return emptyList()
        val arr = JSONArray(saved)
        val list = mutableListOf<TotalsAdvanceItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optBoolean("paid", false)) continue
            val sharedArr = o.optJSONArray("sharedWorkerIds")
            val sharedIds = if (sharedArr != null) {
                List(sharedArr.length()) { j -> sharedArr.optInt(j) }.filter { it > 0 }
            } else null
            val countsObj = o.optJSONObject("sharedWorkerCounts")
            val countsMap = if (countsObj != null) {
                val m = mutableMapOf<Int, Int>()
                val ks = countsObj.keys()
                while (ks.hasNext()) {
                    val ksKey = ks.next()
                    val id = ksKey.toIntOrNull()
                    if (id != null) m[id] = countsObj.optInt(ksKey)
                }
                m
            } else null
            list.add(
                TotalsAdvanceItem(
                    id = o.optString("id", ""),
                    name = o.optString("name", ""),
                    quantity = o.optDouble("quantity", 1.0),
                    price = o.optDouble("price", 0.0),
                    date = o.optString("date", ""),
                    sharedWorkerIds = sharedIds,
                    sharedWorkerCounts = countsMap,
                    paid = false,
                    paidAt = o.optString("paidAt", null)?.takeIf { it.isNotEmpty() && it != "null" },
                ),
            )
        }
        list
    } catch (_: Throwable) {
        emptyList()
    }
}

internal fun totalsSynthesizeHoRecords(
    prefs: SharedPreferences,
    rawRecords: List<LocalRecord>,
    workerId: Int?,
    gardenOwnerId: Int?,
    jobType: String?,
    calcType: String?,
): List<LocalRecord> {
    if (workerId == null || gardenOwnerId == null || jobType.isNullOrEmpty() || !totalsIsHoLike(calcType)) {
        return rawRecords
    }
    val prefix = "${totalsHoLikePrefix(calcType)}_session_${jobType}_"
    val synth = mutableListOf<LocalRecord>()
    var fakeId = -1
    for ((key, rawValue) in prefs.all) {
        if (!key.startsWith(prefix)) continue
        val date = key.removePrefix(prefix)
        val rawStr = rawValue as? String ?: continue
        try {
            val sessionObj = JSONObject(rawStr)
            val arr = sessionObj.optJSONArray("workerIds") ?: continue
            val workerIds = List(arr.length()) { i -> arr.optInt(i) }
            if (!workerIds.contains(workerId)) continue
            if (sessionObj.optInt("gardenId", -1) != gardenOwnerId) continue
            if (rawRecords.any { it.date == date }) continue
            val groupKey = workerIds.sorted().joinToString("-")
            val countKey = "${totalsHoLikePrefix(calcType)}_count_${jobType}_${groupKey}_$date"
            val hoData = parseKhoanExtra(prefs.getString(countKey, null))
            val hc = hoData.holeCount ?: 0.0
            if (hc == 0.0) continue
            synth.add(
                LocalRecord(
                    id = fakeId--,
                    workerId = workerId,
                    gardenOwnerId = gardenOwnerId,
                    date = date,
                    columns = listOf(listOf(hc)),
                    totalKg = hc,
                    jobType = jobType,
                    calcType = calcType,
                    createdAt = date,
                    updatedAt = date,
                ),
            )
        } catch (_: Throwable) {}
    }
    return if (synth.isEmpty()) rawRecords else rawRecords + synth
}

internal fun totalsSynthesizeHoRecordsMulti(
    prefs: SharedPreferences,
    allRecords: List<LocalRecord>,
    selWorkers: Set<Int>,
    selOwners: Set<Int>,
    jobType: String?,
    currentJt: String,
    isCustomJob: Boolean,
    calcType: String?,
): List<LocalRecord> {
    if (!totalsIsHoLike(calcType) || jobType.isNullOrEmpty()) return emptyList()
    val prefix = "${totalsHoLikePrefix(calcType)}_session_${jobType}_"
    val synth = mutableListOf<LocalRecord>()
    var fakeId = -1000
    for ((key, rawValue) in prefs.all) {
        if (!key.startsWith(prefix)) continue
        val date = key.removePrefix(prefix)
        val rawStr = rawValue as? String ?: continue
        try {
            val sessionObj = JSONObject(rawStr)
            val arr = sessionObj.optJSONArray("workerIds") ?: continue
            val workerIds = List(arr.length()) { i -> arr.optInt(i) }
            val gid = sessionObj.optInt("gardenId", -1)
            if (gid <= 0 || !selOwners.contains(gid)) continue
            for (wid in selWorkers) {
                if (!workerIds.contains(wid)) continue
                val hasReal = allRecords.any { r ->
                    r.workerId == wid &&
                        r.gardenOwnerId == gid &&
                        r.date == date &&
                        (r.jobType.orEmpty().ifEmpty { "hai_ca_phe" }) == currentJt &&
                        (!isCustomJob || r.calcType == calcType)
                }
                if (hasReal) continue
                val groupKey = workerIds.sorted().joinToString("-")
                val countKey = "${totalsHoLikePrefix(calcType)}_count_${jobType}_${groupKey}_$date"
                val hoData = parseKhoanExtra(prefs.getString(countKey, null))
                val hc = hoData.holeCount ?: 0.0
                if (hc == 0.0) continue
                synth.add(
                    LocalRecord(
                        id = fakeId--,
                        workerId = wid,
                        gardenOwnerId = gid,
                        date = date,
                        columns = listOf(listOf(hc)),
                        totalKg = hc,
                        jobType = jobType,
                        calcType = calcType,
                        createdAt = date,
                        updatedAt = date,
                    ),
                )
            }
        } catch (_: Throwable) {}
    }
    return synth
}

// ── Print HTML builders ──────────────────────────────────────────────────────

internal fun totalsBuildLamCongPrintHtml(
    wName: String,
    oName: String,
    adminSalary: Int,
    overtimeRate: Int,
    activeEntries: List<TotalsAttendanceEntry>,
    workedEntries: List<TotalsAttendanceEntry>,
    absentCount: Int,
    totalOtHours: Double,
    grossIncome: Double,
    advancesTotal: Double,
    netIncome: Double,
    t: (String) -> String,
): String {
    val printEntries = activeEntries.sortedBy { it.date }
    val rows = printEntries.joinToString("") { entry ->
        val dateObj = totalsParseIsoDate(entry.date)
        val dateStr = totalsFormatDateDmy(entry.date)
        val dow = getDayName(dateObj, t)
        val isWorked = entry.status == DayStatus.Worked
        val wc = entry.workerCount ?: 1
        val dayIncome = if (isWorked) {
            calcDayIncome(adminSalary.toDouble(), overtimeRate.toDouble(), entry.overtimeHours, entry.customHours) * wc
        } else 0.0
        val workType = when {
            !isWorked -> "Nghỉ"
            entry.customHours == 4.0 -> "½ ngày (4h)"
            entry.customHours != null -> "${totalsFormatNumCompact(entry.customHours)}h tùy chỉnh"
            else -> "Đủ ngày"
        }
        """<tr ${if (!isWorked) "class=\"absent\"" else ""}>
        <td>$dateStr</td>
        <td style="text-transform:capitalize">$dow</td>
        <td>$workType</td>
        <td>${if (wc > 1) "$wc ${t("worker_unit_person")}" else "-"}</td>
        <td>${if (isWorked && entry.overtimeHours > 0) "${totalsFormatNumCompact(entry.overtimeHours)}h" else "-"}</td>
        <td>${if (isWorked) "${totalsFormatVnd(adminSalary * 1000.0)} đ" else "-"}</td>
        <td>${if (isWorked && entry.overtimeHours > 0) "${totalsFormatVnd(overtimeRate * entry.overtimeHours * 1000.0)} đ" else "-"}</td>
        <td>${if (isWorked) "${totalsFormatVnd(dayIncome)} đ" else "-"}</td>
      </tr>"""
    }
    val deductRow = if (advancesTotal > 0) {
        """<tr class="deduct-row"><td colspan="7" style="text-align:right;font-style:italic">Trừ ứng tiền</td><td>-${totalsFormatVnd(advancesTotal)} đ</td></tr>"""
    } else ""
    val printDate = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())

    return """<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="utf-8">
  <title>Phiếu làm công – ${totalsEscHtml(wName)}</title>
  <style>
    body { font-family: Arial, sans-serif; padding: 24px; font-size: 12.5px; color: #111; }
    h2 { text-align: center; font-size: 17px; margin: 0 0 3px; letter-spacing: 0.8px; }
    .subtitle { text-align: center; font-size: 11.5px; color: #555; margin: 0 0 12px; }
    .info-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 5px 20px; margin-bottom: 12px; }
    .info-row { font-size: 12px; }
    .info-label { color: #666; }
    .info-val { font-weight: bold; }
    table { width: 100%; border-collapse: collapse; margin-top: 4px; }
    thead { display: table-header-group; }
    tfoot { display: table-row-group; break-inside: avoid; page-break-inside: avoid; }
    tr { break-inside: avoid; page-break-inside: avoid; }
    th { background: #f0fdf4; border: 1px solid #aaa; padding: 6px 6px; text-align: center; font-size: 11.5px; }
    td { border: 1px solid #aaa; padding: 5px 6px; text-align: center; font-size: 11.5px; }
    tr.absent td { color: #999; background: #fafafa; }
    tr:nth-child(even):not(.absent) td { background: #f9fafb; }
    .total-row td { background: #fef3c7; font-weight: bold; font-size: 12px; }
    .deduct-row td { color: #dc2626; }
    .net-row td { background: #065f46; color: white; font-weight: bold; font-size: 13.5px; }
    .footer { margin-top: 14px; display: flex; justify-content: space-between; font-size: 11px; color: #555; break-inside: avoid; page-break-inside: avoid; }
    @page { size: A4; margin: 9mm; }
    @media print {
      body { padding: 4px 2px; font-size: 11.5px; }
      th, td { padding: 4px 5px; font-size: 11px; }
      .net-row td { font-size: 12.5px; }
    }
  </style>
</head>
<body>
  <h2>PHIẾU THANH TOÁN LÀM CÔNG</h2>
  <p class="subtitle">Tổng kết công việc theo ngày</p>
  <div class="info-grid">
    <div class="info-row"><span class="info-label">Người làm: </span><span class="info-val">${totalsEscHtml(wName)}</span></div>
    <div class="info-row"><span class="info-label">Chủ làm việc: </span><span class="info-val">${totalsEscHtml(oName)}</span></div>
    <div class="info-row"><span class="info-label">Lương HC: </span><span class="info-val">$adminSalary nghìn/ngày</span></div>
    <div class="info-row"><span class="info-label">Giá tăng ca: </span><span class="info-val">$overtimeRate nghìn/giờ</span></div>
  </div>
  <table>
    <thead>
      <tr>
        <th>Ngày</th>
        <th>Thứ</th>
        <th>Trạng thái</th>
        <th>Số người</th>
        <th>Tăng ca</th>
        <th>Lương HC</th>
        <th>${totalsEscHtml(t("ot_abbr"))}</th>
        <th>Thành tiền</th>
      </tr>
    </thead>
    <tbody>$rows</tbody>
    <tfoot>
      <tr class="total-row">
        <td colspan="2"><strong>Tổng cộng</strong></td>
        <td>${workedEntries.size} ngày / $absentCount nghỉ</td>
        <td>-</td>
        <td>${totalsFormatNumCompact(totalOtHours)}h</td>
        <td>${totalsFormatVnd(workedEntries.size * adminSalary * 1000.0)} đ</td>
        <td>${totalsFormatVnd(totalOtHours * overtimeRate * 1000.0)} đ</td>
        <td>${totalsFormatVnd(grossIncome)} đ</td>
      </tr>
      $deductRow
      <tr class="net-row">
        <td colspan="7"><strong>Thực nhận</strong></td>
        <td><strong>${totalsFormatVnd(netIncome)} đ</strong></td>
      </tr>
    </tfoot>
  </table>
  <div class="footer">
    <span>Ngày in: $printDate</span>
    <span>PEPHAN – Quản lý thu nhập</span>
  </div>
</body>
</html>"""
}

internal fun totalsBuildHaiKhoanPrintHtml(
    prefs: SharedPreferences,
    workerName: String,
    ownerName: String,
    jobLabel: String,
    isCustomJob: Boolean,
    calcType: String?,
    price: Double,
    kgPriceDisplay: String,
    kgPriceBreakdownCount: Int,
    sortedRecords: List<LocalRecord>,
    secJobByDate: Map<String, SecondaryJobData>,
    secTotalIncome: Double,
    ngayWorkedEntries: List<Pair<String, DayRecord>>,
    ngayTotalIncome: Double,
    adminSalary: Int,
    overtimeRate: Int,
    deductedDayItems: List<TotalsDeductedDayItem>,
    dayDeductTotal: Double,
    grandTotal: Double,
    grandTotalBags: Double,
    grossKhoanIncome: Double,
    advancesTotal: Double,
    netIncome: Double,
    getWorkerName: (Int?) -> String,
    t: (String) -> String,
): String {
    val safeWorkerName = totalsEscHtml(workerName)
    val safeOwnerName = totalsEscHtml(ownerName)
    val safeJobLabel = totalsEscHtml(jobLabel)
    val unitLabel = when {
        totalsIsHoLike(calcType) -> when (calcType) {
            "bao" -> "bao"
            "san_luong_kg" -> "kg"
            else -> "hố"
        }
        calcType == "sao_hecta" -> "sào"
        else -> "kg"
    }
    val ownerLabel = if (isCustomJob) "Chủ làm" else "Chủ vườn"
    val workerLabel = if (isCustomJob) "Tốp làm" else "Tốp hái"
    val printDateStr = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())

    data class StackRow(val idx: Int, val kg: Double, val bagWeight: Double?)
    data class StackCol(val items: List<StackRow>, val sum: Double, val colBag: Double)

    fun buildDayBlock(r: LocalRecord, forceWide: Boolean): String {
        val dateStr = totalsFormatDateDmy(r.date)
        val dayIncome = totalsGetRecordDayIncome(prefs, r, calcType, price)
        val dayBags = if (totalsIsHoLike(calcType) || calcType == "sao_hecta") 0.0 else getRecordTotalBags(r)
        val secJob = secJobByDate[r.date]
        val secKg = secJob?.let { calcSecondaryTotal(it.columns) } ?: 0.0
        val secIncome = if (secJob?.price != null) secKg * secJob.price * 1000.0 else 0.0
        val secLine = if (secIncome > 0) {
            """<div class="sec-note">+ Việc phụ (${totalsEscHtml(secJob?.name ?: "Việc phụ")}): ${totalsFormatNumber(secKg)} kg × ${totalsFormatNumCompact(secJob?.price ?: 0.0)} nghìn/kg = <strong>+${totalsFormatVnd(secIncome)} đ</strong></div>"""
        } else ""

        val viUnit = when (calcType) {
            "bao" -> "bao"
            "san_luong_kg" -> "kg"
            else -> "hố"
        }
        val quantitySummary = when {
            totalsIsHoLike(calcType) -> {
                val ex = totalsLoadKhoanExtra(prefs, r.jobType ?: "", r.workerId, r.gardenOwnerId, r.date, calcType)
                "${totalsFormatNumber(ex.holeCount ?: r.totalKg)} $viUnit"
            }
            calcType == "sao_hecta" -> {
                val ex = totalsLoadKhoanExtra(prefs, r.jobType ?: "", r.workerId, r.gardenOwnerId, r.date, calcType)
                "${totalsFormatNumber(ex.areaValue ?: r.totalKg)} sào"
            }
            else -> "${totalsFormatNumber(r.totalKg)} kg${if (dayBags > 0) " (${formatBagCount(dayBags)} bao)" else ""}"
        }

        var runningIdx = 0
        val stacks = r.columns.mapIndexed { ci, col ->
            val items = mutableListOf<StackRow>()
            for (ri in col.indices) {
                val valKg = col[ri]
                if (valKg != 0.0) {
                    runningIdx++
                    val rawBag = normalizeBagValue(r.colCellBags?.getOrNull(ci)?.getOrNull(ri))
                    items.add(StackRow(runningIdx, valKg, if (rawBag > 0 && rawBag != 1.0) rawBag else null))
                }
            }
            val sum = items.sumOf { it.kg }
            val colBag = if (totalsIsHoLike(calcType) || calcType == "sao_hecta") 0.0 else normalizeBagValue(r.colBags?.getOrNull(ci))
            StackCol(items, sum, colBag)
        }.filter { it.items.isNotEmpty() }

        val stacksHtml = if (stacks.isNotEmpty()) {
            """<div class="stacks-wrap">${
                stacks.joinToString("") { st ->
                    val rowsHtml = st.items.joinToString("") { c ->
                        """<div class="num-row">
                  <span class="num-idx">${c.idx}.</span>
                  <span class="num-val">${totalsFormatNumber(c.kg)}</span>
                  <span class="num-note">${if (c.bagWeight != null) "(${formatBagCount(c.bagWeight)})" else ""}</span>
                </div>"""
                    }
                    """<div class="num-stack">
              $rowsHtml
              <div class="num-rule"></div>
              <div class="num-row num-sum-row">
                <span class="num-idx"></span>
                <span class="num-sum">${totalsFormatNumber(st.sum)}</span>
                <span class="num-note">${if (st.colBag > 0) "${formatBagCount(st.colBag)} bao" else ""}</span>
              </div>
            </div>"""
                }
            }</div>"""
        } else {
            """<div class="cells-empty">Không có ô số kg chi tiết</div>"""
        }

        val dayUnitPrice = if (!totalsIsHoLike(calcType) && calcType != "sao_hecta") getRecordPrice(r, price) else 0.0
        val dayCoopCount = if (!totalsIsHoLike(calcType) && calcType != "sao_hecta") getRecordCoopCount(r) else 1
        val dayPartnerNames = if (dayCoopCount > 1) {
            getRecordPartnerIds(r).map { getWorkerName(it) }.filter { it.isNotEmpty() }
        } else emptyList()
        val coopPrintNote = if (dayCoopCount > 1) {
            " · Hợp tác${if (dayPartnerNames.isNotEmpty()) " (${totalsEscHtml(dayPartnerNames.joinToString(", "))})" else ""} ÷$dayCoopCount"
        } else ""
        val isWide = forceWide || stacks.size >= 4
        return """
        <div class="day-card${if (isWide) " day-card-wide" else ""}">
          <div class="day-head">
            <span class="day-date">Ngày $dateStr</span>
            <span class="day-owner">$ownerLabel: <strong>$safeOwnerName</strong></span>
          </div>
          $stacksHtml
          <div class="day-total">
            <span class="day-total-qty">Tổng ngày: <strong>$quantitySummary${if (dayUnitPrice > 0 && kgPriceBreakdownCount > 1) " · ${totalsFormatNumCompact(dayUnitPrice)}k/kg" else ""}$coopPrintNote</strong></span>
            <span class="day-total-money">${totalsFormatVnd(dayIncome)} đ</span>
          </div>
          $secLine
        </div>"""
    }

    val daysPerPage = 6
    val dayPages = if (sortedRecords.isEmpty()) listOf(emptyList()) else sortedRecords.chunked(daysPerPage)
    val totalPages = dayPages.size

    val secDays = secJobByDate.entries.filter { it.value.price != null }
    val secSection = if (secDays.isNotEmpty()) {
        val rows = secDays.joinToString("") { (date, sec) ->
            val dateStr = totalsFormatDateDmy(date)
            val kg = calcSecondaryTotal(sec.columns)
            val inc = kg * (sec.price ?: 0.0) * 1000.0
            """<div class="extra-row">
              <span>$dateStr · ${totalsEscHtml(sec.name.orEmpty().ifBlank { "Việc phụ" })} (${totalsFormatNumber(kg)} kg × ${totalsFormatNumCompact(sec.price ?: 0.0)}k)</span>
              <strong style="color:#6d28d9">+${totalsFormatVnd(inc)} đ</strong>
            </div>"""
        }
        """<div class="extra-section">
          <div class="extra-title" style="color:#6d28d9;border-color:#ddd6fe">Việc phụ (${secDays.size} ngày) — Tổng: ${totalsFormatVnd(secTotalIncome)} đ</div>
          $rows
        </div>"""
    } else ""

    var ngaySummaryTotalOtHours = 0.0
    var ngaySummaryOtIncome = 0.0
    var ngaySummaryHalfCount = 0
    var ngaySummaryHalfIncome = 0.0
    var ngaySummaryCustomCount = 0
    var ngaySummaryCustomIncome = 0.0

    val ngayRowsHtml = ngayWorkedEntries.joinToString("") { (date, entry) ->
        val dateStr = totalsFormatDateDmy(date)
        val wc = entry.workerCount ?: 1
        val daySalary = entry.adminSalarySnapshot ?: adminSalary.toDouble()
        val dayOtRate = entry.overtimeRateSnapshot ?: overtimeRate.toDouble()
        val customH = entry.customHours
        val otHours = entry.overtimeHours
        val slotsTotal = calcSlotsTotalIncome(prefs, date, wc, daySalary, dayOtRate)
        val dayInc: Double
        val detailLines = mutableListOf<String>()

        if (slotsTotal > 0) {
            dayInc = slotsTotal
            val groups = getSlotBreakdown(prefs, date, wc, daySalary, dayOtRate)
            groups.forEach { g ->
                when {
                    g.hours < 8.0 -> {
                        val label = if (g.hours == 4.0) "½ ngày (4h)" else "${totalsFormatNumCompact(g.hours)}h tùy chỉnh"
                        detailLines.add("${g.count} ${t("worker_unit_person")} × $label × ${totalsFormatNumCompact(daySalary)}k")
                        if (g.hours == 4.0) { ngaySummaryHalfCount += g.count; ngaySummaryHalfIncome += g.total }
                        else { ngaySummaryCustomCount += g.count; ngaySummaryCustomIncome += g.total }
                    }
                    g.overtimeHours > 0 -> {
                        detailLines.add("${g.count} ${t("worker_unit_person")} × ngày + ${t("ot_abbr")} ${totalsFormatNumCompact(g.overtimeHours)}h × ${totalsFormatNumCompact(dayOtRate)}k")
                        ngaySummaryTotalOtHours += g.overtimeHours * g.count
                        ngaySummaryOtIncome += g.count * g.overtimeHours * dayOtRate * 1000.0
                    }
                    else -> detailLines.add("${g.count} ${t("worker_unit_person")} × ngày × ${totalsFormatNumCompact(daySalary)}k")
                }
            }
        } else if (customH != null) {
            val inc = ((daySalary / 8.0) * customH * 1000.0) * wc
            dayInc = inc
            val label = if (customH == 4.0) "½ ngày (4h)" else "${totalsFormatNumCompact(customH)}h tùy chỉnh"
            detailLines.add("$wc ${t("worker_unit_person")} × $label × ${totalsFormatNumCompact(daySalary)}k")
            if (customH == 4.0) { ngaySummaryHalfCount += wc; ngaySummaryHalfIncome += inc }
            else { ngaySummaryCustomCount += wc; ngaySummaryCustomIncome += inc }
        } else {
            val baseInc = daySalary * 1000.0 * wc
            val otInc = dayOtRate * otHours * 1000.0 * wc
            dayInc = baseInc + otInc
            detailLines.add("$wc ${t("worker_unit_person")} × ngày × ${totalsFormatNumCompact(daySalary)}k")
            if (otHours > 0) {
                detailLines.add("${t("ot_abbr")} ${totalsFormatNumCompact(otHours)}h × ${totalsFormatNumCompact(dayOtRate)}k")
                ngaySummaryTotalOtHours += otHours * wc
                ngaySummaryOtIncome += otInc
            }
        }
        """<div class="extra-row">
            <span><strong>$dateStr</strong> · ${totalsEscHtml(detailLines.joinToString(" | "))}</span>
            <strong>${totalsFormatVnd(dayInc)} đ</strong>
          </div>"""
    }

    val ngaySummaryLine = listOfNotNull(
        if (ngaySummaryOtIncome > 0) "Tổng tăng ca (${totalsFormatNumCompact(ngaySummaryTotalOtHours)}h): +${totalsFormatVnd(ngaySummaryOtIncome)} đ" else null,
        if (ngaySummaryHalfIncome > 0) "Tổng ½ ngày ($ngaySummaryHalfCount lượt): ${totalsFormatVnd(ngaySummaryHalfIncome)} đ" else null,
        if (ngaySummaryCustomIncome > 0) "Tổng giờ tùy chỉnh ($ngaySummaryCustomCount lượt): ${totalsFormatVnd(ngaySummaryCustomIncome)} đ" else null,
    ).joinToString(" · ")

    val ngaySection = if (ngayWorkedEntries.isNotEmpty()) {
        """<div class="extra-section">
          <div class="extra-title" style="color:#0369a1;border-color:#bae6fd">Hái ngày (${ngayWorkedEntries.size} ngày)</div>
          $ngayRowsHtml
          ${if (ngaySummaryLine.isNotEmpty()) "<div class=\"extra-sub\">$ngaySummaryLine</div>" else ""}
          <div class="extra-total">
            <span>Tổng hái ngày</span>
            <strong>${totalsFormatVnd(ngayTotalIncome)} đ</strong>
          </div>
        </div>"""
    } else ""

    val deductedDaysSection = if (deductedDayItems.isNotEmpty()) {
        val rows = deductedDayItems.joinToString("") { item ->
            val hasCustom = item.income < item.originalIncome
            val typeLabel = if (item.isNgay) {
                if (isCustomJob) "Làm ngày" else "Hái ngày"
            } else {
                if (isCustomJob) "Làm khoán" else "Hái khoán"
            }
            """<div class="extra-row">
              <span>${totalsEscHtml(item.label)} · $typeLabel${if (hasCustom) " (còn ${totalsFormatVnd(item.originalIncome - item.income)} đ)" else ""}</span>
              <strong style="color:#0369a1">-${totalsFormatVnd(item.income)} đ</strong>
            </div>"""
        }
        """<div class="extra-section">
          <div class="extra-title" style="color:#0369a1;border-color:#bae6fd">Ngày đã lấy tiền trước (${deductedDayItems.size} ngày)</div>
          $rows
          <div class="extra-total">
            <span>Tổng đã lấy</span>
            <strong style="color:#0369a1">-${totalsFormatVnd(dayDeductTotal)} đ</strong>
          </div>
        </div>"""
    } else ""

    val summaryBlock = """
      <div class="summary-box">
        <div class="summary-line">
          <span>Tổng cộng (${sortedRecords.size} ngày)</span>
          <span><strong>${totalsFormatNumber(grandTotal)} $unitLabel${if (grandTotalBags > 0) " · ${formatBagCount(grandTotalBags)} bao" else ""}</strong></span>
        </div>
        <div class="summary-line">
          <span>Tiền hái khoán</span>
          <strong>${totalsFormatVnd(grossKhoanIncome)} đ</strong>
        </div>
        ${if (advancesTotal > 0) "<div class=\"summary-line deduct\"><span>Trừ ứng tiền</span><strong>-${totalsFormatVnd(advancesTotal)} đ</strong></div>" else ""}
        <div class="summary-net">
          <span>Thực nhận</span>
          <span>${totalsFormatVnd(netIncome)} đ</span>
        </div>
      </div>"""

    val pagesHtml = dayPages.mapIndexed { pageIdx, pageRecords ->
        val isLast = pageIdx == totalPages - 1
        val pageNum = pageIdx + 1
        val priceMeta = if (!totalsIsHoLike(calcType) && calcType != "sao_hecta") {
            "<span>Đơn giá: <strong>$kgPriceDisplay nghìn/kg</strong></span>"
        } else ""
        val cardsHtml = if (pageRecords.isNotEmpty()) {
            pageRecords.joinToString("") { r -> buildDayBlock(r, pageRecords.size == 1) }
        } else {
            """<div class="cells-empty day-card-wide" style="text-align:center;padding:18px 0">Chưa có ngày hái khoán</div>"""
        }
        """<section class="page${if (isLast) " last-page" else ""}">
          <div class="page-head">
            <h2>${if (isCustomJob) "PHIẾU THANH TOÁN LÀM KHOÁN" else "PHIẾU THANH TOÁN HÁI KHOÁN"}</h2>
            <p class="subtitle">$safeJobLabel${if (totalPages > 1) " · Trang $pageNum/$totalPages" else ""}</p>
            <div class="meta-bar">
              <span>$workerLabel: <strong>$safeWorkerName</strong></span>
              <span>$ownerLabel: <strong>$safeOwnerName</strong></span>
              $priceMeta
              <span>Tổng số ngày: <strong>${sortedRecords.size} ngày</strong></span>
            </div>
          </div>
          <div class="days-list">$cardsHtml</div>
          ${if (isLast) "$summaryBlock$secSection$ngaySection$deductedDaysSection" else ""}
          <div class="footer">
            <span>Ngày in: $printDateStr</span>
            <span>${if (totalPages > 1) "Trang $pageNum/$totalPages · " else ""}PEPHAN – Quản lý thu nhập</span>
          </div>
        </section>"""
    }.joinToString("")

    return """<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="utf-8">
  <title>Phiếu hái khoán – $safeWorkerName</title>
  <style>
    * { box-sizing: border-box; -webkit-print-color-adjust: exact; print-color-adjust: exact; }
    body { font-family: Arial, Helvetica, sans-serif; margin: 0; padding: 0; font-size: 12.5px; color: #111827; background: #f3f4f6; }
    .page { width: 100%; max-width: 780px; margin: 0 auto 12px; background: #fff; padding: 16px 18px 14px; page-break-after: always; break-after: page; }
    .page.last-page { page-break-after: auto; break-after: auto; }
    .page-head { border-bottom: 2px solid #111827; padding-bottom: 7px; margin-bottom: 9px; }
    h2 { text-align: center; font-size: 16px; margin: 0 0 2px; letter-spacing: 0.5px; color: #111827; }
    .subtitle { text-align: center; font-size: 11.5px; color: #4b5563; margin: 0 0 7px; }
    .meta-bar { display: flex; flex-wrap: wrap; gap: 3px 16px; justify-content: space-between; font-size: 11.5px; color: #374151; }
    .days-list { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; align-items: stretch; }
    .day-card { border: 1px solid #d1d5db; border-radius: 9px; padding: 7px 10px; background: #ffffff; display: flex; flex-direction: column; page-break-inside: avoid; break-inside: avoid; }
    .day-card-wide { grid-column: 1 / -1; }
    .day-head { display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 3px 8px; padding-bottom: 4px; margin-bottom: 5px; border-bottom: 1px solid #e5e7eb; }
    .day-date { font-size: 12.5px; font-weight: 700; color: #111827; }
    .day-owner { font-size: 11px; color: #374151; }
    .stacks-wrap { display: flex; flex-wrap: wrap; align-items: flex-start; gap: 7px 16px; margin: 2px 0 5px; padding: 0 2px; }
    .num-stack { display: inline-flex; flex-direction: column; min-width: 68px; }
    .num-row { display: flex; align-items: baseline; line-height: 1.32; font-size: 12px; font-variant-numeric: tabular-nums; }
    .num-idx { width: 20px; flex-shrink: 0; font-size: 10.5px; font-weight: 600; color: #6b7280; }
    .num-val { min-width: 36px; text-align: right; font-weight: 600; color: #111827; }
    .num-note { margin-left: 5px; font-size: 10px; font-weight: 700; color: #c2410c; white-space: nowrap; }
    .num-rule { margin-left: 20px; width: 40px; border-top: 1.5px solid #111827; margin-top: 2px; margin-bottom: 2px; }
    .num-sum-row .num-note { color: #9a3412; font-weight: 600; }
    .num-sum { min-width: 36px; text-align: right; font-size: 12.5px; font-weight: 800; color: #0f766e; }
    .cells-empty { font-size: 11px; color: #9ca3af; font-style: italic; margin-bottom: 4px; }
    .day-total { margin-top: auto; display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 3px 8px; padding-top: 4px; border-top: 1px dashed #d1d5db; font-size: 11.5px; }
    .day-total-qty { color: #374151; }
    .day-total-money { font-size: 12.5px; font-weight: 700; color: #065f46; }
    .sec-note { font-size: 10.5px; color: #6d28d9; margin-top: 3px; }
    .summary-box { margin-top: 9px; border: 1.5px solid #065f46; border-radius: 9px; padding: 8px 12px; background: #f0fdf4; page-break-inside: avoid; break-inside: avoid; -webkit-column-break-inside: avoid; }
    .summary-line { display: flex; justify-content: space-between; padding: 2px 0; font-size: 12px; color: #1f2937; }
    .summary-line.deduct { color: #dc2626; font-style: italic; }
    .summary-net { display: flex; justify-content: space-between; margin-top: 5px; padding-top: 5px; border-top: 1.5px solid #065f46; font-size: 14.5px; font-weight: 800; color: #065f46; page-break-inside: avoid; break-inside: avoid; }
    .extra-section { margin-top: 8px; border: 1px solid #e5e7eb; border-radius: 9px; padding: 7px 11px; page-break-inside: avoid; break-inside: avoid; }
    .extra-title { font-size: 12px; font-weight: 700; padding-bottom: 4px; margin-bottom: 4px; border-bottom: 1px solid #e5e7eb; }
    .extra-row { display: flex; justify-content: space-between; gap: 10px; padding: 2px 0; font-size: 11px; color: #374151; }
    .extra-sub { font-size: 10.5px; color: #6b7280; margin-top: 3px; }
    .extra-total { display: flex; justify-content: space-between; padding-top: 4px; margin-top: 3px; border-top: 1px dashed #d1d5db; font-size: 11.5px; font-weight: 700; }
    .footer { margin-top: 10px; padding-top: 6px; border-top: 1px solid #e5e7eb; display: flex; justify-content: space-between; font-size: 10.5px; color: #6b7280; page-break-inside: avoid; break-inside: avoid; }
    @page { size: A4; margin: 8mm; }
    @media print {
      body { background: #fff; font-size: 11.5px; }
      .page { max-width: none; margin: 0; padding: 2px 0; }
      .summary-box { margin-top: 8px; padding: 7px 11px; page-break-inside: avoid; break-inside: avoid; }
      .summary-net { font-size: 13.5px; }
      .footer { margin-top: 8px; }
    }
  </style>
</head>
<body>
  $pagesHtml
</body>
</html>"""
}

// ── Crisp Lucide-equivalent Canvas icons ─────────────────────────────────────

@Composable
internal fun TotalsXIcon(size: Dp, color: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
internal fun TotalsCheckIcon(size: Dp, color: Color, strokeWidth: Float = 3f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply { moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f) }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun TotalsChevronRightIcon(size: Dp, color: Color, modifier: Modifier = Modifier, strokeWidth: Float = 2.2f) {
    Canvas(modifier = modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply { moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f) }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun TotalsChevronDownIcon(size: Dp, color: Color, modifier: Modifier = Modifier, strokeWidth: Float = 2.2f) {
    Canvas(modifier = modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun TotalsCalendarIcon(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(color, Offset(3f, 4f), Size(18f, 18f), CornerRadius(2f, 2f), style = st)
            drawLine(color, Offset(16f, 2f), Offset(16f, 6f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(8f, 2f), Offset(8f, 6f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(3f, 10f), Offset(21f, 10f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
internal fun TotalsPencilIcon(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(21.174f, 6.812f)
                cubicTo(21.703f, 6.283f, 22f, 5.566f, 22f, 4.818f)
                cubicTo(22f, 3.262f, 20.738f, 2f, 19.182f, 2f)
                cubicTo(18.434f, 2f, 17.717f, 2.297f, 17.188f, 2.826f)
                lineTo(3.842f, 16.174f)
                lineTo(2f, 22f)
                lineTo(7.826f, 20.158f)
                close()
            }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(color, Offset(15f, 5f), Offset(19f, 9f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
internal fun TotalsLayersIcon(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val top = Path().apply { moveTo(12f, 2f); lineTo(2f, 7f); lineTo(12f, 12f); lineTo(22f, 7f); close() }
            val mid = Path().apply { moveTo(2f, 12f); lineTo(12f, 17f); lineTo(22f, 12f) }
            val bot = Path().apply { moveTo(2f, 17f); lineTo(12f, 22f); lineTo(22f, 17f) }
            drawPath(top, color, style = st)
            drawPath(mid, color, style = st)
            drawPath(bot, color, style = st)
        }
    }
}

@Composable
internal fun TotalsScanLineIcon(size: Dp, color: Color, strokeWidth: Float = 2.3f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(Path().apply { moveTo(3f, 7f); lineTo(3f, 5f); quadraticTo(3f, 3f, 5f, 3f); lineTo(7f, 3f) }, color, style = st)
            drawPath(Path().apply { moveTo(17f, 3f); lineTo(19f, 3f); quadraticTo(21f, 3f, 21f, 5f); lineTo(21f, 7f) }, color, style = st)
            drawPath(Path().apply { moveTo(21f, 17f); lineTo(21f, 19f); quadraticTo(21f, 21f, 19f, 21f); lineTo(17f, 21f) }, color, style = st)
            drawPath(Path().apply { moveTo(7f, 21f); lineTo(5f, 21f); quadraticTo(3f, 21f, 3f, 19f); lineTo(3f, 17f) }, color, style = st)
            drawLine(color, Offset(7f, 12f), Offset(17f, 12f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
internal fun TotalsQrCodeIcon(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(color, Offset(3f, 3f), Size(5f, 5f), CornerRadius(1f, 1f), style = st)
            drawRoundRect(color, Offset(16f, 3f), Size(5f, 5f), CornerRadius(1f, 1f), style = st)
            drawRoundRect(color, Offset(3f, 16f), Size(5f, 5f), CornerRadius(1f, 1f), style = st)
            drawLine(color, Offset(12f, 3f), Offset(12f, 7f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(12f, 12f), Offset(12f, 12.1f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(3f, 12f), Offset(7f, 12f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(16f, 12f), Offset(21f, 12f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(12f, 17f), Offset(12f, 21f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(16f, 16f), Offset(21f, 16f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(21f, 20f), Offset(16f, 20f), strokeWidth, StrokeCap.Round)
        }
    }
}
