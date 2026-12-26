package com.yjorimhdok.pephan.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.lib.BAG_TYPE_PRESETS
import com.yjorimhdok.pephan.lib.BagTypePreset
import com.yjorimhdok.pephan.lib.formatBagCount
import com.yjorimhdok.pephan.theme.CN
import java.text.NumberFormat
import java.util.Locale
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.components.ui.ReportModalOpen

private fun fmtDialogKg(v: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    nf.maximumFractionDigits = 2
    return nf.format(v)
}

@Composable
fun BagTypePickerDialog(
    selectedPreset: BagTypePreset?,
    onSelect: (BagTypePreset?) -> Unit,
    onDismiss: () -> Unit,
    t: (String) -> String,
) {
    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp)
                .themeSurface(RoundedCornerShape(28.dp), elevation = 6.dp)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("bag_type_dialog_title"),
                        color = CN.ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = t("bag_type_dialog_sub"),
                        color = CN.secondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(CN.well)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✕", color = CN.ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Option to disable auto half-bag classification
                BagTypeOptionRow(
                    title = t("bag_type_none"),
                    subtitle = t("bag_type_none_sub"),
                    badge = "1",
                    active = selectedPreset == null,
                    onClick = {
                        onSelect(null)
                        onDismiss()
                    },
                )

                BAG_TYPE_PRESETS.forEach { preset ->
                    BagTypeOptionRow(
                        title = t(preset.titleKey),
                        subtitle = t(preset.ruleKey),
                        badge = "≤${fmtDialogKg(preset.halfMaxKg)}",
                        active = selectedPreset?.id == preset.id,
                        onClick = {
                            onSelect(preset)
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun BagTypeOptionRow(
    title: String,
    subtitle: String,
    badge: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (active) CN.ink else CN.canvas)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (active) CN.accent else CN.well)
                .padding(horizontal = 9.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = badge,
                color = if (active) Color.White else CN.ink,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                fontFamily = CN.fontRounded,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (active) CN.inkInverse else CN.ink,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CN.fontRounded,
            )
            Text(
                text = subtitle,
                color = if (active) CN.cardInkMuted else CN.secondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = CN.fontBody,
            )
        }
        if (active) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0x28FFFFFF)),
                contentAlignment = Alignment.Center,
            ) {
                Text("✓", color = CN.inkInverse, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CellBagPickerDialog(
    colIdx: Int,
    rowIdx: Int,
    cellKg: Double,
    currentWeight: Double,
    selectedPreset: BagTypePreset?,
    bagPresets: List<Double>,
    onPickWeight: (Double) -> Unit,
    onOpenBagTypePicker: () -> Unit,
    onOpenAddPreset: () -> Unit,
    onDismiss: () -> Unit,
    t: (String) -> String,
) {
    var cellPreset by remember(colIdx, rowIdx, selectedPreset) { mutableStateOf(selectedPreset) }
    var showLocalTypePicker by remember(colIdx, rowIdx) { mutableStateOf(false) }
    val autoWeight = if (cellKg > 0.0) (cellPreset?.classifyKg(cellKg) ?: 1.0) else null
    val quickOptions = (listOf(1.0) + bagPresets).distinct()

    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 400.dp)
                .themeSurface(RoundedCornerShape(28.dp), elevation = 6.dp)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("cell_bag_dialog_title"),
                        color = CN.ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                    )
                    Spacer(Modifier.height(2.dp))
                    val kgPart = if (cellKg > 0.0) " · ${fmtDialogKg(cellKg)} kg" else ""
                    Text(
                        text = "C${colIdx + 1} · #${rowIdx + 1}$kgPart · ${formatBagCount(currentWeight)} ${t("bao_unit")}",
                        color = CN.secondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = CN.fontRounded,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(CN.well)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✕", color = CN.ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            // Bag type auto-detect section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(CN.canvas)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = t("cell_bag_auto_label"),
                        color = CN.secondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                    )
                    Box(
                        modifier = Modifier
                            .themeSurface(CircleShape, elevation = 3.dp)
                            .clickable { showLocalTypePicker = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = cellPreset?.let { t(it.titleKey) } ?: t("bag_type_none"),
                            color = CN.ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                }

                if (autoWeight != null) {
                    val isHalf = autoWeight == 0.5
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isHalf) CN.accentSoft else CN.well)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHalf) t("cell_bag_half_tag") else t("cell_bag_full_tag"),
                                color = if (isHalf) CN.accent else CN.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                            )
                            Text(
                                text = cellPreset?.let { "${fmtDialogKg(cellKg)} kg · ${t(it.ruleKey)}" }
                                    ?: "${fmtDialogKg(cellKg)} kg · ${t("bag_type_none_sub")}",
                                color = CN.secondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(CN.accent)
                                .clickable {
                                    onPickWeight(autoWeight)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "${t("cell_bag_apply_btn")} · ${formatBagCount(autoWeight)}",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                            )
                        }
                    }
                } else {
                    Text(
                        text = t("bag_type_dialog_sub"),
                        color = CN.tertiary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            HorizontalDivider(color = CN.hairline, thickness = 1.dp)

            // Quick bag count pills (mirrors the row above the columns)
            Text(
                text = t("cell_bag_manual_label"),
                color = CN.secondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = CN.fontRounded,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickOptions.forEach { weight ->
                    val active = currentWeight == weight
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(CircleShape)
                            .background(if (active) CN.accent else CN.well)
                            .then(
                                if (active) Modifier else Modifier.border(1.dp, CN.hairline, CircleShape),
                            )
                            .clickable {
                                onPickWeight(weight)
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = formatBagCount(weight),
                            color = if (active) Color.White else CN.ink,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(CN.canvas)
                        .border(1.dp, CN.hairline, CircleShape)
                        .clickable {
                            onDismiss()
                            onOpenAddPreset()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", color = CN.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showLocalTypePicker) {
        BagTypePickerDialog(
            selectedPreset = cellPreset,
            onSelect = { preset -> cellPreset = preset },
            onDismiss = { showLocalTypePicker = false },
            t = t,
        )
    }
}
