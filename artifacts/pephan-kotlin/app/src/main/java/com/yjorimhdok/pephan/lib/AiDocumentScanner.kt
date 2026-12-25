package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlin.math.max
import kotlin.math.min

const val AI_GEMINI_API_KEY_PREF = "pephan_gemini_api_key"
const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
private val FALLBACK_GEMINI_MODELS = listOf(
    "gemini-helium",
    "gemini-flash-latest",
)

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
- Nhận diện kỹ ngày viết tay hoặc in trên phiếu, kể cả viết tắt:
  • Viết tắt ngày-tháng: ví dụ "24-12", "24/12", "ngày 24/12", "24-12" -> tự gắn năm hiện tại thành YYYY-MM-DD.
  • Năm 2 chữ số: ví dụ "24-12-26", "24/12/26" -> hiểu là 2026-12-24.
  • Đầy đủ: ví dụ "24-12-2026", "24/12/2026" -> "2026-12-24".
  • Nếu không có ngày trên phiếu, để "date": "".
- Về tên người làm/chủ vườn: nếu không thấy hoặc không đọc rõ tên trên phiếu, BẮT BUỘC để chuỗi rỗng "", KHÔNG tự bịa tên.
- Nếu phiếu có 1 cột dài hơn 5 số, cứ tách đều theo đúng thứ tự mỗi cột tối đa 5 số (trừ khi ảnh đã chia cột rõ ràng).
- Chỉ trả về JSON hợp lệ theo mẫu sau, không thêm văn bản ngoài JSON:
{
  "date": "YYYY-MM-DD (hoặc chuỗi viết trên phiếu như 24/12, 24-12-2026; để trống nếu không thấy)",
  "workerName": "tên người làm / tốp hái hoặc chuỗi rỗng",
  "ownerName": "tên chủ vườn / chủ làm hoặc chuỗi rỗng",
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

    val initialCandidates = if (model == DEFAULT_GEMINI_MODEL) {
        listOf(model) + FALLBACK_GEMINI_MODELS
    } else {
        listOf(model)
    }
    val tried = linkedSetOf<String>()
    var lastResponse: GeminiRawHttpResponse? = null

    for (candidate in initialCandidates) {
        if (!tried.add(candidate)) continue
        val response = performGeminiVisionRequestWithRetry(
            apiKey = cleanKey,
            imageBase64 = imageBase64,
            mimeType = mimeType,
            prompt = prompt,
            model = candidate,
        )
        lastResponse = response
        if (response.httpCode in 200..299 || !isModelUnavailableError(response)) {
            return@withContext unwrapGeminiResponse(response)
        }
    }

    if (model == DEFAULT_GEMINI_MODEL) {
        val discovered = discoverAvailableGeminiVisionModels(cleanKey)
            .filterNot { it in tried }
            .take(3)
        for (candidate in discovered) {
            tried.add(candidate)
            val response = performGeminiVisionRequestWithRetry(
                apiKey = cleanKey,
                imageBase64 = imageBase64,
                mimeType = mimeType,
                prompt = prompt,
                model = candidate,
            )
            lastResponse = response
            if (response.httpCode in 200..299 || !isModelUnavailableError(response)) {
                return@withContext unwrapGeminiResponse(response)
            }
        }
    }

    unwrapGeminiResponse(
        lastResponse ?: throw IllegalStateException("Không tìm thấy model Gemini khả dụng"),
    )
}

private data class GeminiRawHttpResponse(
    val httpCode: Int,
    val body: String,
)

private fun extractGeminiApiErrorMessage(body: String): String =
    try {
        JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
    } catch (_: Throwable) {
        ""
    }

private fun isModelUnavailableError(response: GeminiRawHttpResponse): Boolean {
    if (response.httpCode == 404) return true
    if (response.httpCode !in 400..499) return false
    val msg = extractGeminiApiErrorMessage(response.body).lowercase()
    return msg.contains("no longer available") ||
        msg.contains("is deprecated") ||
        msg.contains("not found for api version") ||
        msg.contains("not supported for generatecontent") ||
        (msg.contains("model") && msg.contains("not found"))
}

private fun discoverAvailableGeminiVisionModels(apiKey: String): List<String> {
    val endpoint = "https://generativelanguage.googleapis.com/v1beta/models?pageSize=100"
    val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 10_000
        readTimeout = 15_000
        setRequestProperty("Connection", "close")
        setRequestProperty("x-goog-api-key", apiKey)
    }
    return try {
        val code = conn.responseCode
        if (code !in 200..299) return emptyList()
        val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        val models = JSONObject(body).optJSONArray("models") ?: return emptyList()
        val excludedTokens = listOf(
            "embedding", "imagen", "veo", "lyria", "tts", "transcribe",
            "live", "audio", "decision", "genie", "robotics", "computer-use",
            "image", "omni", "aqa", "bison", "gecko", "thinking",
            "gemini-1.0", "gemini-1.5", "gemini-2.0", "gemini-pro-vision",
        )
        val candidates = mutableListOf<String>()
        for (i in 0 until models.length()) {
            val item = models.optJSONObject(i) ?: continue
            val methods = item.optJSONArray("supportedGenerationMethods") ?: continue
            var supportsGenerate = false
            for (j in 0 until methods.length()) {
                if (methods.optString(j) == "generateContent") {
                    supportsGenerate = true
                    break
                }
            }
            if (!supportsGenerate) continue
            val name = item.optString("name").removePrefix("models/").trim()
            val lower = name.lowercase()
            if (!lower.startsWith("gemini-")) continue
            if (excludedTokens.any { lower.contains(it) }) continue
            candidates.add(name)
        }
        candidates.sortedWith(
            compareBy<String>(
                {
                    val l = it.lowercase()
                    when {
                        l.contains("flash-lite") -> 0
                        l.contains("helium") -> 1
                        l.contains("flash") -> 2
                        else -> 3
                    }
                },
                { if (it.lowercase().contains("preview") || it.lowercase().contains("exp")) 1 else 0 },
                { -it.length },
            ).thenByDescending { it },
        )
    } catch (_: Throwable) {
        emptyList()
    } finally {
        conn.disconnect()
    }
}

private suspend fun performGeminiVisionRequestWithRetry(
    apiKey: String,
    imageBase64: String,
    mimeType: String,
    prompt: String,
    model: String,
): GeminiRawHttpResponse {
    var attempt = 0
    while (true) {
        try {
            return performGeminiVisionRequest(
                apiKey = apiKey,
                imageBase64 = imageBase64,
                mimeType = mimeType,
                prompt = prompt,
                model = model,
            )
        } catch (e: UnknownHostException) {
            if (attempt == 0) {
                attempt++
                delay(600L)
                continue
            }
            throw IllegalStateException("SCAN_NO_INTERNET", e)
        } catch (e: SocketTimeoutException) {
            if (attempt == 0) {
                attempt++
                delay(600L)
                continue
            }
            throw IllegalStateException("SCAN_NETWORK_TIMEOUT", e)
        } catch (e: ConnectException) {
            throw IllegalStateException("SCAN_NO_INTERNET", e)
        } catch (e: SSLException) {
            throw IllegalStateException("SCAN_NETWORK_ERROR", e)
        } catch (e: IOException) {
            val msg = e.message.orEmpty().lowercase()
            val code = if (msg.contains("unable to resolve host") || msg.contains("no address associated") || msg.contains("network is unreachable")) {
                "SCAN_NO_INTERNET"
            } else {
                "SCAN_NETWORK_ERROR"
            }
            throw IllegalStateException(code, e)
        }
    }
}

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
        setRequestProperty("Connection", "close")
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
            JSONObject().put("responseMimeType", "application/json"),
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
        val apiMsg = extractGeminiApiErrorMessage(response.body)
        val lower = apiMsg.lowercase()
        val message = when {
            response.httpCode == 401 || response.httpCode == 403 ||
                (response.httpCode == 400 && (lower.contains("api key") || lower.contains("api_key"))) ->
                "API key không hợp lệ hoặc chưa được cấp quyền"
            response.httpCode == 429 ->
                "Đã vượt giới hạn lượt gọi API, vui lòng thử lại sau"
            apiMsg.isNotEmpty() -> apiMsg.take(160)
            else -> "Lỗi kết nối AI (HTTP ${response.httpCode})"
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

private fun isValidCalendarYmd(year: Int, month: Int, day: Int): Boolean {
    if (year !in 2000..2100 || month !in 1..12 || day !in 1..31) return false
    return try {
        val cal = java.util.Calendar.getInstance().apply {
            isLenient = false
            set(year, month - 1, day)
        }
        cal.get(java.util.Calendar.YEAR) == year &&
            cal.get(java.util.Calendar.MONTH) == month - 1 &&
            cal.get(java.util.Calendar.DAY_OF_MONTH) == day
    } catch (_: Throwable) {
        false
    }
}

private fun formatYmd(year: Int, month: Int, day: Int): String =
    String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month, day)

/**
 * Parses Vietnamese handwritten/printed scan dates:
 * - Full ISO: 2026-12-24, 2026/12/24
 * - Full DMY: 24-12-2026, 24/12/2026, 24.12.2026
 * - Short year: 24-12-26, 24/12/26
 * - Abbreviated DM: 24-12, 24/12, "ngày 24/12", "ngày 24-12", "24 tháng 12"
 * When scanning free-form `rawText`, dot-separated pairs like "12.5" are ignored
 * so decimal kg weights are never misinterpreted as dates.
 */
fun parseVietnameseScanDate(rawDate: String?, rawText: String = ""): String? {
    val nowYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)

    fun tryParseFrom(input: String, allowDotShort: Boolean): String? {
        val cleaned = input
            .trim()
            .replace(Regex("\\bng[aàáảãạ]y\\s*", RegexOption.IGNORE_CASE), "ngày ")
            .replace(Regex("[|!]"), "/")
        if (cleaned.isEmpty()) return null

        val patterns = mutableListOf(
            Regex("\\b(\\d{4})[/\\-.](\\d{1,2})[/\\-.](\\d{1,2})\\b") to "ymd",
            Regex("\\b(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})\\b") to "dmy",
            Regex("\\b(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{2})\\b") to "dmy",
            Regex("ngày\\s*(\\d{1,2})\\s*tháng\\s*(\\d{1,2})(?:[ \\t]*năm[ \\t]*(\\d{2,4}))?", RegexOption.IGNORE_CASE) to "dmy",
            Regex("ngày[ \\t]*(\\d{1,2})[ \\t]*[/\\-.][ \\t]*(\\d{1,2})(?:[ \\t]*[/\\-.][ \\t]*(\\d{2,4}))?", RegexOption.IGNORE_CASE) to "dmy",
            Regex("\\b(\\d{1,2})[/\\-](\\d{1,2})\\b") to "dmy",
        )
        if (allowDotShort) {
            patterns.add(Regex("\\b(\\d{1,2})\\.(\\d{1,2})\\b") to "dmy")
        }

        for ((re, order) in patterns) {
            for (m in re.findAll(cleaned)) {
                val day: Int
                val month: Int
                var year = nowYear
                if (order == "ymd") {
                    year = m.groupValues[1].toIntOrNull() ?: continue
                    month = m.groupValues[2].toIntOrNull() ?: continue
                    day = m.groupValues[3].toIntOrNull() ?: continue
                } else {
                    day = m.groupValues[1].toIntOrNull() ?: continue
                    month = m.groupValues[2].toIntOrNull() ?: continue
                    val rawYear = m.groupValues.getOrNull(3).orEmpty()
                    if (rawYear.isNotEmpty()) {
                        val y = rawYear.toIntOrNull() ?: continue
                        year = if (y < 100) 2000 + y else y
                    }
                }
                if (isValidCalendarYmd(year, month, day)) {
                    return formatYmd(year, month, day)
                }
            }
        }
        return null
    }

    if (!rawDate.isNullOrBlank()) {
        tryParseFrom(rawDate, allowDotShort = true)?.let { return it }
    }
    if (rawText.isNotBlank()) {
        tryParseFrom(rawText, allowDotShort = false)?.let { return it }
    }
    return null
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
            val rawTextField = obj.optString("rawText").trim()
            val normalizedDate = parseVietnameseScanDate(rawDate, rawTextField)
                ?: fallbackDate.takeIf { it.isNotEmpty() }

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

            val rawPreview = rawTextField.ifEmpty {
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

    val directDate = parseVietnameseScanDate(null, text) ?: fallbackDate
    return parseDocumentOcrText(
        text = text,
        workers = workers,
        gardenOwners = gardenOwners,
        fallbackWorkerId = fallbackWorkerId,
        fallbackOwnerId = fallbackOwnerId,
        fallbackDate = directDate,
    )
}
