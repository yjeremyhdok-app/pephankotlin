package com.yjorimhdok.pephan.lib

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/doc-ocr.ts
 * (Giữ nguyên toàn bộ parser OCR tiếng Việt + preprocessor ảnh grayscale/contrast stretch;
 * phần engine nhận dạng text chạy qua callback/MLKit hoặc Tesseract Android khi gắn SDK.)
 */
const val DOC_ROWS_PER_COL = 5

data class ParsedDocumentResult(
    val date: String?,
    val workerName: String,
    val matchedWorkerId: Int?,
    val ownerName: String,
    val matchedOwnerId: Int?,
    /** Grid columns — every column has exactly DOC_ROWS_PER_COL (5) string entries */
    val columns: List<List<String>>,
    val rawText: String,
)

private fun padColumnToFive(col: List<String>): List<String> {
    val out = col.take(DOC_ROWS_PER_COL).toMutableList()
    while (out.size < DOC_ROWS_PER_COL) out.add("")
    return out
}

fun extractDateFromOcrText(text: String): String? {
    val normalized = text
        .replace(Regex("\\bng[aàáảãạ]y\\s*", RegexOption.IGNORE_CASE), "ngày ")
        .replace(Regex("[|!]"), "/")

    val nowYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)

    val patterns = listOf(
        Regex("\\b(\\d{4})[/\\-.](\\d{1,2})[/\\-.](\\d{1,2})\\b") to "ymd",
        Regex("\\b(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})\\b") to "dmy",
        Regex("\\b(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{2})\\b") to "dmy",
        Regex("ngày\\s*(\\d{1,2})\\s*tháng\\s*(\\d{1,2})(?:\\s*năm\\s*(\\d{2,4}))?", RegexOption.IGNORE_CASE) to "dmy",
        Regex("ngày\\s*(\\d{1,2})[/\\-.\\s]+(\\d{1,2})(?:[/\\-.\\s]+(\\d{2,4}))?", RegexOption.IGNORE_CASE) to "dmy",
        Regex("\\b(\\d{1,2})[/\\-.](\\d{1,2})\\b") to "dmy",
    )

    for ((re, order) in patterns) {
        val m = re.find(normalized) ?: continue
        val day: Int
        val month: Int
        var year = nowYear

        if (order == "ymd") {
            year = m.groupValues[1].toIntOrNull() ?: 0
            month = m.groupValues[2].toIntOrNull() ?: 0
            day = m.groupValues[3].toIntOrNull() ?: 0
        } else {
            day = m.groupValues[1].toIntOrNull() ?: 0
            month = m.groupValues[2].toIntOrNull() ?: 0
            val rawYear = m.groupValues.getOrNull(3).orEmpty()
            if (rawYear.isNotEmpty()) {
                val y = rawYear.toIntOrNull() ?: 0
                year = if (y < 100) 2000 + y else y
            }
        }

        if (day in 1..31 && month in 1..12 && year in 2000..2100) {
            return String.format("%04d-%02d-%02d", year, month, day)
        }
    }
    return null
}

private fun stripDateTokensFromLine(line: String): String =
    line
        .replace(Regex("\\b\\d{4}[/\\-.]\\d{1,2}[/\\-.]\\d{1,2}\\b"), " ")
        .replace(Regex("\\b\\d{1,2}[/\\-.]\\d{1,2}[/\\-.]\\d{2,4}\\b"), " ")
        .replace(Regex("ngày\\s*\\d{1,2}\\s*tháng\\s*\\d{1,2}(?:\\s*năm\\s*\\d{2,4})?", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("ngày\\s*\\d{1,2}[/\\-.\\s]+\\d{1,2}(?:[/\\-.\\s]+\\d{2,4})?", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("\\b\\d{1,2}[/\\-.]\\d{1,2}\\b"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

private fun extractNumbersFromLine(line: String): List<Double> {
    val folded = foldDiacritics(line)
    if (Regex("\\b(tong|total|cong|sum|bao|ngay|nam|thang|sdt|dt|gia|tien|vnd)\\b").containsMatchIn(folded)) {
        if (!Regex("^cot\\s*\\d+\\s*[:.]").containsMatchIn(folded)) return emptyList()
    }

    var working = stripDateTokensFromLine(line)
    working = working.replace(Regex("^\\s*c[oộô]t\\s*\\d+\\s*[:.\\-)]?\\s*", RegexOption.IGNORE_CASE), " ")
    working = working.replace(Regex("=\\s*\\d+(?:[.,]\\d+)?\\s*(?:kg)?\\s*$", RegexOption.IGNORE_CASE), " ")
    working = working.replace(Regex("kg", RegexOption.IGNORE_CASE), " ")

    val matches = Regex("\\d+(?:[.,]\\d{1,2})?").findAll(working).map { it.value }.toList()
    if (matches.isEmpty()) return emptyList()

    val nums = mutableListOf<Double>()
    for (tok in matches) {
        val raw = tok.replace(",", ".").toDoubleOrNull() ?: continue
        val valKg = roundKg(raw)
        if (valKg.isFinite() && valKg > 0.0 && valKg <= 999.0) {
            nums.add(valKg)
        }
    }
    return nums
}

private fun detectLabelValue(lines: List<String>, labelRegex: Regex): String {
    for (line in lines) {
        val m = labelRegex.find(line) ?: continue
        val captured = m.groupValues.getOrNull(1).orEmpty()
        if (captured.isNotEmpty()) {
            val candidate = stripDateTokensFromLine(captured)
                .replace(Regex("[:\\-–—_=|]+"), " ")
                .replace(Regex("\\d+"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (candidate.length >= 2) return candidate
        }
    }
    return ""
}

private fun cleanCandidateName(line: String): String =
    stripDateTokensFromLine(line)
        .replace(Regex("\\b(ten|nguoi\\s*lam|top\\s*hai|top|chu\\s*vuon|chu|ngay|cot|tong|cong|kg|bao)\\b", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("[:\\-–—_=|.,;()\\[\\]]+"), " ")
        .replace(Regex("\\d+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

private fun <T> findMentionedEntity(
    text: String,
    entities: List<T>,
    nameOf: (T) -> String,
    exactMatcher: (String, List<T>) -> T?,
): T? {
    val foldedText = " ${foldDiacritics(text)} "
    if (foldedText.trim().isEmpty()) return null

    val sorted = entities.sortedByDescending { nameOf(it).length }
    for (e in sorted) {
        val fn = foldDiacritics(nameOf(e))
        if (fn.length >= 2 && foldedText.contains(" $fn ")) return e
    }
    for (line in text.split(Regex("\\r?\\n"))) {
        val cleaned = cleanCandidateName(line)
        if (cleaned.length >= 2) {
            exactMatcher(cleaned, entities)?.let { return it }
        }
    }
    return null
}

fun parseDocumentOcrText(
    text: String,
    workers: List<LocalWorker>,
    gardenOwners: List<LocalGardenOwner>,
    fallbackWorkerId: Int? = null,
    fallbackOwnerId: Int? = null,
    fallbackDate: String? = null,
): ParsedDocumentResult {
    val rawLines = text.split(Regex("\\r?\\n")).map { it.trim() }.filter { it.isNotEmpty() }
    val detectedDate = extractDateFromOcrText(text) ?: fallbackDate

    // 1) Detect garden owner
    val labeledOwner = detectLabelValue(
        rawLines,
        Regex("^(?:chủ\\s*vườn|chu\\s*vuon|chủ|chu)\\s*[:\\-]\\s*(.+)$", RegexOption.IGNORE_CASE),
    )
    var matchedOwner = if (labeledOwner.isNotEmpty()) findBestLocalOwnerMatch(labeledOwner, gardenOwners) else null
    if (matchedOwner == null) {
        matchedOwner = findMentionedEntity(text, gardenOwners, { it.name }, ::findBestLocalOwnerMatch)
    }
    val ownerName = labeledOwner.ifEmpty {
        matchedOwner?.name ?: fallbackOwnerId?.let { id -> gardenOwners.find { it.id == id }?.name }.orEmpty()
    }

    // 2) Detect worker
    val labeledWorker = detectLabelValue(
        rawLines,
        Regex("^(?:tên|ten|người\\s*làm|nguoi\\s*lam|tốp\\s*hái|top\\s*hai|tốp|top|nhân\\s*công|nhan\\s*cong)\\s*[:\\-]\\s*(.+)$", RegexOption.IGNORE_CASE),
    )
    var matchedWorker = if (labeledWorker.isNotEmpty()) guessLocalWorkerMatch(labeledWorker, workers) else null
    if (matchedWorker == null) {
        matchedWorker = findMentionedEntity(text, workers, { it.name }, ::findBestLocalWorkerMatch)
    }

    var fallbackHeaderName = ""
    if (labeledWorker.isEmpty() && matchedWorker == null) {
        for (line in rawLines.take(6)) {
            val folded = foldDiacritics(line)
            if (Regex("\\b(cot|tong|cong|chu\\s*vuon|bao|ngay|bang|phieu|so\\s*kg)\\b").containsMatchIn(folded)) continue
            if (Regex("\\d{2,}").containsMatchIn(line.replace(Regex("\\d{1,2}[/\\-.]\\d{1,2}(?:[/\\-.]\\d{2,4})?"), ""))) continue
            val cleaned = cleanCandidateName(line)
            if (cleaned.length >= 2 && Regex("[a-zA-ZÀ-ỹ]{2,}").containsMatchIn(cleaned)) {
                fallbackHeaderName = cleaned
                matchedWorker = guessLocalWorkerMatch(cleaned, workers)
                break
            }
        }
    }

    val workerName = matchedWorker?.name
        ?: labeledWorker.ifEmpty {
            fallbackHeaderName.ifEmpty {
                fallbackWorkerId?.let { id -> workers.find { it.id == id }?.name }.orEmpty()
            }
        }

    // 3) Extract numeric groups
    val rowArrays = mutableListOf<List<Double>>()
    var hasExplicitColRows = false
    for (line in rawLines) {
        val folded = foldDiacritics(line)
        if (Regex("^cot\\s*\\d+\\s*[:.]").containsMatchIn(folded)) {
            val nums = extractNumbersFromLine(line)
            if (nums.isNotEmpty()) {
                rowArrays.add(nums)
                hasExplicitColRows = true
            }
            continue
        }
        val nums = extractNumbersFromLine(line)
        if (nums.isNotEmpty()) rowArrays.add(nums)
    }

    val columns = mutableListOf<List<String>>()
    if (hasExplicitColRows) {
        for (row in rowArrays) {
            for (i in row.indices step DOC_ROWS_PER_COL) {
                val slice = row.subList(i, min(row.size, i + DOC_ROWS_PER_COL)).map(::formatCleanNumber)
                columns.add(padColumnToFive(slice))
            }
        }
    } else {
        val multiNumRows = rowArrays.filter { it.size in 2..6 }
        val hasLeadingMultiCols =
            rowArrays.size in 2..DOC_ROWS_PER_COL &&
                rowArrays[0].size in 2..6 &&
                rowArrays[1].size >= 2 &&
                rowArrays.indices.all { idx -> idx == 0 || rowArrays[idx].size <= rowArrays[idx - 1].size }
        val looksLikeTable = hasLeadingMultiCols || (
            multiNumRows.size in 2..DOC_ROWS_PER_COL &&
                rowArrays.size <= DOC_ROWS_PER_COL + 1 &&
                multiNumRows.size >= ceil(rowArrays.size * 0.6).toInt()
            )

        if (looksLikeTable) {
            val maxCols = rowArrays.maxOf { it.size }
            for (c in 0 until maxCols) {
                val colVals = mutableListOf<String>()
                for (r in rowArrays.indices) {
                    if (colVals.size >= DOC_ROWS_PER_COL) break
                    val v = rowArrays[r].getOrNull(c) ?: continue
                    colVals.add(formatCleanNumber(v))
                }
                if (colVals.any { it.isNotEmpty() }) {
                    columns.add(padColumnToFive(colVals))
                }
            }
        } else {
            val flat = rowArrays.flatten()
            for (i in flat.indices step DOC_ROWS_PER_COL) {
                val slice = flat.subList(i, min(flat.size, i + DOC_ROWS_PER_COL)).map(::formatCleanNumber)
                columns.add(padColumnToFive(slice))
            }
        }
    }

    if (columns.isEmpty()) {
        columns.add(List(DOC_ROWS_PER_COL) { "" })
    }

    return ParsedDocumentResult(
        date = detectedDate,
        workerName = workerName,
        matchedWorkerId = matchedWorker?.id ?: fallbackWorkerId,
        ownerName = ownerName,
        matchedOwnerId = matchedOwner?.id ?: fallbackOwnerId,
        columns = columns,
        rawText = text,
    )
}

private fun formatCleanNumber(v: Double): String =
    if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()

/**
 * Preprocess Bitmap for better OCR contrast on paper sheets (grayscale + percentile contrast stretch).
 */
fun preprocessBitmapForOcr(source: Bitmap): Bitmap {
    val maxSide = max(source.width, max(source.height, 1))
    val scale = when {
        maxSide > 1800 -> 1800f / maxSide
        maxSide < 900 -> 1200f / maxSide
        else -> 1f
    }
    val w = max(1, (source.width * scale).roundToInt())
    val h = max(1, (source.height * scale).roundToInt())

    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    canvas.drawColor(Color.WHITE)
    val scaled = Bitmap.createScaledBitmap(source, w, h, true)
    canvas.drawBitmap(scaled, 0f, 0f, null)
    if (scaled !== source) scaled.recycle()

    val pixels = IntArray(w * h)
    out.getPixels(pixels, 0, w, 0, 0, w, h)
    val hist = IntArray(256)
    val gray = IntArray(w * h)

    for (p in pixels.indices) {
        val c = pixels[p]
        val lum = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c))
            .roundToInt().coerceIn(0, 255)
        gray[p] = lum
        hist[lum]++
    }

    val total = w * h
    val lowCut = (total * 0.03).toInt()
    val highCut = (total * 0.97).toInt()
    var acc = 0
    var minV = 0
    var maxV = 255
    for (v in 0..255) {
        acc += hist[v]
        if (acc >= lowCut) {
            minV = v
            break
        }
    }
    acc = 0
    for (v in 0..255) {
        acc += hist[v]
        if (acc >= highCut) {
            maxV = v
            break
        }
    }
    val range = max(20, maxV - minV)

    for (p in pixels.indices) {
        val stretched = (((gray[p] - minV).toFloat() / range) * 255f).roundToInt().coerceIn(0, 255)
        pixels[p] = Color.rgb(stretched, stretched, stretched)
    }
    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out
}

fun stringColumnsToNumeric(columns: List<List<String>>): List<List<Double>> =
    columns.map { col ->
        col.mapNotNull { s ->
            val v = s.replace(",", ".").toDoubleOrNull() ?: return@mapNotNull null
            val r = roundKg(v)
            if (r.isFinite() && r > 0.0) r else null
        }
    }.filter { it.isNotEmpty() }
