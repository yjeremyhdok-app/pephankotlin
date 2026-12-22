package com.yjorimhdok.pephan.lib

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.OpenableColumns
import com.yjorimhdok.pephan.hooks.DayRecord
import com.yjorimhdok.pephan.hooks.DayStatus
import com.yjorimhdok.pephan.hooks.calcDayIncome
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/backup-selective.ts
 *
 * Dùng org.json + SharedPreferences + SAF Uri/MediaStore Downloads (không thêm dependency mới).
 * Key JSON và định dạng payload v2.1 giữ nguyên 100% để tương thích trực tiếp với bản web.
 */

private const val LS_WORKERS = "pephan_local_workers"
private const val LS_GARDENS = "pephan_local_garden_owners"
private const val LS_RECORDS = "pephan_local_records"
private const val LS_NEXT_ID = "pephan_local_next_id"
private const val CUSTOM_JOBS_KEY = "pephan_custom_hai_khoans"
private const val PIN_KEY = "pephan_delete_pin"

private fun isAdvanceKey(key: String): Boolean =
    key.startsWith("pephan_advances_") || key.startsWith("pephan_day_deduct_")

data class BackupRecentRecord(
    val date: String,
    val gardenName: String,
    val totalKg: Double,
    val jobType: String,
)

data class BackupRecentAdvance(
    val date: String,
    val amount: Double,
    val note: String? = null,
    val gardenName: String,
)

data class BackupWorkerSummary(
    val id: Int,
    val name: String,
    val createdAt: String,
    val recordCount: Int,
    val totalKg: Double,
    val advanceCount: Int,
    val advanceTotal: Double,
    val attendanceDays: Int,
    val gardenOwnerIds: List<Int>,
    val gardenOwnerNames: List<String>,
    val jobTypes: List<String>,
    val recentRecords: List<BackupRecentRecord>,
    val recentAdvances: List<BackupRecentAdvance>,
)

data class BackupCustomJob(
    val key: String,
    val label: String,
    val calcType: String? = null,
)

data class ParsedBackup(
    val fileName: String,
    val exportedAt: String? = null,
    val raw: Map<String, Any?>,
    val workers: List<LocalWorker>,
    val gardenOwners: List<LocalGardenOwner>,
    val records: List<LocalRecord>,
    val customJobs: List<BackupCustomJob>,
    val legacyChamCong: List<JSONObject>,
    val workerSummaries: List<BackupWorkerSummary>,
    val hasDeletePin: Boolean,
    val hasAdvances: Boolean,
)

sealed class ParseBackupResult {
    data class Ok(val data: ParsedBackup) : ParseBackupResult()
    data class Error(val error: String) : ParseBackupResult()
}

data class ExportBackupResult(
    val fileName: String,
    val exportedWorkers: Int,
)

data class AppliedImportSummary(
    val importedWorkers: List<BackupWorkerSummary>,
    val primaryWorkerId: Int?,
    val primaryGardenOwnerId: Int?,
    val totalRecords: Int,
    val totalAdvances: Int,
    val totalAttendanceDays: Int,
    val isFullRestore: Boolean,
    val importedPin: Boolean,
)

private fun nowIsoBackup(): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("UTC")
    return fmt.format(Date())
}

private fun todayDateBackup(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private fun getCurrentUidBackup(prefs: SharedPreferences): String =
    prefs.getString("pephan_current_uid", null)?.takeIf { it.isNotEmpty() } ?: "guest"

private fun parseJsonValue(raw: String): Any? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return raw
    return try {
        when (trimmed.first()) {
            '{' -> JSONObject(trimmed)
            '[' -> JSONArray(trimmed)
            '"' -> JSONArray("[$trimmed]").get(0)
            't', 'f' -> if (trimmed == "true" || trimmed == "false") trimmed == "true" else raw
            else -> {
                if (trimmed == "null") JSONObject.NULL
                else trimmed.toDoubleOrNull()?.let { d ->
                    if (d.isFinite() && d == Math.rint(d) && !trimmed.contains('.') && !trimmed.contains('e', true)) {
                        trimmed.toLongOrNull() ?: d
                    } else d
                } ?: raw
            }
        }
    } catch (_: Throwable) {
        raw
    }
}

private fun jsonValueToRawString(value: Any?): String = when (value) {
    null, JSONObject.NULL -> "null"
    is String -> value
    is JSONObject -> value.toString()
    is JSONArray -> value.toString()
    is Boolean, is Number -> value.toString()
    else -> value.toString()
}

private fun jsonValueToAny(value: Any?): Any? =
    if (value === JSONObject.NULL) null else value

private fun safeParseArray(value: Any?): JSONArray? = when (value) {
    is JSONArray -> value
    is String -> try {
        JSONArray(value)
    } catch (_: Throwable) {
        null
    }
    else -> null
}

private fun safeParseObject(value: Any?): JSONObject? = when (value) {
    is JSONObject -> value
    is String -> try {
        JSONObject(value)
    } catch (_: Throwable) {
        null
    }
    else -> null
}

private fun readAllRawPephanKeys(prefs: SharedPreferences): LinkedHashMap<String, Any?> {
    val raw = LinkedHashMap<String, Any?>()
    for ((key, v) in prefs.all) {
        if (!key.startsWith("pephan_") || v == null) continue
        raw[key] = if (v is String) parseJsonValue(v) else v
    }
    return raw
}

private val DB_KEYS = setOf(LS_WORKERS, LS_GARDENS, LS_RECORDS, LS_NEXT_ID)

private val GLOBAL_CONFIG_PREFIXES = listOf(
    "pephan_custom_hai_khoans",
    "pephan_combine_mode",
    "pephan_sec_job_names",
    "pephan_recent_prices_",
    "pephan_extra_prices_",
    "pephan_custom_salaries",
    "pephan_custom_rates",
    "pephan_custom_ot_hours",
    "pephan_slot_extra_hours",
    "pephan_slot_extra_ot",
    "pephan_hai_mode_",
)

private fun isGlobalConfigKey(key: String): Boolean =
    GLOBAL_CONFIG_PREFIXES.any { p -> key == p || key.startsWith(p) }

private data class KeyOwnerMatch(
    val workerId: Int?,
    val gardenOwnerId: Int?,
    val remap: (newWid: Int, newGid: Int?, currentUid: String) -> String,
)

private val RE_ADVANCES = Regex("^pephan_advances_(\\d+)_(\\d+)$")
private val RE_PRICE = Regex("^pephan_price_([^_]+)_(\\d+)$")
private val RE_LC_ATT = Regex("^pephan_lc_attendance_([^_]+)_w(\\d+)_g(\\d+)$")
private val RE_HAI_NGAY_ATT = Regex("^pephan_hai_ngay_attendance_(.+)_([^_]+)_w(\\d+)_g(\\d+)$")
private val RE_LC_PERIODS = Regex("^pephan_lc_periods_([^_]+)_w(\\d+)_g(\\d+)$")
private val RE_KHOAN_PERIODS = Regex("^pephan_khoan_periods_(.+)_([^_]+)_w(\\d+)_g(\\d+)$")
private val RE_LC_ADMIN_SALARY = Regex("^pephan_lc_admin_salary_([^_]+)_w(\\d+)$")
private val RE_LC_OVERTIME_RATE = Regex("^pephan_lc_overtime_rate_([^_]+)_w(\\d+)$")
private val RE_LEGACY_LC_ATT = Regex("^pephan_lc_attendance_([^_]+)_(\\d+)$")
private val RE_LEGACY_LC_KIND = Regex("^pephan_lc_(salary|ot)_([^_]+)_(\\d+)$")
private val RE_WSLOTS = Regex("^pephan_wslots_([^_]+)_w(\\d+)_(.+)$")
private val RE_DAY_DEDUCT = Regex("^pephan_day_deduct_(.+)_(\\d+)_(\\d+)$")
private val RE_KHOAN_EXTRA = Regex("^pephan_khoan_extra_(.+)_(\\d+)_(\\d+)_(\\d{4}-\\d{2}-\\d{2})$")
private val RE_COUNT = Regex("^(pephan_(?:ho|bao|slkg)_count)_(.+)_(\\d+)_(\\d{4}-\\d{2}-\\d{2})$")
private val RE_SECONDARY = Regex("^pephan_secondary_([^_]+)_(\\d+)_(\\d+)_(.+)_(\\d{4}-\\d{2}-\\d{2})$")

private fun parseWorkerScopedKey(key: String): KeyOwnerMatch? {
    RE_ADVANCES.matchEntire(key)?.let { m ->
        val gid = m.groupValues[1].toIntOrNull() ?: return null
        val wid = m.groupValues[2].toIntOrNull() ?: return null
        return KeyOwnerMatch(wid, gid) { nw, ng, _ -> "pephan_advances_${ng ?: gid}_$nw" }
    }
    RE_PRICE.matchEntire(key)?.let { m ->
        val wid = m.groupValues[2].toIntOrNull() ?: return null
        return KeyOwnerMatch(wid, null) { nw, _, uid -> "pephan_price_${uid}_$nw" }
    }
    RE_LC_ATT.matchEntire(key)?.let { m ->
        val wid = m.groupValues[2].toIntOrNull() ?: return null
        val gid = m.groupValues[3].toIntOrNull() ?: return null
        return KeyOwnerMatch(wid, gid) { nw, ng, uid -> "pephan_lc_attendance_${uid}_w${nw}_g${ng ?: gid}" }
    }
    RE_HAI_NGAY_ATT.matchEntire(key)?.let { m ->
        val jobType = m.groupValues[1]
        val wid = m.groupValues[3].toIntOrNull() ?: return null
        val gid = m.groupValues[4].toIntOrNull() ?: return null
        return KeyOwnerMatch(wid, gid) { nw, ng, uid -> "pephan_hai_ngay_attendance_${jobType}_${uid}_w${nw}_g${ng ?: gid}" }
    }
    RE_LC_PERIODS.matchEntire(key)?.let { m ->
        val wid = m.groupValues[2].toIntOrNull() ?: return null
        val gid = m.groupValues[3].toIntOrNull() ?: return null
        return KeyOwnerMatch(wid, gid) { nw, ng, uid -> "pephan_lc_periods_${uid}_w${nw}_g${ng ?: gid}" }
    }
    RE_KHOAN_PERIODS.matchEntire(key)?.let { m ->
        val jobType = m.groupValues[1]
        val wid = m.groupValues[3].toIntOrNull() ?: return null
        val gid = m.groupValues[4].toIntOrNull() ?: return null
        return KeyOwnerMatch(wid, gid) { nw, ng, uid -> "pephan_khoan_periods_${jobType}_${uid}_w${nw}_g${ng ?: gid}" }
    }
    RE_LC_ADMIN_SALARY.matchEntire(key)?.let { m ->
        val wid = m.groupValues[2].toIntOrNull() ?: return null
        return KeyOwnerMatch(wid, null) { nw, _, uid -> "pephan_lc_admin_salary_${uid}_w$nw" }
    }
    RE_LC_OVERTIME_RATE.matchEntire(key)?.let { m ->
        val wid = m.groupValues[2].toIntOrNull() ?: return null
        return KeyOwnerMatch(wid, null) { nw, _, uid -> "pephan_lc_overtime_rate_${uid}_w$nw" }
    }
    RE_LEGACY_LC_ATT.matchEntire(key)?.let { m ->
        val wid = m.groupValues[2].toIntOrNull() ?: return null
        return KeyOwnerMatch(wid, null) { nw, _, uid -> "pephan_lc_attendance_${uid}_$nw" }
    }
    RE_LEGACY_LC_KIND.matchEntire(key)?.let { m ->
        val kind = m.groupValues[1]
        val wid = m.groupValues[3].toIntOrNull() ?: return null
        return KeyOwnerMatch(wid, null) { nw, _, uid -> "pephan_lc_${kind}_${uid}_$nw" }
    }
    RE_WSLOTS.matchEntire(key)?.let { m ->
        val wid = m.groupValues[2].toIntOrNull() ?: return null
        val date = m.groupValues[3]
        return KeyOwnerMatch(wid, null) { nw, _, uid -> "pephan_wslots_${uid}_w${nw}_$date" }
    }
    if (!key.startsWith("pephan_day_deduct_keys_") && !key.startsWith("pephan_day_deduct_amounts_")) {
        RE_DAY_DEDUCT.matchEntire(key)?.let { m ->
            val jobType = m.groupValues[1]
            val gid = m.groupValues[2].toIntOrNull() ?: return null
            val wid = m.groupValues[3].toIntOrNull() ?: return null
            return KeyOwnerMatch(wid, gid) { nw, ng, _ -> "pephan_day_deduct_${jobType}_${ng ?: gid}_$nw" }
        }
    }
    RE_KHOAN_EXTRA.matchEntire(key)?.let { m ->
        val prefix = m.groupValues[1]
        val wid = m.groupValues[2].toIntOrNull() ?: return null
        val gid = m.groupValues[3].toIntOrNull() ?: return null
        val date = m.groupValues[4]
        return KeyOwnerMatch(wid, gid) { nw, ng, _ -> "pephan_khoan_extra_${prefix}_${nw}_${ng ?: gid}_$date" }
    }
    RE_COUNT.matchEntire(key)?.let { m ->
        val base = m.groupValues[1]
        val jt = m.groupValues[2]
        val wid = m.groupValues[3].toIntOrNull() ?: return null
        val date = m.groupValues[4]
        return KeyOwnerMatch(wid, null) { nw, _, _ -> "${base}_${jt}_${nw}_$date" }
    }
    RE_SECONDARY.matchEntire(key)?.let { m ->
        val wid = m.groupValues[2].toIntOrNull() ?: return null
        val gid = m.groupValues[3].toIntOrNull() ?: return null
        val jt = m.groupValues[4]
        val date = m.groupValues[5]
        return KeyOwnerMatch(wid, gid) { nw, ng, uid -> "pephan_secondary_${uid}_${nw}_${ng ?: gid}_${jt}_$date" }
    }
    return null
}

private fun normalizeBackupName(name: String): String =
    name.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

private fun slugifyFilePart(name: String): String {
    val decomposed = Normalizer.normalize(name, Normalizer.Form.NFD)
    val stripped = decomposed.replace(Regex("[\\u0300-\\u036f]"), "")
    val slug = stripped
        .replace(Regex("[^a-zA-Z0-9]+"), "-")
        .replace(Regex("^-+|-+$"), "")
        .lowercase(Locale.ROOT)
        .take(28)
    return slug.ifEmpty { "nguoi-lam" }
}

private fun recordTotalKgBackup(r: LocalRecord): Double {
    if (r.totalKg.isFinite() && r.totalKg > 0.0) return r.totalKg
    return r.columns.sumOf { col -> col.sumOf { v -> if (v.isFinite()) v else 0.0 } }
}

private fun isInvalidHashName(name: String?): Boolean {
    if (name == null) return true
    val trimmed = name.trim()
    return trimmed.isEmpty() || trimmed.startsWith("#")
}

private fun round1(v: Double): Double = (v * 10.0).roundToLong() / 10.0

private fun doubleListToJsonArray(list: List<Double>): JSONArray =
    JSONArray().apply { list.forEach { put(it) } }

private fun doubleMatrixToJsonArray(matrix: List<List<Double>>): JSONArray =
    JSONArray().apply { matrix.forEach { put(doubleListToJsonArray(it)) } }

private fun intListToJsonArray(list: List<Int>): JSONArray =
    JSONArray().apply { list.forEach { put(it) } }

private fun parseDoubleMatrixJson(arr: JSONArray?): List<List<Double>> {
    if (arr == null) return emptyList()
    val out = ArrayList<List<Double>>(arr.length())
    for (i in 0 until arr.length()) {
        val inner = arr.optJSONArray(i) ?: continue
        val col = ArrayList<Double>(inner.length())
        for (j in 0 until inner.length()) {
            val d = inner.optDouble(j, 0.0)
            col.add(if (d.isFinite()) d else 0.0)
        }
        out.add(col)
    }
    return out
}

private fun parseDoubleListJson(arr: JSONArray?): List<Double>? {
    if (arr == null) return null
    val out = ArrayList<Double>(arr.length())
    for (i in 0 until arr.length()) {
        val d = arr.optDouble(i, 0.0)
        out.add(if (d.isFinite()) d else 0.0)
    }
    return out
}

private fun parseIntListJson(arr: JSONArray?): List<Int>? {
    if (arr == null) return null
    val out = ArrayList<Int>(arr.length())
    for (i in 0 until arr.length()) {
        out.add(arr.optInt(i))
    }
    return out
}

private fun workerToJsonObj(w: LocalWorker): JSONObject =
    JSONObject().apply {
        put("id", w.id)
        put("name", w.name)
        put("createdAt", w.createdAt)
    }

private fun gardenToJsonObj(g: LocalGardenOwner): JSONObject =
    JSONObject().apply {
        put("id", g.id)
        put("name", g.name)
        put("createdAt", g.createdAt)
    }

private fun recordToJsonObj(r: LocalRecord): JSONObject =
    JSONObject().apply {
        put("id", r.id)
        put("workerId", r.workerId)
        put("gardenOwnerId", r.gardenOwnerId)
        put("date", r.date)
        put("columns", doubleMatrixToJsonArray(r.columns))
        if (r.colBags != null) put("colBags", doubleListToJsonArray(r.colBags))
        if (r.colCellBags != null) put("colCellBags", doubleMatrixToJsonArray(r.colCellBags))
        put("totalKg", r.totalKg)
        if (r.totalBags != null) put("totalBags", r.totalBags)
        if (r.jobType != null) put("jobType", r.jobType) else put("jobType", JSONObject.NULL)
        if (r.calcType != null) put("calcType", r.calcType) else put("calcType", JSONObject.NULL)
        if (r.pricePerKg != null) put("pricePerKg", r.pricePerKg)
        if (r.coopWorkerIds != null) put("coopWorkerIds", intListToJsonArray(r.coopWorkerIds))
        put("createdAt", r.createdAt)
        put("updatedAt", r.updatedAt)
    }

private fun workersToJsonArray(list: List<LocalWorker>): JSONArray =
    JSONArray().apply { list.forEach { put(workerToJsonObj(it)) } }

private fun gardensToJsonArray(list: List<LocalGardenOwner>): JSONArray =
    JSONArray().apply { list.forEach { put(gardenToJsonObj(it)) } }

private fun recordsToJsonArray(list: List<LocalRecord>): JSONArray =
    JSONArray().apply { list.forEach { put(recordToJsonObj(it)) } }

private fun parseWorkersArray(arr: JSONArray?): List<LocalWorker> {
    if (arr == null) return emptyList()
    val out = ArrayList<LocalWorker>(arr.length())
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        if (!obj.has("id") || obj.isNull("id")) continue
        out.add(
            LocalWorker(
                id = obj.optInt("id"),
                name = obj.optString("name", ""),
                createdAt = obj.optString("createdAt", ""),
            ),
        )
    }
    return out
}

private fun parseGardensArray(arr: JSONArray?): List<LocalGardenOwner> {
    if (arr == null) return emptyList()
    val out = ArrayList<LocalGardenOwner>(arr.length())
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        if (!obj.has("id") || obj.isNull("id")) continue
        out.add(
            LocalGardenOwner(
                id = obj.optInt("id"),
                name = obj.optString("name", ""),
                createdAt = obj.optString("createdAt", ""),
            ),
        )
    }
    return out
}

private fun parseRecordsArray(arr: JSONArray?): List<LocalRecord> {
    if (arr == null) return emptyList()
    val out = ArrayList<LocalRecord>(arr.length())
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val price = if (obj.has("pricePerKg") && !obj.isNull("pricePerKg")) {
            val d = obj.optDouble("pricePerKg", Double.NaN)
            if (d.isFinite()) d else null
        } else null
        val totalBags = if (obj.has("totalBags") && !obj.isNull("totalBags")) {
            val d = obj.optDouble("totalBags", Double.NaN)
            if (d.isFinite()) d else null
        } else null
        out.add(
            LocalRecord(
                id = obj.optInt("id"),
                workerId = obj.optInt("workerId"),
                gardenOwnerId = obj.optInt("gardenOwnerId"),
                date = obj.optString("date", ""),
                columns = parseDoubleMatrixJson(obj.optJSONArray("columns")),
                colBags = if (obj.has("colBags") && !obj.isNull("colBags")) parseDoubleListJson(obj.optJSONArray("colBags")) else null,
                colCellBags = if (obj.has("colCellBags") && !obj.isNull("colCellBags")) parseDoubleMatrixJson(obj.optJSONArray("colCellBags")) else null,
                totalKg = obj.optDouble("totalKg", 0.0).let { if (it.isFinite()) it else 0.0 },
                totalBags = totalBags,
                jobType = if (obj.has("jobType") && !obj.isNull("jobType")) obj.optString("jobType") else null,
                calcType = if (obj.has("calcType") && !obj.isNull("calcType")) obj.optString("calcType") else null,
                pricePerKg = price,
                coopWorkerIds = if (obj.has("coopWorkerIds") && !obj.isNull("coopWorkerIds")) parseIntListJson(obj.optJSONArray("coopWorkerIds")) else null,
                createdAt = obj.optString("createdAt", ""),
                updatedAt = obj.optString("updatedAt", ""),
            ),
        )
    }
    return out
}

private fun parseCustomJobsArray(arr: JSONArray?): List<BackupCustomJob> {
    if (arr == null) return emptyList()
    val out = ArrayList<BackupCustomJob>(arr.length())
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val key = obj.optString("key", "")
        if (key.isEmpty()) continue
        val calcType = if (obj.has("calcType") && !obj.isNull("calcType")) obj.optString("calcType") else null
        out.add(BackupCustomJob(key = key, label = obj.optString("label", ""), calcType = calcType))
    }
    return out
}

private fun customJobsToJsonArray(list: List<BackupCustomJob>): JSONArray =
    JSONArray().apply {
        for (job in list) {
            put(
                JSONObject().apply {
                    put("key", job.key)
                    put("label", job.label)
                    if (job.calcType != null) put("calcType", job.calcType)
                },
            )
        }
    }

fun buildWorkerSummaries(
    workers: List<LocalWorker>,
    gardenOwners: List<LocalGardenOwner>,
    records: List<LocalRecord>,
    raw: Map<String, Any?>,
    legacyChamCong: List<JSONObject> = emptyList(),
): List<BackupWorkerSummary> {
    val gardenMap = LinkedHashMap<Int, String>()
    for (g in gardenOwners) {
        if (!isInvalidHashName(g.name)) {
            gardenMap[g.id] = g.name.trim()
        }
    }

    val workerMap = LinkedHashMap<Int, LocalWorker>()
    for (w in workers) {
        if (!isInvalidHashName(w.name)) {
            workerMap[w.id] = w.copy(name = w.name.trim())
        }
    }

    val summaries = ArrayList<BackupWorkerSummary>(workerMap.size)
    for (w in workerMap.values) {
        val wRecords = records
            .filter { it.workerId == w.id }
            .sortedByDescending { it.date }
        val gIds = LinkedHashSet<Int>()
        val jobSet = LinkedHashSet<String>()
        var totalKg = 0.0
        for (r in wRecords) {
            totalKg += recordTotalKgBackup(r)
            if (r.gardenOwnerId > 0) gIds.add(r.gardenOwnerId)
            jobSet.add(r.jobType?.takeIf { it.isNotEmpty() } ?: "hai_ca_phe")
        }

        var advanceCount = 0
        var advanceTotal = 0.0
        val advEntries = ArrayList<BackupRecentAdvance>()
        var attendanceDays = 0

        for ((key, value) in raw) {
            val match = parseWorkerScopedKey(key) ?: continue
            if (match.workerId != w.id) continue
            if (match.gardenOwnerId != null && match.gardenOwnerId > 0) {
                gIds.add(match.gardenOwnerId)
            }
            if (key.startsWith("pephan_advances_")) {
                val list = safeParseArray(value) ?: continue
                for (i in 0 until list.length()) {
                    val item = list.optJSONObject(i) ?: continue
                    val amount = item.optDouble("amount", 0.0).let { if (it.isFinite()) it else 0.0 }
                    advanceCount++
                    advanceTotal += amount
                    val note = if (item.has("note") && !item.isNull("note")) {
                        item.optString("note", "").takeIf { it.isNotEmpty() }
                    } else null
                    advEntries.add(
                        BackupRecentAdvance(
                            date = item.optString("date", ""),
                            amount = amount,
                            note = note,
                            gardenName = match.gardenOwnerId?.let { gardenMap[it] } ?: "",
                        ),
                    )
                }
            } else if (key.startsWith("pephan_lc_attendance_") || key.startsWith("pephan_hai_ngay_attendance_")) {
                val att = safeParseObject(value) ?: continue
                var worked = 0
                val keys = att.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val rec = att.optJSONObject(k)
                    if (rec != null && rec.optString("status") == "worked") worked++
                }
                attendanceDays += worked
                if (worked > 0) {
                    jobSet.add(if (key.startsWith("pephan_lc_attendance_")) "lam_cong" else "hai_ca_phe")
                }
            }
        }

        if (attendanceDays == 0 && legacyChamCong.isNotEmpty()) {
            val normW = normalizeBackupName(w.name)
            val matchedDays = legacyChamCong.count { row ->
                row.optString("trang_thai") == "da_lam" &&
                    normalizeBackupName(row.optString("cong_nhan", "")) == normW
            }
            attendanceDays += matchedDays
            if (matchedDays > 0) jobSet.add("lam_cong")
        }

        advEntries.sortByDescending { it.date }

        summaries.add(
            BackupWorkerSummary(
                id = w.id,
                name = w.name,
                createdAt = w.createdAt.ifEmpty { nowIsoBackup() },
                recordCount = wRecords.size,
                totalKg = round1(totalKg),
                advanceCount = advanceCount,
                advanceTotal = advanceTotal,
                attendanceDays = attendanceDays,
                gardenOwnerIds = gIds.toList(),
                gardenOwnerNames = gIds.mapNotNull { gardenMap[it] },
                jobTypes = jobSet.toList(),
                recentRecords = wRecords.take(6).map { r ->
                    BackupRecentRecord(
                        date = r.date,
                        gardenName = gardenMap[r.gardenOwnerId] ?: "#${r.gardenOwnerId}",
                        totalKg = round1(recordTotalKgBackup(r)),
                        jobType = r.jobType?.takeIf { it.isNotEmpty() } ?: "hai_ca_phe",
                    )
                },
                recentAdvances = advEntries.take(6),
            ),
        )
    }
    return summaries
}

fun getCurrentWorkerSummaries(
    prefs: SharedPreferences,
    workers: List<LocalWorker>,
    gardenOwners: List<LocalGardenOwner>,
    records: List<LocalRecord>,
): List<BackupWorkerSummary> {
    val raw = readAllRawPephanKeys(prefs)
    return buildWorkerSummaries(workers, gardenOwners, records, raw)
}

fun exportSelectedBackup(
    context: Context,
    prefs: SharedPreferences,
    allWorkers: List<LocalWorker>,
    allGardens: List<LocalGardenOwner>,
    allRecords: List<LocalRecord>,
    selectedWorkerIds: List<Int>,
    selectAll: Boolean,
    attendance: Map<String, DayRecord>,
    adminSalary: Int,
    overtimeRate: Int,
): ExportBackupResult {
    val uid = getCurrentUidBackup(prefs)
    if (selectAll) {
        val attJson = JSONObject().apply {
            for ((date, rec) in attendance) {
                put(
                    date,
                    JSONObject().apply {
                        put("status", rec.status.raw)
                        put("overtimeHours", rec.overtimeHours)
                        put("workerCount", rec.workerCount ?: 1)
                        if (rec.customHours != null) put("customHours", rec.customHours)
                        if (rec.workerName != null) put("workerName", rec.workerName)
                        if (rec.gardenOwnerName != null) put("gardenOwnerName", rec.gardenOwnerName)
                        if (rec.adminSalarySnapshot != null) put("adminSalarySnapshot", rec.adminSalarySnapshot)
                        if (rec.overtimeRateSnapshot != null) put("overtimeRateSnapshot", rec.overtimeRateSnapshot)
                    },
                )
            }
        }
        prefs.edit().putString("pephan_lc_attendance_$uid", attJson.toString()).apply()
    }

    val allRaw = readAllRawPephanKeys(prefs)
    val cleanAllWorkers = allWorkers.filter { !isInvalidHashName(it.name) }
    val cleanAllGardens = allGardens.filter { !isInvalidHashName(it.name) }
    val validWorkerIds = cleanAllWorkers.map { it.id }.toSet()
    val cleanAllRecords = allRecords.filter { it.workerId in validWorkerIds }
    val selectedSet = if (selectAll) {
        cleanAllWorkers.map { it.id }.toSet()
    } else {
        selectedWorkerIds.filter { it in validWorkerIds }.toSet()
    }

    val summaries = buildWorkerSummaries(cleanAllWorkers, cleanAllGardens, cleanAllRecords, allRaw)
    val exportedWorkers = if (selectAll) cleanAllWorkers else cleanAllWorkers.filter { it.id in selectedSet }
    val exportedRecords = if (selectAll) cleanAllRecords else cleanAllRecords.filter { it.workerId in selectedSet }

    val referencedGardenIds = LinkedHashSet<Int>()
    if (selectAll) {
        cleanAllGardens.forEach { referencedGardenIds.add(it.id) }
    } else {
        for (s in summaries) {
            if (s.id in selectedSet) {
                referencedGardenIds.addAll(s.gardenOwnerIds)
            }
        }
        exportedRecords.forEach { referencedGardenIds.add(it.gardenOwnerId) }
    }
    val exportedGardens = if (selectAll) cleanAllGardens else cleanAllGardens.filter { it.id in referencedGardenIds }
    val selectedNamesNorm = exportedWorkers.map { normalizeBackupName(it.name) }.toSet()

    val workerById = exportedWorkers.associateBy { it.id }
    val gardenById = exportedGardens.associateBy { it.id }

    val haiRecordsArr = JSONArray()
    exportedRecords
        .sortedBy { it.date }
        .forEach { r ->
            haiRecordsArr.put(
                JSONObject().apply {
                    put("ngay", r.date)
                    put("cong_nhan", workerById[r.workerId]?.name ?: "#${r.workerId}")
                    put("chu_vuon", gardenById[r.gardenOwnerId]?.name ?: "#${r.gardenOwnerId}")
                    put("loai_viec", r.jobType ?: "hai_ca_phe")
                    put("so_kg", recordTotalKgBackup(r))
                },
            )
        }

    val chamCongArr = JSONArray()
    var tongThuNhapLamCong = 0L
    var tongNgayLam = 0
    var tongNgayVang = 0
    attendance.entries
        .sortedBy { it.key }
        .filter { (_, rec) ->
            selectAll || normalizeBackupName(rec.workerName ?: "") in selectedNamesNorm
        }
        .forEach { (date, rec) ->
            val income = calcDayIncome(
                adminSalary = adminSalary.toDouble(),
                overtimeRate = overtimeRate.toDouble(),
                overtimeHours = rec.overtimeHours,
                customHours = rec.customHours,
            )
            val count = rec.workerCount ?: 1
            val actualIncome = (income * count).roundToLong()
            val isWorked = rec.status == DayStatus.Worked
            if (isWorked) {
                tongNgayLam++
                tongThuNhapLamCong += actualIncome
            } else {
                tongNgayVang++
            }
            chamCongArr.put(
                JSONObject().apply {
                    put("ngay", date)
                    put("trang_thai", if (isWorked) "da_lam" else "vang")
                    put("cong_nhan", rec.workerName ?: "")
                    put("chu_vuon", rec.gardenOwnerName ?: "")
                    put("so_nguoi", count)
                    put("gio_tang_ca", rec.overtimeHours)
                    if (rec.customHours != null) put("gio_tuy_chinh", rec.customHours) else put("gio_tuy_chinh", JSONObject.NULL)
                    put("thu_nhap_moi_ca", income)
                    put("thu_nhap_thuc", actualIncome)
                },
            )
        }

    val filteredRaw = JSONObject()
    if (selectAll) {
        for ((k, v) in allRaw) {
            filteredRaw.put(k, v ?: JSONObject.NULL)
        }
    } else {
        for ((key, value) in allRaw) {
            if (key in DB_KEYS) continue
            if (isGlobalConfigKey(key)) {
                filteredRaw.put(key, value ?: JSONObject.NULL)
                continue
            }
            val parsedKey = parseWorkerScopedKey(key)
            if (parsedKey?.workerId != null && parsedKey.workerId in selectedSet) {
                filteredRaw.put(key, value ?: JSONObject.NULL)
            }
        }
        filteredRaw.put(LS_WORKERS, workersToJsonArray(exportedWorkers))
        filteredRaw.put(LS_GARDENS, gardensToJsonArray(exportedGardens))
        filteredRaw.put(LS_RECORDS, recordsToJsonArray(exportedRecords))
        filteredRaw.put(
            LS_NEXT_ID,
            JSONObject().apply {
                put("workers", exportedWorkers.maxOfOrNull { it.id } ?: 0)
                put("gardens", exportedGardens.maxOfOrNull { it.id } ?: 0)
                put("records", exportedRecords.maxOfOrNull { it.id } ?: 0)
            },
        )
    }

    val payload = JSONObject().apply {
        put("appName", "PEPHAN")
        put("version", "2.1")
        put("exportScope", if (selectAll) "all" else "selected")
        put("exportedAt", nowIsoBackup())
        put(
            "cong_nhan",
            JSONArray().apply {
                exportedWorkers.forEach { w ->
                    put(JSONObject().put("id", w.id).put("ten", w.name))
                }
            },
        )
        put(
            "chu_vuon",
            JSONArray().apply {
                exportedGardens.forEach { g ->
                    put(JSONObject().put("id", g.id).put("ten", g.name))
                }
            },
        )
        put("ghi_chep_hai", haiRecordsArr)
        put("cham_cong", chamCongArr)
        put(
            "tong_ket_lam_cong",
            JSONObject().apply {
                put("luong_hanh_chinh", adminSalary)
                put("tien_tang_ca_moi_gio", overtimeRate)
                put("tong_ngay_lam", tongNgayLam)
                put("tong_ngay_vang", tongNgayVang)
                put("tong_thu_nhap", tongThuNhapLamCong)
            },
        )
        put(
            "data",
            JSONObject().apply {
                put("workers", workersToJsonArray(exportedWorkers))
                put("gardenOwners", gardensToJsonArray(exportedGardens))
                put("records", recordsToJsonArray(exportedRecords))
                put("customJobs", safeParseArray(allRaw[CUSTOM_JOBS_KEY]) ?: JSONArray())
            },
        )
        put("raw", filteredRaw)
    }

    val datePart = todayDateBackup()
    val fileName = if (!selectAll && exportedWorkers.size == 1) {
        "pephan-${slugifyFilePart(exportedWorkers[0].name)}-$datePart.json"
    } else {
        "pephan-backup-$datePart.json"
    }
    saveTextFileNative(context, fileName, payload.toString(2), "application/json")
    return ExportBackupResult(fileName = fileName, exportedWorkers = exportedWorkers.size)
}

fun parseBackupJson(
    prefs: SharedPreferences,
    fileName: String,
    text: String,
): ParseBackupResult {
    return try {
        val parsed = JSONObject(text)
        val rawObj = parsed.optJSONObject("raw")
        val raw = LinkedHashMap<String, Any?>()
        if (rawObj != null) {
            val keys = rawObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                raw[k] = jsonValueToAny(rawObj.opt(k))
            }
        }
        val v1Data = parsed.optJSONObject("data") ?: parsed

        var workers = run {
            val fromRaw = parseWorkersArray(safeParseArray(raw[LS_WORKERS]))
            if (fromRaw.isNotEmpty()) return@run fromRaw
            val fromV1 = parseWorkersArray(v1Data.optJSONArray("workers"))
            if (fromV1.isNotEmpty()) return@run fromV1
            val fromLegacy = parsed.optJSONArray("cong_nhan")
            if (fromLegacy != null && fromLegacy.length() > 0) {
                val list = ArrayList<LocalWorker>(fromLegacy.length())
                for (i in 0 until fromLegacy.length()) {
                    val w = fromLegacy.optJSONObject(i) ?: continue
                    val id = w.optInt("id", 0).let { if (it > 0) it else i + 1 }
                    val name = w.optString("ten", w.optString("name", "#${i + 1}"))
                    list.add(LocalWorker(id = id, name = name, createdAt = nowIsoBackup()))
                }
                return@run list
            }
            emptyList()
        }

        var gardenOwners = run {
            val fromRaw = parseGardensArray(safeParseArray(raw[LS_GARDENS]))
            if (fromRaw.isNotEmpty()) return@run fromRaw
            val fromV1 = parseGardensArray(v1Data.optJSONArray("gardenOwners"))
            if (fromV1.isNotEmpty()) return@run fromV1
            val fromLegacy = parsed.optJSONArray("chu_vuon")
            if (fromLegacy != null && fromLegacy.length() > 0) {
                val list = ArrayList<LocalGardenOwner>(fromLegacy.length())
                for (i in 0 until fromLegacy.length()) {
                    val g = fromLegacy.optJSONObject(i) ?: continue
                    val id = g.optInt("id", 0).let { if (it > 0) it else i + 1 }
                    val name = g.optString("ten", g.optString("name", "#${i + 1}"))
                    list.add(LocalGardenOwner(id = id, name = name, createdAt = nowIsoBackup()))
                }
                return@run list
            }
            emptyList()
        }

        workers = workers.filter { !isInvalidHashName(it.name) }.map { it.copy(name = it.name.trim()) }
        gardenOwners = gardenOwners.filter { !isInvalidHashName(it.name) }.map { it.copy(name = it.name.trim()) }

        val allowedWorkerIds = workers.map { it.id }.toSet()
        val allowedGardenIds = gardenOwners.map { it.id }.toSet()

        var records = run {
            val fromRaw = parseRecordsArray(safeParseArray(raw[LS_RECORDS]))
            if (fromRaw.isNotEmpty()) fromRaw else parseRecordsArray(v1Data.optJSONArray("records"))
        }
        if (allowedWorkerIds.isNotEmpty()) {
            records = records.filter { it.workerId in allowedWorkerIds }
        }

        raw[LS_WORKERS] = workersToJsonArray(workers)
        raw[LS_GARDENS] = gardensToJsonArray(gardenOwners)
        raw[LS_RECORDS] = recordsToJsonArray(records)

        val keysToRemove = ArrayList<String>()
        for (key in raw.keys) {
            val m = parseWorkerScopedKey(key) ?: continue
            if (m.workerId != null && m.workerId !in allowedWorkerIds) {
                keysToRemove.add(key)
            } else if (m.gardenOwnerId != null && allowedGardenIds.isNotEmpty() && m.gardenOwnerId !in allowedGardenIds) {
                keysToRemove.add(key)
            }
        }
        keysToRemove.forEach { raw.remove(it) }

        val customJobs = run {
            val fromRaw = parseCustomJobsArray(safeParseArray(raw[CUSTOM_JOBS_KEY]))
            if (fromRaw.isNotEmpty()) fromRaw else parseCustomJobsArray(v1Data.optJSONArray("customJobs"))
        }

        val legacyChamCong = ArrayList<JSONObject>()
        val chamCongArr = parsed.optJSONArray("cham_cong")
        if (chamCongArr != null) {
            for (i in 0 until chamCongArr.length()) {
                val row = chamCongArr.optJSONObject(i) ?: continue
                if (!row.optString("cong_nhan", "").trim().startsWith("#")) {
                    legacyChamCong.add(row)
                }
            }
        }

        val hasPerWorkerLcAtt = raw.keys.any { RE_LC_ATT.matches(it) }
        if (!hasPerWorkerLcAtt && legacyChamCong.isNotEmpty()) {
            val uid = getCurrentUidBackup(prefs)
            val attKey = "pephan_lc_attendance_$uid"
            if (!raw.containsKey(attKey)) {
                val rebuilt = JSONObject()
                for (row in legacyChamCong) {
                    val date = row.optString("ngay", "")
                    if (date.isEmpty()) continue
                    rebuilt.put(
                        date,
                        JSONObject().apply {
                            put("status", if (row.optString("trang_thai") == "da_lam") "worked" else "absent")
                            put("overtimeHours", row.optDouble("gio_tang_ca", 0.0).let { if (it.isFinite()) it else 0.0 })
                            put("workerCount", row.optInt("so_nguoi", 1))
                            if (row.has("gio_tuy_chinh") && !row.isNull("gio_tuy_chinh")) {
                                put("customHours", row.optDouble("gio_tuy_chinh", 0.0))
                            }
                            put("workerName", row.optString("cong_nhan", ""))
                            put("gardenOwnerName", row.optString("chu_vuon", ""))
                        },
                    )
                }
                raw[attKey] = rebuilt
            }
        }

        val hasPephanIdentity =
            parsed.optString("appName") == "PEPHAN" ||
                raw.keys.any { it.startsWith("pephan_") } ||
                workers.isNotEmpty() ||
                records.isNotEmpty()
        if (!hasPephanIdentity) {
            return ParseBackupResult.Error("File không phải bản sao lưu hợp lệ của PEPHAN.")
        }

        val workerSummaries = buildWorkerSummaries(workers, gardenOwners, records, raw, legacyChamCong)
        val rawPin = raw[PIN_KEY]
        val hasDeletePin = rawPin != null && rawPin.toString().trim().isNotEmpty()
        val hasAdvances = workerSummaries.any { it.advanceCount > 0 } ||
            raw.entries.any { (k, v) ->
                k.startsWith("pephan_advances_") && (safeParseArray(v)?.length() ?: 0) > 0
            }

        val exportedAt = if (parsed.has("exportedAt") && !parsed.isNull("exportedAt")) {
            parsed.optString("exportedAt", "").takeIf { it.isNotEmpty() }
        } else null

        ParseBackupResult.Ok(
            ParsedBackup(
                fileName = fileName,
                exportedAt = exportedAt,
                raw = raw,
                workers = workers,
                gardenOwners = gardenOwners,
                records = records,
                customJobs = customJobs,
                legacyChamCong = legacyChamCong,
                workerSummaries = workerSummaries,
                hasDeletePin = hasDeletePin,
                hasAdvances = hasAdvances,
            ),
        )
    } catch (_: Throwable) {
        ParseBackupResult.Error("Không thể đọc file — file JSON có thể bị hỏng.")
    }
}

fun parseBackupUri(
    context: Context,
    prefs: SharedPreferences,
    uri: Uri,
): ParseBackupResult {
    return try {
        var displayName = "backup.json"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                }
            }
        }
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: return ParseBackupResult.Error("Không thể đọc file — file JSON có thể bị hỏng.")
        parseBackupJson(prefs = prefs, fileName = displayName, text = text)
    } catch (_: Throwable) {
        ParseBackupResult.Error("Không thể đọc file — file JSON có thể bị hỏng.")
    }
}

fun applySelectiveImport(
    prefs: SharedPreferences,
    parsed: ParsedBackup,
    selectedWorkerIds: List<Int>,
    selectAll: Boolean,
    includePin: Boolean = false,
    includeAdvances: Boolean = false,
): AppliedImportSummary {
    val uid = getCurrentUidBackup(prefs)
    val currentLang = prefs.getString("pephan_language", null)
    val currentLangSel = prefs.getString("pephan_lang_selected", null)
    val existingLocalWorkers = parseWorkersArray(safeParseArray(prefs.getString(LS_WORKERS, null)))
    val isFullRestore = selectAll && (parsed.workerSummaries.isEmpty() || existingLocalWorkers.isEmpty())
    var importedPin = false

    val editor = prefs.edit()

    if (isFullRestore) {
        val currentUidVal = prefs.getString("pephan_current_uid", null)
        for ((key, value) in parsed.raw) {
            if (!key.startsWith("pephan_")) continue
            if (key == "pephan_language" || key == "pephan_lang_selected" || key == "pephan_current_uid") continue
            if (key == PIN_KEY) {
                if (!includePin) continue
                val pinStr = value?.toString()?.trim().orEmpty()
                if (pinStr.isEmpty()) continue
                editor.putString(PIN_KEY, pinStr)
                importedPin = true
                continue
            }
            if (isAdvanceKey(key) && !includeAdvances) continue
            editor.putString(key, jsonValueToRawString(value))
        }
        if (!parsed.raw.containsKey(LS_WORKERS)) editor.putString(LS_WORKERS, workersToJsonArray(parsed.workers).toString())
        if (!parsed.raw.containsKey(LS_GARDENS)) editor.putString(LS_GARDENS, gardensToJsonArray(parsed.gardenOwners).toString())
        if (!parsed.raw.containsKey(LS_RECORDS)) editor.putString(LS_RECORDS, recordsToJsonArray(parsed.records).toString())
        if (parsed.customJobs.isNotEmpty() && !parsed.raw.containsKey(CUSTOM_JOBS_KEY)) {
            editor.putString(CUSTOM_JOBS_KEY, customJobsToJsonArray(parsed.customJobs).toString())
        }
        editor.apply()

        val finalWorkers = parseWorkersArray(safeParseArray(prefs.getString(LS_WORKERS, null)))
            .ifEmpty { parsed.workers }
            .filter { !isInvalidHashName(it.name) }
        val finalGardens = parseGardensArray(safeParseArray(prefs.getString(LS_GARDENS, null)))
            .ifEmpty { parsed.gardenOwners }
            .filter { !isInvalidHashName(it.name) }
        val finalWorkerIds = finalWorkers.map { it.id }.toSet()
        val finalRecords = parseRecordsArray(safeParseArray(prefs.getString(LS_RECORDS, null)))
            .ifEmpty { parsed.records }
            .filter { it.workerId in finalWorkerIds }

        val finalize = prefs.edit()
        finalize.putString(LS_WORKERS, workersToJsonArray(finalWorkers).toString())
        finalize.putString(LS_GARDENS, gardensToJsonArray(finalGardens).toString())
        finalize.putString(LS_RECORDS, recordsToJsonArray(finalRecords).toString())
        finalize.putString(
            LS_NEXT_ID,
            JSONObject().apply {
                put("workers", finalWorkers.maxOfOrNull { it.id } ?: 0)
                put("gardens", finalGardens.maxOfOrNull { it.id } ?: 0)
                put("records", finalRecords.maxOfOrNull { it.id } ?: 0)
            }.toString(),
        )
        if (!currentUidVal.isNullOrEmpty()) finalize.putString("pephan_current_uid", currentUidVal)
        if (!currentLang.isNullOrEmpty()) finalize.putString("pephan_language", currentLang)
        if (!currentLangSel.isNullOrEmpty()) finalize.putString("pephan_lang_selected", currentLangSel)
        finalize.apply()

        val refreshedRaw = readAllRawPephanKeys(prefs)
        val summaries = buildWorkerSummaries(finalWorkers, finalGardens, finalRecords, refreshedRaw, parsed.legacyChamCong)
        val primaryWorkerId = summaries.firstOrNull()?.id
        val primaryGardenOwnerId = summaries.firstOrNull()?.gardenOwnerIds?.firstOrNull() ?: finalGardens.firstOrNull()?.id
        val selEdit = prefs.edit()
        if (primaryWorkerId != null) selEdit.putString("pephan_workerId_$uid", primaryWorkerId.toString())
        if (primaryGardenOwnerId != null) selEdit.putString("pephan_gardenOwnerId_$uid", primaryGardenOwnerId.toString())
        selEdit.apply()

        return AppliedImportSummary(
            importedWorkers = summaries,
            primaryWorkerId = primaryWorkerId,
            primaryGardenOwnerId = primaryGardenOwnerId,
            totalRecords = summaries.sumOf { it.recordCount },
            totalAdvances = summaries.sumOf { it.advanceCount },
            totalAttendanceDays = summaries.sumOf { it.attendanceDays },
            isFullRestore = true,
            importedPin = importedPin,
        )
    }

    // Selective merge import
    val selectedSet = if (selectAll) parsed.workerSummaries.map { it.id }.toSet() else selectedWorkerIds.toSet()
    val existingWorkers = existingLocalWorkers.filter { !isInvalidHashName(it.name) }
    val existingGardens = parseGardensArray(safeParseArray(prefs.getString(LS_GARDENS, null)))
        .filter { !isInvalidHashName(it.name) }
    val existingWorkerIds = existingWorkers.map { it.id }.toSet()
    val existingRecords = parseRecordsArray(safeParseArray(prefs.getString(LS_RECORDS, null)))
        .filter { it.workerId in existingWorkerIds }
    val nextIdObj = safeParseObject(prefs.getString(LS_NEXT_ID, null)) ?: JSONObject()

    var maxWorkerId = max(nextIdObj.optInt("workers", 0), existingWorkers.maxOfOrNull { it.id } ?: 0)
    var maxGardenId = max(nextIdObj.optInt("gardens", 0), existingGardens.maxOfOrNull { it.id } ?: 0)
    var maxRecordId = max(nextIdObj.optInt("records", 0), existingRecords.maxOfOrNull { it.id } ?: 0)

    val workerIdMap = LinkedHashMap<Int, Int>()
    val mergedWorkers = existingWorkers.toMutableList()
    for (summary in parsed.workerSummaries) {
        if (summary.id !in selectedSet) continue
        val srcWorker = parsed.workers.find { it.id == summary.id }
            ?: LocalWorker(id = summary.id, name = summary.name, createdAt = summary.createdAt.ifEmpty { nowIsoBackup() })
        val normSrcName = normalizeBackupName(srcWorker.name)
        val existingByName = mergedWorkers.find { normalizeBackupName(it.name) == normSrcName }
        if (existingByName != null) {
            workerIdMap[srcWorker.id] = existingByName.id
            continue
        }
        val idTaken = mergedWorkers.any { it.id == srcWorker.id }
        val assignedId = if (idTaken) ++maxWorkerId else srcWorker.id
        maxWorkerId = max(maxWorkerId, assignedId)
        mergedWorkers.add(LocalWorker(id = assignedId, name = srcWorker.name, createdAt = srcWorker.createdAt.ifEmpty { nowIsoBackup() }))
        workerIdMap[srcWorker.id] = assignedId
    }

    val neededGardenIds = LinkedHashSet<Int>()
    for (summary in parsed.workerSummaries) {
        if (summary.id in selectedSet) {
            neededGardenIds.addAll(summary.gardenOwnerIds)
        }
    }
    for (r in parsed.records) {
        if (r.workerId in selectedSet) {
            neededGardenIds.add(r.gardenOwnerId)
        }
    }

    val gardenIdMap = LinkedHashMap<Int, Int>()
    val mergedGardens = existingGardens.toMutableList()
    for (gid in neededGardenIds) {
        val srcGarden = parsed.gardenOwners.find { it.id == gid } ?: continue
        val normGName = normalizeBackupName(srcGarden.name)
        val existingByName = mergedGardens.find { normalizeBackupName(it.name) == normGName }
        if (existingByName != null) {
            gardenIdMap[srcGarden.id] = existingByName.id
            continue
        }
        val idTaken = mergedGardens.any { it.id == srcGarden.id }
        val assignedId = if (idTaken) ++maxGardenId else srcGarden.id
        maxGardenId = max(maxGardenId, assignedId)
        mergedGardens.add(LocalGardenOwner(id = assignedId, name = srcGarden.name, createdAt = srcGarden.createdAt.ifEmpty { nowIsoBackup() }))
        gardenIdMap[srcGarden.id] = assignedId
    }

    val mergedRecords = existingRecords.toMutableList()
    for (r in parsed.records) {
        if (r.workerId !in selectedSet) continue
        val newWid = workerIdMap[r.workerId] ?: continue
        val newGid = gardenIdMap[r.gardenOwnerId] ?: r.gardenOwnerId
        val jt = r.jobType?.takeIf { it.isNotEmpty() } ?: "hai_ca_phe"
        val ct = r.calcType
        val dupIdx = mergedRecords.indexOfFirst { er ->
            er.workerId == newWid &&
                er.gardenOwnerId == newGid &&
                er.date == r.date &&
                (er.jobType?.takeIf { it.isNotEmpty() } ?: "hai_ca_phe") == jt &&
                er.calcType == ct
        }
        if (dupIdx >= 0) {
            mergedRecords[dupIdx] = r.copy(
                id = mergedRecords[dupIdx].id,
                workerId = newWid,
                gardenOwnerId = newGid,
                jobType = jt,
                calcType = ct,
                updatedAt = nowIsoBackup(),
            )
        } else {
            val assignedRecId = ++maxRecordId
            mergedRecords.add(
                r.copy(
                    id = assignedRecId,
                    workerId = newWid,
                    gardenOwnerId = newGid,
                    jobType = jt,
                    calcType = ct,
                ),
            )
        }
    }

    editor.putString(LS_WORKERS, workersToJsonArray(mergedWorkers).toString())
    editor.putString(LS_GARDENS, gardensToJsonArray(mergedGardens).toString())
    editor.putString(LS_RECORDS, recordsToJsonArray(mergedRecords).toString())
    nextIdObj.put("workers", maxWorkerId)
    nextIdObj.put("gardens", maxGardenId)
    nextIdObj.put("records", maxRecordId)
    editor.putString(LS_NEXT_ID, nextIdObj.toString())

    if (parsed.customJobs.isNotEmpty()) {
        val existingJobs = parseCustomJobsArray(safeParseArray(prefs.getString(CUSTOM_JOBS_KEY, null)))
        val seenKeys = existingJobs.map { it.key }.toMutableSet()
        val combinedJobs = existingJobs.toMutableList()
        for (job in parsed.customJobs) {
            if (job.key.isNotEmpty() && job.key !in seenKeys) {
                combinedJobs.add(job)
                seenKeys.add(job.key)
            }
        }
        editor.putString(CUSTOM_JOBS_KEY, customJobsToJsonArray(combinedJobs).toString())
    }

    for ((key, value) in parsed.raw) {
        if (key in DB_KEYS) continue
        if (isAdvanceKey(key) && !includeAdvances) continue
        val match = parseWorkerScopedKey(key) ?: continue
        if (match.workerId == null || match.workerId !in selectedSet) continue
        val newWid = workerIdMap[match.workerId] ?: continue
        val newGid = match.gardenOwnerId?.let { gardenIdMap[it] ?: it }
        val targetKey = match.remap(newWid, newGid, uid)
        editor.putString(targetKey, jsonValueToRawString(value))
    }

    if (includePin && parsed.raw.containsKey(PIN_KEY)) {
        val pinStr = parsed.raw[PIN_KEY]?.toString()?.trim().orEmpty()
        if (pinStr.isNotEmpty()) {
            editor.putString(PIN_KEY, pinStr)
            importedPin = true
        }
    }

    if (parsed.legacyChamCong.isNotEmpty()) {
        val selectedNamesNorm = parsed.workerSummaries
            .filter { it.id in selectedSet }
            .map { normalizeBackupName(it.name) }
            .toSet()
        val attKey = "pephan_lc_attendance_$uid"
        val existingAtt = safeParseObject(prefs.getString(attKey, null)) ?: JSONObject()
        var updatedAtt = false
        for (row in parsed.legacyChamCong) {
            val date = row.optString("ngay", "")
            if (date.isEmpty()) continue
            if (normalizeBackupName(row.optString("cong_nhan", "")) in selectedNamesNorm) {
                existingAtt.put(
                    date,
                    JSONObject().apply {
                        put("status", if (row.optString("trang_thai") == "da_lam") "worked" else "absent")
                        put("overtimeHours", row.optDouble("gio_tang_ca", 0.0).let { if (it.isFinite()) it else 0.0 })
                        put("workerCount", row.optInt("so_nguoi", 1))
                        if (row.has("gio_tuy_chinh") && !row.isNull("gio_tuy_chinh")) {
                            put("customHours", row.optDouble("gio_tuy_chinh", 0.0))
                        }
                        put("workerName", row.optString("cong_nhan", ""))
                        put("gardenOwnerName", row.optString("chu_vuon", ""))
                    },
                )
                updatedAtt = true
            }
        }
        if (updatedAtt) {
            editor.putString(attKey, existingAtt.toString())
        }
    }

    editor.apply()

    val refreshedRaw = readAllRawPephanKeys(prefs)
    val importedNewIds = workerIdMap.values.toSet()
    val allFreshSummaries = buildWorkerSummaries(mergedWorkers, mergedGardens, mergedRecords, refreshedRaw, parsed.legacyChamCong)
    val importedWorkers = allFreshSummaries.filter { it.id in importedNewIds }
    val primaryWorkerId = importedWorkers.firstOrNull()?.id
    val primaryGardenOwnerId = importedWorkers.firstOrNull()?.gardenOwnerIds?.firstOrNull()

    val selEdit = prefs.edit()
    if (primaryWorkerId != null) selEdit.putString("pephan_workerId_$uid", primaryWorkerId.toString())
    if (primaryGardenOwnerId != null) selEdit.putString("pephan_gardenOwnerId_$uid", primaryGardenOwnerId.toString())
    selEdit.apply()

    return AppliedImportSummary(
        importedWorkers = importedWorkers,
        primaryWorkerId = primaryWorkerId,
        primaryGardenOwnerId = primaryGardenOwnerId,
        totalRecords = importedWorkers.sumOf { it.recordCount },
        totalAdvances = importedWorkers.sumOf { it.advanceCount },
        totalAttendanceDays = importedWorkers.sumOf { it.attendanceDays },
        isFullRestore = false,
        importedPin = importedPin,
    )
}
