package com.yjorimhdok.pephan.pages.totals

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.components.icons.IcoBox
import com.yjorimhdok.pephan.components.icons.IcoCheck
import com.yjorimhdok.pephan.components.icons.IcoDockClock
import com.yjorimhdok.pephan.components.icons.IcoDollar
import com.yjorimhdok.pephan.components.icons.IcoPrint
import com.yjorimhdok.pephan.components.icons.IcoSua
import com.yjorimhdok.pephan.components.icons.IcoTrophy
import com.yjorimhdok.pephan.components.icons.IconKhoan
import com.yjorimhdok.pephan.components.icons.IconLich
import com.yjorimhdok.pephan.components.ui.CornerNookDatePicker
import com.yjorimhdok.pephan.components.ui.formatDisplayDate
import com.yjorimhdok.pephan.hooks.DayRecord
import com.yjorimhdok.pephan.hooks.calcDayIncome
import com.yjorimhdok.pephan.lib.LocalGardenOwner
import com.yjorimhdok.pephan.lib.LocalRecord
import com.yjorimhdok.pephan.lib.LocalWorker
import com.yjorimhdok.pephan.lib.calcSlotsTotalIncome
import com.yjorimhdok.pephan.lib.getSlotBreakdown
import com.yjorimhdok.pephan.theme.CN
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Port 1:1 các bottom sheets & dialogs của HaiKhoanTotals từ artifacts/pephan/src/pages/totals.tsx:
 * - TotalsHkHistorySheet (lines 4570–4683)
 * - TotalsHkRankingSheet (lines 4704–4898)
 * - TotalsHkDayDeductSheet + TotalsHkCustomAmountDialog (lines 5540–5928)
 * - TotalsHkPrintSheet (lines 6475–6806)
 */

@Composable
internal fun TotalsHkHistorySheet(
    open: Boolean,
    onClose: () -> Unit,
    isCustomJob: Boolean,
    deductedDayItems: List<TotalsDeductedDayItem>,
    dayDeductTotal: Double,
    t: (String) -> String,
) {
    if (!open) return
    val tabularStyle = TextStyle(fontFeatureSettings = "tnum")

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6615171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = open,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 448.dp)
                        .heightIn(max = 680.dp)
                        .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                        .background(CN.surface)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 36.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(modifier = Modifier.width(40.dp).height(6.dp).clip(CircleShape).background(CN.well))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp).clip(CircleShape).background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                IconLich(size = 16.dp, tint = CN.ink)
                            }
                            Text(
                                text = t("deducted_days_header"),
                                color = CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.5.sp,
                                letterSpacing = (-0.28).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable { onClose() },
                            contentAlignment = Alignment.Center,
                        ) {
                            TotalsXIcon(size = 16.dp, color = CN.ink, strokeWidth = 2.4f)
                        }
                    }

                    if (deductedDayItems.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(CN.canvas)
                                .padding(horizontal = 16.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(2.dp, CN.hairline, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                IconLich(size = 24.dp, tint = CN.tertiary)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = t("no_day_deduct_items"),
                                color = CN.secondary,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            deductedDayItems.forEach { item ->
                                val hasCustom = item.income < item.originalIncome
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(CN.canvas)
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier.size(8.dp).clip(CircleShape).background(CN.accent),
                                        )
                                        Column {
                                            Text(
                                                text = item.label,
                                                color = CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.5.sp,
                                                style = tabularStyle,
                                            )
                                            Text(
                                                text = if (item.isNgay) {
                                                    if (isCustomJob) t("badge_lam_ngay") else t("badge_hai_ngay")
                                                } else {
                                                    if (isCustomJob) t("badge_lam_khoan") else t("badge_hai_khoan")
                                                },
                                                color = CN.secondary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                            )
                                            if (hasCustom) {
                                                Text(
                                                    text = "${t("deducted_original")}: ${totalsFormatVnd(item.originalIncome)} đ",
                                                    color = CN.tertiary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    style = tabularStyle,
                                                )
                                            }
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "-${totalsFormatVnd(item.income)} đ",
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.5.sp,
                                            style = tabularStyle,
                                        )
                                        if (hasCustom) {
                                            Text(
                                                text = "${t("deducted_remaining")}: ${totalsFormatVnd(item.originalIncome - item.income)} đ",
                                                color = CN.secondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                style = tabularStyle,
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(CN.cardInkBg)
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${t("total_deduct")} (${deductedDayItems.size} ${t("days_unit")})",
                                    color = CN.cardInkMuted,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                )
                                Text(
                                    text = "-${totalsFormatVnd(dayDeductTotal)} đ",
                                    color = CN.cardInkFg,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    style = tabularStyle,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TotalsHkRankingSheet(
    prefs: SharedPreferences,
    open: Boolean,
    onClose: () -> Unit,
    isCustomJob: Boolean,
    calcType: String?,
    gardenOwners: List<LocalGardenOwner>,
    rankingJobFilter: String,
    onChangeJobFilter: (String) -> Unit,
    rankingOwnerId: Int?,
    onChangeOwnerId: (Int?) -> Unit,
    rankingDateFilter: String,
    onChangeDateFilter: (String) -> Unit,
    rankingCustomDate: String,
    onChangeCustomDate: (String) -> Unit,
    showRankingDatePicker: Boolean,
    onToggleRankingDatePicker: (Boolean) -> Unit,
    rankingData: List<TotalsRankingItem>,
    t: (String) -> String,
) {
    if (!open) return
    val tabularStyle = TextStyle(fontFeatureSettings = "tnum")

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = open,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 448.dp)
                        .heightIn(max = 680.dp)
                        .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                        .background(CN.surface)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 40.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IcoTrophy(size = 20.dp, tint = Color(0xFFF59E0B))
                            Text(
                                text = t("ranking_title"),
                                color = CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable { onClose() },
                            contentAlignment = Alignment.Center,
                        ) {
                            TotalsXIcon(size = 16.dp, color = CN.text)
                        }
                    }

                    if (!isCustomJob) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("hai_ca_phe", "hai_tieu").forEach { jt ->
                                val active = rankingJobFilter == jt
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (active) CN.ink else CN.well)
                                        .clickable { onChangeJobFilter(jt) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (jt == "hai_ca_phe") t("ranking_job_ca_phe") else t("ranking_job_tieu"),
                                        color = if (active) CN.surface else CN.secondary,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    }

                    if (rankingJobFilter != "lam_cong") {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val allActive = rankingOwnerId == null
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (allActive) CN.ink else CN.well)
                                    .clickable { onChangeOwnerId(null) }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = t("ranking_all_owners"),
                                    color = if (allActive) CN.surface else CN.secondary,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                )
                            }
                            gardenOwners.forEach { g ->
                                val active = rankingOwnerId == g.id
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) CN.ink else CN.well)
                                        .clickable { onChangeOwnerId(g.id) }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = g.name,
                                        color = if (active) CN.surface else CN.secondary,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(CN.well)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                "today" to t("nav_today"),
                                "all" to t("ranking_filter_all"),
                                "custom" to (if (rankingDateFilter == "custom" && rankingCustomDate.isNotEmpty()) {
                                    totalsFormatDateShortYy(rankingCustomDate)
                                } else t("ranking_filter_pick_date")),
                            ).forEach { (key, label) ->
                                val active = rankingDateFilter == key
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(if (active) Modifier.shadow(1.dp, CircleShape) else Modifier)
                                        .clip(CircleShape)
                                        .background(if (active) CN.surface else Color.Transparent)
                                        .clickable { onChangeDateFilter(key) }
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    if (key == "custom") {
                                        TotalsCalendarIcon(
                                            size = 14.dp,
                                            color = if (active) CN.ink else CN.secondary,
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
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

                        if (rankingDateFilter == "custom") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(CN.canvas)
                                    .clickable { onToggleRankingDatePicker(true) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    TotalsCalendarIcon(size = 14.dp, color = CN.accent)
                                    Text(
                                        text = t("ranking_filter_view_date"),
                                        color = CN.secondary,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = formatDisplayDate(rankingCustomDate),
                                        color = CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        style = tabularStyle,
                                    )
                                    TotalsChevronRightIcon(size = 14.dp, color = CN.tertiary)
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (rankingData.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(modifier = Modifier.alpha(0.4f)) {
                                    IcoTrophy(size = 40.dp, tint = CN.tertiary)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = t("ranking_no_data"),
                                    color = CN.tertiary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                )
                            }
                        } else {
                            val maxKg = max(rankingData.maxOfOrNull { it.totalKg } ?: 1.0, 1.0)
                            val unit = when {
                                rankingJobFilter == "lam_cong" -> t("ranking_days_unit")
                                totalsIsHoLike(calcType) -> totalsGetHoLikeUnit(calcType, t)
                                calcType == "sao_hecta" -> t("sao_unit")
                                else -> "kg"
                            }
                            rankingData.forEachIndexed { idx, item ->
                                val pct = max(8, ((item.totalKg / maxKg) * 100.0).roundToInt()).coerceAtMost(100)
                                val isLeader = idx == 0
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(CN.well)
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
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
                                                color = if (isLeader) CN.surface else CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 12.sp,
                                                style = tabularStyle,
                                            )
                                        }
                                        TotalsWorkerFabIcon(prefs = prefs, active = true, size = 32.dp, workerId = item.workerId)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.workerName,
                                                color = CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${totalsFormatNumCompact(item.totalKg)} $unit",
                                                color = CN.secondary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                style = tabularStyle,
                                            )
                                        }
                                        if (item.income != null && item.income > 0.0) {
                                            Text(
                                                text = "${totalsFormatVnd(item.income)} đ",
                                                color = CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 14.sp,
                                                style = tabularStyle,
                                            )
                                        } else {
                                            Text(
                                                text = t("ranking_no_price"),
                                                color = CN.tertiary,
                                                fontSize = 12.sp,
                                                fontStyle = FontStyle.Italic,
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(CircleShape)
                                            .background(CN.surface),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(pct / 100f)
                                                .height(10.dp)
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
    }

    CornerNookDatePicker(
        open = showRankingDatePicker,
        value = rankingCustomDate,
        onChange = { ymd -> onChangeCustomDate(ymd) },
        onClose = { onToggleRankingDatePicker(false) },
    )
}

@Composable
internal fun TotalsHkDayDeductSheet(
    open: Boolean,
    onClose: () -> Unit,
    isCustomJob: Boolean,
    allDayItems: List<TotalsDayDialogItem>,
    deductedDayKeys: Set<String>,
    deductedSecondaryKeys: Set<String>,
    deductedOvertimeKeys: Set<String>,
    customDayAmounts: Map<String, String>,
    onToggleDay: (String) -> Unit,
    onToggleSecondary: (String) -> Unit,
    onToggleOt: (String) -> Unit,
    onToggleAll: () -> Unit,
    onOpenCustomAmount: (String, String) -> Unit,
    t: (String) -> String,
) {
    if (!open) return
    val tabularStyle = TextStyle(fontFeatureSettings = "tnum")

    val selectedDayTotal = allDayItems.sumOf { item ->
        if (!deductedDayKeys.contains(item.key)) return@sumOf 0.0
        val computed = item.baseIncome +
            (if (deductedSecondaryKeys.contains(item.key)) item.secIncome else 0.0) +
            (if (deductedOvertimeKeys.contains(item.key)) item.overtimeIncome else 0.0)
        val customK = customDayAmounts[item.key]
        val parsed = customK?.trim()?.toDoubleOrNull()
        if (parsed != null && parsed > 0.0) min(parsed * 1000.0, computed) else computed
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6615171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = open,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 448.dp)
                        .heightIn(max = 700.dp)
                        .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                        .background(CN.surface)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 36.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(modifier = Modifier.width(40.dp).height(6.dp).clip(CircleShape).background(CN.well))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp).clip(CircleShape).background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                IconLich(size = 16.dp, tint = CN.ink)
                            }
                            Text(
                                text = t("pick_day_deduct_title"),
                                color = CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.5.sp,
                                letterSpacing = (-0.28).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable { onClose() },
                            contentAlignment = Alignment.Center,
                        ) {
                            TotalsXIcon(size = 16.dp, color = CN.ink, strokeWidth = 2.4f)
                        }
                    }
                    Text(
                        text = t("pick_day_deduct_hint"),
                        color = CN.secondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 42.dp, bottom = 16.dp),
                    )

                    if (allDayItems.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(CN.canvas)
                                .padding(horizontal = 16.dp, vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(2.dp, CN.hairline, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                IconLich(size = 24.dp, tint = CN.tertiary)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = t("no_day_deduct_items"),
                                color = CN.secondary,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                            )
                        }
                    } else {
                        val allChecked = deductedDayKeys.size == allDayItems.size
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(CN.canvas)
                                .clickable { onToggleAll() }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (allChecked) CN.ink else CN.surface)
                                        .then(
                                            if (!allChecked) Modifier.border(1.5.dp, CN.hairline, CircleShape) else Modifier
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (allChecked) TotalsCheckIcon(size = 12.dp, color = CN.inkInverse, strokeWidth = 3f)
                                }
                                Text(
                                    text = if (allChecked) t("deselect_all") else t("select_all"),
                                    color = CN.ink,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CN.surface)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "${deductedDayKeys.size}/${allDayItems.size}",
                                    color = CN.secondary,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    style = tabularStyle,
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            allDayItems.forEach { item ->
                                val checked = deductedDayKeys.contains(item.key)
                                val secChecked = deductedSecondaryKeys.contains(item.key)
                                val otChecked = deductedOvertimeKeys.contains(item.key)
                                val displayInc = item.baseIncome +
                                    (if (secChecked) item.secIncome else 0.0) +
                                    (if (otChecked) item.overtimeIncome else 0.0)
                                val customK = customDayAmounts[item.key].orEmpty()
                                val customAmtVnd = customK.trim().toDoubleOrNull()?.let { it * 1000.0 }
                                val effectiveDeduct = if (customAmtVnd != null) min(customAmtVnd, displayInc) else displayInc
                                val remainingVnd = max(0.0, displayInc - effectiveDeduct)

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(if (checked) CN.well else CN.canvas)
                                        .then(
                                            if (checked) Modifier.border(1.5.dp, CN.accent.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                                            else Modifier.border(1.dp, CN.hairline.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onToggleDay(item.key) }
                                            .padding(horizontal = 14.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(if (checked) CN.accent else CN.surface)
                                                .then(
                                                    if (!checked) Modifier.border(1.5.dp, CN.hairline, CircleShape) else Modifier
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (checked) IcoCheck(size = 14.dp, tint = Color.White)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = item.label,
                                                    color = CN.ink,
                                                    fontFamily = CN.fontRounded,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 14.5.sp,
                                                    style = tabularStyle,
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (checked) CN.accentSoft else CN.surface)
                                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    if (item.isNgay) {
                                                        IconLich(size = 10.dp, tint = if (checked) CN.accent else CN.secondary)
                                                    } else {
                                                        IconKhoan(size = 10.dp, tint = if (checked) CN.accent else CN.secondary)
                                                    }
                                                    Text(
                                                        text = if (item.isNgay) {
                                                            if (isCustomJob) t("badge_lam_ngay") else t("badge_hai_ngay")
                                                        } else {
                                                            if (isCustomJob) t("badge_lam_khoan") else t("badge_hai_khoan")
                                                        },
                                                        color = if (checked) CN.accent else CN.secondary,
                                                        fontFamily = CN.fontRounded,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.5.sp,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = item.dayName,
                                                color = CN.secondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(top = 1.dp),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (checked) CN.accent else Color.Transparent)
                                                .padding(
                                                    horizontal = if (checked) 10.dp else 0.dp,
                                                    vertical = if (checked) 4.dp else 0.dp,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "${totalsFormatVnd(displayInc)} đ",
                                                color = if (checked) Color.White else CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = if (checked) 13.sp else 14.5.sp,
                                                style = tabularStyle,
                                            )
                                        }
                                    }

                                    if (checked) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            if (item.secIncome > 0.0) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(if (secChecked) CN.accentSoft else CN.surface)
                                                        .then(
                                                            if (secChecked) Modifier.border(1.dp, CN.accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                                            else Modifier.border(1.dp, CN.hairline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                                        )
                                                        .clickable { onToggleSecondary(item.key) }
                                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .clip(CircleShape)
                                                            .background(if (secChecked) CN.accent else CN.well)
                                                            .then(
                                                                if (!secChecked) Modifier.border(1.2.dp, CN.hairline, CircleShape) else Modifier
                                                            ),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        if (secChecked) IcoCheck(size = 11.dp, tint = Color.White)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(if (secChecked) CN.surface else CN.well),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        IcoBox(size = 13.dp, tint = if (secChecked) CN.accent else CN.secondary)
                                                    }
                                                    Text(
                                                        text = t("secondary_job_label"),
                                                        color = if (secChecked) CN.ink else CN.secondary,
                                                        fontFamily = CN.fontRounded,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.5.sp,
                                                        modifier = Modifier.weight(1f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = "+${totalsFormatVnd(item.secIncome)} đ",
                                                        color = if (secChecked) CN.accent else CN.ink,
                                                        fontFamily = CN.fontRounded,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.5.sp,
                                                        style = tabularStyle,
                                                    )
                                                }
                                            }
                                            if (item.overtimeIncome > 0.0) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(if (otChecked) CN.accentSoft else CN.surface)
                                                        .then(
                                                            if (otChecked) Modifier.border(1.dp, CN.accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                                            else Modifier.border(1.dp, CN.hairline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                                        )
                                                        .clickable { onToggleOt(item.key) }
                                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .clip(CircleShape)
                                                            .background(if (otChecked) CN.accent else CN.well)
                                                            .then(
                                                                if (!otChecked) Modifier.border(1.2.dp, CN.hairline, CircleShape) else Modifier
                                                            ),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        if (otChecked) IcoCheck(size = 11.dp, tint = Color.White)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(if (otChecked) CN.surface else CN.well),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        IcoDockClock(size = 13.dp, tint = if (otChecked) CN.accent else CN.secondary)
                                                    }
                                                    Text(
                                                        text = "${t("overtime_btn")} (${totalsFormatNumCompact(item.overtimeHours)}h × ${totalsFormatNumCompact(item.otRate)}k)",
                                                        color = if (otChecked) CN.ink else CN.secondary,
                                                        fontFamily = CN.fontRounded,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        modifier = Modifier.weight(1f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = "+${totalsFormatVnd(item.overtimeIncome)} đ",
                                                        color = if (otChecked) CN.accent else CN.ink,
                                                        fontFamily = CN.fontRounded,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.5.sp,
                                                        style = tabularStyle,
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(if (customAmtVnd != null) CN.accentSoft else CN.surface)
                                                    .then(
                                                        if (customAmtVnd != null) Modifier.border(1.dp, CN.accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                                        else Modifier.border(1.dp, CN.hairline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                                    )
                                                    .clickable { onOpenCustomAmount(item.key, customK) }
                                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(if (customAmtVnd != null) CN.surface else CN.well),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    if (customAmtVnd != null) {
                                                        IcoDollar(size = 13.dp, tint = CN.accent)
                                                    } else {
                                                        IcoSua(size = 12.dp, tint = CN.secondary)
                                                    }
                                                }
                                                Text(
                                                    text = if (customAmtVnd != null) {
                                                        "${t("custom_amount_taken_label")}: ${customK}k"
                                                    } else t("custom_amount_placeholder"),
                                                    color = if (customAmtVnd != null) CN.ink else CN.secondary,
                                                    fontFamily = CN.fontRounded,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (customAmtVnd != null) {
                                                    Text(
                                                        text = "${t("custom_amount_remaining")} ${totalsFormatVnd(remainingVnd)} đ",
                                                        color = CN.accent,
                                                        fontFamily = CN.fontRounded,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp,
                                                        style = tabularStyle,
                                                    )
                                                }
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
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${totalsFormatVnd(selectedDayTotal)} đ",
                                color = CN.cardInkFg,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                style = tabularStyle,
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
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = t("confirm_deduct"),
                            color = CN.inkInverse,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TotalsHkCustomAmountDialog(
    item: TotalsDayDialogItem?,
    secChecked: Boolean,
    otChecked: Boolean,
    tempAmount: String,
    hasExisting: Boolean,
    onChangeAmount: (String) -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onConfirm: () -> Unit,
    t: (String) -> String,
) {
    if (item == null) return
    val maxInc = item.baseIncome +
        (if (secChecked) item.secIncome else 0.0) +
        (if (otChecked) item.overtimeIncome else 0.0)
    val tempVnd = tempAmount.trim().toDoubleOrNull()?.let { it * 1000.0 }
    val tempEffective = if (tempVnd != null) min(tempVnd, maxInc) else maxInc
    val tempRemaining = max(0.0, maxInc - tempEffective)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x80000000))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .widthIn(max = 384.dp)
                    .shadow(24.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(24.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("custom_amount_dialog_title"),
                            color = Color(0xFF1F2937),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        )
                        Text(
                            text = "${item.label} · ${item.dayName}",
                            color = Color(0xFF9CA3AF),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center,
                    ) {
                        TotalsXIcon(size = 16.dp, color = Color(0xFF9CA3AF))
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(CN.well)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = t("custom_amount_day_total"),
                        color = Color(0xFF0284C7),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "${totalsFormatVnd(maxInc)} đ",
                        color = Color(0xFF0369A1),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF9FAFB))
                        .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = t("custom_amount_taken_label"),
                        color = Color(0xFF6B7280),
                        fontSize = 14.sp,
                    )
                    BasicTextField(
                        value = tempAmount,
                        onValueChange = onChangeAmount,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            color = Color(0xFF0369A1),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        ),
                        cursorBrush = SolidColor(Color(0xFF0369A1)),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.Center) {
                                if (tempAmount.isEmpty()) {
                                    Text(
                                        text = String.format("%.1f", maxInc / 1000.0),
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    Text(
                        text = "k",
                        color = Color(0xFF6B7280),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (tempVnd != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFECFDF5))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = t("custom_amount_remaining_label"),
                            color = Color(0xFF059669),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "${totalsFormatVnd(tempRemaining)} đ",
                            color = Color(0xFF047857),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (hasExisting) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp))
                                .clickable { onDelete() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(t("delete_btn"), color = Color(0xFF6B7280), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(t("cancel_btn"), color = Color(0xFF6B7280), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(2f)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(CN.ink)
                            .clickable { onConfirm() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(t("confirm_btn"), color = CN.surface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TotalsHkPrintSheet(
    prefs: SharedPreferences,
    open: Boolean,
    onClose: () -> Unit,
    isCustomJob: Boolean,
    calcType: String?,
    workers: List<LocalWorker>,
    gardenOwners: List<LocalGardenOwner>,
    printWorkerId: Int?,
    printOwnerId: Int?,
    onSelectWorker: (Int) -> Unit,
    onSelectOwner: (Int) -> Unit,
    showWorkerPicker: Boolean,
    showOwnerPicker: Boolean,
    onToggleWorkerPicker: () -> Unit,
    onToggleOwnerPicker: () -> Unit,
    getWorkerName: (Int?) -> String,
    getOwnerName: (Int?) -> String,
    sortedRecords: List<LocalRecord>,
    grandTotal: Double,
    grandTotalBags: Double,
    kgPriceDisplay: String,
    grossKhoanIncome: Double,
    ngayWorkedEntries: List<Pair<String, DayRecord>>,
    ngayTotalIncome: Double,
    adminSalary: Int,
    overtimeRate: Int,
    advancesTotal: Double,
    netIncome: Double,
    onPrint: () -> Unit,
    t: (String) -> String,
) {
    if (!open) return
    val tabularStyle = TextStyle(fontFeatureSettings = "tnum")

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6615171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = open,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 448.dp)
                        .heightIn(max = 760.dp)
                        .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                        .background(CN.surface)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 36.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(modifier = Modifier.width(40.dp).height(6.dp).clip(CircleShape).background(CN.well))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp).clip(CircleShape).background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                IcoPrint(size = 16.dp, tint = CN.ink)
                            }
                            Text(
                                text = t("summary_title"),
                                color = CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.5.sp,
                                letterSpacing = (-0.28).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable { onClose() },
                            contentAlignment = Alignment.Center,
                        ) {
                            TotalsXIcon(size = 16.dp, color = CN.ink, strokeWidth = 2.4f)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Pickers
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (showWorkerPicker) CN.well else CN.canvas)
                                    .clickable { onToggleWorkerPicker() }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TotalsWorkerFabIcon(prefs = prefs, active = true, size = 34.dp, workerId = printWorkerId)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            totalsIsHoLike(calcType) -> t("doi_label")
                                            calcType == "sao_hecta" -> t("doi_lam_label")
                                            else -> t(if (isCustomJob) "worker_label_khoan" else "worker_label")
                                        },
                                        color = CN.secondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = getWorkerName(printWorkerId),
                                        color = CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TotalsChevronRightIcon(
                                    size = 16.dp,
                                    color = CN.tertiary,
                                    modifier = Modifier.rotate(if (showWorkerPicker) 90f else 0f),
                                )
                            }
                            AnimatedVisibility(visible = showWorkerPicker) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 160.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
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
                                            TotalsWorkerFabIcon(prefs = prefs, active = !active, size = 26.dp, workerId = w.id)
                                            Text(
                                                text = w.name,
                                                color = if (active) CN.inkInverse else CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (active) TotalsCheckIcon(size = 16.dp, color = CN.inkInverse, strokeWidth = 2.8f)
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (showOwnerPicker) CN.well else CN.canvas)
                                    .clickable { onToggleOwnerPicker() }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TotalsOwnerFabIcon(prefs = prefs, active = true, size = 34.dp, ownerId = printOwnerId, onWell = showOwnerPicker)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            totalsIsHoLike(calcType) -> t("garden_label_lc")
                                            calcType == "sao_hecta" -> t("lc_owner_fallback")
                                            else -> t("garden_label")
                                        },
                                        color = CN.secondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = getOwnerName(printOwnerId),
                                        color = CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TotalsChevronRightIcon(
                                    size = 16.dp,
                                    color = CN.tertiary,
                                    modifier = Modifier.rotate(if (showOwnerPicker) 90f else 0f),
                                )
                            }
                            AnimatedVisibility(visible = showOwnerPicker) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 160.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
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
                                            TotalsOwnerFabIcon(prefs = prefs, active = true, size = 26.dp, ownerId = g.id, onWell = active)
                                            Text(
                                                text = g.name,
                                                color = if (active) CN.inkInverse else CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (active) TotalsCheckIcon(size = 16.dp, color = CN.inkInverse, strokeWidth = 2.8f)
                                        }
                                    }
                                }
                            }
                        }

                        // Preview summary card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(CN.canvas)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (isCustomJob) t("print_days_label") else t("badge_hai_khoan"), color = CN.secondary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                Text("${sortedRecords.size} ${t("days_unit")}", color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, style = tabularStyle)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = when {
                                        totalsIsHoLike(calcType) -> t("total_ho_short")
                                        calcType == "sao_hecta" -> t("total_sao_short")
                                        else -> t("total_kg_label")
                                    },
                                    color = CN.secondary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "${totalsFormatNumber(grandTotal)} ${when {
                                        totalsIsHoLike(calcType) -> totalsGetHoLikeUnit(calcType, t)
                                        calcType == "sao_hecta" -> t("sao_unit")
                                        else -> "kg"
                                    }}",
                                    color = CN.ink,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                    style = tabularStyle,
                                )
                            }
                            if (grandTotalBags > 0) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(t("bao_unit"), color = CN.secondary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                    Box(
                                        modifier = Modifier.clip(CircleShape).background(CN.accentSoft).padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = "${totalsFormatNumber(grandTotalBags)} ${t("bao_unit")}",
                                            color = CN.accent,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.5.sp,
                                            style = tabularStyle,
                                        )
                                    }
                                }
                            }
                            if (!totalsIsHoLike(calcType) && calcType != "sao_hecta") {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(t("price_unit"), color = CN.secondary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                    Text("$kgPriceDisplay ${t("price_unit")}", color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, style = tabularStyle)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (isCustomJob) t("badge_lam_khoan") else t("total_hai_khoan"), color = CN.secondary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                Text("${totalsFormatVnd(grossKhoanIncome)} đ", color = CN.ink, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, style = tabularStyle)
                            }
                            if (ngayWorkedEntries.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier.clip(CircleShape).background(CN.well).padding(horizontal = 8.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = if (isCustomJob) t("badge_lam_ngay") else t("badge_hai_ngay"),
                                                color = CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.5.sp,
                                            )
                                        }
                                        Text("(${ngayWorkedEntries.size} ${t("days_unit")})", color = CN.secondary, fontSize = 13.5.sp, style = tabularStyle)
                                    }
                                    Text(
                                        text = "${totalsFormatVnd(ngayTotalIncome)} đ",
                                        color = CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp,
                                        style = tabularStyle,
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(CN.surface)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ngayWorkedEntries.forEach { (date, entry) ->
                                        val wc = entry.workerCount ?: 1
                                        val daySalary = entry.adminSalarySnapshot ?: adminSalary.toDouble()
                                        val dayOtRate = entry.overtimeRateSnapshot ?: overtimeRate.toDouble()
                                        val customH = entry.customHours
                                        val otHours = entry.overtimeHours
                                        val hasCustomSalary = entry.adminSalarySnapshot != null && entry.adminSalarySnapshot != adminSalary.toDouble()
                                        val hasCustomOtRate = entry.overtimeRateSnapshot != null && entry.overtimeRateSnapshot != overtimeRate.toDouble()
                                        val slotsTotal = calcSlotsTotalIncome(prefs, date, wc, daySalary, dayOtRate)
                                        val dayInc = if (slotsTotal > 0) slotsTotal else calcDayIncome(daySalary, dayOtRate, otHours, customH) * wc

                                        val chips = mutableListOf<Pair<String, Boolean>>()
                                        if (slotsTotal > 0) {
                                            getSlotBreakdown(prefs, date, wc, daySalary, dayOtRate).forEach { g ->
                                                val lbl = when {
                                                    g.hours < 8.0 -> if (g.hours == 4.0) "½ngày" else "${totalsFormatNumCompact(g.hours)}h"
                                                    g.overtimeHours > 0 -> "+${t("ot_abbr")} ${totalsFormatNumCompact(g.overtimeHours)}h"
                                                    else -> "ngày"
                                                }
                                                chips.add("${g.count}${t("stat_worker_unit")}·$lbl" to false)
                                            }
                                        } else {
                                            if (customH != null) {
                                                chips.add((if (customH == 4.0) "½ ngày" else "${totalsFormatNumCompact(customH)}h tùy chỉnh") to false)
                                            }
                                            if (otHours > 0) {
                                                chips.add("${t("ot_abbr")} ${totalsFormatNumCompact(otHours)}h×${totalsFormatNumCompact(dayOtRate)}k" to true)
                                            }
                                        }
                                        if (hasCustomSalary) chips.add("★${totalsFormatNumCompact(daySalary)}k" to false)
                                        if (hasCustomOtRate) chips.add("${t("ot_abbr")} ${totalsFormatNumCompact(dayOtRate)}k/h" to false)

                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = "${totalsFormatDateDm(date)} · $wc ${t("worker_unit_person")} · ${totalsFormatNumCompact(daySalary)}k",
                                                    color = CN.secondary,
                                                    fontFamily = CN.fontRounded,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    style = tabularStyle,
                                                )
                                                Text(
                                                    text = "${totalsFormatVnd(dayInc)} đ",
                                                    color = CN.ink,
                                                    fontFamily = CN.fontRounded,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 12.sp,
                                                    style = tabularStyle,
                                                )
                                            }
                                            if (chips.isNotEmpty()) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    chips.forEach { (txt, isInk) ->
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(CircleShape)
                                                                .background(CN.well)
                                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                                        ) {
                                                            Text(
                                                                text = txt,
                                                                color = if (isInk) CN.ink else CN.secondary,
                                                                fontFamily = CN.fontRounded,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 10.sp,
                                                                style = tabularStyle,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (advancesTotal > 0.0) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(t("deduct_row_label"), color = CN.accent, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text("-${totalsFormatVnd(advancesTotal)} đ", color = CN.accent, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, style = tabularStyle)
                                }
                            }
                        }

                        // Total dark card
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(CN.cardInkBg)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(t("print_total_label"), color = CN.cardInkMuted, fontFamily = CN.fontRounded, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text("${totalsFormatVnd(netIncome)} đ", color = CN.cardInkFg, fontFamily = CN.fontRounded, fontWeight = FontWeight.ExtraBold, fontSize = 18.5.sp, style = tabularStyle)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(CN.ink)
                            .clickable { onPrint() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        IcoPrint(size = 16.dp, tint = CN.inkInverse)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = t("print_slip_btn"),
                            color = CN.inkInverse,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        }
    }
}
