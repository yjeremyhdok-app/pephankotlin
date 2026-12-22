package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.min

const val AI_GEMINI_API_KEY_PREF = "pephan_gemini_api_key"
const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
private const val FALLBACK_GEMINI_MODEL = "gemini-2.0-flash"

fun getSavedGeminiApiKey(prefs: SharedPreferences): String =
    try {
        prefs.getString(AI_GEMINI_API_KEY_PREF, "").orEmpty().trim()
    } catch (_: Throwable) {
        ""
    }

fun hasGeminiApiKey(prefs: SharedPreferences): Boolean =
    getSavedGeminiApiKey(prefs).isNotEmpty()

fun saveGeminiApiKey(prefs: SharedPreferences, apiKey: String) {
    val clean = apiKey.trim()
    prefs.edit().apply {
        if (clean.isEmpty()) remove(AI_GEMINI_API_KEY_PREF)
        else putString(AI_GEMINI_API_KEY_PREF, clean)
    }.apply()
}

private const val DOC_SYNC_AI_PROMPT = """Bạn là trợ lý OCR chuyên đọc phiếu cân thu hoạch nông sản (cà phê, tiêu, điều...) viết tay hoặc in tại Việt Nam.
Hãy đọc thật chính xác toàn bộ bảng số cân (kg), ngày tháng và tên người làm/chủ vườn trong ảnh.

Quy tắc bắt buộc:
- Chỉ lấy các số cân (kg) hợp lệ (có thể có số thập phân như 95.5 hoặc 12,5). Dùng dấu chấm cho số thập phân trong JSON.
- Đọc theo từng cột từ trái sang phải, trong mỗi cột từ trên xuống dưới.
- Không đưa dòng Tổng / Cộng / Thành tiền / Số bao / Giá tiền / Ngày tháng / SĐT vào mảng columns.
- Nếu phiếu có 1 cột dài hơn 5 số, cứ tách đều theo đúng thứ tự mỗi cột tối đa 5 số (trừ khi ảnh đã chia cột rõ ràng).
- Chỉ trả về JSON hợp lệ theo mẫu sau, không thêm văn bản ngoài JSON:
{
  "date": "YYYY-MM-DD hoặc chuỗi rỗng nếu không thấy ngày",
  "workerName": "tên người làm / tốp hái hoặc chuỗi rỗng",
  "ownerName": "tên chủ vườn hoặc chuỗi rỗng",
  "columns": [[95, 92, 96], [91, 97]],
  "rawText": "nội dung chữ và số đọc được trên phiếu"
}"""

fun compressBitmapForGemini(bitmap: Bitmap, maxDim: Int = 1400): Pair<String, String> {
    val maxSide = max(bitmap.width, bitmap.height)
    val scaled = if (maxSide > maxDim && maxSide > 0) {
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val w = max(1, (bitmap.width * ratio).toInt())
        val h = max(1, (bitmap.height * ratio).toInt())
        Bitmap.createScaledBitmap(bitmap, w, h, true)
    } else {
        bitmap
    }
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
    if (scaled !== bitmap) {
        scaled.recycle()
    }
    val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    return base64 to "image/jpeg"
}

suspend fun callGeminiVision(
    apiKey: String,
    imageBase64: String,
    mimeType: String,
    prompt: String,
    model: String = DEFAULT_GEMINI_MODEL,
): String = withContext(Dispatchers.IO) {
    val cleanKey = apiKey.trim()
    require(cleanKey.isNotEmpty()) { "Chưa có API key Gemini" }

    val firstAttempt = performGeminiVisionRequest(
        apiKey = cleanKey,
        imageBase64 = imageBase64,
        mimeType = mimeType,
        prompt = prompt,
        model = model,
    )
    if (firstAttempt.httpCode == 404 && model == DEFAULT_GEMINI_MODEL) {
        val fallbackAttempt = performGeminiVisionRequest(
            apiKey = cleanKey,
            imageBase64 = imageBase64,
            mimeType = mimeType,
            prompt = prompt,
            model = FALLBACK_GEMINI_MODEL,
        )
        return@withContext unwrapGeminiResponse(fallbackAttempt)
    }
    unwrapGeminiResponse(firstAttempt)
}

private data class GeminiRawHttpResponse(
    val httpCode: Int,
    val body: String,
)

private fun performGeminiVisionRequest(
    apiKey: String,
    imageBase64: String,
    mimeType: String,
    prompt: String,
    model: String,
): GeminiRawHttpResponse {
    val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
    val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 15_000
        readTimeout = 45_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        setRequestProperty("x-goog-api-key", apiKey)
    }

    val payload = JSONObject().apply {
        put(
            "contents",
            JSONArray().put(
                JSONObject().put(
                    "parts",
                    JSONArray()
                        .put(JSONObject().put("text", prompt))
                        .put(
                            JSONObject().put(
                                "inline_data",
                                JSONObject()
                                    .put("mime_type", mimeType)
                                    .put("data", imageBase64),
                            ),
                        ),
                ),
            ),
        )
        put(
            "generationConfig",
            JSONObject()
                .put("temperature", 0.1)
                .put("responseMimeType", "application/json"),
        )
    }

    return try {
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(payload.toString())
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = if (stream != null) {
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        } else {
            ""
        }
        GeminiRawHttpResponse(httpCode = code, body = body)
    } finally {
        conn.disconnect()
    }
}

private fun unwrapGeminiResponse(response: GeminiRawHttpResponse): String {
    if (response.httpCode !in 200..299) {
        val apiMsg = try {
            JSONObject(response.body).optJSONObject("error")?.optString("message").orEmpty()
        } catch (_: Throwable) {
            ""
        }
        val message = when (response.httpCode) {
            400, 401, 403 -> "API key không hợp lệ hoặc chưa được cấp quyền"
            429 -> "Đã vượt giới hạn lượt gọi API, vui lòng thử lại sau"
            else -> if (apiMsg.isNotEmpty()) apiMsg.take(140) else "Lỗi kết nối AI (HTTP ${response.httpCode})"
        }
        throw IllegalStateException(message)
    }

    val root = JSONObject(response.body)
    val candidates = root.optJSONArray("candidates")
    val firstCandidate = candidates?.optJSONObject(0)
    val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")
    val sb = StringBuilder()
    if (parts != null) {
        for (i in 0 until parts.length()) {
            val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
            if (partText.isNotEmpty()) {
                if (sb.isNotEmpty()) sb.append('\n')
                sb.append(partText)
            }
        }
    }
    val text = sb.toString().trim()
    if (text.isEmpty()) {
        throw IllegalStateException("AI không trả về dữ liệu đọc được")
    }
    return text
}

suspend fun scanDocumentWithGemini(
    prefs: SharedPreferences,
    bitmap: Bitmap,
    onProgress: (Int) -> Unit = {},
): String {
    val apiKey = getSavedGeminiApiKey(prefs)
    require(apiKey.isNotEmpty()) { "MISSING_API_KEY" }

    onProgress(20)
    val (base64, mimeType) = withContext(Dispatchers.Default) {
        compressBitmapForGemini(bitmap, maxDim = 1400)
    }
    onProgress(48)
    val raw = callGeminiVision(
        apiKey = apiKey,
        imageBase64 = base64,
        mimeType = mimeType,
        prompt = DOC_SYNC_AI_PROMPT,
    )
    onProgress(92)
    return raw
}

private fun extractJsonObjectText(raw: String): String? {
    val stripped = raw
        .replace(Regex("```json\\s*", RegexOption.IGNORE_CASE), "")
        .replace("```", "")
        .trim()
    val start = stripped.indexOf('{')
    val end = stripped.lastIndexOf('}')
    if (start < 0 || end <= start) return null
    return stripped.substring(start, end + 1)
}

private fun formatDocNumberCell(value: Double): String {
    val rounded = roundKg(value)
    return if (rounded == rounded.toLong().toDouble()) {
        rounded.toLong().toString()
    } else {
        rounded.toString().trimEnd('0').trimEnd('.')
    }
}

private fun padDocCol(items: List<String>): List<String> {
    val out = items.take(DOC_ROWS_PER_COL).toMutableList()
    while (out.size < DOC_ROWS_PER_COL) out.add("")
    return out
}

fun parseAiDocumentOrOcrText(
    text: String,
    workers: List<LocalWorker>,
    gardenOwners: List<LocalGardenOwner>,
    fallbackWorkerId: Int? = null,
    fallbackOwnerId: Int? = null,
    fallbackDate: String = "",
): ParsedDocumentResult {
    val jsonStr = extractJsonObjectText(text)
    if (jsonStr != null) {
        try {
            val obj = JSONObject(jsonStr)
            val rawDate = obj.optString("date").trim()
            val normalizedDate = when {
                Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(rawDate) -> rawDate
                rawDate.isNotEmpty() -> extractDateFromOcrText(rawDate)
                else -> null
            } ?: fallbackDate.takeIf { it.isNotEmpty() }

            val rawWorkerName = obj.optString("workerName").trim()
            val rawOwnerName = obj.optString("ownerName").trim()
            val matchedWorker = if (rawWorkerName.isNotEmpty()) {
                findBestLocalWorkerMatch(rawWorkerName, workers)
            } else null
            val matchedOwner = if (rawOwnerName.isNotEmpty()) {
                findBestLocalOwnerMatch(rawOwnerName, gardenOwners)
            } else null

            val resolvedWorkerId = matchedWorker?.id ?: fallbackWorkerId
            val resolvedWorkerName = rawWorkerName.ifEmpty {
                workers.find { it.id == resolvedWorkerId }?.name.orEmpty()
            }
            val resolvedOwnerId = matchedOwner?.id ?: fallbackOwnerId ?: gardenOwners.firstOrNull()?.id
            val resolvedOwnerName = rawOwnerName.ifEmpty {
                gardenOwners.find { it.id == resolvedOwnerId }?.name.orEmpty()
            }

            val colsJson = obj.optJSONArray("columns")
            val parsedColumns = mutableListOf<List<String>>()
            if (colsJson != null) {
                for (c in 0 until colsJson.length()) {
                    val colArr = colsJson.optJSONArray(c) ?: continue
                    val nums = mutableListOf<String>()
                    for (r in 0 until colArr.length()) {
                        val rawItem = colArr.opt(r) ?: continue
                        val d = when (rawItem) {
                            is Number -> rawItem.toDouble()
                            is String -> rawItem.trim().replace(",", ".").toDoubleOrNull()
                            else -> null
                        }
                        if (d != null && d.isFinite() && d > 0.0) {
                            nums.add(formatDocNumberCell(d))
                        }
                    }
                    if (nums.isEmpty()) continue
                    var idx = 0
                    while (idx < nums.size) {
                        val end = min(idx + DOC_ROWS_PER_COL, nums.size)
                        parsedColumns.add(padDocCol(nums.subList(idx, end)))
                        idx = end
                    }
                }
            }

            val rawPreview = obj.optString("rawText").trim().ifEmpty {
                parsedColumns.mapIndexed { idx, col ->
                    "Cột ${idx + 1}: " + col.filter { it.isNotEmpty() }.joinToString("  ")
                }.joinToString("\n")
            }

            if (parsedColumns.isNotEmpty()) {
                return ParsedDocumentResult(
                    date = normalizedDate,
                    workerName = resolvedWorkerName,
                    matchedWorkerId = resolvedWorkerId,
                    ownerName = resolvedOwnerName,
                    matchedOwnerId = resolvedOwnerId,
                    columns = parsedColumns,
                    rawText = rawPreview,
                )
            }

            if (rawPreview.isNotEmpty()) {
                return parseDocumentOcrText(
                    text = rawPreview,
                    workers = workers,
                    gardenOwners = gardenOwners,
                    fallbackWorkerId = resolvedWorkerId,
                    fallbackOwnerId = resolvedOwnerId,
                    fallbackDate = normalizedDate.orEmpty(),
                )
            }
        } catch (_: Throwable) {
            // Fall through to plain-text parser
        }
    }

    return parseDocumentOcrText(
        text = text,
        workers = workers,
        gardenOwners = gardenOwners,
        fallbackWorkerId = fallbackWorkerId,
        fallbackOwnerId = fallbackOwnerId,
        fallbackDate = fallbackDate,
    )
}
