package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/sync-qr.ts
 */
const val SYNC_QR_PREFIX = "PEPHAN-SYNC1:"
const val SYNC_QR_MAX_RECOMMENDED_BYTES = 1800
const val SYNC_QR_MAX_HARD_BYTES = 2600

data class SyncQrDay(
    val d: String,
    val c: List<List<Double>>,
    val b: List<Double>? = null,
    val cb: List<List<Double>>? = null,
    val p: Double? = null,
    val t: Double,
)

data class SyncQrPayload(
    val v: Int = 1,
    val j: String,
    val ct: String?,
    val g: String,
    val n: String,
    val r: List<SyncQrDay>,
    val ts: Long,
)

sealed class DecodeSyncResult {
    data class Ok(val payload: SyncQrPayload) : DecodeSyncResult()
    data class Error(val reason: String) : DecodeSyncResult() // empty | invalid | is_reconcile_qr | not_khoan
}

data class SyncImportSummary(
    val workerId: Int,
    val ownerId: Int,
    val workerName: String,
    val ownerName: String,
    val createdWorker: Boolean,
    val createdOwner: Boolean,
    val jobType: String,
    val calcType: String?,
    val addedDays: Int,
    val updatedDays: Int,
    val unchangedDays: Int,
    val conflictDays: List<SyncQrDay>,
    val addedKg: Double,
    val totalDaysInPayload: Int,
)

private fun compactSyncDate(isoDate: String): String =
    isoDate.replace("-", "").take(8)

private fun expandSyncDate(raw: String): String =
    if (Regex("^\\d{8}$").matches(raw)) {
        "${raw.substring(0, 4)}-${raw.substring(4, 6)}-${raw.substring(6, 8)}"
    } else {
        raw
    }

private fun getCustomCalcType(prefs: SharedPreferences, jobType: String): String? {
    return try {
        val raw = prefs.getString(KEYS.customJobs, null) ?: return null
        val arr = JSONArray(raw)
        var found: String? = null
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            if (item.optString("key") == jobType && item.has("calcType") && !item.isNull("calcType")) {
                found = item.optString("calcType")
                break
            }
        }
        found
    } catch (_: Throwable) {
        null
    }
}

fun isHaiKhoanJob(prefs: SharedPreferences, jobType: String?, calcType: String? = null): Boolean {
    val jt = if (jobType.isNullOrEmpty()) "hai_ca_phe" else jobType
    if (jt == "lam_cong") return false
    if (jt == "hai_ca_phe" || jt == "hai_tieu") return true
    val effectiveCt = calcType ?: getCustomCalcType(prefs, jt)
    return effectiveCt.isNullOrEmpty() || effectiveCt == "kg"
}

fun isHaiKhoanRecord(prefs: SharedPreferences, r: LocalRecord): Boolean =
    isHaiKhoanJob(prefs, r.jobType, r.calcType)

fun computeColumnsTotalKg(columns: List<List<Double>>): Double =
    roundKg(columns.sumOf { col -> col.filter { it.isFinite() }.sum() })

fun getKhoanRecordsForPair(
    prefs: SharedPreferences,
    records: List<LocalRecord>,
    workerId: Int?,
    ownerId: Int?,
    jobType: String? = null,
    calcType: String? = null,
): List<LocalRecord> {
    if (workerId == null || ownerId == null) return emptyList()
    val targetJob = if (jobType != null && isHaiKhoanJob(prefs, jobType, calcType)) jobType else null
    val isCustomTarget = targetJob != null && targetJob != "hai_ca_phe" && targetJob != "hai_tieu"
    return records
        .filter { r ->
            if (!isHaiKhoanRecord(prefs, r)) return@filter false
            if (r.workerId != workerId || r.gardenOwnerId != ownerId) return@filter false
            if (targetJob != null) {
                val rJob = if (r.jobType.isNullOrEmpty()) "hai_ca_phe" else r.jobType
                if (rJob != targetJob) return@filter false
                if (isCustomTarget && r.calcType != calcType) return@filter false
            }
            true
        }
        .sortedBy { it.date }
}

fun buildSyncQrPayload(
    prefs: SharedPreferences,
    records: List<LocalRecord>,
    worker: LocalWorker,
    owner: LocalGardenOwner,
    jobType: String,
    calcType: String? = null,
    selectedDate: String?,
    allDates: Boolean,
): SyncQrPayload {
    val safeJob = if (isHaiKhoanJob(prefs, jobType, calcType)) jobType else "hai_ca_phe"
    val isCustom = safeJob != "hai_ca_phe" && safeJob != "hai_tieu"
    val filtered = records
        .filter { r ->
            if (!isHaiKhoanRecord(prefs, r)) return@filter false
            val rJob = if (r.jobType.isNullOrEmpty()) "hai_ca_phe" else r.jobType
            if (rJob != safeJob) return@filter false
            if (isCustom && r.calcType != calcType) return@filter false
            if (r.workerId != worker.id || r.gardenOwnerId != owner.id) return@filter false
            if (!allDates && selectedDate != null) return@filter r.date == selectedDate
            true
        }
        .sortedBy { it.date }

    val byDate = LinkedHashMap<String, SyncQrDay>()
    for (r in filtered) {
        val cleaned = trimTrailingEmptyColumns(cleanColumns(r.columns))
        val totalKg = computeColumnsTotalKg(cleaned)
        if (cleaned.isEmpty() && totalKg <= 0.0) continue
        val existing = byDate[r.date]
        if (existing == null) {
            val b = r.colBags?.takeIf { list -> list.any { it > 0.0 } }
                ?.take(cleaned.size)?.map { roundKg(it) }
            val cb = r.colCellBags?.takeIf { cols -> cols.any { col -> col.any { it != 1.0 && it > 0.0 } } }
                ?.take(cleaned.size)?.map { col -> col.map { v -> roundKg(if (v > 0.0) v else 1.0) } }
            val p = r.pricePerKg?.takeIf { it.isFinite() && it > 0.0 }?.let { roundKg(it) }
            byDate[r.date] = SyncQrDay(d = r.date, c = cleaned, b = b, cb = cb, p = p, t = totalKg)
        } else {
            val mergedPrice = existing.p ?: r.pricePerKg?.takeIf { it.isFinite() && it > 0.0 }?.let { roundKg(it) }
            byDate[r.date] = existing.copy(
                c = existing.c + cleaned,
                t = roundKg(existing.t + totalKg),
                p = mergedPrice,
                b = null,
                cb = null,
            )
        }
    }

    return SyncQrPayload(
        v = 1,
        j = safeJob,
        ct = if (isCustom) calcType else null,
        g = owner.name.trim(),
        n = worker.name.trim(),
        r = byDate.values.sortedBy { it.d },
        ts = System.currentTimeMillis(),
    )
}

fun encodeSyncPayload(payload: SyncQrPayload): String {
    val wire = JSONObject().apply {
        put("v", 1)
        put("j", payload.j)
        if (payload.ct != null) put("ct", payload.ct)
        put("g", payload.g)
        put("n", payload.n)
        put("ts", payload.ts)
        put("r", JSONArray().apply {
            payload.r.forEach { day ->
                put(JSONArray().apply {
                    put(compactSyncDate(day.d))
                    put(JSONArray().apply {
                        day.c.forEach { col -> put(JSONArray().apply { col.forEach { put(it) } }) }
                    })
                    if (!day.b.isNullOrEmpty()) put(JSONArray().apply { day.b.forEach { put(it) } }) else put(0)
                    if (!day.cb.isNullOrEmpty()) {
                        put(JSONArray().apply {
                            day.cb.forEach { col -> put(JSONArray().apply { col.forEach { put(it) } }) }
                        })
                    } else {
                        put(0)
                    }
                    put(if (day.p != null && day.p > 0.0) day.p else 0)
                })
            }
        })
    }
    val compressed = LzString.compressToEncodedURIComponent(wire.toString())
    return "$SYNC_QR_PREFIX$compressed"
}

fun decodeSyncPayload(prefs: SharedPreferences, rawInput: String): DecodeSyncResult {
    val raw = rawInput.trim()
    if (raw.isEmpty()) return DecodeSyncResult.Error("empty")
    if (raw.startsWith("PEPHAN1:")) return DecodeSyncResult.Error("is_reconcile_qr")
    if (!raw.startsWith(SYNC_QR_PREFIX)) return DecodeSyncResult.Error("invalid")
    val jsonStr = LzString.decompressFromEncodedURIComponent(raw.removePrefix(SYNC_QR_PREFIX).trim())
        ?: return DecodeSyncResult.Error("invalid")

    return try {
        val parsed = JSONObject(jsonStr)
        if (parsed.optInt("v", -1) != 1 || !parsed.has("j") || !parsed.has("g") || !parsed.has("n")) {
            return DecodeSyncResult.Error("invalid")
        }
        val j = parsed.optString("j", "")
        val ct = if (parsed.has("ct") && !parsed.isNull("ct")) parsed.optString("ct") else null
        if (!isHaiKhoanJob(prefs, j, ct)) return DecodeSyncResult.Error("not_khoan")
        val workerName = parsed.optString("n", "").trim()
        val ownerName = parsed.optString("g", "").trim()
        val rArr = parsed.optJSONArray("r") ?: return DecodeSyncResult.Error("invalid")
        if (workerName.isEmpty() || ownerName.isEmpty()) return DecodeSyncResult.Error("invalid")

        val days = mutableListOf<SyncQrDay>()
        for (i in 0 until minOf(rArr.length(), 400)) {
            val wd = rArr.optJSONArray(i) ?: continue
            val d = expandSyncDate(wd.optString(0, ""))
            if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(d)) continue
            val colsJson = wd.optJSONArray(1) ?: continue
            val cols = trimTrailingEmptyColumns(
                cleanColumns(
                    List(minOf(colsJson.length(), 40)) { ci ->
                        val col = colsJson.optJSONArray(ci) ?: JSONArray()
                        List(col.length()) { ri -> col.optDouble(ri, 0.0) }
                    },
                ),
            )
            val t = computeColumnsTotalKg(cols)
            if (cols.isEmpty() && t <= 0.0) continue

            val b = wd.optJSONArray(2)?.let { a ->
                List(minOf(a.length(), cols.size)) { idx ->
                    val n = roundKg(a.optDouble(idx, 0.0))
                    if (n.isFinite() && n >= 0.0) n else 0.0
                }
            }
            val cb = wd.optJSONArray(3)?.let { m ->
                List(minOf(m.length(), cols.size)) { ci ->
                    val col = m.optJSONArray(ci) ?: return@List emptyList<Double>()
                    List(minOf(col.length(), 20)) { ri ->
                        val n = roundKg(col.optDouble(ri, 1.0))
                        if (n.isFinite() && n >= 0.0) n else 1.0
                    }
                }
            }
            val p = wd.optDouble(4, Double.NaN).takeIf { it.isFinite() && it > 0.0 }?.let { roundKg(it) }
            days.add(SyncQrDay(d = d, c = cols, b = b, cb = cb, p = p, t = t))
        }

        if (days.isEmpty()) return DecodeSyncResult.Error("invalid")
        days.sortBy { it.d }
        DecodeSyncResult.Ok(
            SyncQrPayload(
                v = 1,
                j = j,
                ct = ct,
                g = ownerName,
                n = workerName,
                r = days,
                ts = parsed.optLong("ts", System.currentTimeMillis()),
            ),
        )
    } catch (_: Throwable) {
        DecodeSyncResult.Error("invalid")
    }
}

private fun columnsEqual(a: List<List<Double>>, b: List<List<Double>>): Boolean {
    val ca = trimTrailingEmptyColumns(cleanColumns(a))
    val cb = trimTrailingEmptyColumns(cleanColumns(b))
    if (ca.size != cb.size) return false
    for (i in ca.indices) {
        if (ca[i].size != cb[i].size) return false
        for (j in ca[i].indices) {
            if (roundKg(ca[i][j]) != roundKg(cb[i][j])) return false
        }
    }
    return true
}

fun importSyncPayloadIntoLocalDb(
    db: LocalDb,
    payload: SyncQrPayload,
    overwriteConflicts: Boolean = false,
): SyncImportSummary {
    var matchedWorker = findBestLocalWorkerMatch(payload.n, db.getWorkers())
    var createdWorker = false
    if (matchedWorker == null) {
        matchedWorker = db.createWorker(payload.n)
        createdWorker = true
    }

    var matchedOwner = findBestLocalOwnerMatch(payload.g, db.getGardenOwners())
    var createdOwner = false
    if (matchedOwner == null) {
        matchedOwner = db.createGardenOwner(payload.g)
        createdOwner = true
    }

    val allRecords = db.getAllRecords()
    val targetJob = if (payload.j.isEmpty()) "hai_ca_phe" else payload.j
    val targetCt = payload.ct

    var addedDays = 0
    var updatedDays = 0
    var unchangedDays = 0
    var addedKg = 0.0
    val conflictDays = mutableListOf<SyncQrDay>()

    for (day in payload.r) {
        val existing = allRecords.find { r ->
            r.workerId == matchedWorker.id &&
                r.gardenOwnerId == matchedOwner.id &&
                r.date == day.d &&
                (if (r.jobType.isNullOrEmpty()) "hai_ca_phe" else r.jobType) == targetJob &&
                r.calcType == targetCt
        }
        if (existing == null) {
            db.upsertRecord(
                RecordInput(
                    workerId = matchedWorker.id,
                    gardenOwnerId = matchedOwner.id,
                    date = day.d,
                    columns = day.c,
                    colBags = day.b,
                    hasColBags = day.b != null,
                    colCellBags = day.cb,
                    hasColCellBags = day.cb != null,
                    jobType = targetJob,
                    hasJobType = true,
                    calcType = targetCt,
                    hasCalcType = true,
                    pricePerKg = day.p,
                ),
            )
            addedDays++
            addedKg = roundKg(addedKg + day.t)
            continue
        }

        if (columnsEqual(existing.columns, day.c)) {
            unchangedDays++
            continue
        }

        if (overwriteConflicts) {
            db.upsertRecord(
                RecordInput(
                    workerId = matchedWorker.id,
                    gardenOwnerId = matchedOwner.id,
                    date = day.d,
                    columns = day.c,
                    colBags = day.b,
                    hasColBags = day.b != null,
                    colCellBags = day.cb,
                    hasColCellBags = day.cb != null,
                    jobType = targetJob,
                    hasJobType = true,
                    calcType = targetCt,
                    hasCalcType = true,
                    pricePerKg = day.p,
                ),
            )
            updatedDays++
            addedKg = roundKg(addedKg + day.t)
        } else {
            conflictDays.add(day)
        }
    }

    return SyncImportSummary(
        workerId = matchedWorker.id,
        ownerId = matchedOwner.id,
        workerName = matchedWorker.name,
        ownerName = matchedOwner.name,
        createdWorker = createdWorker,
        createdOwner = createdOwner,
        jobType = targetJob,
        calcType = targetCt,
        addedDays = addedDays,
        updatedDays = updatedDays,
        unchangedDays = unchangedDays,
        conflictDays = conflictDays,
        addedKg = addedKg,
        totalDaysInPayload = payload.r.size,
    )
}
