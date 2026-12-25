package com.yjorimhdok.pephan.pages

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.components.AiApiSetupDialog
import com.yjorimhdok.pephan.components.ApiSetupGearButton
import com.yjorimhdok.pephan.components.ui.CornerNookDatePicker
import com.yjorimhdok.pephan.components.ui.formatDisplayDate
import com.yjorimhdok.pephan.components.ui.getLocalTodayYmd
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.JOB_TYPES
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.LocalWorker
import com.yjorimhdok.pephan.lib.RecordInput
import com.yjorimhdok.pephan.lib.hasGeminiApiKey
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/scan.tsx
 *
 * Bảo mật: Không nhúng API key Gemini/DeepSeek trong mã client Android.
 * Host app truyền callback `onScanWithAi` gọi tới proxy backend của bạn.
 */
private const val SCAN_DEFAULT_COLS = 2

enum class ScanStep { Capture, Processing, Review, Done }
enum class ScanCaptureMode { Camera, Gallery }
enum class ScanAiMethod { Gemini, DeepSeek }

data class ScanRow(
    val id: String,
    val rawName: String,
    val workerId: Int?,
    val kgs: List<String>,
    val isNewWorker: Boolean,
)

data class ScanState(
    val date: String,
    val rows: List<ScanRow>,
    val numCols: Int,
)

data class ScanAiResultRow(
    val name: String,
    val numbers: List<Double>,
)

data class ScanAiParsedResponse(
    val date: String? = null,
    val rows: List<ScanAiResultRow> = emptyList(),
)

private const val SCAN_AI_PROMPT = """Đây là ảnh phiếu ghi công thu hoạch viết tay. Hãy đọc và trích xuất thông tin.

Phiếu thường có 2 dạng:
1. Một tên ở đầu, sau đó nhiều hàng số (mỗi hàng là một lần cân riêng cho người đó)
   Ví dụ: "Rim 20/11" rồi bên dưới có: "95 92", "96 91", "97 97"...
2. Mỗi hàng có tên + số liền nhau: "An 95 92", "Bình 96 91"...

Trả về JSON (chỉ JSON, không có gì thêm):
{
  "date": "DD/MM hoặc DD/MM/YYYY (để trống nếu không có)",
  "rows": [
    { "name": "tên người (để trống nếu cùng người dòng trên)", "numbers": [số1, số2, ...] }
  ]
}

Với dạng 1, mỗi hàng số là một row riêng, và name của tất cả các row đó là tên ở đầu phiếu.
Với số bị viết tắt hoặc khó đọc, hãy đoán hợp lý nhất.
Chỉ trả về JSON."""

private fun newScanRowId(): String = UUID.randomUUID().toString().take(10)

private fun normVietnamese(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .replace('đ', 'd')
        .replace('Đ', 'D')
        .lowercase(Locale.ROOT)
        .trim()

private fun extractScanDateFromText(text: String): String? {
    val cleaned = text.replace(Regex("[|!lI]"), "/")
    val patterns = listOf(
        Regex("(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})"),
        Regex("ngày\\s*(\\d{1,2})[/\\-. ]+(\\d{1,2})", RegexOption.IGNORE_CASE),
        Regex("(\\d{1,2})[/\\-.](\\d{1,2})"),
        Regex("(\\d{1,2})\\s+(\\d{1,2})\\s*$", RegexOption.MULTILINE),
    )
    val nowYear = Calendar.getInstance().get(Calendar.YEAR)
    for (pat in patterns) {
        val m = pat.find(cleaned) ?: continue
        val day = m.groupValues.getOrNull(1)?.toIntOrNull() ?: continue
        val month = m.groupValues.getOrNull(2)?.toIntOrNull() ?: continue
        val year = m.groupValues.getOrNull(3)?.takeIf { it.isNotEmpty() }?.toIntOrNull() ?: nowYear
        if (day in 1..31 && month in 1..12) {
            return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        }
    }
    return null
}

private fun looksLikeDateNums(nums: List<Double>): Boolean =
    when (nums.size) {
        2 -> nums[0] in 1.0..31.0 && nums[1] in 1.0..12.0
        3 -> nums[0] in 1.0..31.0 && nums[1] in 1.0..12.0 && nums[2] in 2000.0..2100.0
        else -> false
    }

private fun compressBitmapForAi(bitmap: Bitmap, maxSize: Int = 1024): Pair<String, String> {
    val maxDim = max(bitmap.width, bitmap.height)
    val scale = if (maxDim > 0) min(1f, maxSize.toFloat() / maxDim.toFloat()) else 1f
    val w = max(1, (bitmap.width * scale).roundToInt())
    val h = max(1, (bitmap.height * scale).roundToInt())
    val resized = if (w == bitmap.width && h == bitmap.height) {
        bitmap
    } else {
        Bitmap.createScaledBitmap(bitmap, w, h, true)
    }
    val out = ByteArrayOutputStream()
    resized.compress(Bitmap.CompressFormat.JPEG, 82, out)
    if (resized !== bitmap) resized.recycle()
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) to "image/jpeg"
}

private fun matchScanWorker(name: String, workers: List<LocalWorker>): LocalWorker? {
    if (name.trim().isEmpty()) return null
    val normName = normVietnamese(name)
    return workers.firstOrNull { w ->
        val wn = normVietnamese(w.name)
        wn == normName || wn.contains(normName) || normName.contains(wn)
    }
}

private fun formatNumTrim(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()

fun aiResponseToScanState(data: ScanAiParsedResponse, existingWorkers: List<LocalWorker>): ScanState {
    val detectedDate = data.date?.let { extractScanDateFromText(it) }
    var maxCols = SCAN_DEFAULT_COLS
    var lastSeenName = ""

    val rows = data.rows.map { r ->
        val name = r.name.trim().ifEmpty { lastSeenName }
        if (name.isNotEmpty()) lastSeenName = name
        val kgs = r.numbers.map { formatNumTrim(it) }
        if (kgs.size > maxCols) maxCols = kgs.size
        val matched = if (name.isNotEmpty()) matchScanWorker(name, existingWorkers) else null
        ScanRow(
            id = newScanRowId(),
            rawName = name,
            workerId = matched?.id,
            kgs = kgs,
            isNewWorker = name.isNotEmpty() && matched == null,
        )
    }

    val finalCols = max(maxCols, SCAN_DEFAULT_COLS)
    val normalizedRows = rows.map { r ->
        r.copy(kgs = List(finalCols) { i -> r.kgs.getOrNull(i).orEmpty() })
    }

    return ScanState(
        date = detectedDate ?: getLocalTodayYmd(),
        rows = normalizedRows.ifEmpty {
            listOf(
                ScanRow(
                    id = newScanRowId(),
                    rawName = "",
                    workerId = null,
                    kgs = List(SCAN_DEFAULT_COLS) { "" },
                    isNewWorker = false,
                ),
            )
        },
        numCols = finalCols,
    )
}

fun parseAiScanJsonText(text: String, existingWorkers: List<LocalWorker>): ScanState {
    val match = Regex("\\{[\\s\\S]*\\}").find(text) ?: throw IllegalStateException("AI returned no JSON")
    val obj = JSONObject(match.value)
    val date = if (obj.has("date") && !obj.isNull("date")) obj.optString("date") else null
    val rowsArr = obj.optJSONArray("rows") ?: JSONArray()
    val parsedRows = List(rowsArr.length()) { i ->
        val ro = rowsArr.optJSONObject(i) ?: return@List null
        val name = ro.optString("name", "")
        val numsArr = ro.optJSONArray("numbers") ?: JSONArray()
        val nums = List(numsArr.length()) { ni -> numsArr.optDouble(ni, 0.0) }
        ScanAiResultRow(name = name, numbers = nums)
    }.filterNotNull()
    return aiResponseToScanState(ScanAiParsedResponse(date = date, rows = parsedRows), existingWorkers)
}

private fun parseScanNumbers(text: String): List<Double> =
    Regex("\\d+([.,]\\d+)?")
        .findAll(text)
        .mapNotNull { it.value.replace(',', '.').toDoubleOrNull() }
        .filter { it.isFinite() && it in 0.0..9999.0 }
        .toList()

private fun isNumberOnlyLine(text: String): Boolean =
    Regex("^[\\d\\s.,]+$").matches(text.trim()) && parseScanNumbers(text).isNotEmpty()

private fun extractNameFromLine(text: String): String =
    text
        .replace(Regex("\\d+([.,]\\d+)?"), "")
        .replace(Regex("[|:;\\-_/\\\\!@#$%^&*()]"), " ")
        .replace(Regex("\\s{2,}"), " ")
        .trim()
        .take(40)

fun parseScanOcrText(text: String, existingWorkers: List<LocalWorker>): ScanState {
    val detectedDate = extractScanDateFromText(text)
    val lines = text.split("\n").map { it.trim() }.filter { it.length >= 2 }

    val rows = mutableListOf<ScanRow>()
    var maxCols = SCAN_DEFAULT_COLS
    var contextName = ""

    for (line in lines) {
        val nums = parseScanNumbers(line)
        if (isNumberOnlyLine(line)) {
            if (looksLikeDateNums(nums) && nums.size <= 2) continue
            val kgs = nums.take(7).map { formatNumTrim(it) }
            if (kgs.size > maxCols) maxCols = kgs.size
            val matched = if (contextName.isNotEmpty()) matchScanWorker(contextName, existingWorkers) else null
            rows.add(
                ScanRow(
                    id = newScanRowId(),
                    rawName = contextName,
                    workerId = matched?.id,
                    kgs = kgs,
                    isNewWorker = contextName.isNotEmpty() && matched == null,
                ),
            )
        } else {
            val name = extractNameFromLine(line)
            val looksLikeName = name.length >= 2 && Regex("[a-zA-ZÀ-ỹ]").containsMatchIn(name)
            if (looksLikeName && nums.isEmpty()) {
                contextName = name
            } else if (looksLikeName && nums.isNotEmpty()) {
                if (looksLikeDateNums(nums)) {
                    contextName = name
                } else {
                    val kgs = nums.take(7).map { formatNumTrim(it) }
                    if (kgs.size > maxCols) maxCols = kgs.size
                    val matched = matchScanWorker(name, existingWorkers)
                    rows.add(
                        ScanRow(
                            id = newScanRowId(),
                            rawName = name,
                            workerId = matched?.id,
                            kgs = kgs,
                            isNewWorker = matched == null,
                        ),
                    )
                    contextName = name
                }
            }
        }
    }

    val finalCols = max(maxCols, SCAN_DEFAULT_COLS)
    val normalizedRows = rows.map { r ->
        r.copy(kgs = List(finalCols) { i -> r.kgs.getOrNull(i).orEmpty() })
    }

    return ScanState(
        date = detectedDate ?: getLocalTodayYmd(),
        rows = normalizedRows.ifEmpty {
            listOf(
                ScanRow(
                    id = newScanRowId(),
                    rawName = "",
                    workerId = null,
                    kgs = List(SCAN_DEFAULT_COLS) { "" },
                    isNewWorker = false,
                ),
            )
        },
        numCols = finalCols,
    )
}

private suspend fun defaultPingInternet(): Boolean = withContext(Dispatchers.IO) {
    try {
        val conn = (URL("https://www.google.com/generate_204").openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = 4000
            readTimeout = 4000
            useCaches = false
        }
        val code = conn.responseCode
        conn.disconnect()
        code in 200..399
    } catch (_: Throwable) {
        false
    }
}

private fun formatViNumber(value: Double, maxFractionDigits: Int = 1): String {
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    nf.maximumFractionDigits = maxFractionDigits
    return nf.format(value)
}

private fun lookupCustomJobCalcType(prefs: SharedPreferences, jobType: String?): String? {
    if (jobType.isNullOrEmpty() || jobType in JOB_TYPES.ALL) return null
    return try {
        val raw = prefs.getString(KEYS.customJobs, "[]") ?: "[]"
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("key") == jobType && !obj.isNull("calcType")) {
                return obj.optString("calcType").takeIf { it.isNotEmpty() }
            }
        }
        null
    } catch (_: Throwable) {
        null
    }
}

// ── Inline Lucide Canvas Icons ──────────────────────────────────────────────

@Composable
private fun ScanLineIcon(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(Path().apply { moveTo(3f, 7f); lineTo(3f, 5f); cubicTo(3f, 3.9f, 3.9f, 3f, 5f, 3f); lineTo(7f, 3f) }, color, style = s)
            drawPath(Path().apply { moveTo(17f, 3f); lineTo(19f, 3f); cubicTo(20.1f, 3f, 21f, 3.9f, 21f, 5f); lineTo(21f, 7f) }, color, style = s)
            drawPath(Path().apply { moveTo(21f, 17f); lineTo(21f, 19f); cubicTo(21f, 20.1f, 20.1f, 21f, 19f, 21f); lineTo(17f, 21f) }, color, style = s)
            drawPath(Path().apply { moveTo(7f, 21f); lineTo(5f, 21f); cubicTo(3.9f, 21f, 3f, 20.1f, 3f, 19f); lineTo(3f, 17f) }, color, style = s)
            drawLine(color, Offset(7f, 12f), Offset(17f, 12f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun ScanChevronLeftIcon(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawPath(
                Path().apply { moveTo(15f, 18f); lineTo(9f, 12f); lineTo(15f, 6f) },
                color,
                style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun ScanChevronRightIcon(size: Dp, color: Color, strokeWidth: Float = 2.3f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawPath(
                Path().apply { moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f) },
                color,
                style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun ScanRefreshIcon(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(
                Path().apply {
                    moveTo(3f, 12f)
                    cubicTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
                    cubicTo(14.52f, 3f, 16.93f, 4f, 18.74f, 5.74f)
                    lineTo(21f, 8f)
                },
                color,
                style = s,
            )
            drawPath(Path().apply { moveTo(21f, 3f); lineTo(21f, 8f); lineTo(16f, 8f) }, color, style = s)
            drawPath(
                Path().apply {
                    moveTo(21f, 12f)
                    cubicTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
                    cubicTo(9.48f, 21f, 7.07f, 20f, 5.26f, 18.26f)
                    lineTo(3f, 16f)
                },
                color,
                style = s,
            )
            drawPath(Path().apply { moveTo(8f, 16f); lineTo(3f, 16f); lineTo(3f, 21f) }, color, style = s)
        }
    }
}

@Composable
private fun ScanCalendarIcon(size: Dp, color: Color, strokeWidth: Float = 2.3f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawLine(color, Offset(8f, 2f), Offset(8f, 6f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(16f, 2f), Offset(16f, 6f), strokeWidth, StrokeCap.Round)
            drawRoundRect(color, Offset(3f, 4f), Size(18f, 18f), CornerRadius(2f, 2f), style = s)
            drawLine(color, Offset(3f, 10f), Offset(21f, 10f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun ScanPlusIcon(size: Dp, color: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(12f, 5f), Offset(12f, 19f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(5f, 12f), Offset(19f, 12f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun ScanTrashIcon(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawLine(color, Offset(3f, 6f), Offset(21f, 6f), strokeWidth, StrokeCap.Round)
            drawPath(
                Path().apply {
                    moveTo(19f, 6f); lineTo(19f, 20f)
                    cubicTo(19f, 21f, 18f, 22f, 17f, 22f)
                    lineTo(7f, 22f)
                    cubicTo(6f, 22f, 5f, 21f, 5f, 20f)
                    lineTo(5f, 6f)
                },
                color,
                style = s,
            )
            drawPath(
                Path().apply {
                    moveTo(8f, 6f); lineTo(8f, 4f)
                    cubicTo(8f, 3f, 9f, 2f, 10f, 2f)
                    lineTo(14f, 2f)
                    cubicTo(15f, 2f, 16f, 3f, 16f, 4f)
                    lineTo(16f, 6f)
                },
                color,
                style = s,
            )
        }
    }
}

@Composable
private fun ScanAlertCircleIcon(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawCircle(color, 10f, Offset(12f, 12f), style = Stroke(strokeWidth))
            drawLine(color, Offset(12f, 8f), Offset(12f, 12f), strokeWidth, StrokeCap.Round)
            drawCircle(color, 0.9f, Offset(12f, 16f))
        }
    }
}

@Composable
private fun ScanCheckCircleIcon(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(color, 10f, Offset(12f, 12f), style = s)
            drawPath(Path().apply { moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15f, 10f) }, color, style = s)
        }
    }
}

@Composable
private fun ScanUserPlusIcon(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(
                Path().apply {
                    moveTo(16f, 21f); lineTo(16f, 19f)
                    cubicTo(16f, 16.79f, 14.21f, 15f, 12f, 15f)
                    lineTo(6f, 15f)
                    cubicTo(3.79f, 15f, 2f, 16.79f, 2f, 19f)
                    lineTo(2f, 21f)
                },
                color,
                style = s,
            )
            drawCircle(color, 4f, Offset(9f, 7f), style = s)
            drawLine(color, Offset(19f, 8f), Offset(19f, 14f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(22f, 11f), Offset(16f, 11f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun ScanCloseIcon(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun ScanSpinnerIcon(size: Dp, color: Color, strokeWidth: Float = 2.4f) {
    val inf = rememberInfiniteTransition(label = "scan_spin")
    val angle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart),
        label = "scan_spin_angle",
    )
    Canvas(modifier = Modifier.size(size).rotate(angle)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawArc(
                color = color,
                startAngle = 0f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(3f, 3f),
                size = Size(18f, 18f),
                style = Stroke(strokeWidth, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun ScanPage(
    prefs: SharedPreferences,
    onNavigate: (String) -> Unit,
    onPickImage: ((mode: ScanCaptureMode, onPicked: (Bitmap?) -> Unit) -> Unit)? = null,
    onScanWithAi: (suspend (method: ScanAiMethod, imageBase64: String, mimeType: String, prompt: String) -> String)? = null,
    onCheckOnline: (suspend () -> Boolean)? = null,
    onToast: ((message: String, isError: Boolean) -> Unit)? = null,
) {
    val t = useT()
    val appState = useAppState()
    val localData = useLocalData()
    val scope = rememberCoroutineScope()

    val jobType = appState.jobType
    val gardenOwnerId = appState.gardenOwnerId
    val workers = localData.workers

    var step by remember { mutableStateOf(ScanStep.Capture) }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var ocrError by remember { mutableStateOf<String?>(null) }
    var scan by remember {
        mutableStateOf(
            ScanState(
                date = getLocalTodayYmd(),
                rows = listOf(
                    ScanRow(
                        id = "r1",
                        rawName = "",
                        workerId = null,
                        kgs = List(SCAN_DEFAULT_COLS) { "" },
                        isNewWorker = false,
                    ),
                ),
                numCols = SCAN_DEFAULT_COLS,
            ),
        )
    }
    var saving by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showNewWorkerDialog by remember { mutableStateOf(false) }
    var showMethodDialog by remember { mutableStateOf(false) }
    var pendingCaptureMode by remember { mutableStateOf<ScanCaptureMode?>(null) }
    var scanMethod by remember { mutableStateOf(ScanAiMethod.Gemini) }
    var showApiSetupDialog by remember { mutableStateOf(false) }
    var apiKeyVersion by remember { mutableIntStateOf(0) }
    val hasApiKey = remember(prefs, apiKeyVersion) { hasGeminiApiKey(prefs) }

    var isOnline by remember { mutableStateOf(true) }
    var isChecking by remember { mutableStateOf(true) }

    fun recheckNetwork() {
        scope.launch {
            isChecking = true
            isOnline = try {
                onCheckOnline?.invoke() ?: defaultPingInternet()
            } catch (_: Throwable) {
                false
            }
            isChecking = false
        }
    }

    LaunchedEffect(Unit) { recheckNetwork() }

    val calcType = remember(jobType) { lookupCustomJobCalcType(prefs, jobType) }
    val newWorkerRows = scan.rows.filter { it.isNewWorker && it.rawName.trim().isNotEmpty() }

    fun toast(msg: String, isError: Boolean = false) {
        onToast?.invoke(msg, isError)
    }

    fun handleImagePicked(bitmap: Bitmap, method: ScanAiMethod) {
        pickedBitmap = bitmap
        step = ScanStep.Processing
        progress = 0
        ocrError = null

        scope.launch {
            progress = 10
            val ticker = launch {
                while (progress < 88) {
                    delay(300)
                    progress = min(progress + 3, 88)
                }
            }
            try {
                if (!hasGeminiApiKey(prefs)) {
                    throw IllegalStateException("MISSING_API_KEY")
                }
                if (onScanWithAi == null) {
                    throw IllegalStateException("Chưa cấu hình AI quét phiếu")
                }
                val (base64, mimeType) = withContext(Dispatchers.Default) {
                    compressBitmapForAi(bitmap, 1024)
                }
                val rawText = onScanWithAi.invoke(method, base64, mimeType, SCAN_AI_PROMPT)
                val parsed = parseAiScanJsonText(rawText, localData.workers)
                ticker.cancel()
                progress = 100
                scan = parsed
                step = ScanStep.Review
            } catch (err: Throwable) {
                ticker.cancel()
                val label = if (method == ScanAiMethod.Gemini) "Gemini" else "DeepSeek"
                val rawMsg = err.message.orEmpty()
                val lowerMsg = rawMsg.lowercase()
                ocrError = when {
                    rawMsg == "MISSING_API_KEY" -> t("api_setup_required")
                    rawMsg == "SCAN_NO_INTERNET" ||
                        err is java.net.UnknownHostException ||
                        err is java.net.ConnectException ||
                        lowerMsg.contains("unable to resolve host") ||
                        lowerMsg.contains("no address associated") ||
                        lowerMsg.contains("network is unreachable") ->
                        t("scan_err_no_internet")
                    rawMsg == "SCAN_NETWORK_TIMEOUT" || err is java.net.SocketTimeoutException ->
                        t("scan_err_timeout")
                    rawMsg == "SCAN_NETWORK_ERROR" || err is javax.net.ssl.SSLException ->
                        t("scan_err_network")
                    else -> "$label gặp lỗi: ${rawMsg.take(120)}"
                }
                if (rawMsg == "MISSING_API_KEY") {
                    toast(t("api_setup_required"), true)
                }
                progress = 0
                if (method == ScanAiMethod.DeepSeek) {
                    scan = ScanState(
                        date = getLocalTodayYmd(),
                        rows = listOf(
                            ScanRow(
                                id = "r1",
                                rawName = "",
                                workerId = null,
                                kgs = List(SCAN_DEFAULT_COLS) { "" },
                                isNewWorker = false,
                            ),
                        ),
                        numCols = SCAN_DEFAULT_COLS,
                    )
                }
                step = ScanStep.Review
            }
        }
    }

    fun openFilePicker(mode: ScanCaptureMode, method: ScanAiMethod) {
        if (onPickImage == null) {
            toast("Chưa cấu hình trình chọn ảnh", true)
            return
        }
        onPickImage.invoke(mode) { bmp ->
            if (bmp != null) handleImagePicked(bmp, method)
        }
    }

    fun handlePickRequest(mode: ScanCaptureMode) {
        if (!hasGeminiApiKey(prefs)) {
            toast(t("api_setup_required"), true)
            return
        }
        pendingCaptureMode = mode
        showMethodDialog = true
    }

    fun handleMethodChosen(method: ScanAiMethod) {
        scanMethod = method
        showMethodDialog = false
        val mode = pendingCaptureMode ?: return
        openFilePicker(mode, method)
    }

    fun addRow() {
        scan = scan.copy(
            rows = scan.rows + ScanRow(
                id = newScanRowId(),
                rawName = "",
                workerId = null,
                kgs = List(scan.numCols) { "" },
                isNewWorker = false,
            ),
        )
    }

    fun removeRow(id: String) {
        scan = scan.copy(rows = scan.rows.filterNot { it.id == id })
    }

    fun updateKg(id: String, colIdx: Int, value: String) {
        scan = scan.copy(
            rows = scan.rows.map { r ->
                if (r.id != id) r
                else r.copy(kgs = r.kgs.toMutableList().also { it[colIdx] = value })
            },
        )
    }

    fun updateWorker(id: String, wid: Int?, rawName: String? = null) {
        scan = scan.copy(
            rows = scan.rows.map { r ->
                if (r.id != id) r
                else r.copy(workerId = wid, rawName = rawName ?: r.rawName, isNewWorker = false)
            },
        )
    }

    fun confirmNewWorker(rowId: String, name: String) {
        val w = localData.createWorker(name.trim())
        updateWorker(rowId, w.id, name.trim())
    }

    fun dismissNewWorker(rowId: String) {
        scan = scan.copy(
            rows = scan.rows.map { r -> if (r.id != rowId) r else r.copy(isNewWorker = false) },
        )
    }

    fun addColumn() {
        if (scan.numCols >= 7) return
        scan = scan.copy(
            numCols = scan.numCols + 1,
            rows = scan.rows.map { it.copy(kgs = it.kgs + "") },
        )
    }

    fun removeColumn() {
        if (scan.numCols <= 1) return
        val nextCols = scan.numCols - 1
        scan = scan.copy(
            numCols = nextCols,
            rows = scan.rows.map { it.copy(kgs = it.kgs.take(nextCols)) },
        )
    }

    fun doSave() {
        showNewWorkerDialog = false
        if (gardenOwnerId == null || gardenOwnerId == 0) {
            toast("Chưa chọn chủ vườn. Vào trang chủ để chọn.", true)
            return
        }
        val validRows = scan.rows.filter { it.workerId != null || it.rawName.trim().isNotEmpty() }
        if (validRows.isEmpty()) {
            toast("Chưa có dữ liệu để lưu.", true)
            return
        }
        saving = true
        scope.launch {
            var savedCount = 0
            try {
                for (row in validRows) {
                    var wid = row.workerId
                    if (wid == null && row.rawName.trim().isNotEmpty()) {
                        val w = localData.createWorker(row.rawName.trim())
                        wid = w.id
                    }
                    if (wid == null) continue
                    val columns = row.kgs.map { listOf(it.toDoubleOrNull() ?: 0.0) }
                    localData.upsertRecord(
                        RecordInput(
                            workerId = wid,
                            gardenOwnerId = gardenOwnerId,
                            date = scan.date,
                            columns = columns,
                            jobType = jobType,
                            hasJobType = jobType != null,
                            calcType = calcType,
                            hasCalcType = calcType != null,
                        ),
                    )
                    savedCount++
                }
                toast("Đã lưu $savedCount dòng thành công!", false)
                step = ScanStep.Done
                delay(1200)
                onNavigate("/")
            } catch (_: Throwable) {
                toast("Lỗi khi lưu dữ liệu.", true)
            } finally {
                saving = false
            }
        }
    }

    fun handleSaveAttempt() {
        if (newWorkerRows.isNotEmpty()) {
            showNewWorkerDialog = true
        } else {
            doSave()
        }
    }

    val pickedImageBitmap = remember(pickedBitmap) { pickedBitmap?.asImageBitmap() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CN.canvas),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 112.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CN.canvas)
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CN.surface)
                        .clickable {
                            if (step == ScanStep.Review) step = ScanStep.Capture else onNavigate("/")
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    ScanChevronLeftIcon(size = 20.dp, color = CN.ink)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quét phiếu",
                        color = CN.ink,
                        fontSize = 22.sp,
                        lineHeight = 25.3.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.44).sp,
                        fontFamily = CN.fontRounded,
                    )
                    Text(
                        text = when (step) {
                            ScanStep.Capture -> "Chụp hoặc chọn ảnh phiếu cân"
                            ScanStep.Processing -> "Đang nhận dạng..."
                            ScanStep.Review -> "Kiểm tra và chỉnh sửa"
                            ScanStep.Done -> "Đã lưu thành công"
                        },
                        color = CN.secondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = CN.fontBody,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                if (step == ScanStep.Review) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(CN.surface)
                            .clickable {
                                step = ScanStep.Capture
                                pickedBitmap = null
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ScanRefreshIcon(size = 14.dp, color = CN.ink)
                        Text(
                            text = "Quét lại",
                            color = CN.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                } else {
                    ApiSetupGearButton(
                        hasApiKey = hasApiKey,
                        onClick = { showApiSetupDialog = true },
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInVertically { 14 }) togetherWith fadeOut(tween(150))
                },
                label = "scan_step",
            ) { currentStep ->
                when (currentStep) {
                    ScanStep.Capture -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                        ) {
                            // Main hero card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(CN.surface)
                                    .padding(start = 24.dp, end = 24.dp, top = 36.dp, bottom = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(CN.accentSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ScanLineIcon(size = 34.dp, color = CN.accent)
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Quét phiếu cân",
                                        color = CN.ink,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-0.3).sp,
                                        fontFamily = CN.fontRounded,
                                    )
                                    Text(
                                        text = "Chụp ảnh phiếu cân hoặc chọn từ thư viện",
                                        color = CN.secondary,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        fontFamily = CN.fontBody,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CircleShape)
                                            .background(CN.ink)
                                            .clickable { handlePickRequest(ScanCaptureMode.Camera) }
                                            .padding(horizontal = 20.dp, vertical = 15.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ScanLineIcon(size = 18.dp, color = CN.inkInverse)
                                        Text(
                                            text = "Chụp ảnh",
                                            color = CN.inkInverse,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CircleShape)
                                            .background(CN.well)
                                            .clickable { handlePickRequest(ScanCaptureMode.Gallery) }
                                            .padding(horizontal = 20.dp, vertical = 14.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "Chọn từ thư viện",
                                            color = CN.ink,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                        )
                                    }
                                }
                            }

                            // Network status badge
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(CN.surface)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isChecking -> CN.secondary
                                                    isOnline -> Color(0xFF16A34A)
                                                    else -> CN.accent
                                                },
                                            ),
                                    )
                                    Text(
                                        text = when {
                                            isChecking -> "Đang kiểm tra mạng..."
                                            isOnline -> "Có mạng — Gemini & DeepSeek khả dụng"
                                            else -> "Đang ngoại tuyến — nút quét vẫn hiển thị"
                                        },
                                        color = CN.text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontBody,
                                    )
                                }
                                if (!isChecking) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(CN.well)
                                            .clickable { recheckNetwork() },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        ScanRefreshIcon(size = 13.dp, color = CN.ink)
                                    }
                                }
                            }

                            // Tips card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(CN.surface)
                                    .padding(horizontal = 20.dp, vertical = 18.dp),
                            ) {
                                Text(
                                    text = "HƯỚNG DẪN",
                                    color = CN.tertiary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.88.sp,
                                    fontFamily = CN.fontRounded,
                                    modifier = Modifier.padding(bottom = 12.dp),
                                )
                                val tips = listOf(
                                    "Đặt phiếu cân trên nền phẳng, đủ sáng",
                                    "Chụp thẳng, tránh bóng che khuất chữ số",
                                    "Phiếu cần có: ngày (DD/MM), tên và số kg",
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    tips.forEachIndexed { idx, tip ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(CN.well),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    color = CN.ink,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Black,
                                                    fontFamily = CN.fontRounded,
                                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                )
                                            }
                                            Text(
                                                text = tip,
                                                color = CN.text,
                                                fontSize = 13.sp,
                                                lineHeight = 18.sp,
                                                fontFamily = CN.fontBody,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ScanStep.Processing -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(CN.surface)
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                if (pickedImageBitmap != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 200.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(CN.well),
                                    ) {
                                        Image(
                                            bitmap = pickedImageBitmap,
                                            contentDescription = "scan",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    ScanSpinnerIcon(size = 36.dp, color = CN.accent)
                                    Text(
                                        text = if (scanMethod == ScanAiMethod.Gemini) {
                                            "Đang nhận dạng bằng Gemini AI..."
                                        } else {
                                            "Đang nhận dạng bằng DeepSeek..."
                                        },
                                        color = CN.ink,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = CN.fontRounded,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = when {
                                            progress < 30 -> "Đang nén & gửi ảnh lên AI..."
                                            progress < 90 -> "AI đang đọc phiếu..."
                                            else -> "Vui lòng chờ ($progress%)"
                                        },
                                        color = CN.secondary,
                                        fontSize = 13.sp,
                                        fontFamily = CN.fontBody,
                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .width(220.dp)
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(CN.well),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(fraction = (progress / 100f).coerceIn(0f, 1f))
                                                .clip(CircleShape)
                                                .background(CN.accent),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ScanStep.Review -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                        ) {
                            if (!ocrError.isNullOrEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(CN.accentSoft)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    ScanAlertCircleIcon(
                                        size = 17.dp,
                                        color = CN.accent,
                                    )
                                    Text(
                                        text = ocrError.orEmpty(),
                                        color = CN.ink,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = CN.fontBody,
                                    )
                                }
                            }

                            // New worker banner
                            if (newWorkerRows.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(CN.surface)
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(bottom = 10.dp),
                                    ) {
                                        ScanUserPlusIcon(size = 16.dp, color = CN.accent)
                                        Text(
                                            text = "Phát hiện ${newWorkerRows.size} người chưa có trong app",
                                            color = CN.ink,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                        )
                                    }
                                    newWorkerRows.forEach { r ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 6.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(CN.well)
                                                .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "\"${r.rawName}\"",
                                                color = CN.ink,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontBody,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(CN.ink)
                                                        .clickable { confirmNewWorker(r.id, r.rawName) }
                                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                                ) {
                                                    Text(
                                                        text = "Thêm vào app",
                                                        color = CN.inkInverse,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(CN.surface)
                                                        .clickable { dismissNewWorker(r.id) }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                                ) {
                                                    Text(
                                                        text = "Bỏ qua",
                                                        color = CN.secondary,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = CN.fontRounded,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (pickedImageBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 120.dp)
                                        .padding(bottom = 12.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CN.well),
                                ) {
                                    Image(
                                        bitmap = pickedImageBitmap,
                                        contentDescription = "scan",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            // Date button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(CN.surface)
                                    .clickable { showDatePicker = true }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ScanCalendarIcon(size = 16.dp, color = CN.accent)
                                Text(
                                    text = "Ngày",
                                    color = CN.secondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    modifier = Modifier.widthIn(min = 36.dp),
                                )
                                Text(
                                    text = formatDisplayDate(scan.date),
                                    color = CN.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.weight(1f),
                                )
                                ScanChevronRightIcon(size = 16.dp, color = CN.tertiary)
                            }

                            // Column count controls
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Số cột kg: ${scan.numCols}",
                                    color = CN.secondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .alpha(if (scan.numCols <= 1) 0.4f else 1f)
                                        .clip(CircleShape)
                                        .background(CN.surface)
                                        .clickable(enabled = scan.numCols > 1) { removeColumn() },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "−",
                                        color = CN.ink,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .alpha(if (scan.numCols >= 7) 0.4f else 1f)
                                        .clip(CircleShape)
                                        .background(CN.surface)
                                        .clickable(enabled = scan.numCols < 7) { addColumn() },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ScanPlusIcon(size = 14.dp, color = CN.ink)
                                }
                            }

                            // Review table card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(CN.surface)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                // Table header
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                ) {
                                    Text(
                                        text = "Tên",
                                        color = CN.tertiary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        modifier = Modifier
                                            .width(116.dp)
                                            .padding(start = 4.dp, end = 6.dp),
                                    )
                                    repeat(scan.numCols) { i ->
                                        Text(
                                            text = "Kg ${i + 1}",
                                            color = CN.tertiary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .width(60.dp)
                                                .padding(end = 6.dp),
                                        )
                                    }
                                    Text(
                                        text = "Tổng",
                                        color = CN.tertiary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .width(56.dp)
                                            .padding(end = 4.dp),
                                    )
                                    Spacer(modifier = Modifier.width(28.dp))
                                }

                                // Table rows
                                scan.rows.forEach { row ->
                                    val total = row.kgs.sumOf { it.toDoubleOrNull() ?: 0.0 }
                                    val selectedWorker = workers.firstOrNull { it.id == row.workerId }
                                    var workerMenuExpanded by remember(row.id) { mutableStateOf(false) }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(
                                            modifier = Modifier
                                                .width(116.dp)
                                                .padding(end = 6.dp),
                                        ) {
                                            Box {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (row.isNewWorker) CN.accentSoft else CN.well)
                                                        .clickable { workerMenuExpanded = true }
                                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                                ) {
                                                    Text(
                                                        text = selectedWorker?.name
                                                            ?: row.rawName.ifEmpty { "— Chọn người —" },
                                                        color = CN.ink,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = CN.fontBody,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = workerMenuExpanded,
                                                    onDismissRequest = { workerMenuExpanded = false },
                                                ) {
                                                    DropdownMenuItem(
                                                        text = { Text(row.rawName.ifEmpty { "— Chọn người —" }) },
                                                        onClick = {
                                                            updateWorker(row.id, null)
                                                            workerMenuExpanded = false
                                                        },
                                                    )
                                                    workers.forEach { w ->
                                                        DropdownMenuItem(
                                                            text = { Text(w.name) },
                                                            onClick = {
                                                                updateWorker(row.id, w.id)
                                                                workerMenuExpanded = false
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                            if (selectedWorker == null && row.rawName.isNotEmpty()) {
                                                Text(
                                                    text = if (row.isNewWorker) "Người mới" else row.rawName,
                                                    color = CN.accent,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = CN.fontBody,
                                                    modifier = Modifier.padding(top = 3.dp, start = 4.dp),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }

                                        repeat(scan.numCols) { i ->
                                            val kgVal = row.kgs.getOrNull(i).orEmpty()
                                            Box(
                                                modifier = Modifier
                                                    .width(60.dp)
                                                    .padding(end = 6.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(CN.well)
                                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (kgVal.isEmpty()) {
                                                    Text(
                                                        text = "0",
                                                        color = CN.tertiary,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                    )
                                                }
                                                BasicTextField(
                                                    value = kgVal,
                                                    onValueChange = { updateKg(row.id, i, it) },
                                                    singleLine = true,
                                                    cursorBrush = SolidColor(CN.ink),
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    textStyle = TextStyle(
                                                        color = CN.ink,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                        fontFeatureSettings = "tnum",
                                                        textAlign = TextAlign.Center,
                                                    ),
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .width(56.dp)
                                                .padding(end = 4.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(CN.ink)
                                                .padding(horizontal = 6.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = if (total > 0.0) formatViNumber(total, 1) else "—",
                                                color = CN.inkInverse,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black,
                                                fontFamily = CN.fontRounded,
                                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .alpha(if (scan.rows.size <= 1) 0.3f else 1f)
                                                .clickable(enabled = scan.rows.size > 1) { removeRow(row.id) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            ScanTrashIcon(size = 15.dp, color = CN.accent)
                                        }
                                    }
                                }
                            }

                            // Add row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .clickable { addRow() }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            ) {
                                ScanPlusIcon(size = 15.dp, color = CN.ink)
                                Text(
                                    text = "Thêm dòng",
                                    color = CN.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                )
                            }

                            // Grand total card
                            val grandTotal = scan.rows.sumOf { r ->
                                r.kgs.sumOf { it.toDoubleOrNull() ?: 0.0 }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(CN.cardInkBg)
                                    .padding(horizontal = 20.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Tổng tất cả",
                                    color = CN.cardInkMuted,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CN.fontRounded,
                                )
                                Text(
                                    text = "${formatViNumber(grandTotal, 1)} kg",
                                    color = CN.cardInkFg,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-0.48).sp,
                                    fontFamily = CN.fontRounded,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                )
                            }

                            // Save button
                            val saveCount = scan.rows.count { it.workerId != null || it.rawName.trim().isNotEmpty() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (saving) 0.7f else 1f)
                                    .clip(CircleShape)
                                    .background(CN.accent)
                                    .clickable(enabled = !saving) { handleSaveAttempt() }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            ) {
                                if (saving) {
                                    ScanSpinnerIcon(size = 18.dp, color = Color.White)
                                } else {
                                    ScanCheckCircleIcon(size = 18.dp, color = Color.White)
                                }
                                Text(
                                    text = if (saving) "Đang lưu..." else "Lưu $saveCount dòng",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                )
                            }
                        }
                    }

                    ScanStep.Done -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 80.dp, bottom = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(CN.surface)
                                    .padding(horizontal = 24.dp, vertical = 40.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(CN.ink),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ScanCheckCircleIcon(size = 32.dp, color = CN.inkInverse)
                                }
                                Text(
                                    text = "Đã lưu thành công!",
                                    color = CN.ink,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = CN.fontRounded,
                                )
                                Text(
                                    text = "Đang chuyển về trang chủ...",
                                    color = CN.secondary,
                                    fontSize = 13.sp,
                                    fontFamily = CN.fontBody,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Date picker
        CornerNookDatePicker(
            open = showDatePicker,
            value = scan.date,
            onChange = { ymd -> scan = scan.copy(date = ymd) },
            onClose = { showDatePicker = false },
            title = "Chọn ngày",
        )

        // Method selection dialog
        AnimatedVisibility(
            visible = showMethodDialog,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(999f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x7315171C))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showMethodDialog = false },
                contentAlignment = Alignment.BottomCenter,
            ) {
                AnimatedVisibility(
                    visible = showMethodDialog,
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 480.dp)
                            .shadow(CN.dockShadowElevation, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                            .background(CN.surface)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {}
                            .navigationBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = 18.dp)
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(CN.well),
                        )
                        Text(
                            text = "Chọn phương thức nhận dạng",
                            color = CN.ink,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = CN.fontRounded,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                        )
                        Text(
                            text = "${if (pendingCaptureMode == ScanCaptureMode.Camera) "Chụp ảnh" else "Chọn ảnh"} bằng AI nào?",
                            color = CN.secondary,
                            fontSize = 13.sp,
                            fontFamily = CN.fontBody,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 18.dp),
                        )

                        val enabled = true

                        // Gemini option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .alpha(if (isOnline) 1f else 0.9f)
                                .clip(RoundedCornerShape(22.dp))
                                .background(CN.ink)
                                .clickable(enabled = enabled) { handleMethodChosen(ScanAiMethod.Gemini) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x24FFFFFF)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = "✨", fontSize = 20.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Gemini AI",
                                    color = CN.inkInverse,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                )
                                Text(
                                    text = when {
                                        isChecking -> "Đang kiểm tra mạng..."
                                        isOnline -> "Chính xác cao · Sẵn sàng quét"
                                        else -> "Đang ngoại tuyến · Vẫn có thể thử quét"
                                    },
                                    color = Color(0xB8FFFFFF),
                                    fontSize = 12.sp,
                                    fontFamily = CN.fontBody,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            if (enabled) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(CN.accent)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = "Đề xuất",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                            }
                        }

                        // DeepSeek option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .alpha(if (isOnline) 1f else 0.9f)
                                .clip(RoundedCornerShape(22.dp))
                                .background(CN.well)
                                .clickable(enabled = enabled) { handleMethodChosen(ScanAiMethod.DeepSeek) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CN.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = "🔮", fontSize = 20.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "DeepSeek",
                                    color = CN.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                )
                                Text(
                                    text = when {
                                        isChecking -> "Đang kiểm tra mạng..."
                                        isOnline -> "AI thay thế · Cần có mạng"
                                        else -> "Đang ngoại tuyến · Vẫn có thể thử quét"
                                    },
                                    color = CN.secondary,
                                    fontSize = 12.sp,
                                    fontFamily = CN.fontBody,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clickable { showMethodDialog = false }
                                .padding(12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Huỷ",
                                color = CN.secondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                            )
                        }
                    }
                }
            }
        }

        // New worker confirmation dialog
        AnimatedVisibility(
            visible = showNewWorkerDialog,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(200f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x7315171C))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showNewWorkerDialog = false },
                contentAlignment = Alignment.BottomCenter,
            ) {
                AnimatedVisibility(
                    visible = showNewWorkerDialog,
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 480.dp)
                            .shadow(CN.dockShadowElevation, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                            .background(CN.surface)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {}
                            .navigationBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = 18.dp)
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(CN.well),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(bottom = 10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CN.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                ScanUserPlusIcon(size = 18.dp, color = CN.accent)
                            }
                            Text(
                                text = "Phát hiện người làm mới",
                                color = CN.ink,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = CN.fontRounded,
                            )
                        }
                        Text(
                            text = "Những người dưới đây chưa có trong danh sách. Bạn muốn thêm vào app không?",
                            color = CN.secondary,
                            fontSize = 13.sp,
                            lineHeight = 19.5.sp,
                            fontFamily = CN.fontBody,
                            modifier = Modifier.padding(bottom = 14.dp),
                        )

                        newWorkerRows.forEach { r ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(CN.well)
                                    .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "\"${r.rawName}\"",
                                    color = CN.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(CN.ink)
                                            .clickable { confirmNewWorker(r.id, r.rawName) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = "Thêm",
                                            color = CN.inkInverse,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(CN.surface)
                                            .clickable { dismissNewWorker(r.id) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = "Bỏ",
                                            color = CN.secondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = CN.fontRounded,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(CN.ink)
                                    .clickable {
                                        newWorkerRows.forEach { confirmNewWorker(it.id, it.rawName) }
                                        doSave()
                                    }
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Thêm tất cả & Lưu",
                                    color = CN.inkInverse,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .clickable { doSave() }
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Lưu, bỏ qua hết",
                                    color = CN.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .clickable { showNewWorkerDialog = false }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        ) {
                            ScanCloseIcon(size = 14.dp, color = CN.secondary)
                            Text(
                                text = "Huỷ, kiểm tra lại",
                                color = CN.secondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                            )
                        }
                    }
                }
            }
        }
    }

    AiApiSetupDialog(
        open = showApiSetupDialog,
        prefs = prefs,
        onClose = { showApiSetupDialog = false },
        onSaved = {
            apiKeyVersion += 1
            if (ocrError == t("api_setup_required") && hasGeminiApiKey(prefs)) {
                ocrError = null
            }
        },
        onToast = { message, isError -> toast(message, isError) },
    )
}
