package com.yjorimhdok.pephan.pages.totals

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.components.OwnerAvatarIcon
import com.yjorimhdok.pephan.components.WorkerAvatarIcon
import com.yjorimhdok.pephan.components.icons.IcoDollar
import com.yjorimhdok.pephan.components.icons.IcoPrint
import com.yjorimhdok.pephan.components.icons.IcoTrophy
import com.yjorimhdok.pephan.components.icons.IconLich
import com.yjorimhdok.pephan.components.ui.CornerNookDatePicker
import com.yjorimhdok.pephan.components.ui.formatDisplayDate
import com.yjorimhdok.pephan.hooks.calcDayIncome
import com.yjorimhdok.pephan.lib.LocalGardenOwner
import com.yjorimhdok.pephan.lib.LocalWorker
import com.yjorimhdok.pephan.lib.calcSlotsTotalIncome
import com.yjorimhdok.pephan.lib.getDayName
import com.yjorimhdok.pephan.theme.CN
import kotlin.math.max
import kotlin.math.min

/**
 * Port 1:1 từ các bottom sheets / dialogs của LamCongTotals trong: artifacts/pephan/src/pages/totals.tsx
 */
@Composable
internal fun TotalsLcRankingSheet(
    prefs: SharedPreferences,
    open: Boolean,
    onClose: () -> Unit,
    dateFilter: String,
    onDateFilterChange: (String) -> Unit,
    customDate: String,
    onCustomDateChange: (String) -> Unit,
    showDatePicker: Boolean,
    onShowDatePickerChange: (Boolean) -> Unit,
    rankingData: List<TotalsLamCongRankingItem>,
    t: (String) -> String,
) {
    if (!open) return
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6615171C))
                .clickable(remember { MutableInteractionSource() }, null, onClick = onClose),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .clickable(remember { MutableInteractionSource() }, null, onClick = {})
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 40.dp),
            ) {
                Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(40.dp).height(6.dp).clip(CircleShape).background(CN.well))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(CN.accentSoft), contentAlignment = Alignment.Center) {
                            IcoTrophy(modifier = Modifier.size(16.dp), tint = CN.accent)
                        }
                        Text(
                            text = t("ranking_title"),
                            color = CN.ink,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                        )
                    }
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(CN.well).clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        TotalsXIcon(16.dp, CN.ink)
                    }
                }

                // Segmented date filter
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(CircleShape).background(CN.well).padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            "today" to t("nav_today"),
                            "all" to t("ranking_filter_all"),
                            "custom" to (if (dateFilter == "custom") totalsFormatDateShortYy(customDate) else t("ranking_filter_pick_date")),
                        ).forEach { (key, label) ->
                            val active = dateFilter == key
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .then(if (active) Modifier.shadow(1.dp, CircleShape) else Modifier)
                                    .clip(CircleShape)
                                    .background(if (active) CN.surface else Color.Transparent)
                                    .clickable { onDateFilterChange(key) }
                                    .padding(vertical = 8.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            ) {
                                if (key == "custom") TotalsCalendarIcon(14.dp, if (active) CN.ink else CN.secondary)
                                Text(
                                    text = label,
                                    color = if (active) CN.ink else CN.secondary,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (dateFilter == "custom") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(CN.canvas)
                                .clickable { onShowDatePickerChange(true) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TotalsCalendarIcon(14.dp, CN.accent)
                                Text(t("ranking_filter_view_date"), color = CN.secondary, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(formatDisplayDate(customDate), color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                TotalsChevronRightIcon(14.dp, CN.tertiary)
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (rankingData.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            IcoTrophy(modifier = Modifier.size(40.dp).alpha(0.35f), tint = CN.tertiary)
                            Spacer(Modifier.height(8.dp))
                            Text(t("ranking_no_data"), color = CN.tertiary, fontFamily = CN.fontRounded, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    } else {
                        val maxIncome = rankingData.maxOf { it.income }.coerceAtLeast(1.0)
                        rankingData.forEachIndexed { idx, item ->
                            val pct = ((item.income / maxIncome) * 100f).toFloat().coerceIn(8f, 100f) / 100f
                            val isLeader = idx == 0
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(CN.well)
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isLeader) CN.accent else CN.surface),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            color = if (isLeader) Color.White else CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 12.sp,
                                        )
                                    }
                                    TotalsWorkerFabIcon(prefs = prefs, active = true, size = 32.dp, workerId = item.workerId)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.workerName,
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${item.days} ${t("ranking_days_unit")}",
                                            color = CN.secondary,
                                            fontFamily = CN.fontBody,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                    Text(
                                        text = "${totalsFormatVnd(item.income)} đ",
                                        color = if (isLeader) CN.accent else CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp,
                                    )
                                }
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(CN.surface),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(pct)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(if (isLeader) CN.accent else CN.ink),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    CornerNookDatePicker(
        open = showDatePicker,
        value = customDate,
        onChange = onCustomDateChange,
        onClose = { onShowDatePickerChange(false) },
    )
}

@Composable
internal fun TotalsLcDayDeductSheet(
    prefs: SharedPreferences,
    open: Boolean,
    onClose: () -> Unit,
    workedEntries: List<TotalsAttendanceEntry>,
    adminSalary: Int,
    overtimeRate: Int,
    deductedDayKeys: Set<String>,
    customDayAmounts: Map<String, String>,
    dayDeductTotal: Double,
    onToggleAll: () -> Unit,
    onToggleDay: (String) -> Unit,
    onOpenCustomAmount: (String, String) -> Unit,
    t: (String) -> String,
) {
    if (!open) return
    val sorted = remember(workedEntries) { workedEntries.sortedByDescending { it.date } }
    val allChecked = workedEntries.isNotEmpty() && deductedDayKeys.size == workedEntries.size

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6615171C))
                .clickable(remember { MutableInteractionSource() }, null, onClick = onClose),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .clickable(remember { MutableInteractionSource() }, null, onClick = {})
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 36.dp),
            ) {
                Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(40.dp).height(6.dp).clip(CircleShape).background(CN.well))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(CN.well), contentAlignment = Alignment.Center) {
                            IconLich(modifier = Modifier.size(16.dp), tint = CN.ink)
                        }
                        Text(t("pick_day_deduct_title"), color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 18.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(CN.well).clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        TotalsXIcon(16.dp, CN.ink)
                    }
                }
                Text(
                    text = t("pick_day_deduct_hint"),
                    color = CN.secondary,
                    fontFamily = CN.fontBody,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 42.dp, bottom = 16.dp),
                )

                if (workedEntries.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(CN.canvas).padding(vertical = 36.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).border(2.dp, CN.hairline, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            IconLich(modifier = Modifier.size(24.dp), tint = CN.tertiary)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(t("no_day_deduct_items"), color = CN.secondary, fontFamily = CN.fontRounded, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(CN.canvas)
                            .clickable(onClick = onToggleAll)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (allChecked) CN.ink else CN.surface)
                                    .then(if (!allChecked) Modifier.border(1.5.dp, CN.hairline, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (allChecked) TotalsCheckIcon(12.dp, CN.inkInverse, strokeWidth = 3f)
                            }
                            Text(if (allChecked) t("deselect_all") else t("select_all"), color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Box(Modifier.clip(CircleShape).background(CN.surface).padding(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("${deductedDayKeys.size}/${workedEntries.size}", color = CN.secondary, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f, fill = false).heightIn(max = 256.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        sorted.forEach { e ->
                            val key = e.date
                            val checked = deductedDayKeys.contains(key)
                            val wc = (e.workerCount ?: 1).coerceAtLeast(1)
                            val daySalary = e.adminSalarySnapshot ?: adminSalary.toDouble()
                            val dayOtRate = e.overtimeRateSnapshot ?: overtimeRate.toDouble()
                            val slotsTotal = calcSlotsTotalIncome(prefs, e.date, wc, daySalary, dayOtRate)
                            val fullIncome = if (slotsTotal > 0) slotsTotal else calcDayIncome(daySalary, dayOtRate, e.overtimeHours, e.customHours) * wc
                            val customK = customDayAmounts[key] ?: ""
                            val customNum = customK.trim().toDoubleOrNull()
                            val customAmtVnd = if (customNum != null && customNum > 0) customNum * 1000.0 else null
                            val effectiveDeduct = if (customAmtVnd != null) min(customAmtVnd, fullIncome) else fullIncome
                            val remainingVnd = max(0.0, fullIncome - effectiveDeduct)
                            val isPartial = checked && customAmtVnd != null && customAmtVnd < fullIncome

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (checked) CN.accentSoft else CN.canvas),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleDay(key) }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (checked) CN.accent else CN.surface)
                                            .then(if (!checked) Modifier.border(1.5.dp, CN.hairline, CircleShape) else Modifier),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (checked) TotalsCheckIcon(14.dp, Color.White, strokeWidth = 3f)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(totalsFormatDateDmy(key), color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                        Text(
                                            text = buildString {
                                                append(getDayName(totalsParseIsoDate(key), t))
                                                if (checked) {
                                                    append(" · ")
                                                    if (isPartial) append("${t("custom_amount_taken_label")} ${totalsFormatK(effectiveDeduct)}k")
                                                    else append(t("deduct_taken_full"))
                                                }
                                            },
                                            color = if (checked && isPartial) CN.accent else if (checked) CN.ink else CN.secondary,
                                            fontFamily = CN.fontBody,
                                            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.sp,
                                        )
                                    }
                                    Text(
                                        text = "${totalsFormatVnd(fullIncome)} đ",
                                        color = if (checked) CN.accent else CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp,
                                    )
                                }
                                if (checked) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isPartial) CN.ink else CN.surface)
                                            .clickable { onOpenCustomAmount(key, customK) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                            TotalsPencilIcon(12.dp, if (isPartial) CN.inkInverse else CN.secondary)
                                            Text(
                                                text = if (isPartial) "${t("custom_amount_taken_label")}: ${totalsFormatK(effectiveDeduct)}k" else t("custom_amount_placeholder"),
                                                color = if (isPartial) CN.inkInverse else CN.secondary,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (isPartial) {
                                            Text(
                                                text = "${t("custom_amount_remaining")} ${totalsFormatVnd(remainingVnd)} đ",
                                                color = CN.inkInverse.copy(alpha = 0.85f),
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.cardInkBg)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${t("total_deduct")} (${deductedDayKeys.size} ${t("days_unit")})",
                            color = CN.cardInkMuted,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                        )
                        Text(
                            text = "${totalsFormatVnd(dayDeductTotal)} đ",
                            color = CN.cardInkFg,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(CN.ink)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(t("confirm_deduct"), color = CN.inkInverse, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
internal fun TotalsLcCustomAmountDialog(
    prefs: SharedPreferences,
    dialogKey: String?,
    tempAmount: String,
    onTempAmountChange: (String) -> Unit,
    workedEntries: List<TotalsAttendanceEntry>,
    adminSalary: Int,
    overtimeRate: Int,
    onDismiss: () -> Unit,
    onClear: (String) -> Unit,
    onSave: (String, Double?) -> Unit,
    t: (String) -> String,
) {
    if (dialogKey == null) return
    val e = workedEntries.find { it.date == dialogKey } ?: return
    val wc = (e.workerCount ?: 1).coerceAtLeast(1)
    val daySalary = e.adminSalarySnapshot ?: adminSalary.toDouble()
    val dayOtRate = e.overtimeRateSnapshot ?: overtimeRate.toDouble()
    val st = calcSlotsTotalIncome(prefs, e.date, wc, daySalary, dayOtRate)
    val maxInc = if (st > 0) st else calcDayIncome(daySalary, dayOtRate, e.overtimeHours, e.customHours) * wc
    val tempNum = tempAmount.trim().toDoubleOrNull()
    val tempVnd = if (tempNum != null) tempNum * 1000.0 else null
    val tempEff = if (tempVnd != null) min(tempVnd, maxInc) else maxInc
    val tempRem = maxInc - tempEff

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.48f))
                .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 384.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(CN.surface)
                    .clickable(remember { MutableInteractionSource() }, null, onClick = {})
                    .padding(20.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CN.well),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoDollar(size = 18.dp, tint = CN.ink)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("custom_amount_dialog_title"),
                                color = CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                lineHeight = 20.sp,
                                letterSpacing = (-0.3).sp,
                            )
                            Text(
                                text = totalsFormatDateDmy(dialogKey),
                                color = CN.secondary,
                                fontFamily = CN.fontBody,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        TotalsXIcon(15.dp, CN.ink)
                    }
                }

                // Full day income card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(CN.canvas)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = t("full_day_income"),
                        color = CN.secondary,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                    )
                    Text(
                        text = "${totalsFormatVnd(maxInc)} đ",
                        color = CN.ink,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }

                // Amount input well
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(CN.canvas)
                        .border(
                            width = 1.5.dp,
                            color = if (tempAmount.isNotEmpty()) CN.ink else CN.hairline,
                            shape = RoundedCornerShape(22.dp),
                        )
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicTextField(
                        value = tempAmount,
                        onValueChange = { onTempAmountChange(it.filter { c -> c.isDigit() || c == '.' }) },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = CN.ink,
                            fontFamily = CN.fontRounded,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            fontFeatureSettings = "tnum",
                        ),
                        cursorBrush = SolidColor(CN.accent),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (tempAmount.isEmpty()) {
                                    Text(
                                        text = "0",
                                        color = CN.tertiary,
                                        fontFamily = CN.fontRounded,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Black,
                                        textAlign = TextAlign.Center,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    )
                    Text(
                        text = "k",
                        color = if (tempAmount.isNotEmpty()) CN.accent else CN.tertiary,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }

                Text(
                    text = t("custom_amount_unit_hint"),
                    color = CN.secondary,
                    fontFamily = CN.fontBody,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 14.dp),
                )

                // Remaining summary pill
                if (tempVnd != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(CN.accentSoft)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = t("custom_amount_remaining_label"),
                            color = CN.accent,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                        )
                        Text(
                            text = "${totalsFormatVnd(tempRem)} đ",
                            color = CN.accent,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable { onClear(dialogKey) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = t("custom_amount_clear"),
                            color = CN.ink,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(CN.ink)
                            .clickable {
                                val parsed = tempAmount.trim().toDoubleOrNull()
                                val valid = if (parsed == null || parsed <= 0 || parsed * 1000.0 >= maxInc) null else parsed
                                onSave(dialogKey, valid)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = t("action_save"),
                            color = CN.inkInverse,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TotalsLcHistorySheet(
    open: Boolean,
    onClose: () -> Unit,
    items: List<TotalsDeductedDayItem>,
    dayDeductTotal: Double,
    t: (String) -> String,
) {
    if (!open) return
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6615171C))
                .clickable(remember { MutableInteractionSource() }, null, onClick = onClose),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .clickable(remember { MutableInteractionSource() }, null, onClick = {})
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 36.dp),
            ) {
                Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(40.dp).height(6.dp).clip(CircleShape).background(CN.well))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(CN.well), contentAlignment = Alignment.Center) {
                            IconLich(modifier = Modifier.size(16.dp), tint = CN.ink)
                        }
                        Text(t("deducted_days_header"), color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 18.5.sp)
                    }
                    Box(Modifier.size(36.dp).clip(CircleShape).background(CN.well).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                        TotalsXIcon(16.dp, CN.ink)
                    }
                }
                if (items.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(CN.canvas).padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).border(2.dp, CN.hairline, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                            IconLich(modifier = Modifier.size(24.dp), tint = CN.tertiary)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(t("no_day_deduct_items"), color = CN.secondary, fontFamily = CN.fontRounded, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items.forEach { item ->
                            val hasCustom = item.income < item.originalIncome
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CN.canvas).padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(CN.accent))
                                    Column {
                                        Text(item.label, color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                        Text(t("badge_lam_ngay"), color = CN.secondary, fontSize = 11.5.sp)
                                        if (hasCustom) {
                                            Text("${t("deducted_original")}: ${totalsFormatVnd(item.originalIncome)} đ", color = CN.tertiary, fontSize = 11.sp)
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("-${totalsFormatVnd(item.income)} đ", color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                                    if (hasCustom) {
                                        Text("${t("deducted_remaining")}: ${totalsFormatVnd(item.originalIncome - item.income)} đ", color = CN.secondary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(22.dp)).background(CN.cardInkBg).padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${t("total_deduct")} (${items.size} ${t("days_unit")})", color = CN.cardInkMuted, fontFamily = CN.fontRounded, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("-${totalsFormatVnd(dayDeductTotal)} đ", color = CN.cardInkFg, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TotalsLcPrintSheet(
    prefs: SharedPreferences,
    open: Boolean,
    onClose: () -> Unit,
    workers: List<LocalWorker>,
    gardenOwners: List<LocalGardenOwner>,
    printWorkerId: Int?,
    printOwnerId: Int?,
    showWorkerPicker: Boolean,
    showOwnerPicker: Boolean,
    onToggleWorkerPicker: () -> Unit,
    onToggleOwnerPicker: () -> Unit,
    onSelectWorker: (Int?) -> Unit,
    onSelectOwner: (Int?) -> Unit,
    getWorkerName: (Int?) -> String,
    getOwnerName: (Int?) -> String,
    workedDaysCount: Int,
    totalOtHours: Double,
    adminSalary: Int,
    overtimeRate: Int,
    advancesTotal: Double,
    netIncome: Double,
    onPrint: () -> Unit,
    t: (String) -> String,
) {
    if (!open) return
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6615171C))
                .clickable(remember { MutableInteractionSource() }, null, onClick = onClose),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(CN.surface)
                    .clickable(remember { MutableInteractionSource() }, null, onClick = {})
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 36.dp),
            ) {
                Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(40.dp).height(6.dp).clip(CircleShape).background(CN.well))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(CN.well), contentAlignment = Alignment.Center) {
                            IcoPrint(modifier = Modifier.size(16.dp), tint = CN.ink)
                        }
                        Text(t("summary_title"), color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 18.5.sp)
                    }
                    Box(Modifier.size(36.dp).clip(CircleShape).background(CN.well).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                        TotalsXIcon(16.dp, CN.ink)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Worker picker
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val wRot by animateFloatAsState(if (showWorkerPicker) 90f else 0f, label = "lcwRot")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (showWorkerPicker) CN.well else CN.canvas)
                                .clickable(onClick = onToggleWorkerPicker)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            WorkerAvatarIcon(prefs = prefs, size = 34.dp, workerId = printWorkerId)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(t("worker_picker"), color = CN.secondary, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                                Text(getWorkerName(printWorkerId), color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TotalsChevronRightIcon(16.dp, CN.tertiary, modifier = Modifier.rotate(wRot))
                        }
                        AnimatedVisibility(visible = showWorkerPicker) {
                            Column(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 160.dp).verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (printWorkerId == null) CN.ink else CN.canvas)
                                        .clickable { onSelectWorker(null) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(t("not_selected"), color = if (printWorkerId == null) CN.inkInverse else CN.secondary, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    if (printWorkerId == null) TotalsCheckIcon(16.dp, CN.inkInverse, 2.8f)
                                }
                                workers.forEach { w ->
                                    val active = printWorkerId == w.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (active) CN.ink else CN.canvas)
                                            .clickable { onSelectWorker(w.id) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        WorkerAvatarIcon(prefs = prefs, size = 26.dp, inverted = active, workerId = w.id)
                                        Text(w.name, color = if (active) CN.inkInverse else CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (active) TotalsCheckIcon(16.dp, CN.inkInverse, 2.8f)
                                    }
                                }
                            }
                        }

                        // Owner picker
                        val oRot by animateFloatAsState(if (showOwnerPicker) 90f else 0f, label = "lcoRot")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (showOwnerPicker) CN.well else CN.canvas)
                                .clickable(onClick = onToggleOwnerPicker)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OwnerAvatarIcon(prefs = prefs, size = 34.dp, onWell = showOwnerPicker, ownerId = printOwnerId)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(t("owner_picker"), color = CN.secondary, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                                Text(getOwnerName(printOwnerId), color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TotalsChevronRightIcon(16.dp, CN.tertiary, modifier = Modifier.rotate(oRot))
                        }
                        AnimatedVisibility(visible = showOwnerPicker) {
                            Column(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 160.dp).verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (printOwnerId == null) CN.ink else CN.canvas)
                                        .clickable { onSelectOwner(null) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(t("not_selected"), color = if (printOwnerId == null) CN.inkInverse else CN.secondary, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    if (printOwnerId == null) TotalsCheckIcon(16.dp, CN.inkInverse, 2.8f)
                                }
                                gardenOwners.forEach { g ->
                                    val active = printOwnerId == g.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (active) CN.ink else CN.canvas)
                                            .clickable { onSelectOwner(g.id) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        OwnerAvatarIcon(prefs = prefs, size = 26.dp, onWell = active, ownerId = g.id)
                                        Text(g.name, color = if (active) CN.inkInverse else CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (active) TotalsCheckIcon(16.dp, CN.inkInverse, 2.8f)
                                    }
                                }
                            }
                        }
                    }

                    // Summary breakdown box
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(CN.canvas).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t("print_days_label"), color = CN.secondary, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                            Text("$workedDaysCount ${t("days_unit")}", color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t("print_ot_label"), color = CN.secondary, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                            Text("${totalsFormatNumCompact(totalOtHours)}h", color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${t("print_salary_label")} (${adminSalary}k/${t("days_unit")})", color = CN.secondary, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                            Text("${totalsFormatVnd(workedDaysCount * adminSalary * 1000.0)} đ", color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${t("print_ot_pay_label")} (${overtimeRate}k/h)", color = CN.secondary, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                            Text("${totalsFormatVnd(totalOtHours * overtimeRate * 1000.0)} đ", color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                        if (advancesTotal > 0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(t("deduct_row_label"), color = CN.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                Text("-${totalsFormatVnd(advancesTotal)} đ", color = CN.accent, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CN.cardInkBg).padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(t("print_total_label"), color = CN.cardInkMuted, fontFamily = CN.fontRounded, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        Text("${totalsFormatVnd(netIncome)} đ", color = CN.cardInkFg, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 18.5.sp)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(CN.ink)
                        .clickable(onClick = onPrint),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    IcoPrint(modifier = Modifier.size(16.dp), tint = CN.inkInverse)
                    Text(t("print_slip_btn"), color = CN.inkInverse, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }
        }
    }
}
