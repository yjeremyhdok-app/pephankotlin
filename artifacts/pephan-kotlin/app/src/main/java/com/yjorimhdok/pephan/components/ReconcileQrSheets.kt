package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.util.Base64
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.hooks.AppThemeMode
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.hooks.useTheme
import com.yjorimhdok.pephan.lib.DayCompareStatus
import com.yjorimhdok.pephan.lib.LocalGardenOwner
import com.yjorimhdok.pephan.lib.LocalRecord
import com.yjorimhdok.pephan.lib.LocalWorker
import com.yjorimhdok.pephan.lib.QR_MAX_HARD_BYTES
import com.yjorimhdok.pephan.lib.QR_MAX_RECOMMENDED_BYTES
import com.yjorimhdok.pephan.lib.ReconcileQrMode
import com.yjorimhdok.pephan.lib.ReconcileQrPayload
import com.yjorimhdok.pephan.lib.ReconcileQrWorker
import com.yjorimhdok.pephan.lib.buildReconcileQrPayload
import com.yjorimhdok.pephan.lib.compareWorkerRecords
import com.yjorimhdok.pephan.lib.copyTextNative
import com.yjorimhdok.pephan.lib.decodeReconcilePayload
import com.yjorimhdok.pephan.lib.encodeReconcilePayload
import com.yjorimhdok.pephan.lib.findBestLocalOwnerMatch
import com.yjorimhdok.pephan.lib.findBestLocalWorkerMatch
import com.yjorimhdok.pephan.lib.formatSignedKg
import com.yjorimhdok.pephan.lib.saveImageNative
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Port 1:1 từ: artifacts/pephan/src/components/ReconcileQrSheets.tsx
 */
private data class ReconcileMatchColors(
    val bg: Color,
    val fg: Color,
    val ring: Color,
)

@Composable
private fun rememberMatchColors(): ReconcileMatchColors {
    val isDark = useTheme().theme == AppThemeMode.Dark
    return ReconcileMatchColors(
        bg = if (isDark) Color(0x2922C55E) else Color(0xFFE7F7EE),
        fg = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
        ring = if (isDark) Color(0x524ADE80) else Color(0x2E15803D),
    )
}

private fun filterLocalRecordsForCompare(
    records: List<LocalRecord>,
    jobType: String,
    calcType: String?,
    ownerId: Int?,
    workerId: Int?,
): List<LocalRecord> {
    if (workerId == null) return emptyList()
    val isCustomJob = jobType != "hai_ca_phe" && jobType != "hai_tieu" && jobType != "lam_cong"
    return records.filter { r ->
        val rJob = if (r.jobType.isNullOrEmpty()) "hai_ca_phe" else r.jobType
        if (rJob != jobType) return@filter false
        if (isCustomJob && r.calcType != calcType) return@filter false
        if (ownerId != null && r.gardenOwnerId != ownerId) return@filter false
        r.workerId == workerId
    }
}

private fun formatDisplayKg(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}

private fun formatIsoToDmy(iso: String): String =
    try {
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val d = inFmt.parse(iso.take(10))
        if (d != null) outFmt.format(d) else iso
    } catch (_: Throwable) {
        iso
    }

private fun qrBitmapToPngDataUrl(bitmap: Bitmap): String {
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    return "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

// ── Inline Lucide-equivalent Vector Icons ───────────────────────────────────

@Composable
private fun RqQrCodeIcon(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(color, Offset(3f, 3f), Size(5f, 5f), CornerRadius(1f, 1f), style = st)
            drawRoundRect(color, Offset(16f, 3f), Size(5f, 5f), CornerRadius(1f, 1f), style = st)
            drawRoundRect(color, Offset(3f, 16f), Size(5f, 5f), CornerRadius(1f, 1f), style = st)
            drawLine(color, Offset(12f, 3f), Offset(12f, 7f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(12f, 12f), Offset(12f, 12.1f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(3f, 12f), Offset(7f, 12f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(16f, 12f), Offset(21f, 12f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(12f, 17f), Offset(12f, 21f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(16f, 16f), Offset(21f, 16f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(21f, 20f), Offset(16f, 20f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun RqScanLineIcon(size: Dp, color: Color, strokeWidth: Float = 2.3f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(Path().apply { moveTo(3f, 7f); lineTo(3f, 5f); quadraticTo(3f, 3f, 5f, 3f); lineTo(7f, 3f) }, color, style = st)
            drawPath(Path().apply { moveTo(17f, 3f); lineTo(19f, 3f); quadraticTo(21f, 3f, 21f, 5f); lineTo(21f, 7f) }, color, style = st)
            drawPath(Path().apply { moveTo(21f, 17f); lineTo(21f, 19f); quadraticTo(21f, 21f, 19f, 21f); lineTo(17f, 21f) }, color, style = st)
            drawPath(Path().apply { moveTo(7f, 21f); lineTo(5f, 21f); quadraticTo(3f, 21f, 3f, 19f); lineTo(3f, 17f) }, color, style = st)
            drawLine(color, Offset(7f, 12f), Offset(17f, 12f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun RqXIcon(size: Dp, color: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun RqChevronLeftIcon(size: Dp, color: Color, strokeWidth: Float = 2.6f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(15f, 18f)
                lineTo(9f, 12f)
                lineTo(15f, 6f)
            }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun RqChevronRightIcon(size: Dp, color: Color, modifier: Modifier = Modifier, strokeWidth: Float = 2.4f) {
    Canvas(modifier = modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(9f, 18f)
                lineTo(15f, 12f)
                lineTo(9f, 6f)
            }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun RqCheckIcon(size: Dp, color: Color, strokeWidth: Float = 2.8f) {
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
private fun RqCheckCircle2Icon(size: Dp, color: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(color, 10f, Offset(12f, 12f), style = st)
            val p = Path().apply {
                moveTo(9f, 12f)
                lineTo(11f, 14f)
                lineTo(15f, 10f)
            }
            drawPath(p, color, style = st)
        }
    }
}

@Composable
private fun RqAlertCircleIcon(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(color, 10f, Offset(12f, 12f), style = st)
            drawLine(color, Offset(12f, 8f), Offset(12f, 12f), strokeWidth, StrokeCap.Round)
            drawCircle(color, 1f, Offset(12f, 16f))
        }
    }
}

@Composable
private fun RqCopyIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(color, Offset(8f, 8f), Size(14f, 14f), CornerRadius(2f, 2f), style = st)
            val back = Path().apply {
                moveTo(4f, 16f)
                cubicTo(2.9f, 16f, 2f, 15.1f, 2f, 14f)
                lineTo(2f, 4f)
                cubicTo(2f, 2.9f, 2.9f, 2f, 4f, 2f)
                lineTo(14f, 2f)
                cubicTo(15.1f, 2f, 16f, 2.9f, 16f, 4f)
            }
            drawPath(back, color, style = st)
        }
    }
}

@Composable
private fun RqDownloadIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val tray = Path().apply {
                moveTo(21f, 15f)
                lineTo(21f, 19f)
                cubicTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                lineTo(5f, 21f)
                cubicTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                lineTo(3f, 15f)
            }
            drawPath(tray, color, style = st)
            drawLine(color, Offset(12f, 3f), Offset(12f, 15f), 2f, StrokeCap.Round)
            val arrow = Path().apply {
                moveTo(7f, 10f)
                lineTo(12f, 15f)
                lineTo(17f, 10f)
            }
            drawPath(arrow, color, style = st)
        }
    }
}

@Composable
private fun RqImageUpIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val rect = Path().apply {
                moveTo(10.3f, 21f)
                lineTo(5f, 21f)
                cubicTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                lineTo(3f, 5f)
                cubicTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
                lineTo(19f, 3f)
                cubicTo(20.1f, 3f, 21f, 3.9f, 21f, 5f)
                lineTo(21f, 15f)
            }
            drawPath(rect, color, style = st)
            drawCircle(color, 2f, Offset(9f, 9f), style = st)
            val m = Path().apply {
                moveTo(21f, 15f)
                lineTo(17.91f, 11.91f)
                cubicTo(17.13f, 11.13f, 15.87f, 11.13f, 15.09f, 11.91f)
                lineTo(6f, 21f)
            }
            drawPath(m, color, style = st)
        }
    }
}

@Composable
private fun RqClipboardPasteIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(color, Offset(8f, 2f), Size(8f, 4f), CornerRadius(1f, 1f), style = st)
            val body = Path().apply {
                moveTo(16f, 4f)
                lineTo(18f, 4f)
                cubicTo(19.1f, 4f, 20f, 4.9f, 20f, 6f)
                lineTo(20f, 20f)
                cubicTo(20f, 21.1f, 19.1f, 22f, 18f, 22f)
                lineTo(6f, 22f)
                cubicTo(4.9f, 22f, 4f, 21.1f, 4f, 20f)
                lineTo(4f, 6f)
                cubicTo(4f, 4.9f, 4.9f, 4f, 6f, 4f)
                lineTo(8f, 4f)
            }
            drawPath(body, color, style = st)
            drawLine(color, Offset(12f, 11f), Offset(12f, 17f), 2f, StrokeCap.Round)
            drawLine(color, Offset(9f, 14f), Offset(15f, 14f), 2f, StrokeCap.Round)
        }
    }
}

@Composable
private fun RqCameraIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val body = Path().apply {
                moveTo(14.5f, 4f)
                lineTo(9.5f, 4f)
                lineTo(7f, 7f)
                lineTo(4f, 7f)
                cubicTo(2.9f, 7f, 2f, 7.9f, 2f, 9f)
                lineTo(2f, 18f)
                cubicTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
                lineTo(20f, 20f)
                cubicTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
                lineTo(22f, 9f)
                cubicTo(22f, 7.9f, 21.1f, 7f, 20f, 7f)
                lineTo(17f, 7f)
                close()
            }
            drawPath(body, color, style = st)
            drawCircle(color, 3f, Offset(12f, 13f), style = st)
        }
    }
}

@Composable
private fun RqCameraOffIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawLine(color, Offset(2f, 2f), Offset(22f, 22f), 2f, StrokeCap.Round)
            val p1 = Path().apply {
                moveTo(7f, 7f)
                lineTo(4f, 7f)
                cubicTo(2.9f, 7f, 2f, 7.9f, 2f, 9f)
                lineTo(2f, 18f)
                cubicTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
                lineTo(17f, 20f)
            }
            drawPath(p1, color, style = st)
            val p2 = Path().apply {
                moveTo(21f, 17f)
                lineTo(22f, 17f)
                lineTo(22f, 9f)
                cubicTo(22f, 7.9f, 21.1f, 7f, 20f, 7f)
                lineTo(17f, 7f)
                lineTo(14.5f, 4f)
                lineTo(9.5f, 4f)
            }
            drawPath(p2, color, style = st)
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// 1) QR CODE GENERATOR MODAL ("Mã đối chiếu")
// ═══════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReconcileQrCodeModal(
    prefs: SharedPreferences,
    open: Boolean,
    onClose: () -> Unit,
    records: List<LocalRecord>,
    workers: List<LocalWorker>,
    gardenOwners: List<LocalGardenOwner>,
    jobType: String,
    calcType: String? = null,
    defaultOwnerId: Int?,
    onToast: ((message: String, isError: Boolean) -> Unit)? = null,
    qrBitmapGenerator: ((encoded: String, sizePx: Int) -> Bitmap?)? = null,
) {
    if (!open) return

    val context = LocalContext.current
    val t = useT()
    val matchColors = rememberMatchColors()
    val scope = rememberCoroutineScope()

    var selectedOwnerId by remember { mutableStateOf(defaultOwnerId) }
    var selectedWorkerId by remember { mutableStateOf<Int?>(null) }
    var qrMode by remember { mutableStateOf(ReconcileQrMode.Full) }
    var showOwnerPicker by remember { mutableStateOf(false) }
    var showWorkerPicker by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(open, defaultOwnerId) {
        if (open) {
            selectedOwnerId = defaultOwnerId
            selectedWorkerId = null
            showOwnerPicker = false
            showWorkerPicker = false
            copied = false
        }
    }

    val payload = remember(records, workers, gardenOwners, jobType, calcType, selectedOwnerId, selectedWorkerId, qrMode) {
        buildReconcileQrPayload(
            records = records,
            workers = workers,
            gardenOwners = gardenOwners,
            jobType = jobType,
            calcType = calcType,
            ownerId = selectedOwnerId,
            workerId = selectedWorkerId,
            mode = qrMode,
        )
    }

    val encoded = remember(payload) {
        if (payload.w.isEmpty()) "" else encodeReconcilePayload(payload)
    }

    val totalDays = remember(payload) {
        payload.w.sumOf { it.r.size }
    }

    val isHardTooLarge = encoded.length > QR_MAX_HARD_BYTES
    val isSoftLarge = encoded.length > QR_MAX_RECOMMENDED_BYTES && !isHardTooLarge

    val qrBitmap = remember(encoded, isHardTooLarge, qrBitmapGenerator) {
        if (encoded.isEmpty() || isHardTooLarge || qrBitmapGenerator == null) null
        else qrBitmapGenerator(encoded, 640)
    }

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

    fun handleCopyCode() {
        if (encoded.isEmpty()) return
        val ok = copyTextNative(context, encoded, "Mã đối chiếu PEPHAN")
        if (ok) {
            copied = true
            notifyToast(t("reconcile_qr_copied"), false)
            scope.launch {
                delay(1800)
                copied = false
            }
        } else {
            notifyToast(t("reconcile_qr_copy_fail"), true)
        }
    }

    fun handleDownloadQr() {
        val bmp = qrBitmap
        if (bmp == null) {
            notifyToast("Không tạo được mã QR để lưu", true)
            return
        }
        val ownerLabel = selectedOwnerId?.let { id ->
            gardenOwners.find { it.id == id }?.name
        } ?: "all"
        val fileName = "pephan-doi-chieu-${ownerLabel.replace(Regex("\\s+"), "-")}.png"
        val dataUrl = qrBitmapToPngDataUrl(bmp)
        val res = saveImageNative(context, fileName, dataUrl)
        if (res.saved) {
            notifyToast("Đã lưu ảnh QR vào thư viện", false)
        } else if (!res.canceled) {
            notifyToast("Không lưu được ảnh QR", true)
        }
    }

    val selectedOwnerName = selectedOwnerId?.let { id ->
        gardenOwners.find { it.id == id }?.name
    } ?: t("reconcile_qr_all_owners")

    val selectedWorkerName = selectedWorkerId?.let { id ->
        workers.find { it.id == id }?.name
    } ?: t("reconcile_qr_all_workers")

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x7A15171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .heightIn(max = 760.dp)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 36.dp),
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(CN.well),
                    )
                }

                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(CN.ink),
                            contentAlignment = Alignment.Center,
                        ) {
                            RqQrCodeIcon(size = 16.dp, color = CN.inkInverse)
                        }
                        Text(
                            text = t("reconcile_qr_code_title"),
                            color = CN.ink,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            letterSpacing = (-0.27).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        RqXIcon(size = 16.dp, color = CN.ink)
                    }
                }

                // Scrollable body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(end = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Scope pickers
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val ownerChevronRot by animateFloatAsState(if (showOwnerPicker) 90f else 0f, label = "ownerRot")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (showOwnerPicker) CN.well else CN.canvas)
                                .clickable {
                                    showOwnerPicker = !showOwnerPicker
                                    showWorkerPicker = false
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OwnerAvatarIcon(
                                prefs = prefs,
                                size = 30.dp,
                                onWell = showOwnerPicker,
                                ownerId = selectedOwnerId,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = t("garden_label"),
                                    color = CN.secondary,
                                    fontFamily = CN.fontBody,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                )
                                Text(
                                    text = selectedOwnerName,
                                    color = CN.ink,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            RqChevronRightIcon(
                                size = 16.dp,
                                color = CN.tertiary,
                                modifier = Modifier.rotate(ownerChevronRot),
                            )
                        }

                        AnimatedVisibility(
                            visible = showOwnerPicker,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 144.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val allActive = selectedOwnerId == null
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (allActive) CN.ink else CN.canvas)
                                        .clickable {
                                            selectedOwnerId = null
                                            showOwnerPicker = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = t("reconcile_qr_all_owners"),
                                        color = if (allActive) CN.inkInverse else CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (allActive) RqCheckIcon(size = 16.dp, color = CN.inkInverse)
                                }
                                gardenOwners.forEach { g ->
                                    val active = selectedOwnerId == g.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (active) CN.ink else CN.canvas)
                                            .clickable {
                                                selectedOwnerId = g.id
                                                showOwnerPicker = false
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        OwnerAvatarIcon(prefs = prefs, size = 24.dp, onWell = active, ownerId = g.id)
                                        Text(
                                            text = g.name,
                                            color = if (active) CN.inkInverse else CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (active) RqCheckIcon(size = 16.dp, color = CN.inkInverse)
                                    }
                                }
                            }
                        }

                        val workerChevronRot by animateFloatAsState(if (showWorkerPicker) 90f else 0f, label = "workerRot")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (showWorkerPicker) CN.well else CN.canvas)
                                .clickable {
                                    showWorkerPicker = !showWorkerPicker
                                    showOwnerPicker = false
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            WorkerAvatarIcon(prefs = prefs, size = 30.dp, workerId = selectedWorkerId)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = t("worker_picker"),
                                    color = CN.secondary,
                                    fontFamily = CN.fontBody,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                )
                                Text(
                                    text = selectedWorkerName,
                                    color = CN.ink,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            RqChevronRightIcon(
                                size = 16.dp,
                                color = CN.tertiary,
                                modifier = Modifier.rotate(workerChevronRot),
                            )
                        }

                        AnimatedVisibility(
                            visible = showWorkerPicker,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 144.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val allActive = selectedWorkerId == null
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (allActive) CN.ink else CN.canvas)
                                        .clickable {
                                            selectedWorkerId = null
                                            showWorkerPicker = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = t("reconcile_qr_all_workers"),
                                        color = if (allActive) CN.inkInverse else CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (allActive) RqCheckIcon(size = 16.dp, color = CN.inkInverse)
                                }
                                workers.forEach { w ->
                                    val active = selectedWorkerId == w.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (active) CN.ink else CN.canvas)
                                            .clickable {
                                                selectedWorkerId = w.id
                                                showWorkerPicker = false
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        WorkerAvatarIcon(prefs = prefs, size = 24.dp, inverted = active, workerId = w.id)
                                        Text(
                                            text = w.name,
                                            color = if (active) CN.inkInverse else CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (active) RqCheckIcon(size = 16.dp, color = CN.inkInverse)
                                    }
                                }
                            }
                        }
                    }

                    // Mode toggle: Full columns vs Column totals only
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(CN.canvas)
                            .padding(4.dp),
                    ) {
                        val fullActive = qrMode == ReconcileQrMode.Full
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (fullActive) CN.ink else Color.Transparent)
                                .clickable { qrMode = ReconcileQrMode.Full }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = t("reconcile_mode_cols"),
                                color = if (fullActive) CN.inkInverse else CN.secondary,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                        val kgActive = qrMode == ReconcileQrMode.Kg
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (kgActive) CN.ink else Color.Transparent)
                                .clickable { qrMode = ReconcileQrMode.Kg }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = t("reconcile_mode_kg"),
                                color = if (kgActive) CN.inkInverse else CN.secondary,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                    }

                    // QR Display Card
                    when {
                        payload.w.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(CN.canvas)
                                    .padding(horizontal = 16.dp, vertical = 40.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(2.dp, CN.hairline, RoundedCornerShape(16.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    RqQrCodeIcon(size = 24.dp, color = CN.tertiary, strokeWidth = 2f)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = t("reconcile_no_data"),
                                    color = CN.secondary,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        isHardTooLarge -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(CN.accentSoft)
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                RqAlertCircleIcon(size = 32.dp, color = CN.accent)
                                Text(
                                    text = t("reconcile_qr_too_large_title"),
                                    color = CN.accent,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = t("reconcile_qr_too_large_desc"),
                                    color = CN.text,
                                    fontFamily = CN.fontBody,
                                    fontSize = 12.5.sp,
                                    lineHeight = 19.sp,
                                    textAlign = TextAlign.Center,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    if (qrMode == ReconcileQrMode.Full) {
                                        Box(
                                            modifier = Modifier
                                                .height(36.dp)
                                                .clip(CircleShape)
                                                .background(CN.ink)
                                                .clickable { qrMode = ReconcileQrMode.Kg }
                                                .padding(horizontal = 16.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = t("reconcile_qr_switch_compact"),
                                                color = CN.inkInverse,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.5.sp,
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .height(36.dp)
                                            .clip(CircleShape)
                                            .background(CN.surface)
                                            .clickable { handleCopyCode() }
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        RqCopyIcon(size = 14.dp, color = CN.ink)
                                        Text(
                                            text = t("reconcile_qr_copy_btn"),
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.5.sp,
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(CN.canvas)
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                // Always white padded card behind QR for reliable scanning in dark mode
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 268.dp)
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
                                            contentDescription = t("reconcile_qr_code_title"),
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
                                            RqQrCodeIcon(size = 40.dp, color = Color(0xFFB5BCC7), strokeWidth = 1.8f)
                                            Text(
                                                text = "Không tạo được mã QR",
                                                color = Color(0xFF2A2D34),
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = t("reconcile_qr_scan_hint"),
                                    color = CN.ink,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "${payload.w.size} ${t("reconcile_qr_workers_unit")}",
                                        color = CN.secondary,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(CN.surface)
                                            .padding(horizontal = 10.dp, vertical = 2.dp),
                                    )
                                    Text(
                                        text = "$totalDays ${t("reconcile_qr_days_unit")}",
                                        color = CN.secondary,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(CN.surface)
                                            .padding(horizontal = 10.dp, vertical = 2.dp),
                                    )
                                    if (!isSoftLarge) {
                                        Text(
                                            text = if (qrMode == ReconcileQrMode.Full) t("reconcile_mode_cols") else t("reconcile_mode_kg"),
                                            color = matchColors.fg,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(matchColors.bg)
                                                .padding(horizontal = 10.dp, vertical = 2.dp),
                                        )
                                    }
                                }

                                if (isSoftLarge) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = t("reconcile_qr_dense_hint"),
                                        color = CN.accent,
                                        fontFamily = CN.fontBody,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    )
                                }

                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(CircleShape)
                                            .background(if (copied) matchColors.bg else CN.surface)
                                            .clickable { handleCopyCode() },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        if (copied) {
                                            RqCheckIcon(size = 16.dp, color = matchColors.fg, strokeWidth = 2.6f)
                                        } else {
                                            RqCopyIcon(size = 16.dp, color = CN.ink)
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (copied) t("reconcile_qr_copied") else t("reconcile_qr_copy_btn"),
                                            color = if (copied) matchColors.fg else CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    val saveEnabled = qrBitmap != null
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .alpha(if (saveEnabled) 1f else 0.45f)
                                            .clip(CircleShape)
                                            .background(CN.ink)
                                            .clickable(enabled = saveEnabled) { handleDownloadQr() },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        RqDownloadIcon(size = 16.dp, color = CN.inkInverse)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = t("reconcile_qr_save_btn"),
                                            color = CN.inkInverse,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// 2) QR SCANNER + WORKER LIST + LIVE COMPARISON MODAL ("Quét mã")
// ═══════════════════════════════════════════════════════════════════════════

private enum class ReconcileScanStep { Scan, Workers, Compare }

private data class WorkerQuickStatus(
    val matchedWorker: LocalWorker?,
    val isMatch: Boolean?,
    val diffDays: Int,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReconcileQrScannerModal(
    prefs: SharedPreferences,
    open: Boolean,
    onClose: () -> Unit,
    records: List<LocalRecord>,
    workers: List<LocalWorker>,
    gardenOwners: List<LocalGardenOwner>,
    jobType: String,
    calcType: String? = null,
    defaultOwnerId: Int?,
    /** Inject native CameraX QR live preview */
    qrCameraPreviewContent: (@Composable BoxScope.(onDecoded: (String) -> Unit) -> Unit)? = null,
    /** Optional gallery picker hook returning decoded QR text (or null if none found) */
    onPickQrImage: ((onDecoded: (String?) -> Unit) -> Unit)? = null,
) {
    if (!open) return

    val t = useT()
    val matchColors = rememberMatchColors()

    var step by remember { mutableStateOf(ReconcileScanStep.Scan) }
    var scannedPayload by remember { mutableStateOf<ReconcileQrPayload?>(null) }
    var selectedRemoteWorker by remember { mutableStateOf<ReconcileQrWorker?>(null) }
    var compareOwnerId by remember { mutableStateOf(defaultOwnerId) }
    var compareLocalWorkerId by remember { mutableStateOf<Int?>(null) }
    var showLocalOwnerPicker by remember { mutableStateOf(false) }
    var showLocalWorkerPicker by remember { mutableStateOf(false) }
    var resultFilter by remember { mutableStateOf("all") } // "all" | "diff"

    var showPasteBox by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var decodeError by remember { mutableStateOf<String?>(null) }

    val cameraActive = qrCameraPreviewContent != null
    val cameraError: String? = if (!cameraActive) t("reconcile_qr_camera_unavailable") else null

    LaunchedEffect(open, defaultOwnerId) {
        if (open) {
            step = ReconcileScanStep.Scan
            scannedPayload = null
            selectedRemoteWorker = null
            compareOwnerId = defaultOwnerId
            compareLocalWorkerId = null
            showLocalOwnerPicker = false
            showLocalWorkerPicker = false
            showPasteBox = false
            pasteText = ""
            decodeError = null
            resultFilter = "all"
        }
    }

    fun handleDecodedRaw(raw: String): Boolean {
        val parsed = decodeReconcilePayload(raw)
        if (parsed == null || parsed.w.isEmpty()) {
            decodeError = t("reconcile_qr_invalid")
            return false
        }
        decodeError = null
        scannedPayload = parsed

        val matchedOwner = findBestLocalOwnerMatch(parsed.g, gardenOwners)
        compareOwnerId = matchedOwner?.id ?: defaultOwnerId
        selectedRemoteWorker = null
        compareLocalWorkerId = null
        showLocalOwnerPicker = false
        showLocalWorkerPicker = false
        resultFilter = "all"
        step = ReconcileScanStep.Workers
        return true
    }

    fun handleSelectRemoteWorker(rw: ReconcileQrWorker) {
        selectedRemoteWorker = rw
        val autoLocal = findBestLocalWorkerMatch(rw.n, workers)
        compareLocalWorkerId = autoLocal?.id
        showLocalWorkerPicker = false
        showLocalOwnerPicker = false
        resultFilter = "all"
        step = ReconcileScanStep.Compare
    }

    val compareJobType = scannedPayload?.j?.takeIf { it.isNotEmpty() } ?: jobType
    val compareCalcType = if (scannedPayload?.j?.isNotEmpty() == true) scannedPayload?.ct else calcType

    val comparison = remember(scannedPayload, selectedRemoteWorker, records, compareJobType, compareCalcType, compareOwnerId, compareLocalWorkerId) {
        val payload = scannedPayload ?: return@remember null
        val rw = selectedRemoteWorker ?: return@remember null
        val localRecs = filterLocalRecordsForCompare(
            records = records,
            jobType = compareJobType,
            calcType = compareCalcType,
            ownerId = compareOwnerId,
            workerId = compareLocalWorkerId,
        )
        compareWorkerRecords(
            remoteWorker = rw,
            remoteMode = payload.m,
            localRecords = localRecs,
        )
    }

    val workerQuickStatuses = remember(scannedPayload, workers, records, compareJobType, compareCalcType, compareOwnerId) {
        val payload = scannedPayload ?: return@remember emptyMap<String, WorkerQuickStatus>()
        buildMap {
            for (rw in payload.w) {
                val localW = findBestLocalWorkerMatch(rw.n, workers)
                if (localW == null) {
                    put(rw.n, WorkerQuickStatus(matchedWorker = null, isMatch = null, diffDays = 0))
                    continue
                }
                val localRecs = filterLocalRecordsForCompare(
                    records = records,
                    jobType = compareJobType,
                    calcType = compareCalcType,
                    ownerId = compareOwnerId,
                    workerId = localW.id,
                )
                val cmp = compareWorkerRecords(
                    remoteWorker = rw,
                    remoteMode = payload.m,
                    localRecords = localRecs,
                )
                val diffDays = cmp.mismatchedDays + cmp.onlyLocalDays + cmp.onlyRemoteDays
                put(rw.n, WorkerQuickStatus(matchedWorker = localW, isMatch = cmp.isAllMatch, diffDays = diffDays))
            }
        }
    }

    val compareOwnerName = compareOwnerId?.let { id ->
        gardenOwners.find { it.id == id }?.name
    } ?: t("reconcile_qr_all_owners")

    val compareLocalWorkerName = compareLocalWorkerId?.let { id ->
        workers.find { it.id == id }?.name
    } ?: t("reconcile_qr_not_paired")

    val diffDayCount = comparison?.let {
        it.mismatchedDays + it.onlyLocalDays + it.onlyRemoteDays
    } ?: 0

    val visibleDays = remember(comparison, resultFilter) {
        val cmp = comparison ?: return@remember emptyList()
        if (resultFilter == "diff") cmp.days.filter { it.status != DayCompareStatus.Match } else cmp.days
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x7A15171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .heightIn(max = 760.dp)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 36.dp),
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(CN.well),
                    )
                }

                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (step != ReconcileScanStep.Scan) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .clickable {
                                        showLocalOwnerPicker = false
                                        showLocalWorkerPicker = false
                                        step = if (step == ReconcileScanStep.Compare) ReconcileScanStep.Workers else ReconcileScanStep.Scan
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                RqChevronLeftIcon(size = 16.dp, color = CN.ink)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(CN.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                RqScanLineIcon(size = 16.dp, color = Color.White)
                            }
                        }

                        Text(
                            text = when (step) {
                                ReconcileScanStep.Scan -> t("reconcile_qr_scan_title")
                                ReconcileScanStep.Workers -> t("reconcile_qr_workers_title")
                                ReconcileScanStep.Compare -> selectedRemoteWorker?.n ?: t("reconcile_title")
                            },
                            color = CN.ink,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            letterSpacing = (-0.27).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        RqXIcon(size = 16.dp, color = CN.ink)
                    }
                }

                // ── STEP 1: SCAN CAMERA / IMAGE / PASTE ──
                if (step == ReconcileScanStep.Scan) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(26.dp))
                                .background(Color(0xFF15171C)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (qrCameraPreviewContent != null) {
                                qrCameraPreviewContent { decoded -> handleDecodedRaw(decoded) }
                                // Corner reticle overlay
                                BoxWithConstraints(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val reticleSize = maxWidth * 0.66f
                                    val reticleColor = CN.accent
                                    Canvas(modifier = Modifier.size(reticleSize)) {
                                        val len = 28.dp.toPx()
                                        val sw = 4.dp.toPx()
                                        val r = 14.dp.toPx()
                                        val w = size.width
                                        val h = size.height
                                        val st = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                        // Top-left
                                        drawPath(Path().apply { moveTo(0f, len); lineTo(0f, r); quadraticTo(0f, 0f, r, 0f); lineTo(len, 0f) }, reticleColor, style = st)
                                        // Top-right
                                        drawPath(Path().apply { moveTo(w - len, 0f); lineTo(w - r, 0f); quadraticTo(w, 0f, w, r); lineTo(w, len) }, reticleColor, style = st)
                                        // Bottom-left
                                        drawPath(Path().apply { moveTo(0f, h - len); lineTo(0f, h - r); quadraticTo(0f, h, r, h); lineTo(len, h) }, reticleColor, style = st)
                                        // Bottom-right
                                        drawPath(Path().apply { moveTo(w - len, h); lineTo(w - r, h); quadraticTo(w, h, w, h - r); lineTo(w, h - len) }, reticleColor, style = st)
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (cameraError != null) {
                                        RqCameraOffIcon(size = 36.dp, color = Color(0xA6FFFFFF))
                                        Text(
                                            text = cameraError,
                                            color = Color.White,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = t("reconcile_qr_fallback_hint"),
                                            color = Color(0x9EFFFFFF),
                                            fontFamily = CN.fontBody,
                                            fontSize = 11.5.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                    } else {
                                        RqCameraIcon(size = 32.dp, color = Color(0x99FFFFFF))
                                        Text(
                                            text = t("reconcile_qr_opening_cam"),
                                            color = Color(0xB8FFFFFF),
                                            fontFamily = CN.fontBody,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = t("reconcile_qr_point_hint"),
                            color = CN.secondary,
                            fontFamily = CN.fontBody,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                        )

                        if (decodeError != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(CN.accentSoft)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                RqAlertCircleIcon(size = 16.dp, color = CN.accent)
                                Text(
                                    text = decodeError!!,
                                    color = CN.accent,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.weight(1f),
                                )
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
                                    .clip(CircleShape)
                                    .background(CN.canvas)
                                    .clickable {
                                        decodeError = null
                                        if (onPickQrImage != null) {
                                            onPickQrImage { raw ->
                                                if (raw.isNullOrEmpty()) {
                                                    decodeError = t("reconcile_qr_not_found_img")
                                                } else {
                                                    handleDecodedRaw(raw)
                                                }
                                            }
                                        } else {
                                            decodeError = t("reconcile_qr_not_found_img")
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                RqImageUpIcon(size = 16.dp, color = CN.ink)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = t("reconcile_qr_pick_image"),
                                    color = CN.ink,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(if (showPasteBox) CN.ink else CN.canvas)
                                    .clickable {
                                        showPasteBox = !showPasteBox
                                        decodeError = null
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                RqClipboardPasteIcon(
                                    size = 16.dp,
                                    color = if (showPasteBox) CN.inkInverse else CN.ink,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = t("reconcile_qr_paste_btn"),
                                    color = if (showPasteBox) CN.inkInverse else CN.ink,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showPasteBox,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BasicTextField(
                                    value = pasteText,
                                    onValueChange = { pasteText = it },
                                    textStyle = TextStyle(
                                        color = CN.ink,
                                        fontSize = 12.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                    ),
                                    cursorBrush = SolidColor(CN.accent),
                                    minLines = 3,
                                    maxLines = 5,
                                    decorationBox = { inner ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(CN.canvas)
                                                .padding(12.dp),
                                        ) {
                                            if (pasteText.isEmpty()) {
                                                Text(
                                                    text = t("reconcile_qr_paste_placeholder"),
                                                    color = CN.tertiary,
                                                    fontSize = 12.5.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                )
                                            }
                                            inner()
                                        }
                                    },
                                )
                                val canDecode = pasteText.trim().isNotEmpty()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .alpha(if (canDecode) 1f else 0.45f)
                                        .clip(CircleShape)
                                        .background(CN.accent)
                                        .clickable(enabled = canDecode) { handleDecodedRaw(pasteText) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("reconcile_qr_decode_btn"),
                                        color = Color.White,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    }
                }

                // ── STEP 2: SCANNED WORKER LIST ──
                if (step == ReconcileScanStep.Workers && scannedPayload != null) {
                    val payload = scannedPayload!!
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(end = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val ownerRot by animateFloatAsState(if (showLocalOwnerPicker) 90f else 0f, label = "cmpOwnerRot")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (showLocalOwnerPicker) CN.well else CN.canvas)
                                    .clickable { showLocalOwnerPicker = !showLocalOwnerPicker }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                OwnerAvatarIcon(
                                    prefs = prefs,
                                    size = 30.dp,
                                    onWell = showLocalOwnerPicker,
                                    ownerId = compareOwnerId,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = t("reconcile_qr_compare_owner") +
                                            if (!payload.g.isNullOrEmpty()) " · ${payload.g}" else "",
                                        color = CN.secondary,
                                        fontFamily = CN.fontBody,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = compareOwnerName,
                                        color = CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                RqChevronRightIcon(
                                    size = 16.dp,
                                    color = CN.tertiary,
                                    modifier = Modifier.rotate(ownerRot),
                                )
                            }

                            AnimatedVisibility(
                                visible = showLocalOwnerPicker,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 144.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    val allActive = compareOwnerId == null
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (allActive) CN.ink else CN.canvas)
                                            .clickable {
                                                compareOwnerId = null
                                                showLocalOwnerPicker = false
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = t("reconcile_qr_all_owners"),
                                            color = if (allActive) CN.inkInverse else CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (allActive) RqCheckIcon(size = 16.dp, color = CN.inkInverse)
                                    }
                                    gardenOwners.forEach { g ->
                                        val active = compareOwnerId == g.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (active) CN.ink else CN.canvas)
                                                .clickable {
                                                    compareOwnerId = g.id
                                                    showLocalOwnerPicker = false
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            OwnerAvatarIcon(prefs = prefs, size = 24.dp, onWell = active, ownerId = g.id)
                                            Text(
                                                text = g.name,
                                                color = if (active) CN.inkInverse else CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (active) RqCheckIcon(size = 16.dp, color = CN.inkInverse)
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = t("reconcile_qr_tap_worker_hint"),
                                color = CN.secondary,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (payload.m == ReconcileQrMode.Full) t("reconcile_mode_cols") else t("reconcile_mode_kg"),
                                color = CN.secondary,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.5.sp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            payload.w.forEach { rw ->
                                val quick = workerQuickStatuses[rw.n]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CN.canvas)
                                        .clickable { handleSelectRemoteWorker(rw) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    WorkerAvatarIcon(
                                        prefs = prefs,
                                        size = 36.dp,
                                        workerId = quick?.matchedWorker?.id,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rw.n,
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${rw.r.size} ${t("reconcile_qr_days_unit")} · ${formatDisplayKg(rw.totalKg)} kg",
                                            color = CN.secondary,
                                            fontFamily = CN.fontBody,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                        )
                                    }

                                    when {
                                        quick?.matchedWorker == null -> {
                                            Text(
                                                text = t("reconcile_qr_unpaired_badge"),
                                                color = CN.secondary,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.sp,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(CN.well)
                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }

                                        quick.isMatch == true -> {
                                            Row(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(matchColors.bg)
                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                RqCheckCircle2Icon(size = 14.dp, color = matchColors.fg, strokeWidth = 2.2f)
                                                Text(
                                                    text = t("reconcile_qr_match"),
                                                    color = matchColors.fg,
                                                    fontFamily = CN.fontRounded,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 11.sp,
                                                )
                                            }
                                        }

                                        else -> {
                                            Row(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(CN.accentSoft)
                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                RqAlertCircleIcon(size = 14.dp, color = CN.accent, strokeWidth = 2.2f)
                                                Text(
                                                    text = t("reconcile_qr_mismatch"),
                                                    color = CN.accent,
                                                    fontFamily = CN.fontRounded,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 11.sp,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ── STEP 3: INSTANT COMPARISON RESULT ──
                if (step == ReconcileScanStep.Compare && scannedPayload != null && selectedRemoteWorker != null && comparison != null) {
                    val payload = scannedPayload!!
                    val cmp = comparison
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(end = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Overall Verdict Banner
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (cmp.isAllMatch) matchColors.bg else CN.accentSoft)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (cmp.isAllMatch) matchColors.fg else CN.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (cmp.isAllMatch) {
                                    RqCheckCircle2Icon(size = 24.dp, color = Color.White, strokeWidth = 2.4f)
                                } else {
                                    RqAlertCircleIcon(size = 24.dp, color = Color.White, strokeWidth = 2.4f)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (cmp.isAllMatch) t("reconcile_qr_verdict_match") else t("reconcile_qr_verdict_mismatch"),
                                    color = if (cmp.isAllMatch) matchColors.fg else CN.accent,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    lineHeight = 22.sp,
                                )
                                Text(
                                    text = if (cmp.isAllMatch) {
                                        "${cmp.matchedDays}/${cmp.days.size} ${t("reconcile_qr_days_unit")} · ${formatDisplayKg(cmp.localTotalKg)} kg"
                                    } else {
                                        "${cmp.matchedDays} ${t("reconcile_qr_match_short")} · $diffDayCount ${t("reconcile_qr_mismatch_short")}" +
                                            if (cmp.diffKg != 0.0) " · ${formatSignedKg(cmp.diffKg)}" else ""
                                    },
                                    color = CN.text,
                                    fontFamily = CN.fontBody,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                )
                            }
                        }

                        // Pairing selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val lwRot by animateFloatAsState(if (showLocalWorkerPicker) 90f else 0f, label = "lwRot")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (showLocalWorkerPicker) CN.well else CN.canvas)
                                    .clickable {
                                        showLocalWorkerPicker = !showLocalWorkerPicker
                                        showLocalOwnerPicker = false
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                WorkerAvatarIcon(prefs = prefs, size = 28.dp, workerId = compareLocalWorkerId)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = t("reconcile_qr_local_worker_label"),
                                        color = CN.secondary,
                                        fontFamily = CN.fontBody,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.5.sp,
                                    )
                                    Text(
                                        text = compareLocalWorkerName,
                                        color = CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                RqChevronRightIcon(
                                    size = 16.dp,
                                    color = CN.tertiary,
                                    modifier = Modifier.rotate(lwRot),
                                )
                            }

                            AnimatedVisibility(
                                visible = showLocalWorkerPicker,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 144.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    workers.forEach { w ->
                                        val active = compareLocalWorkerId == w.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (active) CN.ink else CN.canvas)
                                                .clickable {
                                                    compareLocalWorkerId = w.id
                                                    showLocalWorkerPicker = false
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            WorkerAvatarIcon(prefs = prefs, size = 24.dp, inverted = active, workerId = w.id)
                                            Text(
                                                text = w.name,
                                                color = if (active) CN.inkInverse else CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (active) RqCheckIcon(size = 16.dp, color = CN.inkInverse)
                                        }
                                    }
                                }
                            }

                            if (compareLocalWorkerId == null) {
                                Text(
                                    text = t("reconcile_qr_pick_local_hint"),
                                    color = CN.accent,
                                    fontFamily = CN.fontBody,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                )
                            }
                            if (payload.m == ReconcileQrMode.Kg) {
                                Text(
                                    text = t("reconcile_qr_compact_note"),
                                    color = CN.secondary,
                                    fontFamily = CN.fontBody,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                )
                            }
                        }

                        // Filter pill when there are both matched and mismatched days
                        if (cmp.matchedDays > 0 && diffDayCount > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(CN.canvas)
                                    .padding(4.dp),
                            ) {
                                val allActive = resultFilter == "all"
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (allActive) CN.ink else Color.Transparent)
                                        .clickable { resultFilter = "all" }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${t("reconcile_qr_filter_all")} (${cmp.days.size})",
                                        color = if (allActive) CN.inkInverse else CN.secondary,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                                val diffActive = resultFilter == "diff"
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (diffActive) CN.accent else Color.Transparent)
                                        .clickable { resultFilter = "diff" }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${t("reconcile_qr_mismatch")} ($diffDayCount)",
                                        color = if (diffActive) Color.White else CN.secondary,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }

                        // Date-by-date comparison cards
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            visibleDays.forEach { day ->
                                val isMatch = day.status == DayCompareStatus.Match
                                val badgeLabel = when (day.status) {
                                    DayCompareStatus.Match -> t("reconcile_qr_match")
                                    DayCompareStatus.OnlyLocal -> t("reconcile_qr_only_local")
                                    DayCompareStatus.OnlyRemote -> t("reconcile_qr_only_remote")
                                    DayCompareStatus.Mismatch -> t("reconcile_qr_mismatch")
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CN.canvas)
                                        .border(
                                            width = if (isMatch) 1.dp else 1.5.dp,
                                            color = if (isMatch) matchColors.ring else CN.accent,
                                            shape = RoundedCornerShape(22.dp),
                                        ),
                                ) {
                                    // Day header
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = formatIsoToDmy(day.date),
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                        )
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isMatch) matchColors.bg else CN.accentSoft)
                                                .padding(horizontal = 10.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            if (isMatch) {
                                                RqCheckCircle2Icon(size = 12.dp, color = matchColors.fg, strokeWidth = 2.2f)
                                            } else {
                                                RqAlertCircleIcon(size = 12.dp, color = CN.accent, strokeWidth = 2.2f)
                                            }
                                            Text(
                                                text = badgeLabel,
                                                color = if (isMatch) matchColors.fg else CN.accent,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.5.sp,
                                            )
                                        }
                                    }
                                    HorizontalDivider(thickness = 1.dp, color = CN.hairline)

                                    // Columns
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        day.columns.forEach { col ->
                                            val colMatch = !col.isMismatch &&
                                                day.status != DayCompareStatus.OnlyLocal &&
                                                day.status != DayCompareStatus.OnlyRemote
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(
                                                        text = "${t("col_label")} ${col.colIndex + 1}",
                                                        color = if (colMatch) CN.secondary else CN.accent,
                                                        fontFamily = CN.fontRounded,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                    )
                                                    if (colMatch) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        ) {
                                                            RqCheckIcon(size = 12.dp, color = matchColors.fg, strokeWidth = 2.8f)
                                                            Text(
                                                                text = "${formatDisplayKg(col.localSum)} kg",
                                                                color = matchColors.fg,
                                                                fontFamily = CN.fontRounded,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = 11.sp,
                                                            )
                                                        }
                                                    } else {
                                                        Text(
                                                            text = if (col.sumMismatch) {
                                                                "${t("reconcile_qr_mismatch")} (${formatSignedKg(col.sumDiff)})"
                                                            } else {
                                                                t("reconcile_qr_mismatch_cells")
                                                            },
                                                            color = CN.accent,
                                                            fontFamily = CN.fontRounded,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 10.5.sp,
                                                            modifier = Modifier
                                                                .clip(CircleShape)
                                                                .background(CN.accentSoft)
                                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }

                                                if (colMatch) {
                                                    if (payload.m == ReconcileQrMode.Full && col.localValues.isNotEmpty()) {
                                                        Row(
                                                            modifier = Modifier.padding(start = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(
                                                                text = col.localValues.joinToString(" | ") { formatDisplayKg(it) },
                                                                color = CN.ink,
                                                                fontFamily = CN.fontRounded,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.5.sp,
                                                            )
                                                            Text(
                                                                text = " = ",
                                                                color = CN.tertiary,
                                                                fontFamily = CN.fontRounded,
                                                                fontWeight = FontWeight.Normal,
                                                                fontSize = 12.5.sp,
                                                            )
                                                            Text(
                                                                text = "${formatDisplayKg(col.localSum)} kg",
                                                                color = matchColors.fg,
                                                                fontFamily = CN.fontRounded,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.5.sp,
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(CN.surface)
                                                            .padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        // Local row
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.Top,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        ) {
                                                            Text(
                                                                text = t("reconcile_qr_this_device"),
                                                                color = CN.secondary,
                                                                fontFamily = CN.fontBody,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.sp,
                                                                modifier = Modifier
                                                                    .width(68.dp)
                                                                    .padding(top = 2.dp),
                                                            )
                                                            FlowRow(
                                                                modifier = Modifier.weight(1f),
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                            ) {
                                                                if (payload.m == ReconcileQrMode.Full) {
                                                                    if (col.localValues.isNotEmpty()) {
                                                                        col.localValues.forEachIndexed { vi, v ->
                                                                            val isDiff = col.cellMismatches.getOrNull(vi) == true
                                                                            Text(
                                                                                text = formatDisplayKg(v),
                                                                                color = if (isDiff) CN.accent else CN.ink,
                                                                                fontFamily = CN.fontRounded,
                                                                                fontWeight = FontWeight.Bold,
                                                                                fontSize = 12.sp,
                                                                                modifier = Modifier
                                                                                    .clip(RoundedCornerShape(6.dp))
                                                                                    .background(if (isDiff) CN.accentSoft else Color.Transparent)
                                                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                                            )
                                                                        }
                                                                    } else {
                                                                        Text("—", color = CN.tertiary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                                    }
                                                                }
                                                                Spacer(Modifier.weight(1f, fill = false))
                                                                Text(
                                                                    text = "= ${formatDisplayKg(col.localSum)} kg",
                                                                    color = if (col.sumMismatch) CN.accent else CN.ink,
                                                                    fontFamily = CN.fontRounded,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    fontSize = 12.sp,
                                                                    modifier = Modifier.padding(top = 2.dp),
                                                                )
                                                            }
                                                        }

                                                        HorizontalDivider(thickness = 1.dp, color = CN.hairline)

                                                        // Remote row
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.Top,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        ) {
                                                            Text(
                                                                text = t("reconcile_qr_other_device"),
                                                                color = CN.secondary,
                                                                fontFamily = CN.fontBody,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.sp,
                                                                modifier = Modifier
                                                                    .width(68.dp)
                                                                    .padding(top = 2.dp),
                                                            )
                                                            FlowRow(
                                                                modifier = Modifier.weight(1f),
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                            ) {
                                                                if (payload.m == ReconcileQrMode.Full) {
                                                                    if (col.remoteValues.isNotEmpty()) {
                                                                        col.remoteValues.forEachIndexed { vi, v ->
                                                                            val isDiff = col.cellMismatches.getOrNull(vi) == true
                                                                            Text(
                                                                                text = formatDisplayKg(v),
                                                                                color = if (isDiff) CN.accent else CN.ink,
                                                                                fontFamily = CN.fontRounded,
                                                                                fontWeight = FontWeight.Bold,
                                                                                fontSize = 12.sp,
                                                                                modifier = Modifier
                                                                                    .clip(RoundedCornerShape(6.dp))
                                                                                    .background(if (isDiff) CN.accentSoft else Color.Transparent)
                                                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                                            )
                                                                        }
                                                                    } else {
                                                                        Text("—", color = CN.tertiary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                                    }
                                                                }
                                                                Spacer(Modifier.weight(1f, fill = false))
                                                                Text(
                                                                    text = "= ${formatDisplayKg(col.remoteSum)} kg",
                                                                    color = if (col.sumMismatch) CN.accent else CN.ink,
                                                                    fontFamily = CN.fontRounded,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    fontSize = 12.sp,
                                                                    modifier = Modifier.padding(top = 2.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Day Total footer
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(CN.well)
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = t("reconcile_total"),
                                            color = CN.secondary,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                        )
                                        Text(
                                            text = if (isMatch) {
                                                "${formatDisplayKg(day.localTotalKg)} kg"
                                            } else {
                                                "${formatDisplayKg(day.localTotalKg)} kg ↔ ${formatDisplayKg(day.remoteTotalKg)} kg (${formatSignedKg(day.totalDiff)})"
                                            },
                                            color = if (isMatch) matchColors.fg else CN.accent,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }
                        }

                        // Overall totals Hero Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(CN.cardInkBg)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = t("reconcile_qr_this_device"),
                                    color = CN.cardInkMuted,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                )
                                Text(
                                    text = "${formatDisplayKg(cmp.localTotalKg)} kg",
                                    color = CN.cardInkFg,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = t("reconcile_qr_other_device"),
                                    color = CN.cardInkMuted,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                )
                                Text(
                                    text = "${formatDisplayKg(cmp.remoteTotalKg)} kg",
                                    color = CN.cardInkFg,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = Color(0x24FFFFFF))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = t("reconcile_qr_result_label"),
                                    color = CN.cardInkMuted,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                                Text(
                                    text = if (cmp.isAllMatch) {
                                        t("reconcile_qr_match")
                                    } else {
                                        "${t("reconcile_qr_mismatch")} (${formatSignedKg(cmp.diffKg)})"
                                    },
                                    color = if (cmp.isAllMatch) Color(0xFF4ADE80) else Color(0xFFFF6A4A),
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
