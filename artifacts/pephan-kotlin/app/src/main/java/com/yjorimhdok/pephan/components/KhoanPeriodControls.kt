package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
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
import com.yjorimhdok.pephan.components.icons.IconLich
import com.yjorimhdok.pephan.hooks.DayStatus
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLamCong
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.hasPin
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Port 1:1 từ: artifacts/pephan/src/components/KhoanPeriodControls.tsx
 *
 * Period controls shared by làm khoán and hái khoán.
 */
@Composable
private fun LucideCheckCircleIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        scale(sx, sy, Offset.Zero) {
            val stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(color = color, radius = 10f, center = Offset(12f, 12f), style = stroke)
            val check = Path().apply {
                moveTo(9f, 12f)
                lineTo(11f, 14f)
                lineTo(15f, 10f)
            }
            drawPath(path = check, color = color, style = stroke)
        }
    }
}

@Composable
private fun LucideXIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        scale(sx, sy, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), 2f, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), 2f, StrokeCap.Round)
        }
    }
}

@Composable
fun KhoanPeriodControls(
    prefs: SharedPreferences,
    recordDates: List<String>,
    showAction: Boolean = true,
    compact: Boolean = false,
) {
    val lamCong = useLamCong()
    val appState = useAppState()
    val localData = useLocalData()
    val t = useT()

    var showConfirm by remember { mutableStateOf(false) }
    var showPin by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(message) {
        if (message != null) {
            delay(2600)
            message = null
        }
    }

    fun closePeriod() {
        val action = {
            val attendanceDates = lamCong.attendance.entries
                .filter { (_, entry) ->
                    entry.status == DayStatus.Worked &&
                        (entry.jobType.isNullOrEmpty() || entry.jobType == appState.jobType)
                }
                .map { (date, _) -> date }
            val currentJob = appState.jobType.takeUnless { it.isNullOrEmpty() } ?: "hai_ca_phe"
            val recordStoreDates = localData.allRecords
                .filter { record ->
                    record.workerId == appState.workerId &&
                        record.gardenOwnerId == appState.gardenOwnerId &&
                        (record.jobType.takeUnless { it.isNullOrEmpty() } ?: "hai_ca_phe") == currentJob
                }
                .map { it.date }
            val sourceDates = (recordDates + recordStoreDates + attendanceDates).distinct().sorted()
            val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val ok = lamCong.endPeriod(todayIso, sourceDates)
            showConfirm = false
            message = if (ok) null else t("end_period_no_data")
        }
        if (hasPin(prefs)) {
            pendingAction = action
            showPin = true
        } else {
            action()
        }
    }

    if (compact) {
        if (showAction) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showConfirm = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp), // px-4 py-3
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp), // gap-2.5
            ) {
                IconLich(size = 16.dp, tint = CN.ink) // w-4 h-4 shrink-0
                Text(
                    text = t("end_period_menu"),
                    color = CN.ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CN.fontRounded,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 4.dp), // pb-1
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp), // gap-2
        ) {
            if (lamCong.periods.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(CN.well)
                        .padding(horizontal = 12.dp, vertical = 6.dp), // px-3 py-1.5
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp), // gap-1.5
                ) {
                    LucideCheckCircleIcon(size = 14.dp, color = CN.ink) // w-3.5 h-3.5
                    Text(
                        text = "${lamCong.periods.size} ${t("period_label")}",
                        color = CN.ink,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                }
            }
            if (showAction) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(CN.ink)
                        .clickable { showConfirm = true }
                        .padding(horizontal = 14.dp, vertical = 8.dp), // px-3.5 py-2
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp), // gap-1.5
                ) {
                    IconLich(size = 14.dp, tint = CN.inkInverse) // w-3.5 h-3.5
                    Text(
                        text = t("end_period_menu"),
                        color = CN.inkInverse,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                    )
                }
            }
        }
    }

    message?.let { msg ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CN.accentSoft)
                .padding(horizontal = 14.dp, vertical = 10.dp), // px-3.5 py-2.5
        ) {
            Text(
                text = msg,
                color = CN.accent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = CN.fontRounded,
            )
        }
    }

    if (showConfirm) {
        Dialog(
            onDismissRequest = { showConfirm = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x6B15171C)) // rgba(21, 23, 28, 0.42)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showConfirm = false },
                    )
                    .padding(horizontal = 24.dp), // px-6
                contentAlignment = Alignment.Center,
            ) {
                AnimatedVisibility(
                    visible = showConfirm,
                    enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.94f) + slideInVertically(tween(180)) { 16 },
                    exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.94f),
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 384.dp) // max-w-sm
                            .fillMaxWidth()
                            .themeSurface(RoundedCornerShape(30.dp), elevation = 12.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            )
                            .padding(24.dp), // p-6
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 8.dp, y = (-8).dp) // -mt-2 -mr-2
                                    .size(36.dp) // w-9 h-9
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .clickable { showConfirm = false },
                                contentAlignment = Alignment.Center,
                            ) {
                                LucideXIcon(size = 16.dp, color = CN.secondary) // w-4 h-4
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp), // mb-6
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp), // gap-3
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp) // w-16 h-16
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(CN.canvas),
                                contentAlignment = Alignment.Center,
                            ) {
                                IconLich(size = 36.dp, tint = CN.ink) // w-9 h-9
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = t("end_period_confirm_title"),
                                    color = CN.ink,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(6.dp)) // mt-1.5
                                Text(
                                    text = t("end_period_confirm_body"),
                                    color = CN.secondary,
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp, // leading-snug
                                    fontFamily = CN.fontBody,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp), // gap-2.5
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp) // h-12
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(CN.well)
                                    .clickable { showConfirm = false },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = t("cancel_btn"),
                                    color = CN.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CN.fontRounded,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp) // h-12
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(CN.accent)
                                    .clickable { closePeriod() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = t("end_period_btn"),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CN.fontRounded,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPin) {
        Dialog(
            onDismissRequest = {
                showPin = false
                pendingAction = null
            },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            PinDialog(
                prefs = prefs,
                flow = PinDialogFlow.Verify,
                onSuccess = {
                    showPin = false
                    pendingAction?.invoke()
                    pendingAction = null
                },
                onCancel = {
                    showPin = false
                    pendingAction = null
                },
            )
        }
    }
}
