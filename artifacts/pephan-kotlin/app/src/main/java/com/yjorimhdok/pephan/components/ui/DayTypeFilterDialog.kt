package com.yjorimhdok.pephan.components.ui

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.components.icons.IcoBox
import com.yjorimhdok.pephan.components.icons.IcoCheck
import com.yjorimhdok.pephan.components.icons.IcoClose
import com.yjorimhdok.pephan.components.icons.IcoDockClock
import com.yjorimhdok.pephan.components.icons.IcoDollar
import com.yjorimhdok.pephan.components.icons.IcoTrendingUp
import com.yjorimhdok.pephan.hooks.DayRecord
import com.yjorimhdok.pephan.hooks.DayStatus
import com.yjorimhdok.pephan.theme.AppDesignStyle
import com.yjorimhdok.pephan.theme.CN
import kotlin.math.round

enum class DayTypeFilter {
    SecondaryJob,
    HalfDay,
    BelowAdminHours,
    NoOvertime,
    HasOvertime,
}

val HaiKhoanDayFilters: List<DayTypeFilter> = listOf(
    DayTypeFilter.SecondaryJob,
)

val LamCongDayFilters: List<DayTypeFilter> = listOf(
    DayTypeFilter.HalfDay,
    DayTypeFilter.BelowAdminHours,
    DayTypeFilter.NoOvertime,
    DayTypeFilter.HasOvertime,
)

data class DayTypeFilterCounts(
    val secondaryJob: Int = 0,
    val halfDay: Int = 0,
    val belowAdminHours: Int = 0,
    val noOvertime: Int = 0,
    val hasOvertime: Int = 0,
) {
    fun countFor(filter: DayTypeFilter): Int = when (filter) {
        DayTypeFilter.SecondaryJob -> secondaryJob
        DayTypeFilter.HalfDay -> halfDay
        DayTypeFilter.BelowAdminHours -> belowAdminHours
        DayTypeFilter.NoOvertime -> noOvertime
        DayTypeFilter.HasOvertime -> hasOvertime
    }
}

data class PriceFilterOption(
    val price: Double,
    val count: Int,
)

fun normalizePriceFilterKey(price: Double): Double {
    if (price <= 0.0) return 0.0
    return round(price * 100.0) / 100.0
}

fun formatPriceFilterLabel(price: Double, t: (String) -> String): String {
    if (price <= 0.0) return t("ranking_no_price")
    val numText = if (price % 1.0 == 0.0) {
        price.toLong().toString()
    } else {
        price.toString().trimEnd('0').trimEnd('.')
    }
    return "$numText ${t("price_unit")}"
}

fun matchesLamCongFilter(
    isWorked: Boolean,
    customHours: Double?,
    overtimeHours: Double,
    selected: Set<DayTypeFilter>,
): Boolean {
    if (selected.isEmpty()) return true
    return selected.any { filter ->
        when (filter) {
            DayTypeFilter.HalfDay -> isWorked && customHours == 4.0
            DayTypeFilter.BelowAdminHours -> isWorked && customHours != null && customHours < 8.0
            DayTypeFilter.NoOvertime -> isWorked && overtimeHours <= 0.0
            DayTypeFilter.HasOvertime -> isWorked && overtimeHours > 0.0
            DayTypeFilter.SecondaryJob -> false
        }
    }
}

fun matchesDayRecordFilter(
    entry: DayRecord,
    hasSecondaryJob: Boolean,
    selected: Set<DayTypeFilter>,
): Boolean {
    if (selected.isEmpty()) return true
    val isWorked = entry.status == DayStatus.Worked
    return selected.any { filter ->
        when (filter) {
            DayTypeFilter.SecondaryJob -> hasSecondaryJob
            DayTypeFilter.HalfDay -> isWorked && entry.customHours == 4.0
            DayTypeFilter.BelowAdminHours -> isWorked && entry.customHours != null && entry.customHours < 8.0
            DayTypeFilter.NoOvertime -> isWorked && entry.overtimeHours <= 0.0
            DayTypeFilter.HasOvertime -> isWorked && entry.overtimeHours > 0.0
        }
    }
}

fun matchesKhoanFilter(
    hasSecondaryJob: Boolean,
    recordPrice: Double? = null,
    selected: Set<DayTypeFilter>,
    selectedPrices: Set<Double> = emptySet(),
): Boolean {
    if (selected.isEmpty() && selectedPrices.isEmpty()) return true
    if (DayTypeFilter.SecondaryJob in selected && hasSecondaryJob) return true
    if (recordPrice != null && selectedPrices.isNotEmpty() && normalizePriceFilterKey(recordPrice) in selectedPrices) {
        return true
    }
    return false
}

@Composable
fun FilterFunnelIcon(
    size: Dp = 14.dp,
    tint: Color = CN.ink,
    modifier: Modifier = Modifier,
) {
    val style = CN.style
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = if (style == AppDesignStyle.IosGlass) w * 0.11f else w * 0.13f
        if (style == AppDesignStyle.IosGlass) {
            // SF Symbols style line.3.horizontal.decrease
            val cap = StrokeCap.Round
            drawLine(tint, androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.28f), androidx.compose.ui.geometry.Offset(w * 0.88f, h * 0.28f), stroke, cap)
            drawLine(tint, androidx.compose.ui.geometry.Offset(w * 0.25f, h * 0.52f), androidx.compose.ui.geometry.Offset(w * 0.75f, h * 0.52f), stroke, cap)
            drawLine(tint, androidx.compose.ui.geometry.Offset(w * 0.39f, h * 0.76f), androidx.compose.ui.geometry.Offset(w * 0.61f, h * 0.76f), stroke, cap)
        } else {
            val path = Path().apply {
                moveTo(w * 0.14f, h * 0.22f)
                lineTo(w * 0.86f, h * 0.22f)
                lineTo(w * 0.58f, h * 0.54f)
                lineTo(w * 0.58f, h * 0.82f)
                lineTo(w * 0.42f, h * 0.74f)
                lineTo(w * 0.42f, h * 0.54f)
                close()
            }
            drawPath(
                path = path,
                color = tint,
                style = Stroke(
                    width = stroke,
                    cap = StrokeCap.Round,
                    join = if (style == AppDesignStyle.AirmailPerf) StrokeJoin.Miter else StrokeJoin.Round,
                ),
            )
        }
    }
}

@Composable
fun DayTypeFilterButton(
    activeCount: Int,
    onClick: () -> Unit,
    t: (String) -> String,
    modifier: Modifier = Modifier,
) {
    val isActive = activeCount > 0
    val style = CN.style
    val chipShape = RoundedCornerShape(CN.buttonRadius)

    val chipModifier = when {
        isActive && style == AppDesignStyle.IosGlass -> modifier
            .clip(chipShape)
            .background(CN.surface)
            .border(1.5.dp, CN.ink, chipShape)
        isActive && style == AppDesignStyle.RibbonRelief -> modifier
            .clip(chipShape)
            .background(CN.cardInkBg)
        isActive -> modifier
            .clip(chipShape)
            .background(CN.ink)
        style == AppDesignStyle.IosGlass -> modifier
            .liquidGlassChrome(chipShape, elevation = 6.dp)
        else -> modifier
            .clip(chipShape)
            .background(CN.surface)
            .border(1.dp, if (style == AppDesignStyle.CornerNook) CN.hairline else CN.cardBorder, chipShape)
    }

    val fg = when {
        isActive && style == AppDesignStyle.IosGlass -> CN.ink
        isActive -> CN.inkInverse
        else -> CN.ink
    }

    Row(
        modifier = chipModifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterFunnelIcon(size = 13.dp, tint = fg)
        Text(
            text = t("filter_btn"),
            color = fg,
            fontFamily = CN.fontRounded,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1,
        )
        if (isActive) {
            Box(
                modifier = Modifier
                    .clip(if (style == AppDesignStyle.AirmailPerf) RoundedCornerShape(6.dp) else CircleShape)
                    .background(if (style == AppDesignStyle.IosGlass) CN.ink else CN.spark)
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$activeCount",
                    color = if (style == AppDesignStyle.IosGlass) CN.inkInverse else Color.White,
                    fontFamily = CN.fontRounded,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.5.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }
    }
}

@Composable
fun DayTypeFilterDialog(
    selected: Set<DayTypeFilter>,
    counts: DayTypeFilterCounts,
    onToggle: (DayTypeFilter) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    t: (String) -> String,
    availableOptions: List<DayTypeFilter> = DayTypeFilter.entries,
    priceOptions: List<PriceFilterOption> = emptyList(),
    selectedPrices: Set<Double> = emptySet(),
    onTogglePrice: ((Double) -> Unit)? = null,
) {
    val style = CN.style
    val tabularStyle = TextStyle(fontFeatureSettings = "tnum")
    val optionLabels = remember {
        mapOf(
            DayTypeFilter.SecondaryJob to "filter_secondary_job",
            DayTypeFilter.HalfDay to "filter_half_day",
            DayTypeFilter.BelowAdminHours to "filter_below_admin_hours",
            DayTypeFilter.NoOvertime to "filter_no_overtime",
            DayTypeFilter.HasOvertime to "filter_has_overtime",
        )
    }
    val hasSelection = selected.isNotEmpty() || selectedPrices.isNotEmpty()
    val dialogShape = RoundedCornerShape(CN.dialogRadius)
    val btnShape = RoundedCornerShape(CN.buttonRadius)

    val cardModifier = when (style) {
        AppDesignStyle.CornerNook -> Modifier
            .clip(dialogShape)
            .background(CN.surface)
            .border(1.dp, CN.hairline, dialogShape)

        AppDesignStyle.RibbonRelief -> Modifier
            .clip(dialogShape)
            .background(CN.surface)
            .border(1.dp, CN.cardBorder, dialogShape)

        AppDesignStyle.AirmailPerf -> Modifier
            .clip(dialogShape)
            .background(CN.surface)
            .border(1.dp, CN.cardBorder, dialogShape)

        AppDesignStyle.IosGlass -> Modifier
            .liquidGlassChrome(dialogShape, elevation = 24.dp, strong = true)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (style == AppDesignStyle.IosGlass) 0.34f else 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .padding(horizontal = 18.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .then(cardModifier)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                if (style == AppDesignStyle.RibbonRelief) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Brush.horizontalGradient(listOf(CN.ribbonLow, CN.ribbonHigh)))
                            .align(Alignment.TopCenter),
                    )
                }
                if (style == AppDesignStyle.AirmailPerf) {
                    AirmailStripeBar(
                        height = 6.dp,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(top = 6.dp)
                            .dashedStampBorder(
                                color = CN.hairline.copy(alpha = 0.7f),
                                cornerRadius = 14.dp,
                                strokeWidth = 1.dp,
                                dash = 5.dp,
                                gap = 4.dp,
                                inset = 6.dp,
                            ),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = if (style == AppDesignStyle.AirmailPerf) 22.dp else 20.dp,
                            bottom = 20.dp,
                        ),
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            when (style) {
                                AppDesignStyle.AirmailPerf -> PerforatedStampBadge(
                                    backgroundColor = CN.accent,
                                    width = 40.dp,
                                    height = 34.dp,
                                    notchesH = 3,
                                    notchesV = 2,
                                ) {
                                    FilterFunnelIcon(size = 17.dp, tint = Color.White)
                                }
                                AppDesignStyle.RibbonRelief -> Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(themeAccentBrush()),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    FilterFunnelIcon(size = 18.dp, tint = Color.White)
                                }
                                AppDesignStyle.IosGlass -> Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(CN.surface)
                                        .border(0.9.dp, CN.cardBorder, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    FilterFunnelIcon(size = 18.dp, tint = CN.ink)
                                }
                                AppDesignStyle.CornerNook -> Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(CN.accentSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    FilterFunnelIcon(size = 18.dp, tint = CN.accent)
                                }
                            }
                            Text(
                                text = t("filter_day_title"),
                                color = CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = if (style == AppDesignStyle.IosGlass) FontWeight.Bold else FontWeight.Black,
                                fontSize = if (style == AppDesignStyle.IosGlass) 17.5.sp else 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(if (style == AppDesignStyle.AirmailPerf) RoundedCornerShape(10.dp) else CircleShape)
                                .background(CN.well)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoClose(size = 16.dp, tint = CN.ink)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    if (style == AppDesignStyle.AirmailPerf) {
                        PerforationDivider(color = CN.hairline, modifier = Modifier.padding(bottom = 14.dp))
                    }

                    // Options list — Authentic iOS Inset Grouped Modal vs distinct cards per theme
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(if (style == AppDesignStyle.IosGlass) 12.dp else 8.dp),
                    ) {
                        if (style == AppDesignStyle.IosGlass) {
                            // Inset Grouped Container for Day Filters
                            if (availableOptions.isNotEmpty()) {
                                IosInsetGroup {
                                    availableOptions.forEachIndexed { idx, filter ->
                                        val labelKey = optionLabels[filter] ?: return@forEachIndexed
                                        IosFilterRow(
                                            checked = filter in selected,
                                            label = t(labelKey),
                                            count = counts.countFor(filter),
                                            onClick = { onToggle(filter) },
                                            icon = { tint ->
                                                FilterOptionIcon(filter, tint)
                                            },
                                            tabularStyle = tabularStyle,
                                            showDivider = idx < availableOptions.lastIndex,
                                        )
                                    }
                                }
                            }
                            if (priceOptions.isNotEmpty() && onTogglePrice != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = t("filter_price_title").uppercase(),
                                        color = CN.secondary,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(start = 12.dp),
                                    )
                                    IosInsetGroup {
                                        priceOptions.forEachIndexed { idx, opt ->
                                            val key = normalizePriceFilterKey(opt.price)
                                            IosFilterRow(
                                                checked = key in selectedPrices,
                                                label = formatPriceFilterLabel(key, t),
                                                count = opt.count,
                                                onClick = { onTogglePrice(key) },
                                                icon = { tint -> IcoDollar(size = 16.dp, tint = tint) },
                                                tabularStyle = tabularStyle,
                                                showDivider = idx < priceOptions.lastIndex,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            availableOptions.forEach { filter ->
                                val labelKey = optionLabels[filter] ?: return@forEach
                                FilterOptionRow(
                                    checked = filter in selected,
                                    label = t(labelKey),
                                    count = counts.countFor(filter),
                                    onClick = { onToggle(filter) },
                                    icon = { iconTint -> FilterOptionIcon(filter, iconTint) },
                                    tabularStyle = tabularStyle,
                                )
                            }

                            if (priceOptions.isNotEmpty() && onTogglePrice != null) {
                                Text(
                                    text = if (style == AppDesignStyle.AirmailPerf || style == AppDesignStyle.RibbonRelief) {
                                        t("filter_price_title").uppercase()
                                    } else {
                                        t("filter_price_title")
                                    },
                                    color = CN.secondary,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    letterSpacing = if (style == AppDesignStyle.AirmailPerf || style == AppDesignStyle.RibbonRelief) 0.9.sp else 0.sp,
                                    modifier = Modifier.padding(
                                        start = 4.dp,
                                        top = if (availableOptions.isNotEmpty()) 8.dp else 0.dp,
                                        bottom = 2.dp,
                                    ),
                                )
                                priceOptions.forEach { opt ->
                                    val key = normalizePriceFilterKey(opt.price)
                                    FilterOptionRow(
                                        checked = key in selectedPrices,
                                        label = formatPriceFilterLabel(key, t),
                                        count = opt.count,
                                        onClick = { onTogglePrice(key) },
                                        icon = { iconTint -> IcoDollar(size = 15.dp, tint = iconTint) },
                                        tabularStyle = tabularStyle,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val actionShape = if (style == AppDesignStyle.AirmailPerf) RoundedCornerShape(12.dp) else btnShape
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .alpha(if (hasSelection) 1f else 0.55f)
                                .clip(actionShape)
                                .background(if (style == AppDesignStyle.IosGlass) CN.surface else CN.well)
                                .then(
                                    if (style == AppDesignStyle.IosGlass) Modifier.border(0.9.dp, CN.hairline, actionShape)
                                    else if (style == AppDesignStyle.AirmailPerf) Modifier.border(1.dp, CN.cardBorder, actionShape)
                                    else Modifier,
                                )
                                .clickable(onClick = onClear),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = t("filter_clear"),
                                color = if (style == AppDesignStyle.IosGlass) CN.secondary else CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(actionShape)
                                .then(
                                    if (style == AppDesignStyle.IosGlass) {
                                        Modifier
                                            .background(CN.surface)
                                            .border(1.4.dp, CN.ink, actionShape)
                                    } else {
                                        Modifier.background(themeAccentBrush())
                                    },
                                )
                                .then(
                                    if (style == AppDesignStyle.AirmailPerf) {
                                        Modifier.dashedStampBorder(
                                            color = Color.White.copy(alpha = 0.45f),
                                            cornerRadius = 8.dp,
                                            strokeWidth = 0.9.dp,
                                            dash = 4.dp,
                                            gap = 3.dp,
                                            inset = 3.dp,
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = t("filter_apply"),
                                color = if (style == AppDesignStyle.IosGlass) CN.ink else Color.White,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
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

@Composable
private fun FilterOptionIcon(filter: DayTypeFilter, tint: Color) {
    when (filter) {
        DayTypeFilter.SecondaryJob -> IcoBox(size = 15.dp, tint = tint)
        DayTypeFilter.HalfDay -> IcoDockClock(size = 15.dp, tint = tint)
        DayTypeFilter.BelowAdminHours -> IcoDockClock(size = 15.dp, tint = tint)
        DayTypeFilter.NoOvertime -> IcoDockClock(size = 15.dp, tint = tint)
        DayTypeFilter.HasOvertime -> IcoTrendingUp(size = 15.dp, tint = tint)
    }
}

@Composable
private fun IosInsetGroup(content: @Composable () -> Unit) {
    val bg = if (CN.isDark) Color(0xFF18181B) else Color.White
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(0.8.dp, CN.cardBorder, RoundedCornerShape(18.dp)),
    ) {
        content()
    }
}

@Composable
private fun IosFilterRow(
    checked: Boolean,
    label: String,
    count: Int,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
    tabularStyle: TextStyle,
    showDivider: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            icon(if (checked) CN.accent else CN.secondary)
            Text(
                text = label,
                color = CN.ink,
                fontFamily = CN.fontRounded,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 14.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (count > 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (checked) CN.accentSoft else CN.well.copy(alpha = 0.8f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$count",
                        color = if (checked) CN.accent else CN.secondary,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        style = tabularStyle,
                    )
                }
            }
            Box(
                modifier = Modifier.size(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    IcoCheck(size = 17.dp, tint = CN.accent)
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = CN.hairline.copy(alpha = 0.45f),
                modifier = Modifier.padding(start = 42.dp),
            )
        }
    }
}

@Composable
private fun FilterOptionRow(
    checked: Boolean,
    label: String,
    count: Int,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
    tabularStyle: TextStyle,
) {
    val style = CN.style
    val rowRadius = if (style == AppDesignStyle.AirmailPerf) 12.dp else 18.dp
    val checkShape = if (style == AppDesignStyle.AirmailPerf) RoundedCornerShape(7.dp) else CircleShape
    val countColor = if (style == AppDesignStyle.AirmailPerf) CN.spark else CN.accent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(rowRadius))
            .background(if (checked) CN.well else CN.canvas)
            .then(
                if (checked) Modifier.border(1.5.dp, CN.accent.copy(alpha = 0.72f), RoundedCornerShape(rowRadius))
                else Modifier.border(1.dp, CN.hairline.copy(alpha = 0.6f), RoundedCornerShape(rowRadius)),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(checkShape)
                .background(if (checked) themeAccentBrush() else Brush.linearGradient(listOf(CN.surface, CN.surface)))
                .then(
                    if (!checked) Modifier.border(1.5.dp, CN.hairline, checkShape)
                    else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                IcoCheck(size = 13.dp, tint = Color.White)
            }
        }

        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(if (style == AppDesignStyle.AirmailPerf) RoundedCornerShape(9.dp) else CircleShape)
                .background(if (checked) CN.accentSoft else CN.surface),
            contentAlignment = Alignment.Center,
        ) {
            icon(if (checked) CN.accent else CN.secondary)
        }

        Text(
            text = label,
            color = CN.ink,
            fontFamily = CN.fontRounded,
            fontWeight = if (checked) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = 13.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (count > 0) {
            Box(
                modifier = Modifier
                    .clip(if (style == AppDesignStyle.AirmailPerf) RoundedCornerShape(6.dp) else CircleShape)
                    .background(if (checked) countColor else countColor.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$count",
                    color = if (checked) Color.White else countColor,
                    fontFamily = CN.fontRounded,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp,
                    style = tabularStyle,
                )
            }
        }
    }
}
