package com.yjorimhdok.pephan.lib

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/period-colors.ts
 *
 * Rainbow palette for work-period calendar coloring.
 * Index 0 = oldest period, cycles every 7.
 */
@Immutable
data class PeriodColor(
    val bg: Color,
    val border: Color,
    val text: Color,
)

data class PeriodDateRange(
    val startDate: String,
    val endDate: String,
)

val PERIOD_RAINBOW: List<PeriodColor> = listOf(
    PeriodColor(bg = Color(0xFFFEF9C3), border = Color(0xFFEAB308), text = Color(0xFF854D0E)), // yellow
    PeriodColor(bg = Color(0xFFDCFCE7), border = Color(0xFF22C55E), text = Color(0xFF166534)), // green
    PeriodColor(bg = Color(0xFFDBEAFE), border = Color(0xFF3B82F6), text = Color(0xFF1E40AF)), // blue
    PeriodColor(bg = Color(0xFFF3E8FF), border = Color(0xFFA855F7), text = Color(0xFF6B21A8)), // purple
    PeriodColor(bg = Color(0xFFFEE2E2), border = Color(0xFFEF4444), text = Color(0xFF991B1B)), // red
    PeriodColor(bg = Color(0xFFFFEDD5), border = Color(0xFFF97316), text = Color(0xFF9A3412)), // orange
    PeriodColor(bg = Color(0xFFCFFAFE), border = Color(0xFF06B6D4), text = Color(0xFF155E75)), // cyan
)

/**
 * A single gradient blending all 7 rainbow colours — applied to every
 * closed-period day cell so they all look identical (rainbow-blended).
 * Equivalent to CSS: linear-gradient(135deg, #fef9c3 0%, #dcfce7 16.67%, ..., #cffafe 100%)
 */
fun periodRainbowBrush(): Brush = Brush.linearGradient(
    0.00f to Color(0xFFFEF9C3),
    0.1667f to Color(0xFFDCFCE7),
    0.3333f to Color(0xFFDBEAFE),
    0.50f to Color(0xFFF3E8FF),
    0.6667f to Color(0xFFFEE2E2),
    0.8333f to Color(0xFFFFEDD5),
    1.00f to Color(0xFFCFFAFE),
)

/** Border colour used for closed-period cells (amber gold). */
val PERIOD_RAINBOW_BORDER = Color(0xFFF59E0B)

/**
 * Given a sorted list of periods (oldest first) and a date string,
 * return the index of the period this date belongs to, or -1 for current period.
 */
fun getPeriodIndexForDate(
    periods: List<PeriodDateRange>,
    dateStr: String,
): Int {
    for (i in periods.indices) {
        if (dateStr >= periods[i].startDate && dateStr <= periods[i].endDate) {
            return i
        }
    }
    return -1 // belongs to current (open) period
}
