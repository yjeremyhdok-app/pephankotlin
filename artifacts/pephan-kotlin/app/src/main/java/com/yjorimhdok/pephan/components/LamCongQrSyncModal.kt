package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.components.icons.IcoCheck
import com.yjorimhdok.pephan.components.icons.IcoClose
import com.yjorimhdok.pephan.components.icons.IcoQrGenerate
import com.yjorimhdok.pephan.components.icons.IcoQrScan
import com.yjorimhdok.pephan.hooks.AppThemeMode
import com.yjorimhdok.pephan.hooks.DayStatus
import com.yjorimhdok.pephan.hooks.LocalDataStateHolder
import com.yjorimhdok.pephan.hooks.useTheme
import com.yjorimhdok.pephan.lib.DecodeLamCongQrResult
import com.yjorimhdok.pephan.lib.LAM_CONG_QR_MAX_HARD_BYTES
import com.yjorimhdok.pephan.lib.LAM_CONG_QR_MAX_RECOMMENDED_BYTES
import com.yjorimhdok.pephan.lib.LamCongImportSummary
import com.yjorimhdok.pephan.lib.LamCongQrPayload
import com.yjorimhdok.pephan.lib.LocalGardenOwner
import com.yjorimhdok.pephan.lib.LocalWorker
import com.yjorimhdok.pephan.lib.applyLamCongQrImport
import com.yjorimhdok.pephan.lib.buildLamCongQrPayloadForWorker
import com.yjorimhdok.pephan.lib.decodeLamCongQrPayload
import com.yjorimhdok.pephan.lib.encodeLamCongQrPayload
import com.yjorimhdok.pephan.lib.inspectLamCongQrImport
import com.yjorimhdok.pephan.lib.readLamCongAttendanceForPair
import com.yjorimhdok.pephan.lib.saveImageNative
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import com.yjorimhdok.pephan.components.ui.ReportModalOpen

private fun lcBitmapToPngDataUrl(bitmap: Bitmap): String {
    val bos = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, bos)
    val b64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
    return "data:image/png;base64,$b64"
}

private fun formatShortDm(iso: String): String {
    val clean = iso.take(10)
    val parts = clean.split("-")
    return if (parts.size == 3) "${parts[2]}/${parts[1]}" else clean
}

private enum class LamCongQrTab {
    Scan,
    Generate,
}

/**
 * Modal Quét & Tạo QR dành riêng cho mục Làm công (KHÔNG có tab Quét tài liệu).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LamCongQrSyncModal(
    open: Boolean,
    prefs: SharedPreferences,
    localData: LocalDataStateHolder,
    workers: List<LocalWorker>,
    gardenOwners: List<LocalGardenOwner>,
    currentWorkerId: Int?,
    currentOwnerId: Int?,
    adminSalary: Int,
    overtimeRate: Int,
    onClose: () -> Unit,
    onImported: (LamCongImportSummary) -> Unit,
    onShowToast: (String) -> Unit,
    t: (String) -> String,
) {
    if (!open) return

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isDark = useTheme().theme == AppThemeMode.Dark

    var activeTab by remember(open) { mutableStateOf(LamCongQrTab.Scan) }

    // Scan tab state
    var scanError by remember(open) { mutableStateOf<String?>(null) }
    var decodedPayload by remember(open) { mutableStateOf<LamCongQrPayload?>(null) }
    var lastImportDone by remember(open) { mutableStateOf<LamCongImportSummary?>(null) }

    val pickQrImage = rememberQrImagePicker()

    // Generate tab state
    var genWorkerId by remember(open, currentWorkerId, workers) {
        mutableStateOf(currentWorkerId ?: workers.firstOrNull()?.id)
    }
    var genOwnerId by remember(open, currentOwnerId, gardenOwners) {
        mutableStateOf(currentOwnerId ?: gardenOwners.firstOrNull()?.id)
    }
    var selectAllDates by remember(open) { mutableStateOf(true) }
    var pickedDates by remember(open) { mutableStateOf(emptySet<String>()) }
    var generatedCode by remember(open) { mutableStateOf<String?>(null) }
    var generatedDayCount by remember(open) { mutableStateOf(0) }
    var qrBitmap by remember(open) { mutableStateOf<Bitmap?>(null) }
    var isGenerating by remember(open) { mutableStateOf(false) }
    var genError by remember(open) { mutableStateOf<String?>(null) }

    val selectedWorker = workers.find { it.id == genWorkerId }
    val selectedOwner = gardenOwners.find { it.id == genOwnerId }

    val pairAttendance = remember(genWorkerId, genOwnerId, open) {
        if (genWorkerId != null && genOwnerId != null) {
            readLamCongAttendanceForPair(prefs, genWorkerId!!, genOwnerId!!)
        } else {
            emptyMap()
        }
    }
    val sortedDates = remember(pairAttendance) {
        pairAttendance.keys.map { it.take(10) }.distinct().sortedDescending()
    }

    // Reset generated QR whenever selection changes
    LaunchedEffect(genWorkerId, genOwnerId, selectAllDates, pickedDates) {
        generatedCode = null
        qrBitmap = null
        genError = null
    }

    // Encode bitmap off main thread
    LaunchedEffect(generatedCode) {
        val code = generatedCode
        if (code.isNullOrEmpty()) {
            qrBitmap = null
            isGenerating = false
            return@LaunchedEffect
        }
        val byteLen = code.toByteArray(Charsets.UTF_8).size
        if (byteLen > LAM_CONG_QR_MAX_HARD_BYTES) {
            qrBitmap = null
            isGenerating = false
            return@LaunchedEffect
        }
        isGenerating = true
        qrBitmap = withContext(Dispatchers.Default) {
            generateQrBitmap(code, sizePx = 720)
        }
        isGenerating = false
    }

    fun handleRawDecoded(raw: String) {
        if (decodedPayload != null) return
        when (val res = decodeLamCongQrPayload(raw)) {
            is DecodeLamCongQrResult.Ok -> {
                scanError = null
                lastImportDone = null
                decodedPayload = res.payload
            }
            is DecodeLamCongQrResult.Error -> {
                scanError = when (res.reason) {
                    "is_reconcile_qr" -> t("sync_qr_err_reconcile_code")
                    "is_khoan_sync_qr" -> t("lc_qr_err_is_khoan")
                    else -> t("sync_qr_err_invalid")
                }
            }
        }
    }

    fun runGenerate() {
        val w = selectedWorker
        val g = selectedOwner
        if (w == null || g == null) {
            genError = t("sync_qr_pick_both_err")
            return
        }
        if (sortedDates.isEmpty()) {
            genError = t("lc_qr_no_data")
            return
        }
        val targetDates: Set<String>? = if (selectAllDates) {
            null
        } else {
            val valid = pickedDates.filter { it in sortedDates }.toSet()
            if (valid.isEmpty()) {
                genError = t("lc_qr_no_data")
                return
            }
            valid
        }
        val payload = buildLamCongQrPayloadForWorker(
            prefs = prefs,
            workerId = w.id,
            workerName = w.name,
            ownerId = g.id,
            ownerName = g.name,
            selectedDates = targetDates,
            fallbackSalary = adminSalary,
            fallbackOvertimeRate = overtimeRate,
        )
        if (payload == null) {
            genError = t("lc_qr_no_data")
            return
        }
        genError = null
        generatedDayCount = payload.workers.sumOf { it.days.size }
        generatedCode = encodeLamCongQrPayload(payload)
    }

    val okBg = if (isDark) Color(0x2610B981) else Color(0xFFECFDF5)
    val okFg = if (isDark) Color(0xFF34D399) else Color(0xFF047857)
    val warnBg = if (isDark) Color(0x26F59E0B) else Color(0xFFFEF3C7)
    val warnFg = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
    val errBg = if (isDark) Color(0x26EF4444) else Color(0xFFFEE2E2)
    val errFg = if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C)
    val infoBg = if (isDark) Color(0x263B82F6) else Color(0xFFEFF6FF)
    val infoFg = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)

    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .heightIn(max = 760.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(CN.surface)
                    .border(1.dp, CN.hairline, RoundedCornerShape(28.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CN.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoQrScan(size = 20.dp, tint = CN.accent, accentTint = CN.accent)
                        }
                        Column {
                            Text(
                                text = t("lc_qr_title"),
                                color = CN.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = t("lc_label"),
                                color = CN.secondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CN.canvas)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoClose(size = 16.dp, tint = CN.secondary)
                    }
                }

                // 2-tab switcher ONLY (Quét QR | Tạo QR) — NO document scan tab
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(CN.canvas)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val scanSelected = activeTab == LamCongQrTab.Scan
                    val genSelected = activeTab == LamCongQrTab.Generate

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (scanSelected) CN.ink else Color.Transparent)
                            .clickable { activeTab = LamCongQrTab.Scan }
                            .padding(vertical = 9.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IcoQrScan(
                            size = 15.dp,
                            tint = if (scanSelected) CN.surface else CN.secondary,
                            accentTint = if (scanSelected) CN.accent else CN.secondary,
                        )
                        Text(
                            text = t("sync_qr_tab_scan"),
                            color = if (scanSelected) CN.surface else CN.secondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (genSelected) CN.ink else Color.Transparent)
                            .clickable { activeTab = LamCongQrTab.Generate }
                            .padding(vertical = 9.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IcoQrGenerate(
                            size = 15.dp,
                            tint = if (genSelected) CN.surface else CN.secondary,
                            accentTint = if (genSelected) CN.accent else CN.secondary,
                        )
                        Text(
                            text = t("sync_qr_tab_generate"),
                            color = if (genSelected) CN.surface else CN.secondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                        )
                    }
                }

                // Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (activeTab == LamCongQrTab.Scan) {
                        val payload = decodedPayload
                        if (payload == null) {
                            // Live Camera Scanner
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(250.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xFF111318))
                                    .border(1.5.dp, CN.hairline, RoundedCornerShape(20.dp)),
                            ) {
                                CameraQrScannerPreview(
                                    onDecoded = { handleRawDecoded(it) },
                                    modifier = Modifier.fillMaxWidth().height(250.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(170.dp)
                                        .border(2.dp, Color.White.copy(alpha = 0.78f), RoundedCornerShape(18.dp)),
                                )
                            }

                            Text(
                                text = t("lc_qr_scan_desc"),
                                color = CN.secondary,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            if (!scanError.isNullOrEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(errBg)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = scanError ?: "",
                                        color = errFg,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(CN.accent)
                                        .clickable {
                                            pickQrImage { raw ->
                                                if (raw.isNullOrEmpty()) {
                                                    scanError = t("reconcile_qr_not_found_img")
                                                } else {
                                                    handleRawDecoded(raw)
                                                }
                                            }
                                        }
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("reconcile_qr_pick_image"),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(CN.canvas)
                                        .border(1.dp, CN.hairline, CircleShape)
                                        .clickable {
                                            val clipText = clipboard.getText()?.text?.trim().orEmpty()
                                            if (clipText.isEmpty()) {
                                                scanError = t("sync_qr_err_invalid")
                                            } else {
                                                handleRawDecoded(clipText)
                                            }
                                        }
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("reconcile_qr_paste_btn"),
                                        color = CN.ink,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        } else {
                            // Import preview
                            val previews = remember(payload, workers, gardenOwners, currentOwnerId, lastImportDone) {
                                inspectLamCongQrImport(prefs, localData, payload, currentOwnerId)
                            }
                            val totalAdded = previews.sumOf { it.addedDates.size }
                            val totalDiff = previews.sumOf { it.diffDates.size }
                            val anyNewWorker = previews.any { it.willCreateWorker }

                            val summary = lastImportDone
                            if (summary != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(okBg)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    IcoCheck(size = 18.dp, tint = okFg)
                                    val msg = buildString {
                                        if (summary.addedDays > 0) {
                                            append("${t("sync_qr_imported_toast")} ${summary.addedDays} ${t("reconcile_qr_days_unit")}")
                                        }
                                        if (summary.updatedDays > 0) {
                                            if (isNotEmpty()) append(" · ")
                                            append("${t("sync_qr_updated_toast")} ${summary.updatedDays} ${t("reconcile_qr_days_unit")}")
                                        }
                                        if (isEmpty()) {
                                            append(t("sync_qr_already_up_to_date"))
                                        }
                                    }
                                    Text(msg, color = okFg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }

                            previews.forEach { p ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(CN.canvas)
                                        .border(1.dp, CN.hairline, RoundedCornerShape(18.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = p.workerName,
                                                color = CN.ink,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (p.ownerName.isNotBlank()) {
                                                Text(
                                                    text = p.ownerName,
                                                    color = CN.secondary,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        if (p.willCreateWorker) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(infoBg)
                                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    text = t("lc_qr_new_worker_badge"),
                                                    color = infoFg,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(okBg)
                                                .padding(horizontal = 9.dp, vertical = 3.dp),
                                        ) {
                                            Text(
                                                text = "${t("sync_qr_stat_added")}: ${p.addedDates.size}",
                                                color = okFg,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(CN.surface)
                                                .border(1.dp, CN.hairline, CircleShape)
                                                .padding(horizontal = 9.dp, vertical = 3.dp),
                                        ) {
                                            Text(
                                                text = "${t("sync_qr_stat_synced")}: ${p.unchangedDates.size}",
                                                color = CN.secondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                        if (p.diffDates.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(warnBg)
                                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    text = "${t("sync_qr_stat_diff")}: ${p.diffDates.size}",
                                                    color = warnFg,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }

                                    if (p.addedDates.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            p.addedDates.sortedDescending().take(12).forEach { dt ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(okBg)
                                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                                ) {
                                                    Text(
                                                        text = "+${formatShortDm(dt)}",
                                                        color = okFg,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                }
                                            }
                                            if (p.addedDates.size > 12) {
                                                Text(
                                                    text = "+${p.addedDates.size - 12}",
                                                    color = okFg,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(top = 3.dp),
                                                )
                                            }
                                        }
                                    }

                                    if (p.diffDates.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            p.diffDates.sortedDescending().take(8).forEach { dt ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(warnBg)
                                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                                ) {
                                                    Text(
                                                        text = "≠${formatShortDm(dt)}",
                                                        color = warnFg,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                }
                                            }
                                            if (p.diffDates.size > 8) {
                                                Text(
                                                    text = "+${p.diffDates.size - 8}",
                                                    color = warnFg,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(top = 3.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (totalAdded == 0 && totalDiff == 0 && !anyNewWorker && summary == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(okBg)
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("sync_qr_already_up_to_date"),
                                        color = okFg,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }

                            if (totalAdded > 0 || anyNewWorker) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .background(CN.accent)
                                        .clickable {
                                            val res = applyLamCongQrImport(
                                                prefs = prefs,
                                                localData = localData,
                                                payload = payload,
                                                fallbackOwnerId = currentOwnerId,
                                                overwriteExisting = false,
                                            )
                                            lastImportDone = res
                                            onImported(res)
                                            onShowToast(
                                                if (res.addedDays > 0) {
                                                    "${t("sync_qr_imported_toast")} ${res.addedDays} ${t("reconcile_qr_days_unit")}"
                                                } else {
                                                    t("sync_qr_already_up_to_date")
                                                },
                                            )
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("sync_qr_import_now_btn"),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                    )
                                }
                            }

                            if (totalDiff > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .background(warnBg)
                                        .border(1.dp, warnFg.copy(alpha = 0.35f), CircleShape)
                                        .clickable {
                                            val res = applyLamCongQrImport(
                                                prefs = prefs,
                                                localData = localData,
                                                payload = payload,
                                                fallbackOwnerId = currentOwnerId,
                                                overwriteExisting = true,
                                            )
                                            lastImportDone = res
                                            onImported(res)
                                            onShowToast(
                                                "${t("sync_qr_updated_toast")} ${res.addedDays + res.updatedDays} ${t("reconcile_qr_days_unit")}",
                                            )
                                        }
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("sync_qr_overwrite_btn"),
                                        color = warnFg,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(CN.canvas)
                                        .border(1.dp, CN.hairline, CircleShape)
                                        .clickable {
                                            decodedPayload = null
                                            lastImportDone = null
                                            scanError = null
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("sync_qr_scan_another"),
                                        color = CN.ink,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(CN.ink)
                                        .clickable(onClick = onClose)
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("sync_qr_done_btn"),
                                        color = CN.surface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    } else {
                        // TAB 2: TẠO QR
                        if (workers.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    text = t("worker_label"),
                                    color = CN.secondary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    workers.forEach { w ->
                                        val selected = w.id == genWorkerId
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (selected) CN.ink else CN.canvas)
                                                .border(
                                                    1.dp,
                                                    if (selected) CN.ink else CN.hairline,
                                                    CircleShape,
                                                )
                                                .clickable {
                                                    genWorkerId = w.id
                                                    pickedDates = emptySet()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = w.name,
                                                color = if (selected) CN.surface else CN.ink,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.5.sp,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (gardenOwners.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    text = t("garden_owner_label"),
                                    color = CN.secondary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    gardenOwners.forEach { g ->
                                        val selected = g.id == genOwnerId
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (selected) CN.ink else CN.canvas)
                                                .border(
                                                    1.dp,
                                                    if (selected) CN.ink else CN.hairline,
                                                    CircleShape,
                                                )
                                                .clickable {
                                                    genOwnerId = g.id
                                                    pickedDates = emptySet()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = g.name,
                                                color = if (selected) CN.surface else CN.ink,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.5.sp,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = CN.hairline)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = t("sync_qr_date_section"),
                                color = CN.secondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                            )

                            if (sortedDates.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(CN.canvas)
                                        .padding(14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("lc_qr_no_data"),
                                        color = CN.tertiary,
                                        fontSize = 12.5.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (selectAllDates) CN.accent else CN.canvas)
                                            .border(
                                                1.dp,
                                                if (selectAllDates) CN.accent else CN.hairline,
                                                CircleShape,
                                            )
                                            .clickable {
                                                selectAllDates = !selectAllDates
                                                if (selectAllDates) pickedDates = emptySet()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = "${t("sync_qr_all_dates")} (${sortedDates.size})",
                                            color = if (selectAllDates) Color.White else CN.ink,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                        )
                                    }

                                    sortedDates.forEach { dt ->
                                        val rec = pairAttendance[dt]
                                        val isAbsent = rec?.status == DayStatus.Absent
                                        val isSelected = !selectAllDates && dt in pickedDates
                                        val dotColor = if (isAbsent) errFg else okFg
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isSelected) CN.ink else CN.canvas)
                                                .border(
                                                    1.dp,
                                                    if (isSelected) CN.ink else CN.hairline,
                                                    CircleShape,
                                                )
                                                .clickable {
                                                    if (selectAllDates) {
                                                        selectAllDates = false
                                                        pickedDates = setOf(dt)
                                                    } else {
                                                        pickedDates = if (dt in pickedDates) {
                                                            pickedDates - dt
                                                        } else {
                                                            pickedDates + dt
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) CN.accent else dotColor),
                                            )
                                            Text(
                                                text = formatShortDm(dt),
                                                color = if (isSelected) CN.surface else CN.ink,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!genError.isNullOrEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(errBg)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = genError ?: "",
                                    color = errFg,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        val code = generatedCode
                        if (code == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(if (sortedDates.isNotEmpty()) CN.accent else CN.canvas)
                                    .clickable(enabled = sortedDates.isNotEmpty()) { runGenerate() }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = t("sync_qr_generate_btn"),
                                    color = if (sortedDates.isNotEmpty()) Color.White else CN.tertiary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                            }
                        } else {
                            val byteLen = code.toByteArray(Charsets.UTF_8).size
                            val tooLarge = byteLen > LAM_CONG_QR_MAX_HARD_BYTES
                            val dense = byteLen > LAM_CONG_QR_MAX_RECOMMENDED_BYTES

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(CN.canvas)
                                    .border(1.dp, CN.hairline, RoundedCornerShape(20.dp))
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "${selectedWorker?.name ?: ""} · $generatedDayCount ${t("reconcile_qr_days_unit")}",
                                    color = CN.ink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                )

                                when {
                                    tooLarge -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(warnBg)
                                                .padding(12.dp),
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = t("reconcile_qr_too_large_title"),
                                                    color = warnFg,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                )
                                                Text(
                                                    text = t("sync_qr_pick_fewer_dates"),
                                                    color = warnFg,
                                                    fontSize = 12.sp,
                                                )
                                            }
                                        }
                                    }
                                    isGenerating -> {
                                        Box(
                                            modifier = Modifier.size(220.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CircularProgressIndicator(color = CN.accent)
                                        }
                                    }
                                    qrBitmap != null -> {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(Color.White)
                                                .padding(12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Image(
                                                bitmap = qrBitmap!!.asImageBitmap(),
                                                contentDescription = t("lc_qr_title"),
                                                modifier = Modifier.size(220.dp),
                                            )
                                        }
                                        Text(
                                            text = if (dense) t("sync_qr_dense_hint") else t("sync_qr_show_hint"),
                                            color = if (dense) warnFg else CN.secondary,
                                            fontSize = 11.5.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (qrBitmap != null && !tooLarge) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CircleShape)
                                                .background(CN.ink)
                                                .clickable {
                                                    val bmp = qrBitmap ?: return@clickable
                                                    val safeName = (selectedWorker?.name ?: "lamcong")
                                                        .replace(Regex("[^a-zA-Z0-9_-]+"), "_")
                                                        .take(24)
                                                    val fileName = "PEPHAN_LC_${safeName}_${System.currentTimeMillis()}.png"
                                                    val saved = saveImageNative(context, fileName, lcBitmapToPngDataUrl(bmp))
                                                    if (saved.saved) {
                                                        onShowToast(t("reconcile_qr_save_btn") + " ✓")
                                                    }
                                                }
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = t("reconcile_qr_save_btn"),
                                                color = CN.surface,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(CN.surface)
                                            .border(1.dp, CN.hairline, CircleShape)
                                            .clickable {
                                                clipboard.setText(AnnotatedString(code))
                                                onShowToast(t("reconcile_qr_copied"))
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = t("reconcile_qr_copy_btn"),
                                            color = CN.ink,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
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
