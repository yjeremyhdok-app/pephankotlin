package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/advance-share.ts
 */
const val DEFAULT_WORKER_HEADCOUNT = 2
private const val WORKER_HEADCOUNT_KEY = "pephan_worker_headcounts"

data class AdvanceShareLike(
    val price: Double,
    val sharedWorkerIds: List<Int>? = null,
    val sharedWorkerCounts: Map<Int, Int>? = null,
)

data class AdvanceShareResult(
    val shareAmt: Double,
    val totalParts: Int,
    val workerParts: Int,
    val isShared: Boolean,
    val hasWeights: Boolean,
)

fun clampHeadcount(v: Any?): Int {
    val num = when (v) {
        is Number -> v.toDouble()
        is String -> v.toDoubleOrNull() ?: Double.NaN
        else -> Double.NaN
    }
    if (!num.isFinite()) return DEFAULT_WORKER_HEADCOUNT
    val n = num.roundToInt()
    if (n < 1) return DEFAULT_WORKER_HEADCOUNT
    return min(10, max(1, n))
}

fun loadWorkerHeadcounts(prefs: SharedPreferences): Map<Int, Int> =
    try {
        val raw = prefs.getString(WORKER_HEADCOUNT_KEY, null)
        if (raw.isNullOrEmpty()) {
            emptyMap()
        } else {
            val obj = JSONObject(raw)
            val out = mutableMapOf<Int, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val id = k.toIntOrNull()
                if (id != null) {
                    out[id] = clampHeadcount(obj.opt(k))
                }
            }
            out
        }
    } catch (_: Throwable) {
        emptyMap()
    }

fun saveWorkerHeadcounts(prefs: SharedPreferences, map: Map<Int, Int>) {
    try {
        val obj = JSONObject()
        for ((k, v) in map) obj.put(k.toString(), v)
        prefs.edit().putString(WORKER_HEADCOUNT_KEY, obj.toString()).apply()
    } catch (_: Throwable) {}
}

fun getWorkerHeadcount(map: Map<Int, Int>, workerId: Int): Int =
    clampHeadcount(map[workerId] ?: DEFAULT_WORKER_HEADCOUNT)

/**
 * Compute share amount and metadata for one worker on a shared advance.
 * - New items store `sharedWorkerCounts` (default 2 people per team).
 * - Legacy items without `sharedWorkerCounts` split equally by `sharedWorkerIds.length`.
 */
fun computeAdvanceShare(item: AdvanceShareLike, workerId: Int?): AdvanceShareResult {
    val ids = item.sharedWorkerIds ?: emptyList()
    if (ids.size <= 1) {
        return AdvanceShareResult(
            shareAmt = item.price,
            totalParts = 1,
            workerParts = 1,
            isShared = false,
            hasWeights = false,
        )
    }
    val hasWeights = !item.sharedWorkerCounts.isNullOrEmpty()
    if (!hasWeights) {
        return AdvanceShareResult(
            shareAmt = (item.price / ids.size).roundToLong().toDouble(),
            totalParts = ids.size,
            workerParts = 1,
            isShared = true,
            hasWeights = false,
        )
    }
    val counts = item.sharedWorkerCounts!!
    val totalParts = ids.sumOf { id -> clampHeadcount(counts[id] ?: DEFAULT_WORKER_HEADCOUNT) }
    val workerParts = if (workerId != null) {
        clampHeadcount(counts[workerId] ?: DEFAULT_WORKER_HEADCOUNT)
    } else {
        DEFAULT_WORKER_HEADCOUNT
    }
    val shareAmt = if (totalParts > 0) {
        ((item.price * workerParts) / totalParts).roundToLong().toDouble()
    } else {
        item.price
    }
    return AdvanceShareResult(
        shareAmt = shareAmt,
        totalParts = totalParts,
        workerParts = workerParts,
        isShared = true,
        hasWeights = true,
    )
}
