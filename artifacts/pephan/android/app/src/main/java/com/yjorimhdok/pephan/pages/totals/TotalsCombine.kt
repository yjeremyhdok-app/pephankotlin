package com.yjorimhdok.pephan.pages.totals

import android.content.SharedPreferences
import androidx.compose.foundation.background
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.icons.IcoCaPheLogo
import com.yjorimhdok.pephan.components.icons.IcoDollar
import com.yjorimhdok.pephan.components.icons.IcoTieuLogo
import com.yjorimhdok.pephan.hooks.calcDayIncome
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLamCong
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.calcSlotsTotalIncome
import com.yjorimhdok.pephan.lib.formatBagCount
import com.yjorimhdok.pephan.lib.getRecordPrice
import com.yjorimhdok.pephan.lib.getRecordTotalBags
import com.yjorimhdok.pephan.theme.CN

/**
 * Port 1:1 từ CombineTotals trong: artifacts/pephan/src/pages/totals.tsx
 */
@Composable
internal fun CombineTotals(
    prefs: SharedPreferences,
    modifier: Modifier = Modifier,
) {
    val appState = useAppState()
    val localData = useLocalData()
    val lamCong = useLamCong()
    val t = useT()

    val workerId = appState.workerId
    val gardenOwnerId = appState.gardenOwnerId
    val selectedPrice = appState.selectedPrice
    val combineMode = remember(prefs) { totalsLoadCombineMode(prefs) }
    val workers = localData.workers
    val gardenOwners = localData.gardenOwners
    val allRecords = localData.allRecords
    val attendance = lamCong.attendance
    val adminSalary = lamCong.adminSalary
    val overtimeRate = lamCong.overtimeRate

    fun getWorkerName(id: Int?): String =
        workers.find { it.id == id }?.name ?: if (id != null) "#$id" else t("not_selected")

    fun getOwnerName(id: Int?): String =
        gardenOwners.find { it.id == id }?.name ?: if (id != null) "#$id" else t("not_selected")

    val breakdown = remember(
        combineMode.jobs,
        attendance,
        allRecords,
        workerId,
        gardenOwnerId,
        selectedPrice,
        adminSalary,
        overtimeRate,
    ) {
        val result = mutableListOf<TotalsCombineBreakdownItem>()
        for (jt in combineMode.jobs) {
            if (jt == "lam_cong") {
                val attEntries = attendance.entries.filter { (_, v) ->
                    v.status.raw == "worked" && totalsAttendanceBelongsToJob(v.jobType, "lam_cong")
                }
                val income = attEntries.sumOf { (date, v) ->
                    val wc = (v.workerCount ?: 1).coerceAtLeast(1)
                    val sal = v.adminSalarySnapshot ?: adminSalary.toDouble()
                    val ot = v.overtimeRateSnapshot ?: overtimeRate.toDouble()
                    val st = calcSlotsTotalIncome(prefs, date, wc, sal, ot)
                    if (st > 0) st else calcDayIncome(sal, ot, v.overtimeHours, v.customHours) * wc
                }
                val avgSal = if (adminSalary > 0) "${totalsFormatVnd(adminSalary.toDouble())} đ/ngày" else ""
                result.add(
                    TotalsCombineBreakdownItem(
                        jobType = jt,
                        label = t("badge_lam_ngay"),
                        income = income,
                        days = attEntries.size,
                        detail = avgSal,
                    ),
                )
            } else {
                val recs = allRecords.filter { r ->
                    r.workerId == workerId &&
                        r.gardenOwnerId == gardenOwnerId &&
                        (r.jobType.orEmpty().ifEmpty { "hai_ca_phe" }) == jt
                }
                val ct = totalsGetCalcTypeForJob(prefs, jt)
                val fallbackP = selectedPrice ?: 0.0
                val income = recs.sumOf { totalsGetRecordDayIncome(prefs, it, ct, fallbackP) }
                val detail = when (ct) {
                    "ho" -> {
                        val totalHoles = recs.sumOf { r ->
                            val ex = totalsLoadKhoanExtra(prefs, jt, r.workerId, r.gardenOwnerId, r.date, ct)
                            ex.holeCount ?: r.totalKg
                        }
                        "${totalsFormatNumber(totalHoles)} hố"
                    }
                    "sao_hecta" -> {
                        val totalArea = recs.sumOf { r ->
                            val ex = totalsLoadKhoanExtra(prefs, jt, r.workerId, r.gardenOwnerId, r.date, ct)
                            ex.areaValue ?: r.totalKg
                        }
                        "${totalsFormatNumber(totalArea)} sào"
                    }
                    else -> {
                        val totalKg = recs.sumOf { it.totalKg }
                        val totalBags = recs.sumOf { getRecordTotalBags(it) }
                        val uniquePrices = recs.map { getRecordPrice(it, fallbackP) }.filter { it > 0 }.toSet().sorted()
                        val priceLabel = when {
                            uniquePrices.size == 1 -> "${totalsFormatVnd(uniquePrices[0])} đ/kg"
                            uniquePrices.size > 1 -> "${totalsFormatNumCompact(uniquePrices.first())}–${totalsFormatNumCompact(uniquePrices.last())} đ/kg"
                            fallbackP > 0 -> "${totalsFormatVnd(fallbackP)} đ/kg"
                            else -> ""
                        }
                        if (totalKg > 0 || totalBags > 0) {
                            buildString {
                                append("${totalsFormatNumber(totalKg)} kg")
                                if (totalBags > 0) append(" · ${formatBagCount(totalBags)} ${t("bao_unit")}")
                                if (priceLabel.isNotEmpty()) append(" · $priceLabel")
                            }
                        } else ""
                    }
                }
                result.add(
                    TotalsCombineBreakdownItem(
                        jobType = jt,
                        label = totalsGetJobDisplayLabel(prefs, jt),
                        income = income,
                        days = recs.size,
                        detail = detail,
                    ),
                )
            }
        }
        result
    }

    val totalIncome = breakdown.sumOf { it.income }
    val totalDays = breakdown.sumOf { it.days }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 672.dp)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = t("combine_section"),
            color = CN.ink,
            fontFamily = CN.fontRounded,
            fontWeight = FontWeight.Black,
            fontSize = 28.sp,
            letterSpacing = (-0.5).sp,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        // Worker / Garden display
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CN.surface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TotalsWorkerFabIcon(prefs = prefs, active = workerId != null, workerId = workerId)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("worker_picker"),
                        color = CN.secondary,
                        fontFamily = CN.fontBody,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = getWorkerName(workerId),
                        color = CN.ink,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CN.surface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TotalsOwnerFabIcon(prefs = prefs, active = gardenOwnerId != null, ownerId = gardenOwnerId)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("owner_picker"),
                        color = CN.secondary,
                        fontFamily = CN.fontBody,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = getOwnerName(gardenOwnerId),
                        color = CN.ink,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Hero Ink Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(CN.ink)
                .padding(24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("combine_section"),
                        color = CN.surface.copy(alpha = 0.7f),
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontSize = 48.sp, fontWeight = FontWeight.Black, color = CN.surface)) {
                                append("$totalDays ")
                            }
                            withStyle(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CN.surface.copy(alpha = 0.6f))) {
                                append(t("days_unit"))
                            }
                        },
                        fontFamily = CN.fontRounded,
                        lineHeight = 48.sp,
                    )
                }
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(CN.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    IcoDollar(modifier = Modifier.size(24.dp), tint = CN.surface)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 16.dp)
                    .height(1.dp)
                    .background(CN.surface.copy(alpha = 0.14f)),
            )
            Text(
                text = t("total_income"),
                color = CN.surface.copy(alpha = 0.65f),
                fontFamily = CN.fontBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${totalsFormatVnd(totalIncome)} đ",
                color = CN.surface,
                fontFamily = CN.fontRounded,
                fontWeight = FontWeight.Black,
                fontSize = 30.sp,
            )
        }

        // Breakdown list
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = t("day_detail"),
                color = CN.secondary,
                fontFamily = CN.fontRounded,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            if (breakdown.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(CN.surface)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = t("no_data"),
                        color = CN.secondary,
                        fontFamily = CN.fontBody,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                }
            } else {
                breakdown.forEach { b ->
                    val badgeBg = when (b.jobType) {
                        "lam_cong" -> CN.ink
                        "hai_ca_phe", "hai_tieu" -> CN.well
                        else -> CN.accentSoft
                    }
                    val badgeFg = when (b.jobType) {
                        "lam_cong" -> CN.surface
                        "hai_ca_phe", "hai_tieu" -> CN.ink
                        else -> CN.accent
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(CN.surface)
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(badgeBg)
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (b.jobType == "hai_ca_phe") IcoCaPheLogo(modifier = Modifier.size(14.dp))
                                if (b.jobType == "hai_tieu") IcoTieuLogo(modifier = Modifier.size(14.dp))
                                Text(
                                    text = b.label,
                                    color = badgeFg,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${b.days} ${t("days_unit")}",
                                color = CN.secondary,
                                fontFamily = CN.fontBody,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                            if (b.detail.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = b.detail,
                                    color = CN.tertiary,
                                    fontFamily = CN.fontBody,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                        Text(
                            text = if (b.income > 0) "${totalsFormatVnd(b.income)} đ" else "—",
                            color = if (b.income > 0) CN.ink else CN.tertiary,
                            fontFamily = CN.fontRounded,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(CN.well)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = t("tong_label"),
                        color = CN.ink,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = "${totalsFormatVnd(totalIncome)} đ",
                        color = CN.ink,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                    )
                }
            }
        }
    }
}
