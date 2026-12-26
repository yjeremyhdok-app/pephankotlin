package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.icons.IcoTrophy
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.getRecordCoopCount
import com.yjorimhdok.pephan.lib.getRecordPrice
import com.yjorimhdok.pephan.lib.userKeys
import com.yjorimhdok.pephan.components.ui.nookElevatedSurface
import com.yjorimhdok.pephan.theme.CN
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import com.yjorimhdok.pephan.components.ui.themeSurface

/**
 * Port 1:1 từ: artifacts/pephan/src/components/TeamRankingCard.tsx
 */
private data class RankedTeam(
    val workerId: Int,
    val name: String,
    val kg: Double,
    val income: Long,
)

private val VI_LOCALE = Locale("vi", "VN")

private fun getUid(prefs: SharedPreferences): String =
    try {
        prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
    } catch (_: Throwable) {
        "guest"
    }

private fun getWorkerPricePerKg(
    prefs: SharedPreferences,
    uid: String,
    workerId: Int,
    activeWorkerId: Int?,
    activeSelectedPrice: Double?,
): Double {
    if (workerId == activeWorkerId && activeSelectedPrice != null && activeSelectedPrice > 0.0) {
        return activeSelectedPrice
    }
    try {
        val saved = prefs.getString(userKeys.price(uid, workerId), null)
        val parsed = saved?.toDoubleOrNull()
        if (parsed != null && parsed.isFinite() && parsed > 0.0) return parsed
    } catch (_: Throwable) {}
    return if (activeSelectedPrice != null && activeSelectedPrice > 0.0) activeSelectedPrice else 0.0
}

private fun formatMoney(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(VI_LOCALE)
    if (amount >= 10_000_000L) {
        nf.maximumFractionDigits = 1
        return "${nf.format(amount / 1_000_000.0)}tr"
    }
    nf.maximumFractionDigits = 0
    return "${nf.format(amount)}đ"
}

private fun formatKg(kg: Double): String {
    val nf = NumberFormat.getNumberInstance(VI_LOCALE).apply {
        maximumFractionDigits = 1
    }
    return "${nf.format(kg)} kg"
}

@Composable
private fun RankColumnPanel(
    prefs: SharedPreferences,
    title: String,
    items: List<RankedTeam>,
    activeWorkerId: Int?,
    accentLabel: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val t = useT()
    val maxKg = if (items.isNotEmpty()) max(items.maxOf { it.kg }, 1.0) else 1.0

    Column(
        modifier = modifier
            .nookElevatedSurface(RoundedCornerShape(18.dp), CN.canvas, elevation = 4.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 2.dp, bottom = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = if (accentLabel) CN.accent else CN.ink,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CN.fontRounded,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (items.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .nookElevatedSurface(RoundedCornerShape(999.dp), CN.surface, elevation = 2.dp, showTopLip = false)
                        .padding(horizontal = 6.dp, vertical = 2.dp), // px-1.5 py-0.5
                ) {
                    Text(
                        text = "${items.size} ${t("doi_label").lowercase()}",
                        color = CN.secondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                }
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 98.dp)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = t("team_ranking_empty"),
                    color = CN.tertiary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = CN.fontRounded,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 2.dp)
                    .height(114.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                items.forEachIndexed { idx, item ->
                    val rank = idx + 1
                    val isTop = rank == 1
                    val isActive = item.workerId == activeWorkerId
                    val targetBarHeight = max(18, ((item.kg / maxKg) * 46.0).roundToInt()).dp
                    var started by remember(item.workerId) { mutableStateOf(false) }
                    LaunchedEffect(item.workerId) { started = true }
                    val barHeight by animateDpAsState(
                        targetValue = if (started) targetBarHeight else 0.dp,
                        animationSpec = tween(350),
                        label = "rank_bar_${item.workerId}",
                    )
                    val barBg = when {
                        isTop -> CN.accent
                        rank == 2 -> CN.ink
                        else -> CN.well
                    }

                    Column(
                        modifier = Modifier.width(52.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Column(
                            modifier = Modifier.padding(bottom = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "#$rank",
                                color = if (isTop) CN.accent else CN.secondary,
                                fontSize = 8.5.sp,
                                lineHeight = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = CN.fontRounded,
                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                modifier = Modifier.padding(bottom = 1.dp),
                            )
                            Box(
                                modifier = if (isActive) {
                                    Modifier
                                        .clip(CircleShape)
                                        .border(1.5.dp, if (isTop) CN.accent else CN.ink, CircleShape)
                                        .padding(1.dp)
                                } else {
                                    Modifier
                                },
                            ) {
                                WorkerAvatarIcon(prefs = prefs, size = 20.dp, workerId = item.workerId)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .width(30.dp)
                                .height(barHeight)
                                .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp))
                                .background(barBg)
                                .padding(top = 3.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Text(
                                text = item.kg.roundToInt().toString(),
                                color = if (isTop || rank == 2) Color.White else CN.ink,
                                fontSize = 8.sp,
                                lineHeight = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = CN.hairline)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = item.name,
                                color = if (isTop) CN.accent else CN.ink,
                                fontSize = 9.sp,
                                lineHeight = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = formatKg(item.kg),
                                color = CN.ink,
                                fontSize = 8.5.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                            Text(
                                text = formatMoney(item.income),
                                color = CN.secondary,
                                fontSize = 8.sp,
                                lineHeight = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = CN.fontRounded,
                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeamRankingCard(
    prefs: SharedPreferences,
    selectedDate: String,
    jobType: String?,
    calcType: String?,
    activeWorkerId: Int?,
    activeGardenOwnerId: Int?,
    liveDailyTotalKg: Double,
    activeSelectedPrice: Double?,
    modifier: Modifier = Modifier,
) {
    val localData = useLocalData()
    val appState = useAppState()
    val t = useT()
    val targetJobType = jobType ?: appState.jobType ?: "hai_ca_phe"
    val targetCalcType = calcType

    val (todayRanks, totalRanks) = remember(
        localData.allRecords,
        localData.workers,
        targetJobType,
        targetCalcType,
        activeGardenOwnerId,
        selectedDate,
        activeWorkerId,
        liveDailyTotalKg,
        activeSelectedPrice,
    ) {
        val uid = getUid(prefs)
        val workerNameMap = localData.workers.associate { it.id to it.name }

        val todayMap = mutableMapOf<Int, Pair<Double, Long>>()
        val totalMap = mutableMapOf<Int, Pair<Double, Long>>()
        var savedActiveTodayKg = 0.0
        var savedActiveTodayIncome = 0L
        var activeTodayCoopCount = 1

        localData.allRecords.forEach { r ->
            val rJob = r.jobType.takeUnless { it.isNullOrEmpty() } ?: "hai_ca_phe"
            if (rJob != targetJobType) return@forEach
            if (targetCalcType != null && r.calcType != targetCalcType) return@forEach
            if (!workerNameMap.containsKey(r.workerId)) return@forEach

            val kg = r.totalKg
            if (kg <= 0.0) return@forEach

            val fallbackPrice = getWorkerPricePerKg(
                prefs = prefs,
                uid = uid,
                workerId = r.workerId,
                activeWorkerId = activeWorkerId,
                activeSelectedPrice = activeSelectedPrice,
            )
            val recPrice = getRecordPrice(r, fallbackPrice)
            val coopCount = getRecordCoopCount(r)
            val recIncome = ((kg * recPrice * 1000.0) / coopCount).roundToLong()

            // Tổng hợp: sum across ALL garden owners
            val prevTotal = totalMap[r.workerId] ?: (0.0 to 0L)
            totalMap[r.workerId] = (prevTotal.first + kg) to (prevTotal.second + recIncome)

            // Hôm nay: scoped to currently selected garden owner (if any)
            val matchesGarden = activeGardenOwnerId == null || r.gardenOwnerId == activeGardenOwnerId
            if (r.date == selectedDate && matchesGarden) {
                val prevToday = todayMap[r.workerId] ?: (0.0 to 0L)
                todayMap[r.workerId] = (prevToday.first + kg) to (prevToday.second + recIncome)
                if (r.workerId == activeWorkerId) {
                    savedActiveTodayKg += kg
                    savedActiveTodayIncome += recIncome
                    activeTodayCoopCount = coopCount
                }
            }
        }

        // Reflect live unsaved edits for the currently selected worker & garden on Today
        if (activeWorkerId != null && activeGardenOwnerId != null) {
            val livePrice = getWorkerPricePerKg(
                prefs = prefs,
                uid = uid,
                workerId = activeWorkerId,
                activeWorkerId = activeWorkerId,
                activeSelectedPrice = activeSelectedPrice,
            )
            val delta = liveDailyTotalKg - savedActiveTodayKg
            val nextToday = max(0.0, liveDailyTotalKg)
            val nextTodayIncome = ((nextToday * livePrice * 1000.0) / activeTodayCoopCount).roundToLong()
            if (nextToday > 0.0) todayMap[activeWorkerId] = nextToday to nextTodayIncome
            else todayMap.remove(activeWorkerId)

            val prevTotal = totalMap[activeWorkerId] ?: (0.0 to 0L)
            val nextTotal = max(0.0, prevTotal.first + delta)
            val nextTotalIncome = max(0L, prevTotal.second - savedActiveTodayIncome + nextTodayIncome)
            if (nextTotal > 0.0) totalMap[activeWorkerId] = nextTotal to nextTotalIncome
            else totalMap.remove(activeWorkerId)
        }

        fun buildList(map: Map<Int, Pair<Double, Long>>): List<RankedTeam> =
            map.entries
                .filter { it.value.first > 0.0 }
                .map { (wId, agg) ->
                    RankedTeam(
                        workerId = wId,
                        name = workerNameMap[wId] ?: "#$wId",
                        kg = (agg.first * 10.0).roundToInt() / 10.0,
                        income = agg.second,
                    )
                }
                .sortedWith(compareByDescending<RankedTeam> { it.kg }.thenByDescending { it.income })

        buildList(todayMap) to buildList(totalMap)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .themeSurface(RoundedCornerShape(24.dp), elevation = 6.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(CN.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    IcoTrophy(size = 14.dp, tint = CN.accent)
                }
                Text(
                    text = t("team_ranking_title"),
                    color = CN.ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                    fontFamily = CN.fontRounded,
                )
            }
            if (todayRanks.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 140.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(CN.well)
                        .padding(horizontal = 8.dp, vertical = 2.dp), // px-2 py-0.5
                ) {
                    Text(
                        text = "${t("ranking_leader_label")}: ${todayRanks[0].name}",
                        color = CN.secondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp), // gap-2
        ) {
            RankColumnPanel(
                prefs = prefs,
                title = t("legend_today"),
                items = todayRanks,
                activeWorkerId = activeWorkerId,
                accentLabel = true,
                modifier = Modifier.weight(1f),
            )
            RankColumnPanel(
                prefs = prefs,
                title = t("tong_label"),
                items = totalRanks,
                activeWorkerId = activeWorkerId,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
