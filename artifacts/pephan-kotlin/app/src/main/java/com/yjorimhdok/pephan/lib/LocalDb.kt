package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/local-db.ts
 *
 * Dùng org.json + SharedPreferences (có sẵn trong Android SDK, không thêm dependency mới).
 * Key JSON giữ nguyên 100% để tương thích trực tiếp dữ liệu backup với bản web.
 */

const val MAX_COL_BAGS = 5.0

data class LocalWorker(
    val id: Int,
    val name: String,
    val createdAt: String,
)

data class LocalGardenOwner(
    val id: Int,
    val name: String,
    val createdAt: String,
)

data class LocalRecord(
    val id: Int,
    val workerId: Int,
    val gardenOwnerId: Int,
    val date: String,
    val columns: List<List<Double>>,
    val colBags: List<Double>? = null,
    val colCellBags: List<List<Double>>? = null,
    val totalKg: Double,
    val totalBags: Double? = null,
    val jobType: String? = null,
    val calcType: String? = null,
    val pricePerKg: Double? = null,
    val coopWorkerIds: List<Int>? = null,
    val fromScan: Boolean = false,
    val createdAt: String,
    val updatedAt: String,
)

data class LocalRecordWithRelations(
    val record: LocalRecord,
    val worker: LocalWorker?,
    val gardenOwner: LocalGardenOwner?,
)

data class RecordInput(
    val workerId: Int,
    val gardenOwnerId: Int,
    val date: String,
    val columns: List<List<Double>>,
    val colBags: List<Double>? = null,
    val hasColBags: Boolean = false,
    val colCellBags: List<List<Double>>? = null,
    val hasColCellBags: Boolean = false,
    val jobType: String? = null,
    val hasJobType: Boolean = false,
    val calcType: String? = null,
    val hasCalcType: Boolean = false,
    val pricePerKg: Double? = null,
    /** Set `clearCoopWorkerIds = true` to match JS `coopWorkerIds: null` */
    val coopWorkerIds: List<Int>? = null,
    val hasCoopWorkerIds: Boolean = false,
    val clearCoopWorkerIds: Boolean = false,
    val fromScan: Boolean? = null,
)

data class SetDayCoopResult(
    val updated: Boolean,
    val coopWorkerIds: List<Int>?,
)

data class ReplaceAllDataInput(
    val workers: List<LocalWorker>,
    val gardenOwners: List<LocalGardenOwner>,
    val records: List<LocalRecord>,
)

private val NON_KG_CALC_TYPES = setOf("ho", "bao", "san_luong_kg", "sao_hecta")

private fun nowIsoString(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date())
}

private fun normalizeJobType(jt: String?): String =
    if (jt.isNullOrEmpty()) "hai_ca_phe" else jt

private fun computeTotal(columns: List<List<Double>>): Double =
    columns.sumOf { col -> col.sum() }

fun getRecordPrice(
    record: LocalRecord? = null,
    fallbackPrice: Double? = null,
): Double {
    val saved = record?.pricePerKg
    if (saved != null && saved.isFinite() && saved > 0.0) return saved
    if (fallbackPrice != null && fallbackPrice.isFinite() && fallbackPrice > 0.0) return fallbackPrice
    return 0.0
}

fun normalizeCoopWorkerIds(ids: List<Int>?): List<Int>? {
    if (ids == null) return null
    val unique = ids.filter { it > 0 }.toSet().sorted()
    return if (unique.size > 1) unique else null
}

fun getRecordCoopCount(record: LocalRecord?): Int {
    val normalized = normalizeCoopWorkerIds(record?.coopWorkerIds)
    return normalized?.size ?: 1
}

fun getRecordPartnerIds(record: LocalRecord?): List<Int> {
    if (record == null) return emptyList()
    val normalized = normalizeCoopWorkerIds(record.coopWorkerIds)
    return normalized?.filter { it != record.workerId } ?: emptyList()
}

fun normalizeBagValue(v: Any?): Double {
    val n = when (v) {
        is Number -> v.toDouble()
        is String -> v.toDoubleOrNull() ?: Double.NaN
        else -> Double.NaN
    }
    if (!n.isFinite() || n <= 0.0) return 0.0
    return (n * 100.0).roundToLong() / 100.0
}

fun normalizeColBagValue(v: Any?): Double =
    min(MAX_COL_BAGS, normalizeBagValue(v))

fun formatBagCount(v: Double): String {
    val n = normalizeBagValue(v)
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    nf.maximumFractionDigits = 2
    return nf.format(n)
}

fun normalizeColBags(colCount: Int, colBags: List<Double>? = null): List<Double> =
    List(colCount) { i -> normalizeBagValue(colBags?.getOrNull(i)) }

fun normalizeColCellBags(
    columns: List<List<Double>>,
    colCellBags: List<List<Double>>? = null,
): List<List<Double>> =
    columns.mapIndexed { ci, col ->
        col.mapIndexed { ri, _ ->
            val w = normalizeBagValue(colCellBags?.getOrNull(ci)?.getOrNull(ri))
            if (w > 0.0) w else 1.0
        }
    }

fun computeColBagsFromCells(
    columns: List<List<Double>>,
    colCellBags: List<List<Double>>? = null,
): List<Double> =
    columns.mapIndexed { ci, col ->
        var sum = 0.0
        col.forEachIndexed { ri, v ->
            if (v > 0.0) {
                val w = normalizeBagValue(colCellBags?.getOrNull(ci)?.getOrNull(ri))
                sum += if (w > 0.0) w else 1.0
            }
        }
        (sum * 100.0).roundToLong() / 100.0
    }

fun computeTotalBags(colBags: List<Double>?): Double {
    if (colBags == null) return 0.0
    val total = colBags.sumOf { normalizeBagValue(it) }
    return (total * 100.0).roundToLong() / 100.0
}

fun getRecordColBags(record: LocalRecord?): List<Double> {
    if (record == null) return emptyList()
    val stored = record.colBags
    val hasStoredBags = stored != null && stored.any { normalizeBagValue(it) > 0.0 }
    return if (hasStoredBags) {
        normalizeColBags(record.columns.size, stored)
    } else if (record.columns.any { col -> col.any { it > 0.0 } }) {
        computeColBagsFromCells(record.columns, record.colCellBags)
    } else {
        normalizeColBags(record.columns.size, stored)
    }
}

fun getRecordTotalBags(record: LocalRecord?): Double {
    if (record == null) return 0.0
    val storedColTotal = if (record.colBags != null) computeTotalBags(record.colBags) else 0.0
    if (storedColTotal > 0.0) return storedColTotal
    val storedTotal = normalizeBagValue(record.totalBags)
    if (storedTotal > 0.0) return storedTotal
    if (record.columns.any { col -> col.any { it > 0.0 } }) {
        return computeTotalBags(computeColBagsFromCells(record.columns, record.colCellBags))
    }
    return 0.0
}

class LocalDb(private val prefs: SharedPreferences) {

    private fun nextId(entity: String): Int {
        val ids = try {
            JSONObject(prefs.getString(KEYS.dbNextId, "{}") ?: "{}")
        } catch (_: Throwable) {
            JSONObject()
        }
        val id = ids.optInt(entity, 0) + 1
        ids.put(entity, id)
        prefs.edit().putString(KEYS.dbNextId, ids.toString()).apply()
        return id
    }

    private fun loadArray(key: String): JSONArray =
        try {
            JSONArray(prefs.getString(key, "[]") ?: "[]")
        } catch (_: Throwable) {
            JSONArray()
        }

    private fun saveArray(key: String, arr: JSONArray) {
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun parseWorker(obj: JSONObject?): LocalWorker? {
        if (obj == null) return null
        val name = if (obj.isNull("name")) return null else obj.optString("name", "")
        if (name.trim().isEmpty() || name.trim().startsWith("#")) return null
        return LocalWorker(
            id = obj.optInt("id"),
            name = name,
            createdAt = obj.optString("createdAt", ""),
        )
    }

    private fun workerToJson(w: LocalWorker): JSONObject =
        JSONObject()
            .put("id", w.id)
            .put("name", w.name)
            .put("createdAt", w.createdAt)

    private fun parseGardenOwner(obj: JSONObject?): LocalGardenOwner? {
        if (obj == null) return null
        val name = if (obj.isNull("name")) return null else obj.optString("name", "")
        if (name.trim().isEmpty() || name.trim().startsWith("#")) return null
        return LocalGardenOwner(
            id = obj.optInt("id"),
            name = name,
            createdAt = obj.optString("createdAt", ""),
        )
    }

    private fun gardenOwnerToJson(g: LocalGardenOwner): JSONObject =
        JSONObject()
            .put("id", g.id)
            .put("name", g.name)
            .put("createdAt", g.createdAt)

    private fun parseDoubleMatrix(arr: JSONArray?): List<List<Double>> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val col = arr.optJSONArray(i)
            if (col == null) {
                emptyList()
            } else {
                List(col.length()) { j ->
                    val v = col.optDouble(j, 0.0)
                    if (v.isFinite()) v else 0.0
                }
            }
        }
    }

    private fun parseDoubleList(arr: JSONArray?): List<Double>? {
        if (arr == null) return null
        return List(arr.length()) { i ->
            val v = arr.optDouble(i, 0.0)
            if (v.isFinite()) v else 0.0
        }
    }

    private fun parseIntList(arr: JSONArray?): List<Int>? {
        if (arr == null) return null
        return List(arr.length()) { i -> arr.optInt(i, 0) }
    }

    private fun doubleListToJson(list: List<Double>): JSONArray =
        JSONArray().apply { list.forEach { put(it) } }

    private fun doubleMatrixToJson(matrix: List<List<Double>>): JSONArray =
        JSONArray().apply { matrix.forEach { put(doubleListToJson(it)) } }

    private fun intListToJson(list: List<Int>): JSONArray =
        JSONArray().apply { list.forEach { put(it) } }

    private fun parseRecord(obj: JSONObject?): LocalRecord? {
        if (obj == null) return null
        val price = if (obj.has("pricePerKg") && !obj.isNull("pricePerKg")) {
            val d = obj.optDouble("pricePerKg", Double.NaN)
            if (d.isFinite()) d else null
        } else {
            null
        }
        val totalBags = if (obj.has("totalBags") && !obj.isNull("totalBags")) {
            val d = obj.optDouble("totalBags", Double.NaN)
            if (d.isFinite()) d else null
        } else {
            null
        }
        return LocalRecord(
            id = obj.optInt("id"),
            workerId = obj.optInt("workerId"),
            gardenOwnerId = obj.optInt("gardenOwnerId"),
            date = obj.optString("date", ""),
            columns = parseDoubleMatrix(obj.optJSONArray("columns")),
            colBags = if (obj.has("colBags") && !obj.isNull("colBags")) parseDoubleList(obj.optJSONArray("colBags")) else null,
            colCellBags = if (obj.has("colCellBags") && !obj.isNull("colCellBags")) parseDoubleMatrix(obj.optJSONArray("colCellBags")) else null,
            totalKg = obj.optDouble("totalKg", 0.0).let { if (it.isFinite()) it else 0.0 },
            totalBags = totalBags,
            jobType = if (obj.has("jobType") && !obj.isNull("jobType")) obj.optString("jobType") else null,
            calcType = if (obj.has("calcType") && !obj.isNull("calcType")) obj.optString("calcType") else null,
            pricePerKg = price,
            coopWorkerIds = if (obj.has("coopWorkerIds") && !obj.isNull("coopWorkerIds")) parseIntList(obj.optJSONArray("coopWorkerIds")) else null,
            fromScan = obj.optBoolean("fromScan", false),
            createdAt = obj.optString("createdAt", ""),
            updatedAt = obj.optString("updatedAt", ""),
        )
    }

    private fun recordToJson(r: LocalRecord): JSONObject =
        JSONObject().apply {
            put("id", r.id)
            put("workerId", r.workerId)
            put("gardenOwnerId", r.gardenOwnerId)
            put("date", r.date)
            put("columns", doubleMatrixToJson(r.columns))
            if (r.colBags != null) put("colBags", doubleListToJson(r.colBags))
            if (r.colCellBags != null) put("colCellBags", doubleMatrixToJson(r.colCellBags))
            put("totalKg", r.totalKg)
            if (r.totalBags != null) put("totalBags", r.totalBags)
            if (r.jobType != null) put("jobType", r.jobType) else put("jobType", JSONObject.NULL)
            if (r.calcType != null) put("calcType", r.calcType) else put("calcType", JSONObject.NULL)
            if (r.pricePerKg != null) put("pricePerKg", r.pricePerKg)
            if (r.coopWorkerIds != null) put("coopWorkerIds", intListToJson(r.coopWorkerIds))
            if (r.fromScan) put("fromScan", true)
            put("createdAt", r.createdAt)
            put("updatedAt", r.updatedAt)
        }

    private fun saveWorkers(list: List<LocalWorker>) {
        saveArray(KEYS.dbWorkers, JSONArray().apply { list.forEach { put(workerToJson(it)) } })
    }

    private fun saveGardens(list: List<LocalGardenOwner>) {
        saveArray(KEYS.dbGardens, JSONArray().apply { list.forEach { put(gardenOwnerToJson(it)) } })
    }

    private fun saveRecords(list: List<LocalRecord>) {
        saveArray(KEYS.dbRecords, JSONArray().apply { list.forEach { put(recordToJson(it)) } })
    }

    /**
     * Backfills `price` onto any existing kg-based records for `workerId` that do not yet
     * have their own `pricePerKg` snapshot, so changing the global price never retroactively
     * alters previous days' earnings.
     */
    fun snapshotLegacyRecordPrices(
        workerId: Int,
        price: Double,
        excludeRecordId: Int? = null,
    ): Boolean {
        if (!price.isFinite() || price <= 0.0) return false
        val records = getAllRecords()
        var changed = false
        val next = records.map { r ->
            if (r.workerId != workerId) return@map r
            if (excludeRecordId != null && r.id == excludeRecordId) return@map r
            if (r.calcType != null && r.calcType in NON_KG_CALC_TYPES) return@map r
            if (r.pricePerKg != null && r.pricePerKg.isFinite() && r.pricePerKg > 0.0) return@map r
            changed = true
            r.copy(pricePerKg = price)
        }
        if (changed) saveRecords(next)
        return changed
    }

    // ── Workers ──────────────────────────────────────────────────────────────

    fun getWorkers(): List<LocalWorker> {
        val arr = loadArray(KEYS.dbWorkers)
        return buildList {
            for (i in 0 until arr.length()) {
                parseWorker(arr.optJSONObject(i))?.let { add(it) }
            }
        }
    }

    fun createWorker(name: String): LocalWorker {
        val w = LocalWorker(id = nextId("workers"), name = name, createdAt = nowIsoString())
        saveWorkers(getWorkers() + w)
        return w
    }

    fun updateWorker(id: Int, name: String) {
        val list = getWorkers().map { if (it.id == id) it.copy(name = name) else it }
        saveWorkers(list)
    }

    fun deleteWorker(id: Int) {
        saveWorkers(getWorkers().filter { it.id != id })
        // Cascade: xóa records của worker này để tránh orphaned data
        saveRecords(getAllRecords().filter { it.workerId != id })
    }

    // ── Garden Owners ────────────────────────────────────────────────────────

    fun getGardenOwners(): List<LocalGardenOwner> {
        val arr = loadArray(KEYS.dbGardens)
        return buildList {
            for (i in 0 until arr.length()) {
                parseGardenOwner(arr.optJSONObject(i))?.let { add(it) }
            }
        }
    }

    fun createGardenOwner(name: String): LocalGardenOwner {
        val g = LocalGardenOwner(id = nextId("gardens"), name = name, createdAt = nowIsoString())
        saveGardens(getGardenOwners() + g)
        return g
    }

    fun updateGardenOwner(id: Int, name: String) {
        val list = getGardenOwners().map { if (it.id == id) it.copy(name = name) else it }
        saveGardens(list)
    }

    fun deleteGardenOwner(id: Int) {
        saveGardens(getGardenOwners().filter { it.id != id })
        // Cascade: xóa records của vườn này để tránh orphaned data
        saveRecords(getAllRecords().filter { it.gardenOwnerId != id })
    }

    // ── Records ──────────────────────────────────────────────────────────────

    fun getAllRecords(): List<LocalRecord> {
        val arr = loadArray(KEYS.dbRecords)
        return buildList {
            for (i in 0 until arr.length()) {
                parseRecord(arr.optJSONObject(i))?.let { add(it) }
            }
        }
    }

    private fun attachRelations(
        r: LocalRecord,
        workers: List<LocalWorker>,
        gardens: List<LocalGardenOwner>,
    ): LocalRecordWithRelations =
        LocalRecordWithRelations(
            record = r,
            worker = workers.find { it.id == r.workerId },
            gardenOwner = gardens.find { it.id == r.gardenOwnerId },
        )

    fun getRecords(
        workerId: Int? = null,
        gardenOwnerId: Int? = null,
        filterJobType: Boolean = false,
        jobType: String? = null,
        filterCalcType: Boolean = false,
        calcType: String? = null,
    ): List<LocalRecordWithRelations> {
        val workers = getWorkers()
        val gardens = getGardenOwners()
        var records = getAllRecords()
        if (workerId != null) records = records.filter { it.workerId == workerId }
        if (gardenOwnerId != null) records = records.filter { it.gardenOwnerId == gardenOwnerId }
        if (filterJobType) {
            val jt = normalizeJobType(jobType)
            records = records.filter { normalizeJobType(it.jobType) == jt }
        }
        if (filterCalcType) {
            records = records.filter { it.calcType == calcType }
        }
        val sorted = records.sortedByDescending { it.date }
        return sorted.map { attachRelations(it, workers, gardens) }
    }

    fun upsertRecord(input: RecordInput): LocalRecordWithRelations {
        val records = getAllRecords().toMutableList()
        val totalKg = computeTotal(input.columns)
        val jt = normalizeJobType(input.jobType)
        val ct = input.calcType
        val idx = records.indexOfFirst { r ->
            r.workerId == input.workerId &&
                r.gardenOwnerId == input.gardenOwnerId &&
                r.date == input.date &&
                normalizeJobType(r.jobType) == jt &&
                r.calcType == ct
        }
        val validInputPrice = input.pricePerKg?.takeIf { it.isFinite() && it > 0.0 }
        val now = nowIsoString()

        if (idx >= 0) {
            val existing = records[idx]
            val nextColCellBags = if (input.hasColCellBags && input.colCellBags != null) {
                normalizeColCellBags(input.columns, input.colCellBags)
            } else {
                existing.colCellBags
            }
            val nextColBags = when {
                input.hasColCellBags && input.colCellBags != null ->
                    computeColBagsFromCells(input.columns, nextColCellBags)
                input.hasColBags && input.colBags != null ->
                    normalizeColBags(input.columns.size, input.colBags)
                else -> existing.colBags
            }
            val totalBags = computeTotalBags(nextColBags)
            val nextPricePerKg = validInputPrice ?: existing.pricePerKg
            val nextCoop = when {
                input.clearCoopWorkerIds -> null
                input.hasCoopWorkerIds -> normalizeCoopWorkerIds(input.coopWorkerIds)
                else -> existing.coopWorkerIds
            }
            val updated = existing.copy(
                workerId = input.workerId,
                gardenOwnerId = input.gardenOwnerId,
                date = input.date,
                columns = input.columns,
                colBags = nextColBags,
                colCellBags = nextColCellBags,
                jobType = jt,
                calcType = ct,
                pricePerKg = nextPricePerKg,
                coopWorkerIds = nextCoop,
                fromScan = input.fromScan ?: existing.fromScan,
                totalKg = totalKg,
                totalBags = totalBags,
                updatedAt = now,
            )
            records[idx] = updated
            saveRecords(records)
            return attachRelations(updated, getWorkers(), getGardenOwners())
        }

        val nextColCellBags = if (input.hasColCellBags && input.colCellBags != null) {
            normalizeColCellBags(input.columns, input.colCellBags)
        } else {
            null
        }
        val nextColBags = when {
            input.hasColCellBags && input.colCellBags != null ->
                computeColBagsFromCells(input.columns, nextColCellBags)
            input.hasColBags && input.colBags != null ->
                normalizeColBags(input.columns.size, input.colBags)
            else -> null
        }
        val totalBags = computeTotalBags(nextColBags)
        val nextCoop = if (input.clearCoopWorkerIds) null else normalizeCoopWorkerIds(input.coopWorkerIds)
        val r = LocalRecord(
            id = nextId("records"),
            workerId = input.workerId,
            gardenOwnerId = input.gardenOwnerId,
            date = input.date,
            columns = input.columns,
            colBags = nextColBags,
            colCellBags = nextColCellBags,
            totalKg = totalKg,
            totalBags = totalBags,
            jobType = jt,
            calcType = ct,
            pricePerKg = validInputPrice,
            coopWorkerIds = nextCoop,
            fromScan = input.fromScan ?: false,
            createdAt = now,
            updatedAt = now,
        )
        records.add(r)
        saveRecords(records)
        return attachRelations(r, getWorkers(), getGardenOwners())
    }

    fun updateRecord(id: Int, input: RecordInput): LocalRecordWithRelations? {
        val records = getAllRecords().toMutableList()
        val idx = records.indexOfFirst { it.id == id }
        if (idx == -1) return null
        val existing = records[idx]
        val totalKg = computeTotal(input.columns)
        val nextColCellBags = if (input.hasColCellBags && input.colCellBags != null) {
            normalizeColCellBags(input.columns, input.colCellBags)
        } else {
            existing.colCellBags
        }
        val nextColBags = when {
            input.hasColCellBags && input.colCellBags != null ->
                computeColBagsFromCells(input.columns, nextColCellBags)
            input.hasColBags && input.colBags != null ->
                normalizeColBags(input.columns.size, input.colBags)
            else -> existing.colBags
        }
        val totalBags = computeTotalBags(nextColBags)
        val jt = if (input.hasJobType) normalizeJobType(input.jobType) else existing.jobType
        val ct = if (input.hasCalcType) input.calcType else existing.calcType
        val validInputPrice = input.pricePerKg?.takeIf { it.isFinite() && it > 0.0 }
        val nextPricePerKg = validInputPrice ?: existing.pricePerKg
        val nextCoop = when {
            input.clearCoopWorkerIds -> null
            input.hasCoopWorkerIds -> normalizeCoopWorkerIds(input.coopWorkerIds)
            else -> existing.coopWorkerIds
        }
        val updated = existing.copy(
            workerId = input.workerId,
            gardenOwnerId = input.gardenOwnerId,
            date = input.date,
            columns = input.columns,
            colBags = nextColBags,
            colCellBags = nextColCellBags,
            jobType = jt,
            calcType = ct,
            pricePerKg = nextPricePerKg,
            coopWorkerIds = nextCoop,
            fromScan = input.fromScan ?: existing.fromScan,
            totalKg = totalKg,
            totalBags = totalBags,
            updatedAt = nowIsoString(),
        )
        records[idx] = updated
        saveRecords(records)
        return attachRelations(updated, getWorkers(), getGardenOwners())
    }

    /**
     * Mirrors kg/bags/price/coopWorkerIds from an anchor record to all cooperating partners
     * and removes unlinked mirror copies for partners removed from cooperation.
     */
    fun setDayCoopWorkers(
        workerId: Int,
        gardenOwnerId: Int,
        date: String,
        jobType: String? = null,
        calcType: String? = null,
        partnerIds: List<Int>,
        fallbackPricePerKg: Double? = null,
    ): SetDayCoopResult {
        val jt = normalizeJobType(jobType)
        val ct = calcType
        val nextCoop = normalizeCoopWorkerIds(listOf(workerId) + partnerIds)
        val all = getAllRecords()

        fun sameSlot(r: LocalRecord): Boolean =
            r.gardenOwnerId == gardenOwnerId &&
                r.date == date &&
                normalizeJobType(r.jobType) == jt &&
                r.calcType == ct

        val anchor = all.find { it.workerId == workerId && sameSlot(it) }
            ?: return SetDayCoopResult(updated = false, coopWorkerIds = nextCoop)

        val prevCoop = normalizeCoopWorkerIds(anchor.coopWorkerIds) ?: listOf(workerId)
        val now = nowIsoString()
        val nextSet = (nextCoop ?: listOf(workerId)).toSet()
        val removed = prevCoop.filter { it != workerId && it !in nextSet }

        val records = all.filter { r ->
            if (!sameSlot(r)) return@filter true
            if (r.workerId in removed) {
                val rCoop = normalizeCoopWorkerIds(r.coopWorkerIds) ?: emptyList()
                if (workerId in rCoop) return@filter false
            }
            true
        }.toMutableList()

        val sharedPrice = when {
            anchor.pricePerKg != null && anchor.pricePerKg.isFinite() && anchor.pricePerKg > 0.0 ->
                anchor.pricePerKg
            fallbackPricePerKg != null && fallbackPricePerKg.isFinite() && fallbackPricePerKg > 0.0 ->
                fallbackPricePerKg
            else -> null
        }

        val targetIds = nextCoop ?: listOf(workerId)
        for (wid in targetIds) {
            val idx = records.indexOfFirst { it.workerId == wid && sameSlot(it) }
            if (idx >= 0) {
                val existing = records[idx]
                records[idx] = existing.copy(
                    columns = anchor.columns.map { it.toList() },
                    colBags = anchor.colBags?.toList(),
                    colCellBags = anchor.colCellBags?.map { it.toList() },
                    totalKg = anchor.totalKg,
                    totalBags = anchor.totalBags,
                    pricePerKg = sharedPrice ?: existing.pricePerKg,
                    coopWorkerIds = nextCoop,
                    updatedAt = now,
                )
            } else {
                records.add(
                    LocalRecord(
                        id = nextId("records"),
                        workerId = wid,
                        gardenOwnerId = gardenOwnerId,
                        date = date,
                        columns = anchor.columns.map { it.toList() },
                        colBags = anchor.colBags?.toList(),
                        colCellBags = anchor.colCellBags?.map { it.toList() },
                        totalKg = anchor.totalKg,
                        totalBags = anchor.totalBags,
                        jobType = jt,
                        calcType = ct,
                        pricePerKg = sharedPrice,
                        coopWorkerIds = nextCoop,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }
        }

        saveRecords(records)
        return SetDayCoopResult(updated = true, coopWorkerIds = nextCoop)
    }

    fun deleteRecord(id: Int) {
        saveRecords(getAllRecords().filter { it.id != id })
    }

    fun replaceAllData(data: ReplaceAllDataInput) {
        saveWorkers(data.workers)
        saveGardens(data.gardenOwners)
        saveRecords(data.records)
        val ids = JSONObject()
            .put("workers", data.workers.fold(0) { m, x -> max(m, x.id) })
            .put("gardens", data.gardenOwners.fold(0) { m, x -> max(m, x.id) })
            .put("records", data.records.fold(0) { m, x -> max(m, x.id) })
        prefs.edit().putString(KEYS.dbNextId, ids.toString()).apply()
    }
}
