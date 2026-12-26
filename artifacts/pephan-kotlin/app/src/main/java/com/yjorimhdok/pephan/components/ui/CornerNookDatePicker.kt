package com.yjorimhdok.pephan.components.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.theme.CN
import java.util.Calendar

/**
 * Port 1:1 từ: artifacts/pephan/src/components/ui/CornerNookDatePicker.tsx
 */
fun getLocalTodayYmd(): String {
    val cal = Calendar.getInstance()
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return formatYmd(y, m - 1, d)
}

private fun formatYmd(year: Int, month0: Int, day: Int): String =
    "%04d-%02d-%02d".format(year, month0 + 1, day)

private data class YmdParts(val year: Int, val month0: Int, val day: Int)

private val YMD_REGEX = Regex("^(\\d{4})-(\\d{1,2})-(\\d{1,2})$")
private val STRICT_YMD_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

private fun parseYmdParts(value: String?): YmdParts {
    val match = value?.let { YMD_REGEX.matchEntire(it) }
    if (match != null) {
        val year = match.groupValues[1].toIntOrNull() ?: 0
        val month0 = (match.groupValues[2].toIntOrNull() ?: 0) - 1
        val day = match.groupValues[3].toIntOrNull() ?: 0
        if (year in 1900..2100 && month0 in 0..11 && day in 1..31) {
            return YmdParts(year, month0, day)
        }
    }
    val cal = Calendar.getInstance()
    return YmdParts(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH),
    )
}

fun formatDisplayDate(ymd: String?): String {
    val (year, month0, day) = parseYmdParts(ymd)
    return "%02d/%02d/%04d".format(day, month0 + 1, year)
}

@Composable
private fun DpChevronLeft(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(15f, 18f)
                lineTo(9f, 12f)
                lineTo(15f, 6f)
            }
            drawPath(p, color, style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun DpChevronRight(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(9f, 18f)
                lineTo(15f, 12f)
                lineTo(9f, 6f)
            }
            drawPath(p, color, style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun DpChevronDown(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = Path().apply {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
            drawPath(p, color, style = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun DpCloseIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), 2.5f, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), 2.5f, StrokeCap.Round)
        }
    }
}

@Composable
fun CornerNookDatePicker(
    open: Boolean,
    value: String,
    onChange: (String) -> Unit,
    onClose: () -> Unit,
    title: String? = null,
) {
    if (!open) return

    val t = useT()
    val density = LocalDensity.current
    val todayStr = remember(open) { getLocalTodayYmd() }
    val todayParts = remember(todayStr) { parseYmdParts(todayStr) }
    val initialParts = remember(value) { parseYmdParts(value) }

    var viewYear by remember { mutableIntStateOf(initialParts.year) }
    var viewMonth by remember { mutableIntStateOf(initialParts.month0) }
    var mode by remember { mutableStateOf("days") } // "days" | "months"
    var direction by remember { mutableIntStateOf(0) }

    LaunchedEffect(open, value) {
        if (open) {
            val p = parseYmdParts(value)
            viewYear = p.year
            viewMonth = p.month0
            mode = "days"
            direction = 0
        }
    }

    val weekLabels = listOf(
        t("day_mon_s"),
        t("day_tue_s"),
        t("day_wed_s"),
        t("day_thu_s"),
        t("day_fri_s"),
        t("day_sat_s"),
        t("day_sun_s"),
    )

    // Monday-first leading empty cells (0 = Mon, 6 = Sun)
    val firstDayOffset = remember(viewYear, viewMonth) {
        val cal = Calendar.getInstance().apply {
            set(viewYear, viewMonth, 1)
        }
        val jsDay = cal.get(Calendar.DAY_OF_WEEK) - 1 // Sun=0, Mon=1, ..., Sat=6
        (jsDay + 6) % 7
    }

    val daysInMonth = remember(viewYear, viewMonth) {
        val cal = Calendar.getInstance().apply {
            set(viewYear, viewMonth, 1)
        }
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    val normalizedValue = if (STRICT_YMD_REGEX.matches(value)) {
        value
    } else {
        formatYmd(initialParts.year, initialParts.month0, initialParts.day)
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (mode == "months") 180f else 0f,
        animationSpec = tween(200),
        label = "dp_chevron",
    )

    fun goPrevMonth() {
        direction = -1
        if (viewMonth == 0) {
            viewMonth = 11
            viewYear -= 1
        } else {
            viewMonth -= 1
        }
    }

    fun goNextMonth() {
        direction = 1
        if (viewMonth == 11) {
            viewMonth = 0
            viewYear += 1
        } else {
            viewMonth += 1
        }
    }

    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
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
            AnimatedVisibility(
                visible = true,
                enter = slideInVertically(
                    spring(dampingRatio = 30f / (2f * kotlin.math.sqrt(340f)), stiffness = 340f),
                    initialOffsetY = { it },
                ),
                exit = slideOutVertically(
                    spring(dampingRatio = 30f / (2f * kotlin.math.sqrt(340f)), stiffness = 340f),
                    targetOffsetY = { it },
                ),
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .themeSurface(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), elevation = 12.dp, strongGlass = true)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp), // px-5 pt-3 pb-7
                ) {
                    // Grab handle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp), // mb-3
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp) // w-10
                                .height(6.dp) // h-1.5
                                .clip(RoundedCornerShape(999.dp))
                                .background(CN.well),
                        )
                    }

                    // Optional title bar
                    if (!title.isNullOrEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp, vertical = 0.dp)
                                .padding(bottom = 12.dp), // mb-3 px-0.5
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = title,
                                color = CN.secondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp) // w-7 h-7
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .clickable { onClose() },
                                contentAlignment = Alignment.Center,
                            ) {
                                DpCloseIcon(size = 14.dp, color = CN.secondary) // w-3.5 h-3.5
                            }
                        }
                    }

                    // Header: Month / Year switcher + Prev/Next
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp), // mb-4
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp) // w-9 h-9
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable {
                                    if (mode == "days") goPrevMonth() else viewYear -= 1
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            DpChevronLeft(size = 16.dp, color = CN.ink)
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (mode == "months") CN.well else Color.Transparent)
                                .clickable { mode = if (mode == "days") "months" else "days" }
                                .padding(horizontal = 14.dp, vertical = 6.dp), // px-3.5 py-1.5
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp), // gap-1.5
                        ) {
                            Text(
                                text = if (mode == "days") "${t("month_word")} ${viewMonth + 1} · $viewYear" else "$viewYear",
                                color = CN.ink,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.27).sp, // -0.015em
                                fontFamily = CN.fontRounded,
                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            )
                            Box(modifier = Modifier.rotate(chevronRotation)) {
                                DpChevronDown(size = 16.dp, color = CN.accent)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable {
                                    if (mode == "days") goNextMonth() else viewYear += 1
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            DpChevronRight(size = 16.dp, color = CN.ink)
                        }
                    }

                    // Body: Day Calendar or Quick Month Grid
                    AnimatedContent(
                        targetState = mode,
                        transitionSpec = {
                            (fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.98f))
                                .togetherWith(fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.98f))
                        },
                        label = "dp_mode",
                    ) { currentMode ->
                        if (currentMode == "days") {
                            Column {
                                // Weekday header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp), // mb-1.5
                                ) {
                                    weekLabels.forEachIndexed { idx, label ->
                                        Text(
                                            text = label.uppercase(),
                                            color = if (idx == 6) CN.accent else CN.tertiary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = CN.fontRounded,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(vertical = 4.dp), // py-1
                                        )
                                    }
                                }

                                // Animated month grid
                                Box(modifier = Modifier.heightIn(min = 276.dp)) {
                                    AnimatedContent(
                                        targetState = "$viewYear-$viewMonth",
                                        transitionSpec = {
                                            val shift = with(density) { 28.dp.roundToPx() }
                                            val inOffset = if (direction > 0) shift else if (direction < 0) -shift else 0
                                            val outOffset = if (direction > 0) -shift else if (direction < 0) shift else 0
                                            (fadeIn(tween(160)) + slideInHorizontally(tween(160)) { inOffset })
                                                .togetherWith(fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { outOffset })
                                        },
                                        label = "dp_month",
                                    ) { _ ->
                                        val totalCells = firstDayOffset + daysInMonth
                                        val rows = (totalCells + 6) / 7
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp), // gap-1.5
                                        ) {
                                            for (row in 0 until rows) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    for (col in 0 until 7) {
                                                        val cellIdx = row * 7 + col
                                                        val day = cellIdx - firstDayOffset + 1
                                                        if (day < 1 || day > daysInMonth) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .aspectRatio(1f),
                                                            )
                                                        } else {
                                                            val dateStr = formatYmd(viewYear, viewMonth, day)
                                                            val isSelected = dateStr == normalizedValue
                                                            val isToday = dateStr == todayStr
                                                            val shape = RoundedCornerShape(14.dp)

                                                            val bg = when {
                                                                isSelected -> CN.ink
                                                                isToday -> CN.accentSoft
                                                                else -> CN.canvas
                                                            }
                                                            val fg = when {
                                                                isSelected -> CN.inkInverse
                                                                isToday -> CN.accent
                                                                else -> CN.text
                                                            }

                                                            Box(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .aspectRatio(1f)
                                                                    .clip(shape)
                                                                    .background(bg)
                                                                    .then(
                                                                        if (!isSelected && isToday) {
                                                                            Modifier.border(1.5.dp, CN.accent, shape)
                                                                        } else {
                                                                            Modifier
                                                                        },
                                                                    )
                                                                    .clickable {
                                                                        onChange(dateStr)
                                                                        onClose()
                                                                    },
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                Text(
                                                                    text = day.toString(),
                                                                    color = fg,
                                                                    fontSize = 15.sp,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    fontFamily = CN.fontRounded,
                                                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                                )
                                                                if (isSelected && isToday) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .align(Alignment.BottomCenter)
                                                                            .padding(bottom = 6.dp) // bottom-1.5
                                                                            .size(6.dp) // w-1.5 h-1.5
                                                                            .clip(CircleShape)
                                                                            .background(CN.accent),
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
                        } else {
                            // Months grid
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 304.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp), // gap-2.5
                                ) {
                                    for (row in 0 until 4) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            for (col in 0 until 3) {
                                                val mIdx = row * 3 + col
                                                val isCurrentView = mIdx == viewMonth
                                                val isThisMonth = viewYear == todayParts.year && mIdx == todayParts.month0
                                                val shape = RoundedCornerShape(20.dp)
                                                val bg = when {
                                                    isCurrentView -> CN.ink
                                                    isThisMonth -> CN.accentSoft
                                                    else -> CN.canvas
                                                }
                                                val fg = when {
                                                    isCurrentView -> CN.inkInverse
                                                    isThisMonth -> CN.accent
                                                    else -> CN.text
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(shape)
                                                        .background(bg)
                                                        .then(
                                                            if (!isCurrentView && isThisMonth) {
                                                                Modifier.border(1.5.dp, CN.accent, shape)
                                                            } else {
                                                                Modifier
                                                            },
                                                        )
                                                        .clickable {
                                                            viewMonth = mIdx
                                                            direction = 0
                                                            mode = "days"
                                                        }
                                                        .padding(vertical = 16.dp, horizontal = 8.dp), // py-4 px-2
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = "${t("month_word")} ${mIdx + 1}",
                                                        color = fg,
                                                        fontSize = 14.sp,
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
                        }
                    }

                    // Footer actions
                    Spacer(modifier = Modifier.height(20.dp)) // mt-5
                    HorizontalDivider(thickness = 1.dp, color = CN.hairline)
                    Spacer(modifier = Modifier.height(12.dp)) // pt-3
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp), // gap-2.5
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(CN.well)
                                .clickable {
                                    onChange(getLocalTodayYmd())
                                    onClose()
                                }
                                .padding(vertical = 12.dp), // py-3
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = t("nav_today"),
                                color = CN.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(CN.ink)
                                .clickable { onClose() }
                                .padding(vertical = 12.dp), // py-3
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = t("cancel_btn"),
                                color = CN.inkInverse,
                                fontSize = 14.sp,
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
