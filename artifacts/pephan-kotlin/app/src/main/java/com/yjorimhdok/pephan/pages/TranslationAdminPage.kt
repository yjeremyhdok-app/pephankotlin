package com.yjorimhdok.pephan.pages

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.hooks.useLanguage
import com.yjorimhdok.pephan.i18n.AppTranslations
import com.yjorimhdok.pephan.i18n.TRANSLATION_SECTIONS
import com.yjorimhdok.pephan.i18n.TranslationSection
import com.yjorimhdok.pephan.lib.copyTextNative
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/translation-admin.tsx
 */
private enum class FilterMode { All, Changed, SameAsVi }

private val ALL_SECTIONS: List<TranslationSection> = run {
    val seen = linkedSetOf<String>()
    val base = TRANSLATION_SECTIONS.mapNotNull { sec ->
        val valid = sec.keys.filter { k ->
            if (k in seen || k !in AppTranslations.vi) false
            else {
                seen.add(k)
                true
            }
        }
        if (valid.isEmpty()) null else TranslationSection(sec.title, valid)
    }.toMutableList()
    val extra = AppTranslations.vi.keys.filter { it !in seen }
    if (extra.isNotEmpty()) {
        base.add(TranslationSection("Mục khác (chưa phân nhóm)", extra))
    }
    base
}

private val TOTAL_KEYS = ALL_SECTIONS.sumOf { it.keys.size }

@Composable
private fun TaArrowLeftIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawLine(color, Offset(19f, 12f), Offset(5f, 12f), 2.2f, StrokeCap.Round)
            drawPath(Path().apply { moveTo(12f, 19f); lineTo(5f, 12f); lineTo(12f, 5f) }, color, style = st)
        }
    }
}

@Composable
private fun TaSearchIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(color, 8f, Offset(11f, 11f), style = st)
            drawLine(color, Offset(21f, 21f), Offset(16.65f, 16.65f), 2f, StrokeCap.Round)
        }
    }
}

@Composable
private fun TaXIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), 2.2f, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), 2.2f, StrokeCap.Round)
        }
    }
}

@Composable
private fun TaRotateCcwIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawArc(color, 180f, 270f, false, Offset(3f, 3f), Size(18f, 18f), style = st)
            drawPath(Path().apply { moveTo(3f, 3f); lineTo(3f, 8f); lineTo(8f, 8f) }, color, style = st)
        }
    }
}

@Composable
private fun TaCopyIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(color, Offset(8f, 8f), Size(14f, 14f), CornerRadius(2f, 2f), style = st)
            drawPath(
                Path().apply {
                    moveTo(4f, 16f)
                    cubicTo(2.9f, 16f, 2f, 15.1f, 2f, 14f)
                    lineTo(2f, 4f)
                    cubicTo(2f, 2.9f, 2.9f, 2f, 4f, 2f)
                    lineTo(14f, 2f)
                    cubicTo(15.1f, 2f, 16f, 2.9f, 16f, 4f)
                },
                color,
                style = st,
            )
        }
    }
}

@Composable
private fun TaCheckIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawPath(
                Path().apply { moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f) },
                color,
                style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun TaAlertTriangleIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(
                Path().apply {
                    moveTo(10.29f, 3.86f)
                    lineTo(1.82f, 18f)
                    cubicTo(1.45f, 18.63f, 1.9f, 19.4f, 2.63f, 19.4f)
                    lineTo(21.37f, 19.4f)
                    cubicTo(22.1f, 19.4f, 22.55f, 18.63f, 22.18f, 18f)
                    lineTo(13.71f, 3.86f)
                    cubicTo(13.34f, 3.23f, 12.42f, 3.23f, 12.05f, 3.86f)
                    close()
                },
                color,
                style = st,
            )
            drawLine(color, Offset(12f, 9f), Offset(12f, 13f), 2f, StrokeCap.Round)
            drawCircle(color, 1f, Offset(12f, 16.5f))
        }
    }
}

@Composable
private fun TaChevronIcon(size: Dp, color: Color, down: Boolean) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val p = if (down) {
                Path().apply { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
            } else {
                Path().apply { moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f) }
            }
            drawPath(p, color, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun TaChevronsUpDownIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val st = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(Path().apply { moveTo(7f, 15f); lineTo(12f, 20f); lineTo(17f, 15f) }, color, style = st)
            drawPath(Path().apply { moveTo(7f, 9f); lineTo(12f, 4f); lineTo(17f, 9f) }, color, style = st)
        }
    }
}

@Composable
fun TranslationAdminPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val langState = useLanguage()
    val edeOverrides = langState.edeOverrides

    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(FilterMode.All) }
    var copied by remember { mutableStateOf(false) }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    var allExpanded by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    val q = search.trim().lowercase(Locale.ROOT)

    val changedCount = remember(edeOverrides) {
        edeOverrides.count { (k, v) -> v != AppTranslations.ede[k] }
    }

    val sameAsViCount = remember(edeOverrides) {
        var n = 0
        for (sec in ALL_SECTIONS) {
            for (k in sec.keys) {
                val vi = AppTranslations.vi[k].orEmpty()
                val ede = edeOverrides[k] ?: AppTranslations.ede[k].orEmpty()
                if (ede.trim().isEmpty() || (vi.trim().isNotEmpty() && ede.trim() == vi.trim())) n++
            }
        }
        n
    }

    val filtered = remember(q, filterMode, edeOverrides) {
        ALL_SECTIONS.mapNotNull { sec ->
            val keys = sec.keys.filter { k ->
                val vi = AppTranslations.vi[k].orEmpty()
                val edeDefault = AppTranslations.ede[k].orEmpty()
                val current = edeOverrides[k] ?: edeDefault
                val isChanged = k in edeOverrides && edeOverrides[k] != edeDefault
                val isSameAsVi = current.trim().isEmpty() || (vi.trim().isNotEmpty() && current.trim() == vi.trim())

                if (filterMode == FilterMode.Changed && !isChanged) return@filter false
                if (filterMode == FilterMode.SameAsVi && !isSameAsVi) return@filter false

                if (q.isEmpty()) true
                else k.lowercase(Locale.ROOT).contains(q) ||
                    vi.lowercase(Locale.ROOT).contains(q) ||
                    current.lowercase(Locale.ROOT).contains(q)
            }
            if (keys.isEmpty()) null else TranslationSection(sec.title, keys)
        }
    }

    val isFiltering = q.isNotEmpty() || filterMode != FilterMode.All

    fun showTempNotice(msg: String) {
        notice = msg
        scope.launch {
            delay(2500)
            if (notice == msg) notice = null
        }
    }

    fun handleExport() {
        val entries = edeOverrides.entries.filter { (k, v) -> v != AppTranslations.ede[k] }
        if (entries.isEmpty()) {
            showTempNotice("Chưa có thay đổi nào để xuất.")
            return
        }
        val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale("vi", "VN")).format(Date())
        val lines = entries.joinToString("\n") { (k, v) -> "  $k: ${JSONObject.quote(v)}," }
        val output = "// Êđê overrides — $dateStr\n{\n$lines\n}"
        val ok = copyTextNative(context, output, "Êđê overrides")
        if (ok) {
            copied = true
            scope.launch {
                delay(2000)
                copied = false
            }
        } else {
            showTempNotice("Không thể truy cập clipboard.")
        }
    }

    fun handleReset() {
        if (!confirmReset) {
            confirmReset = true
            scope.launch {
                delay(3000)
                confirmReset = false
            }
            return
        }
        langState.resetAllEdeOverrides()
        confirmReset = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CN.canvas)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 672.dp)
                .fillMaxSize(),
        ) {
            // Fixed header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CN.canvas)
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CN.surface)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        TaArrowLeftIcon(size = 20.dp, color = CN.ink)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Admin Translation (Êđê)",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$TOTAL_KEYS bản dịch · $changedCount đã sửa",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CN.fontRounded,
                            color = if (changedCount > 0) CN.accent else CN.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (changedCount > 0) CN.ink else CN.surface)
                            .clickable { handleExport() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (copied) {
                            TaCheckIcon(size = 14.dp, color = if (changedCount > 0) CN.inkInverse else CN.secondary)
                        } else {
                            TaCopyIcon(size = 14.dp, color = if (changedCount > 0) CN.inkInverse else CN.secondary)
                        }
                        Text(
                            text = if (copied) "Đã copy!" else "Export",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            color = if (changedCount > 0) CN.inkInverse else CN.secondary,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (confirmReset) CN.accent else CN.surface)
                            .clickable { handleReset() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TaRotateCcwIcon(size = 14.dp, color = if (confirmReset) Color.White else CN.secondary)
                        Text(
                            text = if (confirmReset) "Chắc chắn?" else "Reset",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            color = if (confirmReset) Color.White else CN.secondary,
                        )
                    }
                }

                // Search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(CN.surface)
                        .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TaSearchIcon(size = 16.dp, color = CN.tertiary)
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = CN.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                        ),
                        cursorBrush = SolidColor(CN.accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box {
                                if (search.isEmpty()) {
                                    Text(
                                        text = "Tìm key, tiếng Việt hoặc Êđê...",
                                        color = CN.tertiary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = CN.fontBody,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (search.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable { search = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            TaXIcon(size = 14.dp, color = CN.secondary)
                        }
                    }
                }

                // Filter pills + expand all
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        FilterMode.All to "Tất cả ($TOTAL_KEYS)",
                        FilterMode.Changed to "Đã sửa ($changedCount)",
                        FilterMode.SameAsVi to "Giống Việt ($sameAsViCount)",
                    ).forEach { (id, label) ->
                        val active = filterMode == id
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) CN.ink else CN.surface)
                                .clickable { filterMode = id }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = if (active) CN.inkInverse else CN.secondary,
                            )
                        }
                    }
                    if (!isFiltering) {
                        Spacer(Modifier.width(4.dp))
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable {
                                    val next = !allExpanded
                                    allExpanded = next
                                    ALL_SECTIONS.forEach { expanded[it.title] = next }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            TaChevronsUpDownIcon(size = 14.dp, color = CN.ink)
                            Text(
                                text = if (allExpanded) "Thu gọn" else "Mở hết",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.ink,
                            )
                        }
                    }
                }
            }

            // Scrollable body
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "notice") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.accentSoft)
                            .padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(modifier = Modifier.padding(top = 2.dp)) {
                            TaAlertTriangleIcon(size = 16.dp, color = CN.accent)
                        }
                        Text(
                            text = notice
                                ?: "Đã hiển thị đầy đủ ${ALL_SECTIONS.size} nhóm ($TOTAL_KEYS mục). Mọi chỉnh sửa lưu ngay trên máy và áp dụng tức thì khi bật tiếng Êđê — bấm Export để sao chép gửi cập nhật.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 18.sp,
                            fontFamily = CN.fontBody,
                            color = CN.ink,
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    item(key = "empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(CN.surface)
                                .padding(40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(modifier = Modifier.alpha(0.5f)) {
                                TaSearchIcon(size = 32.dp, color = CN.secondary)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Không tìm thấy mục nào phù hợp",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                                color = CN.secondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.title }) { section ->
                        val isOpen = if (isFiltering) true else (expanded[section.title] ?: allExpanded)
                        val changedInSection = section.keys.count { k ->
                            k in edeOverrides && edeOverrides[k] != AppTranslations.ede[k]
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(CN.surface),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expanded[section.title] = !(expanded[section.title] ?: allExpanded)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = section.title,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        color = CN.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Text(
                                        text = section.keys.size.toString(),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        color = CN.tertiary,
                                    )
                                    if (changedInSection > 0) {
                                        Text(
                                            text = "$changedInSection sửa",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                            color = CN.accent,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(CN.accentSoft)
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                TaChevronIcon(size = 16.dp, color = CN.secondary, down = isOpen)
                            }

                            if (isOpen) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    section.keys.forEach { key ->
                                        val viVal = AppTranslations.vi[key].orEmpty()
                                        val edeDefault = AppTranslations.ede[key].orEmpty()
                                        val current = edeOverrides[key] ?: edeDefault
                                        val isChanged = key in edeOverrides && edeOverrides[key] != edeDefault
                                        val isSame = current.trim().isEmpty() ||
                                            (viVal.trim().isNotEmpty() && current.trim() == viVal.trim())

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(CN.canvas)
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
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
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = key,
                                                        fontSize = 10.5.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = CN.secondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false),
                                                    )
                                                    if (isSame && !isChanged) {
                                                        Text(
                                                            text = "Chưa dịch",
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontFamily = CN.fontRounded,
                                                            color = CN.secondary,
                                                            modifier = Modifier
                                                                .clip(CircleShape)
                                                                .background(CN.well)
                                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                                if (isChanged) {
                                                    Row(
                                                        modifier = Modifier
                                                            .clickable { langState.clearEdeOverride(key) }
                                                            .padding(start = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    ) {
                                                        TaRotateCcwIcon(size = 12.dp, color = CN.accent)
                                                        Text(
                                                            text = "hoàn",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = CN.fontRounded,
                                                            color = CN.accent,
                                                        )
                                                    }
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(CN.surface)
                                                        .padding(10.dp),
                                                ) {
                                                    Text(
                                                        text = "TIẾNG VIỆT",
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        letterSpacing = 0.5.sp,
                                                        fontFamily = CN.fontRounded,
                                                        color = CN.tertiary,
                                                    )
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = viVal,
                                                        fontSize = 12.sp,
                                                        lineHeight = 18.sp,
                                                        fontFamily = CN.fontBody,
                                                        color = CN.text,
                                                    )
                                                }

                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(if (isChanged) CN.accentSoft else CN.well)
                                                        .padding(10.dp),
                                                ) {
                                                    Text(
                                                        text = "ÊĐÊ${if (isChanged) " ✎" else ""}",
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        letterSpacing = 0.5.sp,
                                                        fontFamily = CN.fontRounded,
                                                        color = if (isChanged) CN.accent else CN.secondary,
                                                    )
                                                    Spacer(Modifier.height(2.dp))
                                                    BasicTextField(
                                                        value = current,
                                                        onValueChange = { langState.setEdeOverride(key, it) },
                                                        textStyle = TextStyle(
                                                            color = CN.ink,
                                                            fontSize = 12.sp,
                                                            lineHeight = 18.sp,
                                                            fontFamily = CN.fontBody,
                                                        ),
                                                        cursorBrush = SolidColor(CN.accent),
                                                        minLines = 1,
                                                        maxLines = 5,
                                                        modifier = Modifier.fillMaxWidth(),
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

                item(key = "bottom_pad") {
                    Spacer(Modifier.height(40.dp))
                }
            }
        }
    }
}
