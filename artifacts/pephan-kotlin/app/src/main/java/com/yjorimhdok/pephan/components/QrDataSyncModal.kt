package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.util.Base64
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.components.icons.IcoDocScan
import com.yjorimhdok.pephan.components.icons.IcoQrGenerate
import com.yjorimhdok.pephan.components.icons.IcoQrScan
import com.yjorimhdok.pephan.components.ui.CornerNookDatePicker
import com.yjorimhdok.pephan.components.ui.getLocalTodayYmd
import com.yjorimhdok.pephan.hooks.AppThemeMode
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.hooks.useTheme
import com.yjorimhdok.pephan.lib.DOC_ROWS_PER_COL
import com.yjorimhdok.pephan.lib.DecodeSyncResult
import com.yjorimhdok.pephan.lib.DocScanHistoryEntry
import com.yjorimhdok.pephan.lib.DocScanHistoryStore
import com.yjorimhdok.pephan.lib.RecordInput
import com.yjorimhdok.pephan.lib.SYNC_QR_MAX_HARD_BYTES
import com.yjorimhdok.pephan.lib.SYNC_QR_MAX_RECOMMENDED_BYTES
import com.yjorimhdok.pephan.lib.SoundEngine
import com.yjorimhdok.pephan.lib.SyncImportSummary
import com.yjorimhdok.pephan.lib.SyncQrPayload
import com.yjorimhdok.pephan.lib.buildSyncQrPayload
import com.yjorimhdok.pephan.lib.computeColumnsTotalKg
import com.yjorimhdok.pephan.lib.copyTextNative
import com.yjorimhdok.pephan.lib.decodeSyncPayload
import com.yjorimhdok.pephan.lib.encodeSyncPayload
import com.yjorimhdok.pephan.lib.findBestLocalOwnerMatch
import com.yjorimhdok.pephan.lib.findBestLocalWorkerMatch
import com.yjorimhdok.pephan.lib.getKhoanRecordsForPair
import com.yjorimhdok.pephan.lib.hasGeminiApiKey
import com.yjorimhdok.pephan.lib.importSyncPayloadIntoLocalDb
import com.yjorimhdok.pephan.lib.isHaiKhoanJob
import com.yjorimhdok.pephan.lib.parseAiDocumentOrOcrText
import com.yjorimhdok.pephan.lib.parseDocumentOcrText
import com.yjorimhdok.pephan.lib.roundKg
import com.yjorimhdok.pephan.lib.saveImageNative
import com.yjorimhdok.pephan.lib.scanDocumentWithGemini
import com.yjorimhdok.pephan.lib.stringColumnsToNumeric
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Port 1:1 từ: artifacts/pephan/src/components/QrDataSyncModal.tsx
 */
private enum class SyncTab { Scan, Generate, Doc }

private data class SyncStatusColors(
    val okBg: Color,
    val okFg: Color,
    val warnBg: Color,
    val warnFg: Color,
)

@Composable
private fun rememberStatusColors(): SyncStatusColors {
    val isDark = useTheme().theme == AppThemeMode.Dark
    return SyncStatusColors(
        okBg = if (isDark) Color(0x2922C55E) else Color(0xFFE7F7EE),
        okFg = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
        warnBg = if (isDark) Color(0x29FF6A4A) else Color(0xFFFFE2DA),
        warnFg = if (isDark) Color(0xFFFF8A70) else Color(0xFFD13F20),
    )
}

private fun formatDateVi(isoDate: String): String =
    try {
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val d = inFmt.parse(isoDate.take(10))
        if (d != null) outFmt.format(d) else isoDate
    } catch (_: Throwable) {
        isoDate
    }

private fun bitmapToPngDataUrl(bitmap: Bitmap): String {
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    return "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

@Composable
private fun QrCloseIcon(size: Dp, color: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun QrCheckIcon(size: Dp, color: Color, strokeWidth: Float = 2.6f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(20f, 6f)
                lineTo(9f, 17f)
                lineTo(4f, 12f)
            }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun QrCheckCircle2Icon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.16f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.25f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(fill, 9.6f, Offset(12f, 12f))
            drawCircle(color, 9.6f, Offset(12f, 12f), style = st)
            val p = Path().apply {
                moveTo(8.3f, 12.2f)
                lineTo(10.8f, 14.7f)
                lineTo(15.8f, 9.5f)
            }
            drawPath(p, color, style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun QrAlertCircleIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.16f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(fill, 9.6f, Offset(12f, 12f))
            drawCircle(color, 9.6f, Offset(12f, 12f), style = st)
            drawLine(color, Offset(12f, 7.6f), Offset(12f, 12.6f), 2.25f, StrokeCap.Round)
            drawCircle(color, 1.25f, Offset(12f, 16.2f))
        }
    }
}

@Composable
private fun QrChevronLeftIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(15f, 18f)
                lineTo(9f, 12f)
                lineTo(15f, 6f)
            }
            drawPath(p, color, style = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun QrCopyIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.15f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(fill, Offset(8.2f, 8.2f), Size(13f, 13f), CornerRadius(3.2f, 3.2f))
            drawRoundRect(color, Offset(8.2f, 8.2f), Size(13f, 13f), CornerRadius(3.2f, 3.2f), style = st)
            val back = Path().apply {
                moveTo(4.6f, 15.8f)
                cubicTo(3.4f, 15.8f, 2.8f, 15.0f, 2.8f, 13.8f)
                lineTo(2.8f, 4.8f)
                cubicTo(2.8f, 3.6f, 3.6f, 2.8f, 4.8f, 2.8f)
                lineTo(13.8f, 2.8f)
                cubicTo(15.0f, 2.8f, 15.8f, 3.4f, 15.8f, 4.6f)
            }
            drawPath(back, color, style = st)
        }
    }
}

@Composable
private fun QrDownloadIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.16f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val trayFill = Path().apply {
                moveTo(3.5f, 14.5f)
                lineTo(20.5f, 14.5f)
                lineTo(20.5f, 17.8f)
                cubicTo(20.5f, 19.5f, 19.2f, 20.8f, 17.5f, 20.8f)
                lineTo(6.5f, 20.8f)
                cubicTo(4.8f, 20.8f, 3.5f, 19.5f, 3.5f, 17.8f)
                close()
            }
            drawPath(trayFill, fill)
            val tray = Path().apply {
                moveTo(20.5f, 14.5f)
                lineTo(20.5f, 17.8f)
                cubicTo(20.5f, 19.5f, 19.2f, 20.8f, 17.5f, 20.8f)
                lineTo(6.5f, 20.8f)
                cubicTo(4.8f, 20.8f, 3.5f, 19.5f, 3.5f, 17.8f)
                lineTo(3.5f, 14.5f)
            }
            drawPath(tray, color, style = st)
            val arrow = Path().apply {
                moveTo(7.4f, 10.0f)
                lineTo(12f, 14.8f)
                lineTo(16.6f, 10.0f)
            }
            drawPath(arrow, color, style = st)
            drawLine(color, Offset(12f, 14.6f), Offset(12f, 3.4f), 2.15f, StrokeCap.Round)
        }
    }
}

@Composable
private fun QrCalendarIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.16f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(fill, Offset(3.2f, 4.8f), Size(17.6f, 16.0f), CornerRadius(3.8f, 3.8f))
            drawRoundRect(color, Offset(3.2f, 4.8f), Size(17.6f, 16.0f), CornerRadius(3.8f, 3.8f), style = st)
            drawLine(color, Offset(15.6f, 2.4f), Offset(15.6f, 6.2f), 2.15f, StrokeCap.Round)
            drawLine(color, Offset(8.4f, 2.4f), Offset(8.4f, 6.2f), 2.15f, StrokeCap.Round)
            drawLine(color, Offset(3.4f, 10.0f), Offset(20.6f, 10.0f), 2.0f, StrokeCap.Round)
            drawCircle(color, 1.55f, Offset(8.5f, 15.0f))
            drawCircle(color.copy(alpha = color.alpha * 0.55f), 1.35f, Offset(13.0f, 15.0f))
        }
    }
}

@Composable
private fun QrPlusIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(12f, 5f), Offset(12f, 19f), 2.5f, StrokeCap.Round)
            drawLine(color, Offset(5f, 12f), Offset(19f, 12f), 2.5f, StrokeCap.Round)
        }
    }
}

@Composable
private fun QrTrashIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.16f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val body = Path().apply {
                moveTo(6.0f, 7.0f)
                lineTo(18.0f, 7.0f)
                lineTo(17.2f, 18.8f)
                cubicTo(17.1f, 20.2f, 15.9f, 21.2f, 14.5f, 21.2f)
                lineTo(9.5f, 21.2f)
                cubicTo(8.1f, 21.2f, 6.9f, 20.2f, 6.8f, 18.8f)
                close()
            }
            drawPath(body, fill)
            drawPath(body, color, style = st)
            drawLine(color, Offset(4.0f, 7.0f), Offset(20.0f, 7.0f), 2.1f, StrokeCap.Round)
            val lid = Path().apply {
                moveTo(9.0f, 7.0f)
                lineTo(9.0f, 4.9f)
                cubicTo(9.0f, 3.9f, 9.8f, 3.1f, 10.8f, 3.1f)
                lineTo(13.2f, 3.1f)
                cubicTo(14.2f, 3.1f, 15.0f, 3.9f, 15.0f, 4.9f)
                lineTo(15.0f, 7.0f)
            }
            drawPath(lid, color, style = st)
        }
    }
}

@Composable
private fun QrCameraOffIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.14f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val bg = Path().apply {
                moveTo(2.6f, 9.2f)
                cubicTo(2.6f, 8.0f, 3.5f, 7.1f, 4.7f, 7.1f)
                lineTo(7.1f, 7.1f)
                lineTo(9.3f, 4.2f)
                lineTo(14.7f, 4.2f)
                lineTo(16.9f, 7.1f)
                lineTo(19.3f, 7.1f)
                cubicTo(20.5f, 7.1f, 21.4f, 8.0f, 21.4f, 9.2f)
                lineTo(21.4f, 17.8f)
                cubicTo(21.4f, 19.0f, 20.5f, 19.9f, 19.3f, 19.9f)
                lineTo(4.7f, 19.9f)
                cubicTo(3.5f, 19.9f, 2.6f, 19.0f, 2.6f, 17.8f)
                close()
            }
            drawPath(bg, fill)
            val p = Path().apply {
                moveTo(7.0f, 7.1f)
                lineTo(4.7f, 7.1f)
                cubicTo(3.5f, 7.1f, 2.6f, 8.0f, 2.6f, 9.2f)
                lineTo(2.6f, 17.8f)
                cubicTo(2.6f, 19.0f, 3.5f, 19.9f, 4.7f, 19.9f)
                lineTo(19.3f, 19.9f)
            }
            drawPath(p, color, style = st)
            val p2 = Path().apply {
                moveTo(21.4f, 15.8f)
                lineTo(21.4f, 9.2f)
                cubicTo(21.4f, 8.0f, 20.5f, 7.1f, 19.3f, 7.1f)
                lineTo(16.9f, 7.1f)
                lineTo(14.7f, 4.2f)
                lineTo(9.8f, 4.2f)
            }
            drawPath(p2, color, style = st)
            drawLine(color, Offset(2.8f, 2.8f), Offset(21.2f, 21.2f), 2.15f, StrokeCap.Round)
        }
    }
}

@Composable
private fun QrCameraIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.18f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val body = Path().apply {
                moveTo(14.6f, 4.2f)
                lineTo(9.4f, 4.2f)
                lineTo(7.2f, 7.2f)
                lineTo(4.6f, 7.2f)
                cubicTo(3.3f, 7.2f, 2.4f, 8.2f, 2.4f, 9.5f)
                lineTo(2.4f, 17.7f)
                cubicTo(2.4f, 19.0f, 3.3f, 20.0f, 4.6f, 20.0f)
                lineTo(19.4f, 20.0f)
                cubicTo(20.7f, 20.0f, 21.6f, 19.0f, 21.6f, 17.7f)
                lineTo(21.6f, 9.5f)
                cubicTo(21.6f, 8.2f, 20.7f, 7.2f, 19.4f, 7.2f)
                lineTo(16.8f, 7.2f)
                close()
            }
            drawPath(body, fill)
            drawPath(body, color, style = st)
            drawCircle(color.copy(alpha = color.alpha * 0.24f), 3.4f, Offset(12f, 13.2f))
            drawCircle(color, 3.4f, Offset(12f, 13.2f), style = st)
            drawCircle(color, 1.0f, Offset(17.8f, 10.4f))
        }
    }
}

@Composable
private fun QrImageUpIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.14f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(fill, Offset(3.0f, 3.2f), Size(18.0f, 17.6f), CornerRadius(4.2f, 4.2f))
            drawRoundRect(color, Offset(3.0f, 3.2f), Size(18.0f, 17.6f), CornerRadius(4.2f, 4.2f), style = st)
            drawCircle(color, 1.9f, Offset(8.6f, 8.6f))
            val m = Path().apply {
                moveTo(4.0f, 17.6f)
                lineTo(9.4f, 12.6f)
                lineTo(13.0f, 15.9f)
                lineTo(16.2f, 12.8f)
                lineTo(20.2f, 17.2f)
            }
            drawPath(m, color, style = st)
        }
    }
}

@Composable
private fun QrPasteIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.15f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val board = Path().apply {
                moveTo(4.4f, 6.2f)
                cubicTo(4.4f, 4.9f, 5.4f, 4.0f, 6.6f, 4.0f)
                lineTo(17.4f, 4.0f)
                cubicTo(18.6f, 4.0f, 19.6f, 4.9f, 19.6f, 6.2f)
                lineTo(19.6f, 19.4f)
                cubicTo(19.6f, 20.6f, 18.6f, 21.6f, 17.4f, 21.6f)
                lineTo(6.6f, 21.6f)
                cubicTo(5.4f, 21.6f, 4.4f, 20.6f, 4.4f, 19.4f)
                close()
            }
            drawPath(board, fill)
            drawRoundRect(color, Offset(8.2f, 2.2f), Size(7.6f, 3.8f), CornerRadius(1.5f, 1.5f), style = st)
            val p = Path().apply {
                moveTo(15.8f, 4.0f)
                lineTo(17.4f, 4.0f)
                cubicTo(18.6f, 4.0f, 19.6f, 4.9f, 19.6f, 6.2f)
                lineTo(19.6f, 19.4f)
                cubicTo(19.6f, 20.6f, 18.6f, 21.6f, 17.4f, 21.6f)
                lineTo(6.6f, 21.6f)
                cubicTo(5.4f, 21.6f, 4.4f, 20.6f, 4.4f, 19.4f)
                lineTo(4.4f, 6.2f)
                cubicTo(4.4f, 4.9f, 5.4f, 4.0f, 6.6f, 4.0f)
                lineTo(8.2f, 4.0f)
            }
            drawPath(p, color, style = st)
            drawLine(color.copy(alpha = color.alpha * 0.65f), Offset(8.4f, 11.4f), Offset(15.6f, 11.4f), 1.9f, StrokeCap.Round)
            drawLine(color.copy(alpha = color.alpha * 0.65f), Offset(8.4f, 15.2f), Offset(13.2f, 15.2f), 1.9f, StrokeCap.Round)
        }
    }
}

@Composable
private fun QrRefreshIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawArc(
                color = color,
                startAngle = 210f,
                sweepAngle = 285f,
                useCenter = false,
                topLeft = Offset(3.4f, 3.4f),
                size = Size(17.2f, 17.2f),
                style = st,
            )
            val head = Path().apply {
                moveTo(3.2f, 4.6f)
                lineTo(3.6f, 9.2f)
                lineTo(8.2f, 8.6f)
            }
            drawPath(head, color, style = st)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrDataSyncModal(
    prefs: SharedPreferences,
    sound: SoundEngine,
    open: Boolean,
    onClose: () -> Unit,
    jobType: String?,
    calcType: String? = null,
    defaultWorkerId: Int?,
    defaultOwnerId: Int?,
    onToast: ((String, Boolean) -> Unit)? = null,
    onRecordsChanged: (() -> Unit)? = null,
    /** Inject ZXing/ML Kit QR bitmap generator: (encoded, sizePx) -> Bitmap? */
    qrBitmapGenerator: ((String, Int) -> Bitmap?)? = null,
    /** Inject native CameraX QR live preview */
    qrCameraPreviewContent: (@Composable BoxScope.(onDecoded: (String) -> Unit) -> Unit)? = null,
    onPickQrImage: ((onDecoded: (String?) -> Unit) -> Unit)? = null,
    /** Inject native CameraX Document capture preview */
    docCameraPreviewContent: (@Composable BoxScope.() -> Unit)? = null,
    onCaptureDocFrame: ((onBitmapReady: (Bitmap?) -> Unit) -> Unit)? = null,
    onPickDocImage: ((onBitmapReady: (Bitmap?) -> Unit) -> Unit)? = null,
    onRunDocOcr: (suspend (bitmap: Bitmap, onProgress: (Int) -> Unit) -> String)? = null,
) {
    if (!open) return

    val context = LocalContext.current
    val t = useT()
    val statusColors = rememberStatusColors()
    val localData = useLocalData()
    val scope = rememberCoroutineScope()

    fun notifyToast(message: String, isError: Boolean = false) {
        if (onToast != null) {
            onToast(message, isError)
        } else {
            Toast.makeText(
                context,
                message,
                if (isError) Toast.LENGTH_LONG else Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val safeJobType = remember(prefs, jobType, calcType) {
        if (!jobType.isNullOrEmpty() && isHaiKhoanJob(prefs, jobType, calcType)) jobType else "hai_ca_phe"
    }

    var activeTab by remember { mutableStateOf(SyncTab.Scan) }

    // Tab 1: Scan
    var scanCamState by remember { mutableStateOf(if (qrCameraPreviewContent != null) "active" else "unavailable") }
    var scanError by remember { mutableStateOf<String?>(null) }
    var pasteMode by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var lastScannedPayload by remember { mutableStateOf<SyncQrPayload?>(null) }
    var importSummary by remember { mutableStateOf<SyncImportSummary?>(null) }

    // Tab 2: Generate
    var genOwnerId by remember { mutableStateOf(defaultOwnerId ?: localData.gardenOwners.firstOrNull()?.id) }
    var genWorkerId by remember { mutableStateOf(defaultWorkerId ?: localData.workers.firstOrNull()?.id) }
    var genAllDates by remember { mutableStateOf(true) }
    var genSelectedDate by remember { mutableStateOf<String?>(null) }
    var generatedPayload by remember { mutableStateOf<SyncQrPayload?>(null) }
    var copied by remember { mutableStateOf(false) }

    // Tab 3: Doc OCR
    var docStage by remember { mutableStateOf("capture") } // "capture" | "processing" | "review"
    val docCamState = if (docCameraPreviewContent != null) "active" else "unavailable"
    var docProgress by remember { mutableIntStateOf(0) }
    var docError by remember { mutableStateOf<String?>(null) }
    var docPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var docDate by remember { mutableStateOf(getLocalTodayYmd()) }
    var showDocDatePicker by remember { mutableStateOf(false) }
    var docWorkerId by remember { mutableStateOf(defaultWorkerId) }
    var docWorkerName by remember {
        mutableStateOf(defaultWorkerId?.let { id -> localData.workers.find { it.id == id }?.name }.orEmpty())
    }
    var docOwnerId by remember { mutableStateOf(defaultOwnerId ?: localData.gardenOwners.firstOrNull()?.id) }
    var docOwnerName by remember {
        mutableStateOf(
            (defaultOwnerId ?: localData.gardenOwners.firstOrNull()?.id)
                ?.let { id -> localData.gardenOwners.find { it.id == id }?.name }
                .orEmpty(),
        )
    }
    var hadWorkersBeforeScan by remember { mutableStateOf(localData.workers.isNotEmpty()) }
    var docWorkerUnrecognized by remember { mutableStateOf(false) }
    var docDateDetected by remember { mutableStateOf(false) }
    var docColumns by remember { mutableStateOf(listOf(List(DOC_ROWS_PER_COL) { "" })) }
    var docRawText by remember { mutableStateOf("") }
    var showWorkerPickerDialog by remember { mutableStateOf(false) }
    var showOwnerPickerDialog by remember { mutableStateOf(false) }
    var showScanHistoryDialog by remember { mutableStateOf(false) }
    var scanHistoryEntries by remember { mutableStateOf<List<DocScanHistoryEntry>>(emptyList()) }
    var currentScanHistoryId by remember { mutableStateOf<String?>(null) }
    var showRawText by remember { mutableStateOf(false) }
    var showDocFullImage by remember { mutableStateOf(false) }
    var showApiSetupDialog by remember { mutableStateOf(false) }
    var apiKeyVersion by remember { mutableIntStateOf(0) }
    val hasApiKey = remember(prefs, apiKeyVersion, open) { hasGeminiApiKey(prefs) }

    LaunchedEffect(open, defaultOwnerId, defaultWorkerId) {
        if (!open) return@LaunchedEffect
        activeTab = SyncTab.Scan
        scanError = null
        importSummary = null
        lastScannedPayload = null
        pasteMode = false
        pasteText = ""

        genOwnerId = defaultOwnerId ?: localData.gardenOwners.firstOrNull()?.id
        genWorkerId = defaultWorkerId ?: localData.workers.firstOrNull()?.id
        genAllDates = true
        genSelectedDate = null
        generatedPayload = null
        copied = false

        docStage = "capture"
        docError = null
        docProgress = 0
        docPreviewBitmap = null
        docDate = getLocalTodayYmd()
        docDateDetected = false
        hadWorkersBeforeScan = localData.workers.isNotEmpty()
        docWorkerUnrecognized = false
        docWorkerId = defaultWorkerId
        docWorkerName = defaultWorkerId?.let { id -> localData.workers.find { it.id == id }?.name }.orEmpty()
        val initOwnerId = defaultOwnerId ?: localData.gardenOwners.firstOrNull()?.id
        docOwnerId = initOwnerId
        docOwnerName = initOwnerId?.let { id -> localData.gardenOwners.find { it.id == id }?.name }.orEmpty()
        docColumns = listOf(List(DOC_ROWS_PER_COL) { "" })
        docRawText = ""
        showRawText = false
        showDocFullImage = false
        showWorkerPickerDialog = false
        showOwnerPickerDialog = false
        showScanHistoryDialog = false
        currentScanHistoryId = null
        scanHistoryEntries = withContext(Dispatchers.IO) {
            DocScanHistoryStore.loadAll(context)
        }
    }

    fun syncAppData() {
        localData.reloadAll()
        onRecordsChanged?.invoke()
    }

    fun handleDecodedQrString(raw: String): Boolean {
        when (val result = decodeSyncPayload(prefs, raw)) {
            is DecodeSyncResult.Error -> {
                scanError = when (result.reason) {
                    "is_reconcile_qr" -> t("sync_qr_err_reconcile_code")
                    "not_khoan" -> t("sync_qr_err_not_khoan")
                    else -> t("sync_qr_err_invalid")
                }
                return false
            }

            is DecodeSyncResult.Ok -> {
                scanError = null
                sound.success()
                val summary = importSyncPayloadIntoLocalDb(
                    db = localData.db,
                    payload = result.payload,
                    overwriteConflicts = false,
                )
                lastScannedPayload = result.payload
                importSummary = summary
                syncAppData()

                when {
                    summary.addedDays > 0 -> onToast?.invoke("${t("sync_qr_imported_toast")} ${summary.addedDays} ${t("reconcile_qr_days_unit")}", false)
                    summary.conflictDays.isNotEmpty() -> onToast?.invoke(t("sync_qr_has_conflicts"), false)
                    else -> onToast?.invoke(t("sync_qr_already_up_to_date"), false)
                }
                return true
            }
        }
    }

    fun handleOverwriteConflicts() {
        val payload = lastScannedPayload ?: return
        sound.success()
        val summary = importSyncPayloadIntoLocalDb(
            db = localData.db,
            payload = payload,
            overwriteConflicts = true,
        )
        importSummary = summary
        syncAppData()
        onToast?.invoke("${t("sync_qr_updated_toast")} ${summary.updatedDays} ${t("reconcile_qr_days_unit")}", false)
    }

    val pairRecords = remember(prefs, localData.allRecords, genWorkerId, genOwnerId, safeJobType, calcType) {
        getKhoanRecordsForPair(
            prefs = prefs,
            records = localData.allRecords,
            workerId = genWorkerId,
            ownerId = genOwnerId,
            jobType = safeJobType,
            calcType = calcType,
        )
    }

    val availableDates = remember(pairRecords) {
        pairRecords
            .filter { r -> r.totalKg > 0.0 || r.columns.any { c -> c.any { it > 0.0 } } }
            .map { it.date }
            .distinct()
            .sortedDescending()
    }

    LaunchedEffect(genAllDates, genSelectedDate, availableDates) {
        if (!genAllDates && (genSelectedDate == null || genSelectedDate !in availableDates)) {
            genSelectedDate = availableDates.firstOrNull()
        }
    }

    val encodedSyncStr = remember(generatedPayload) {
        val p = generatedPayload
        if (p == null || p.r.isEmpty()) "" else encodeSyncPayload(p)
    }
    val isHardTooLarge = encodedSyncStr.length > SYNC_QR_MAX_HARD_BYTES
    val isSoftLarge = encodedSyncStr.length > SYNC_QR_MAX_RECOMMENDED_BYTES && !isHardTooLarge

    val qrBitmap = remember(encodedSyncStr, isHardTooLarge, qrBitmapGenerator) {
        if (encodedSyncStr.isEmpty() || isHardTooLarge || qrBitmapGenerator == null) null
        else qrBitmapGenerator(encodedSyncStr, 640)
    }

    val generatedTotalKg = remember(generatedPayload) {
        generatedPayload?.let { roundKg(it.r.sumOf { d -> d.t }) } ?: 0.0
    }

    fun handleGenerateQr() {
        val owner = localData.gardenOwners.find { it.id == genOwnerId }
        val worker = localData.workers.find { it.id == genWorkerId }
        if (owner == null || worker == null) {
            notifyToast(t("sync_qr_pick_both_err"), true)
            return
        }
        val payload = buildSyncQrPayload(
            prefs = prefs,
            records = localData.allRecords,
            worker = worker,
            owner = owner,
            jobType = safeJobType,
            calcType = calcType,
            selectedDate = if (genAllDates) null else genSelectedDate,
            allDates = genAllDates,
        )
        if (payload.r.isEmpty()) {
            notifyToast(t("sync_qr_no_data_for_selection"), true)
            return
        }
        generatedPayload = payload
    }

    fun ensureApiKeyOrWarn(): Boolean {
        if (hasGeminiApiKey(prefs)) return true
        val msg = t("api_setup_required")
        docError = msg
        docStage = "capture"
        notifyToast(msg, true)
        return false
    }

    fun processDocBitmap(bitmap: Bitmap) {
        if (!ensureApiKeyOrWarn()) return
        val hadWorkersNow = localData.workers.isNotEmpty()
        hadWorkersBeforeScan = hadWorkersNow
        docError = null
        docProgress = 5
        docPreviewBitmap = bitmap
        docWorkerUnrecognized = false
        docDateDetected = false
        currentScanHistoryId = null
        docStage = "processing"
        scope.launch {
            try {
                val text = if (onRunDocOcr != null) {
                    onRunDocOcr(bitmap) { pct -> docProgress = pct }
                } else {
                    scanDocumentWithGemini(prefs, bitmap) { pct -> docProgress = pct }
                }
                val parsed = parseAiDocumentOrOcrText(
                    text = text,
                    workers = localData.workers,
                    gardenOwners = localData.gardenOwners,
                    fallbackWorkerId = null,
                    fallbackOwnerId = if (hadWorkersNow) (defaultOwnerId ?: localData.gardenOwners.firstOrNull()?.id) else null,
                    fallbackDate = "",
                )
                val detectedDate = parsed.date?.takeIf { it.isNotBlank() }
                val finalDate = detectedDate ?: getLocalTodayYmd()
                docDateDetected = detectedDate != null
                docDate = finalDate

                val rawWorker = parsed.workerName.trim()
                val resolvedWorkerId: Int?
                val resolvedWorkerName: String
                val isWorkerUnrecognized: Boolean
                if (hadWorkersNow) {
                    if (parsed.matchedWorkerId != null) {
                        resolvedWorkerId = parsed.matchedWorkerId
                        resolvedWorkerName = localData.workers.find { it.id == parsed.matchedWorkerId }?.name ?: rawWorker
                        isWorkerUnrecognized = false
                    } else {
                        resolvedWorkerId = null
                        resolvedWorkerName = rawWorker
                        isWorkerUnrecognized = true
                    }
                } else {
                    resolvedWorkerId = null
                    resolvedWorkerName = rawWorker
                    isWorkerUnrecognized = rawWorker.isEmpty()
                }
                docWorkerId = resolvedWorkerId
                docWorkerName = resolvedWorkerName
                docWorkerUnrecognized = isWorkerUnrecognized

                val resolvedOwnerId: Int?
                val resolvedOwnerName: String
                if (hadWorkersNow) {
                    val chosenId = parsed.matchedOwnerId ?: defaultOwnerId ?: localData.gardenOwners.firstOrNull()?.id
                    resolvedOwnerId = chosenId
                    resolvedOwnerName = localData.gardenOwners.find { it.id == chosenId }?.name.orEmpty()
                } else {
                    resolvedOwnerId = parsed.matchedOwnerId ?: defaultOwnerId
                    resolvedOwnerName = parsed.ownerName.trim().ifEmpty {
                        resolvedOwnerId?.let { id -> localData.gardenOwners.find { it.id == id }?.name }.orEmpty()
                    }
                }
                docOwnerId = resolvedOwnerId
                docOwnerName = resolvedOwnerName

                val resolvedRawText = parsed.rawText.ifEmpty { text }
                docRawText = resolvedRawText
                docColumns = parsed.columns

                // Save every scan immediately into Scan History
                val scannedTotalKg = computeColumnsTotalKg(stringColumnsToNumeric(parsed.columns))
                val resolvedCalcType = if (safeJobType == "hai_ca_phe" || safeJobType == "hai_tieu") null else calcType
                val savedEntry = withContext(Dispatchers.IO) {
                    DocScanHistoryStore.saveEntry(
                        context = context,
                        bitmap = bitmap,
                        date = finalDate,
                        workerName = resolvedWorkerName,
                        ownerName = resolvedOwnerName,
                        columns = parsed.columns,
                        totalKg = scannedTotalKg,
                        rawText = resolvedRawText,
                        workerRecognized = !isWorkerUnrecognized,
                        workerId = resolvedWorkerId,
                        ownerId = resolvedOwnerId,
                        imported = false,
                        jobType = safeJobType,
                        calcType = resolvedCalcType,
                    )
                }
                currentScanHistoryId = savedEntry.id
                scanHistoryEntries = listOf(savedEntry) + scanHistoryEntries.filterNot { it.id == savedEntry.id }

                if (isWorkerUnrecognized) {
                    notifyToast(t("scan_worker_not_recognized"), false)
                }
                docStage = "review"
            } catch (err: Throwable) {
                val rawMsg = err.message.orEmpty()
                val msg = if (rawMsg == "MISSING_API_KEY") {
                    t("api_setup_required")
                } else {
                    rawMsg.takeIf { it.isNotBlank() }?.take(140) ?: t("sync_qr_doc_ocr_failed")
                }
                docError = msg
                docStage = "capture"
                notifyToast(msg, true)
            }
        }
    }

    val docColSums = remember(docColumns) {
        docColumns.map { col ->
            roundKg(
                col.sumOf { cell ->
                    val n = cell.replace(",", ".").toDoubleOrNull()
                    if (n != null && n.isFinite() && n > 0.0) n else 0.0
                },
            )
        }
    }
    val docGrandTotal = remember(docColSums) { roundKg(docColSums.sum()) }

    fun handleConfirmDocImport() {
        val numericCols = stringColumnsToNumeric(docColumns)
        if (numericCols.isEmpty()) {
            onToast?.invoke(t("sync_qr_doc_no_nums"), true)
            return
        }
        var finalWorkerId = docWorkerId
        val trimmedWorker = docWorkerName.trim()
        if (finalWorkerId == null) {
            if (hadWorkersBeforeScan) {
                notifyToast(t("scan_worker_pick_manual_toast"), true)
                showWorkerPickerDialog = true
                return
            }
            if (trimmedWorker.isEmpty()) {
                onToast?.invoke(t("sync_qr_doc_pick_worker"), true)
                return
            }
            val existing = findBestLocalWorkerMatch(trimmedWorker, localData.db.getWorkers())
            finalWorkerId = existing?.id ?: localData.createWorker(trimmedWorker).id
        }
        val finalWorkerNameDisplay = localData.db.getWorkers().find { it.id == finalWorkerId }?.name ?: trimmedWorker

        var finalOwnerId = docOwnerId
        val trimmedOwner = docOwnerName.trim()
        if (finalOwnerId == null) {
            val ownersNow = localData.db.getGardenOwners()
            finalOwnerId = if (!hadWorkersBeforeScan && trimmedOwner.isNotEmpty()) {
                val match = findBestLocalOwnerMatch(trimmedOwner, ownersNow)
                match?.id ?: localData.createGardenOwner(trimmedOwner).id
            } else if (ownersNow.isNotEmpty()) {
                ownersNow.first().id
            } else {
                val fallbackLabel = trimmedOwner.ifEmpty { t("garden_label") }
                val match = findBestLocalOwnerMatch(fallbackLabel, ownersNow)
                match?.id ?: localData.createGardenOwner(fallbackLabel).id
            }
        }
        val finalOwnerNameDisplay = localData.db.getGardenOwners().find { it.id == finalOwnerId }?.name ?: trimmedOwner
        val finalDateStr = docDate.ifEmpty { getLocalTodayYmd() }
        val finalTotalKg = computeColumnsTotalKg(numericCols)

        localData.upsertRecord(
            RecordInput(
                workerId = finalWorkerId,
                gardenOwnerId = finalOwnerId,
                date = finalDateStr,
                columns = numericCols,
                jobType = safeJobType,
                hasJobType = true,
                calcType = if (safeJobType == "hai_ca_phe" || safeJobType == "hai_tieu") null else calcType,
                hasCalcType = true,
            ),
        )

        val histId = currentScanHistoryId
        val resolvedCalcType = if (safeJobType == "hai_ca_phe" || safeJobType == "hai_tieu") null else calcType
        if (histId != null) {
            val colsSnapshot = docColumns
            scope.launch {
                val updated = withContext(Dispatchers.IO) {
                    DocScanHistoryStore.updateEntry(
                        context = context,
                        entryId = histId,
                        date = finalDateStr,
                        workerName = finalWorkerNameDisplay,
                        ownerName = finalOwnerNameDisplay,
                        columns = colsSnapshot,
                        totalKg = finalTotalKg,
                        workerId = finalWorkerId,
                        ownerId = finalOwnerId,
                        imported = true,
                        jobType = safeJobType,
                        calcType = resolvedCalcType,
                    )
                }
                scanHistoryEntries = updated
            }
        }

        sound.success()
        syncAppData()
        onToast?.invoke("${t("sync_qr_doc_saved")} · $finalTotalKg kg", false)
        onClose()
    }

    fun handleSaveDocForLater() {
        val finalDateStr = docDate.ifEmpty { getLocalTodayYmd() }
        val resolvedWorkerName = docWorkerId
            ?.let { id -> localData.workers.find { it.id == id }?.name }
            ?: docWorkerName.trim()
        val resolvedOwnerName = docOwnerId
            ?.let { id -> localData.gardenOwners.find { it.id == id }?.name }
            ?: docOwnerName.trim()
        val colsSnapshot = docColumns
        val totalSnapshot = docGrandTotal
        val resolvedCalcType = if (safeJobType == "hai_ca_phe" || safeJobType == "hai_tieu") null else calcType
        val histId = currentScanHistoryId
        val bmp = docPreviewBitmap
        val rawSnapshot = docRawText
        val wId = docWorkerId
        val oId = docOwnerId

        scope.launch {
            if (histId != null) {
                val updated = withContext(Dispatchers.IO) {
                    DocScanHistoryStore.updateEntry(
                        context = context,
                        entryId = histId,
                        date = finalDateStr,
                        workerName = resolvedWorkerName,
                        ownerName = resolvedOwnerName,
                        columns = colsSnapshot,
                        totalKg = totalSnapshot,
                        workerId = wId,
                        ownerId = oId,
                        imported = false,
                        jobType = safeJobType,
                        calcType = resolvedCalcType,
                    )
                }
                scanHistoryEntries = updated
            } else if (bmp != null) {
                val saved = withContext(Dispatchers.IO) {
                    DocScanHistoryStore.saveEntry(
                        context = context,
                        bitmap = bmp,
                        date = finalDateStr,
                        workerName = resolvedWorkerName,
                        ownerName = resolvedOwnerName,
                        columns = colsSnapshot,
                        totalKg = totalSnapshot,
                        rawText = rawSnapshot,
                        workerRecognized = resolvedWorkerName.isNotEmpty(),
                        workerId = wId,
                        ownerId = oId,
                        imported = false,
                        jobType = safeJobType,
                        calcType = resolvedCalcType,
                    )
                }
                currentScanHistoryId = saved.id
                scanHistoryEntries = listOf(saved) + scanHistoryEntries.filterNot { it.id == saved.id }
            }
            sound.select()
            notifyToast(t("sync_qr_doc_saved_later_toast"), false)
            docStage = "capture"
        }
    }

    fun handleImportFromHistory(entry: DocScanHistoryEntry) {
        val numericCols = stringColumnsToNumeric(entry.columns)
        if (numericCols.isEmpty()) {
            notifyToast(t("sync_qr_doc_no_nums"), true)
            return
        }

        val workersNow = localData.db.getWorkers()
        var finalWorkerId: Int? = entry.workerId?.takeIf { id -> workersNow.any { it.id == id } }
        if (finalWorkerId == null && entry.workerName.isNotBlank()) {
            finalWorkerId = findBestLocalWorkerMatch(entry.workerName, workersNow)?.id
        }
        if (finalWorkerId == null && workersNow.isEmpty() && entry.workerName.isNotBlank()) {
            finalWorkerId = localData.createWorker(entry.workerName.trim()).id
        }

        if (finalWorkerId == null) {
            // Cannot auto-resolve worker -> open the scan in Review view with picker open
            showScanHistoryDialog = false
            activeTab = SyncTab.Doc
            hadWorkersBeforeScan = workersNow.isNotEmpty()
            docDate = entry.date.ifBlank { getLocalTodayYmd() }
            docDateDetected = false
            docWorkerId = null
            docWorkerName = entry.workerName
            docWorkerUnrecognized = true
            val ownersNow = localData.db.getGardenOwners()
            val matchedOwnerId = entry.ownerId?.takeIf { id -> ownersNow.any { it.id == id } }
                ?: (if (entry.ownerName.isNotBlank()) findBestLocalOwnerMatch(entry.ownerName, ownersNow)?.id else null)
                ?: defaultOwnerId
                ?: ownersNow.firstOrNull()?.id
            docOwnerId = matchedOwnerId
            docOwnerName = matchedOwnerId?.let { id -> ownersNow.find { it.id == id }?.name } ?: entry.ownerName
            docColumns = if (entry.columns.isNotEmpty()) entry.columns else listOf(List(DOC_ROWS_PER_COL) { "" })
            docRawText = entry.rawText
            currentScanHistoryId = entry.id
            docPreviewBitmap = null
            showRawText = false
            showDocFullImage = false
            docStage = "review"
            scope.launch {
                docPreviewBitmap = withContext(Dispatchers.IO) {
                    DocScanHistoryStore.loadBitmap(entry.imagePath, maxDim = 1280)
                }
            }
            notifyToast(t("scan_worker_pick_manual_toast"), true)
            showWorkerPickerDialog = workersNow.isNotEmpty()
            return
        }

        val finalWorkerNameDisplay = localData.db.getWorkers().find { it.id == finalWorkerId }?.name
            ?: entry.workerName.trim()

        val ownersNow = localData.db.getGardenOwners()
        var finalOwnerId: Int? = entry.ownerId?.takeIf { id -> ownersNow.any { it.id == id } }
        if (finalOwnerId == null && entry.ownerName.isNotBlank()) {
            finalOwnerId = findBestLocalOwnerMatch(entry.ownerName, ownersNow)?.id
        }
        if (finalOwnerId == null) {
            finalOwnerId = defaultOwnerId?.takeIf { id -> ownersNow.any { it.id == id } }
                ?: ownersNow.firstOrNull()?.id
                ?: localData.createGardenOwner(entry.ownerName.trim().ifEmpty { t("garden_label") }).id
        }
        val finalOwnerNameDisplay = localData.db.getGardenOwners().find { it.id == finalOwnerId }?.name
            ?: entry.ownerName.trim()

        val finalDateStr = entry.date.ifBlank { getLocalTodayYmd() }
        val finalJobType = entry.jobType?.takeIf { it.isNotBlank() && isHaiKhoanJob(prefs, it, entry.calcType ?: calcType) }
            ?: safeJobType
        val finalCalcType = if (finalJobType == "hai_ca_phe" || finalJobType == "hai_tieu") {
            null
        } else {
            entry.calcType ?: calcType
        }
        val finalTotalKg = computeColumnsTotalKg(numericCols)

        localData.upsertRecord(
            RecordInput(
                workerId = finalWorkerId,
                gardenOwnerId = finalOwnerId,
                date = finalDateStr,
                columns = numericCols,
                jobType = finalJobType,
                hasJobType = true,
                calcType = finalCalcType,
                hasCalcType = true,
            ),
        )

        scope.launch {
            val updated = withContext(Dispatchers.IO) {
                DocScanHistoryStore.markImported(
                    context = context,
                    entryId = entry.id,
                    workerId = finalWorkerId,
                    ownerId = finalOwnerId,
                    workerName = finalWorkerNameDisplay,
                    ownerName = finalOwnerNameDisplay,
                )
            }
            scanHistoryEntries = updated
        }

        sound.success()
        syncAppData()
        showScanHistoryDialog = false
        notifyToast("${t("sync_qr_doc_saved")} · $finalTotalKg kg", false)
        onClose()
    }

    val selectedOwnerName = localData.gardenOwners.find { it.id == docOwnerId }?.name
        ?: docOwnerName.ifBlank { t("reconcile_pick_owner") }
    val selectedWorkerLabel = localData.workers.find { it.id == docWorkerId }?.name
        ?: t("reconcile_pick_worker")

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x7015171C)) // rgba(21,23,28,0.44)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val maxSheetH = maxHeight * 0.92f
            val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

            AnimatedVisibility(
                visible = true,
                enter = slideInVertically(
                    spring(dampingRatio = 28f / (2f * kotlin.math.sqrt(320f)), stiffness = 320f),
                    initialOffsetY = { it },
                ),
                exit = slideOutVertically(
                    spring(dampingRatio = 28f / (2f * kotlin.math.sqrt(320f)), stiffness = 320f),
                    targetOffsetY = { it },
                ),
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 448.dp) // max-w-md
                        .fillMaxWidth()
                        .heightIn(max = maxSheetH)
                        .clip(sheetShape)
                        .background(CN.surface)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(CN.well),
                        )
                    }

                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CN.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                when (activeTab) {
                                    SyncTab.Generate -> IcoQrGenerate(size = 20.dp, tint = CN.accent)
                                    SyncTab.Doc -> IcoDocScan(size = 20.dp, tint = CN.accent)
                                    SyncTab.Scan -> IcoQrScan(size = 20.dp, tint = CN.accent)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = t("sync_qr_title"),
                                    color = CN.ink,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.27).sp,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = t("sync_qr_khoan_only_hint"),
                                    color = CN.secondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable { onClose() },
                            contentAlignment = Alignment.Center,
                        ) {
                            QrCloseIcon(size = 16.dp, color = CN.ink)
                        }
                    }

                    // 3-Tab Segmented Capsule
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(CN.canvas)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            SyncTab.Scan to t("sync_qr_tab_scan"),
                            SyncTab.Generate to t("sync_qr_tab_generate"),
                            SyncTab.Doc to t("sync_qr_tab_doc"),
                        ).forEach { (id, label) ->
                            val active = activeTab == id
                            val iconTint = if (active) CN.inkInverse else CN.secondary
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) CN.ink else Color.Transparent)
                                    .clickable {
                                        activeTab = id
                                        scanError = null
                                        docError = null
                                    }
                                    .padding(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                when (id) {
                                    SyncTab.Scan -> IcoQrScan(14.dp, iconTint)
                                    SyncTab.Generate -> IcoQrGenerate(14.dp, iconTint)
                                    SyncTab.Doc -> IcoDocScan(14.dp, iconTint)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    color = if (active) CN.inkInverse else CN.secondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Body
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // ── TAB 1: SCAN QR ──
                        if (activeTab == SyncTab.Scan) {
                            val summary = importSummary
                            if (summary != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(26.dp))
                                        .background(CN.canvas)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        val isChanged = summary.addedDays > 0 || summary.updatedDays > 0
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(if (isChanged) statusColors.okBg else CN.well),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            QrCheckCircle2Icon(
                                                size = 20.dp,
                                                color = if (isChanged) statusColors.okFg else CN.ink,
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = when {
                                                    summary.addedDays > 0 -> "${t("sync_qr_imported_toast")} ${summary.addedDays} ${t("reconcile_qr_days_unit")}"
                                                    summary.updatedDays > 0 -> "${t("sync_qr_updated_toast")} ${summary.updatedDays} ${t("reconcile_qr_days_unit")}"
                                                    summary.conflictDays.isNotEmpty() -> t("sync_qr_has_conflicts")
                                                    else -> t("sync_qr_already_up_to_date")
                                                },
                                                color = CN.ink,
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "${summary.workerName} · ${summary.ownerName}",
                                                color = CN.secondary,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        listOf(
                                            Triple(summary.addedDays.toString(), t("sync_qr_stat_added"), statusColors.okFg),
                                            Triple((summary.unchangedDays + summary.updatedDays).toString(), t("sync_qr_stat_synced"), CN.ink),
                                            Triple(summary.conflictDays.size.toString(), t("sync_qr_stat_diff"), if (summary.conflictDays.isNotEmpty()) CN.accent else CN.secondary),
                                        ).forEach { (num, lbl, col) ->
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(CN.surface)
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Text(
                                                    text = num,
                                                    color = col,
                                                    fontSize = 18.sp,
                                                    lineHeight = 18.sp,
                                                    fontWeight = FontWeight.Black,
                                                    fontFamily = CN.fontRounded,
                                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = lbl,
                                                    color = CN.secondary,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }

                                    if (summary.conflictDays.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(statusColors.warnBg)
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                            ) {
                                                Text(
                                                    text = "${t("sync_qr_conflict_note")}: ${summary.conflictDays.joinToString(", ") { formatDateVi(it.d) }}",
                                                    color = statusColors.warnFg,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(CN.accent)
                                                    .clickable { handleOverwriteConflicts() },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "${t("sync_qr_overwrite_btn")} (${summary.conflictDays.size})",
                                                    color = Color.White,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.well)
                                                .clickable {
                                                    importSummary = null
                                                    lastScannedPayload = null
                                                    scanError = null
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = t("sync_qr_scan_another"),
                                                color = CN.ink,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.ink)
                                                .clickable { onClose() },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = t("sync_qr_done_btn"),
                                                color = CN.inkInverse,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }
                                    }
                                }
                            } else if (pasteMode) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(26.dp))
                                        .background(CN.canvas)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(104.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(CN.surface)
                                            .padding(12.dp),
                                    ) {
                                        BasicTextField(
                                            value = pasteText,
                                            onValueChange = { pasteText = it },
                                            textStyle = TextStyle(
                                                color = CN.ink,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            cursorBrush = SolidColor(CN.accent),
                                            modifier = Modifier.fillMaxSize(),
                                            decorationBox = { inner ->
                                                if (pasteText.isEmpty()) {
                                                    Text(
                                                        text = "PEPHAN-SYNC1:...",
                                                        color = CN.tertiary,
                                                        fontSize = 13.sp,
                                                    )
                                                }
                                                inner()
                                            },
                                        )
                                    }

                                    scanError?.let { err ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            QrAlertCircleIcon(size = 16.dp, color = CN.accent)
                                            Text(err, color = CN.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.well)
                                                .clickable {
                                                    pasteMode = false
                                                    scanError = null
                                                }
                                                .padding(horizontal = 16.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            QrChevronLeftIcon(size = 16.dp, color = CN.ink)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.accent)
                                                .clickable { handleDecodedQrString(pasteText) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = t("sync_qr_import_now_btn"),
                                                color = Color.White,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Camera preview box
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .heightIn(max = 300.dp)
                                        .clip(RoundedCornerShape(26.dp))
                                        .background(Color(0xFF15171C)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (qrCameraPreviewContent != null && scanCamState == "active") {
                                        qrCameraPreviewContent { decoded -> handleDecodedQrString(decoded) }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.64f)
                                                .aspectRatio(1f)
                                                .border(3.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(24.dp)),
                                        )
                                    } else {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            QrCameraOffIcon(size = 32.dp, color = Color.White.copy(alpha = 0.8f))
                                            Text(
                                                text = if (scanCamState == "denied") t("reconcile_qr_camera_denied") else t("reconcile_qr_camera_unavailable"),
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                textAlign = TextAlign.Center,
                                            )
                                            Text(
                                                text = t("sync_qr_cam_fallback_hint"),
                                                color = Color.White.copy(alpha = 0.75f),
                                                fontSize = 12.sp,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = t("sync_qr_scan_desc"),
                                    color = CN.secondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CN.fontRounded,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp),
                                )

                                scanError?.let { err ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(statusColors.warnBg)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        QrAlertCircleIcon(size = 16.dp, color = statusColors.warnFg)
                                        Text(err, color = statusColors.warnFg, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(CN.well)
                                            .clickable {
                                                val picker = onPickQrImage
                                                if (picker == null) {
                                                    val msg = "Không mở được thư viện ảnh"
                                                    scanError = msg
                                                    notifyToast(msg, true)
                                                } else {
                                                    picker { decoded ->
                                                        if (!decoded.isNullOrEmpty()) {
                                                            handleDecodedQrString(decoded)
                                                        } else {
                                                            val msg = t("reconcile_qr_not_found_img")
                                                            scanError = msg
                                                            notifyToast(msg, true)
                                                        }
                                                    }
                                                }
                                            },
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        QrImageUpIcon(size = 16.dp, color = CN.ink)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = t("reconcile_qr_pick_image"),
                                            color = CN.ink,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(CN.well)
                                            .clickable {
                                                pasteMode = true
                                                scanError = null
                                            },
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        QrPasteIcon(size = 16.dp, color = CN.ink)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = t("reconcile_qr_paste_btn"),
                                            color = CN.ink,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        // ── TAB 2: GENERATE QR ──
                        if (activeTab == SyncTab.Generate) {
                            val payload = generatedPayload
                            if (payload != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(26.dp))
                                        .background(CN.canvas)
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .height(32.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.surface)
                                                .clickable { generatedPayload = null }
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            QrChevronLeftIcon(size = 14.dp, color = CN.ink)
                                            Text(
                                                text = t("reconcile_qr_back"),
                                                color = CN.ink,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.accentSoft)
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                        ) {
                                            Text(
                                                text = "$generatedTotalKg kg · ${payload.r.size} ${t("reconcile_qr_days_unit")}",
                                                color = CN.accent,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = payload.n,
                                            color = CN.ink,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                        )
                                        Text(
                                            text = "${payload.g} · ${if (genAllDates) t("sync_qr_all_dates") else payload.r.firstOrNull()?.let { formatDateVi(it.d) }.orEmpty()}",
                                            color = CN.secondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }

                                    if (isHardTooLarge) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(statusColors.warnBg)
                                                .padding(16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            QrAlertCircleIcon(size = 24.dp, color = statusColors.warnFg)
                                            Text(
                                                text = t("reconcile_qr_too_large_title"),
                                                color = statusColors.warnFg,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                textAlign = TextAlign.Center,
                                            )
                                            Text(
                                                text = t("sync_qr_pick_fewer_dates"),
                                                color = statusColors.warnFg,
                                                fontSize = 12.sp,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .widthIn(max = 260.dp)
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(Color.White)
                                                .padding(12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (qrBitmap != null) {
                                                Image(
                                                    bitmap = qrBitmap.asImageBitmap(),
                                                    contentDescription = t("sync_qr_tab_generate"),
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(Color(0xFFECEEF2))
                                                        .padding(16.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                                                ) {
                                                    QrAlertCircleIcon(size = 24.dp, color = Color(0xFFB55A4A))
                                                    Text(
                                                        text = "Không tạo được mã QR",
                                                        color = Color(0xFF2A2D34),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = CN.fontRounded,
                                                        textAlign = TextAlign.Center,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (isSoftLarge) {
                                        Text(
                                            text = t("sync_qr_dense_hint"),
                                            color = CN.accent,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center,
                                        )
                                    }

                                    Text(
                                        text = t("sync_qr_show_hint"),
                                        color = CN.secondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (copied) statusColors.okBg else CN.surface)
                                                .clickable {
                                                    val ok = copyTextNative(context, encodedSyncStr, "Mã đồng bộ PEPHAN")
                                                    if (ok) {
                                                        copied = true
                                                        onToast?.invoke(t("reconcile_qr_copied"), false)
                                                        scope.launch {
                                                            delay(1800)
                                                            copied = false
                                                        }
                                                    } else {
                                                        onToast?.invoke(t("reconcile_qr_copy_fail"), true)
                                                    }
                                                },
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (copied) {
                                                QrCheckIcon(size = 16.dp, color = statusColors.okFg)
                                            } else {
                                                QrCopyIcon(size = 16.dp, color = CN.ink)
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (copied) t("reconcile_qr_copied") else t("reconcile_qr_copy_btn"),
                                                color = if (copied) statusColors.okFg else CN.ink,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }

                                        val saveEnabled = qrBitmap != null
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .alpha(if (saveEnabled) 1f else 0.4f)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.ink)
                                                .clickable(enabled = saveEnabled) {
                                                    val bmp = qrBitmap ?: return@clickable
                                                    val datePart = if (genAllDates) "tat-ca-ngay" else genSelectedDate ?: "ngay"
                                                    val fileName = "pephan-sync-${payload.n.replace(Regex("\\s+"), "-")}-$datePart.png"
                                                    val res = saveImageNative(context, fileName, bitmapToPngDataUrl(bmp))
                                                    if (res.saved) {
                                                        notifyToast("Đã lưu ảnh QR vào thư viện", false)
                                                    } else if (!res.canceled) {
                                                        notifyToast("Không lưu được ảnh QR", true)
                                                    }
                                                },
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            QrDownloadIcon(size = 16.dp, color = CN.inkInverse)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = t("reconcile_qr_save_btn"),
                                                color = CN.inkInverse,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Owners selection
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CN.canvas)
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = t("garden_label"),
                                        color = CN.secondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                    if (localData.gardenOwners.isEmpty()) {
                                        Text(t("add_in_settings"), color = CN.tertiary, fontSize = 12.5.sp)
                                    } else {
                                        FlowRow(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 112.dp)
                                                .verticalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            localData.gardenOwners.forEach { g ->
                                                val active = genOwnerId == g.id
                                                Row(
                                                    modifier = Modifier
                                                        .height(36.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(if (active) CN.ink else CN.surface)
                                                        .clickable { genOwnerId = g.id }
                                                        .padding(start = 6.dp, end = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    OwnerAvatarIcon(prefs = prefs, size = 24.dp, onWell = !active, ownerId = g.id)
                                                    Text(
                                                        text = g.name,
                                                        color = if (active) CN.inkInverse else CN.ink,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.widthIn(max = 140.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Workers selection
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CN.canvas)
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = t("worker_label"),
                                        color = CN.secondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                    if (localData.workers.isEmpty()) {
                                        Text(t("add_in_settings"), color = CN.tertiary, fontSize = 12.5.sp)
                                    } else {
                                        FlowRow(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 124.dp)
                                                .verticalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            localData.workers.forEach { w ->
                                                val active = genWorkerId == w.id
                                                Row(
                                                    modifier = Modifier
                                                        .height(36.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(if (active) CN.ink else CN.surface)
                                                        .clickable { genWorkerId = w.id }
                                                        .padding(start = 6.dp, end = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    WorkerAvatarIcon(prefs = prefs, size = 24.dp, inverted = active, workerId = w.id)
                                                    Text(
                                                        text = w.name,
                                                        color = if (active) CN.inkInverse else CN.ink,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.widthIn(max = 140.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Date selection
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CN.canvas)
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            QrCalendarIcon(size = 14.dp, color = CN.secondary)
                                            Text(
                                                text = t("sync_qr_date_section"),
                                                color = CN.secondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }
                                        Text(
                                            text = "${availableDates.size} ${t("reconcile_qr_days_unit")}",
                                            color = CN.secondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        )
                                    }

                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 112.dp)
                                            .verticalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .height(32.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (genAllDates) CN.accent else CN.surface)
                                                .clickable { genAllDates = true }
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = t("sync_qr_all_dates"),
                                                color = if (genAllDates) Color.White else CN.ink,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }

                                        availableDates.forEach { d ->
                                            val active = !genAllDates && genSelectedDate == d
                                            Box(
                                                modifier = Modifier
                                                    .height(32.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(if (active) CN.ink else CN.surface)
                                                    .clickable {
                                                        genAllDates = false
                                                        genSelectedDate = d
                                                    }
                                                    .padding(horizontal = 12.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = formatDateVi(d),
                                                    color = if (active) CN.inkInverse else CN.ink,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                )
                                            }
                                        }
                                    }

                                    if (availableDates.isEmpty()) {
                                        Text(
                                            text = t("sync_qr_no_data_for_selection"),
                                            color = CN.tertiary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }

                                val canGen = genOwnerId != null && genWorkerId != null && availableDates.isNotEmpty()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .alpha(if (canGen) 1f else 0.6f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(CN.ink)
                                        .clickable { handleGenerateQr() },
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IcoQrGenerate(size = 18.dp, tint = CN.inkInverse)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = t("sync_qr_generate_btn"),
                                        color = CN.inkInverse,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                            }
                        }

                        // ── TAB 3: DOCUMENT SCAN (CAMERA -> 5-ROW COLUMNS) ──
                        if (activeTab == SyncTab.Doc) {
                            when (docStage) {
                                "capture" -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        DocScanHistoryButton(
                                            count = scanHistoryEntries.size,
                                            onClick = { showScanHistoryDialog = true },
                                        )
                                        ApiSetupGearButton(
                                            hasApiKey = hasApiKey,
                                            onClick = { showApiSetupDialog = true },
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(4f / 3f)
                                            .clip(RoundedCornerShape(26.dp))
                                            .background(Color(0xFF15171C)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (docCameraPreviewContent != null) {
                                            docCameraPreviewContent()
                                            Canvas(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(16.dp),
                                            ) {
                                                drawRoundRect(
                                                    color = Color.White.copy(alpha = 0.65f),
                                                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                                                    style = Stroke(
                                                        width = 2.dp.toPx(),
                                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                                                    ),
                                                )
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                QrCameraOffIcon(size = 32.dp, color = Color.White.copy(alpha = 0.8f))
                                                Text(
                                                    text = t("reconcile_qr_camera_unavailable"),
                                                    color = Color.White,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                    textAlign = TextAlign.Center,
                                                )
                                                Text(
                                                    text = t("sync_qr_doc_upload_hint"),
                                                    color = Color.White.copy(alpha = 0.75f),
                                                    fontSize = 12.sp,
                                                    textAlign = TextAlign.Center,
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = t("sync_qr_doc_desc"),
                                        color = CN.secondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    docError?.let { err ->
                                        val isMissingApi = err == t("api_setup_required")
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(statusColors.warnBg)
                                                .then(
                                                    if (isMissingApi) {
                                                        Modifier.clickable { showApiSetupDialog = true }
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            QrAlertCircleIcon(size = 16.dp, color = statusColors.warnFg)
                                            Text(err, color = statusColors.warnFg, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (docCamState == "active" && onCaptureDocFrame != null) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(CN.accent)
                                                    .clickable {
                                                        if (!ensureApiKeyOrWarn()) return@clickable
                                                        onCaptureDocFrame { bmp ->
                                                            if (bmp != null) processDocBitmap(bmp)
                                                        }
                                                    },
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                QrCameraIcon(size = 18.dp, color = Color.White)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = t("sync_qr_doc_capture_btn"),
                                                    color = Color.White,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .then(if (docCamState == "active") Modifier else Modifier.weight(1f))
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.well)
                                                .clickable {
                                                    if (!ensureApiKeyOrWarn()) return@clickable
                                                    onPickDocImage?.invoke { bmp ->
                                                        if (bmp != null) processDocBitmap(bmp)
                                                    }
                                                }
                                                .padding(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            QrImageUpIcon(size = 16.dp, color = CN.ink)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = t("sync_qr_doc_pick_photo"),
                                                color = CN.ink,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }
                                    }
                                }

                                "processing" -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(26.dp))
                                            .background(CN.canvas)
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        docPreviewBitmap?.let { bmp ->
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(width = 128.dp, height = 96.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .alpha(0.85f),
                                            )
                                        }
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            color = CN.accent,
                                            strokeWidth = 3.dp,
                                        )
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "${t("sync_qr_doc_scanning")} $docProgress%",
                                                color = CN.ink,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(CN.well),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxHeight()
                                                        .fillMaxWidth((docProgress.coerceIn(0, 100) / 100f))
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(CN.accent),
                                                )
                                            }
                                        }
                                    }
                                }

                                else -> { // review
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .height(32.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.well)
                                                .clickable { docStage = "capture" }
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            QrRefreshIcon(size = 14.dp, color = CN.ink)
                                            Text(
                                                text = t("sync_qr_doc_rescan"),
                                                color = CN.ink,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.accentSoft)
                                                .padding(horizontal = 12.dp, vertical = 4.dp),
                                        ) {
                                            Text(
                                                text = "${t("totals_title")}: $docGrandTotal kg",
                                                color = CN.accent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                            )
                                        }
                                    }

                                    // Scanned Document Image Preview (tap to zoom full screen)
                                    docPreviewBitmap?.let { bmp ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 140.dp, max = 230.dp)
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(Color(0xFF15171C))
                                                .clickable { showDocFullImage = true },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = t("scan_preview_image_title"),
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(
                                                        (bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f))
                                                            .coerceIn(0.75f, 1.9f),
                                                    ),
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xB815171C))
                                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                CnDocImageIcon(size = 13.dp, color = Color.White)
                                                Text(
                                                    text = t("scan_preview_image_title"),
                                                    color = Color.White,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = CN.fontRounded,
                                                )
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xB815171C))
                                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                CnDocExpandIcon(size = 13.dp, color = Color.White)
                                                Text(
                                                    text = t("scan_hist_tap_zoom_hint"),
                                                    color = Color.White,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = CN.fontRounded,
                                                )
                                            }
                                        }
                                    }

                                    // Worker + Date + Owner card
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(CN.canvas)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        if (docWorkerUnrecognized) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(statusColors.warnBg)
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                CnDocWarningIcon(size = 16.dp, color = statusColors.warnFg)
                                                Text(
                                                    text = t("scan_worker_not_recognized"),
                                                    color = statusColors.warnFg,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = 16.sp,
                                                )
                                            }
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = t("worker_label"),
                                                color = CN.secondary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                            if (!hadWorkersBeforeScan) {
                                                // First-time app use: allow typing worker name (will be saved into the app)
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(42.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(CN.surface)
                                                        .padding(horizontal = 14.dp),
                                                    contentAlignment = Alignment.CenterStart,
                                                ) {
                                                    BasicTextField(
                                                        value = docWorkerName,
                                                        onValueChange = { v ->
                                                            docWorkerName = v
                                                            docWorkerId = null
                                                            if (v.trim().isNotEmpty()) {
                                                                docWorkerUnrecognized = false
                                                            }
                                                        },
                                                        singleLine = true,
                                                        textStyle = TextStyle(
                                                            color = CN.ink,
                                                            fontSize = 14.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = CN.fontRounded,
                                                        ),
                                                        cursorBrush = SolidColor(CN.accent),
                                                        modifier = Modifier.fillMaxWidth(),
                                                        decorationBox = { inner ->
                                                            if (docWorkerName.isEmpty()) {
                                                                Text(
                                                                    text = t("sync_qr_doc_worker_ph"),
                                                                    color = CN.tertiary,
                                                                    fontSize = 14.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                )
                                                            }
                                                            inner()
                                                        },
                                                    )
                                                }
                                            } else {
                                                // Existing workers in app: select from picker (+ Add new worker inside dialog)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(42.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(CN.surface)
                                                        .then(
                                                            if (docWorkerId == null) {
                                                                Modifier.border(1.dp, statusColors.warnFg.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                                                            } else Modifier,
                                                        )
                                                        .clickable { showWorkerPickerDialog = true }
                                                        .padding(horizontal = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    if (docWorkerId != null) {
                                                        WorkerAvatarIcon(
                                                            prefs = prefs,
                                                            size = 28.dp,
                                                            workerId = docWorkerId,
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(CN.well),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            WorkerSilhouetteSvg(
                                                                size = 15.dp,
                                                                color = CN.secondary,
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = selectedWorkerLabel,
                                                        color = if (docWorkerId != null) CN.ink else CN.tertiary,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    CnDocChevronDownIcon(size = 15.dp, color = CN.secondary)
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                ) {
                                                    Text(
                                                        text = t("sync_qr_doc_date_label"),
                                                        color = CN.secondary,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                    )
                                                    if (docDateDetected) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(CircleShape)
                                                                .background(statusColors.okBg)
                                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                                        ) {
                                                            Text(
                                                                text = t("scan_date_detected_badge"),
                                                                color = statusColors.okFg,
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontFamily = CN.fontRounded,
                                                            )
                                                        }
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(42.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(CN.surface)
                                                        .clickable { showDocDatePicker = true }
                                                        .padding(horizontal = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    QrCalendarIcon(size = 14.dp, color = CN.accent)
                                                    Text(
                                                        text = formatDateVi(docDate),
                                                        color = CN.ink,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = t("garden_label"),
                                                    color = CN.secondary,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                )
                                                if (!hadWorkersBeforeScan) {
                                                    // First-time app use (no workers added yet): allow typing owner name
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(42.dp)
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(CN.surface)
                                                            .padding(horizontal = 12.dp),
                                                        contentAlignment = Alignment.CenterStart,
                                                    ) {
                                                        BasicTextField(
                                                            value = docOwnerName,
                                                            onValueChange = { v ->
                                                                docOwnerName = v
                                                                docOwnerId = null
                                                            },
                                                            singleLine = true,
                                                            textStyle = TextStyle(
                                                                color = CN.ink,
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontFamily = CN.fontRounded,
                                                            ),
                                                            cursorBrush = SolidColor(CN.accent),
                                                            modifier = Modifier.fillMaxWidth(),
                                                            decorationBox = { inner ->
                                                                if (docOwnerName.isEmpty()) {
                                                                    Text(
                                                                        text = t("scan_owner_input_ph"),
                                                                        color = CN.tertiary,
                                                                        fontSize = 12.5.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                    )
                                                                }
                                                                inner()
                                                            },
                                                        )
                                                    }
                                                } else {
                                                    // Existing workers in app: NO editing owner text, picker only (+ Add new owner at the very end)
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(42.dp)
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(CN.surface)
                                                            .clickable { showOwnerPickerDialog = true }
                                                            .padding(horizontal = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        if (docOwnerId != null) {
                                                            OwnerAvatarIcon(
                                                                prefs = prefs,
                                                                size = 26.dp,
                                                                ownerId = docOwnerId,
                                                            )
                                                        } else {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(26.dp)
                                                                    .clip(CircleShape)
                                                                    .background(CN.well),
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                OwnerSilhouetteSvg(
                                                                    size = 14.dp,
                                                                    color = CN.secondary,
                                                                    accentColor = CN.accent,
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = selectedOwnerName,
                                                            color = if (docOwnerId != null) CN.ink else CN.tertiary,
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontFamily = CN.fontRounded,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                        CnDocChevronDownIcon(size = 14.dp, color = CN.secondary)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Scanned 5-row columns grid
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(CN.canvas)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = t("sync_qr_doc_grid_title"),
                                                color = CN.secondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .height(28.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(CN.surface)
                                                    .clickable {
                                                        docColumns = docColumns + listOf(List(DOC_ROWS_PER_COL) { "" })
                                                    }
                                                    .padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                QrPlusIcon(size = 12.dp, color = CN.ink)
                                                Text(
                                                    text = t("sync_qr_doc_add_col"),
                                                    color = CN.ink,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            docColumns.forEachIndexed { ci, col ->
                                                Column(
                                                    modifier = Modifier
                                                        .width(86.dp)
                                                        .clip(RoundedCornerShape(20.dp))
                                                        .background(CN.well)
                                                        .padding(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 4.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(
                                                            text = "C${ci + 1}",
                                                            color = CN.secondary,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontFamily = CN.fontRounded,
                                                        )
                                                        if (docColumns.size > 1) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(18.dp)
                                                                    .clip(CircleShape)
                                                                    .clickable {
                                                                        docColumns = docColumns.filterIndexed { i, _ -> i != ci }
                                                                    },
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                QrTrashIcon(size = 12.dp, color = CN.secondary)
                                                            }
                                                        }
                                                    }

                                                    for (ri in 0 until DOC_ROWS_PER_COL) {
                                                        val cellVal = col.getOrNull(ri).orEmpty()
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(36.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .background(CN.surface),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            BasicTextField(
                                                                value = cellVal,
                                                                onValueChange = { raw ->
                                                                    val sanitized = raw.replace(Regex("[^0-9.,]"), "")
                                                                    docColumns = docColumns.mapIndexed { idx, c ->
                                                                        if (idx == ci) {
                                                                            c.mapIndexed { rIdx, v -> if (rIdx == ri) sanitized else v }
                                                                        } else c
                                                                    }
                                                                },
                                                                singleLine = true,
                                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                                textStyle = TextStyle(
                                                                    color = CN.ink,
                                                                    fontSize = 15.sp,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    fontFamily = CN.fontRounded,
                                                                    textAlign = TextAlign.Center,
                                                                    fontFeatureSettings = "tnum",
                                                                ),
                                                                cursorBrush = SolidColor(CN.accent),
                                                                modifier = Modifier.fillMaxWidth(),
                                                                decorationBox = { inner ->
                                                                    Box(
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                        contentAlignment = Alignment.Center,
                                                                    ) {
                                                                        if (cellVal.isEmpty()) {
                                                                            Text("—", color = CN.tertiary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                                                        }
                                                                        inner()
                                                                    }
                                                                },
                                                            )
                                                        }
                                                    }

                                                    Text(
                                                        text = "${docColSums.getOrNull(ci) ?: 0.0} kg",
                                                        color = CN.ink,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Black,
                                                        fontFamily = CN.fontRounded,
                                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(top = 2.dp),
                                                    )
                                                }
                                            }
                                        }

                                        if (docRawText.trim().isNotEmpty()) {
                                            Column {
                                                Text(
                                                    text = t("sync_qr_doc_raw_text"),
                                                    color = CN.secondary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier
                                                        .clickable { showRawText = !showRawText }
                                                        .padding(vertical = 2.dp),
                                                )
                                                if (showRawText) {
                                                    Text(
                                                        text = docRawText,
                                                        color = CN.secondary,
                                                        fontSize = 10.5.sp,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(max = 96.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(CN.surface)
                                                            .verticalScroll(rememberScrollState())
                                                            .padding(8.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.accent)
                                                .clickable { handleConfirmDocImport() },
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            QrCheckIcon(size = 18.dp, color = Color.White, strokeWidth = 2.8f)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = t("sync_qr_doc_confirm_btn"),
                                                color = Color.White,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(CN.well)
                                                .border(1.dp, CN.hairline, RoundedCornerShape(999.dp))
                                                .clickable { handleSaveDocForLater() },
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            CnDocSaveLaterIcon(
                                                size = 18.dp,
                                                color = CN.ink,
                                                accentColor = CN.accent,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = t("sync_qr_doc_save_later_btn"),
                                                color = CN.ink,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    if (showDocFullImage) {
                                        FullScreenScanImageDialog(
                                            bitmap = docPreviewBitmap,
                                            title = t("scan_preview_image_title"),
                                            onClose = { showDocFullImage = false },
                                        )
                                    }

                                    CornerNookDatePicker(
                                        open = showDocDatePicker,
                                        value = docDate,
                                        onClose = { showDocDatePicker = false },
                                        onChange = { nextDate ->
                                            docDate = nextDate
                                            showDocDatePicker = false
                                        },
                                    )
                                }
                            }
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
            if (docError == t("api_setup_required") && hasGeminiApiKey(prefs)) {
                docError = null
            }
        },
        onToast = { message, isError -> notifyToast(message, isError) },
    )

    DocScanHistoryDialog(
        open = showScanHistoryDialog,
        entries = scanHistoryEntries,
        onClose = { showScanHistoryDialog = false },
        onDeleteEntry = { entryId ->
            scope.launch {
                val updated = withContext(Dispatchers.IO) {
                    DocScanHistoryStore.deleteEntry(context, entryId)
                }
                scanHistoryEntries = updated
                if (currentScanHistoryId == entryId) {
                    currentScanHistoryId = null
                }
                notifyToast(t("scan_hist_deleted"), false)
            }
        },
        onDeleteDate = { date ->
            scope.launch {
                val updated = withContext(Dispatchers.IO) {
                    DocScanHistoryStore.deleteDate(context, date)
                }
                scanHistoryEntries = updated
                notifyToast(t("scan_hist_date_deleted"), false)
            }
        },
        onImportEntry = { entry -> handleImportFromHistory(entry) },
        prefs = prefs,
    )

    DocPersonPickerDialog(
        open = showWorkerPickerDialog,
        title = t("reconcile_pick_worker"),
        items = localData.workers.map { it.id to it.name },
        selectedId = docWorkerId,
        isOwner = false,
        addNewLabel = t("scan_add_new_worker"),
        inputPlaceholder = t("worker_name_ph"),
        initialNewName = if (docWorkerId == null) docWorkerName else "",
        emptyText = t("no_workers_yet"),
        onSelect = { id, name ->
            docWorkerId = id
            docWorkerName = name
            docWorkerUnrecognized = false
        },
        onCreateNew = { newName ->
            val created = localData.createWorker(newName)
            docWorkerId = created.id
            docWorkerName = created.name
            docWorkerUnrecognized = false
        },
        onClose = { showWorkerPickerDialog = false },
        prefs = prefs,
    )

    DocPersonPickerDialog(
        open = showOwnerPickerDialog,
        title = t("reconcile_pick_owner"),
        items = localData.gardenOwners.map { it.id to it.name },
        selectedId = docOwnerId,
        isOwner = true,
        addNewLabel = t("scan_add_new_owner"),
        inputPlaceholder = t("scan_owner_input_ph"),
        emptyText = t("no_gardens_yet"),
        onSelect = { id, name ->
            docOwnerId = id
            docOwnerName = name
        },
        onCreateNew = { newName ->
            val created = localData.createGardenOwner(newName)
            docOwnerId = created.id
            docOwnerName = created.name
        },
        onClose = { showOwnerPickerDialog = false },
        prefs = prefs,
    )
}
