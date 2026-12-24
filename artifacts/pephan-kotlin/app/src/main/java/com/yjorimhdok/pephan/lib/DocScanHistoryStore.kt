package com.yjorimhdok.pephan.lib

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

data class DocScanHistoryEntry(
    val id: String,
    /** Normalized date yyyy-MM-dd */
    val date: String,
    val createdAtMs: Long,
    val imagePath: String,
    val workerName: String,
    val ownerName: String,
    val columns: List<List<String>>,
    val totalKg: Double,
    val rawText: String,
    val workerRecognized: Boolean = true,
    val workerId: Int? = null,
    val ownerId: Int? = null,
    val imported: Boolean = false,
    val jobType: String? = null,
    val calcType: String? = null,
)

object DocScanHistoryStore {
    private const val DIR_NAME = "pephan_scan_history"
    private const val INDEX_FILE = "index.json"
    private const val MAX_ENTRIES = 200
    private val lock = Any()

    private fun baseDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    private fun indexFile(context: Context): File =
        File(baseDir(context), INDEX_FILE)

    private fun loadLocked(context: Context): MutableList<DocScanHistoryEntry> {
        val file = indexFile(context)
        if (!file.exists()) return mutableListOf()
        return try {
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return mutableListOf()
            val arr = JSONArray(raw)
            val list = mutableListOf<DocScanHistoryEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                if (id.isEmpty()) continue
                val date = obj.optString("date").trim().ifEmpty { "1970-01-01" }
                val createdAtMs = obj.optLong("createdAtMs", 0L)
                val imagePath = obj.optString("imagePath").trim()
                val workerName = obj.optString("workerName").trim()
                val ownerName = obj.optString("ownerName").trim()
                val totalKg = roundKg(obj.optDouble("totalKg", 0.0))
                val rawText = obj.optString("rawText")
                val workerRecognized = obj.optBoolean("workerRecognized", workerName.isNotEmpty())
                val workerId = if (obj.has("workerId") && !obj.isNull("workerId")) {
                    obj.optInt("workerId").takeIf { it > 0 }
                } else null
                val ownerId = if (obj.has("ownerId") && !obj.isNull("ownerId")) {
                    obj.optInt("ownerId").takeIf { it > 0 }
                } else null
                val imported = obj.optBoolean("imported", false)
                val jobType = if (obj.has("jobType") && !obj.isNull("jobType")) {
                    obj.optString("jobType").trim().takeIf { it.isNotEmpty() }
                } else null
                val calcType = if (obj.has("calcType") && !obj.isNull("calcType")) {
                    obj.optString("calcType").trim().takeIf { it.isNotEmpty() }
                } else null
                val colsArr = obj.optJSONArray("columns")
                val columns = mutableListOf<List<String>>()
                if (colsArr != null) {
                    for (c in 0 until colsArr.length()) {
                        val rowArr = colsArr.optJSONArray(c) ?: continue
                        val row = mutableListOf<String>()
                        for (r in 0 until rowArr.length()) {
                            row.add(rowArr.optString(r, ""))
                        }
                        columns.add(row)
                    }
                }
                list.add(
                    DocScanHistoryEntry(
                        id = id,
                        date = date,
                        createdAtMs = createdAtMs,
                        imagePath = imagePath,
                        workerName = workerName,
                        ownerName = ownerName,
                        columns = columns,
                        totalKg = totalKg,
                        rawText = rawText,
                        workerRecognized = workerRecognized,
                        workerId = workerId,
                        ownerId = ownerId,
                        imported = imported,
                        jobType = jobType,
                        calcType = calcType,
                    ),
                )
            }
            list.sortByDescending { it.createdAtMs }
            list
        } catch (_: Throwable) {
            mutableListOf()
        }
    }

    private fun saveLocked(context: Context, entries: List<DocScanHistoryEntry>) {
        try {
            val arr = JSONArray()
            entries.forEach { e ->
                val colsJson = JSONArray()
                e.columns.forEach { col ->
                    val rowJson = JSONArray()
                    col.forEach { cell -> rowJson.put(cell) }
                    colsJson.put(rowJson)
                }
                arr.put(
                    JSONObject().apply {
                        put("id", e.id)
                        put("date", e.date)
                        put("createdAtMs", e.createdAtMs)
                        put("imagePath", e.imagePath)
                        put("workerName", e.workerName)
                        put("ownerName", e.ownerName)
                        put("columns", colsJson)
                        put("totalKg", roundKg(e.totalKg))
                        put("rawText", e.rawText)
                        put("workerRecognized", e.workerRecognized)
                        if (e.workerId != null) put("workerId", e.workerId) else put("workerId", JSONObject.NULL)
                        if (e.ownerId != null) put("ownerId", e.ownerId) else put("ownerId", JSONObject.NULL)
                        put("imported", e.imported)
                        if (!e.jobType.isNullOrBlank()) put("jobType", e.jobType) else put("jobType", JSONObject.NULL)
                        if (!e.calcType.isNullOrBlank()) put("calcType", e.calcType) else put("calcType", JSONObject.NULL)
                    },
                )
            }
            val target = indexFile(context)
            val tmp = File(baseDir(context), "$INDEX_FILE.tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(arr.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        } catch (_: Throwable) {
            // Ignore write errors gracefully
        }
    }

    private fun writeCompressedImage(context: Context, id: String, bitmap: Bitmap): String {
        val outFile = File(baseDir(context), "$id.jpg")
        val maxDim = 1280
        val maxSide = max(bitmap.width, bitmap.height)
        val scaled = if (maxSide > maxDim && maxSide > 0) {
            val ratio = maxDim.toFloat() / maxSide.toFloat()
            val w = max(1, (bitmap.width * ratio).toInt())
            val h = max(1, (bitmap.height * ratio).toInt())
            Bitmap.createScaledBitmap(bitmap, w, h, true)
        } else {
            bitmap
        }
        return try {
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            outFile.absolutePath
        } catch (_: Throwable) {
            ""
        } finally {
            if (scaled !== bitmap) {
                try {
                    scaled.recycle()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun safeDeleteFile(path: String) {
        if (path.isBlank()) return
        try {
            val f = File(path)
            if (f.exists()) f.delete()
        } catch (_: Throwable) {
        }
    }

    fun loadAll(context: Context): List<DocScanHistoryEntry> = synchronized(lock) {
        loadLocked(context)
    }

    fun saveEntry(
        context: Context,
        bitmap: Bitmap,
        date: String,
        workerName: String,
        ownerName: String,
        columns: List<List<String>>,
        totalKg: Double,
        rawText: String,
        workerRecognized: Boolean,
        workerId: Int? = null,
        ownerId: Int? = null,
        imported: Boolean = false,
        jobType: String? = null,
        calcType: String? = null,
    ): DocScanHistoryEntry = synchronized(lock) {
        val id = "scan_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val imagePath = writeCompressedImage(context, id, bitmap)
        val entry = DocScanHistoryEntry(
            id = id,
            date = date.ifBlank { "1970-01-01" },
            createdAtMs = System.currentTimeMillis(),
            imagePath = imagePath,
            workerName = workerName.trim(),
            ownerName = ownerName.trim(),
            columns = columns,
            totalKg = roundKg(totalKg),
            rawText = rawText,
            workerRecognized = workerRecognized,
            workerId = workerId,
            ownerId = ownerId,
            imported = imported,
            jobType = jobType,
            calcType = calcType,
        )
        val list = loadLocked(context)
        list.add(0, entry)
        if (list.size > MAX_ENTRIES) {
            val overflow = list.subList(MAX_ENTRIES, list.size).toList()
            overflow.forEach { safeDeleteFile(it.imagePath) }
            list.subList(MAX_ENTRIES, list.size).clear()
        }
        saveLocked(context, list)
        entry
    }

    fun updateEntry(
        context: Context,
        entryId: String,
        date: String,
        workerName: String,
        ownerName: String,
        columns: List<List<String>>,
        totalKg: Double,
        workerId: Int? = null,
        ownerId: Int? = null,
        imported: Boolean? = null,
        jobType: String? = null,
        calcType: String? = null,
    ): List<DocScanHistoryEntry> = synchronized(lock) {
        val list = loadLocked(context)
        val idx = list.indexOfFirst { it.id == entryId }
        if (idx >= 0) {
            val old = list[idx]
            list[idx] = old.copy(
                date = date.ifBlank { old.date },
                workerName = workerName.trim(),
                ownerName = ownerName.trim(),
                columns = columns,
                totalKg = roundKg(totalKg),
                workerRecognized = workerName.trim().isNotEmpty(),
                workerId = workerId ?: old.workerId,
                ownerId = ownerId ?: old.ownerId,
                imported = imported ?: old.imported,
                jobType = jobType ?: old.jobType,
                calcType = calcType ?: old.calcType,
            )
            saveLocked(context, list)
        }
        list
    }

    fun markImported(
        context: Context,
        entryId: String,
        workerId: Int? = null,
        ownerId: Int? = null,
        workerName: String? = null,
        ownerName: String? = null,
    ): List<DocScanHistoryEntry> = synchronized(lock) {
        val list = loadLocked(context)
        val idx = list.indexOfFirst { it.id == entryId }
        if (idx >= 0) {
            val old = list[idx]
            list[idx] = old.copy(
                imported = true,
                workerId = workerId ?: old.workerId,
                ownerId = ownerId ?: old.ownerId,
                workerName = workerName?.trim()?.ifEmpty { old.workerName } ?: old.workerName,
                ownerName = ownerName?.trim()?.ifEmpty { old.ownerName } ?: old.ownerName,
                workerRecognized = (workerName?.trim()?.isNotEmpty() == true) || old.workerRecognized,
            )
            saveLocked(context, list)
        }
        list
    }

    fun deleteEntry(context: Context, entryId: String): List<DocScanHistoryEntry> = synchronized(lock) {
        val list = loadLocked(context)
        val target = list.find { it.id == entryId }
        if (target != null) {
            safeDeleteFile(target.imagePath)
            list.removeAll { it.id == entryId }
            saveLocked(context, list)
        }
        list
    }

    fun deleteDate(context: Context, date: String): List<DocScanHistoryEntry> = synchronized(lock) {
        val list = loadLocked(context)
        val toRemove = list.filter { it.date == date }
        if (toRemove.isNotEmpty()) {
            toRemove.forEach { safeDeleteFile(it.imagePath) }
            list.removeAll { it.date == date }
            saveLocked(context, list)
        }
        list
    }

    fun loadBitmap(imagePath: String, maxDim: Int = 1280): Bitmap? {
        if (imagePath.isBlank()) return null
        val file = File(imagePath)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            while (largest / sample > maxDim * 2 && sample < 16) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Throwable) {
            null
        }
    }
}
