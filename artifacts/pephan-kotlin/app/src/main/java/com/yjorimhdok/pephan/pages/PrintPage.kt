package com.yjorimhdok.pephan.pages

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.cornernook.PastelAvatar
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.LocalGardenOwner
import com.yjorimhdok.pephan.lib.LocalRecord
import com.yjorimhdok.pephan.lib.PrintPreviewController
import com.yjorimhdok.pephan.lib.getDayName
import com.yjorimhdok.pephan.theme.CN
import java.text.SimpleDateFormat
import java.util.Locale
import com.yjorimhdok.pephan.components.ui.themeSurface

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/print.tsx
 */
@Composable
private fun PrintPageIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(
                Path().apply {
                    moveTo(6f, 9f)
                    lineTo(6f, 2f)
                    lineTo(18f, 2f)
                    lineTo(18f, 9f)
                },
                color = color,
                style = st,
            )
            drawPath(
                Path().apply {
                    moveTo(6f, 18f)
                    lineTo(4f, 18f)
                    cubicTo(2.9f, 18f, 2f, 17.1f, 2f, 16f)
                    lineTo(2f, 11f)
                    cubicTo(2f, 9.9f, 2.9f, 9f, 4f, 9f)
                    lineTo(20f, 9f)
                    cubicTo(21.1f, 9f, 22f, 9.9f, 22f, 11f)
                    lineTo(22f, 16f)
                    cubicTo(22f, 17.1f, 21.1f, 18f, 20f, 18f)
                    lineTo(18f, 18f)
                },
                color = color,
                style = st,
            )
            drawRoundRect(color, Offset(6f, 14f), Size(12f, 8f), CornerRadius(1f, 1f), style = st)
        }
    }
}

private fun escapeHtml(s: String): String = s
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")

private fun buildHarvestPrintHtml(
    workerName: String,
    sortedRecords: List<LocalRecord>,
    gardenOwners: List<LocalGardenOwner>,
    maxCols: Int,
    grandTotal: Double,
    t: (String) -> String,
): String {
    val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val outFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
    val colHeaders = (0 until maxCols).joinToString("") { "<th>Cột ${it + 1} (kg)</th>" }
    val rowsHtml = sortedRecords.joinToString("") { rec ->
        val dateObj = try { inFmt.parse(rec.date.take(10)) } catch (_: Throwable) { null }
        val dateStr = if (dateObj != null) outFmt.format(dateObj) else rec.date
        val dayStr = if (dateObj != null) getDayName(dateObj, t) else ""
        val garden = gardenOwners.find { it.id == rec.gardenOwnerId }?.name.orEmpty()
        val colCells = (0 until maxCols).joinToString("") { i ->
            val col = rec.columns.getOrNull(i)
            val cellVal = if (col != null) {
                val sum = col.sum()
                if (sum % 1.0 == 0.0) sum.toLong().toString() else sum.toString()
            } else {
                "-"
            }
            "<td>$cellVal</td>"
        }
        val totStr = if (rec.totalKg % 1.0 == 0.0) rec.totalKg.toLong().toString() else rec.totalKg.toString()
        "<tr><td>$dateStr</td><td style=\"text-transform:capitalize\">${escapeHtml(dayStr)}</td><td>${escapeHtml(garden)}</td>$colCells<td><strong>$totStr</strong></td></tr>"
    }
    val grandStr = if (grandTotal % 1.0 == 0.0) grandTotal.toLong().toString() else grandTotal.toString()
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8"/>
          <style>
            body { font-family: sans-serif; color: #000; background: #fff; padding: 16px; }
            .center { text-align: center; margin-bottom: 24px; }
            h1 { font-size: 22px; text-transform: uppercase; margin: 0 0 8px; }
            table { width: 100%; border-collapse: collapse; font-size: 13px; margin-bottom: 24px; }
            th, td { border: 1px solid #333; padding: 8px; text-align: center; }
            th.total { background: #f3f4f6; }
            td.grand-label { text-align: right; font-weight: bold; font-size: 16px; }
            td.grand-val { font-weight: bold; font-size: 16px; }
          </style>
        </head>
        <body>
          <div class="center">
            <h1>Báo Cáo Thu Hoạch</h1>
            <p>Tốp hái: <strong>${escapeHtml(workerName)}</strong></p>
          </div>
          <table>
            <thead>
              <tr>
                <th>Ngày</th>
                <th>${escapeHtml(t("day_col"))}</th>
                <th>${escapeHtml(t("garden_label"))}</th>
                $colHeaders
                <th class="total">Tổng (kg)</th>
              </tr>
            </thead>
            <tbody>
              $rowsHtml
              <tr>
                <td colspan="${3 + maxCols}" class="grand-label">Tổng Cộng:</td>
                <td class="grand-val">$grandStr kg</td>
              </tr>
            </tbody>
          </table>
        </body>
        </html>
    """.trimIndent()
}

@Composable
fun PrintPage() {
    val appState = useAppState()
    val localData = useLocalData()
    val t = useT()

    val workerId = appState.workerId
    if (workerId == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CN.canvas)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .themeSurface(RoundedCornerShape(30.dp), elevation = 6.dp)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(CN.well),
                    contentAlignment = Alignment.Center,
                ) {
                    PrintPageIcon(size = 28.dp, color = CN.secondary)
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Chưa chọn tốp hái",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                    color = CN.ink,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Vui lòng chọn tốp hái để in báo cáo.",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = CN.fontBody,
                    color = CN.secondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    val records = remember(localData.allRecords, workerId) {
        localData.allRecords.filter { it.workerId == workerId }
    }

    if (records.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CN.canvas)
                .padding(40.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Text(
                text = "Chưa có dữ liệu",
                fontWeight = FontWeight.SemiBold,
                fontFamily = CN.fontRounded,
                color = CN.secondary,
            )
        }
        return
    }

    val worker = localData.workers.find { it.id == workerId }
    val sortedRecords = remember(records) { records.sortedBy { it.date } }
    val maxCols = remember(records) { records.maxOfOrNull { it.columns.size } ?: 0 }
    val grandTotal = remember(records) { records.sumOf { it.totalKg } }
    val grandStr = if (grandTotal % 1.0 == 0.0) grandTotal.toLong().toString() else grandTotal.toString()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CN.canvas)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .themeSurface(RoundedCornerShape(28.dp), elevation = 6.dp)
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PastelAvatar(
                name = worker?.name ?: "?",
                seed = worker?.id?.toString() ?: worker?.name ?: "?",
                size = 52.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "BẢN XEM TRƯỚC BÁO CÁO",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    fontFamily = CN.fontRounded,
                    color = CN.secondary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = worker?.name.orEmpty(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                    color = CN.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${records.size} ngày · $grandStr kg",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CN.fontRounded,
                    color = CN.secondary,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(CN.ink)
                .clickable {
                    val html = buildHarvestPrintHtml(
                        workerName = worker?.name.orEmpty(),
                        sortedRecords = sortedRecords,
                        gardenOwners = localData.gardenOwners,
                        maxCols = maxCols,
                        grandTotal = grandTotal,
                        t = t,
                    )
                    PrintPreviewController.openPrintPreview(html, "Báo Cáo Thu Hoạch - ${worker?.name.orEmpty()}")
                }
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            PrintPageIcon(size = 20.dp, color = CN.inkInverse)
            Text(
                text = "In báo cáo / Lưu PDF",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CN.fontRounded,
                color = CN.inkInverse,
            )
        }

        Text(
            text = "Nhấn nút In để xem bảng chi tiết.",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = CN.fontBody,
            color = CN.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
