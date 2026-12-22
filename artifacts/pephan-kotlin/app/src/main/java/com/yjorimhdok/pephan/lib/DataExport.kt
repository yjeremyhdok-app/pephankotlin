package com.yjorimhdok.pephan.lib

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/data-export.ts
 */
private const val APP_NAME = "PEPHAN"
private const val VERSION = "1.0"

sealed class ImportResult {
    data object Ok : ImportResult()
    data class Error(val error: String) : ImportResult()
}

private fun nowIso(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date())
}

fun buildBackupJson(db: LocalDb): String {
    val workersArr = JSONArray().apply {
        db.getWorkers().forEach { w ->
            put(JSONObject().put("id", w.id).put("name", w.name).put("createdAt", w.createdAt))
        }
    }
    val gardensArr = JSONArray().apply {
        db.getGardenOwners().forEach { g ->
            put(JSONObject().put("id", g.id).put("name", g.name).put("createdAt", g.createdAt))
        }
    }
    val recordsArr = JSONArray().apply {
        db.getAllRecords().forEach { r ->
            put(JSONObject().apply {
                put("id", r.id)
                put("workerId", r.workerId)
                put("gardenOwnerId", r.gardenOwnerId)
                put("date", r.date)
                put("columns", JSONArray().apply {
                    r.columns.forEach { col -> put(JSONArray().apply { col.forEach { put(it) } }) }
                })
                if (r.colBags != null) put("colBags", JSONArray().apply { r.colBags.forEach { put(it) } })
                if (r.colCellBags != null) put("colCellBags", JSONArray().apply {
                    r.colCellBags.forEach { col -> put(JSONArray().apply { col.forEach { put(it) } }) }
                })
                put("totalKg", r.totalKg)
                if (r.totalBags != null) put("totalBags", r.totalBags)
                put("jobType", r.jobType ?: JSONObject.NULL)
                put("calcType", r.calcType ?: JSONObject.NULL)
                if (r.pricePerKg != null) put("pricePerKg", r.pricePerKg)
                if (r.coopWorkerIds != null) put("coopWorkerIds", JSONArray().apply { r.coopWorkerIds.forEach { put(it) } })
                put("createdAt", r.createdAt)
                put("updatedAt", r.updatedAt)
            })
        }
    }

    return JSONObject()
        .put("appName", APP_NAME)
        .put("version", VERSION)
        .put("exportedAt", nowIso())
        .put("data", JSONObject()
            .put("workers", workersArr)
            .put("gardenOwners", gardensArr)
            .put("records", recordsArr))
        .toString(2)
}

fun exportData(context: Context, db: LocalDb, onSaveFile: (fileName: String, content: String, mimeType: String) -> Unit) {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    onSaveFile("pephan-backup-$date.json", buildBackupJson(db), "application/json")
}

fun importDataFromJson(raw: String, db: LocalDb): ImportResult {
    return try {
        val backup = JSONObject(raw)
        if (backup.optString("appName") != APP_NAME) {
            return ImportResult.Error("File không phải backup của PEPHAN")
        }
        val version = backup.optString("version")
        val data = backup.optJSONObject("data")
        if (version.isEmpty() || data == null) {
            return ImportResult.Error("File backup không hợp lệ (thiếu version hoặc data)")
        }
        val workersArr = data.optJSONArray("workers")
        val gardensArr = data.optJSONArray("gardenOwners")
        val recordsArr = data.optJSONArray("records")
        if (workersArr == null || gardensArr == null || recordsArr == null) {
            return ImportResult.Error("Dữ liệu trong file không đúng định dạng")
        }

        val validWorkers = buildList {
            for (i in 0 until workersArr.length()) {
                val w = workersArr.optJSONObject(i) ?: continue
                if (w.has("id") && !w.isNull("id") && w.has("name") && !w.isNull("name")) {
                    add(LocalWorker(id = w.optInt("id"), name = w.optString("name"), createdAt = w.optString("createdAt", "")))
                }
            }
        }
        val validGardens = buildList {
            for (i in 0 until gardensArr.length()) {
                val g = gardensArr.optJSONObject(i) ?: continue
                if (g.has("id") && !g.isNull("id") && g.has("name") && !g.isNull("name")) {
                    add(LocalGardenOwner(id = g.optInt("id"), name = g.optString("name"), createdAt = g.optString("createdAt", "")))
                }
            }
        }
        val validRecords = buildList {
            for (i in 0 until recordsArr.length()) {
                val r = recordsArr.optJSONObject(i) ?: continue
                val colsArr = r.optJSONArray("columns") ?: continue
                if (!r.has("id") || !r.has("workerId") || !r.has("gardenOwnerId") || !r.has("date")) continue
                val cols = List(colsArr.length()) { ci ->
                    val col = colsArr.optJSONArray(ci) ?: JSONArray()
                    List(col.length()) { ri -> col.optDouble(ri, 0.0).let { if (it.isFinite()) it else 0.0 } }
                }
                val colBags = r.optJSONArray("colBags")?.let { a -> List(a.length()) { a.optDouble(it, 0.0) } }
                val colCellBags = r.optJSONArray("colCellBags")?.let { m ->
                    List(m.length()) { ci ->
                        val row = m.optJSONArray(ci) ?: JSONArray()
                        List(row.length()) { ri -> row.optDouble(ri, 0.0) }
                    }
                }
                val coopIds = r.optJSONArray("coopWorkerIds")?.let { a -> List(a.length()) { a.optInt(it) } }
                add(
                    LocalRecord(
                        id = r.optInt("id"),
                        workerId = r.optInt("workerId"),
                        gardenOwnerId = r.optInt("gardenOwnerId"),
                        date = r.optString("date"),
                        columns = cols,
                        colBags = colBags,
                        colCellBags = colCellBags,
                        totalKg = r.optDouble("totalKg", 0.0).let { if (it.isFinite()) it else 0.0 },
                        totalBags = if (r.has("totalBags") && !r.isNull("totalBags")) r.optDouble("totalBags") else null,
                        jobType = if (r.has("jobType") && !r.isNull("jobType")) r.optString("jobType") else null,
                        calcType = if (r.has("calcType") && !r.isNull("calcType")) r.optString("calcType") else null,
                        pricePerKg = if (r.has("pricePerKg") && !r.isNull("pricePerKg")) r.optDouble("pricePerKg") else null,
                        coopWorkerIds = coopIds,
                        createdAt = r.optString("createdAt", ""),
                        updatedAt = r.optString("updatedAt", ""),
                    ),
                )
            }
        }

        db.replaceAllData(
            ReplaceAllDataInput(
                workers = validWorkers,
                gardenOwners = validGardens,
                records = validRecords,
            ),
        )
        ImportResult.Ok
    } catch (_: Throwable) {
        ImportResult.Error("Không thể đọc file — file có thể bị hỏng")
    }
}
