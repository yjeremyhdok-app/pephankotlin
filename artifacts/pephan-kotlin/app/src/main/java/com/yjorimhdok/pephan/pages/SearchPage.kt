package com.yjorimhdok.pephan.pages

import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.WorkerAvatarIcon
import com.yjorimhdok.pephan.components.icons.IcoBack
import com.yjorimhdok.pephan.components.icons.IcoClose
import com.yjorimhdok.pephan.components.icons.IcoLich
import com.yjorimhdok.pephan.components.icons.IcoNguoi
import com.yjorimhdok.pephan.components.icons.IcoSearch
import com.yjorimhdok.pephan.components.ui.EmptyState
import com.yjorimhdok.pephan.hooks.DayStatus
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLamCong
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.LocalGardenOwner
import com.yjorimhdok.pephan.lib.LocalWorker
import com.yjorimhdok.pephan.lib.getDayName
import com.yjorimhdok.pephan.theme.CN
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/search.tsx
 */
private const val CUSTOM_JOBS_KEY = "pephan_custom_hai_khoans"
private const val RECENT_SEARCHES_KEY = "pephan_recent_searches"

private fun getCustomJobLabel(prefs: SharedPreferences, key: String): String = try {
    val arr = JSONArray(prefs.getString(CUSTOM_JOBS_KEY, "[]") ?: "[]")
    var label = key
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i)
        if (o?.optString("key") == key) {
            label = o.optString("label", key)
            break
        }
    }
    label
} catch (_: Throwable) {
    key
}

private fun getCalcTypeForJob(prefs: SharedPreferences, key: String): String? = try {
    val arr = JSONArray(prefs.getString(CUSTOM_JOBS_KEY, "[]") ?: "[]")
    var ct: String? = null
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i)
        if (o?.optString("key") == key) {
            ct = if (o.has("calcType") && !o.isNull("calcType")) o.optString("calcType") else null
            break
        }
    }
    ct
} catch (_: Throwable) {
    null
}

private fun isCustomJob(jt: String?): Boolean =
    !jt.isNullOrEmpty() && jt != "hai_ca_phe" && jt != "hai_tieu" && jt != "lam_cong"

private data class FlatSearchItem(
    val id: Int,
    val date: String,
    val workerName: String,
    val gardenOwnerName: String,
    val workerId: Int,
    val gardenOwnerId: Int,
    val sourceType: String? = null, // "khoan" | "ngay" | "lam_cong"
    val jobType: String? = null,
    val calcType: String? = null,
)

private fun deduplicateKhoanItems(items: List<FlatSearchItem>): List<FlatSearchItem> {
    val groups = linkedMapOf<String, MutableList<FlatSearchItem>>()
    for (item in items) {
        val key = "${item.workerId}|${item.gardenOwnerId}|${item.date}|${item.jobType.orEmpty()}"
        groups.getOrPut(key) { mutableListOf() }.add(item)
    }
    val out = mutableListOf<FlatSearchItem>()
    for (group in groups.values) {
        val hasNonNull = group.any { it.calcType != null }
        if (hasNonNull) out.addAll(group.filter { it.calcType != null })
        else out.addAll(group)
    }
    return out
}

private fun getRecentSearches(prefs: SharedPreferences): List<String> = try {
    val arr = JSONArray(prefs.getString(RECENT_SEARCHES_KEY, "[]") ?: "[]")
    buildList {
        for (i in 0 until minOf(5, arr.length())) {
            val s = arr.optString(i)
            if (s.isNotEmpty()) add(s)
        }
    }
} catch (_: Throwable) {
    emptyList()
}

private fun addRecentSearch(prefs: SharedPreferences, q: String) {
    if (q.isEmpty()) return
    val filtered = getRecentSearches(prefs).filter { it != q }.toMutableList()
    filtered.add(0, q)
    val arr = JSONArray()
    filtered.take(5).forEach { arr.put(it) }
    prefs.edit().putString(RECENT_SEARCHES_KEY, arr.toString()).apply()
}

private fun removeRecentSearch(prefs: SharedPreferences, q: String) {
    val filtered = getRecentSearches(prefs).filter { it != q }
    val arr = JSONArray()
    filtered.forEach { arr.put(it) }
    prefs.edit().putString(RECENT_SEARCHES_KEY, arr.toString()).apply()
}

private fun normalizeSearchText(input: String): String {
    val lowered = input.trim().lowercase(Locale.ROOT)
    val nfd = Normalizer.normalize(lowered, Normalizer.Form.NFD)
    return nfd
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .replace('đ', 'd')
        .replace('Đ', 'd')
}

private fun tryParseDate(raw: String): String? {
    val q = raw.trim().replace('-', '/')
    val outFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    try {
        val f1 = SimpleDateFormat("d/M/yyyy", Locale.US).apply { isLenient = false }
        val d = f1.parse(q)
        if (d != null && Regex("^\\d{1,2}/\\d{1,2}/\\d{4}$").matches(q)) return outFmt.format(d)
    } catch (_: Throwable) {}
    try {
        val match = Regex("^(\\d{1,2})/(\\d{1,2})$").matchEntire(q)
        if (match != null) {
            val day = match.groupValues[1].toIntOrNull()
            val month = match.groupValues[2].toIntOrNull()
            if (day != null && month != null && month in 1..12 && day in 1..31) {
                val cal = Calendar.getInstance()
                val year = cal.get(Calendar.YEAR)
                cal.isLenient = false
                cal.set(year, month - 1, day, 0, 0, 0)
                return outFmt.format(cal.time)
            }
        }
    } catch (_: Throwable) {}
    val isoCandidate = raw.trim()
    if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(isoCandidate)) return isoCandidate
    return null
}

private fun formatIsoDmy(iso: String): String = try {
    val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso.take(10))
    if (d != null) SimpleDateFormat("dd/MM/yyyy", Locale.US).format(d) else iso
} catch (_: Throwable) {
    iso
}

@Composable
private fun SearchChevronRight(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawPath(
                Path().apply { moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f) },
                color,
                style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun SearchListIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(8f, 6f), Offset(21f, 6f), 2f, StrokeCap.Round)
            drawLine(color, Offset(8f, 12f), Offset(21f, 12f), 2f, StrokeCap.Round)
            drawLine(color, Offset(8f, 18f), Offset(21f, 18f), 2f, StrokeCap.Round)
            drawCircle(color, 1.2f, Offset(3.5f, 6f))
            drawCircle(color, 1.2f, Offset(3.5f, 12f))
            drawCircle(color, 1.2f, Offset(3.5f, 18f))
        }
    }
}

@Composable
private fun SearchXIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), 2.2f, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), 2.2f, StrokeCap.Round)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchPage(
    prefs: SharedPreferences,
    onNavigate: (String) -> Unit,
    onClose: (() -> Unit)? = null,
) {
    var query by remember { mutableStateOf("") }
    var view by remember { mutableStateOf("search") } // "search" | "results"
    var recentSearches by remember { mutableStateOf(getRecentSearches(prefs)) }
    val focusRequester = remember { FocusRequester() }

    val appState = useAppState()
    val localData = useLocalData()
    val lamCong = useLamCong()
    val t = useT()

    val jobType = appState.jobType
    val workerId = appState.workerId
    val gardenOwnerId = appState.gardenOwnerId
    val isLamCong = jobType == "lam_cong"
    val isHarvestJob = jobType == "hai_ca_phe" || jobType == "hai_tieu"
    val workers = localData.workers
    val gardenOwners = localData.gardenOwners
    val allRecords = localData.allRecords
    val attendance = lamCong.attendance

    LaunchedEffect(Unit) {
        localData.reloadAll()
        try { focusRequester.requestFocus() } catch (_: Throwable) {}
    }
    LaunchedEffect(query) {
        view = "search"
    }

    val q = query.trim().lowercase(Locale.ROOT)
    val qNorm = normalizeSearchText(query)
    val dateTarget = if (q.isNotEmpty()) tryParseDate(q) else null

    val (flatItems, label) = remember(q, qNorm, dateTarget, isLamCong, isHarvestJob, attendance, allRecords, workers, gardenOwners, workerId, gardenOwnerId, jobType) {
        if (q.isEmpty()) return@remember null to ""

        if (isLamCong) {
            val dateStr = dateTarget?.let { formatIsoDmy(it) }
            if (dateTarget != null) {
                val entry = attendance[dateTarget]
                if (entry?.status != DayStatus.Worked) {
                    return@remember emptyList<FlatSearchItem>() to "${t("day_num")} $dateStr"
                }
                val wName = entry.workerName ?: workers.find { it.id == workerId }?.name ?: "?"
                val gName = entry.gardenOwnerName ?: gardenOwners.find { it.id == gardenOwnerId }?.name ?: "?"
                return@remember listOf(
                    FlatSearchItem(0, dateTarget, wName, gName, workerId ?: 0, gardenOwnerId ?: 0),
                ) to "${t("day_num")} $dateStr"
            }
            val workerMatch = workers.find { normalizeSearchText(it.name).contains(qNorm) }
            val ownerMatch = gardenOwners.find { normalizeSearchText(it.name).contains(qNorm) }
            val workedItems = attendance.entries
                .filter { (_, entry) ->
                    entry.status == DayStatus.Worked && (
                        (workerMatch != null && (entry.workerName.isNullOrEmpty() || normalizeSearchText(entry.workerName).contains(qNorm))) ||
                            (ownerMatch != null && (entry.gardenOwnerName.isNullOrEmpty() || normalizeSearchText(entry.gardenOwnerName).contains(qNorm))) ||
                            (!entry.workerName.isNullOrEmpty() && normalizeSearchText(entry.workerName).contains(qNorm)) ||
                            (!entry.gardenOwnerName.isNullOrEmpty() && normalizeSearchText(entry.gardenOwnerName).contains(qNorm))
                        )
                }
                .sortedByDescending { it.key }
                .map { (date, entry) ->
                    FlatSearchItem(
                        id = 0,
                        date = date,
                        workerName = entry.workerName ?: workerMatch?.name ?: workers.find { it.id == workerId }?.name ?: "?",
                        gardenOwnerName = entry.gardenOwnerName ?: ownerMatch?.name ?: gardenOwners.find { it.id == gardenOwnerId }?.name ?: "?",
                        workerId = workerMatch?.id ?: workerId ?: 0,
                        gardenOwnerId = ownerMatch?.id ?: gardenOwnerId ?: 0,
                    )
                }
            val displayLabel = workerMatch?.name ?: ownerMatch?.name ?: query.trim()
            return@remember workedItems to "\"$displayLabel\""
        }

        if (dateTarget != null) {
            val dateStr = formatIsoDmy(dateTarget)
            val khoanItems = allRecords
                .filter { it.date.take(10) == dateTarget }
                .sortedByDescending { it.id }
                .map { r ->
                    FlatSearchItem(
                        id = r.id,
                        date = r.date.take(10),
                        workerName = workers.find { it.id == r.workerId }?.name ?: "?",
                        gardenOwnerName = gardenOwners.find { it.id == r.gardenOwnerId }?.name ?: "?",
                        workerId = r.workerId,
                        gardenOwnerId = r.gardenOwnerId,
                        sourceType = "khoan",
                        jobType = r.jobType ?: jobType,
                        calcType = r.calcType,
                    )
                }
            val ngayItems = mutableListOf<FlatSearchItem>()
            if (isHarvestJob && khoanItems.isEmpty()) {
                val entry = attendance[dateTarget]
                if (entry?.status == DayStatus.Worked) {
                    val wName = entry.workerName ?: workers.find { it.id == workerId }?.name ?: "?"
                    val gName = entry.gardenOwnerName ?: gardenOwners.find { it.id == gardenOwnerId }?.name ?: "?"
                    ngayItems.add(FlatSearchItem(-1, dateTarget, wName, gName, workerId ?: 0, gardenOwnerId ?: 0, "ngay", jobType))
                }
            }
            return@remember (deduplicateKhoanItems(khoanItems) + ngayItems) to "${t("day_num")} $dateStr"
        }

        val matchedWorkerIds = workers.filter { normalizeSearchText(it.name).contains(qNorm) }.map { it.id }.toSet()
        val matchedOwnerIds = gardenOwners.filter { normalizeSearchText(it.name).contains(qNorm) }.map { it.id }.toSet()
        if (matchedWorkerIds.isEmpty() && matchedOwnerIds.isEmpty()) {
            return@remember emptyList<FlatSearchItem>() to "\"${query.trim()}\""
        }

        val khoanMatched = allRecords
            .filter { it.workerId in matchedWorkerIds || it.gardenOwnerId in matchedOwnerIds }
            .sortedByDescending { it.date }
            .map { r ->
                FlatSearchItem(
                    id = r.id,
                    date = r.date.take(10),
                    workerName = workers.find { it.id == r.workerId }?.name ?: "?",
                    gardenOwnerName = gardenOwners.find { it.id == r.gardenOwnerId }?.name ?: "?",
                    workerId = r.workerId,
                    gardenOwnerId = r.gardenOwnerId,
                    sourceType = "khoan",
                    jobType = r.jobType ?: jobType,
                    calcType = r.calcType,
                )
            }
        val ngayMatched = mutableListOf<FlatSearchItem>()
        if (isHarvestJob) {
            val khoanDates = khoanMatched.map { it.date }.toSet()
            attendance.entries
                .filter { (date, entry) ->
                    date !in khoanDates &&
                        entry.status == DayStatus.Worked && (
                        (!entry.workerName.isNullOrEmpty() && matchedWorkerIds.any { id ->
                            val wn = workers.find { it.id == id }?.name.orEmpty()
                            wn.isNotEmpty() && normalizeSearchText(wn) == normalizeSearchText(entry.workerName)
                        }) || (!entry.gardenOwnerName.isNullOrEmpty() && matchedOwnerIds.any { id ->
                            val gn = gardenOwners.find { it.id == id }?.name.orEmpty()
                            gn.isNotEmpty() && normalizeSearchText(gn) == normalizeSearchText(entry.gardenOwnerName)
                        })
                        )
                }
                .sortedByDescending { it.key }
                .forEach { (date, entry) ->
                    ngayMatched.add(
                        FlatSearchItem(
                            id = -1,
                            date = date,
                            workerName = entry.workerName ?: "?",
                            gardenOwnerName = entry.gardenOwnerName ?: gardenOwners.find { it.id == gardenOwnerId }?.name ?: "?",
                            workerId = workerId ?: 0,
                            gardenOwnerId = gardenOwnerId ?: 0,
                            sourceType = "ngay",
                            jobType = jobType,
                        ),
                    )
                }
        }
        val combined = (deduplicateKhoanItems(khoanMatched) + ngayMatched).sortedByDescending { it.date }
        val matchedNames = (
            workers.filter { it.id in matchedWorkerIds }.map { it.name } +
                gardenOwners.filter { it.id in matchedOwnerIds }.map { it.name }
            ).distinct().joinToString(", ")
        combined to "\"$matchedNames\""
    }

    val lamChungMap = remember(flatItems) {
        val items = flatItems ?: return@remember emptyMap<Int, List<String>>()
        val groups = linkedMapOf<String, MutableList<Int>>()
        items.forEachIndexed { idx, item ->
            val key = "${item.date}|${item.gardenOwnerId}|${item.jobType.orEmpty()}|${item.calcType.orEmpty()}"
            groups.getOrPut(key) { mutableListOf() }.add(idx)
        }
        val map = mutableMapOf<Int, List<String>>()
        for (idxs in groups.values) {
            if (idxs.size >= 2) {
                idxs.forEach { i ->
                    map[i] = idxs.filter { it != i }
                        .mapNotNull { j -> items[j].workerName.takeIf { it.isNotEmpty() && it != "?" } }
                }
            }
        }
        map
    }

    fun goToHistory(item: FlatSearchItem) {
        if (!item.jobType.isNullOrEmpty() && item.jobType != jobType) appState.setJobType(item.jobType)
        appState.setWorkerId(item.workerId)
        appState.setGardenOwnerId(item.gardenOwnerId)
        appState.historyHighlight = if (item.sourceType == "ngay") "ngay-${item.date}" else item.date
        onClose?.invoke()
        onNavigate("/history")
    }

    val currentWorkerName = workers.find { it.id == workerId }?.name
    val currentGardenName = gardenOwners.find { it.id == gardenOwnerId }?.name

    fun resolveWorkerName(stored: String, id: Int): String {
        if (stored.isNotEmpty() && stored != "?") return stored
        return workers.find { it.id == id }?.name ?: "?"
    }

    fun resolveGardenName(stored: String, id: Int): String {
        if (stored.isNotEmpty() && stored != "?") return stored
        return gardenOwners.find { it.id == id }?.name ?: "?"
    }

    fun resolveLC(stored: String, isSelf: Boolean): String {
        if (stored.isNotEmpty() && stored != "?") return stored
        return (if (isSelf) currentWorkerName else currentGardenName) ?: "?"
    }

    @Composable
    fun BadgePill(text: String, accent: Boolean = false) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = CN.fontRounded,
            color = if (accent) CN.accent else CN.ink,
            modifier = Modifier
                .clip(CircleShape)
                .background(if (accent) CN.accentSoft else CN.well)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }

    @Composable
    fun BadgesRow(item: FlatSearchItem, idx: Int) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (item.jobType == "hai_ca_phe") BadgePill(t("job_hai_ca_phe"))
            if (item.jobType == "hai_tieu") BadgePill(t("job_hai_tieu"))
            if (item.jobType == "lam_cong") BadgePill(t("job_lam_cong"))
            if (isCustomJob(item.jobType)) {
                BadgePill(getCustomJobLabel(prefs, item.jobType!!))
                val ct = item.calcType ?: getCalcTypeForJob(prefs, item.jobType)
                val lbl = when (ct) {
                    "ho" -> t("calc_type_label_ho")
                    "bao" -> t("calc_type_label_bao")
                    "san_luong_kg" -> t("calc_type_label_sl_kg")
                    "sao_hecta" -> t("calc_type_label_sao")
                    "kg" -> t("calc_type_label_kg")
                    else -> null
                }
                if (lbl != null) BadgePill(lbl)
            }
            if (item.sourceType == "ngay") BadgePill(t("badge_hai_ngay"))
            if (item.sourceType == "khoan" && !isCustomJob(item.jobType) && item.jobType != "lam_cong") {
                BadgePill(t("badge_hai_khoan"))
            }
            lamChungMap[idx]?.let { partners ->
                val suffix = if (partners.isNotEmpty()) " & ${partners.joinToString(", ")}" else ""
                BadgePill("${t("lam_chung_badge")}$suffix", accent = true)
            }
        }
    }

    val inFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CN.canvas),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (view == "results" && flatItems != null) {
            Column(
                modifier = Modifier
                    .widthIn(max = 672.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 128.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CN.surface)
                            .clickable { view = "search" },
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoBack(size = 18.dp, tint = CN.ink)
                    }
                    Column {
                        Text(
                            text = "${flatItems.size} ${t("search_count")}",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                        )
                        Text(
                            text = label,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            color = CN.secondary,
                        )
                    }
                }

                if (flatItems.isEmpty()) {
                    EmptyState(
                        variant = "records",
                        title = t("search_no_data"),
                        description = label,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        flatItems.forEachIndexed { idx, item ->
                            val dateObj = try { inFmt.parse(item.date.take(10)) } catch (_: Throwable) { null }
                            val dayName = if (dateObj != null) getDayName(dateObj, t) else ""
                            val dateStr = formatIsoDmy(item.date)
                            val displayWorker = if (isLamCong) resolveLC(item.workerName, true) else resolveWorkerName(item.workerName, item.workerId)
                            val displayGarden = if (isLamCong) resolveLC(item.gardenOwnerName, false) else resolveGardenName(item.gardenOwnerName, item.gardenOwnerId)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(CN.surface)
                                    .clickable { goToHistory(item) }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                WorkerAvatarIcon(prefs = prefs, size = 42.dp, workerId = item.workerId)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$dayName, $dateStr",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        color = CN.ink,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "$displayWorker · $displayGarden",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontBody,
                                        color = CN.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    BadgesRow(item, idx)
                                }
                                SearchChevronRight(size = 16.dp, color = CN.tertiary)
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 672.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(CN.surface)
                        .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IcoSearch(size = 18.dp, tint = CN.secondary)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (!flatItems.isNullOrEmpty()) {
                                    addRecentSearch(prefs, query.trim())
                                    recentSearches = getRecentSearches(prefs)
                                    view = "results"
                                }
                            },
                        ),
                        textStyle = TextStyle(
                            color = CN.ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = CN.fontRounded,
                        ),
                        cursorBrush = SolidColor(CN.accent),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                        decorationBox = { inner ->
                            Box {
                                if (query.isEmpty()) {
                                    Text(
                                        text = if (isLamCong) t("search_ph_lc") else t("search_ph_hai"),
                                        color = CN.tertiary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable { query = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoClose(size = 16.dp, tint = CN.secondary)
                        }
                    }
                }

                // Hints
                if (q.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = t("search_hint_title").uppercase(Locale.ROOT),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            fontFamily = CN.fontRounded,
                            color = CN.secondary,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(CN.surface)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(CN.well),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    IcoLich(size = 21.dp, tint = CN.ink)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = t("search_hint_date"),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        color = CN.ink,
                                    )
                                    Text(
                                        text = t("search_hint_date_ex"),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontBody,
                                        color = CN.secondary,
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = CN.canvas)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(CN.well),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    IcoNguoi(size = 21.dp, tint = CN.ink)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = t("search_hint_worker"),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        color = CN.ink,
                                    )
                                    Text(
                                        text = t("search_hint_worker_ex"),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontBody,
                                        color = CN.secondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Results preview
                if (q.isNotEmpty() && flatItems != null) {
                    if (flatItems.isEmpty()) {
                        EmptyState(
                            variant = "search",
                            title = t("search_no_result"),
                            description = label,
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(CN.surface)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row {
                                        Text(
                                            text = "${t("search_found")} ",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                            color = CN.ink,
                                        )
                                        Text(
                                            text = "${flatItems.size} ${t("search_count")}",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                            color = CN.accent,
                                        )
                                    }
                                    Text(
                                        text = "${t("search_for")} $label",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontBody,
                                        color = CN.secondary,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(CN.well),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SearchListIcon(size = 20.dp, color = CN.ink)
                                }
                            }

                            flatItems.take(3).forEachIndexed { idx, item ->
                                val displayWorker = if (isLamCong) resolveLC(item.workerName, true) else resolveWorkerName(item.workerName, item.workerId)
                                val displayGarden = if (isLamCong) resolveLC(item.gardenOwnerName, false) else resolveGardenName(item.gardenOwnerName, item.gardenOwnerId)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(CN.canvas)
                                        .clickable { goToHistory(item) }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    WorkerAvatarIcon(prefs = prefs, size = 36.dp, workerId = item.workerId)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = displayWorker,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                color = CN.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            Text(
                                                text = formatIsoDmy(item.date),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
                                                color = CN.secondary,
                                            )
                                        }
                                        Text(
                                            text = displayGarden,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = CN.fontBody,
                                            color = CN.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        BadgesRow(item, idx)
                                    }
                                    SearchChevronRight(size = 16.dp, color = CN.tertiary)
                                }
                            }

                            if (flatItems.size > 3) {
                                Text(
                                    text = "${t("search_and")} ${flatItems.size - 3} ${t("search_more")}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = CN.fontRounded,
                                    color = CN.secondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(CN.ink)
                                    .clickable {
                                        addRecentSearch(prefs, query.trim())
                                        recentSearches = getRecentSearches(prefs)
                                        view = "results"
                                    }
                                    .padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                SearchListIcon(size = 18.dp, color = CN.inkInverse)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = t("search_view"),
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    color = CN.inkInverse,
                                )
                                Spacer(Modifier.width(6.dp))
                                SearchChevronRight(size = 18.dp, color = CN.inkInverse)
                            }
                        }
                    }
                }

                // Recent searches
                if (q.isEmpty() && recentSearches.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = t("search_recent").uppercase(Locale.ROOT),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            fontFamily = CN.fontRounded,
                            color = CN.secondary,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            recentSearches.forEach { s ->
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(CN.surface)
                                        .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = s,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        color = CN.ink,
                                        modifier = Modifier.clickable { query = s },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                removeRecentSearch(prefs, s)
                                                recentSearches = getRecentSearches(prefs)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        SearchXIcon(size = 14.dp, color = CN.tertiary)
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
