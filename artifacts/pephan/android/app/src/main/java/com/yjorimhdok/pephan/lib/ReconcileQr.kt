package com.yjorimhdok.pephan.lib

import org.json.JSONArray
import org.json.JSONObject
import java.text.Collator
import java.text.Normalizer
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/reconcile-qr.ts
 */
enum class ReconcileQrMode {
    Full,
    Kg,
}

data class ReconcileQrDay(
    val d: String,
    val c: List<List<Double>>? = null,
    val s: List<Double>,
    val t: Double,
)

data class ReconcileQrWorker(
    val n: String,
    val r: List<ReconcileQrDay>,
    val totalKg: Double,
)

data class ReconcileQrPayload(
    val v: Int = 1,
    val j: String,
    val ct: String?,
    val g: String?,
    val m: ReconcileQrMode,
    val w: List<ReconcileQrWorker>,
    val ts: Long,
)

const val QR_PREFIX = "PEPHAN1:"
const val QR_MAX_RECOMMENDED_BYTES = 1800
const val QR_MAX_HARD_BYTES = 2600

fun roundKg(n: Double): Double {
    if (!n.isFinite()) return 0.0
    return (n * 100.0).roundToLong() / 100.0
}

private fun compactDate(isoDate: String): String =
    isoDate.replace("-", "").take(8)

private fun expandDate(raw: String): String =
    if (Regex("^\\d{8}$").matches(raw)) {
        "${raw.substring(0, 4)}-${raw.substring(4, 6)}-${raw.substring(6, 8)}"
    } else {
        raw
    }

fun cleanColumns(columns: List<List<Double>>?): List<List<Double>> {
    if (columns == null) return emptyList()
    return columns.map { col ->
        col.map { roundKg(it) }.filter { it.isFinite() && it != 0.0 }
    }
}

fun trimTrailingEmptyColumns(cols: List<List<Double>>): List<List<Double>> {
    val out = cols.toMutableList()
    while (out.isNotEmpty() && out.last().isEmpty()) {
        out.removeAt(out.lastIndex)
    }
    return out
}

fun trimTrailingZeroSums(sums: List<Double>): List<Double> {
    val out = sums.toMutableList()
    while (out.isNotEmpty() && roundKg(out.last()) == 0.0) {
        out.removeAt(out.lastIndex)
    }
    return out
}

fun computeColumnSums(columns: List<List<Double>>): List<Double> =
    columns.map { col -> roundKg(col.sum()) }

fun normalizeNameKey(name: String): String =
    name.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

fun foldDiacritics(name: String): String =
    Normalizer.normalize(normalizeNameKey(name), Normalizer.Form.NFD)
        .replace(Regex("[\\u0300-\\u036f]"), "")
        .replace("đ", "d")
        .replace(Regex("['’‘`˘̆]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()

fun findBestLocalWorkerMatch(remoteName: String, localWorkers: List<LocalWorker>): LocalWorker? {
    if (remoteName.isEmpty() || localWorkers.isEmpty()) return null
    val exactKey = normalizeNameKey(remoteName)
    localWorkers.find { normalizeNameKey(it.name) == exactKey }?.let { return it }
    val foldedKey = foldDiacritics(remoteName)
    if (foldedKey.isEmpty()) return null
    return localWorkers.find { foldDiacritics(it.name) == foldedKey }
}

fun findBestLocalOwnerMatch(remoteOwnerName: String?, localOwners: List<LocalGardenOwner>): LocalGardenOwner? {
    if (remoteOwnerName.isNullOrEmpty() || localOwners.isEmpty()) return null
    val exactKey = normalizeNameKey(remoteOwnerName)
    localOwners.find { normalizeNameKey(it.name) == exactKey }?.let { return it }
    val foldedKey = foldDiacritics(remoteOwnerName)
    if (foldedKey.isEmpty()) return null
    return localOwners.find { foldDiacritics(it.name) == foldedKey }
}

private fun aggregateWorkerDays(workerRecords: List<LocalRecord>, mode: ReconcileQrMode): List<ReconcileQrDay> {
    val byDate = workerRecords.groupBy { it.date }
    val sortedDates = byDate.keys.sorted()
    val days = mutableListOf<ReconcileQrDay>()

    for (date in sortedDates) {
        val list = byDate[date] ?: continue
        var mergedCols = mutableListOf<MutableList<Double>>()
        var totalKg = 0.0

        if (list.size == 1) {
            mergedCols = trimTrailingEmptyColumns(cleanColumns(list[0].columns))
                .map { it.toMutableList() }
                .toMutableList()
            val computedSum = roundKg(mergedCols.sumOf { it.sum() })
            totalKg = roundKg(if (list[0].totalKg != 0.0) list[0].totalKg else computedSum)
        } else {
            for (rec in list) {
                val cols = cleanColumns(rec.columns)
                cols.forEachIndexed { ci, col ->
                    while (mergedCols.size <= ci) mergedCols.add(mutableListOf())
                    mergedCols[ci].addAll(col)
                }
                if (rec.totalKg.isFinite()) totalKg = roundKg(totalKg + rec.totalKg)
            }
            mergedCols = trimTrailingEmptyColumns(mergedCols).map { it.toMutableList() }.toMutableList()
        }

        val colSums = trimTrailingZeroSums(computeColumnSums(mergedCols))
        if (totalKg == 0.0 && colSums.isNotEmpty()) {
            totalKg = roundKg(colSums.sum())
        }

        days.add(
            if (mode == ReconcileQrMode.Full) {
                ReconcileQrDay(d = date, c = mergedCols, s = colSums, t = totalKg)
            } else {
                ReconcileQrDay(d = date, s = colSums, t = totalKg)
            },
        )
    }

    return days
}

fun buildReconcileQrPayload(
    records: List<LocalRecord>,
    workers: List<LocalWorker>,
    gardenOwners: List<LocalGardenOwner>,
    jobType: String,
    calcType: String? = null,
    ownerId: Int?,
    workerId: Int?,
    mode: ReconcileQrMode,
): ReconcileQrPayload {
    val isCustom = jobType != "hai_ca_phe" && jobType != "hai_tieu" && jobType != "lam_cong"
    val filtered = records.filter { r ->
        val rJob = if (r.jobType.isNullOrEmpty()) "hai_ca_phe" else r.jobType
        if (rJob != jobType) return@filter false
        if (isCustom && r.calcType != calcType) return@filter false
        if (ownerId != null && r.gardenOwnerId != ownerId) return@filter false
        if (workerId != null && r.workerId != workerId) return@filter false
        true
    }

    val workerMap = workers.associateBy { it.id }
    val byWorker = filtered.groupBy { it.workerId }
    val encodedWorkers = mutableListOf<ReconcileQrWorker>()

    for ((wId, wRecs) in byWorker) {
        val wName = workerMap[wId]?.name?.trim()?.takeIf { it.isNotEmpty() } ?: "#$wId"
        val days = aggregateWorkerDays(wRecs, mode)
        if (days.isEmpty()) continue
        val totalKg = roundKg(days.sumOf { it.t })
        encodedWorkers.add(ReconcileQrWorker(n = wName, r = days, totalKg = totalKg))
    }

    val viCollator = Collator.getInstance(Locale("vi", "VN"))
    encodedWorkers.sortWith { a, b -> viCollator.compare(a.n, b.n) }

    val ownerName = ownerId?.let { id -> gardenOwners.find { it.id == id }?.name?.trim() }

    return ReconcileQrPayload(
        v = 1,
        j = jobType,
        ct = if (isCustom) calcType else null,
        g = ownerName,
        m = mode,
        w = encodedWorkers,
        ts = System.currentTimeMillis(),
    )
}

fun encodeReconcilePayload(payload: ReconcileQrPayload): String {
    val wire = JSONObject().apply {
        put("v", 1)
        put("j", payload.j)
        put("m", if (payload.m == ReconcileQrMode.Full) "f" else "k")
        if (payload.ct != null) put("ct", payload.ct)
        if (payload.g != null) put("g", payload.g)
        put("ts", payload.ts)
        put("w", JSONArray().apply {
            payload.w.forEach { w ->
                put(JSONArray().apply {
                    put(w.n)
                    put(JSONArray().apply {
                        w.r.forEach { day ->
                            put(JSONArray().apply {
                                put(compactDate(day.d))
                                if (payload.m == ReconcileQrMode.Full) {
                                    put(JSONArray().apply {
                                        (day.c ?: emptyList()).forEach { col ->
                                            put(JSONArray().apply { col.forEach { put(it) } })
                                        }
                                    })
                                }
                                put(JSONArray().apply { day.s.forEach { put(it) } })
                                put(day.t)
                            })
                        }
                    })
                })
            }
        })
    }
    val compressed = LzString.compressToEncodedURIComponent(wire.toString())
    return "$QR_PREFIX$compressed"
}

fun decodeReconcilePayload(rawInput: String): ReconcileQrPayload? {
    val raw = rawInput.trim()
    if (raw.isEmpty()) return null
    val jsonStr = when {
        raw.startsWith(QR_PREFIX) -> LzString.decompressFromEncodedURIComponent(raw.removePrefix(QR_PREFIX).trim())
        raw.startsWith("{") -> raw
        else -> null
    } ?: return null

    return try {
        val parsed = JSONObject(jsonStr)
        if (parsed.optInt("v", -1) != 1 || !parsed.has("w") || !parsed.has("j")) return null
        val wArr = parsed.optJSONArray("w") ?: return null
        val jobType = parsed.optString("j", "")
        if (jobType.isEmpty()) return null
        val mode = if (parsed.optString("m") == "k") ReconcileQrMode.Kg else ReconcileQrMode.Full
        val decodedWorkers = mutableListOf<ReconcileQrWorker>()

        for (i in 0 until wArr.length()) {
            val entry = wArr.optJSONArray(i) ?: continue
            val name = entry.optString(0, "").trim()
            val daysArr = entry.optJSONArray(1) ?: continue
            if (name.isEmpty()) continue
            val days = mutableListOf<ReconcileQrDay>()

            for (di in 0 until daysArr.length()) {
                val wd = daysArr.optJSONArray(di) ?: continue
                val dateStr = expandDate(wd.optString(0, ""))
                if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateStr)) continue

                if (mode == ReconcileQrMode.Full && wd.length() >= 4) {
                    val colsJson = wd.optJSONArray(1) ?: continue
                    val sumsJson = wd.optJSONArray(2) ?: continue
                    val cols = trimTrailingEmptyColumns(
                        cleanColumns(
                            List(colsJson.length()) { ci ->
                                val col = colsJson.optJSONArray(ci) ?: JSONArray()
                                List(col.length()) { ri -> col.optDouble(ri, 0.0) }
                            },
                        ),
                    )
                    val sums = trimTrailingZeroSums(List(sumsJson.length()) { roundKg(sumsJson.optDouble(it, 0.0)) })
                    val totalKg = roundKg(wd.optDouble(3, 0.0))
                    days.add(ReconcileQrDay(d = dateStr, c = cols, s = sums, t = totalKg))
                } else if (wd.length() >= 3) {
                    val sumsJson = wd.optJSONArray(1) ?: continue
                    val sums = trimTrailingZeroSums(List(sumsJson.length()) { roundKg(sumsJson.optDouble(it, 0.0)) })
                    val totalKg = roundKg(wd.optDouble(2, 0.0))
                    days.add(ReconcileQrDay(d = dateStr, s = sums, t = totalKg))
                }
            }

            days.sortBy { it.d }
            val totalKg = roundKg(days.sumOf { it.t })
            decodedWorkers.add(ReconcileQrWorker(n = name, r = days, totalKg = totalKg))
        }

        val ct = if (parsed.has("ct") && !parsed.isNull("ct")) parsed.optString("ct") else null
        val g = if (parsed.has("g") && !parsed.isNull("g")) parsed.optString("g").trim().takeIf { it.isNotEmpty() } else null

        ReconcileQrPayload(
            v = 1,
            j = jobType,
            ct = ct,
            g = g,
            m = mode,
            w = decodedWorkers,
            ts = if (parsed.has("ts")) parsed.optLong("ts", System.currentTimeMillis()) else System.currentTimeMillis(),
        )
    } catch (_: Throwable) {
        null
    }
}

// ── Comparison Engine ────────────────────────────────────────────────────────

enum class DayCompareStatus {
    Match,
    Mismatch,
    OnlyLocal,
    OnlyRemote,
}

data class ColumnComparison(
    val colIndex: Int,
    val isMismatch: Boolean,
    val localValues: List<Double>,
    val remoteValues: List<Double>,
    val localSum: Double,
    val remoteSum: Double,
    val sumDiff: Double,
    val valuesMismatch: Boolean,
    val sumMismatch: Boolean,
    val cellMismatches: List<Boolean>,
)

data class DayComparison(
    val date: String,
    val status: DayCompareStatus,
    val localTotalKg: Double,
    val remoteTotalKg: Double,
    val totalDiff: Double,
    val columns: List<ColumnComparison>,
)

data class WorkerComparisonResult(
    val isAllMatch: Boolean,
    val mode: ReconcileQrMode,
    val matchedDays: Int,
    val mismatchedDays: Int,
    val onlyLocalDays: Int,
    val onlyRemoteDays: Int,
    val localTotalKg: Double,
    val remoteTotalKg: Double,
    val diffKg: Double,
    val days: List<DayComparison>,
)

private fun compareArrays(a: List<Double>, b: List<Double>): Pair<Boolean, List<Boolean>> {
    val maxLen = max(a.size, b.size)
    val flags = mutableListOf<Boolean>()
    var mismatch = false
    for (i in 0 until maxLen) {
        val va = a.getOrNull(i)
        val vb = b.getOrNull(i)
        val diff = va == null || vb == null || roundKg(va) != roundKg(vb)
        flags.add(diff)
        if (diff) mismatch = true
    }
    return mismatch to flags
}

fun compareWorkerRecords(
    remoteWorker: ReconcileQrWorker,
    remoteMode: ReconcileQrMode,
    localRecords: List<LocalRecord>,
): WorkerComparisonResult {
    val localByDate = aggregateWorkerDays(localRecords, ReconcileQrMode.Full).associateBy { it.d }
    val remoteByDate = remoteWorker.r.associateBy { it.d }
    val allDates = (localByDate.keys + remoteByDate.keys).sorted()

    val days = mutableListOf<DayComparison>()
    var matchedDays = 0
    var mismatchedDays = 0
    var onlyLocalDays = 0
    var onlyRemoteDays = 0
    var localTotalKg = 0.0
    var remoteTotalKg = 0.0

    for (date in allDates) {
        val localDay = localByDate[date]
        val remoteDay = remoteByDate[date]
        val lTotal = localDay?.let { roundKg(it.t) } ?: 0.0
        val rTotal = remoteDay?.let { roundKg(it.t) } ?: 0.0
        localTotalKg = roundKg(localTotalKg + lTotal)
        remoteTotalKg = roundKg(remoteTotalKg + rTotal)

        val lCols = localDay?.c ?: emptyList()
        val rCols = remoteDay?.c ?: emptyList()
        val lSums = localDay?.s ?: emptyList()
        val rSums = remoteDay?.s ?: emptyList()
        val maxCols = max(max(lCols.size, rCols.size), max(lSums.size, rSums.size))

        val columns = mutableListOf<ColumnComparison>()
        var anyColMismatch = false

        for (ci in 0 until maxCols) {
            val lv = lCols.getOrNull(ci) ?: emptyList()
            val rv = rCols.getOrNull(ci) ?: emptyList()
            val ls = roundKg(lSums.getOrNull(ci) ?: lv.sum())
            val rs = roundKg(rSums.getOrNull(ci) ?: rv.sum())
            val sumMismatch = ls != rs
            val sumDiff = roundKg(ls - rs)

            var valuesMismatch = false
            var cellMismatches: List<Boolean> = emptyList()
            if (remoteMode == ReconcileQrMode.Full) {
                val (m, flags) = compareArrays(lv, rv)
                valuesMismatch = m
                cellMismatches = flags
            }
            val colMismatch = sumMismatch || valuesMismatch
            if (colMismatch) anyColMismatch = true

            columns.add(
                ColumnComparison(
                    colIndex = ci,
                    isMismatch = colMismatch,
                    localValues = lv,
                    remoteValues = rv,
                    localSum = ls,
                    remoteSum = rs,
                    sumDiff = sumDiff,
                    valuesMismatch = valuesMismatch,
                    sumMismatch = sumMismatch,
                    cellMismatches = cellMismatches,
                ),
            )
        }

        val totalDiff = roundKg(lTotal - rTotal)
        when {
            localDay != null && remoteDay == null -> {
                onlyLocalDays++
                days.add(DayComparison(date, DayCompareStatus.OnlyLocal, lTotal, 0.0, totalDiff, columns))
            }
            localDay == null && remoteDay != null -> {
                onlyRemoteDays++
                days.add(DayComparison(date, DayCompareStatus.OnlyRemote, 0.0, rTotal, totalDiff, columns))
            }
            anyColMismatch || totalDiff != 0.0 -> {
                mismatchedDays++
                days.add(DayComparison(date, DayCompareStatus.Mismatch, lTotal, rTotal, totalDiff, columns))
            }
            else -> {
                matchedDays++
                days.add(DayComparison(date, DayCompareStatus.Match, lTotal, rTotal, 0.0, columns))
            }
        }
    }

    val diffKg = roundKg(localTotalKg - remoteTotalKg)
    val isAllMatch = allDates.isNotEmpty() &&
        mismatchedDays == 0 &&
        onlyLocalDays == 0 &&
        onlyRemoteDays == 0 &&
        diffKg == 0.0

    return WorkerComparisonResult(
        isAllMatch = isAllMatch,
        mode = remoteMode,
        matchedDays = matchedDays,
        mismatchedDays = mismatchedDays,
        onlyLocalDays = onlyLocalDays,
        onlyRemoteDays = onlyRemoteDays,
        localTotalKg = localTotalKg,
        remoteTotalKg = remoteTotalKg,
        diffKg = diffKg,
        days = days,
    )
}

fun formatSignedKg(diff: Double): String {
    val r = roundKg(diff)
    return if (r > 0.0) "+$r kg" else "$r kg"
}
