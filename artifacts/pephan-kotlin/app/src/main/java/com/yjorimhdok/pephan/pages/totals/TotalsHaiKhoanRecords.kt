package com.yjorimhdok.pephan.pages.totals

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.icons.IcoHopTac
import com.yjorimhdok.pephan.components.icons.IconKhoan
import com.yjorimhdok.pephan.components.icons.IconLich
import com.yjorimhdok.pephan.components.icons.IconNguoi
import com.yjorimhdok.pephan.components.ui.DayTypeFilter
import com.yjorimhdok.pephan.components.ui.DayTypeFilterButton
import com.yjorimhdok.pephan.components.ui.DayTypeFilterCounts
import com.yjorimhdok.pephan.components.ui.DayTypeFilterDialog
import com.yjorimhdok.pephan.components.ui.FilterFunnelIcon
import com.yjorimhdok.pephan.components.ui.HaiKhoanDayFilters
import com.yjorimhdok.pephan.components.ui.PriceFilterOption
import com.yjorimhdok.pephan.components.ui.matchesKhoanFilter
import com.yjorimhdok.pephan.components.ui.normalizePriceFilterKey
import com.yjorimhdok.pephan.hooks.DayRecord
import com.yjorimhdok.pephan.hooks.calcDayIncome
import com.yjorimhdok.pephan.lib.LocalRecord
import com.yjorimhdok.pephan.lib.LocalWorker
import com.yjorimhdok.pephan.lib.SecondaryJobData
import com.yjorimhdok.pephan.lib.calcSecondaryTotal
import com.yjorimhdok.pephan.lib.calcSlotsTotalIncome
import com.yjorimhdok.pephan.lib.formatBagCount
import com.yjorimhdok.pephan.lib.getDayName
import com.yjorimhdok.pephan.lib.getRecordCoopCount
import com.yjorimhdok.pephan.lib.getRecordPartnerIds
import com.yjorimhdok.pephan.lib.getRecordPrice
import com.yjorimhdok.pephan.lib.getRecordTotalBags
import com.yjorimhdok.pephan.lib.normalizeBagValue
import com.yjorimhdok.pephan.theme.CN
import kotlin.math.roundToLong
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.components.ui.nookElevatedSurface
import androidx.compose.ui.graphics.Color

/**
 * Port 1:1 phần danh sách chi tiết từng ngày (sortedRecords + ngayWorkedEntries)
 * trong HaiKhoanTotals — artifacts/pephan/src/pages/totals.tsx (lines 5930–6473).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TotalsHkDayRecordsList(
    prefs: SharedPreferences,
    isCustomJob: Boolean,
    price: Double,
    workers: List<LocalWorker>,
    sortedRecords: List<LocalRecord>,
    secJobByDate: Map<String, SecondaryJobData>,
    ngayWorkedEntries: List<Pair<String, DayRecord>>,
    adminSalary: Int,
    overtimeRate: Int,
    expandedId: String?,
    onToggleExpand: (String) -> Unit,
    t: (String) -> String,
) {
    val tabularStyle = TextStyle(fontFeatureSettings = "tnum")
    var selectedFilters by remember { mutableStateOf<Set<DayTypeFilter>>(emptySet()) }
    var selectedPrices by remember { mutableStateOf<Set<Double>>(emptySet()) }
    var showFilterDialog by remember { mutableStateOf(false) }

    val filterCounts = remember(sortedRecords, secJobByDate, ngayWorkedEntries) {
        var secondaryJob = 0
        sortedRecords.forEach { record ->
            val hasSec = secJobByDate[record.date]?.let { calcSecondaryTotal(it.columns) > 0.0 } == true
            if (hasSec) secondaryJob++
        }
        ngayWorkedEntries.forEach { (date, _) ->
            val hasSec = secJobByDate[date]?.let { calcSecondaryTotal(it.columns) > 0.0 } == true
            if (hasSec) secondaryJob++
        }
        DayTypeFilterCounts(secondaryJob = secondaryJob)
    }

    val priceOptions = remember(sortedRecords, price) {
        val countsByPrice = linkedMapOf<Double, Int>()
        sortedRecords.forEach { record ->
            val key = normalizePriceFilterKey(getRecordPrice(record, price))
            countsByPrice[key] = (countsByPrice[key] ?: 0) + 1
        }
        countsByPrice.entries
            .sortedWith(compareBy<Map.Entry<Double, Int>> { if (it.key <= 0.0) 1 else 0 }.thenBy { it.key })
            .map { PriceFilterOption(price = it.key, count = it.value) }
    }

    val hasActiveFilters = selectedFilters.isNotEmpty() || selectedPrices.isNotEmpty()

    val displayedRecords = remember(sortedRecords, secJobByDate, selectedFilters, selectedPrices, price) {
        if (!hasActiveFilters) sortedRecords
        else sortedRecords.filter { record ->
            val hasSec = secJobByDate[record.date]?.let { calcSecondaryTotal(it.columns) > 0.0 } == true
            val recPrice = getRecordPrice(record, price)
            matchesKhoanFilter(hasSec, recPrice, selectedFilters, selectedPrices)
        }
    }

    val displayedNgayEntries = remember(ngayWorkedEntries, secJobByDate, selectedFilters, selectedPrices) {
        if (!hasActiveFilters) ngayWorkedEntries
        else ngayWorkedEntries.filter { (date, _) ->
            val hasSec = secJobByDate[date]?.let { calcSecondaryTotal(it.columns) > 0.0 } == true
            matchesKhoanFilter(hasSec, null, selectedFilters, selectedPrices)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = t("day_detail"),
                color = CN.secondary,
                fontFamily = CN.fontRounded,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            DayTypeFilterButton(
                activeCount = selectedFilters.size + selectedPrices.size,
                onClick = { showFilterDialog = true },
                t = t,
            )
        }

        if (hasActiveFilters && displayedRecords.isEmpty() && displayedNgayEntries.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(RoundedCornerShape(24.dp), elevation = 6.dp)
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterFunnelIcon(size = 24.dp, tint = CN.secondary)
                Text(
                    text = t("no_data"),
                    color = CN.secondary,
                    fontFamily = CN.fontRounded,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                )
            }
        }

        displayedRecords.forEach { record ->
            val dateObj = totalsParseIsoDate(record.date)
            val dateStr = record.date
            val isExpanded = expandedId == dateStr
            val ct = if (isCustomJob && !record.jobType.isNullOrEmpty()) {
                totalsGetCalcTypeForJob(prefs, record.jobType)
            } else null
            val khoanExtra = if ((ct == "sao_hecta" || totalsIsHoLike(ct)) && !record.jobType.isNullOrEmpty()) {
                totalsLoadKhoanExtra(prefs, record.jobType, record.workerId, record.gardenOwnerId, record.date, ct)
            } else TotalsKhoanExtra()
            val dayPrice = getRecordPrice(record, price)
            val coopPartnerIds = getRecordPartnerIds(record)
            val coopCount = getRecordCoopCount(record)
            val coopPartnerNames = coopPartnerIds.mapNotNull { id -> workers.find { it.id == id }?.name }
            val grossKgDayIncome = if (ct == "sao_hecta" || totalsIsHoLike(ct)) 0.0 else record.totalKg * dayPrice * 1000.0
            val dayIncome = if (ct == "sao_hecta" || totalsIsHoLike(ct)) {
                totalsCalcKhoanIncome(khoanExtra, ct, price)
            } else {
                (grossKgDayIncome / coopCount).roundToLong().toDouble()
            }
            val hoWC = if (totalsIsHoLike(ct)) {
                khoanExtra.workerIds?.size?.takeIf { it > 0 } ?: khoanExtra.workerCount ?: 1
            } else 1
            val saoWC = if (ct == "sao_hecta") (khoanExtra.workerCount ?: 1) else 1
            val secJob = secJobByDate[dateStr]
            val secKg = secJob?.let { calcSecondaryTotal(it.columns) } ?: 0.0
            val secDayIncome = if (secJob?.price != null) secKg * secJob.price * 1000.0 else 0.0
            val totalDayIncome = dayIncome + secDayIncome
            val hasSecSummary = secJob != null && secKg > 0.0

            val showBadges = (isCustomJob && !record.jobType.isNullOrEmpty()) ||
                (isCustomJob && !ct.isNullOrEmpty()) ||
                secDayIncome > 0.0 ||
                (isCustomJob && ct == "ho" && hoWC > 1) ||
                coopCount > 1

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(RoundedCornerShape(26.dp), elevation = 6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleExpand(dateStr) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = totalsFormatDateDmy(dateStr),
                                color = CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.5.sp,
                                style = tabularStyle,
                            )
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .padding(horizontal = 10.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IconKhoan(size = 10.dp, tint = CN.ink)
                                Text(
                                    text = if (isCustomJob) t("badge_lam_khoan") else t("badge_hai_khoan"),
                                    color = CN.ink,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                )
                            }
                        }
                        Text(
                            text = getDayName(dateObj, t),
                            color = CN.secondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        if (showBadges) {
                            FlowRow(
                                modifier = Modifier.padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (record.fromScan) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(CN.well)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = t("from_scan_badge"),
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp,
                                        )
                                    }
                                }
                                if (coopCount > 1) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(CN.accentSoft)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        IcoHopTac(size = 12.dp, tint = CN.accent)
                                        Text(
                                            text = "${t("coop_badge")}${if (coopPartnerNames.isNotEmpty()) ": ${coopPartnerNames.joinToString(", ")}" else ""} (÷$coopCount)",
                                            color = CN.accent,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                }
                                if (isCustomJob && !record.jobType.isNullOrEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(CN.canvas)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = totalsGetJobDisplayLabel(prefs, record.jobType),
                                            color = CN.text,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                }
                                if (isCustomJob && !ct.isNullOrEmpty()) {
                                    val labelKey = when (ct) {
                                        "ho" -> "calc_type_label_ho"
                                        "sao_hecta" -> "calc_type_label_sao"
                                        "bao" -> "calc_type_label_bao"
                                        "san_luong_kg" -> "calc_type_label_sl_kg"
                                        else -> "calc_type_label_kg"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(CN.canvas)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = t(labelKey),
                                            color = CN.secondary,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                }
                                if (isCustomJob && !record.jobType.isNullOrEmpty() && ct == "ho" && hoWC > 1) {
                                    val session = totalsLoadHoSession(prefs, record.jobType, record.date, ct)
                                    val groupNames = session.workerIds.mapNotNull { id -> workers.find { it.id == id }?.name }
                                    groupNames.forEach { name ->
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(CN.canvas)
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            IconNguoi(size = 10.dp, tint = CN.secondary)
                                            Text(
                                                text = name,
                                                color = CN.secondary,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.5.sp,
                                            )
                                        }
                                    }
                                }
                                if (secDayIncome > 0.0) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(CN.well)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        TotalsLayersIcon(size = 10.dp, color = CN.ink)
                                        Text(
                                            text = "${totalsFormatNumCompact(secKg)} kg · +${totalsFormatVnd(secDayIncome)} đ",
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            style = tabularStyle,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            when {
                                ct == "sao_hecta" -> {
                                    Text(
                                        text = totalsFormatNumCompact(khoanExtra.areaValue ?: record.totalKg),
                                        color = CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 22.sp,
                                        style = tabularStyle,
                                    )
                                    Text(
                                        text = t("sao_unit"),
                                        color = CN.secondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (dayIncome > 0.0) {
                                        Text(
                                            text = "${totalsFormatVnd(dayIncome)} đ",
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            style = tabularStyle,
                                        )
                                    }
                                    if (saoWC > 1 && dayIncome > 0.0) {
                                        Text(
                                            text = "${t("tong_label")}: ${totalsFormatVnd(dayIncome * saoWC)} đ",
                                            color = CN.tertiary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            style = tabularStyle,
                                        )
                                    }
                                }
                                totalsIsHoLike(ct) -> {
                                    Text(
                                        text = totalsFormatNumCompact(khoanExtra.holeCount ?: record.totalKg),
                                        color = CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 22.sp,
                                        style = tabularStyle,
                                    )
                                    Text(
                                        text = totalsGetHoLikeUnit(ct, t),
                                        color = CN.secondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (hoWC > 1) {
                                        Text(
                                            text = "$hoWC ${t("n_workers_unit")}",
                                            color = CN.secondary,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                    if (dayIncome > 0.0) {
                                        Text(
                                            text = "${totalsFormatVnd(dayIncome)} đ",
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            style = tabularStyle,
                                        )
                                    }
                                    if (hoWC > 1 && dayIncome > 0.0) {
                                        Text(
                                            text = "${t("tong_label")}: ${totalsFormatVnd(dayIncome * hoWC)} đ",
                                            color = CN.tertiary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            style = tabularStyle,
                                        )
                                    }
                                }
                                else -> {
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = totalsFormatNumCompact(record.totalKg),
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 22.sp,
                                            style = tabularStyle,
                                        )
                                        Text(
                                            text = "kg",
                                            color = CN.secondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(bottom = 2.dp),
                                        )
                                    }
                                    val recBags = getRecordTotalBags(record)
                                    if (recBags > 0.0) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .clip(CircleShape)
                                                .background(CN.accentSoft)
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = "${formatBagCount(recBags)} ${t("bao_unit")}",
                                                color = CN.accent,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.5.sp,
                                                style = tabularStyle,
                                            )
                                        }
                                    }
                                    if (dayIncome > 0.0) {
                                        Text(
                                            text = "${totalsFormatVnd(dayIncome)} đ",
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            style = tabularStyle,
                                            modifier = Modifier.padding(top = 4.dp),
                                        )
                                    }
                                    if (coopCount > 1 && grossKgDayIncome > 0.0) {
                                        Text(
                                            text = "${t("coop_gross_label")}: ${totalsFormatVnd(grossKgDayIncome)} đ",
                                            color = CN.tertiary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            style = tabularStyle,
                                        )
                                    }
                                }
                            }
                            if (secDayIncome > 0.0) {
                                Text(
                                    text = "+${totalsFormatVnd(secDayIncome)} đ",
                                    color = CN.secondary,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    style = tabularStyle,
                                )
                            }
                        }
                        TotalsChevronDownIcon(
                            size = 16.dp,
                            color = CN.tertiary,
                            modifier = Modifier.rotate(if (isExpanded) 180f else 0f),
                        )
                    }
                }

                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp, top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        when {
                            ct == "sao_hecta" -> {
                                HkDetailRow(t("sao_area_label"), "${totalsFormatNumCompact(khoanExtra.areaValue ?: 0.0)} ${t("sao_unit")}")
                                HkDetailRow(t("don_gia_label"), "${totalsFormatNumCompact(khoanExtra.pricePerArea ?: price)}k/${t("sao_unit")}")
                                HkDetailRow(t("so_nguoi_label"), "${khoanExtra.workerCount ?: 1} ${t("worker_unit_person")}")
                                HkDetailRow(t("tong_label"), "${totalsFormatVnd((khoanExtra.pricePerArea ?: price) * 1000.0)} đ")
                                HkTotalInkRow(t("per_person_label"), "${totalsFormatVnd(dayIncome)} đ")
                            }
                            totalsIsHoLike(ct) -> {
                                val grossDay = if (hoWC > 1) dayIncome * hoWC else null
                                val hoUnit = totalsGetHoLikeUnit(ct, t)
                                val countLabel = when (ct) {
                                    "bao" -> t("bao_count_label")
                                    "san_luong_kg" -> t("sl_kg_count_label")
                                    else -> t("ho_count_label")
                                }
                                val priceLabel = when (ct) {
                                    "bao" -> t("bao_price_label")
                                    "san_luong_kg" -> t("sl_kg_price_label")
                                    else -> t("gia_ho_label")
                                }
                                HkDetailRow(countLabel, "${totalsFormatNumCompact(khoanExtra.holeCount ?: 0.0)} $hoUnit")
                                HkDetailRow(priceLabel, "${totalsFormatNumCompact(khoanExtra.pricePerHole ?: 0.0)}k/$hoUnit")
                                if (hoWC > 1) {
                                    HkDetailRow(t("so_nguoi_label"), "$hoWC ${t("worker_unit_person")}")
                                }
                                if (grossDay != null) {
                                    HkDetailRow(t("tong_label"), "${totalsFormatVnd(grossDay)} đ")
                                }
                                HkTotalInkRow(if (hoWC > 1) t("per_person_label") else t("day_income_label"), "${totalsFormatVnd(dayIncome)} đ")
                            }
                            else -> {
                                Text(
                                    text = t("col_detail"),
                                    color = CN.secondary,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                )
                                record.columns.forEachIndexed { idx, col ->
                                    val colTotal = col.sum()
                                    val colBag = normalizeBagValue(record.colBags?.getOrNull(idx))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(CN.canvas)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${t("col_label")} ${idx + 1}",
                                            color = CN.secondary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            if (colBag > 0.0) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(CN.accentSoft)
                                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                                ) {
                                                    Text(
                                                        text = "${formatBagCount(colBag)} ${t("bao_unit")}",
                                                        color = CN.accent,
                                                        fontFamily = CN.fontRounded,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 11.sp,
                                                        style = tabularStyle,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${totalsFormatNumCompact(colTotal)} kg",
                                                color = CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                style = tabularStyle,
                                            )
                                        }
                                    }
                                }
                                if (dayPrice > 0.0) {
                                    HkDetailRow(t("don_gia_label"), "${totalsFormatNumCompact(record.totalKg)} kg × ${totalsFormatNumCompact(dayPrice)}k/kg")
                                }
                                if (coopCount > 1) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(CN.accentSoft)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            IcoHopTac(size = 14.dp, tint = CN.accent)
                                            Text(
                                                text = "${t("coop_with_label")} ${coopPartnerNames.joinToString(", ")}",
                                                color = CN.accent,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${totalsFormatVnd(grossKgDayIncome)} đ ÷ $coopCount",
                                            color = CN.accent,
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
                                        .padding(top = 4.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (hasSecSummary) CN.well else CN.cardInkBg)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (coopCount > 1) t("per_person_label") else t("day_income_label"),
                                        color = if (hasSecSummary) CN.secondary else CN.cardInkMuted,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    )
                                    Text(
                                        text = "${totalsFormatVnd(dayIncome)} đ",
                                        color = if (hasSecSummary) CN.ink else CN.cardInkFg,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.5.sp,
                                        style = tabularStyle,
                                    )
                                }
                                if (secJob != null && secKg > 0.0) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(CN.canvas)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            TotalsLayersIcon(size = 14.dp, color = CN.secondary)
                                            Text(
                                                text = secJob.name.orEmpty().ifBlank { t("secondary_job_label") },
                                                color = CN.secondary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                        Text(
                                            text = "${totalsFormatNumCompact(secKg)} kg${if (secJob.price != null) " × ${totalsFormatNumCompact(secJob.price)}k" else ""}",
                                            color = CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            style = tabularStyle,
                                        )
                                    }
                                    if (secDayIncome > 0.0) {
                                        HkDetailRow(t("secondary_job_income_label"), "+${totalsFormatVnd(secDayIncome)} đ")
                                    }
                                    HkTotalInkRow(
                                        "${t("day_income_label")} (+ ${t("secondary_job_label")})",
                                        "${totalsFormatVnd(totalDayIncome)} đ",
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        displayedNgayEntries.forEach { (date, entry) ->
            val dateObj = totalsParseIsoDate(date)
            val isExpanded = expandedId == "ngay_$date"
            val wc = entry.workerCount ?: 1
            val daySalary = entry.adminSalarySnapshot ?: adminSalary.toDouble()
            val dayOtRate = entry.overtimeRateSnapshot ?: overtimeRate.toDouble()
            val slotsTotal = calcSlotsTotalIncome(prefs, date, wc, daySalary, dayOtRate)
            val dayIncome = if (slotsTotal > 0) slotsTotal else calcDayIncome(daySalary, dayOtRate, entry.overtimeHours, entry.customHours) * wc

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(RoundedCornerShape(26.dp), elevation = 6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleExpand("ngay_$date") }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = totalsFormatDateDmy(date),
                                color = CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.5.sp,
                                style = tabularStyle,
                            )
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .padding(horizontal = 10.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IconLich(size = 10.dp, tint = CN.ink)
                                Text(
                                    text = if (isCustomJob) t("badge_lam_ngay") else t("badge_hai_ngay"),
                                    color = CN.ink,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                )
                            }
                        }
                        Text(
                            text = getDayName(dateObj, t),
                            color = CN.secondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "${totalsFormatVnd(dayIncome)} đ",
                            color = CN.ink,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                            style = tabularStyle,
                        )
                        TotalsChevronDownIcon(
                            size = 16.dp,
                            color = CN.tertiary,
                            modifier = Modifier.rotate(if (isExpanded) 180f else 0f),
                        )
                    }
                }

                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp, top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (wc > 1) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CN.well)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                IconNguoi(size = 14.dp, tint = CN.ink)
                                Text(
                                    text = "$wc ${t("n_workers_unit")}",
                                    color = CN.ink,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                        HkDetailRow(
                            "${t("admin_salary_row")} ${totalsFormatNumCompact(daySalary)}k${if (wc > 1) " × $wc" else ""}",
                            "${totalsFormatVnd(daySalary * 1000.0 * wc)} đ",
                        )
                        if (entry.overtimeHours > 0.0) {
                            HkDetailRow(
                                "${t("overtime_btn")} ${totalsFormatNumCompact(entry.overtimeHours)}h × ${totalsFormatNumCompact(dayOtRate)}k${if (wc > 1) " × $wc" else ""}",
                                "${totalsFormatVnd(dayOtRate * entry.overtimeHours * 1000.0 * wc)} đ",
                            )
                        }
                        HkTotalInkRow(t("day_income_label"), "${totalsFormatVnd(dayIncome)} đ")
                    }
                }
            }
        }
    }

    if (showFilterDialog) {
        DayTypeFilterDialog(
            selected = selectedFilters,
            counts = filterCounts,
            onToggle = { filter ->
                selectedFilters = if (filter in selectedFilters) {
                    selectedFilters - filter
                } else {
                    selectedFilters + filter
                }
            },
            onClear = {
                selectedFilters = emptySet()
                selectedPrices = emptySet()
            },
            onDismiss = { showFilterDialog = false },
            t = t,
            availableOptions = HaiKhoanDayFilters,
            priceOptions = priceOptions,
            selectedPrices = selectedPrices,
            onTogglePrice = { priceKey ->
                selectedPrices = if (priceKey in selectedPrices) {
                    selectedPrices - priceKey
                } else {
                    selectedPrices + priceKey
                }
            },
        )
    }
}

@Composable
private fun HkDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CN.canvas)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = CN.secondary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = value,
            color = CN.ink,
            fontFamily = CN.fontRounded,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun HkTotalInkRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .nookElevatedSurface(RoundedCornerShape(18.dp), CN.cardInkBg, elevation = 4.dp, borderColor = Color.White.copy(alpha = 0.18f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = CN.cardInkMuted,
            fontFamily = CN.fontRounded,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
        )
        Text(
            text = value,
            color = CN.cardInkFg,
            fontFamily = CN.fontRounded,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.5.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}
