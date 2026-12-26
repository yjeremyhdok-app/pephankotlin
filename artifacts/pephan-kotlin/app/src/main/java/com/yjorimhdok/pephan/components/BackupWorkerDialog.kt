package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.components.cornernook.NookCircleButton
import com.yjorimhdok.pephan.components.cornernook.NookCircleTone
import com.yjorimhdok.pephan.components.icons.IcoClose
import com.yjorimhdok.pephan.components.icons.IcoDollar
import com.yjorimhdok.pephan.components.icons.IcoLich
import com.yjorimhdok.pephan.components.icons.IcoNhapDuLieu
import com.yjorimhdok.pephan.components.icons.IcoXuatDuLieu
import com.yjorimhdok.pephan.hooks.Language
import com.yjorimhdok.pephan.hooks.useLanguage
import com.yjorimhdok.pephan.lib.AppliedImportSummary
import com.yjorimhdok.pephan.lib.BackupWorkerSummary
import com.yjorimhdok.pephan.theme.CN
import java.text.NumberFormat
import java.util.Locale
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.components.ui.nookElevatedSurface
import com.yjorimhdok.pephan.components.ui.ReportModalOpen

/**
 * Port 1:1 từ: artifacts/pephan/src/components/BackupWorkerDialog.tsx
 */
enum class BackupDialogMode {
    Export,
    Import,
    ImportSummary,
}

data class BackupImportOptions(
    val includePin: Boolean = false,
    val includeAdvances: Boolean = false,
)

private val VI_LOCALE = Locale("vi", "VN")
private val SHORT_DATE_REGEX = Regex("^(\\d{4})-(\\d{2})-(\\d{2})")

private fun formatKg(value: Double): String =
    NumberFormat.getNumberInstance(VI_LOCALE).apply {
        maximumFractionDigits = 1
    }.format(value)

private fun formatMoney(value: Double): String =
    NumberFormat.getNumberInstance(VI_LOCALE).apply {
        maximumFractionDigits = 0
    }.format(value)

private fun formatShortDate(iso: String): String {
    val m = SHORT_DATE_REGEX.find(iso) ?: return iso
    return "${m.groupValues[3]}/${m.groupValues[2]}/${m.groupValues[1]}"
}

@Composable
private fun BdCheckIcon(size: Dp, color: Color, strokeWidth: Float = 3.2f) {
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
private fun BdChevronRightIcon(size: Dp, color: Color, strokeWidth: Float = 2.8f) {
    Canvas(modifier = Modifier.size(size)) {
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
private fun BdKeyRoundIcon(size: Dp, color: Color, strokeWidth: Float = 2.3f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val stroke = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(color, radius = 5.5f, center = Offset(7.5f, 15.5f), style = stroke)
            drawLine(color, Offset(11.4f, 11.6f), Offset(21f, 2f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(16f, 7f), Offset(18.5f, 9.5f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(19f, 4f), Offset(21.5f, 6.5f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
fun BackupWorkerDialog(
    prefs: SharedPreferences,
    open: Boolean,
    mode: BackupDialogMode,
    workers: List<BackupWorkerSummary>,
    fileName: String? = null,
    exportedAt: String? = null,
    hasDeletePin: Boolean = false,
    hasAdvances: Boolean = false,
    importSummary: AppliedImportSummary? = null,
    onClose: () -> Unit,
    onConfirmExport: ((selectedIds: List<Int>, selectAll: Boolean) -> Unit)? = null,
    onConfirmImport: ((selectedIds: List<Int>, selectAll: Boolean, options: BackupImportOptions) -> Unit)? = null,
    onViewWorkerDetails: ((workerId: Int?, gardenOwnerId: Int?) -> Unit)? = null,
) {
    if (!open) return

    val langState = useLanguage()
    val isEde = langState.language == Language.Ede

    var selectedIds by remember { mutableStateOf<List<Int>>(emptyList()) }
    var includePin by remember { mutableStateOf(false) }
    var includeAdvances by remember { mutableStateOf(false) }
    var activeSummaryIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(open, mode, workers) {
        if (!open) return@LaunchedEffect
        if (mode == BackupDialogMode.Export || mode == BackupDialogMode.Import) {
            selectedIds = workers.map { it.id }
        }
        if (mode == BackupDialogMode.Import) {
            includePin = false
            includeAdvances = false
        }
        if (mode == BackupDialogMode.ImportSummary) {
            activeSummaryIdx = 0
        }
    }

    val allSelected = workers.isNotEmpty() && selectedIds.size == workers.size
    val activeWorkerSummary = importSummary?.importedWorkers?.getOrNull(activeSummaryIdx)

    val (selectedAdvCount, selectedAdvTotal) = remember(workers, selectedIds) {
        var count = 0
        var total = 0.0
        for (w in workers) {
            if (w.id !in selectedIds) continue
            count += w.advanceCount
            total += w.advanceTotal
        }
        count to total
    }

    val showAdvancesOption = mode == BackupDialogMode.Import &&
        (selectedAdvCount > 0 || (workers.isEmpty() && hasAdvances))
    val showPinOption = mode == BackupDialogMode.Import && hasDeletePin
    val showExtrasSection = showAdvancesOption || showPinOption
    val canConfirm = workers.isEmpty() || selectedIds.isNotEmpty()

    val exportTitle = if (isEde) "Êpôr kbrang" else "Xuất dữ liệu"
    val exportSub = if (isEde) "Ruah alŭ pĕ čiăng êpôr kbrang" else "Chọn người làm cần xuất dữ liệu"
    val importTitle = if (isEde) "Ĭmpôr kbrang" else "Nhập dữ liệu"
    val importPrompt = if (isEde) "Ruah alŭ pĕ čiăng ĭmpôr kbrang" else "Hãy chọn người làm cần nhập dữ liệu"
    val selectAllText = if (isEde) "Ruah jih jang" else "Chọn tất cả"
    val noWorkersExport = if (isEde) "Ka mâo alŭ pĕ ôh — srăng êpôr jih kbrang app" else "Chưa có người làm nào — sẽ xuất toàn bộ dữ liệu app"
    val noWorkersImport = if (isEde) "Ka mâo alŭ pĕ hlăm fĭl anei ôh" else "Không tìm thấy người làm trong file này"
    val noDataText = if (isEde) "Ka mâo kbrang ôh" else "Chưa có dữ liệu"
    val cancelText = if (isEde) "Bhŭi" else "Hủy"
    val exportBtn = if (isEde) "Êpôr kbrang" else "Xuất dữ liệu"
    val importBtn = if (isEde) "Mđing ĭmpôr" else "Xác nhận nhập"
    val summaryTitle = if (isEde) "Ĭmpôr dưi leh!" else "Nhập dữ liệu thành công!"
    val summarySub = if (isEde) "Dơ̆ng kbrang jăk alŭ pĕ" else "Dữ liệu đầy đủ đã sẵn sàng"
    val statRecords = if (isEde) "Hruê mkrat" else "Bản ghi"
    val statKg = if (isEde) "Hŏng kg" else "Tổng kg"
    val statAdvances = if (isEde) "Ư̆ng prăk" else "Ứng tiền"
    val statDays = if (isEde) "Hruê bruă" else "Ngày công"
    val gardensLabel = if (isEde) "Pô đang" else "Chủ vườn"
    val recentRecordsLabel = if (isEde) "Kbrang mkrat hruê" else "Ghi chép gần đây"
    val recentAdvancesLabel = if (isEde) "Kbrang ư̆ng prăk" else "Khoản ứng tiền"
    val viewFullLabel = if (isEde) "Dlăng jih kbrang" else "Xem đầy đủ dữ liệu"
    val closeText = if (isEde) "Kđăl" else "Đóng"
    val extrasTitle = if (isEde) "Ĭmpôr mơn (ruah pô)" else "Chọn nhập kèm (không tự động)"
    val pinOptionTitle = if (isEde) "Mã code (mật mã xoá)" else "Mã code (mật mã xoá)"
    val pinOptionSub = if (isEde) "Mă mơng fĭl anei (ka ĭmpôr ôh tơdah amâo ruah)" else "Chỉ nhập khi bạn tích chọn"
    val advOptionTitle = if (isEde) "Khoản ứng tiền" else "Khoản ứng tiền"
    val pinImportedBadge = if (isEde) "Ĭmpôr leh mã code" else "Đã nhập kèm mã code"

    fun selectedCountText(a: Int, b: Int) = if (isEde) "$a/$b alŭ pĕ" else "$a/$b người làm"
    fun recordsText(n: Int) = if (isEde) "$n hruê" else "$n bản ghi"
    fun advancesText(n: Int) = if (isEde) "$n ư̆ng prăk" else "$n ứng tiền"
    fun attendanceText(n: Int) = if (isEde) "$n hruê bruă" else "$n ngày công"
    fun advOptionSub(n: Int, total: Double): String = if (isEde) {
        if (n > 0) "$n khoản · ${formatMoney(total)}đ" else "Mă kbrang ư̆ng prăk hlăm fĭl"
    } else {
        if (n > 0) "$n khoản · ${formatMoney(total)}đ" else "Nhập kèm dữ liệu ứng tiền trong file"
    }

    fun renderMetaLine(w: BackupWorkerSummary): String {
        val parts = mutableListOf<String>()
        if (w.recordCount > 0) parts.add(recordsText(w.recordCount))
        if (w.totalKg > 0) parts.add("${formatKg(w.totalKg)} kg")
        if (w.attendanceDays > 0) parts.add(attendanceText(w.attendanceDays))
        if (w.advanceCount > 0) parts.add(advancesText(w.advanceCount))
        return if (parts.isNotEmpty()) parts.joinToString(" · ") else noDataText
    }

    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6B15171C)) // rgba(21,23,28,0.42)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val maxSheetH = maxHeight * 0.86f
            val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

            AnimatedVisibility(
                visible = true,
                enter = slideInVertically(
                    spring(dampingRatio = 29f / (2f * kotlin.math.sqrt(330f)), stiffness = 330f),
                    initialOffsetY = { it },
                ) + fadeIn(tween(160)),
                exit = slideOutVertically(
                    spring(dampingRatio = 29f / (2f * kotlin.math.sqrt(330f)), stiffness = 330f),
                    targetOffsetY = { it },
                ) + fadeOut(tween(160)),
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 576.dp) // max-w-xl
                        .fillMaxWidth()
                        .heightIn(max = maxSheetH)
                        .shadow(elevation = 24.dp, shape = sheetShape)
                        .clip(sheetShape)
                        .background(CN.surface)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .navigationBarsPadding()
                        .padding(bottom = 20.dp), // 1.25rem
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 4.dp), // pt-3 pb-1
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 6.dp) // w-10 h-1.5
                                .clip(RoundedCornerShape(999.dp))
                                .background(CN.well),
                        )
                    }

                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp), // px-5 pt-2 pb-3
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp), // gap-3
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp) // w-11 h-11
                                    .clip(CircleShape)
                                    .background(if (mode == BackupDialogMode.ImportSummary) CN.ink else CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                when (mode) {
                                    BackupDialogMode.Export -> IcoXuatDuLieu(size = 22.dp, tint = CN.ink)
                                    BackupDialogMode.Import -> IcoNhapDuLieu(size = 22.dp, tint = CN.ink)
                                    BackupDialogMode.ImportSummary -> BdCheckIcon(size = 20.dp, color = CN.inkInverse, strokeWidth = 3f)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (mode) {
                                        BackupDialogMode.Export -> exportTitle
                                        BackupDialogMode.Import -> importTitle
                                        BackupDialogMode.ImportSummary -> summaryTitle
                                    },
                                    color = CN.ink,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.38).sp,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = when (mode) {
                                        BackupDialogMode.Export -> exportSub
                                        BackupDialogMode.Import -> importPrompt
                                        BackupDialogMode.ImportSummary -> summarySub
                                    },
                                    color = CN.secondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = CN.fontBody,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        NookCircleButton(
                            onClick = onClose,
                            size = 38.dp,
                            tone = NookCircleTone.Well,
                        ) {
                            IcoClose(size = 16.dp, tint = CN.ink)
                        }
                    }

                    // Body: Export or Import worker picker
                    if (mode == BackupDialogMode.Export || mode == BackupDialogMode.Import) {
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 12.dp), // px-5 pb-3
                            verticalArrangement = Arrangement.spacedBy(10.dp), // space-y-2.5
                        ) {
                            if (mode == BackupDialogMode.Import && !fileName.isNullOrEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(CN.canvas)
                                        .padding(horizontal = 14.dp, vertical = 10.dp), // px-3.5 py-2.5
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = fileName,
                                        color = CN.ink,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (!exportedAt.isNullOrEmpty()) {
                                        Text(
                                            text = formatShortDate(exportedAt),
                                            color = CN.secondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        )
                                    }
                                }
                            }

                            // Select All Row
                            if (workers.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(if (allSelected) CN.ink else CN.canvas)
                                        .clickable {
                                            selectedIds = if (allSelected) emptyList() else workers.map { it.id }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp), // px-4 py-3
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (allSelected) CN.accent else CN.surface)
                                            .then(
                                                if (!allSelected) Modifier.border(2.dp, CN.tertiary, CircleShape)
                                                else Modifier,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (allSelected) BdCheckIcon(size = 14.dp, color = Color.White, strokeWidth = 3.2f)
                                    }
                                    Text(
                                        text = selectAllText,
                                        color = if (allSelected) CN.inkInverse else CN.ink,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (allSelected) Color.White.copy(alpha = 0.14f) else CN.well)
                                            .padding(horizontal = 10.dp, vertical = 4.dp), // px-2.5 py-1
                                    ) {
                                        Text(
                                            text = selectedCountText(selectedIds.size, workers.size),
                                            color = if (allSelected) CN.cardInkMuted else CN.secondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = CN.fontRounded,
                                            style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        )
                                    }
                                }
                            }

                            // Worker list
                            if (workers.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(CN.canvas)
                                        .padding(horizontal = 16.dp, vertical = 32.dp), // py-8 px-4
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (mode == BackupDialogMode.Export) noWorkersExport else noWorkersImport,
                                        color = CN.secondary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { // space-y-2
                                    workers.forEach { w ->
                                        val checked = w.id in selectedIds
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(CN.canvas)
                                                .clickable {
                                                    selectedIds = if (checked) {
                                                        selectedIds.filterNot { it == w.id }
                                                    } else {
                                                        selectedIds + w.id
                                                    }
                                                }
                                                .padding(horizontal = 14.dp, vertical = 12.dp), // px-3.5 py-3
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            WorkerAvatarIcon(prefs = prefs, size = 40.dp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = w.name,
                                                    color = CN.ink,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = renderMetaLine(w),
                                                    color = CN.secondary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(if (checked) CN.ink else CN.surface)
                                                    .then(
                                                        if (!checked) Modifier.border(2.dp, CN.tertiary, CircleShape)
                                                        else Modifier,
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (checked) BdCheckIcon(size = 14.dp, color = CN.inkInverse, strokeWidth = 3.2f)
                                            }
                                        }
                                    }
                                }
                            }

                            // Optional extras
                            if (showExtrasSection) {
                                Column(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = extrasTitle,
                                        color = CN.secondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )

                                    if (showAdvancesOption) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(if (includeAdvances) CN.accentSoft else CN.canvas)
                                                .clickable { includeAdvances = !includeAdvances }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(if (includeAdvances) CN.accent else CN.surface),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                IcoDollar(size = 18.dp, tint = if (includeAdvances) Color.White else CN.ink)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = advOptionTitle,
                                                    color = CN.ink,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = advOptionSub(selectedAdvCount, selectedAdvTotal),
                                                    color = if (includeAdvances) CN.accent else CN.secondary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(if (includeAdvances) CN.accent else CN.surface)
                                                    .then(
                                                        if (!includeAdvances) Modifier.border(2.dp, CN.tertiary, CircleShape)
                                                        else Modifier,
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (includeAdvances) BdCheckIcon(size = 14.dp, color = Color.White, strokeWidth = 3.2f)
                                            }
                                        }
                                    }

                                    if (showPinOption) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(if (includePin) CN.accentSoft else CN.canvas)
                                                .clickable { includePin = !includePin }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(if (includePin) CN.accent else CN.surface),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                BdKeyRoundIcon(size = 18.dp, color = if (includePin) Color.White else CN.ink)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pinOptionTitle,
                                                    color = CN.ink,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = pinOptionSub,
                                                    color = if (includePin) CN.accent else CN.secondary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(if (includePin) CN.accent else CN.surface)
                                                    .then(
                                                        if (!includePin) Modifier.border(2.dp, CN.tertiary, CircleShape)
                                                        else Modifier,
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (includePin) BdCheckIcon(size = 14.dp, color = Color.White, strokeWidth = 3.2f)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Footer actions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 12.dp), // px-5 pt-3
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(CN.well)
                                    .clickable { onClose() }
                                    .padding(vertical = 14.dp), // py-3.5
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = cancelText,
                                    color = CN.ink,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1.5f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (canConfirm) CN.ink else CN.well)
                                    .clickable(enabled = canConfirm) {
                                        if (mode == BackupDialogMode.Export) {
                                            onConfirmExport?.invoke(selectedIds, workers.isEmpty() || allSelected)
                                        } else {
                                            onConfirmImport?.invoke(
                                                selectedIds,
                                                allSelected,
                                                BackupImportOptions(
                                                    includePin = showPinOption && includePin,
                                                    includeAdvances = showAdvancesOption && includeAdvances,
                                                ),
                                            )
                                        }
                                    }
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val confirmLabel = if (mode == BackupDialogMode.Export) {
                                    if (workers.isNotEmpty() && !allSelected && selectedIds.isNotEmpty()) {
                                        "$exportBtn (${selectedIds.size})"
                                    } else exportBtn
                                } else {
                                    if (workers.isNotEmpty() && !allSelected && selectedIds.isNotEmpty()) {
                                        "$importBtn (${selectedIds.size})"
                                    } else importBtn
                                }
                                Text(
                                    text = confirmLabel,
                                    color = if (canConfirm) CN.inkInverse else CN.tertiary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                    }

                    // Body: Post-import Full Worker Data Summary
                    if (mode == BackupDialogMode.ImportSummary && importSummary != null) {
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp), // space-y-3
                        ) {
                            if (importSummary.importedWorkers.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(bottom = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    importSummary.importedWorkers.forEachIndexed { idx, w ->
                                        val active = idx == activeSummaryIdx
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (active) CN.ink else CN.canvas)
                                                .clickable { activeSummaryIdx = idx }
                                                .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            WorkerAvatarIcon(
                                                prefs = prefs,
                                                size = 26.dp,
                                                bgColor = if (active) CN.cardInkFg else CN.ink,
                                                iconColor = if (active) CN.cardInkBg else CN.inkInverse,
                                            )
                                            Text(
                                                text = w.name,
                                                color = if (active) CN.inkInverse else CN.ink,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }
                                    }
                                }
                            }

                            if (activeWorkerSummary != null) {
                                // Worker identity card
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .nookElevatedSurface(RoundedCornerShape(26.dp), CN.cardInkBg, elevation = 6.dp, borderColor = Color.White.copy(alpha = 0.18f))
                                        .padding(16.dp), // p-4
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp), // gap-3.5
                                ) {
                                    WorkerAvatarIcon(
                                        prefs = prefs,
                                        size = 50.dp,
                                        bgColor = CN.cardInkFg,
                                        iconColor = CN.cardInkBg,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeWorkerSummary.name,
                                            color = CN.cardInkFg,
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (activeWorkerSummary.gardenOwnerNames.isNotEmpty()) {
                                            Text(
                                                text = "$gardensLabel: ${activeWorkerSummary.gardenOwnerNames.joinToString(", ")}",
                                                color = CN.cardInkMuted,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }

                                if (importSummary.importedPin) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(CN.accentSoft)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        BdKeyRoundIcon(size = 16.dp, color = CN.accent)
                                        Text(
                                            text = pinImportedBadge,
                                            color = CN.accent,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = CN.fontRounded,
                                        )
                                    }
                                }

                                // Stat tiles
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp), // gap-2
                                ) {
                                    val showDays = activeWorkerSummary.attendanceDays > 0 && activeWorkerSummary.advanceCount == 0
                                    listOf(
                                        activeWorkerSummary.recordCount.toString() to statRecords,
                                        formatKg(activeWorkerSummary.totalKg) to statKg,
                                        (if (showDays) activeWorkerSummary.attendanceDays else activeWorkerSummary.advanceCount).toString() to
                                            (if (showDays) statDays else statAdvances),
                                    ).forEach { (num, lbl) ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(CN.canvas)
                                                .padding(12.dp), // p-3
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                text = num,
                                                color = CN.ink,
                                                fontSize = 22.sp,
                                                lineHeight = 22.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = lbl,
                                                color = CN.secondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }

                                // Recent records preview
                                if (activeWorkerSummary.recentRecords.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(CN.canvas)
                                            .padding(14.dp), // p-3.5
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            IcoLich(size = 16.dp, tint = CN.secondary)
                                            Text(
                                                text = recentRecordsLabel,
                                                color = CN.secondary,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }
                                        activeWorkerSummary.recentRecords.forEach { rec ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .themeSurface(RoundedCornerShape(16.dp), elevation = 4.dp)
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = formatShortDate(rec.date),
                                                        color = CN.ink,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                    )
                                                    Text(
                                                        text = rec.gardenName,
                                                        color = CN.secondary,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                Text(
                                                    text = "${formatKg(rec.totalKg)} kg",
                                                    color = CN.ink,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                )
                                            }
                                        }
                                    }
                                }

                                // Recent advances preview
                                if (activeWorkerSummary.recentAdvances.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(CN.canvas)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                IcoDollar(size = 16.dp, tint = CN.secondary)
                                                Text(
                                                    text = recentAdvancesLabel,
                                                    color = CN.secondary,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = CN.fontRounded,
                                                )
                                            }
                                            Text(
                                                text = "${formatMoney(activeWorkerSummary.advanceTotal)}đ",
                                                color = CN.ink,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                            )
                                        }
                                        activeWorkerSummary.recentAdvances.forEach { adv ->
                                            val subtitle = listOfNotNull(
                                                adv.gardenName.takeIf { it.isNotEmpty() },
                                                adv.note?.takeIf { it.isNotEmpty() },
                                            ).joinToString(" · ")
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .themeSurface(RoundedCornerShape(16.dp), elevation = 4.dp)
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = formatShortDate(adv.date),
                                                        color = CN.ink,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                    )
                                                    if (subtitle.isNotEmpty()) {
                                                        Text(
                                                            text = subtitle,
                                                            color = CN.secondary,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "${formatMoney(adv.amount)}đ",
                                                    color = CN.ink,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Footer actions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(CN.well)
                                    .clickable { onClose() }
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = closeText,
                                    color = CN.ink,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1.6f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(CN.ink)
                                    .clickable {
                                        onViewWorkerDetails?.invoke(
                                            activeWorkerSummary?.id ?: importSummary.primaryWorkerId,
                                            activeWorkerSummary?.gardenOwnerIds?.firstOrNull() ?: importSummary.primaryGardenOwnerId,
                                        )
                                    }
                                    .padding(vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = viewFullLabel,
                                    color = CN.inkInverse,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                BdChevronRightIcon(size = 16.dp, color = CN.inkInverse, strokeWidth = 2.8f)
                            }
                        }
                    }
                }
            }
        }
    }
}
