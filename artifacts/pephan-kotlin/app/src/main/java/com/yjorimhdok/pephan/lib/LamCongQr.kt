package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences
import com.yjorimhdok.pephan.hooks.DayRecord
import com.yjorimhdok.pephan.hooks.DayStatus
import com.yjorimhdok.pephan.hooks.LocalDataStateHolder
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

const val LAM_CONG_QR_PREFIX = "PEPHAN-LC1:"
const val LAM_CONG_QR_MAX_RECOMMENDED_BYTES = 1800
const val LAM_CONG_QR_MAX_HARD_BYTES = 2600

data class LamCongQrDay(
    val date: String, // "yyyy-MM-dd"
    val status: DayStatus,
    val overtimeHours: Double = 0.0,
    val workerCount: Int? = null,
    val customHours: Double? = null,
    val salarySnapshot: Double? = null,
    val overtimeRateSnapshot: Double? = null,
    val slots: List<WorkerSlot> = emptyList(),
)

data class LamCongQrWorker(
    val name: String,
    val ownerName: String,
    val adminSalary: Int? = null,
    val overtimeRate: Int? = null,
    val days: List<LamCongQrDay>,
)

data class LamCongQrPayload(
    val v: Int = 1,
    val workers: List<LamCongQrWorker>,
    val ts: Long = System.currentTimeMillis(),
)

sealed class DecodeLamCongQrResult {
    data class Ok(val payload: LamCongQrPayload) : DecodeLamCongQrResult()
    data class Error(val reason: String) : DecodeLamCongQrResult() // empty | invalid | is_reconcile_qr | is_khoan_sync_qr
}

data class LamCongWorkerImportPreview(
    val workerName: String,
    val ownerName: String,
    val matchedWorkerId: Int?,
    val willCreateWorker: Boolean,
    val addedDates: List<String>,
    val unchangedDates: List<String>,
    val diffDates: List<String>,
    val totalDaysInPayload: Int,
)

data class LamCongImportSummary(
    val workerCount: Int,
    val createdWorkers: Int,
    val addedDays: Int,
    val updatedDays: Int,
    val unchangedDays: Int,
    val diffDays: Int,
)

private fun compactLcDate(isoDate: String): String =
    isoDate.replace("-", "").take(8)

private fun expandLcDate(raw: String): String =
    if (Regex("^\\d{8}$").matches(raw)) {
        "${raw.substring(0, 4)}-${raw.substring(4, 6)}-${raw.substring(6, 8)}"
    } else {
        raw.take(10)
    }

private fun getCurrentUidForLc(prefs: SharedPreferences): String =
    try {
        prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
    } catch (_: Throwable) {
        "guest"
    }

private fun parseLcAttendanceMap(raw: String?): MutableMap<String, DayRecord> {
    val out = linkedMapOf<String, DayRecord>()
    if (raw.isNullOrEmpty()) return out
    try {
        val obj = JSONObject(raw)
        val keys = obj.keys()
        while (keys.hasNext()) {
            val date = keys.next()
            val rec = obj.optJSONObject(date) ?: continue
            out[date] = DayRecord(
                status = DayStatus.fromRaw(rec.optString("status")),
                overtimeHours = rec.optDouble("overtimeHours", 0.0).let { if (it.isFinite()) it else 0.0 },
                workerCount = if (rec.has("workerCount") && !rec.isNull("workerCount")) rec.optInt("workerCount") else null,
                customHours = if (rec.has("customHours") && !rec.isNull("customHours")) rec.optDouble("customHours") else null,
                workerName = if (rec.has("workerName") && !rec.isNull("workerName")) rec.optString("workerName") else null,
                gardenOwnerName = if (rec.has("gardenOwnerName") && !rec.isNull("gardenOwnerName")) rec.optString("gardenOwnerName") else null,
                adminSalarySnapshot = if (rec.has("adminSalarySnapshot") && !rec.isNull("adminSalarySnapshot")) rec.optDouble("adminSalarySnapshot") else null,
                overtimeRateSnapshot = if (rec.has("overtimeRateSnapshot") && !rec.isNull("overtimeRateSnapshot")) rec.optDouble("overtimeRateSnapshot") else null,
                jobType = if (rec.has("jobType") && !rec.isNull("jobType")) rec.optString("jobType") else null,
            )
        }
    } catch (_: Throwable) {
    }
    return out
}

private fun serializeLcAttendanceMap(map: Map<String, DayRecord>): String =
    JSONObject().apply {
        map.forEach { (date, rec) ->
            put(
                date,
                JSONObject().apply {
                    put("status", rec.status.raw)
                    put("overtimeHours", rec.overtimeHours)
                    if (rec.workerCount != null) put("workerCount", rec.workerCount)
                    if (rec.customHours != null) put("customHours", rec.customHours)
                    if (rec.workerName != null) put("workerName", rec.workerName)
                    if (rec.gardenOwnerName != null) put("gardenOwnerName", rec.gardenOwnerName)
                    if (rec.adminSalarySnapshot != null) put("adminSalarySnapshot", rec.adminSalarySnapshot)
                    if (rec.overtimeRateSnapshot != null) put("overtimeRateSnapshot", rec.overtimeRateSnapshot)
                    if (rec.jobType != null) put("jobType", rec.jobType)
                },
            )
        }
    }.toString()

fun readLamCongAttendanceForPair(
    prefs: SharedPreferences,
    workerId: Int,
    ownerId: Int,
): Map<String, DayRecord> {
    val uid = getCurrentUidForLc(prefs)
    val raw = prefs.getString(workerKeys.lcAttendance(uid, workerId.toString(), ownerId.toString()), null)
    return parseLcAttendanceMap(raw)
        .filterValues { it.jobType.isNullOrEmpty() || it.jobType == "lam_cong" }
}

private fun readLamCongSlotsForPairDate(
    prefs: SharedPreferences,
    uid: String,
    workerId: Int,
    dateStr: String,
): List<WorkerSlot> {
    return try {
        val raw = prefs.getString(workerKeys.wslots(uid, workerId.toString(), dateStr), null)
            ?: return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.optJSONObject(i) ?: return@List WorkerSlot()
            WorkerSlot(
                name = obj.optString("name", ""),
                hours = obj.optDouble("hours", 8.0).let { if (it.isFinite()) it else 8.0 },
                overtimeHours = obj.optDouble("overtimeHours", 0.0).let { if (it.isFinite()) it else 0.0 },
            )
        }
    } catch (_: Throwable) {
        emptyList()
    }
}

private fun saveLamCongSlotsForPairDate(
    prefs: SharedPreferences,
    uid: String,
    workerId: Int,
    dateStr: String,
    slots: List<WorkerSlot>,
) {
    if (slots.isEmpty()) return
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
    prefs.edit().putString(workerKeys.wslots(uid, workerId.toString(), dateStr), arr.toString()).apply()
}

fun buildLamCongQrPayloadForWorker(
    prefs: SharedPreferences,
    workerId: Int,
    workerName: String,
    ownerId: Int,
    ownerName: String,
    selectedDates: Set<String>?,
    fallbackSalary: Int,
    fallbackOvertimeRate: Int,
): LamCongQrPayload? {
    val uid = getCurrentUidForLc(prefs)
    val map = readLamCongAttendanceForPair(prefs, workerId, ownerId)
    val filtered = if (selectedDates == null) {
        map.entries.sortedBy { it.key }
    } else {
        map.entries.filter { it.key.take(10) in selectedDates }.sortedBy { it.key }
    }
    if (filtered.isEmpty()) return null

    val savedSal = prefs.getString(workerKeys.adminSalary(uid, workerId.toString()), null)?.toIntOrNull()
        ?: fallbackSalary
    val savedOt = prefs.getString(workerKeys.overtimeRate(uid, workerId.toString()), null)?.toIntOrNull()
        ?: fallbackOvertimeRate

    val days = filtered.map { (date, rec) ->
        val rawSlots = readLamCongSlotsForPairDate(prefs, uid, workerId, date.take(10))
        val meaningfulSlots = rawSlots.filter {
            it.name.isNotBlank() || it.hours != 8.0 || it.overtimeHours != 0.0
        }
        LamCongQrDay(
            date = date.take(10),
            status = rec.status,
            overtimeHours = rec.overtimeHours,
            workerCount = rec.workerCount,
            customHours = rec.customHours,
            salarySnapshot = rec.adminSalarySnapshot,
            overtimeRateSnapshot = rec.overtimeRateSnapshot,
            slots = if (meaningfulSlots.isNotEmpty()) rawSlots else emptyList(),
        )
    }

    return LamCongQrPayload(
        workers = listOf(
            LamCongQrWorker(
                name = workerName.trim(),
                ownerName = ownerName.trim(),
                adminSalary = savedSal,
                overtimeRate = savedOt,
                days = days,
            ),
        ),
        ts = System.currentTimeMillis(),
    )
}

fun encodeLamCongQrPayload(payload: LamCongQrPayload): String {
    val json = JSONObject().apply {
        put("v", payload.v)
        put("ts", payload.ts)
        put(
            "w",
            JSONArray().apply {
                payload.workers.forEach { w ->
                    put(
                        JSONObject().apply {
                            put("n", w.name)
                            put("g", w.ownerName)
                            if (w.adminSalary != null) put("sal", w.adminSalary)
                            if (w.overtimeRate != null) put("ot", w.overtimeRate)
                            put(
                                "d",
                                JSONArray().apply {
                                    w.days.forEach { d ->
                                        put(
                                            JSONObject().apply {
                                                put("dt", compactLcDate(d.date))
                                                put("s", if (d.status == DayStatus.Absent) 0 else 1)
                                                if (d.overtimeHours != 0.0) put("ot", d.overtimeHours)
                                                if (d.workerCount != null && d.workerCount > 1) put("wc", d.workerCount)
                                                if (d.customHours != null) put("ch", d.customHours)
                                                if (d.salarySnapshot != null) put("sal", d.salarySnapshot)
                                                if (d.overtimeRateSnapshot != null) put("otr", d.overtimeRateSnapshot)
                                                if (d.slots.isNotEmpty()) {
                                                    put(
                                                        "sl",
                                                        JSONArray().apply {
                                                            d.slots.forEach { sl ->
                                                                put(
                                                                    JSONObject().apply {
                                                                        if (sl.name.isNotEmpty()) put("n", sl.name)
                                                                        if (sl.hours != 8.0) put("h", sl.hours)
                                                                        if (sl.overtimeHours != 0.0) put("o", sl.overtimeHours)
                                                                    },
                                                                )
                                                            }
                                                        },
                                                    )
                                                }
                                            },
                                        )
                                    }
                                },
                            )
                        },
                    )
                }
            },
        )
    }.toString()
    return LAM_CONG_QR_PREFIX + LzString.compressToEncodedURIComponent(json)
}

fun decodeLamCongQrPayload(raw: String): DecodeLamCongQrResult {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return DecodeLamCongQrResult.Error("empty")
    if (trimmed.startsWith(QR_PREFIX)) return DecodeLamCongQrResult.Error("is_reconcile_qr")
    if (trimmed.startsWith(SYNC_QR_PREFIX)) return DecodeLamCongQrResult.Error("is_khoan_sync_qr")
    if (!trimmed.startsWith(LAM_CONG_QR_PREFIX)) return DecodeLamCongQrResult.Error("invalid")

    val compressed = trimmed.removePrefix(LAM_CONG_QR_PREFIX)
    val jsonStr = LzString.decompressFromEncodedURIComponent(compressed)
        ?: return DecodeLamCongQrResult.Error("invalid")

    return try {
        val root = JSONObject(jsonStr)
        val workersArr = root.optJSONArray("w") ?: return DecodeLamCongQrResult.Error("invalid")
        val workers = mutableListOf<LamCongQrWorker>()
        for (i in 0 until workersArr.length()) {
            val wo = workersArr.optJSONObject(i) ?: continue
            val name = wo.optString("n", "").trim()
            val ownerName = wo.optString("g", "").trim()
            val daysArr = wo.optJSONArray("d") ?: continue
            val days = mutableListOf<LamCongQrDay>()
            for (j in 0 until daysArr.length()) {
                val dobj = daysArr.optJSONObject(j) ?: continue
                val date = expandLcDate(dobj.optString("dt", ""))
                if (date.length < 10) continue
                val status = if (dobj.optInt("s", 1) == 0) DayStatus.Absent else DayStatus.Worked
                val slotsArr = dobj.optJSONArray("sl")
                val slots = if (slotsArr != null) {
                    List(slotsArr.length()) { si ->
                        val so = slotsArr.optJSONObject(si) ?: return@List WorkerSlot()
                        WorkerSlot(
                            name = so.optString("n", ""),
                            hours = so.optDouble("h", 8.0).let { if (it.isFinite()) it else 8.0 },
                            overtimeHours = so.optDouble("o", 0.0).let { if (it.isFinite()) it else 0.0 },
                        )
                    }
                } else {
                    emptyList()
                }
                days.add(
                    LamCongQrDay(
                        date = date,
                        status = status,
                        overtimeHours = dobj.optDouble("ot", 0.0).let { if (it.isFinite()) it else 0.0 },
                        workerCount = if (dobj.has("wc")) dobj.optInt("wc") else null,
                        customHours = if (dobj.has("ch")) dobj.optDouble("ch") else null,
                        salarySnapshot = if (dobj.has("sal")) dobj.optDouble("sal") else null,
                        overtimeRateSnapshot = if (dobj.has("otr")) dobj.optDouble("otr") else null,
                        slots = slots,
                    ),
                )
            }
            if (name.isNotEmpty() && days.isNotEmpty()) {
                workers.add(
                    LamCongQrWorker(
                        name = name,
                        ownerName = ownerName,
                        adminSalary = if (wo.has("sal")) wo.optInt("sal") else null,
                        overtimeRate = if (wo.has("ot")) wo.optInt("ot") else null,
                        days = days,
                    ),
                )
            }
        }
        if (workers.isEmpty()) {
            DecodeLamCongQrResult.Error("invalid")
        } else {
            DecodeLamCongQrResult.Ok(
                LamCongQrPayload(
                    v = root.optInt("v", 1),
                    workers = workers,
                    ts = root.optLong("ts", System.currentTimeMillis()),
                ),
            )
        }
    } catch (_: Throwable) {
        DecodeLamCongQrResult.Error("invalid")
    }
}

private fun sameDayRecord(existing: DayRecord, incoming: LamCongQrDay): Boolean {
    if (existing.status != incoming.status) return false
    if (abs(existing.overtimeHours - incoming.overtimeHours) > 0.001) return false
    if ((existing.workerCount ?: 1) != (incoming.workerCount ?: 1)) return false
    val exCh = existing.customHours ?: 0.0
    val inCh = incoming.customHours ?: 0.0
    if (abs(exCh - inCh) > 0.001) return false
    return true
}

private fun normalizeNameForMatch(name: String): String =
    name.trim().lowercase().replace(Regex("\\s+"), " ")

fun inspectLamCongQrImport(
    prefs: SharedPreferences,
    localData: LocalDataStateHolder,
    payload: LamCongQrPayload,
    fallbackOwnerId: Int?,
): List<LamCongWorkerImportPreview> {
    val workersNow = localData.workers
    val ownersNow = localData.gardenOwners
    return payload.workers.map { w ->
        val matchedWorker = workersNow.find {
            normalizeNameForMatch(it.name) == normalizeNameForMatch(w.name)
        }
        val matchedOwner = ownersNow.find {
            w.ownerName.isNotBlank() && normalizeNameForMatch(it.name) == normalizeNameForMatch(w.ownerName)
        } ?: ownersNow.find { it.id == fallbackOwnerId }

        val existingMap = if (matchedWorker != null && matchedOwner != null) {
            readLamCongAttendanceForPair(prefs, matchedWorker.id, matchedOwner.id)
        } else {
            emptyMap()
        }

        val added = mutableListOf<String>()
        val unchanged = mutableListOf<String>()
        val diff = mutableListOf<String>()
        for (d in w.days) {
            val ex = existingMap[d.date]
            when {
                ex == null -> added.add(d.date)
                sameDayRecord(ex, d) -> unchanged.add(d.date)
                else -> diff.add(d.date)
            }
        }
        LamCongWorkerImportPreview(
            workerName = w.name,
            ownerName = matchedOwner?.name ?: w.ownerName,
            matchedWorkerId = matchedWorker?.id,
            willCreateWorker = matchedWorker == null,
            addedDates = added,
            unchangedDates = unchanged,
            diffDates = diff,
            totalDaysInPayload = w.days.size,
        )
    }
}

fun applyLamCongQrImport(
    prefs: SharedPreferences,
    localData: LocalDataStateHolder,
    payload: LamCongQrPayload,
    fallbackOwnerId: Int?,
    overwriteExisting: Boolean,
): LamCongImportSummary {
    val uid = getCurrentUidForLc(prefs)
    var createdWorkers = 0
    var addedDays = 0
    var updatedDays = 0
    var unchangedDays = 0
    var diffDays = 0

    for (w in payload.workers) {
        val workersNow = localData.db.getWorkers()
        val matchedWorker = workersNow.find {
            normalizeNameForMatch(it.name) == normalizeNameForMatch(w.name)
        }
        val targetWorker = if (matchedWorker != null) {
            matchedWorker
        } else {
            createdWorkers++
            localData.createWorker(w.name)
        }

        val ownersNow = localData.db.getGardenOwners()
        val matchedOwner = ownersNow.find {
            w.ownerName.isNotBlank() && normalizeNameForMatch(it.name) == normalizeNameForMatch(w.ownerName)
        } ?: ownersNow.find { it.id == fallbackOwnerId }
            ?: ownersNow.firstOrNull()
        val targetOwner = matchedOwner ?: localData.createGardenOwner(
            w.ownerName.ifBlank { "Chủ vườn" },
        )

        val wid = targetWorker.id.toString()
        val gid = targetOwner.id.toString()
        val key = workerKeys.lcAttendance(uid, wid, gid)
        val existingMap = parseLcAttendanceMap(prefs.getString(key, null))
        var changed = false

        // Copy default salary / OT rate if this worker didn't have custom rates saved yet
        val salKey = workerKeys.adminSalary(uid, wid)
        val otKey = workerKeys.overtimeRate(uid, wid)
        if (prefs.getString(salKey, null).isNullOrEmpty() && w.adminSalary != null && w.adminSalary > 0) {
            prefs.edit().putString(salKey, w.adminSalary.toString()).apply()
        }
        if (prefs.getString(otKey, null).isNullOrEmpty() && w.overtimeRate != null && w.overtimeRate >= 0) {
            prefs.edit().putString(otKey, w.overtimeRate.toString()).apply()
        }

        for (d in w.days) {
            val ex = existingMap[d.date]
            val incomingRecord = DayRecord(
                status = d.status,
                overtimeHours = if (d.customHours != null) 0.0 else d.overtimeHours,
                workerCount = d.workerCount,
                customHours = d.customHours,
                workerName = targetWorker.name,
                gardenOwnerName = targetOwner.name,
                adminSalarySnapshot = d.salarySnapshot ?: w.adminSalary?.toDouble(),
                overtimeRateSnapshot = d.overtimeRateSnapshot ?: w.overtimeRate?.toDouble(),
                jobType = "lam_cong",
            )
            when {
                ex == null -> {
                    existingMap[d.date] = incomingRecord
                    if (d.slots.isNotEmpty()) {
                        saveLamCongSlotsForPairDate(prefs, uid, targetWorker.id, d.date, d.slots)
                    }
                    addedDays++
                    changed = true
                }
                sameDayRecord(ex, d) -> {
                    unchangedDays++
                }
                overwriteExisting -> {
                    existingMap[d.date] = incomingRecord
                    if (d.slots.isNotEmpty()) {
                        saveLamCongSlotsForPairDate(prefs, uid, targetWorker.id, d.date, d.slots)
                    }
                    updatedDays++
                    changed = true
                }
                else -> {
                    diffDays++
                }
            }
        }

        if (changed) {
            prefs.edit().putString(key, serializeLcAttendanceMap(existingMap)).apply()
        }
    }

    return LamCongImportSummary(
        workerCount = payload.workers.size,
        createdWorkers = createdWorkers,
        addedDays = addedDays,
        updatedDays = updatedDays,
        unchangedDays = unchangedDays,
        diffDays = diffDays,
    )
}
