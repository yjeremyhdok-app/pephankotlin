package com.yjorimhdok.pephan.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.DrivePendingPrompt
import com.yjorimhdok.pephan.lib.DrivePromptType
import com.yjorimhdok.pephan.theme.CN
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.components.ui.ReportModalOpen

@Composable
fun CloudIcon(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val path = Path().apply {
                moveTo(17.5f, 19f)
                cubicTo(19.99f, 19f, 22f, 16.99f, 22f, 14.5f)
                cubicTo(22f, 12.19f, 20.26f, 10.29f, 18.02f, 10.03f)
                cubicTo(17.34f, 6.6f, 14.32f, 4f, 10.7f, 4f)
                cubicTo(6.67f, 4f, 3.4f, 7.27f, 3.4f, 11.3f)
                cubicTo(3.4f, 11.5f, 3.41f, 11.71f, 3.43f, 11.91f)
                cubicTo(2.01f, 12.56f, 1f, 14f, 1f, 15.65f)
                cubicTo(1f, 17.5f, 2.5f, 19f, 4.35f, 19f)
                close()
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
fun CloudUploadIcon(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val cloud = Path().apply {
                moveTo(4f, 14.9f)
                cubicTo(2.79f, 13.7f, 2f, 12.05f, 2f, 10.2f)
                cubicTo(2f, 6.77f, 4.77f, 4f, 8.2f, 4f)
                cubicTo(10.67f, 4f, 12.82f, 5.44f, 13.8f, 7.55f)
                cubicTo(14.3f, 7.35f, 14.85f, 7.25f, 15.4f, 7.25f)
                cubicTo(18.0f, 7.25f, 20.1f, 9.35f, 20.1f, 11.95f)
                cubicTo(20.1f, 13.45f, 19.38f, 14.8f, 18.25f, 15.65f)
            }
            drawPath(cloud, color, style = st)
            drawLine(color, Offset(12f, 21f), Offset(12f, 12f), strokeWidth, StrokeCap.Round)
            drawPath(
                Path().apply {
                    moveTo(8.5f, 15.5f)
                    lineTo(12f, 12f)
                    lineTo(15.5f, 15.5f)
                },
                color = color,
                style = st,
            )
        }
    }
}

@Composable
fun CloudDownloadIcon(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val cloud = Path().apply {
                moveTo(4f, 14.9f)
                cubicTo(2.79f, 13.7f, 2f, 12.05f, 2f, 10.2f)
                cubicTo(2f, 6.77f, 4.77f, 4f, 8.2f, 4f)
                cubicTo(10.67f, 4f, 12.82f, 5.44f, 13.8f, 7.55f)
                cubicTo(14.3f, 7.35f, 14.85f, 7.25f, 15.4f, 7.25f)
                cubicTo(18.0f, 7.25f, 20.1f, 9.35f, 20.1f, 11.95f)
                cubicTo(20.1f, 13.45f, 19.38f, 14.8f, 18.25f, 15.65f)
            }
            drawPath(cloud, color, style = st)
            drawLine(color, Offset(12f, 12f), Offset(12f, 21f), strokeWidth, StrokeCap.Round)
            drawPath(
                Path().apply {
                    moveTo(8.5f, 17.5f)
                    lineTo(12f, 21f)
                    lineTo(15.5f, 17.5f)
                },
                color = color,
                style = st,
            )
        }
    }
}

@Composable
fun SyncRefreshIcon(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawArc(
                color = color,
                startAngle = -140f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(4f, 4f),
                size = Size(16f, 16f),
                style = st,
            )
            drawPath(
                Path().apply {
                    moveTo(16f, 3.5f)
                    lineTo(19f, 6.5f)
                    lineTo(15.2f, 7.8f)
                },
                color = color,
                style = st,
            )
            drawArc(
                color = color,
                startAngle = 40f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(4f, 4f),
                size = Size(16f, 16f),
                style = st,
            )
            drawPath(
                Path().apply {
                    moveTo(8f, 20.5f)
                    lineTo(5f, 17.5f)
                    lineTo(8.8f, 16.2f)
                },
                color = color,
                style = st,
            )
        }
    }
}

@Composable
fun DevicePhoneIcon(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawRoundRect(
                color = color,
                topLeft = Offset(6f, 2.5f),
                size = Size(12f, 19f),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(strokeWidth),
            )
            drawLine(color, Offset(10f, 18f), Offset(14f, 18f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
fun SignOutDoorIcon(size: Dp, color: Color, strokeWidth: Float = 2f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(
                Path().apply {
                    moveTo(9f, 21f)
                    lineTo(5f, 21f)
                    cubicTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                    lineTo(3f, 5f)
                    cubicTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
                    lineTo(9f, 3f)
                },
                color = color,
                style = st,
            )
            drawLine(color, Offset(21f, 12f), Offset(9f, 12f), strokeWidth, StrokeCap.Round)
            drawPath(
                Path().apply {
                    moveTo(16f, 7f)
                    lineTo(21f, 12f)
                    lineTo(16f, 17f)
                },
                color = color,
                style = st,
            )
        }
    }
}

@Composable
fun GoogleLogoCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawPath(
                Path().apply {
                    moveTo(22.56f, 12.25f)
                    cubicTo(22.56f, 11.47f, 22.49f, 10.72f, 22.36f, 10f)
                    lineTo(12f, 10f)
                    lineTo(12f, 14.26f)
                    lineTo(17.92f, 14.26f)
                    cubicTo(17.66f, 15.63f, 16.88f, 16.79f, 15.71f, 17.57f)
                    lineTo(15.71f, 20.34f)
                    lineTo(19.28f, 20.34f)
                    cubicTo(21.36f, 18.42f, 22.56f, 15.6f, 22.56f, 12.25f)
                    close()
                },
                color = Color(0xFF4285F4),
            )
            drawPath(
                Path().apply {
                    moveTo(12f, 23f)
                    cubicTo(14.97f, 23f, 17.46f, 22.02f, 19.28f, 20.34f)
                    lineTo(15.71f, 17.57f)
                    cubicTo(14.73f, 18.23f, 13.48f, 18.63f, 12f, 18.63f)
                    cubicTo(9.14f, 18.63f, 6.71f, 16.7f, 5.84f, 14.1f)
                    lineTo(2.18f, 14.1f)
                    lineTo(2.18f, 16.94f)
                    cubicTo(3.99f, 20.53f, 7.7f, 23f, 12f, 23f)
                    close()
                },
                color = Color(0xFF34A853),
            )
            drawPath(
                Path().apply {
                    moveTo(5.84f, 14.09f)
                    cubicTo(5.62f, 13.43f, 5.49f, 12.73f, 5.49f, 12f)
                    cubicTo(5.49f, 11.27f, 5.62f, 10.57f, 5.84f, 9.91f)
                    lineTo(5.84f, 7.07f)
                    lineTo(2.18f, 7.07f)
                    cubicTo(1.43f, 8.55f, 1f, 10.22f, 1f, 12f)
                    cubicTo(1f, 13.78f, 1.43f, 15.45f, 2.18f, 16.93f)
                    lineTo(5.84f, 14.09f)
                    close()
                },
                color = Color(0xFFFBBC05),
            )
            drawPath(
                Path().apply {
                    moveTo(12f, 5.38f)
                    cubicTo(13.62f, 5.38f, 15.06f, 5.94f, 16.21f, 7.02f)
                    lineTo(19.36f, 3.87f)
                    cubicTo(17.45f, 2.09f, 14.97f, 1f, 12f, 1f)
                    cubicTo(7.7f, 1f, 3.99f, 3.47f, 2.18f, 7.07f)
                    lineTo(5.84f, 9.91f)
                    cubicTo(6.71f, 7.31f, 9.14f, 5.38f, 12f, 5.38f)
                    close()
                },
                color = Color(0xFFEA4335),
            )
        }
    }
}

fun formatBackupTimestamp(ms: Long): String {
    if (ms <= 0L) return ""
    return try {
        SimpleDateFormat("HH:mm · dd/MM/yyyy", Locale.US).format(Date(ms))
    } catch (_: Throwable) {
        ""
    }
}

@Composable
fun DrivePromptDialog(
    prompt: DrivePendingPrompt,
    onConfirmRestore: () -> Unit,
    onConfirmMigrateGuest: () -> Unit,
    onDismiss: () -> Unit,
) {
    val t = useT()
    val isRestore = prompt.type == DrivePromptType.RestoreCloudBackup
    val cloudMeta = prompt.cloudMeta

    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .themeSurface(RoundedCornerShape(30.dp), elevation = 6.dp)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(if (isRestore) CN.well else CN.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                if (isRestore) {
                    CloudDownloadIcon(size = 26.dp, color = CN.ink, strokeWidth = 2.1f)
                } else {
                    CloudUploadIcon(size = 26.dp, color = CN.accent, strokeWidth = 2.1f)
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = t(if (isRestore) "drive_restore_dialog_title" else "drive_migrate_dialog_title"),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CN.fontRounded,
                color = CN.ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = prompt.accountEmail,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = CN.fontBody,
                color = CN.secondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(CN.canvas)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isRestore && cloudMeta != null) {
                    val timeLabel = formatBackupTimestamp(cloudMeta.updatedAtMs)
                    if (timeLabel.isNotEmpty()) {
                        Text(
                            text = "${t("drive_last_backup_label")}: $timeLabel",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                        )
                    }
                    Text(
                        text = t("drive_restore_dialog_body")
                            .replace("{w}", cloudMeta.workerCount.toString())
                            .replace("{r}", cloudMeta.recordCount.toString()),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                        color = CN.secondary,
                    )
                } else {
                    Text(
                        text = t("drive_migrate_dialog_body")
                            .replace("{w}", prompt.localWorkerCount.toString())
                            .replace("{r}", prompt.localRecordCount.toString()),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                        color = CN.secondary,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(CN.well)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = t("drive_dialog_keep_local"),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        color = CN.ink,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (isRestore) CN.ink else CN.accent)
                        .clickable(onClick = if (isRestore) onConfirmRestore else onConfirmMigrateGuest)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = t(if (isRestore) "drive_restore_confirm_btn" else "drive_migrate_confirm_btn"),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        color = if (isRestore) CN.inkInverse else Color.White,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun DriveSignOutConfirmDialog(
    accountEmail: String,
    onConfirmSignOut: (backupFirst: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val t = useT()
    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .themeSurface(RoundedCornerShape(30.dp), elevation = 6.dp)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CN.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                SignOutDoorIcon(size = 24.dp, color = CN.accent, strokeWidth = 2.1f)
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = t("drive_signout_title"),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CN.fontRounded,
                color = CN.ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = accountEmail,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = CN.fontBody,
                color = CN.secondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = t("drive_signout_desc"),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = CN.fontBody,
                color = CN.secondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(CN.ink)
                        .clickable { onConfirmSignOut(true) }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = t("drive_signout_backup_btn"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        color = CN.inkInverse,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = t("cancel_btn"),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(CN.accentSoft)
                            .clickable { onConfirmSignOut(false) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = t("sign_out_btn"),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            color = CN.accent,
                        )
                    }
                }
            }
        }
    }
}
