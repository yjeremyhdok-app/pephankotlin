package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import com.yjorimhdok.pephan.components.icons.IconLich
import com.yjorimhdok.pephan.components.icons.IconLichSu
import com.yjorimhdok.pephan.hooks.AppThemeMode
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.hooks.useTheme
import com.yjorimhdok.pephan.lib.BagTypePreset
import com.yjorimhdok.pephan.lib.DOC_ROWS_PER_COL
import com.yjorimhdok.pephan.lib.DocScanHistoryEntry
import com.yjorimhdok.pephan.lib.DocScanHistoryStore
import com.yjorimhdok.pephan.lib.computeCellBagsForPreset
import com.yjorimhdok.pephan.lib.computeColBagsFromCells
import com.yjorimhdok.pephan.lib.computeTotalBags
import com.yjorimhdok.pephan.lib.formatBagCount
import com.yjorimhdok.pephan.lib.loadSelectedBagTypePreset
import com.yjorimhdok.pephan.lib.roundKg
import com.yjorimhdok.pephan.lib.saveSelectedBagTypePreset
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ── CornerNook Duotone Icons (no CN.* calls inside Canvas!) ─────────────────

@Composable
internal fun CnDocChevronRightIcon(size: Dp, color: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun CnDocChevronDownIcon(size: Dp, color: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun CnDocChevronLeftIcon(size: Dp, color: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(15f, 6f)
                lineTo(9f, 12f)
                lineTo(15f, 18f)
            }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun CnDocCloseIcon(size: Dp, color: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
internal fun CnDocCheckIcon(size: Dp, color: Color, strokeWidth: Float = 2.6f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(19.5f, 6.5f)
                lineTo(9.2f, 17f)
                lineTo(4.5f, 12.2f)
            }
            drawPath(p, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun CnDocTrashIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.14f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val body = Path().apply {
                moveTo(6.2f, 7.2f)
                lineTo(17.8f, 7.2f)
                lineTo(17.1f, 18.6f)
                cubicTo(17f, 20.1f, 15.8f, 21.2f, 14.3f, 21.2f)
                lineTo(9.7f, 21.2f)
                cubicTo(8.2f, 21.2f, 7f, 20.1f, 6.9f, 18.6f)
                close()
            }
            drawPath(body, fill)
            drawPath(body, color, style = st)
            drawLine(color, Offset(4.2f, 7.2f), Offset(19.8f, 7.2f), 2.1f, StrokeCap.Round)
            val lid = Path().apply {
                moveTo(9.2f, 7.2f)
                lineTo(9.2f, 5.1f)
                cubicTo(9.2f, 4.1f, 10f, 3.3f, 11f, 3.3f)
                lineTo(13f, 3.3f)
                cubicTo(14f, 3.3f, 14.8f, 4.1f, 14.8f, 5.1f)
                lineTo(14.8f, 7.2f)
            }
            drawPath(lid, color, style = st)
            drawLine(color, Offset(10.3f, 11.4f), Offset(10.3f, 16.8f), 1.8f, StrokeCap.Round)
            drawLine(color, Offset(13.7f, 11.4f), Offset(13.7f, 16.8f), 1.8f, StrokeCap.Round)
        }
    }
}

@Composable
internal fun CnDocPlusIcon(size: Dp, color: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(12f, 5.2f), Offset(12f, 18.8f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(5.2f, 12f), Offset(18.8f, 12f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
internal fun CnDocSheetIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.16f)
    val softLine = color.copy(alpha = color.alpha * 0.65f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(fill, Offset(4.4f, 2.8f), Size(15.2f, 18.4f), CornerRadius(4.0f, 4.0f))
            drawRoundRect(color, Offset(4.4f, 2.8f), Size(15.2f, 18.4f), CornerRadius(4.0f, 4.0f), style = st)
            drawLine(color, Offset(8.4f, 8.6f), Offset(15.6f, 8.6f), 2.0f, StrokeCap.Round)
            drawLine(softLine, Offset(8.4f, 12.6f), Offset(15.6f, 12.6f), 2.0f, StrokeCap.Round)
            drawLine(softLine, Offset(8.4f, 16.4f), Offset(12.2f, 16.4f), 2.0f, StrokeCap.Round)
        }
    }
}

@Composable
internal fun CnDocWarningIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.18f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val tri = Path().apply {
                moveTo(10.3f, 4.4f)
                lineTo(3.2f, 17.6f)
                cubicTo(2.5f, 18.9f, 3.5f, 20.5f, 5f, 20.5f)
                lineTo(19f, 20.5f)
                cubicTo(20.5f, 20.5f, 21.5f, 18.9f, 20.8f, 17.6f)
                lineTo(13.7f, 4.4f)
                cubicTo(12.9f, 3f, 11.1f, 3f, 10.3f, 4.4f)
                close()
            }
            drawPath(tri, fill)
            drawPath(tri, color, style = st)
            drawLine(color, Offset(12f, 9.2f), Offset(12f, 13.7f), 2.2f, StrokeCap.Round)
            drawCircle(color, 1.2f, Offset(12f, 16.9f))
        }
    }
}

@Composable
internal fun CnDocImportIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.18f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val trayFill = Path().apply {
                moveTo(4f, 14.2f)
                lineTo(20f, 14.2f)
                lineTo(20f, 17.6f)
                cubicTo(20f, 19.3f, 18.7f, 20.6f, 17f, 20.6f)
                lineTo(7f, 20.6f)
                cubicTo(5.3f, 20.6f, 4f, 19.3f, 4f, 17.6f)
                close()
            }
            drawPath(trayFill, fill)
            val trayStroke = Path().apply {
                moveTo(4f, 14.2f)
                lineTo(4f, 17.6f)
                cubicTo(4f, 19.3f, 5.3f, 20.6f, 7f, 20.6f)
                lineTo(17f, 20.6f)
                cubicTo(18.7f, 20.6f, 20f, 19.3f, 20f, 17.6f)
                lineTo(20f, 14.2f)
            }
            drawPath(trayStroke, color, style = st)
            drawLine(color, Offset(12f, 3.6f), Offset(12f, 14.6f), 2.25f, StrokeCap.Round)
            val head = Path().apply {
                moveTo(7.4f, 10.2f)
                lineTo(12f, 14.8f)
                lineTo(16.6f, 10.2f)
            }
            drawPath(head, color, style = st)
        }
    }
}

@Composable
internal fun CnDocSaveLaterIcon(size: Dp, color: Color, accentColor: Color = color) {
    val fill = color.copy(alpha = color.alpha * 0.14f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val bookmark = Path().apply {
                moveTo(6.2f, 3.6f)
                lineTo(13.8f, 3.6f)
                cubicTo(15.2f, 3.6f, 16.4f, 4.8f, 16.4f, 6.2f)
                lineTo(16.4f, 10.2f)
                moveTo(16.4f, 19.6f)
                lineTo(10.8f, 16.2f)
                lineTo(5.2f, 19.8f)
                lineTo(5.2f, 6.2f)
                cubicTo(5.2f, 4.8f, 6.4f, 3.6f, 7.8f, 3.6f)
            }
            val bookmarkFill = Path().apply {
                moveTo(5.2f, 6.2f)
                cubicTo(5.2f, 4.8f, 6.4f, 3.6f, 7.8f, 3.6f)
                lineTo(13.8f, 3.6f)
                cubicTo(15.2f, 3.6f, 16.4f, 4.8f, 16.4f, 6.2f)
                lineTo(16.4f, 19.6f)
                lineTo(10.8f, 16.2f)
                lineTo(5.2f, 19.8f)
                close()
            }
            drawPath(bookmarkFill, fill)
            drawPath(bookmark, color, style = st)
            drawCircle(accentColor.copy(alpha = accentColor.alpha * 0.22f), 4.6f, Offset(17.2f, 16.4f))
            drawCircle(accentColor, 4.6f, Offset(17.2f, 16.4f), style = Stroke(1.9f))
            val hand = Path().apply {
                moveTo(17.2f, 14.3f)
                lineTo(17.2f, 16.6f)
                lineTo(18.8f, 17.5f)
            }
            drawPath(hand, accentColor, style = Stroke(1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun CnDocExpandIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p1 = Path().apply {
                moveTo(14.5f, 4.5f)
                lineTo(19.5f, 4.5f)
                lineTo(19.5f, 9.5f)
            }
            val p2 = Path().apply {
                moveTo(9.5f, 19.5f)
                lineTo(4.5f, 19.5f)
                lineTo(4.5f, 14.5f)
            }
            drawPath(p1, color, style = st)
            drawPath(p2, color, style = st)
            drawLine(color, Offset(19.2f, 4.8f), Offset(13.8f, 10.2f), 2.1f, StrokeCap.Round)
            drawLine(color, Offset(4.8f, 19.2f), Offset(10.2f, 13.8f), 2.1f, StrokeCap.Round)
        }
    }
}

@Composable
internal fun CnDocClockBadgeIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.16f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawCircle(fill, 9.2f, Offset(12f, 12f))
            drawCircle(color, 9.2f, Offset(12f, 12f), style = Stroke(2.1f))
            val hand = Path().apply {
                moveTo(12f, 7.6f)
                lineTo(12f, 12.2f)
                lineTo(15.2f, 14.2f)
            }
            drawPath(hand, color, style = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun CnDocSparkleIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.20f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val star = Path().apply {
                moveTo(12f, 3.2f)
                cubicTo(12.6f, 8.2f, 15.8f, 11.4f, 20.8f, 12f)
                cubicTo(15.8f, 12.6f, 12.6f, 15.8f, 12f, 20.8f)
                cubicTo(11.4f, 15.8f, 8.2f, 12.6f, 3.2f, 12f)
                cubicTo(8.2f, 11.4f, 11.4f, 8.2f, 12f, 3.2f)
                close()
            }
            drawPath(star, fill)
            drawPath(star, color, style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun CnDocImageIcon(size: Dp, color: Color) {
    val fill = color.copy(alpha = color.alpha * 0.14f)
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(fill, Offset(3.2f, 3.6f), Size(17.6f, 16.8f), CornerRadius(4.2f, 4.2f))
            drawRoundRect(color, Offset(3.2f, 3.6f), Size(17.6f, 16.8f), CornerRadius(4.2f, 4.2f), style = st)
            drawCircle(color, 1.9f, Offset(8.6f, 8.8f))
            val hill = Path().apply {
                moveTo(4.2f, 17.6f)
                lineTo(9.4f, 12.4f)
                lineTo(13.2f, 16.0f)
                lineTo(16.0f, 13.0f)
                lineTo(20.0f, 17.4f)
            }
            drawPath(hill, color, style = st)
        }
    }
}

// ── Full-screen zoomable scanned image preview ──────────────────────────────

@Composable
fun FullScreenScanImageDialog(
    bitmap: Bitmap?,
    title: String,
    onClose: () -> Unit,
) {
    if (bitmap == null) return
    var scale by remember(bitmap) { mutableFloatStateOf(1f) }
    var offsetX by remember(bitmap) { mutableFloatStateOf(0f) }
    var offsetY by remember(bitmap) { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF00F1114)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(bitmap) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            if (nextScale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY,
                        ),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    CnDocImageIcon(size = 16.dp, color = Color.White)
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    CnDocCloseIcon(size = 18.dp, color = Color.White, strokeWidth = 2.6f)
                }
            }
        }
    }
}

// ── Formatting helpers ───────────────────────────────────────────────────────

private fun formatScanDateDisplay(isoDate: String): String =
    try {
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val d = inFmt.parse(isoDate.take(10))
        if (d != null) outFmt.format(d) else isoDate
    } catch (_: Throwable) {
        isoDate
    }

private fun formatScanTimeDisplay(epochMs: Long): String =
    if (epochMs <= 0L) "--:--"
    else try {
        SimpleDateFormat("HH:mm", Locale.US).format(Date(epochMs))
    } catch (_: Throwable) {
        "--:--"
    }

private fun formatKgClean(value: Double): String {
    val r = roundKg(value)
    return if (r == r.toLong().toDouble()) r.toLong().toString()
    else r.toString().trimEnd('0').trimEnd('.')
}

// ── Scan History Trigger Button (placed near ApiSetupGearButton) ────────────

@Composable
fun DocScanHistoryButton(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = useT()
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(CN.well)
            .border(1.dp, CN.hairline, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconLichSu(size = 16.dp, tint = CN.ink)
        Text(
            text = t("scan_hist_btn"),
            color = CN.ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = CN.fontRounded,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        if (count > 0) {
            Box(
                modifier = Modifier
                    .height(18.dp)
                    .widthIn(min = 18.dp)
                    .clip(CircleShape)
                    .background(CN.accent)
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (count > 99) "99+" else count.toString(),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                    maxLines = 1,
                )
            }
        }
    }
}

// ── Reusable Thumbnail Loader ────────────────────────────────────────────────

@Composable
private fun ScanHistoryThumbnail(
    imagePath: String,
    modifier: Modifier = Modifier,
    maxDim: Int = 240,
) {
    var bmp by remember(imagePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(imagePath) {
        bmp = withContext(Dispatchers.IO) {
            DocScanHistoryStore.loadBitmap(imagePath, maxDim = maxDim)
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CN.well),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bmp
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            CnDocSheetIcon(size = 20.dp, color = CN.tertiary)
        }
    }
}

// ── Confirm Delete Mini Dialog ───────────────────────────────────────────────

@Composable
private fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val isDark = useTheme().theme == AppThemeMode.Dark
    val dangerBg = if (isDark) Color(0x2EFF5A47) else Color(0xFFFFE4DF)
    val dangerFg = if (isDark) Color(0xFFFF7A6A) else Color(0xFFD13F20)

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x7015171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCancel,
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(CN.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(dangerBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        CnDocTrashIcon(size = 18.dp, color = dangerFg)
                    }
                    Text(
                        text = title,
                        color = CN.ink,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(
                    text = message,
                    color = CN.secondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onCancel),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = cancelLabel,
                            color = CN.ink,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(dangerFg)
                            .clickable(onClick = onConfirm),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = confirmLabel,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                }
            }
        }
    }
}

// ── Main Scan History Sheet / Dialog (Dates -> Scans -> Detail) ──────────────

@Composable
fun DocScanHistoryDialog(
    open: Boolean,
    entries: List<DocScanHistoryEntry>,
    onClose: () -> Unit,
    onDeleteEntry: (String) -> Unit,
    onDeleteDate: (String) -> Unit,
    onImportEntry: ((DocScanHistoryEntry) -> Unit)? = null,
    onUpdateEntry: ((DocScanHistoryEntry) -> Unit)? = null,
    prefs: SharedPreferences? = null,
    selectedBagType: BagTypePreset? = null,
    onSelectBagType: ((BagTypePreset?) -> Unit)? = null,
) {
    if (!open) return

    val t = useT()
    val isDark = useTheme().theme == AppThemeMode.Dark
    val dangerBg = if (isDark) Color(0x29FF5A47) else Color(0xFFFFE6E2)
    val dangerFg = if (isDark) Color(0xFFFF7A6A) else Color(0xFFD13F20)
    val okBg = if (isDark) Color(0x2922C55E) else Color(0xFFE7F7EE)
    val okFg = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)

    var selectedDate by remember(open) { mutableStateOf<String?>(null) }
    var selectedEntryId by remember(open) { mutableStateOf<String?>(null) }
    var pendingDeleteDate by remember(open) { mutableStateOf<String?>(null) }
    var pendingDeleteEntry by remember(open) { mutableStateOf<DocScanHistoryEntry?>(null) }
    var localBagType by remember(open, prefs) {
        mutableStateOf<BagTypePreset?>(prefs?.let { loadSelectedBagTypePreset(it) })
    }
    var showBagTypeDialog by remember(open) { mutableStateOf(false) }
    val activeBagType = if (onSelectBagType != null) selectedBagType else localBagType

    val groupedByDate = remember(entries) {
        entries.groupBy { it.date }
            .entries
            .sortedByDescending { it.key }
    }

    val selectedEntry = remember(entries, selectedEntryId) {
        selectedEntryId?.let { id -> entries.find { it.id == id } }
    }

    // Editable columns buffer for the currently opened entry
    var editedColumns by remember(selectedEntryId) {
        mutableStateOf(
            selectedEntry?.columns
                ?.takeIf { it.isNotEmpty() }
                ?: listOf(List(DOC_ROWS_PER_COL) { "" }),
        )
    }
    LaunchedEffect(selectedEntry?.id, selectedEntry?.columns) {
        val e = selectedEntry ?: return@LaunchedEffect
        val incoming = e.columns.takeIf { it.isNotEmpty() } ?: listOf(List(DOC_ROWS_PER_COL) { "" })
        if (editedColumns.isEmpty()) {
            editedColumns = incoming
        }
    }
    val editedTotalKg = remember(editedColumns) {
        roundKg(
            editedColumns.sumOf { col ->
                col.sumOf { cell ->
                    val n = cell.replace(",", ".").toDoubleOrNull()
                    if (n != null && n.isFinite() && n > 0.0) n else 0.0
                }
            },
        )
    }
    val effectiveSelectedEntry = remember(selectedEntry, editedColumns, editedTotalKg) {
        selectedEntry?.copy(columns = editedColumns, totalKg = editedTotalKg)
    }

    // Debounced auto-save whenever user edits any cell in the detail view
    LaunchedEffect(selectedEntryId, editedColumns, editedTotalKg) {
        val base = selectedEntry ?: return@LaunchedEffect
        if (onUpdateEntry == null) return@LaunchedEffect
        if (base.columns == editedColumns && base.totalKg == editedTotalKg) return@LaunchedEffect
        delay(300)
        onUpdateEntry(base.copy(columns = editedColumns, totalKg = editedTotalKg))
    }

    val dateEntries = remember(entries, selectedDate) {
        val d = selectedDate ?: return@remember emptyList()
        entries.filter { it.date == d }.sortedByDescending { it.createdAtMs }
    }

    // If the currently viewed entry or date was deleted, step back cleanly.
    LaunchedEffect(entries, selectedDate, selectedEntryId) {
        if (selectedEntryId != null && entries.none { it.id == selectedEntryId }) {
            selectedEntryId = null
        }
        if (selectedDate != null && entries.none { it.date == selectedDate }) {
            selectedDate = null
        }
    }

    val flushPendingEdit: () -> Unit = {
        val base = selectedEntry
        val latest = effectiveSelectedEntry
        if (base != null && latest != null && onUpdateEntry != null) {
            if (base.columns != latest.columns || base.totalKg != latest.totalKg) {
                onUpdateEntry(latest)
            }
        }
    }

    Dialog(
        onDismissRequest = {
            flushPendingEdit()
            onClose()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x7015171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        flushPendingEdit()
                        onClose()
                    },
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val maxSheetH = maxHeight * 0.90f

            Column(
                modifier = Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxSheetH)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .navigationBarsPadding()
                    .imePadding()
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
                            .clip(CircleShape)
                            .background(CN.well),
                    )
                }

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
                        if (selectedEntry != null || selectedDate != null) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .clickable {
                                        if (selectedEntry != null) {
                                            flushPendingEdit()
                                            selectedEntryId = null
                                        } else {
                                            selectedDate = null
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                CnDocChevronLeftIcon(size = 18.dp, color = CN.ink)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CN.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                IconLichSu(size = 19.dp, tint = CN.accent)
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    selectedEntry != null -> t("scan_hist_detail_title")
                                    selectedDate != null -> formatScanDateDisplay(selectedDate!!)
                                    else -> t("scan_hist_title")
                                },
                                color = CN.ink,
                                fontSize = 17.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when {
                                    selectedEntry != null -> "${formatScanDateDisplay(selectedEntry.date)} · ${formatScanTimeDisplay(selectedEntry.createdAtMs)}"
                                    selectedDate != null -> "${dateEntries.size} ${t("scan_hist_scans_unit")}"
                                    else -> "${groupedByDate.size} ${t("scan_hist_dates_unit")}"
                                },
                                color = CN.secondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (selectedEntry != null) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(dangerBg)
                                    .clickable { pendingDeleteEntry = selectedEntry },
                                contentAlignment = Alignment.Center,
                            ) {
                                CnDocTrashIcon(size = 16.dp, color = dangerFg)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable {
                                    flushPendingEdit()
                                    onClose()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            CnDocCloseIcon(size = 16.dp, color = CN.ink)
                        }
                    }
                }

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when {
                        // ── Level 3: Detail View (Full Image + AI Result) ──
                        selectedEntry != null -> {
                            ScanEntryDetailView(
                                entry = effectiveSelectedEntry ?: selectedEntry,
                                columns = editedColumns,
                                totalKg = editedTotalKg,
                                onColumnsChange = { nextCols -> editedColumns = nextCols },
                                selectedBagType = activeBagType,
                                onOpenBagTypePicker = { showBagTypeDialog = true },
                                prefs = prefs,
                                okBg = okBg,
                                okFg = okFg,
                            )
                        }

                        // ── Level 2: Scans on Selected Date ──
                        selectedDate != null -> {
                            if (dateEntries.isEmpty()) {
                                ScanHistoryEmptyBox(text = t("no_data"))
                            } else {
                                dateEntries.forEach { entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(CN.canvas)
                                            .clickable { selectedEntryId = entry.id }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        ScanHistoryThumbnail(
                                            imagePath = entry.imagePath,
                                            modifier = Modifier.size(56.dp),
                                            maxDim = 200,
                                        )

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = formatScanTimeDisplay(entry.createdAtMs),
                                                    color = CN.accent,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                )
                                                Text(
                                                    text = "·",
                                                    color = CN.tertiary,
                                                    fontSize = 11.sp,
                                                )
                                                Text(
                                                    text = "${formatKgClean(entry.totalKg)} kg",
                                                    color = CN.ink,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Black,
                                                    fontFamily = CN.fontRounded,
                                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (entry.imported) okBg else CN.accentSoft)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                                ) {
                                                    Text(
                                                        text = if (entry.imported) t("scan_hist_status_imported") else t("scan_hist_status_pending"),
                                                        color = if (entry.imported) okFg else CN.accent,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = entry.workerName.ifBlank { t("scan_hist_unknown_worker") },
                                                color = if (entry.workerName.isNotBlank()) CN.ink else CN.secondary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (entry.ownerName.isNotBlank()) {
                                                Text(
                                                    text = entry.ownerName,
                                                    color = CN.secondary,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(dangerBg)
                                                .clickable { pendingDeleteEntry = entry },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CnDocTrashIcon(size = 15.dp, color = dangerFg)
                                        }

                                        CnDocChevronRightIcon(size = 15.dp, color = CN.tertiary)
                                    }
                                }
                            }
                        }

                        // ── Level 1: List of Scanned Dates ──
                        else -> {
                            if (groupedByDate.isEmpty()) {
                                ScanHistoryEmptyBox(text = t("scan_hist_empty"))
                            } else {
                                groupedByDate.forEach { (date, list) ->
                                    val sumKg = roundKg(list.sumOf { it.totalKg })
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(CN.canvas)
                                            .clickable { selectedDate = date }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(CN.accentSoft),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            IconLich(size = 20.dp, tint = CN.accent)
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = formatScanDateDisplay(date),
                                                color = CN.ink,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                            )
                                            Text(
                                                text = "${list.size} ${t("scan_hist_scans_unit")} · ${formatKgClean(sumKg)} kg",
                                                color = CN.secondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(dangerBg)
                                                .clickable { pendingDeleteDate = date },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CnDocTrashIcon(size = 15.dp, color = dangerFg)
                                        }

                                        CnDocChevronRightIcon(size = 16.dp, color = CN.tertiary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Pinned bottom Import button when viewing a scanned entry
                if (selectedEntry != null && onImportEntry != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(if (selectedEntry.imported) CN.ink else CN.accent)
                            .clickable {
                                val latest = effectiveSelectedEntry ?: selectedEntry
                                onUpdateEntry?.invoke(latest)
                                onImportEntry(latest)
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CnDocImportIcon(
                            size = 18.dp,
                            color = if (selectedEntry.imported) CN.inkInverse else Color.White,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedEntry.imported) t("scan_hist_reimport_btn") else t("scan_hist_import_btn"),
                            color = if (selectedEntry.imported) CN.inkInverse else Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                }
            }
        }
    }

    pendingDeleteDate?.let { date ->
        ConfirmDeleteDialog(
            title = t("scan_hist_del_date_title"),
            message = "${t("scan_hist_del_date_msg")} ${formatScanDateDisplay(date)}?",
            confirmLabel = t("delete_btn"),
            cancelLabel = t("cancel_btn"),
            onConfirm = {
                onDeleteDate(date)
                pendingDeleteDate = null
            },
            onCancel = { pendingDeleteDate = null },
        )
    }

    pendingDeleteEntry?.let { entry ->
        ConfirmDeleteDialog(
            title = t("scan_hist_del_entry_title"),
            message = "${t("scan_hist_del_entry_msg")} (${formatScanTimeDisplay(entry.createdAtMs)} · ${formatKgClean(entry.totalKg)} kg)?",
            confirmLabel = t("delete_btn"),
            cancelLabel = t("cancel_btn"),
            onConfirm = {
                onDeleteEntry(entry.id)
                pendingDeleteEntry = null
            },
            onCancel = { pendingDeleteEntry = null },
        )
    }

    if (showBagTypeDialog) {
        BagTypePickerDialog(
            selectedPreset = activeBagType,
            onSelect = { preset ->
                if (onSelectBagType != null) {
                    onSelectBagType(preset)
                } else {
                    localBagType = preset
                    if (prefs != null) saveSelectedBagTypePreset(prefs, preset)
                }
            },
            onDismiss = { showBagTypeDialog = false },
            t = t,
        )
    }
}

@Composable
private fun ScanHistoryEmptyBox(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CN.canvas)
            .padding(vertical = 36.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(CN.well),
            contentAlignment = Alignment.Center,
        ) {
            IconLichSu(size = 24.dp, tint = CN.tertiary)
        }
        Text(
            text = text,
            color = CN.secondary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = CN.fontRounded,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ScanEntryDetailView(
    entry: DocScanHistoryEntry,
    columns: List<List<String>>,
    totalKg: Double,
    onColumnsChange: (List<List<String>>) -> Unit,
    selectedBagType: BagTypePreset? = null,
    onOpenBagTypePicker: (() -> Unit)? = null,
    prefs: SharedPreferences? = null,
    okBg: Color = Color(0xFFE7F7EE),
    okFg: Color = Color(0xFF15803D),
) {
    val t = useT()
    var fullBmp by remember(entry.imagePath) { mutableStateOf<Bitmap?>(null) }
    var showFullImage by remember(entry.imagePath) { mutableStateOf(false) }

    val parsedNumericCols = remember(columns) {
        columns.map { col ->
            col.map { cell ->
                val n = cell.replace(",", ".").toDoubleOrNull()
                if (n != null && n.isFinite() && n > 0.0) n else 0.0
            }
        }
    }
    val cellBagWeights = remember(parsedNumericCols, selectedBagType) {
        computeCellBagsForPreset(parsedNumericCols, selectedBagType)
    }
    val colBagTotals = remember(parsedNumericCols, cellBagWeights) {
        computeColBagsFromCells(parsedNumericCols, cellBagWeights)
    }
    val totalBagsCount = remember(colBagTotals) {
        computeTotalBags(colBagTotals)
    }

    LaunchedEffect(entry.imagePath) {
        fullBmp = withContext(Dispatchers.IO) {
            DocScanHistoryStore.loadBitmap(entry.imagePath, maxDim = 1280)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Metadata Card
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
                    modifier = Modifier.weight(1f),
                ) {
                    CnDocSparkleIcon(size = 15.dp, color = CN.accent)
                    Text(
                        text = t("scan_hist_ai_result"),
                        color = CN.ink,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (entry.imported) okBg else CN.well)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (entry.imported) {
                                CnDocCheckIcon(size = 11.dp, color = okFg, strokeWidth = 2.8f)
                            } else {
                                CnDocClockBadgeIcon(size = 11.dp, color = CN.secondary)
                            }
                            Text(
                                text = if (entry.imported) t("scan_hist_status_imported") else t("scan_hist_status_pending"),
                                color = if (entry.imported) okFg else CN.secondary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(CN.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "${formatKgClean(totalKg)} kg",
                            color = CN.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        )
                    }
                    if (totalBagsCount > 0.0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(CN.well)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${formatBagCount(totalBagsCount)} ${t("bao_unit")}",
                                color = CN.ink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScanMetaChip(
                    label = t("worker_label"),
                    value = entry.workerName.ifBlank { t("scan_hist_unknown_worker") },
                    leadingIcon = {
                        if (prefs != null && entry.workerId != null) {
                            WorkerAvatarIcon(prefs = prefs, size = 26.dp, workerId = entry.workerId)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(CN.ink),
                                contentAlignment = Alignment.Center,
                            ) {
                                WorkerSilhouetteSvg(size = 14.dp, color = CN.inkInverse)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                ScanMetaChip(
                    label = t("garden_label"),
                    value = entry.ownerName.ifBlank { "—" },
                    leadingIcon = {
                        if (prefs != null && entry.ownerId != null) {
                            OwnerAvatarIcon(prefs = prefs, size = 26.dp, ownerId = entry.ownerId)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                OwnerSilhouetteSvg(size = 14.dp, color = CN.ink, accentColor = CN.accent)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            ScanMetaChip(
                label = t("sync_qr_doc_date_label"),
                value = formatScanDateDisplay(entry.date),
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(CN.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        IconLich(size = 14.dp, tint = CN.accent)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (showFullImage) {
            FullScreenScanImageDialog(
                bitmap = fullBmp,
                title = t("scan_preview_image_title"),
                onClose = { showFullImage = false },
            )
        }

        // Scanned Image Preview (tap to zoom full screen) — right above scanned columns for easy comparison before importing
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp, max = 300.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF15171C))
                .then(
                    if (fullBmp != null) Modifier.clickable { showFullImage = true } else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val loaded = fullBmp
            if (loaded != null) {
                Image(
                    bitmap = loaded.asImageBitmap(),
                    contentDescription = t("scan_preview_image_title"),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(
                            (loaded.width.toFloat() / loaded.height.toFloat().coerceAtLeast(1f))
                                .coerceIn(0.65f, 1.85f),
                        ),
                )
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
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    CnDocImageIcon(size = 30.dp, color = Color.White.copy(alpha = 0.65f))
                    Text(
                        text = t("scan_hist_no_image"),
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Editable Columns Grid Breakdown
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
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onOpenBagTypePicker != null) {
                        Row(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selectedBagType != null) CN.accentSoft else CN.surface)
                                .clickable { onOpenBagTypePicker() }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = selectedBagType?.let { t(it.titleKey) } ?: t("bag_type_btn"),
                                color = if (selectedBagType != null) CN.accent else CN.ink,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(CN.surface)
                            .clickable {
                                onColumnsChange(columns + listOf(List(DOC_ROWS_PER_COL) { "" }))
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CnDocPlusIcon(size = 12.dp, color = CN.ink)
                        Text(
                            text = t("sync_qr_doc_add_col"),
                            color = CN.ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                columns.forEachIndexed { ci, col ->
                    val colSum = roundKg(
                        col.sumOf { cell ->
                            val n = cell.replace(",", ".").toDoubleOrNull()
                            if (n != null && n.isFinite() && n > 0.0) n else 0.0
                        },
                    )
                    Column(
                        modifier = Modifier
                            .width(84.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(CN.well)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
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
                            if (columns.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            onColumnsChange(columns.filterIndexed { i, _ -> i != ci })
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CnDocTrashIcon(size = 12.dp, color = CN.secondary)
                                }
                            }
                        }
                        for (ri in 0 until DOC_ROWS_PER_COL) {
                            val cellVal = col.getOrNull(ri).orEmpty()
                            val numVal = parsedNumericCols.getOrNull(ci)?.getOrNull(ri) ?: 0.0
                            val wVal = cellBagWeights.getOrNull(ci)?.getOrNull(ri) ?: 1.0
                            val isHalfCell = numVal > 0.0 && wVal != 1.0
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(CN.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicTextField(
                                    value = cellVal,
                                    onValueChange = { raw ->
                                        val sanitized = raw.replace(Regex("[^0-9.,]"), "")
                                        onColumnsChange(
                                            columns.mapIndexed { idx, c ->
                                                if (idx == ci) {
                                                    val padded = if (c.size >= DOC_ROWS_PER_COL) c else c + List(DOC_ROWS_PER_COL - c.size) { "" }
                                                    padded.mapIndexed { rIdx, v -> if (rIdx == ri) sanitized else v }
                                                } else c
                                            },
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = TextStyle(
                                        color = CN.ink,
                                        fontSize = 14.sp,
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
                                                Text("—", color = CN.tertiary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            }
                                            inner()
                                        }
                                    },
                                )
                                if (isHalfCell) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 2.dp, end = 3.dp)
                                            .clip(CircleShape)
                                            .background(CN.accentSoft)
                                            .padding(horizontal = 4.dp, vertical = 1.dp),
                                    ) {
                                        Text(
                                            text = formatBagCount(wVal),
                                            color = CN.accent,
                                            fontSize = 8.sp,
                                            lineHeight = 8.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = CN.fontRounded,
                                        )
                                    }
                                }
                            }
                        }
                        val colBagCnt = colBagTotals.getOrNull(ci) ?: 0.0
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 1.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "${formatKgClean(colSum)} kg",
                                color = CN.ink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = CN.fontRounded,
                                textAlign = TextAlign.Center,
                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            )
                            if (colBagCnt > 0.0) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(CN.accentSoft)
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = "${formatBagCount(colBagCnt)} ${t("bao_unit")}",
                                        color = CN.accent,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Raw AI Text
        if (entry.rawText.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CN.canvas)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = t("scan_hist_raw_label"),
                    color = CN.secondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                )
                Text(
                    text = entry.rawText,
                    color = CN.ink,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 140.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CN.surface)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun ScanMetaChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CN.surface)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (leadingIcon != null) leadingIcon()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = label,
                color = CN.tertiary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = CN.fontRounded,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                color = CN.ink,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CN.fontRounded,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ── Worker / Owner Picker Dialog (+ Add New ALWAYS at the very end) ─────────

@Composable
fun DocPersonPickerDialog(
    open: Boolean,
    title: String,
    items: List<Pair<Int, String>>,
    selectedId: Int?,
    isOwner: Boolean,
    addNewLabel: String,
    inputPlaceholder: String,
    initialNewName: String = "",
    emptyText: String,
    onSelect: (id: Int, name: String) -> Unit,
    onCreateNew: (name: String) -> Unit,
    onClose: () -> Unit,
    prefs: SharedPreferences? = null,
) {
    if (!open) return

    val t = useT()
    var showAddInput by remember(open) { mutableStateOf(false) }
    var draftName by remember(open, initialNewName) { mutableStateOf(initialNewName.trim()) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x7015171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            val maxDialogH = maxHeight * 0.78f
            Column(
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxDialogH)
                    .clip(RoundedCornerShape(28.dp))
                    .background(CN.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (isOwner) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                OwnerSilhouetteSvg(size = 20.dp, color = CN.ink, accentColor = CN.accent)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CN.ink),
                                contentAlignment = Alignment.Center,
                            ) {
                                WorkerSilhouetteSvg(size = 20.dp, color = CN.inkInverse)
                            }
                        }
                        Text(
                            text = title,
                            color = CN.ink,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        CnDocCloseIcon(size = 15.dp, color = CN.ink)
                    }
                }

                // Scrollable existing list + "+ Add New" pinned at the very end
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (items.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(CN.canvas)
                                .padding(vertical = 18.dp, horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = emptyText,
                                color = CN.secondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        items.forEach { (id, name) ->
                            val isSelected = id == selectedId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (isSelected) CN.ink else CN.canvas)
                                    .clickable {
                                        onSelect(id, name)
                                        onClose()
                                    }
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (isOwner) {
                                    if (prefs != null) {
                                        OwnerAvatarIcon(
                                            prefs = prefs,
                                            size = 28.dp,
                                            onWell = isSelected,
                                            ownerId = id,
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) CN.surface else CN.well),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            OwnerSilhouetteSvg(
                                                size = 15.dp,
                                                color = CN.ink,
                                                accentColor = CN.accent,
                                            )
                                        }
                                    }
                                } else {
                                    if (prefs != null) {
                                        WorkerAvatarIcon(
                                            prefs = prefs,
                                            size = 28.dp,
                                            inverted = isSelected,
                                            workerId = id,
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) CN.surface else CN.ink),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            WorkerSilhouetteSvg(
                                                size = 15.dp,
                                                color = if (isSelected) CN.ink else CN.inkInverse,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = name,
                                    color = if (isSelected) CN.inkInverse else CN.ink,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isSelected) {
                                    CnDocCheckIcon(size = 16.dp, color = CN.inkInverse, strokeWidth = 2.8f)
                                }
                            }
                        }
                    }

                    // Divider before the final "+ Add New" item
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .height(1.dp)
                            .background(CN.hairline),
                    )

                    if (!showAddInput) {
                        // ALWAYS THE VERY LAST ITEM IN THE DIALOG
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(CN.accentSoft)
                                .border(1.dp, CN.accent.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                                .clickable { showAddInput = true }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(CN.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                CnDocPlusIcon(size = 15.dp, color = Color.White, strokeWidth = 2.6f)
                            }
                            Text(
                                text = addNewLabel,
                                color = CN.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(CN.canvas)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(CircleShape)
                                    .background(CN.surface)
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                BasicTextField(
                                    value = draftName,
                                    onValueChange = { draftName = it },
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
                                        if (draftName.isEmpty()) {
                                            Text(
                                                text = inputPlaceholder,
                                                color = CN.tertiary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                        inner()
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .background(CN.well)
                                        .clickable { showAddInput = false },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("cancel_btn"),
                                        color = CN.ink,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                                val canAdd = draftName.trim().isNotEmpty()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .background(if (canAdd) CN.accent else CN.accent.copy(alpha = 0.45f))
                                        .clickable(enabled = canAdd) {
                                            val clean = draftName.trim()
                                            if (clean.isNotEmpty()) {
                                                onCreateNew(clean)
                                                onClose()
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("action_add"),
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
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
