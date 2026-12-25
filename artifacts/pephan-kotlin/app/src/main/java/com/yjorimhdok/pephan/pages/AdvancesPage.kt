package com.yjorimhdok.pephan.pages

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.components.PinDialog
import com.yjorimhdok.pephan.components.PinDialogFlow
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.cornernook.PephanLogoVariant
import com.yjorimhdok.pephan.theme.CNMotion
import com.yjorimhdok.pephan.components.icons.IcoCart
import com.yjorimhdok.pephan.components.icons.IcoCheck
import com.yjorimhdok.pephan.components.icons.IcoClose
import com.yjorimhdok.pephan.components.icons.IcoPaidBadge
import com.yjorimhdok.pephan.components.icons.IcoPlus
import com.yjorimhdok.pephan.components.icons.IcoPrint
import com.yjorimhdok.pephan.components.rememberAvatarBitmap
import com.yjorimhdok.pephan.components.rememberOwnerAvatar
import com.yjorimhdok.pephan.components.rememberWorkerAvatar
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.AdvanceShareLike
import com.yjorimhdok.pephan.lib.DEFAULT_WORKER_HEADCOUNT
import com.yjorimhdok.pephan.lib.JOB_TYPES
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.PrintPreviewController
import com.yjorimhdok.pephan.lib.computeAdvanceShare
import com.yjorimhdok.pephan.lib.getWorkerHeadcount
import com.yjorimhdok.pephan.lib.hasPin
import com.yjorimhdok.pephan.lib.loadWorkerHeadcounts
import com.yjorimhdok.pephan.lib.saveWorkerHeadcounts
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/advances.tsx
 */
private data class AdvanceItem(
    val id: String,
    val name: String,
    val quantity: String,
    val price: Long,
    val date: String,
    val sharedWorkerIds: List<Int>? = null,
    val sharedWorkerCounts: Map<Int, Int>? = null,
    val paid: Boolean = false,
    val paidAt: String? = null,
)

private data class AdvanceEntry(
    val item: AdvanceItem,
    val ownerId: Int,
    val workerId: Int,
    val isShared: Boolean,
    val participantIds: List<Int>,
)

private data class HeadcountSheetState(
    val mode: String, // "add" | "edit"
    val workerId: Int,
    val workerName: String,
)

private data class SharedMetaPart(
    val id: Int,
    val name: String,
    val count: Int,
    val hasWeights: Boolean,
    val shareAmt: Double,
)

private data class SharedMeta(
    val totalPeople: Int,
    val hasWeights: Boolean,
    val parts: List<SharedMetaPart>,
)

private fun buildAdvanceKey(ownerId: Int?, workerId: Int?): String =
    "pephan_advances_${ownerId ?: 0}_${workerId ?: 0}"

private fun loadAdvanceItems(prefs: SharedPreferences, key: String): List<AdvanceItem> {
    return try {
        val raw = prefs.getString(key, null) ?: return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.optJSONObject(i) ?: return@List null
            val sharedIds = obj.optJSONArray("sharedWorkerIds")?.let { sa ->
                List(sa.length()) { si -> sa.optInt(si) }.filter { it > 0 }.distinct()
            }?.takeIf { it.isNotEmpty() }
            val sharedCounts = obj.optJSONObject("sharedWorkerCounts")?.let { sc ->
                val map = mutableMapOf<Int, Int>()
                val keys = sc.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val id = k.toIntOrNull()
                    if (id != null && !sc.isNull(k)) map[id] = sc.optInt(k)
                }
                map
            }?.takeIf { it.isNotEmpty() }
            val qty = when {
                !obj.has("quantity") || obj.isNull("quantity") -> ""
                else -> obj.opt("quantity")?.toString().orEmpty()
            }
            AdvanceItem(
                id = obj.optString("id"),
                name = obj.optString("name"),
                quantity = qty,
                price = obj.optDouble("price", 0.0).roundToLong(),
                date = obj.optString("date"),
                sharedWorkerIds = sharedIds,
                sharedWorkerCounts = sharedCounts,
                paid = obj.optBoolean("paid", false),
                paidAt = if (obj.has("paidAt") && !obj.isNull("paidAt")) obj.optString("paidAt").takeIf { it.isNotEmpty() } else null,
            )
        }.filterNotNull()
    } catch (_: Throwable) {
        emptyList()
    }
}

private fun saveAdvanceItems(prefs: SharedPreferences, key: String, items: List<AdvanceItem>) {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(JSONObject().apply {
            put("id", item.id)
            put("name", item.name)
            put("quantity", item.quantity)
            put("price", item.price)
            put("date", item.date)
            if (!item.sharedWorkerIds.isNullOrEmpty()) {
                put("sharedWorkerIds", JSONArray().apply { item.sharedWorkerIds.forEach { put(it) } })
            }
            if (!item.sharedWorkerCounts.isNullOrEmpty()) {
                put("sharedWorkerCounts", JSONObject().apply {
                    item.sharedWorkerCounts.forEach { (k, v) -> put(k.toString(), v) }
                })
            }
            if (item.paid) put("paid", true) else put("paid", false)
            if (!item.paidAt.isNullOrEmpty()) put("paidAt", item.paidAt)
        })
    }
    prefs.edit().putString(key, arr.toString()).apply()
}

private fun loadAllAdvanceEntries(prefs: SharedPreferences): List<AdvanceEntry> {
    val individualEntries = mutableListOf<AdvanceEntry>()
    val sharedMap = linkedMapOf<String, AdvanceEntry>()
    val regex = Regex("^pephan_advances_(\\d+)_(\\d+)$")

    for (key in prefs.all.keys) {
        val m = regex.matchEntire(key) ?: continue
        val ownerId = m.groupValues[1].toIntOrNull() ?: continue
        val wId = m.groupValues[2].toIntOrNull() ?: continue
        if (ownerId == 0 || wId == 0) continue

        for (item in loadAdvanceItems(prefs, key)) {
            val sharedIds = item.sharedWorkerIds?.filter { it > 0 }?.distinct().orEmpty()
            if (sharedIds.size > 1) {
                val dedupeKey = "$ownerId:${item.id}"
                val existing = sharedMap[dedupeKey]
                if (existing == null) {
                    sharedMap[dedupeKey] = AdvanceEntry(
                        item = item.copy(sharedWorkerIds = sharedIds),
                        ownerId = ownerId,
                        workerId = sharedIds.first(),
                        isShared = true,
                        participantIds = sharedIds,
                    )
                } else {
                    val merged = (existing.participantIds + sharedIds + wId).distinct()
                    sharedMap[dedupeKey] = existing.copy(
                        participantIds = merged,
                        item = existing.item.copy(sharedWorkerIds = merged),
                    )
                }
            } else {
                individualEntries.add(
                    AdvanceEntry(
                        item = item,
                        ownerId = ownerId,
                        workerId = wId,
                        isShared = false,
                        participantIds = listOf(wId),
                    ),
                )
            }
        }
    }

    val sortNewest = Comparator<AdvanceEntry> { a, b ->
        val na = a.item.id.toLongOrNull()
        val nb = b.item.id.toLongOrNull()
        if (na != null && nb != null && na != nb) nb.compareTo(na)
        else b.item.id.compareTo(a.item.id)
    }

    individualEntries.sortWith(sortNewest)
    val sharedEntries = sharedMap.values.sortedWith(sortNewest)
    return individualEntries + sharedEntries
}

private fun advCustomJobLabel(prefs: SharedPreferences, key: String): String =
    try {
        val raw = prefs.getString(KEYS.customJobs, "[]") ?: "[]"
        val arr = JSONArray(raw)
        var found: String? = null
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("key") == key) {
                found = obj.optString("label")
                break
            }
        }
        found ?: key
    } catch (_: Throwable) {
        key
    }

private fun advShortMoney(amount: Double): String {
    val k = Math.round((amount / 1000.0) * 10.0) / 10.0
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    nf.maximumFractionDigits = 1
    return nf.format(k) + "k"
}

private fun advFullMoney(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    nf.maximumFractionDigits = 0
    return nf.format(amount) + "k"
}

private fun advFmtVi(value: Double, maxFraction: Int = 1): String {
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    nf.maximumFractionDigits = maxFraction
    return nf.format(value)
}

@Composable
private fun AdvWorkerFabIcon(
    prefs: SharedPreferences,
    size: Dp = 20.dp,
    onDark: Boolean = false,
    workerId: Int? = null,
) {
    val src = rememberWorkerAvatar(prefs, workerId)
    val bmp = rememberAvatarBitmap(src)
    val iconSize = size * 0.58f
    if (bmp != null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (onDark) CN.surface else CN.ink)
                .border(1.dp, if (onDark) CN.surface else CN.hairline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        return
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (onDark) CN.surface else CN.ink),
        contentAlignment = Alignment.Center,
    ) {
        val fg = if (onDark) CN.ink else CN.inkInverse
        Canvas(modifier = Modifier.size(iconSize)) {
            scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
                drawCircle(fg, 4.5f, Offset(12f, 8f))
                drawPath(
                    Path().apply {
                        moveTo(4.5f, 20.5f)
                        cubicTo(4.5f, 16.63f, 7.86f, 13.5f, 12f, 13.5f)
                        cubicTo(16.14f, 13.5f, 19.5f, 16.63f, 19.5f, 20.5f)
                    },
                    fg,
                )
            }
        }
    }
}

@Composable
private fun AdvOwnerFabIcon(
    prefs: SharedPreferences,
    size: Dp = 20.dp,
    onDark: Boolean = false,
    ownerId: Int? = null,
) {
    val src = rememberOwnerAvatar(prefs, ownerId)
    val bmp = rememberAvatarBitmap(src)
    val iconSize = size * 0.58f
    if (bmp != null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (onDark) CN.surface else CN.well)
                .border(1.dp, if (onDark) CN.surface else CN.accentSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        return
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (onDark) CN.surface else CN.well),
        contentAlignment = Alignment.Center,
    ) {
        val fg = CN.ink
        val ac = CN.accent
        Canvas(modifier = Modifier.size(iconSize)) {
            scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
                drawCircle(fg, 4f, Offset(11f, 9.5f))
                drawPath(
                    Path().apply {
                        moveTo(4f, 20.5f)
                        cubicTo(4f, 17f, 7.13f, 14f, 11f, 14f)
                        cubicTo(14.87f, 14f, 18f, 17f, 18f, 20.5f)
                    },
                    fg,
                )
                drawPath(
                    Path().apply {
                        moveTo(15f, 7.5f)
                        lineTo(16f, 5f)
                        lineTo(17.8f, 6.8f)
                        lineTo(19.6f, 4.5f)
                        lineTo(21f, 7f)
                        lineTo(21f, 10f)
                        lineTo(15f, 10f)
                        close()
                    },
                    ac,
                )
            }
        }
    }
}

@Composable
private fun AdvSharedFabIcon(size: Dp = 40.dp, solid: Boolean = true) {
    val iconSize = size * 0.58f
    val fg = if (solid) Color.White else CN.accent
    val bg = if (solid) CN.accent else CN.accentSoft
    val backAlpha = if (solid) 0.65f else 0.52f
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
        ) {
            scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
                drawCircle(fg.copy(alpha = backAlpha), 3.4f, Offset(16f, 9.4f))
                drawPath(
                    Path().apply {
                        moveTo(10.8f, 19.8f)
                        cubicTo(10.8f, 16.76f, 13.13f, 14.3f, 16f, 14.3f)
                        cubicTo(18.87f, 14.3f, 21.2f, 16.76f, 21.2f, 19.8f)
                        close()
                    },
                    fg.copy(alpha = backAlpha),
                )
                drawCircle(Color.Black, 4.5f, Offset(9.2f, 8.6f), blendMode = BlendMode.Clear)
                drawPath(
                    Path().apply {
                        moveTo(1.4f, 20.8f)
                        cubicTo(1.4f, 16.05f, 4.89f, 12.2f, 9.2f, 12.2f)
                        cubicTo(13.51f, 12.2f, 17f, 16.05f, 17f, 20.8f)
                        close()
                    },
                    Color.Black,
                    blendMode = BlendMode.Clear,
                )
                drawCircle(fg, 3.6f, Offset(9.2f, 8.6f))
                drawPath(
                    Path().apply {
                        moveTo(2.6f, 19.8f)
                        cubicTo(2.6f, 16.15f, 5.56f, 13.2f, 9.2f, 13.2f)
                        cubicTo(12.84f, 13.2f, 15.8f, 16.15f, 15.8f, 19.8f)
                        close()
                    },
                    fg,
                )
            }
        }
    }
}

@Composable
private fun AdvPencilIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(
                Path().apply {
                    moveTo(21.17f, 6.81f)
                    lineTo(17.19f, 2.83f)
                    lineTo(4f, 16.02f)
                    lineTo(3f, 21f)
                    lineTo(7.98f, 20f)
                    close()
                },
                color,
                style = s,
            )
            drawLine(color, Offset(15f, 5f), Offset(19f, 9f), 2f, StrokeCap.Round)
        }
    }
}

@Composable
private fun AdvTrashIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val s = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawLine(color, Offset(3f, 6f), Offset(21f, 6f), 2f, StrokeCap.Round)
            drawPath(
                Path().apply {
                    moveTo(19f, 6f); lineTo(19f, 20f)
                    cubicTo(19f, 21f, 18f, 22f, 17f, 22f)
                    lineTo(7f, 22f)
                    cubicTo(6f, 22f, 5f, 21f, 5f, 20f)
                    lineTo(5f, 6f)
                },
                color,
                style = s,
            )
            drawPath(
                Path().apply {
                    moveTo(8f, 6f); lineTo(8f, 4f)
                    cubicTo(8f, 3f, 9f, 2f, 10f, 2f)
                    lineTo(14f, 2f)
                    cubicTo(15f, 2f, 16f, 3f, 16f, 4f)
                    lineTo(16f, 6f)
                },
                color,
                style = s,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun AdvancesPage(
    prefs: SharedPreferences,
    onAdvancesChanged: (() -> Unit)? = null,
) {
    val appState = useAppState()
    val localData = useLocalData()
    val t = useT()
    val scope = rememberCoroutineScope()

    val gardenOwnerId = appState.gardenOwnerId
    val workerId = appState.workerId
    val jobType = appState.jobType
    val workers = localData.workers
    val gardenOwners = localData.gardenOwners

    var allEntries by remember { mutableStateOf(loadAllAdvanceEntries(prefs)) }
    var editingEntry by remember { mutableStateOf<AdvanceEntry?>(null) }
    var editOwnerId by remember { mutableStateOf<Int?>(null) }
    var editName by remember { mutableStateOf("") }
    var editQuantity by remember { mutableStateOf("") }
    var editPrice by remember { mutableStateOf("") }
    var editError by remember { mutableStateOf("") }

    var isWorkerSheetOpen by remember { mutableStateOf(false) }
    var isGardenSheetOpen by remember { mutableStateOf(false) }
    var validationMsg by remember { mutableStateOf<String?>(null) }

    var showAddDialog by remember { mutableStateOf(false) }
    var addName by remember { mutableStateOf("") }
    var addQuantity by remember { mutableStateOf("") }
    var addPrice by remember { mutableStateOf("") }
    var addError by remember { mutableStateOf("") }
    var addOwnerId by remember { mutableStateOf(gardenOwnerId) }
    var addSharedWorkerIds by remember { mutableStateOf<List<Int>>(emptyList()) }
    var editSharedWorkerIds by remember { mutableStateOf<List<Int>>(emptyList()) }

    var workerHeadcounts by remember { mutableStateOf(loadWorkerHeadcounts(prefs)) }
    var addSharedCounts by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var editSharedCounts by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var headcountSheet by remember { mutableStateOf<HeadcountSheetState?>(null) }
    var confirmPaidEntry by remember { mutableStateOf<AdvanceEntry?>(null) }

    var showPinVerify by remember { mutableStateOf(false) }
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun refreshEntries() {
        allEntries = loadAllAdvanceEntries(prefs)
    }

    LaunchedEffect(workers, gardenOwners) {
        refreshEntries()
    }

    fun showValidation(msg: String) {
        validationMsg = msg
        scope.launch {
            delay(2500)
            if (validationMsg == msg) validationMsg = null
        }
    }

    fun requirePin(action: () -> Unit) {
        if (hasPin(prefs)) {
            pendingPinAction = action
            showPinVerify = true
        } else {
            action()
        }
    }

    fun getWorkerName(id: Int): String = workers.firstOrNull { it.id == id }?.name ?: "#$id"
    fun getOwnerName(id: Int): String = gardenOwners.firstOrNull { it.id == id }?.name ?: "#$id"

    fun getDialogWorkerCount(mode: String, wid: Int): Int {
        val localMap = if (mode == "add") addSharedCounts else editSharedCounts
        if (localMap.containsKey(wid)) return getWorkerHeadcount(localMap, wid)
        return getWorkerHeadcount(workerHeadcounts, wid)
    }

    fun selectHeadcount(n: Int) {
        val sheet = headcountSheet ?: return
        val nextGlobal = workerHeadcounts + (sheet.workerId to n)
        workerHeadcounts = nextGlobal
        saveWorkerHeadcounts(prefs, nextGlobal)
        if (sheet.mode == "add") {
            addSharedCounts = addSharedCounts + (sheet.workerId to n)
        } else {
            editSharedCounts = editSharedCounts + (sheet.workerId to n)
        }
        headcountSheet = null
    }

    fun handleAdd() {
        val targetOwnerId = addOwnerId ?: gardenOwnerId
        val targetOwner = gardenOwners.firstOrNull { it.id == targetOwnerId }
        if (targetOwnerId == null || targetOwner == null) {
            addError = t("val_need_garden")
            return
        }
        val saveTargets = if (addSharedWorkerIds.isNotEmpty()) {
            addSharedWorkerIds
        } else if (workerId != null) {
            listOf(workerId)
        } else {
            emptyList()
        }
        if (saveTargets.isEmpty()) {
            addError = t("val_need_worker_lc")
            return
        }
        if (addName.trim().isEmpty()) {
            addError = t("adv_err_name")
            return
        }
        val parsedPrice = addPrice.replace(',', '.').toDoubleOrNull()
        if (parsedPrice == null || parsedPrice <= 0.0) {
            addError = t("adv_err_price")
            return
        }
        addError = ""

        val uniqueTargets = saveTargets.distinct()
        val shareWorkers = if (uniqueTargets.size > 1) uniqueTargets else null
        val shareCounts = shareWorkers?.associateWith { getDialogWorkerCount("add", it) }
        val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale("vi", "VN")).format(Date())
        val newItem = AdvanceItem(
            id = System.currentTimeMillis().toString(),
            name = addName.trim(),
            quantity = addQuantity.trim(),
            price = (parsedPrice * 1000.0).roundToLong(),
            date = dateStr,
            sharedWorkerIds = shareWorkers,
            sharedWorkerCounts = shareCounts,
        )

        for (wid in uniqueTargets) {
            val key = buildAdvanceKey(targetOwnerId, wid)
            val existing = loadAdvanceItems(prefs, key)
            saveAdvanceItems(prefs, key, listOf(newItem) + existing)
        }
        val nextViewWorkerId = if (workerId != null && workerId in uniqueTargets) workerId else uniqueTargets.first()
        if (targetOwnerId != gardenOwnerId) appState.setGardenOwnerId(targetOwnerId)
        if (nextViewWorkerId != workerId) appState.setWorkerId(nextViewWorkerId)
        refreshEntries()
        onAdvancesChanged?.invoke()
        addName = ""
        addQuantity = ""
        addPrice = ""
        showAddDialog = false
    }

    fun doDelete(entry: AdvanceEntry) {
        val targetIds = (entry.participantIds + entry.workerId).distinct()
        for (wid in targetIds) {
            val key = buildAdvanceKey(entry.ownerId, wid)
            val existing = loadAdvanceItems(prefs, key)
            saveAdvanceItems(prefs, key, existing.filterNot { it.id == entry.item.id })
        }
        refreshEntries()
        onAdvancesChanged?.invoke()
    }

    fun applyTogglePaid(entry: AdvanceEntry) {
        val nextPaid = !entry.item.paid
        val paidAt = if (nextPaid) SimpleDateFormat("dd/MM/yyyy", Locale("vi", "VN")).format(Date()) else null
        val targetIds = (entry.participantIds + entry.workerId).distinct()
        for (wid in targetIds) {
            val key = buildAdvanceKey(entry.ownerId, wid)
            val existing = loadAdvanceItems(prefs, key)
            saveAdvanceItems(
                prefs,
                key,
                existing.map { if (it.id == entry.item.id) it.copy(paid = nextPaid, paidAt = paidAt) else it },
            )
        }
        onAdvancesChanged?.invoke()
        refreshEntries()
        confirmPaidEntry = null
    }

    fun openEdit(entry: AdvanceEntry) {
        editingEntry = entry
        editOwnerId = entry.ownerId
        editName = entry.item.name
        editQuantity = entry.item.quantity
        val pk = entry.item.price / 1000.0
        editPrice = if (pk == pk.toLong().toDouble()) pk.toLong().toString() else pk.toString()
        editError = ""
        editSharedWorkerIds = entry.participantIds.ifEmpty { listOf(entry.workerId) }
        editSharedCounts = entry.item.sharedWorkerCounts.orEmpty()
    }

    fun handleEditSave() {
        val current = editingEntry ?: return
        if (editName.trim().isEmpty()) {
            editError = t("adv_err_edit_name")
            return
        }
        val parsedPrice = editPrice.replace(',', '.').toDoubleOrNull()
        if (parsedPrice == null || parsedPrice <= 0.0) {
            editError = t("adv_err_edit_price")
            return
        }
        val targetOwnerId = editOwnerId ?: current.ownerId
        val uniqueNewTargets = editSharedWorkerIds.ifEmpty { listOf(current.workerId) }.distinct()
        val newShared = if (uniqueNewTargets.size > 1) uniqueNewTargets else null
        val newCounts = newShared?.associateWith { getDialogWorkerCount("edit", it) }
        val updatedItem = current.item.copy(
            name = editName.trim(),
            quantity = editQuantity.trim(),
            price = (parsedPrice * 1000.0).roundToLong(),
            sharedWorkerIds = newShared,
            sharedWorkerCounts = newCounts,
        )

        val oldTargets = (current.participantIds + current.workerId).distinct()
        for (wid in oldTargets) {
            if (targetOwnerId != current.ownerId || wid !in uniqueNewTargets) {
                val oldKey = buildAdvanceKey(current.ownerId, wid)
                val existing = loadAdvanceItems(prefs, oldKey)
                saveAdvanceItems(prefs, oldKey, existing.filterNot { it.id == updatedItem.id })
            }
        }
        for (wid in uniqueNewTargets) {
            val key = buildAdvanceKey(targetOwnerId, wid)
            val existing = loadAdvanceItems(prefs, key)
            val has = existing.any { it.id == updatedItem.id }
            val nextList = if (has) {
                existing.map { if (it.id == updatedItem.id) updatedItem else it }
            } else {
                listOf(updatedItem) + existing
            }
            saveAdvanceItems(prefs, key, nextList)
        }
        refreshEntries()
        onAdvancesChanged?.invoke()
        editingEntry = null
    }

    val individualEntries = allEntries.filterNot { it.isShared }
    val sharedEntries = allEntries.filter { it.isShared }
    val distinctOwnerIds = allEntries.map { it.ownerId }.distinct()
    val showOwnerTag = distinctOwnerIds.size > 1

    val allWorkerIds = (
        workers.map { it.id } +
            individualEntries.map { it.workerId } +
            sharedEntries.flatMap { it.participantIds }
        ).distinct()

    fun getSharedMeta(item: AdvanceItem, participantIds: List<Int>): SharedMeta {
        val shareLike = AdvanceShareLike(
            price = item.price.toDouble(),
            sharedWorkerIds = item.sharedWorkerIds,
            sharedWorkerCounts = item.sharedWorkerCounts,
        )
        val firstShare = computeAdvanceShare(shareLike, participantIds.firstOrNull())
        val parts = participantIds.map { id ->
            val share = computeAdvanceShare(shareLike, id)
            SharedMetaPart(
                id = id,
                name = getWorkerName(id),
                count = share.workerParts,
                hasWeights = share.hasWeights,
                shareAmt = share.shareAmt,
            )
        }
        return SharedMeta(
            totalPeople = firstShare.totalParts,
            hasWeights = firstShare.hasWeights,
            parts = parts,
        )
    }

    data class WorkerAdvanceSummary(
        val id: Int,
        val name: String,
        val entries: List<AdvanceEntry>,
        val individualCount: Int,
        val unpaidCount: Int,
        val paidCount: Int,
        val individualTotal: Double,
        val sharedCount: Int,
        val sharedShareTotal: Double,
    )

    val workerSummaries = allWorkerIds.map { wid ->
        val entries = individualEntries.filter { it.workerId == wid }
        val unpaid = entries.filterNot { it.item.paid }
        val paidCount = entries.size - unpaid.size
        val individualTotal = unpaid.sumOf { it.item.price.toDouble() }
        val sharedCount = sharedEntries.count { !it.item.paid && wid in it.participantIds }
        val sharedShareTotal = sharedEntries.sumOf { e ->
            if (e.item.paid || wid !in e.participantIds) 0.0
            else computeAdvanceShare(
                AdvanceShareLike(
                    price = e.item.price.toDouble(),
                    sharedWorkerIds = e.item.sharedWorkerIds,
                    sharedWorkerCounts = e.item.sharedWorkerCounts,
                ),
                wid,
            ).shareAmt
        }
        WorkerAdvanceSummary(
            id = wid,
            name = getWorkerName(wid),
            entries = entries,
            individualCount = entries.size,
            unpaidCount = unpaid.size,
            paidCount = paidCount,
            individualTotal = individualTotal,
            sharedCount = sharedCount,
            sharedShareTotal = sharedShareTotal,
        )
    }

    val workerGroupsWithItems = workerSummaries.filter { it.individualCount > 0 }
    val sharedCount = sharedEntries.size
    val sharedPaidCount = sharedEntries.count { it.item.paid }
    val sharedUnpaidCount = sharedCount - sharedPaidCount
    val sharedTotal = sharedEntries.filterNot { it.item.paid }.sumOf { it.item.price.toDouble() }
    val grandTotalAll = allEntries.filterNot { it.item.paid }.sumOf { it.item.price.toDouble() }
    val totalPaidCount = allEntries.count { it.item.paid }
    val totalItemCount = allEntries.size

    fun handlePrint() {
        if (totalItemCount == 0) return
        val now = Date()
        val dateStr = SimpleDateFormat("EEEE, d 'tháng' M, yyyy", Locale("vi", "VN")).format(now)
        val timeStr = SimpleDateFormat("HH:mm", Locale("vi", "VN")).format(now)

        fun renderSection(title: String, subtitle: String, entries: List<AdvanceEntry>, isSharedSec: Boolean): String {
            val sectionTotal = entries.filterNot { it.item.paid }.sumOf { it.item.price.toDouble() }
            val rows = entries.mapIndexed { idx, entry ->
                val isPaid = entry.item.paid
                val metaHtml = if (isSharedSec) {
                    val meta = getSharedMeta(entry.item, entry.participantIds)
                    val detail = meta.parts.joinToString(" · ") { p ->
                        "${p.name}${if (meta.hasWeights) " (${p.count})" else ""}: ${advShortMoney(p.shareAmt)}"
                    }
                    """<div style="font-size:10.5px;color:#7c3aed;font-weight:600;margin-top:2px">Ứng chung · ${meta.totalPeople} người — $detail</div>"""
                } else ""
                val ownerTag = if (showOwnerTag) """ <span style="font-size:10px;color:#6b7280;font-weight:500">(${getOwnerName(entry.ownerId)})</span>""" else ""
                val paidTag = if (isPaid) """ <span style="font-size:10px;color:#15803d;font-weight:700">[Đã trả${entry.item.paidAt?.let { " $it" }.orEmpty()}]</span>""" else ""
                """
      <tr style="${if (isPaid) "opacity:0.55;" else ""}">
        <td style="text-align:center;padding:7px 6px;border-bottom:1px solid #f0f0f0;vertical-align:top;">${idx + 1}</td>
        <td style="padding:7px 6px;border-bottom:1px solid #f0f0f0;font-weight:600;">${entry.item.name}$ownerTag$paidTag$metaHtml</td>
        <td style="text-align:center;padding:7px 6px;border-bottom:1px solid #f0f0f0;vertical-align:top;">${entry.item.quantity}</td>
        <td style="text-align:right;padding:7px 6px;border-bottom:1px solid #f0f0f0;color:${if (isPaid) "#6b7280" else "#e11d48"};font-weight:700;vertical-align:top;${if (isPaid) "text-decoration:line-through;" else ""}">${advFullMoney(entry.item.price.toDouble())}</td>
        <td style="text-align:center;padding:7px 6px;border-bottom:1px solid #f0f0f0;color:#9ca3af;font-size:11px;vertical-align:top;">${entry.item.date}</td>
      </tr>
                """.trimIndent()
            }.joinToString("\n")

            return """
        <div style="margin-top:14px;">
          <div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:6px;padding:0 2px;">
            <strong style="font-size:14px;color:${if (isSharedSec) "#c2410c" else "#111"};">$title</strong>
            <span style="font-size:12px;color:#6b7280;font-weight:600;">$subtitle · ${advFullMoney(sectionTotal)}</span>
          </div>
          <table>
            <thead>
              <tr>
                <th style="width:28px">#</th>
                <th>Tên hàng / Khoản chi</th>
                <th style="width:36px">SL</th>
                <th style="width:82px;text-align:right">Tiền</th>
                <th style="width:72px;text-align:center">Ngày</th>
              </tr>
            </thead>
            <tbody>$rows</tbody>
          </table>
        </div>
            """.trimIndent()
        }

        val sectionsHtml = buildString {
            workerGroupsWithItems.forEach { g ->
                append(renderSection(g.name, "${g.individualCount} khoản", g.entries, false))
            }
            if (sharedCount > 0) {
                append(renderSection("Ứng chung", "$sharedCount khoản", sharedEntries, true))
            }
        }
        val summaryRowsHtml = buildString {
            workerSummaries.forEach { g ->
                val sharedPart = if (g.sharedShareTotal > 0) {
                    """ <span style="color:#7c3aed;font-size:11px">(+${advShortMoney(g.sharedShareTotal)} chung)</span>"""
                } else ""
                append(
                    """<div class="info-row"><span class="info-label">${g.name} (${g.individualCount} khoản riêng)</span><span class="info-val">${advFullMoney(g.individualTotal)}$sharedPart</span></div>""",
                )
            }
            append(
                """<div class="info-row"><span class="info-label">Ứng chung ($sharedCount khoản)</span><span class="info-val" style="color:#c2410c">${advFullMoney(sharedTotal)}</span></div>""",
            )
        }

        val html = """<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8"/>
  <meta name="viewport" content="width=device-width,initial-scale=1"/>
  <title>Phiếu ứng tiền</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body { font-family: 'Segoe UI', Arial, sans-serif; background: #fff; color: #111; }
    .page { max-width: 420px; margin: 0 auto; padding: 24px 20px 32px; }
    .logo { font-size: 22px; font-weight: 900; letter-spacing: 2px; color: #15171C; text-align: center; }
    .logo-dot { display: inline-block; width: 6px; height: 6px; border-radius: 999px; background: #FF5533; margin-left: 2px; vertical-align: baseline; }
    .title { text-align: center; font-size: 18px; font-weight: 800; letter-spacing: 1px; margin: 6px 0 2px; color: #111; }
    .subtitle { text-align: center; font-size: 11px; color: #6b7280; margin-bottom: 14px; }
    .divider { border: none; border-top: 2px dashed #d1d5db; margin: 12px 0; }
    .info-row { display: flex; justify-content: space-between; font-size: 13px; padding: 3px 0; }
    .info-label { color: #6b7280; font-weight: 500; }
    .info-val { font-weight: 700; color: #111; max-width: 60%; text-align: right; }
    table { width: 100%; border-collapse: collapse; margin-top: 10px; font-size: 13px; }
    thead tr { background: #f9fafb; }
    thead th { padding: 8px 6px; text-align: left; font-size: 11px; color: #6b7280; font-weight: 700; letter-spacing: 0.5px; border-bottom: 2px solid #e5e7eb; }
    thead th:nth-child(1), thead th:nth-child(3) { text-align: center; }
    thead th:nth-child(4) { text-align: right; }
    .footer { text-align: center; font-size: 10px; color: #d1d5db; margin-top: 24px; }
    @media print { body { -webkit-print-color-adjust: exact; print-color-adjust: exact; } .page { padding: 12px 14px 20px; } }
  </style>
</head>
<body>
  <div class="page">
    <div class="logo">PEPHAN<span class="logo-dot"></span></div>
    <div class="title">PHIẾU ỨNG TIỀN / MUA SẮM</div>
    <div class="subtitle">In lúc $timeStr — $dateStr</div>
    <hr class="divider"/>
    $summaryRowsHtml
    <div class="info-row" style="margin-top:4px;padding-top:6px;border-top:1px solid #e5e7eb;">
      <span class="info-label" style="color:#111;font-weight:700;">Tổng cộng ($totalItemCount khoản)</span>
      <span class="info-val" style="color:#e11d48;font-size:15px;">${advFullMoney(grandTotalAll)}</span>
    </div>
    <hr class="divider"/>
    $sectionsHtml
    <div class="footer">Tạo bởi PEPHAN · pephan.app</div>
  </div>
</body>
</html>"""
        PrintPreviewController.openPrintPreview(html, "Phiếu ứng tiền")
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Title Block
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val kicker = if (
                        !jobType.isNullOrEmpty() && jobType !in JOB_TYPES.ALL
                    ) {
                        "${t("badge_lam_khoan")} · ${advCustomJobLabel(prefs, jobType)}"
                    } else {
                        t("adv_total_label")
                    }
                    Text(
                        text = kicker,
                        color = CN.secondary,
                        fontSize = 13.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                    Text(
                        text = t("adv_page_title"),
                        color = CN.ink,
                        fontSize = 32.sp,
                        lineHeight = 33.6.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp,
                        fontFamily = CN.fontRounded,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (totalItemCount > 0) {
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(CN.surface)
                            .clickable { handlePrint() }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IcoPrint(size = 16.dp, tint = CN.ink)
                        Text(
                            text = t("adv_print_btn"),
                            color = CN.ink,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                }
            }

            // Summary Cards Grid (compact cards, preserving all text)
            if (workerSummaries.isNotEmpty() || sharedCount > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    workerSummaries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { g ->
                                val isSingleInRow = pair.size == 1
                                val itemsSummaryText = buildString {
                                    append("${g.unpaidCount} ${t("adv_items_count")}")
                                    if (g.paidCount > 0) append(" · ${g.paidCount} ${t("adv_paid_count_label")}")
                                }
                                if (isSingleInRow) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(CN.surface)
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            AdvWorkerFabIcon(prefs = prefs, size = 28.dp, workerId = g.id)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = g.name,
                                                    color = CN.ink,
                                                    fontSize = 14.sp,
                                                    lineHeight = 16.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                )
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Text(
                                                        text = itemsSummaryText,
                                                        color = CN.secondary,
                                                        fontSize = 11.5.sp,
                                                        lineHeight = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontFamily = CN.fontBody,
                                                    )
                                                    if (g.sharedCount > 0) {
                                                        Text(
                                                            text = "${t("adv_shared_badge")}: ${g.sharedCount} ${t("advances_count")}",
                                                            color = CN.accent,
                                                            fontSize = 11.sp,
                                                            lineHeight = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = CN.fontBody,
                                                            style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Text(
                                            text = advShortMoney(g.individualTotal),
                                            color = CN.ink,
                                            fontSize = 18.sp,
                                            lineHeight = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                            style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        )
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(CN.surface)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            AdvWorkerFabIcon(prefs = prefs, size = 22.dp, workerId = g.id)
                                            Text(
                                                text = g.name,
                                                color = CN.ink,
                                                fontSize = 13.sp,
                                                lineHeight = 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = advShortMoney(g.individualTotal),
                                                color = CN.ink,
                                                fontSize = 15.sp,
                                                lineHeight = 16.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                            )
                                        }
                                        Text(
                                            text = itemsSummaryText,
                                            color = CN.secondary,
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = CN.fontBody,
                                        )
                                        if (g.sharedCount > 0) {
                                            Text(
                                                text = "${t("adv_shared_badge")}: ${g.sharedCount} ${t("advances_count")}",
                                                color = CN.accent,
                                                fontSize = 10.5.sp,
                                                lineHeight = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontBody,
                                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Full-width dark hero shared advances card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(CN.cardInkBg)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AdvSharedFabIcon(size = 44.dp, solid = true)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = t("adv_shared_title"),
                                    color = CN.cardInkFg,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        append("$sharedUnpaidCount ${t("adv_items_count")}")
                                        if (sharedPaidCount > 0) append(" · $sharedPaidCount ${t("adv_paid_count_label")}")
                                        if (totalItemCount > 0) append(" · ${t("tong_label")}: ${advShortMoney(grandTotalAll)}")
                                        if (totalPaidCount > 0 && sharedPaidCount == 0) append(" ($totalPaidCount ${t("adv_paid_count_label")})")
                                    },
                                    color = CN.cardInkMuted,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = CN.fontBody,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = advShortMoney(sharedTotal),
                            color = CN.cardInkFg,
                            fontSize = 26.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        )
                    }
                }
            }

            // Add Prompt Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(CN.surface)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(CN.well),
                    contentAlignment = Alignment.Center,
                ) {
                    IcoPlus(size = 20.dp, tint = CN.ink)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("adv_add_title"),
                        color = CN.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$totalItemCount ${t("adv_items_count")}",
                        color = CN.secondary,
                        fontSize = 12.5.sp,
                        fontFamily = CN.fontBody,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(CN.accent)
                        .clickable {
                            addName = ""
                            addQuantity = ""
                            addPrice = ""
                            addError = ""
                            addOwnerId = gardenOwnerId ?: gardenOwners.firstOrNull()?.id
                            addSharedWorkerIds = if (workerId != null) listOf(workerId) else emptyList()
                            addSharedCounts = emptyMap()
                            showAddDialog = true
                        }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = t("adv_add_btn"),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                    )
                }
            }

            // Individual Worker Advance Lists
            workerGroupsWithItems.forEach { group ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AdvWorkerFabIcon(prefs = prefs, size = 26.dp, workerId = group.id)
                            Text(
                                text = group.name,
                                color = CN.ink,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "${group.individualCount} ${t("advances_count")} · ${advShortMoney(group.individualTotal)}",
                            color = CN.secondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CN.fontBody,
                            style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        )
                    }

                    group.entries.forEach { entry ->
                        val isPaid = entry.item.paid
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isPaid) 0.72f else 1f)
                                .clip(RoundedCornerShape(26.dp))
                                .background(CN.surface)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AdvWorkerFabIcon(prefs = prefs, size = 40.dp, workerId = entry.workerId)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = entry.item.name,
                                            color = if (isPaid) CN.secondary else CN.ink,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = CN.fontRounded,
                                            textDecoration = if (isPaid) TextDecoration.LineThrough else TextDecoration.None,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (isPaid) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(CN.well)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                IcoCheck(size = 10.dp, tint = CN.ink)
                                                Text(
                                                    text = t("adv_paid_badge"),
                                                    color = CN.ink,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            append(entry.item.date)
                                            if (entry.item.quantity.isNotEmpty() && entry.item.quantity != "0") {
                                                append(" · ${entry.item.quantity}")
                                            }
                                            if (showOwnerTag) append(" · ${getOwnerName(entry.ownerId)}")
                                            if (isPaid && !entry.item.paidAt.isNullOrEmpty()) {
                                                append(" · ${t("adv_paid_badge")} ${entry.item.paidAt}")
                                            }
                                        },
                                        color = CN.secondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontBody,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = advShortMoney(entry.item.price.toDouble()),
                                        color = if (isPaid) CN.tertiary else CN.ink,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        textDecoration = if (isPaid) TextDecoration.LineThrough else TextDecoration.None,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(CN.canvas)
                                                .clickable { openEdit(entry) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AdvPencilIcon(size = 14.dp, color = CN.ink)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(CN.accentSoft)
                                                .clickable { requirePin { doDelete(entry) } },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AdvTrashIcon(size = 14.dp, color = CN.accent)
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 1.dp, color = CN.hairline)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(CircleShape)
                                        .background(if (isPaid) CN.well else CN.ink)
                                        .clickable { confirmPaidEntry = entry }
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    IcoCheck(size = 12.dp, tint = if (isPaid) CN.secondary else CN.inkInverse)
                                    Text(
                                        text = if (isPaid) t("adv_undo_paid_btn") else t("adv_mark_paid_btn"),
                                        color = if (isPaid) CN.secondary else CN.inkInverse,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Shared Advances List
            if (sharedCount > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AdvSharedFabIcon(size = 26.dp, solid = true)
                            Text(
                                text = t("adv_shared_title"),
                                color = CN.ink,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "$sharedCount ${t("advances_count")} · ${advShortMoney(sharedTotal)}",
                            color = CN.accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CN.fontBody,
                            style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        )
                    }

                    sharedEntries.forEach { entry ->
                        val meta = getSharedMeta(entry.item, entry.participantIds)
                        val isPaid = entry.item.paid
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isPaid) 0.72f else 1f)
                                .clip(RoundedCornerShape(26.dp))
                                .background(CN.surface)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AdvSharedFabIcon(size = 40.dp, solid = false)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = entry.item.name,
                                            color = if (isPaid) CN.secondary else CN.ink,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = CN.fontRounded,
                                            textDecoration = if (isPaid) TextDecoration.LineThrough else TextDecoration.None,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (isPaid) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(CN.well)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                IcoCheck(size = 10.dp, tint = CN.ink)
                                                Text(
                                                    text = t("adv_paid_badge"),
                                                    color = CN.ink,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = CN.fontRounded,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            append(entry.item.date)
                                            if (entry.item.quantity.isNotEmpty() && entry.item.quantity != "0") {
                                                append(" · ${entry.item.quantity}")
                                            }
                                            if (showOwnerTag) append(" · ${getOwnerName(entry.ownerId)}")
                                            if (isPaid && !entry.item.paidAt.isNullOrEmpty()) {
                                                append(" · ${t("adv_paid_badge")} ${entry.item.paidAt}")
                                            }
                                        },
                                        color = CN.secondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontBody,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = advShortMoney(entry.item.price.toDouble()),
                                        color = if (isPaid) CN.tertiary else CN.ink,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        textDecoration = if (isPaid) TextDecoration.LineThrough else TextDecoration.None,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(CN.canvas)
                                                .clickable { openEdit(entry) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AdvPencilIcon(size = 14.dp, color = CN.ink)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(CN.accentSoft)
                                                .clickable { requirePin { doDelete(entry) } },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AdvTrashIcon(size = 14.dp, color = CN.accent)
                                        }
                                    }
                                }
                            }

                            // Shared participants breakdown
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(CN.canvas)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${t("adv_shared_title")} · ${meta.totalPeople} ${t("worker_unit_person")}",
                                    color = CN.accent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    meta.parts.forEach { p ->
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(CN.surface)
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            AdvWorkerFabIcon(prefs = prefs, size = 18.dp, workerId = p.id)
                                            Text(
                                                text = "${p.name}${if (meta.hasWeights) " (${p.count})" else ""}:",
                                                color = CN.ink,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
                                            )
                                            Text(
                                                text = advShortMoney(p.shareAmt),
                                                color = if (isPaid) CN.tertiary else CN.accent,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
                                                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 1.dp, color = CN.hairline)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(CircleShape)
                                        .background(if (isPaid) CN.well else CN.ink)
                                        .clickable { confirmPaidEntry = entry }
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    IcoCheck(size = 12.dp, tint = if (isPaid) CN.secondary else CN.inkInverse)
                                    Text(
                                        text = if (isPaid) t("adv_undo_paid_btn") else t("adv_mark_paid_btn"),
                                        color = if (isPaid) CN.secondary else CN.inkInverse,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Empty State
            if (totalItemCount == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(CN.surface)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(CN.well),
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoCart(size = 28.dp, tint = CN.secondary)
                    }
                    Text(
                        text = t("adv_empty_title"),
                        color = CN.ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = t("adv_empty_sub"),
                        color = CN.secondary,
                        fontSize = 13.5.sp,
                        fontFamily = CN.fontBody,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Validation Toast
        AnimatedVisibility(
            visible = validationMsg != null,
            enter = fadeIn(tween(240, easing = CNMotion.EaseOutExpo)) +
                slideInVertically(CNMotion.OffsetSpring) { 24 },
            exit = fadeOut(tween(180, easing = CNMotion.EaseOutSoft)) +
                slideOutVertically(tween(200, easing = CNMotion.EaseOutSoft)) { 20 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 156.dp, start = 20.dp, end = 20.dp)
                .zIndex(9990f),
        ) {
            Row(
                modifier = Modifier
                    .shadow(CN.dockShadowElevation, CircleShape, ambientColor = CN.dockShadow, spotColor = CN.dockShadow)
                    .clip(CircleShape)
                    .background(CN.accent)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PephanLogoMark(size = 20.dp, variant = PephanLogoVariant.Light)
                Text(
                    text = validationMsg.orEmpty(),
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CN.fontRounded,
                )
            }
        }

        // Add Advance Sheet
        AdvanceFormBottomSheet(
            visible = showAddDialog,
            title = t("adv_add_title"),
            nameValue = addName,
            onNameChange = { addName = it },
            namePlaceholder = t("adv_name_placeholder"),
            qtyValue = addQuantity,
            onQtyChange = { addQuantity = it },
            qtyPlaceholder = t("adv_qty_placeholder"),
            priceValue = addPrice,
            onPriceChange = { addPrice = it },
            pricePlaceholder = t("adv_price_placeholder"),
            selectedOwnerId = addOwnerId,
            onSelectOwner = { addOwnerId = it },
            selectedWorkerIds = addSharedWorkerIds,
            onToggleWorker = { wid ->
                addSharedWorkerIds = if (wid in addSharedWorkerIds) {
                    addSharedWorkerIds.filterNot { it == wid }
                } else {
                    addSharedWorkerIds + wid
                }
            },
            onLongPressWorker = { w ->
                headcountSheet = HeadcountSheetState("add", w.id, w.name)
            },
            getHeadcount = { wid -> getDialogWorkerCount("add", wid) },
            error = addError,
            submitLabel = t("adv_add_btn"),
            showPlusIcon = true,
            prefs = prefs,
            onDismiss = { showAddDialog = false },
            onSubmit = { handleAdd() },
        )

        // Edit Advance Sheet
        AdvanceFormBottomSheet(
            visible = editingEntry != null,
            title = t("adv_edit_title"),
            nameValue = editName,
            onNameChange = { editName = it },
            namePlaceholder = t("adv_edit_name_ph"),
            qtyValue = editQuantity,
            onQtyChange = { editQuantity = it },
            qtyPlaceholder = t("adv_qty_placeholder"),
            priceValue = editPrice,
            onPriceChange = { editPrice = it },
            pricePlaceholder = t("adv_price_placeholder"),
            selectedOwnerId = editOwnerId,
            onSelectOwner = { editOwnerId = it },
            selectedWorkerIds = editSharedWorkerIds,
            onToggleWorker = { wid ->
                editSharedWorkerIds = if (wid in editSharedWorkerIds) {
                    editSharedWorkerIds.filterNot { it == wid }
                } else {
                    editSharedWorkerIds + wid
                }
            },
            onLongPressWorker = { w ->
                headcountSheet = HeadcountSheetState("edit", w.id, w.name)
            },
            getHeadcount = { wid -> getDialogWorkerCount("edit", wid) },
            error = editError,
            submitLabel = t("adv_save_btn"),
            showPlusIcon = false,
            prefs = prefs,
            onDismiss = { editingEntry = null },
            onSubmit = { handleEditSave() },
        )

        // Worker / Garden Owner Sheet
        if (isWorkerSheetOpen || isGardenSheetOpen) {
            Dialog(
                onDismissRequest = {
                    isWorkerSheetOpen = false
                    isGardenSheetOpen = false
                },
                properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x6615171C))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            isWorkerSheetOpen = false
                            isGardenSheetOpen = false
                        },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    AnimatedVisibility(
                        visible = true,
                        enter = slideInVertically { it },
                        exit = slideOutVertically { it },
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 448.dp)
                            .heightIn(max = 480.dp)
                            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                            .background(CN.surface)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {}
                            .navigationBarsPadding(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp, bottom = 12.dp, start = 16.dp, end = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 12.dp)
                                    .width(40.dp)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(CN.well),
                            )
                            Text(
                                text = if (isWorkerSheetOpen) t("adv_pick_worker") else t("adv_pick_owner"),
                                color = CN.ink,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (isWorkerSheetOpen) {
                                if (workers.isEmpty()) {
                                    Text(
                                        text = t("no_workers_lc"),
                                        color = CN.secondary,
                                        fontSize = 13.5.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                    )
                                } else {
                                    workers.forEach { w ->
                                        val selected = workerId == w.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(if (selected) CN.ink else CN.canvas)
                                                .clickable {
                                                    appState.setWorkerId(w.id)
                                                    isWorkerSheetOpen = false
                                                }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            AdvWorkerFabIcon(prefs = prefs, size = 38.dp, onDark = selected, workerId = w.id)
                                            Text(
                                                text = w.name,
                                                color = if (selected) CN.inkInverse else CN.ink,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                            if (isGardenSheetOpen) {
                                if (gardenOwners.isEmpty()) {
                                    Text(
                                        text = t("no_gardens_lc"),
                                        color = CN.secondary,
                                        fontSize = 13.5.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                    )
                                } else {
                                    gardenOwners.forEach { g ->
                                        val selected = gardenOwnerId == g.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(if (selected) CN.ink else CN.canvas)
                                                .clickable {
                                                    appState.setGardenOwnerId(g.id)
                                                    isGardenSheetOpen = false
                                                }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            AdvOwnerFabIcon(prefs = prefs, size = 38.dp, onDark = selected, ownerId = g.id)
                                            Text(
                                                text = g.name,
                                                color = if (selected) CN.inkInverse else CN.ink,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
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
            }
        }
        }

        // Headcount Picker Sheet (1-10)
        if (headcountSheet != null) {
            val sheet = headcountSheet
            Dialog(
                onDismissRequest = { headcountSheet = null },
                properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x7315171C))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { headcountSheet = null },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    AnimatedVisibility(
                        visible = true,
                        enter = slideInVertically { it },
                        exit = slideOutVertically { it },
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 448.dp)
                            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                            .background(CN.surface)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {}
                            .navigationBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 40.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = 12.dp)
                                .width(40.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(CN.well),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AdvWorkerFabIcon(prefs = prefs, size = 36.dp, workerId = workerId)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Số người · ${sheet?.workerName.orEmpty()}",
                                        color = CN.ink,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Mặc định $DEFAULT_WORKER_HEADCOUNT người / tốp hái",
                                        color = CN.secondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontBody,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .clickable { headcountSheet = null },
                                contentAlignment = Alignment.Center,
                            ) {
                                IcoClose(size = 16.dp, tint = CN.ink)
                            }
                        }
                        if (sheet != null) {
                            val currentVal = getDialogWorkerCount(sheet.mode, sheet.workerId)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                (1..10).toList().chunked(5).forEach { rowNums ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        rowNums.forEach { n ->
                                            val active = currentVal == n
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(if (active) CN.ink else CN.canvas)
                                                    .clickable { selectHeadcount(n) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = n.toString(),
                                                    color = if (active) CN.inkInverse else CN.ink,
                                                    fontSize = 17.sp,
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
            }
        }
        }

        // Confirm Mark Paid / Unpaid Bottom Sheet
        if (confirmPaidEntry != null) {
            val entry = confirmPaidEntry
            Dialog(
                onDismissRequest = { confirmPaidEntry = null },
                properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x7315171C))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { confirmPaidEntry = null },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    AnimatedVisibility(
                        visible = entry != null,
                        enter = slideInVertically { it },
                        exit = slideOutVertically { it },
                    ) {
                    if (entry != null) {
                        val isCurrentlyPaid = entry.item.paid
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 448.dp)
                                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                                .background(CN.surface)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {}
                                .navigationBarsPadding()
                                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .width(40.dp)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(CN.well),
                            )

                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                IcoPaidBadge(
                                    variant = if (isCurrentlyPaid) "undo" else "confirm",
                                    size = 62.dp,
                                )
                                Text(
                                    text = if (isCurrentlyPaid) t("adv_unpaid_confirm_title") else t("adv_paid_confirm_title"),
                                    color = CN.ink,
                                    fontSize = 22.sp,
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.44).sp,
                                    fontFamily = CN.fontRounded,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 14.dp),
                                )
                                Text(
                                    text = if (isCurrentlyPaid) t("adv_unpaid_confirm_body") else t("adv_paid_confirm_body"),
                                    color = CN.secondary,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = CN.fontBody,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .widthIn(max = 310.dp),
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(CN.canvas)
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (entry.isShared) {
                                    AdvSharedFabIcon(size = 42.dp, solid = false)
                                } else {
                                    AdvWorkerFabIcon(prefs = prefs, size = 42.dp, workerId = entry.workerId)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.item.name,
                                        color = CN.ink,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = buildString {
                                            append(entry.item.date)
                                            if (entry.isShared) {
                                                val names = entry.participantIds.joinToString(", ") { getWorkerName(it) }
                                                append(" · ${t("adv_shared_badge")} ($names)")
                                            } else {
                                                append(" · ${getWorkerName(entry.workerId)}")
                                            }
                                        },
                                        color = CN.secondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontBody,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(CN.surface)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = advShortMoney(entry.item.price.toDouble()),
                                        color = CN.ink,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .clip(CircleShape)
                                        .background(CN.well)
                                        .clickable { confirmPaidEntry = null },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("cancel_btn"),
                                        color = CN.ink,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .clip(CircleShape)
                                        .background(if (isCurrentlyPaid) CN.ink else CN.accent)
                                        .clickable { applyTogglePaid(entry) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (isCurrentlyPaid) t("adv_unpaid_confirm_ok") else t("adv_paid_confirm_ok"),
                                        color = if (isCurrentlyPaid) CN.inkInverse else Color.White,
                                        fontSize = 15.sp,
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
        }

        // PIN Verify Dialog
        if (showPinVerify) {
            Box(modifier = Modifier.fillMaxSize().zIndex(140f)) {
                PinDialog(
                    prefs = prefs,
                    flow = PinDialogFlow.Verify,
                    onSuccess = {
                        showPinVerify = false
                        pendingPinAction?.invoke()
                        pendingPinAction = null
                    },
                    onCancel = {
                        showPinVerify = false
                        pendingPinAction = null
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun AdvanceFormBottomSheet(
    visible: Boolean,
    title: String,
    nameValue: String,
    onNameChange: (String) -> Unit,
    namePlaceholder: String,
    qtyValue: String,
    onQtyChange: (String) -> Unit,
    qtyPlaceholder: String,
    priceValue: String,
    onPriceChange: (String) -> Unit,
    pricePlaceholder: String,
    selectedOwnerId: Int?,
    onSelectOwner: (Int) -> Unit,
    selectedWorkerIds: List<Int>,
    onToggleWorker: (Int) -> Unit,
    onLongPressWorker: (com.yjorimhdok.pephan.lib.LocalWorker) -> Unit,
    getHeadcount: (Int) -> Int,
    error: String,
    submitLabel: String,
    showPlusIcon: Boolean,
    prefs: SharedPreferences,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val localData = useLocalData()
    val t = useT()
    val workers = localData.workers
    val gardenOwners = localData.gardenOwners

    if (!visible) return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6615171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = true,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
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
                        ) {}
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 12.dp)
                            .width(40.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(CN.well),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = title,
                            color = CN.ink,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoClose(size = 16.dp, tint = CN.ink)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(CN.canvas)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            if (nameValue.isEmpty()) {
                                Text(
                                    text = namePlaceholder,
                                    color = CN.tertiary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = CN.fontBody,
                                )
                            }
                            BasicTextField(
                                value = nameValue,
                                onValueChange = onNameChange,
                                singleLine = true,
                                cursorBrush = SolidColor(CN.ink),
                                textStyle = TextStyle(
                                    color = CN.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = CN.fontBody,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(CN.canvas)
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (qtyValue.isEmpty()) {
                                    Text(
                                        text = qtyPlaceholder,
                                        color = CN.tertiary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontBody,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                BasicTextField(
                                    value = qtyValue,
                                    onValueChange = onQtyChange,
                                    singleLine = true,
                                    cursorBrush = SolidColor(CN.ink),
                                    textStyle = TextStyle(
                                        color = CN.ink,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontBody,
                                        textAlign = TextAlign.Center,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(2f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(CN.canvas)
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                if (priceValue.isEmpty()) {
                                    Text(
                                        text = pricePlaceholder,
                                        color = CN.tertiary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                                BasicTextField(
                                    value = priceValue,
                                    onValueChange = onPriceChange,
                                    singleLine = true,
                                    cursorBrush = SolidColor(CN.ink),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = TextStyle(
                                        color = CN.ink,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        if (gardenOwners.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(CN.canvas)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = t("adv_owner_label"),
                                    color = CN.secondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CN.fontRounded,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    gardenOwners.forEach { g ->
                                        val selected = selectedOwnerId == g.id
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (selected) CN.ink else CN.surface)
                                                .clickable { onSelectOwner(g.id) }
                                                .padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            AdvOwnerFabIcon(prefs = prefs, size = 20.dp, onDark = selected, ownerId = g.id)
                                            Text(
                                                text = g.name,
                                                color = if (selected) CN.inkInverse else CN.ink,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (workers.size > 1) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(CN.canvas)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column {
                                    Text(
                                        text = t("adv_shared_who"),
                                        color = CN.secondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                    )
                                    Text(
                                        text = "Nhấn giữ tên để chỉnh số người (mặc định $DEFAULT_WORKER_HEADCOUNT)",
                                        color = CN.tertiary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontBody,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    workers.forEach { w ->
                                        val selected = w.id in selectedWorkerIds
                                        val memberCount = getHeadcount(w.id)
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (selected) CN.ink else CN.surface)
                                                .combinedClickable(
                                                    onClick = { onToggleWorker(w.id) },
                                                    onLongClick = { onLongPressWorker(w) },
                                                )
                                                .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            AdvWorkerFabIcon(prefs = prefs, size = 20.dp, onDark = selected, workerId = w.id)
                                            Text(
                                                text = w.name,
                                                color = if (selected) CN.inkInverse else CN.ink,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .height(20.dp)
                                                    .widthIn(min = 20.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) Color(0x33FFFFFF) else CN.well)
                                                    .padding(horizontal = 6.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = memberCount.toString(),
                                                    color = if (selected) Color.White else CN.secondary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                )
                                            }
                                        }
                                    }
                                }

                                val priceK = priceValue.replace(',', '.').toDoubleOrNull() ?: 0.0
                                if (selectedWorkerIds.size > 1 && priceK > 0.0) {
                                    val totalPeople = selectedWorkerIds.sumOf { getHeadcount(it) }
                                    Column(
                                        modifier = Modifier.padding(top = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "Tổng $totalPeople người · ${advFmtVi(priceK / totalPeople, 1)}k/người",
                                            color = CN.accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = CN.fontBody,
                                            style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            selectedWorkerIds.forEach { id ->
                                                val wName = workers.firstOrNull { it.id == id }?.name ?: "#$id"
                                                val cnt = getHeadcount(id)
                                                val shareK = (priceK * cnt) / totalPeople
                                                Text(
                                                    text = "$wName ($cnt): ${advFmtVi(shareK, 1)}k",
                                                    color = CN.secondary,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = CN.fontBody,
                                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (error.isNotEmpty()) {
                            Text(
                                text = error,
                                color = CN.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = CN.fontBody,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(CN.accent)
                                .clickable(onClick = onSubmit),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        ) {
                            if (showPlusIcon) {
                                IcoPlus(size = 20.dp, tint = Color.White)
                            }
                            Text(
                                text = submitLabel,
                                color = Color.White,
                                fontSize = 15.sp,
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
