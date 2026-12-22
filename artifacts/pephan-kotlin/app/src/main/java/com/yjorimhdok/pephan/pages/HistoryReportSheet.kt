package com.yjorimhdok.pephan.pages

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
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
import com.yjorimhdok.pephan.hooks.useTheme
import com.yjorimhdok.pephan.lib.copyTextNative
import com.yjorimhdok.pephan.lib.formatBagCount
import com.yjorimhdok.pephan.theme.CN
import com.yjorimhdok.pephan.theme.CornerNookFonts
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

data class HistReportOvertimeDay(
    val dateLabel: String,
    val hours: Double,
    val amountVnd: Double,
    val workerNote: String? = null,
)

data class HistReportPriceTier(
    val unitPrice: Double,
    val priceLabel: String,
    val unit: String,
    val totalAmount: Double,
    val totalBags: Double,
    val totalIncomeVnd: Double,
    val dateLabels: List<String>,
)

data class HistReportDayItem(
    val dateLabel: String,
    val isWorked: Boolean,
    val primaryText: String,
    val priceTag: String? = null,
    val overtimeHours: Double = 0.0,
    val overtimeTag: String? = null,
    val metaNote: String? = null,
    val subNote: String? = null,
    val incomeVnd: Double = 0.0,
)

data class HistReportData(
    val monthLabel: String,
    val workerLabel: String,
    val ownerRoleLabel: String,
    val ownerLabel: String,
    val jobLabel: String,
    val workedDays: Int,
    val offDays: Int,
    val totalVal: Double,
    val valUnit: String,
    val totalBags: Double,
    val totalIncomeVnd: Double,
    val totalOvertimeHours: Double,
    val totalOvertimeIncomeVnd: Double,
    val overtimeDays: List<HistReportOvertimeDay>,
    val priceTiers: List<HistReportPriceTier>,
    val dayItems: List<HistReportDayItem>,
    val plainText: String,
)

private fun rptFmtNum(n: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }
    return nf.format(n)
}

private fun rptFmtVndK(vnd: Double): String {
    val k = vnd / 1000.0
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN")).apply {
        maximumFractionDigits = 1
        minimumFractionDigits = 0
    }
    return "${nf.format(k)}k đ"
}

// ── Custom Corner Nook Vector Icons for Monthly Report ──

@Composable
private fun RptFileIcon(size: Dp = 18.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val doc = Path().apply {
                moveTo(14f, 2f)
                lineTo(6f, 2f)
                cubicTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
                lineTo(4f, 20f)
                cubicTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
                lineTo(18f, 22f)
                cubicTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
                lineTo(20f, 8f)
                close()
            }
            drawPath(doc, tint, style = s)
            drawPath(
                Path().apply {
                    moveTo(14f, 2f)
                    lineTo(14f, 8f)
                    lineTo(20f, 8f)
                },
                tint,
                style = s,
            )
            drawLine(tint, Offset(8f, 13f), Offset(16f, 13f), strokeWidth = 2.1f, cap = StrokeCap.Round)
            drawLine(tint, Offset(8f, 17f), Offset(13.5f, 17f), strokeWidth = 2.1f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun RptCalendarIcon(size: Dp = 16.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(tint, Offset(3f, 4f), Size(18f, 17f), CornerRadius(3f, 3f), style = s)
            drawLine(tint, Offset(16f, 2f), Offset(16f, 6f), strokeWidth = 2.1f, cap = StrokeCap.Round)
            drawLine(tint, Offset(8f, 2f), Offset(8f, 6f), strokeWidth = 2.1f, cap = StrokeCap.Round)
            drawLine(tint, Offset(3f, 10f), Offset(21f, 10f), strokeWidth = 2.1f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun RptClockIcon(size: Dp = 16.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(tint, radius = 9.5f, center = Offset(12f, 12f), style = s)
            drawPath(
                Path().apply {
                    moveTo(12f, 7f)
                    lineTo(12f, 12f)
                    lineTo(15.5f, 14f)
                },
                tint,
                style = s,
            )
        }
    }
}

@Composable
private fun RptTagIcon(size: Dp = 16.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val tag = Path().apply {
                moveTo(20.6f, 13.4f)
                lineTo(13.4f, 20.6f)
                cubicTo(12.6f, 21.4f, 11.4f, 21.4f, 10.6f, 20.6f)
                lineTo(2.5f, 12.5f)
                lineTo(2.5f, 2.5f)
                lineTo(12.5f, 2.5f)
                lineTo(20.6f, 10.6f)
                cubicTo(21.4f, 11.4f, 21.4f, 12.6f, 20.6f, 13.4f)
                close()
            }
            drawPath(tag, tint, style = s)
            drawCircle(tint, radius = 1.5f, center = Offset(7.2f, 7.2f))
        }
    }
}

@Composable
private fun RptBoxIcon(size: Dp = 16.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val box = Path().apply {
                moveTo(12f, 2.5f)
                lineTo(20.5f, 7.2f)
                lineTo(20.5f, 16.8f)
                lineTo(12f, 21.5f)
                lineTo(3.5f, 16.8f)
                lineTo(3.5f, 7.2f)
                close()
            }
            drawPath(box, tint, style = s)
            drawLine(tint, Offset(3.5f, 7.2f), Offset(12f, 12f), strokeWidth = 2.0f, cap = StrokeCap.Round)
            drawLine(tint, Offset(20.5f, 7.2f), Offset(12f, 12f), strokeWidth = 2.0f, cap = StrokeCap.Round)
            drawLine(tint, Offset(12f, 12f), Offset(12f, 21.5f), strokeWidth = 2.0f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun RptWalletIcon(size: Dp = 16.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(tint, Offset(2.5f, 5.5f), Size(19f, 14f), CornerRadius(3.2f, 3.2f), style = s)
            drawRoundRect(tint, Offset(14.5f, 10f), Size(7f, 5f), CornerRadius(1.8f, 1.8f), style = s)
            drawCircle(tint, radius = 1.1f, center = Offset(17.5f, 12.5f))
        }
    }
}

@Composable
private fun RptUserIcon(size: Dp = 15.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(tint, radius = 4f, center = Offset(12f, 8f), style = s)
            drawPath(
                Path().apply {
                    moveTo(5f, 20f)
                    cubicTo(5f, 16f, 8.2f, 14f, 12f, 14f)
                    cubicTo(15.8f, 14f, 19f, 16f, 19f, 20f)
                },
                tint,
                style = s,
            )
        }
    }
}

@Composable
private fun RptLeafIcon(size: Dp = 15.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val leaf = Path().apply {
                moveTo(20f, 4f)
                cubicTo(10f, 4f, 4f, 9f, 4f, 18f)
                cubicTo(13f, 18f, 20f, 13f, 20f, 4f)
                close()
            }
            drawPath(leaf, tint, style = s)
            drawLine(tint, Offset(4f, 20f), Offset(13.5f, 10.5f), strokeWidth = 2.0f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun RptCheckCircleIcon(size: Dp = 16.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(tint, radius = 9.5f, center = Offset(12f, 12f), style = s)
            drawPath(
                Path().apply {
                    moveTo(8f, 12.2f)
                    lineTo(10.8f, 15f)
                    lineTo(16.2f, 9.2f)
                },
                tint,
                style = s,
            )
        }
    }
}

@Composable
private fun RptXCircleIcon(size: Dp = 16.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(tint, radius = 9.5f, center = Offset(12f, 12f), style = s)
            drawLine(tint, Offset(9f, 9f), Offset(15f, 15f), strokeWidth = 2.1f, cap = StrokeCap.Round)
            drawLine(tint, Offset(15f, 9f), Offset(9f, 15f), strokeWidth = 2.1f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun RptCopyIcon(size: Dp = 16.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(tint, Offset(9f, 9f), Size(12f, 12f), CornerRadius(2.4f, 2.4f), style = s)
            drawPath(
                Path().apply {
                    moveTo(5f, 15f)
                    lineTo(4f, 15f)
                    cubicTo(3.2f, 15f, 2.5f, 14.3f, 2.5f, 13.5f)
                    lineTo(2.5f, 4f)
                    cubicTo(2.5f, 3.2f, 3.2f, 2.5f, 4f, 2.5f)
                    lineTo(13.5f, 2.5f)
                    cubicTo(14.3f, 2.5f, 15f, 3.2f, 15f, 4f)
                    lineTo(15f, 5f)
                },
                tint,
                style = s,
            )
        }
    }
}

@Composable
private fun RptCloseIcon(size: Dp = 16.dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(tint, Offset(6f, 6f), Offset(18f, 18f), strokeWidth = 2.4f, cap = StrokeCap.Round)
            drawLine(tint, Offset(18f, 6f), Offset(6f, 18f), strokeWidth = 2.4f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun RptKpiCard(
    modifier: Modifier = Modifier,
    bg: Color,
    iconBg: Color,
    iconTint: Color,
    labelColor: Color,
    valueColor: Color,
    subColor: Color,
    label: String,
    value: String,
    subText: String? = null,
    icon: @Composable (Color) -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                icon(iconTint)
            }
            Text(
                text = label,
                color = labelColor,
                fontFamily = CornerNookFonts.Rounded,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = value,
            color = valueColor,
            fontFamily = CornerNookFonts.Rounded,
            fontWeight = FontWeight.Black,
            fontSize = 17.sp,
            lineHeight = 20.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subText.isNullOrEmpty()) {
            Text(
                text = subText,
                color = subColor,
                fontFamily = CornerNookFonts.Body,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryReportDialog(
    context: Context,
    reportData: HistReportData,
    copied: Boolean,
    onDismiss: () -> Unit,
    onCopiedChange: (Boolean) -> Unit,
    t: (String) -> String,
) {
    val scope = rememberCoroutineScope()
    val isDark = useTheme().theme == AppThemeMode.Dark
    var showRawText by remember { mutableStateOf(false) }

    val okBg = if (isDark) Color(0x2922C55E) else Color(0xFFE7F7EE)
    val okFg = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val otBg = if (isDark) Color(0x29F59E0B) else Color(0xFFFEF3C7)
    val otFg = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
    val priceBg = if (isDark) Color(0x293B82F6) else Color(0xFFDBEAFE)
    val priceFg = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
    val offBg = if (isDark) Color(0x29FF6A4A) else Color(0xFFFFE4DF)
    val offFg = if (isDark) Color(0xFFFF866B) else Color(0xFFC2410C)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x8015171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val maxSheetH = maxHeight * 0.9f
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxSheetH)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {}
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(CN.well),
                )
                Spacer(Modifier.height(14.dp))

                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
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
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CN.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            RptFileIcon(size = 20.dp, tint = CN.accent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Báo cáo ${reportData.monthLabel}",
                                fontFamily = CornerNookFonts.Rounded,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                color = CN.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = reportData.jobLabel,
                                fontFamily = CornerNookFonts.Body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = CN.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        RptCloseIcon(size = 15.dp, tint = CN.ink)
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Identity card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(CN.canvas)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(CN.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                RptUserIcon(size = 15.dp, tint = CN.ink)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Người làm", color = CN.secondary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = CornerNookFonts.Rounded)
                                Text(
                                    text = reportData.workerLabel,
                                    color = CN.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CornerNookFonts.Rounded,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(CN.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                RptLeafIcon(size = 15.dp, tint = okFg)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reportData.ownerRoleLabel, color = CN.secondary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = CornerNookFonts.Rounded)
                                Text(
                                    text = reportData.ownerLabel,
                                    color = CN.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CornerNookFonts.Rounded,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // 2x2 Summary KPI Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RptKpiCard(
                            modifier = Modifier.weight(1f),
                            bg = CN.canvas,
                            iconBg = okBg,
                            iconTint = okFg,
                            labelColor = CN.secondary,
                            valueColor = CN.ink,
                            subColor = CN.tertiary,
                            label = "Ngày làm",
                            value = "${reportData.workedDays} ngày",
                            subText = if (reportData.offDays > 0) "Nghỉ ${reportData.offDays} ngày" else "Đi làm đầy đủ",
                            icon = { c -> RptCalendarIcon(size = 15.dp, tint = c) },
                        )
                        RptKpiCard(
                            modifier = Modifier.weight(1f),
                            bg = CN.canvas,
                            iconBg = priceBg,
                            iconTint = priceFg,
                            labelColor = CN.secondary,
                            valueColor = CN.ink,
                            subColor = CN.tertiary,
                            label = "Sản lượng",
                            value = if (reportData.totalVal > 0.0) "${rptFmtNum(reportData.totalVal)} ${reportData.valUnit}" else "—",
                            subText = if (reportData.totalBags > 0.0) "${formatBagCount(reportData.totalBags)} ${t("bao_unit")}" else "Theo tháng",
                            icon = { c -> RptBoxIcon(size = 15.dp, tint = c) },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RptKpiCard(
                            modifier = Modifier.weight(1f),
                            bg = CN.canvas,
                            iconBg = otBg,
                            iconTint = otFg,
                            labelColor = CN.secondary,
                            valueColor = CN.ink,
                            subColor = if (reportData.overtimeDays.isNotEmpty()) otFg else CN.tertiary,
                            label = "Tăng ca",
                            value = if (reportData.totalOvertimeHours > 0.0) "${rptFmtNum(reportData.totalOvertimeHours)} giờ" else "0 giờ",
                            subText = if (reportData.overtimeDays.isNotEmpty()) "${reportData.overtimeDays.size} ngày có tăng ca" else "Không có tăng ca",
                            icon = { c -> RptClockIcon(size = 15.dp, tint = c) },
                        )
                        RptKpiCard(
                            modifier = Modifier.weight(1f),
                            bg = CN.cardInkBg,
                            iconBg = Color.White.copy(alpha = 0.16f),
                            iconTint = Color.White,
                            labelColor = CN.cardInkMuted,
                            valueColor = CN.cardInkFg,
                            subColor = CN.cardInkMuted,
                            label = "Thu nhập",
                            value = if (reportData.totalIncomeVnd > 0.0) rptFmtVndK(reportData.totalIncomeVnd) else "—",
                            subText = if (reportData.totalOvertimeIncomeVnd > 0.0) "Gồm ${rptFmtVndK(reportData.totalOvertimeIncomeVnd)} TC" else "Tổng tạm tính",
                            icon = { c -> RptWalletIcon(size = 15.dp, tint = c) },
                        )
                    }

                    // Price Tier Breakdown (Hái khoán theo từng mức giá)
                    if (reportData.priceTiers.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(CN.canvas)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(priceBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    RptTagIcon(size = 15.dp, tint = priceFg)
                                }
                                Text(
                                    text = "Phân tích theo đơn giá hái khoán",
                                    color = CN.ink,
                                    fontFamily = CornerNookFonts.Rounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                )
                            }

                            reportData.priceTiers.forEach { tier ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(CN.surface)
                                        .border(1.dp, CN.hairline, RoundedCornerShape(16.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (tier.unitPrice > 0.0) priceBg else CN.well)
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                        ) {
                                            Text(
                                                text = tier.priceLabel,
                                                color = if (tier.unitPrice > 0.0) priceFg else CN.secondary,
                                                fontFamily = CornerNookFonts.Rounded,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp,
                                            )
                                        }
                                        Text(
                                            text = if (tier.totalIncomeVnd > 0.0) rptFmtVndK(tier.totalIncomeVnd) else "—",
                                            color = CN.ink,
                                            fontFamily = CornerNookFonts.Rounded,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                        )
                                    }
                                    Text(
                                        text = "${rptFmtNum(tier.totalAmount)} ${tier.unit}" +
                                            (if (tier.totalBags > 0.0) " · ${formatBagCount(tier.totalBags)} ${t("bao_unit")}" else "") +
                                            " · ${tier.dateLabels.size} ngày",
                                        color = CN.secondary,
                                        fontFamily = CornerNookFonts.Body,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        tier.dateLabels.forEach { d ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(CN.well)
                                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    text = d,
                                                    color = CN.ink,
                                                    fontFamily = CornerNookFonts.Rounded,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Overtime Days Detail
                    if (reportData.overtimeDays.isNotEmpty()) {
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(otBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        RptClockIcon(size = 15.dp, tint = otFg)
                                    }
                                    Text(
                                        text = "Chi tiết ngày tăng ca",
                                        color = CN.ink,
                                        fontFamily = CornerNookFonts.Rounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp,
                                    )
                                }
                                Text(
                                    text = "${rptFmtNum(reportData.totalOvertimeHours)} giờ",
                                    color = otFg,
                                    fontFamily = CornerNookFonts.Rounded,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                )
                            }

                            reportData.overtimeDays.forEach { ot ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(CN.surface)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = ot.dateLabel,
                                            color = CN.ink,
                                            fontFamily = CornerNookFonts.Rounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(otBg)
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = "+${rptFmtNum(ot.hours)} giờ TC",
                                                color = otFg,
                                                fontFamily = CornerNookFonts.Rounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                            )
                                        }
                                        if (!ot.workerNote.isNullOrEmpty()) {
                                            Text(
                                                text = ot.workerNote,
                                                color = CN.secondary,
                                                fontFamily = CornerNookFonts.Body,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (ot.amountVnd > 0.0) {
                                        Text(
                                            text = rptFmtVndK(ot.amountVnd),
                                            color = otFg,
                                            fontFamily = CornerNookFonts.Rounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.5.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Detailed Daily List
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.canvas)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(CN.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                RptCalendarIcon(size = 15.dp, tint = CN.ink)
                            }
                            Text(
                                text = "Chi tiết từng ngày (${reportData.dayItems.size})",
                                color = CN.ink,
                                fontFamily = CornerNookFonts.Rounded,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                            )
                        }

                        if (reportData.dayItems.isEmpty()) {
                            Text(
                                text = "Chưa có dữ liệu trong tháng này",
                                color = CN.secondary,
                                fontFamily = CornerNookFonts.Body,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                            )
                        } else {
                            reportData.dayItems.forEach { day ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(CN.surface)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (day.isWorked) okBg else offBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (day.isWorked) {
                                            RptCheckCircleIcon(size = 14.dp, tint = okFg)
                                        } else {
                                            RptXCircleIcon(size = 14.dp, tint = offFg)
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = day.dateLabel,
                                                color = CN.ink,
                                                fontFamily = CornerNookFonts.Rounded,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp,
                                            )
                                            Text(
                                                text = day.primaryText,
                                                color = if (day.isWorked) CN.text else offFg,
                                                fontFamily = CornerNookFonts.Body,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.5.sp,
                                            )
                                        }
                                        if (!day.priceTag.isNullOrEmpty() || !day.overtimeTag.isNullOrEmpty() || !day.metaNote.isNullOrEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                if (!day.priceTag.isNullOrEmpty()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .background(priceBg)
                                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                                    ) {
                                                        Text(
                                                            text = day.priceTag,
                                                            color = priceFg,
                                                            fontFamily = CornerNookFonts.Rounded,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.5.sp,
                                                        )
                                                    }
                                                }
                                                if (!day.overtimeTag.isNullOrEmpty()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .background(otBg)
                                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                                    ) {
                                                        Text(
                                                            text = day.overtimeTag,
                                                            color = otFg,
                                                            fontFamily = CornerNookFonts.Rounded,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.5.sp,
                                                        )
                                                    }
                                                }
                                                if (!day.metaNote.isNullOrEmpty()) {
                                                    Text(
                                                        text = day.metaNote,
                                                        color = CN.secondary,
                                                        fontFamily = CornerNookFonts.Body,
                                                        fontSize = 11.sp,
                                                        modifier = Modifier.align(Alignment.CenterVertically),
                                                    )
                                                }
                                            }
                                        }
                                        if (!day.subNote.isNullOrEmpty()) {
                                            Text(
                                                text = day.subNote,
                                                color = CN.secondary,
                                                fontFamily = CornerNookFonts.Body,
                                                fontSize = 11.sp,
                                            )
                                        }
                                    }
                                    if (day.incomeVnd > 0.0) {
                                        Text(
                                            text = rptFmtVndK(day.incomeVnd),
                                            color = CN.ink,
                                            fontFamily = CornerNookFonts.Rounded,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Collapsible raw text preview
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(CN.well)
                            .clickable { showRawText = !showRawText }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                RptFileIcon(size = 14.dp, tint = CN.secondary)
                                Text(
                                    text = if (showRawText) "Ẩn bản văn bản sao chép" else "Xem bản văn bản sao chép",
                                    color = CN.secondary,
                                    fontFamily = CornerNookFonts.Rounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                        if (showRawText) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = reportData.plainText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                color = CN.ink,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Copy button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(if (copied) CN.accent else CN.ink)
                        .clickable {
                            if (copyTextNative(context, reportData.plainText, "Báo cáo PEPHAN")) {
                                onCopiedChange(true)
                                scope.launch {
                                    delay(2000)
                                    onCopiedChange(false)
                                }
                            }
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RptCopyIcon(size = 16.dp, tint = CN.inkInverse)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (copied) t("copy_success") else "Sao chép báo cáo",
                        fontFamily = CornerNookFonts.Rounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = CN.inkInverse,
                    )
                }
            }
        }
    }
}
