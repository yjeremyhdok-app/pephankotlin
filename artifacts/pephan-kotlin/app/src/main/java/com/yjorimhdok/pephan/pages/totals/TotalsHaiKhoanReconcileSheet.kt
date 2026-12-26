package com.yjorimhdok.pephan.pages.totals

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.components.icons.IcoScale
import com.yjorimhdok.pephan.components.icons.IcoSliders
import com.yjorimhdok.pephan.components.icons.IcoStopSquare
import com.yjorimhdok.pephan.components.icons.IcoVolumeOn
import com.yjorimhdok.pephan.lib.LocalGardenOwner
import com.yjorimhdok.pephan.lib.LocalRecord
import com.yjorimhdok.pephan.lib.LocalWorker
import com.yjorimhdok.pephan.lib.SPEECH_RATE_DEFAULT
import com.yjorimhdok.pephan.lib.SPEECH_RATE_MAX
import com.yjorimhdok.pephan.lib.SPEECH_RATE_MIN
import com.yjorimhdok.pephan.lib.SpeechVoiceGender
import com.yjorimhdok.pephan.lib.formatBagCount
import com.yjorimhdok.pephan.lib.formatSpeechRate
import com.yjorimhdok.pephan.lib.getRecordColBags
import com.yjorimhdok.pephan.lib.getRecordTotalBags
import com.yjorimhdok.pephan.lib.normalizeBagValue
import com.yjorimhdok.pephan.pages.today.AudioVoiceSelectorSection
import com.yjorimhdok.pephan.theme.CN
import kotlin.math.abs
import kotlin.math.roundToInt
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.components.ui.ReportModalOpen

/**
 * Port 1:1 của Reconcile Dialog (Đối chiếu) trong HaiKhoanTotals — artifacts/pephan/src/pages/totals.tsx (lines 4900–5503).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TotalsHkReconcileSheet(
    prefs: SharedPreferences,
    open: Boolean,
    isDark: Boolean,
    onClose: () -> Unit,
    gardenOwners: List<LocalGardenOwner>,
    workers: List<LocalWorker>,
    reconcileOwnerId: Int?,
    reconcileWorkerId: Int?,
    onSelectOwner: (Int) -> Unit,
    onSelectWorker: (Int) -> Unit,
    showOwnerPicker: Boolean,
    showWorkerPicker: Boolean,
    onToggleOwnerPicker: () -> Unit,
    onToggleWorkerPicker: () -> Unit,
    reconcileMode: String,
    onChangeMode: (String) -> Unit,
    reconcileData: List<LocalRecord>,
    showAudioSettings: Boolean,
    onToggleAudioSettings: () -> Unit,
    speechRate: Double,
    onChangeSpeechRate: (Double) -> Unit,
    voiceGender: SpeechVoiceGender = SpeechVoiceGender.Female,
    onChangeVoiceGender: (SpeechVoiceGender) -> Unit = {},
    onTestSpeechRate: () -> Unit,
    readingRecordId: Int?,
    isReadingAll: Boolean = false,
    activeSpeechToken: String?,
    onToggleReadDay: (LocalRecord, String) -> Unit,
    onToggleReadAll: ((List<LocalRecord>, String) -> Unit)? = null,
    onOpenQrScan: () -> Unit,
    onOpenQrCode: () -> Unit,
    t: (String) -> String,
) {
    if (!open) return

    val readingColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
    val readingGlow = if (isDark) Color(0x4760A5FA) else Color(0x382563EB)
    val tabularStyle = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")

    ReportModalOpen(true)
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
                        .heightIn(max = 720.dp)
                        .themeSurface(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), elevation = 12.dp, strongGlass = true)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 36.dp),
                ) {
                    // Handle bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(CN.well),
                        )
                    }

                    // Header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                IcoScale(size = 16.dp, tint = CN.ink)
                            }
                            Text(
                                text = t("reconcile_title"),
                                color = CN.ink,
                                fontFamily = CN.fontRounded,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.5.sp,
                                letterSpacing = (-0.28).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            // Audio settings button
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (showAudioSettings) CN.ink else CN.well)
                                    .clickable { onToggleAudioSettings() },
                                contentAlignment = Alignment.Center,
                            ) {
                                IcoSliders(
                                    size = 16.dp,
                                    tint = if (showAudioSettings) CN.inkInverse else CN.ink,
                                )
                                if (!showAudioSettings && abs(speechRate - SPEECH_RATE_DEFAULT) > 0.01) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-2).dp, y = 2.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(CN.accent)
                                            .border(1.5.dp, CN.surface, CircleShape),
                                    )
                                }
                            }
                            // QR scan button
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(CN.accentSoft)
                                    .clickable { onOpenQrScan() },
                                contentAlignment = Alignment.Center,
                            ) {
                                TotalsScanLineIcon(size = 16.dp, color = CN.accent, strokeWidth = 2.3f)
                            }
                            // QR code button
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .clickable { onOpenQrCode() },
                                contentAlignment = Alignment.Center,
                            ) {
                                TotalsQrCodeIcon(size = 16.dp, color = CN.ink, strokeWidth = 2.2f)
                            }
                            // Read-All speaker button (both tabs)
                            if (onToggleReadAll != null) {
                                val canReadAll = reconcileData.isNotEmpty()
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isReadingAll -> CN.accent
                                                canReadAll -> CN.well
                                                else -> CN.well.copy(alpha = 0.45f)
                                            },
                                        )
                                        .then(
                                            if (canReadAll) Modifier.clickable { onToggleReadAll(reconcileData, reconcileMode) } else Modifier,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isReadingAll) {
                                        IcoStopSquare(size = 12.dp, tint = Color.White)
                                    } else {
                                        IcoVolumeOn(
                                            size = 16.dp,
                                            tint = if (canReadAll) CN.ink else CN.tertiary,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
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

                    // Audio Settings Panel
                    AnimatedVisibility(
                        visible = showAudioSettings,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(CN.canvas)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    IcoVolumeOn(size = 16.dp, tint = CN.accent)
                                    Text(
                                        text = t("audio_settings_title"),
                                        color = CN.ink,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(CN.accentSoft)
                                        .padding(horizontal = 10.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = formatSpeechRate(speechRate),
                                        color = CN.accent,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp,
                                        style = tabularStyle,
                                    )
                                }
                            }

                            // Speed presets
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val presets = listOf(
                                    t("audio_speed_slow") to 0.7,
                                    t("audio_speed_normal") to 1.0,
                                    t("audio_speed_fast") to 1.3,
                                    t("audio_speed_very_fast") to 1.7,
                                )
                                presets.forEach { (label, value) ->
                                    val active = abs(speechRate - value) < 0.05
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(32.dp)
                                            .clip(CircleShape)
                                            .background(if (active) CN.ink else CN.surface)
                                            .clickable { onChangeSpeechRate(value) }
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (active) CN.inkInverse else CN.secondary,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            // Slider
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(t("audio_speed_slow"), color = CN.secondary, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Text(t("audio_speed_label"), color = CN.secondary, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Text(t("audio_speed_fast"), color = CN.secondary, fontFamily = CN.fontRounded, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                                Slider(
                                    value = speechRate.toFloat(),
                                    onValueChange = { v ->
                                        val snapped = (v * 10f).roundToInt() / 10.0
                                        onChangeSpeechRate(snapped)
                                    },
                                    valueRange = SPEECH_RATE_MIN.toFloat()..SPEECH_RATE_MAX.toFloat(),
                                    steps = 14,
                                    colors = SliderDefaults.colors(
                                        thumbColor = CN.accent,
                                        activeTrackColor = CN.accent,
                                        inactiveTrackColor = CN.hairline,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            AudioVoiceSelectorSection(
                                voiceGender = voiceGender,
                                onChangeVoice = onChangeVoiceGender,
                                t = t,
                                inactiveBg = CN.surface,
                            )

                            // Test button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(CircleShape)
                                        .background(CN.accent)
                                        .clickable { onTestSpeechRate() }
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    IcoVolumeOn(size = 14.dp, tint = Color.White)
                                    Text(
                                        text = t("audio_test_btn"),
                                        color = Color.White,
                                        fontFamily = CN.fontRounded,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp,
                                    )
                                }
                            }
                        }
                    }

                    // Owner & Worker Pickers
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Owner picker button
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
                            TotalsOwnerFabIcon(prefs = prefs, active = true, size = 34.dp, ownerId = reconcileOwnerId, onWell = showOwnerPicker)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = t("garden_label"),
                                    color = CN.secondary,
                                    fontFamily = CN.fontBody,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                )
                                Text(
                                    text = gardenOwners.find { it.id == reconcileOwnerId }?.name ?: t("reconcile_pick_owner"),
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
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                gardenOwners.forEach { g ->
                                    val active = reconcileOwnerId == g.id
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
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (active) {
                                            TotalsCheckIcon(size = 16.dp, color = CN.inkInverse, strokeWidth = 2.8f)
                                        }
                                    }
                                }
                            }
                        }

                        // Worker picker button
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
                            TotalsWorkerFabIcon(prefs = prefs, active = true, size = 34.dp, workerId = reconcileWorkerId)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = t("worker_picker"),
                                    color = CN.secondary,
                                    fontFamily = CN.fontBody,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                )
                                Text(
                                    text = workers.find { it.id == reconcileWorkerId }?.name ?: t("reconcile_pick_worker"),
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
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                workers.forEach { w ->
                                    val active = reconcileWorkerId == w.id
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
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (active) {
                                            TotalsCheckIcon(size = 16.dp, color = CN.inkInverse, strokeWidth = 2.8f)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Segmented mode pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .clip(CircleShape)
                            .background(CN.canvas)
                            .padding(4.dp),
                    ) {
                        listOf(
                            "columns" to t("reconcile_mode_cols"),
                            "kg" to t("reconcile_mode_kg"),
                        ).forEach { (mode, label) ->
                            val active = reconcileMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (active) CN.ink else Color.Transparent)
                                    .clickable { onChangeMode(mode) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) CN.inkInverse else CN.secondary,
                                    fontFamily = CN.fontRounded,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                )
                            }
                        }
                    }

                    // Scrollable records body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(if (reconcileMode == "kg") 8.dp else 10.dp),
                    ) {
                        if (reconcileOwnerId == null || reconcileWorkerId == null) {
                            ReconcileEmptyBox(t("reconcile_pick_hint"))
                        } else if (reconcileData.isEmpty()) {
                            ReconcileEmptyBox(t("reconcile_no_data"))
                        } else if (reconcileMode == "kg") {
                            reconcileData.forEach { r ->
                                val colSums = r.columns.map { col -> col.sum() }
                                val recBags = getRecordTotalBags(r)
                                val hasMultipleCols = colSums.size > 1
                                val isReadingThis = readingRecordId == r.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isReadingThis) {
                                                Modifier.shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = readingGlow, spotColor = readingGlow)
                                            } else Modifier
                                        )
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(CN.canvas)
                                        .border(2.dp, if (isReadingThis) readingColor else Color.Transparent, RoundedCornerShape(20.dp))
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    val dateActiveKg = activeSpeechToken == "${r.id}-date"
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = totalsFormatDateDmy(r.date),
                                            color = if (dateActiveKg) CN.accent else CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            style = tabularStyle,
                                        )
                                        if (r.fromScan) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(CN.well)
                                                    .padding(horizontal = 7.dp, vertical = 2.dp),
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
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    FlowRow(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        val isTotalActive = activeSpeechToken == "${r.id}-kg-total"
                                        if (hasMultipleCols) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isTotalActive) CN.accentSoft else Color.Transparent)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                colSums.forEachIndexed { i, s ->
                                                    if (i > 0) {
                                                        Text(
                                                            text = " | ",
                                                            color = CN.tertiary,
                                                            fontSize = 13.5.sp,
                                                        )
                                                    }
                                                    val tokActive = activeSpeechToken == "${r.id}-kg-c$i"
                                                    Text(
                                                        text = "${totalsFormatNumCompact(s)} kg",
                                                        color = if (tokActive || isTotalActive) CN.accent else CN.ink,
                                                        fontFamily = CN.fontRounded,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 13.5.sp,
                                                        style = tabularStyle,
                                                        modifier = if (tokActive) {
                                                            Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(CN.accentSoft)
                                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                                        } else Modifier,
                                                    )
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = "${totalsFormatNumCompact(r.totalKg)} kg",
                                                color = if (isTotalActive) CN.accent else CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.5.sp,
                                                style = tabularStyle,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isTotalActive) CN.accentSoft else Color.Transparent)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        if (recBags > 0) {
                                            val bagsActive = activeSpeechToken == "${r.id}-bags"
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(if (bagsActive) CN.accent else CN.accentSoft)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = "${formatBagCount(recBags)} ${t("bao_unit")}",
                                                    color = if (bagsActive) Color.White else CN.accent,
                                                    fontFamily = CN.fontRounded,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 10.5.sp,
                                                    style = tabularStyle,
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (isReadingThis) CN.accent else CN.surface)
                                                .clickable { onToggleReadDay(r, "kg") },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (isReadingThis) {
                                                IcoStopSquare(size = 12.dp, tint = Color.White)
                                            } else {
                                                IcoVolumeOn(size = 14.dp, tint = CN.ink)
                                            }
                                        }
                                    }
                                }
                            }
                            ReconcileTotalFooter(
                                reconcileData = reconcileData,
                                activeSpeechToken = activeSpeechToken,
                                t = t,
                            )
                        } else {
                            reconcileData.forEach { r ->
                                val dayKg = r.totalKg
                                val recBags = getRecordTotalBags(r)
                                val isReadingThis = readingRecordId == r.id
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isReadingThis) {
                                                Modifier.shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = readingGlow, spotColor = readingGlow)
                                            } else Modifier
                                        )
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CN.canvas)
                                        .border(2.dp, if (isReadingThis) readingColor else Color.Transparent, RoundedCornerShape(22.dp)),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        val dateActiveCol = activeSpeechToken == "${r.id}-date"
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = totalsFormatDateDmy(r.date),
                                                color = if (dateActiveCol) CN.accent else CN.ink,
                                                fontFamily = CN.fontRounded,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.5.sp,
                                                style = tabularStyle,
                                            )
                                            if (r.fromScan) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(CN.well)
                                                        .padding(horizontal = 7.dp, vertical = 2.dp),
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
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .height(24.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isReadingThis) CN.accent else CN.surface)
                                                    .clickable { onToggleReadDay(r, "columns") }
                                                    .padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                if (isReadingThis) {
                                                    IcoStopSquare(size = 10.dp, tint = Color.White)
                                                } else {
                                                    IcoVolumeOn(size = 12.dp, tint = CN.ink)
                                                }
                                                Text(
                                                    text = if (isReadingThis) t("read_stop_btn") else t("read_day_btn"),
                                                    color = if (isReadingThis) Color.White else CN.ink,
                                                    fontFamily = CN.fontRounded,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 10.5.sp,
                                                    maxLines = 1,
                                                )
                                            }
                                            if (recBags > 0) {
                                                val bagsActive = activeSpeechToken == "${r.id}-bags"
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (bagsActive) CN.accent else CN.accentSoft)
                                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                                ) {
                                                    Text(
                                                        text = "${formatBagCount(recBags)} ${t("bao_unit")}",
                                                        color = if (bagsActive) Color.White else CN.accent,
                                                        fontFamily = CN.fontRounded,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 11.sp,
                                                        style = tabularStyle,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CN.hairline))
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        r.columns.forEachIndexed { colIdx, col ->
                                            val cells = col.filter { it != 0.0 }
                                            val colSum = cells.sum()
                                            val colBag = normalizeBagValue(getRecordColBags(r).getOrNull(colIdx))
                                            val lblActive = activeSpeechToken == "${r.id}-c$colIdx-lbl"
                                            val sumActive = activeSpeechToken == "${r.id}-c$colIdx-sum"
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    text = "${t("col_label")} ${colIdx + 1}:",
                                                    color = if (lblActive) CN.accent else CN.secondary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier
                                                        .width(56.dp)
                                                        .padding(top = 2.dp),
                                                )
                                                FlowRow(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    if (cells.isNotEmpty()) {
                                                        cells.forEachIndexed { vi, v ->
                                                            val vActive = activeSpeechToken == "${r.id}-c$colIdx-v$vi"
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                if (vi > 0) {
                                                                    Text(
                                                                        text = "| ",
                                                                        color = CN.tertiary,
                                                                        fontSize = 13.5.sp,
                                                                    )
                                                                }
                                                                Text(
                                                                    text = totalsFormatNumCompact(v),
                                                                    color = if (vActive) Color.White else CN.ink,
                                                                    fontFamily = CN.fontRounded,
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 13.5.sp,
                                                                    style = tabularStyle,
                                                                    modifier = if (vActive) {
                                                                        Modifier
                                                                            .clip(RoundedCornerShape(6.dp))
                                                                            .background(CN.accent)
                                                                            .padding(horizontal = 4.dp)
                                                                    } else Modifier,
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = " =",
                                                            color = CN.tertiary,
                                                            fontSize = 13.5.sp,
                                                        )
                                                        Text(
                                                            text = totalsFormatNumCompact(colSum),
                                                            color = if (sumActive) Color.White else CN.accent,
                                                            fontFamily = CN.fontRounded,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 13.5.sp,
                                                            style = tabularStyle,
                                                            modifier = if (sumActive) {
                                                                Modifier
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .background(CN.accent)
                                                                    .padding(horizontal = 5.dp)
                                                            } else Modifier,
                                                        )
                                                    } else {
                                                        Text(text = "—", color = CN.tertiary, fontSize = 13.5.sp)
                                                    }
                                                    if (colBag > 0) {
                                                        val colBagActive = activeSpeechToken == "${r.id}-c$colIdx-bag"
                                                        Box(
                                                            modifier = Modifier
                                                                .padding(start = 4.dp)
                                                                .clip(CircleShape)
                                                                .background(if (colBagActive) CN.accent else CN.accentSoft)
                                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                                        ) {
                                                            Text(
                                                                text = "${formatBagCount(colBag)} ${t("bao_unit")}",
                                                                color = if (colBagActive) Color.White else CN.accent,
                                                                fontFamily = CN.fontRounded,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = 10.sp,
                                                                style = tabularStyle,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    val dayTotalActive = activeSpeechToken == "${r.id}-day-total"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (dayTotalActive) CN.accentSoft else CN.well)
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${t("reconcile_total")}: ",
                                            color = if (dayTotalActive) CN.accent else CN.secondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "${totalsFormatNumCompact(dayKg)} kg",
                                            color = if (dayTotalActive) CN.accent else CN.ink,
                                            fontFamily = CN.fontRounded,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            style = tabularStyle,
                                        )
                                    }
                                }
                            }
                            if (reconcileData.isNotEmpty()) {
                                ReconcileTotalFooter(
                                    reconcileData = reconcileData,
                                    activeSpeechToken = activeSpeechToken,
                                    t = t,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReconcileEmptyBox(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CN.canvas)
            .padding(horizontal = 16.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(2.dp, CN.hairline, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            IcoScale(size = 24.dp, tint = CN.tertiary)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = message,
            color = CN.secondary,
            fontFamily = CN.fontRounded,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ReconcileTotalFooter(
    reconcileData: List<LocalRecord>,
    activeSpeechToken: String? = null,
    t: (String) -> String,
) {
    val totalKg = reconcileData.sumOf { it.totalKg }
    val totalBags = reconcileData.sumOf { getRecordTotalBags(it) }
    val isTotalKgActive = activeSpeechToken == "grand-total"
    val isTotalBagsActive = activeSpeechToken == "grand-total-bags"
    val isAnyActive = isTotalKgActive || isTotalBagsActive
    val tabularStyle = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .then(
                if (isAnyActive) Modifier.border(2.dp, CN.accent, RoundedCornerShape(22.dp))
                else Modifier,
            )
            .clip(RoundedCornerShape(22.dp))
            .background(CN.cardInkBg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = t("reconcile_total"),
            color = if (isTotalKgActive) CN.accent else CN.cardInkMuted,
            fontFamily = CN.fontRounded,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${totalsFormatNumCompact(totalKg)} kg",
                color = if (isTotalKgActive) CN.accent else CN.cardInkFg,
                fontFamily = CN.fontRounded,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.5.sp,
                style = tabularStyle,
            )
            if (totalBags > 0) {
                Text(
                    text = " · ${formatBagCount(totalBags)} ${t("bao_unit")}",
                    color = if (isTotalBagsActive) Color.White else CN.accent,
                    fontFamily = CN.fontRounded,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.5.sp,
                    style = tabularStyle,
                )
            }
        }
    }
}
