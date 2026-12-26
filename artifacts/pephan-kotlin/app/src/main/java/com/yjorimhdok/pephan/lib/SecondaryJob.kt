package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/secondary-job.ts
 */
data class SecondaryJobData(
    val jobType: String,
    val columns: List<List<Double>>,
    val price: Double?,
    val name: String? = null,
    val colCellBags: List<List<Double>>? = null,
)

data class SecondaryJobEntry(
    val date: String,
    val data: SecondaryJobData,
)

private fun getUid(prefs: SharedPreferences): String =
    try {
        prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
    } catch (_: Throwable) {
        "guest"
    }

private fun parseSecondaryJob(raw: String): SecondaryJobData {
    val obj = JSONObject(raw)
    val colsArr = obj.optJSONArray("columns") ?: JSONArray()
    val cols = List(colsArr.length()) { ci ->
        val row = colsArr.optJSONArray(ci) ?: JSONArray()
        List(row.length()) { ri ->
            row.optDouble(ri, 0.0).let { if (it.isFinite()) it else 0.0 }
        }
    }
    val cellBagsArr = obj.optJSONArray("colCellBags")
    val colCellBags = if (cellBagsArr != null) {
        List(cellBagsArr.length()) { ci ->
            val row = cellBagsArr.optJSONArray(ci) ?: JSONArray()
            List(row.length()) { ri ->
                row.optDouble(ri, 1.0).let { if (it.isFinite() && it > 0.0) it else 1.0 }
            }
        }
    } else {
        null
    }
    val price = if (obj.has("price") && !obj.isNull("price")) {
        obj.optDouble("price", Double.NaN).takeIf { it.isFinite() }
    } else {
        null
    }
    val name = if (obj.has("name") && !obj.isNull("name")) obj.optString("name") else null
    return SecondaryJobData(
        jobType = obj.optString("jobType", ""),
        columns = cols,
        price = price,
        name = name,
        colCellBags = colCellBags,
    )
}

private fun secondaryJobToJson(data: SecondaryJobData): String =
    JSONObject().apply {
        put("jobType", data.jobType)
        put("columns", JSONArray().apply {
            data.columns.forEach { col ->
                put(JSONArray().apply { col.forEach { put(it) } })
            }
        })
        if (data.colCellBags != null) {
            put("colCellBags", JSONArray().apply {
                data.colCellBags.forEach { col ->
                    put(JSONArray().apply { col.forEach { put(it) } })
                }
            })
        }
        if (data.price != null) put("price", data.price) else put("price", JSONObject.NULL)
        if (data.name != null) put("name", data.name)
    }.toString()

fun getSecondaryJob(
    prefs: SharedPreferences,
    workerId: Int,
    gardenOwnerId: Int,
    date: String,
    mainJobType: String,
): SecondaryJobData? {
    val uid = getUid(prefs)
    val key = secondaryJobKeys.entry(uid, workerId, gardenOwnerId, mainJobType, date)
    return try {
        val raw = prefs.getString(key, null)
        if (raw.isNullOrEmpty()) null else parseSecondaryJob(raw)
    } catch (_: Throwable) {
        null
    }
}

fun setSecondaryJob(
    prefs: SharedPreferences,
    workerId: Int,
    gardenOwnerId: Int,
    date: String,
    mainJobType: String,
    data: SecondaryJobData,
) {
    val uid = getUid(prefs)
    val key = secondaryJobKeys.entry(uid, workerId, gardenOwnerId, mainJobType, date)
    try {
        prefs.edit().putString(key, secondaryJobToJson(data)).apply()
    } catch (_: Throwable) {}
}

fun clearSecondaryJob(
    prefs: SharedPreferences,
    workerId: Int,
    gardenOwnerId: Int,
    date: String,
    mainJobType: String,
) {
    val uid = getUid(prefs)
    val key = secondaryJobKeys.entry(uid, workerId, gardenOwnerId, mainJobType, date)
    try {
        prefs.edit().remove(key).apply()
    } catch (_: Throwable) {}
}

fun calcSecondaryTotal(columns: List<List<Double>>): Double =
    columns.sumOf { col -> col.sum() }

fun getLatestSecondaryJob(
    prefs: SharedPreferences,
    workerId: Int,
    gardenOwnerId: Int,
    mainJobType: String,
): SecondaryJobData? =
    getAllSecondaryJobs(prefs, workerId, gardenOwnerId, mainJobType).firstOrNull()?.data

fun getAllSecondaryJobs(
    prefs: SharedPreferences,
    workerId: Int,
    gardenOwnerId: Int,
    mainJobType: String,
): List<SecondaryJobEntry> {
    val uid = getUid(prefs)
    val prefix = secondaryJobKeys.prefix(uid, workerId, gardenOwnerId, mainJobType)
    return try {
        val entries = mutableListOf<SecondaryJobEntry>()
        for ((k, v) in prefs.all) {
            if (k.startsWith(prefix) && v is String && v.isNotEmpty()) {
                val date = k.removePrefix(prefix)
                entries.add(SecondaryJobEntry(date = date, data = parseSecondaryJob(v)))
            }
        }
        entries.sortByDescending { it.date }
        entries
    } catch (_: Throwable) {
        emptyList()
    }
}
