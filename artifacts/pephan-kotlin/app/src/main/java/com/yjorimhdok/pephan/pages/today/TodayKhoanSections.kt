package com.yjorimhdok.pephan.pages.today

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.OwnerAvatarIcon
import com.yjorimhdok.pephan.components.WorkerAvatarIcon
import com.yjorimhdok.pephan.components.icons.IcoDollar
import com.yjorimhdok.pephan.components.icons.IcoHopTac
import com.yjorimhdok.pephan.components.icons.IcoKetHop
import com.yjorimhdok.pephan.components.icons.IcoPlus
import com.yjorimhdok.pephan.components.icons.IcoVolumeOn
import com.yjorimhdok.pephan.components.ui.nookElevatedSurface
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.lib.LocalGardenOwner
import com.yjorimhdok.pephan.lib.LocalWorker
import com.yjorimhdok.pephan.lib.SPEECH_RATE_MAX
import com.yjorimhdok.pephan.lib.SPEECH_RATE_MIN
import com.yjorimhdok.pephan.lib.SecondaryJobData
import com.yjorimhdok.pephan.lib.SpeechVoiceGender
import com.yjorimhdok.pephan.lib.computeColBagsFromCells
import com.yjorimhdok.pephan.lib.formatBagCount
import com.yjorimhdok.pephan.lib.formatSpeechRate
import com.yjorimhdok.pephan.lib.hasCellSeparator
import com.yjorimhdok.pephan.lib.nextCellCoord
import com.yjorimhdok.pephan.lib.normalizeBagValue
import com.yjorimhdok.pephan.lib.stripNonDigits
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToLong

/**
 * Port 1:1 từ các input section trong: artifacts/pephan/src/pages/today.tsx
 */

@Composable
fun TodayAutoSaveFooter(
    status: String, // "idle" | "saving" | "saved"
    missingWorkerOrGarden: Boolean,
    t: (String) -> String,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            status == "saving" -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = CN.ink,
                    trackColor = CN.well,
                )
                Text(
                    text = t("auto_saving"),
                    color = CN.secondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = CN.fontBody,
                )
            }
            status == "saved" -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TodayLucideCheckCircle(size = 14.dp, color = CN.ink)
                Text(
                    text = t("auto_saved"),
                    color = CN.ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CN.fontRounded,
                )
            }
            missingWorkerOrGarden -> Text(
                text = t("auto_save_hint"),
                color = CN.tertiary,
                fontSize = 12.sp,
                fontFamily = CN.fontBody,
            )
        }
    }
}

@Composable
fun VoiceGenderLogo(
    gender: SpeechVoiceGender,
    size: Dp = 18.dp,
    tint: Color = CN.ink,
    accent: Color = CN.accent,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.095f
        val strokeStyle = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Head circle (slightly shifted left to leave room for PEPHAN-style sound wave dot/arc)
        val cx = w * 0.40f
        if (gender == SpeechVoiceGender.Female) {
            // Soft bob hair arc wrapping head
            val hair = Path().apply {
                moveTo(cx - w * 0.23f, h * 0.44f)
                quadraticTo(cx - w * 0.23f, h * 0.14f, cx, h * 0.14f)
                quadraticTo(cx + w * 0.23f, h * 0.14f, cx + w * 0.23f, h * 0.44f)
                quadraticTo(cx + w * 0.26f, h * 0.56f, cx + w * 0.16f, h * 0.56f)
            }
            drawPath(hair, color = tint, style = strokeStyle)
            // Hair left curl
            val leftHair = Path().apply {
                moveTo(cx - w * 0.23f, h * 0.44f)
                quadraticTo(cx - w * 0.26f, h * 0.56f, cx - w * 0.16f, h * 0.56f)
            }
            drawPath(leftHair, color = tint, style = strokeStyle)
            // Face circle
            drawCircle(
                color = tint,
                radius = w * 0.135f,
                center = Offset(cx, h * 0.38f),
                style = strokeStyle,
            )
            // Rounded shoulders
            val shoulders = Path().apply {
                moveTo(cx - w * 0.24f, h * 0.84f)
                quadraticTo(cx - w * 0.20f, h * 0.62f, cx, h * 0.62f)
                quadraticTo(cx + w * 0.20f, h * 0.62f, cx + w * 0.24f, h * 0.84f)
            }
            drawPath(shoulders, color = tint, style = strokeStyle)
        } else {
            // Male head circle + clean short hair crown accent
            drawCircle(
                color = tint,
                radius = w * 0.16f,
                center = Offset(cx, h * 0.34f),
                style = strokeStyle,
            )
            // Broad geometric shoulders
            val shoulders = Path().apply {
                moveTo(cx - w * 0.28f, h * 0.84f)
                quadraticTo(cx - w * 0.25f, h * 0.59f, cx, h * 0.59f)
                quadraticTo(cx + w * 0.25f, h * 0.59f, cx + w * 0.28f, h * 0.84f)
            }
            drawPath(shoulders, color = tint, style = strokeStyle)
        }

        // Signature PEPHAN accent sound-wave dot + arc on top right
        drawCircle(
            color = accent,
            radius = w * 0.065f,
            center = Offset(w * 0.78f, h * 0.30f),
        )
        val wave = Path().apply {
            moveTo(w * 0.74f, h * 0.45f)
            quadraticTo(w * 0.90f, h * 0.52f, w * 0.76f, h * 0.64f)
        }
        drawPath(wave, color = accent, style = Stroke(width = stroke * 0.9f, cap = StrokeCap.Round))
    }
}

@Composable
fun AudioVoiceSelectorSection(
    voiceGender: SpeechVoiceGender,
    onChangeVoice: (SpeechVoiceGender) -> Unit,
    t: (String) -> String,
    inactiveBg: Color = CN.surface,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(CN.ink),
                contentAlignment = Alignment.Center,
            ) {
                VoiceGenderLogo(
                    gender = voiceGender,
                    size = 14.dp,
                    tint = CN.inkInverse,
                    accent = CN.accent,
                )
            }
            Text(
                text = t("audio_voice_title"),
                color = CN.ink,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CN.fontRounded,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val options = listOf(
                SpeechVoiceGender.Female to t("audio_voice_female"),
                SpeechVoiceGender.Male to t("audio_voice_male"),
            )
            options.forEach { (option, label) ->
                val active = voiceGender == option
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(CircleShape)
                        .background(if (active) CN.ink else inactiveBg)
                        .border(1.dp, if (active) CN.ink else CN.hairline, CircleShape)
                        .clickable { onChangeVoice(option) }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                ) {
                    VoiceGenderLogo(
                        gender = option,
                        size = 18.dp,
                        tint = if (active) CN.inkInverse else CN.secondary,
                        accent = if (active) CN.accent else CN.tertiary,
                    )
                    Text(
                        text = label,
                        color = if (active) CN.inkInverse else CN.secondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun TodayAudioSettingsPanel(
    visible: Boolean,
    rate: Double,
    onChangeRate: (Double) -> Unit,
    voiceGender: SpeechVoiceGender = SpeechVoiceGender.Female,
    onChangeVoice: (SpeechVoiceGender) -> Unit = {},
    onTestRate: () -> Unit,
    t: (String) -> String,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(200)) + fadeIn(tween(200)),
        exit = shrinkVertically(tween(200)) + fadeOut(tween(200)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(CN.canvas)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IcoVolumeOn(size = 16.dp, tint = CN.accent)
                    Text(
                        text = t("audio_settings_title"),
                        color = CN.ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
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
                        text = formatSpeechRate(rate),
                        color = CN.accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                }
            }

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
                presets.forEach { (label, valDouble) ->
                    val active = abs(rate - valDouble) < 0.05
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(CircleShape)
                            .background(if (active) CN.ink else CN.surface)
                            .clickable { onChangeRate(valDouble) }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            color = if (active) CN.inkInverse else CN.secondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(t("audio_speed_slow"), color = CN.secondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                    Text(t("audio_speed_label"), color = CN.secondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                    Text(t("audio_speed_fast"), color = CN.secondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                }
                Slider(
                    value = rate.toFloat(),
                    onValueChange = { onChangeRate(((it * 10f).roundToLong() / 10.0)) },
                    valueRange = SPEECH_RATE_MIN.toFloat()..SPEECH_RATE_MAX.toFloat(),
                    steps = 14,
                    colors = SliderDefaults.colors(
                        thumbColor = CN.accent,
                        activeTrackColor = CN.accent,
                        inactiveTrackColor = CN.well,
                    ),
                )
            }

            AudioVoiceSelectorSection(
                voiceGender = voiceGender,
                onChangeVoice = onChangeVoice,
                t = t,
                inactiveBg = CN.surface,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(CircleShape)
                        .background(CN.accent)
                        .clickable(onClick = onTestRate)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IcoVolumeOn(size = 14.dp, tint = Color.White)
                    Text(
                        text = t("audio_test_btn"),
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                    )
                }
            }
        }
    }
}

@Composable
fun TodayBagPresetsRow(
    allBagPresets: List<Double>,
    pendingBagWeight: Double?,
    readNumbersMode: Boolean,
    onToggleWeight: (Double) -> Unit,
    onOpenAdd: () -> Unit,
    t: (String) -> String,
    horizontalPadding: Dp = 14.dp,
    bottomPadding: Dp = 10.dp,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = horizontalPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = t("bag_preset_group_label"),
                color = CN.secondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = CN.fontRounded,
            )
            if (readNumbersMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IcoVolumeOn(size = 12.dp, tint = CN.accent)
                    Text(
                        text = t("read_nums_on_hint"),
                        color = CN.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .nookElevatedSurface(CircleShape, CN.canvas, elevation = 3.dp)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            allBagPresets.forEach { w ->
                val active = pendingBagWeight == w
                Box(
                    modifier = Modifier
                        .height(22.dp)
                        .widthIn(min = 26.dp)
                        .nookElevatedSurface(
                            shape = CircleShape,
                            backgroundColor = if (active) CN.accent else CN.surface,
                            elevation = 3.dp,
                            borderWidth = if (active) 1.5.dp else 1.dp,
                            borderColor = if (active) CN.accentSoft else null,
                            showTopLip = !active,
                        )
                        .clickable { onToggleWeight(w) }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = formatBagCount(w),
                        color = if (active) Color.White else CN.ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .nookElevatedSurface(CircleShape, CN.surface, elevation = 3.dp, showTopLip = false)
                    .clickable(onClick = onOpenAdd),
                contentAlignment = Alignment.Center,
            ) {
                IcoPlus(size = 10.dp, tint = CN.ink)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayHoLikeSection(
    prefs: SharedPreferences,
    calcType: String,
    holeCount: Double,
    pricePerHole: Double,
    workers: List<LocalWorker>,
    gardenOwners: List<LocalGardenOwner>,
    gardenOwnerId: Int?,
    hoWorkerIds: List<Int>,
    lamChung: Boolean,
    autoSaveStatus: String,
    missingWorkerOrGarden: Boolean,
    onHoleCountChange: (Double) -> Unit,
    onPriceChange: (Double) -> Unit,
    onSelectGarden: (Int) -> Unit,
    onTapWorker: (Int) -> Unit,
    onToggleLamChung: () -> Unit,
    t: (String) -> String,
) {
    val unitLabel = when (calcType) {
        "bao" -> t("bao_unit")
        "san_luong_kg" -> "kg"
        else -> t("ho_unit")
    }
    val countLabel = when (calcType) {
        "bao" -> t("bao_count_label")
        "san_luong_kg" -> t("sl_kg_count_label")
        else -> t("ho_count_label")
    }
    val priceLabel = when (calcType) {
        "bao" -> t("bao_price_label")
        "san_luong_kg" -> t("sl_kg_price_label")
        else -> t("ho_price_label")
    }
    val gardenTitle = when (calcType) {
        "ho" -> t("garden_label_lc")
        "bao" -> t("lc_owner_fallback")
        else -> t("garden_label")
    }

    var countDraft by remember(holeCount) { mutableStateOf(if (holeCount == 0.0) "" else formatTodayNum(holeCount)) }
    var priceDraft by remember(pricePerHole) { mutableStateOf(if (pricePerHole == 0.0) "" else formatTodayNum(pricePerHole)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .nookElevatedSurface(RoundedCornerShape(24.dp), CN.canvas, elevation = 4.dp)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(countLabel, color = CN.secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontBody, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    if (countDraft.isEmpty()) {
                        Text("0", color = CN.ink.copy(alpha = 0.25f), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, fontFamily = CN.fontRounded)
                    }
                    BasicTextField(
                        value = countDraft,
                        onValueChange = { raw ->
                            countDraft = raw
                            onHoleCountChange((raw.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0))
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = TextStyle(
                            color = CN.ink,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            textAlign = TextAlign.Center,
                            fontFeatureSettings = "tnum",
                        ),
                        cursorBrush = SolidColor(CN.ink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(unitLabel, color = CN.tertiary, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = CN.fontBody)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .nookElevatedSurface(RoundedCornerShape(24.dp), CN.canvas, elevation = 4.dp)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(priceLabel, color = CN.secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontBody, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    if (priceDraft.isEmpty()) {
                        Text("0", color = CN.ink.copy(alpha = 0.25f), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, fontFamily = CN.fontRounded)
                    }
                    BasicTextField(
                        value = priceDraft,
                        onValueChange = { raw ->
                            priceDraft = raw
                            onPriceChange((raw.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0))
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            color = CN.ink,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            textAlign = TextAlign.Center,
                            fontFeatureSettings = "tnum",
                        ),
                        cursorBrush = SolidColor(CN.ink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("${t("currency_nghin")} / $unitLabel", color = CN.tertiary, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = CN.fontBody)
            }
        }

        // Garden chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nookElevatedSurface(RoundedCornerShape(24.dp), CN.canvas, elevation = 4.dp)
                .padding(16.dp),
        ) {
            Text(
                text = gardenTitle,
                color = CN.secondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = CN.fontBody,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            if (gardenOwners.isEmpty()) {
                Text(t("no_gardens_ho"), color = CN.tertiary, fontSize = 12.sp, fontStyle = FontStyle.Italic)
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    gardenOwners.forEach { g ->
                        val active = gardenOwnerId == g.id
                        Row(
                            modifier = Modifier
                                .nookElevatedSurface(
                                    shape = CircleShape,
                                    backgroundColor = if (active) CN.ink else CN.surface,
                                    elevation = 3.dp,
                                    borderColor = if (active) Color.White.copy(alpha = 0.18f) else null,
                                )
                                .clickable { onSelectGarden(g.id) }
                                .padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OwnerAvatarIcon(prefs = prefs, size = 22.dp, onWell = active, ownerId = g.id)
                            Text(
                                text = g.name,
                                color = if (active) CN.surface else CN.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                            )
                        }
                    }
                }
            }
        }

        // Worker chips + Làm chung toggle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nookElevatedSurface(RoundedCornerShape(24.dp), CN.canvas, elevation = 4.dp)
                .padding(16.dp),
        ) {
            Text(
                text = buildAnnotatedString {
                    append(t("worker_label_khoan"))
                    append(" ")
                    withStyle(SpanStyle(color = CN.tertiary, fontWeight = FontWeight.Normal)) {
                        append(t("ho_worker_double_tap_hint"))
                    }
                },
                color = CN.secondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = CN.fontBody,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            if (workers.isEmpty()) {
                Text(t("no_workers_ho"), color = CN.tertiary, fontSize = 12.sp, fontStyle = FontStyle.Italic)
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    workers.forEach { w ->
                        val sel = w.id in hoWorkerIds
                        Row(
                            modifier = Modifier
                                .nookElevatedSurface(
                                    shape = CircleShape,
                                    backgroundColor = if (sel) CN.ink else CN.surface,
                                    elevation = 3.dp,
                                    borderColor = if (sel) Color.White.copy(alpha = 0.18f) else null,
                                )
                                .clickable { onTapWorker(w.id) }
                                .padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            WorkerAvatarIcon(prefs = prefs, size = 22.dp, inverted = sel, workerId = w.id)
                            Text(
                                text = w.name,
                                color = if (sel) CN.surface else CN.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                            )
                            if (sel) {
                                TodayLucideCheck(size = 14.dp, color = CN.surface, strokeWidth = 2.6f)
                            }
                        }
                    }
                }
            }
            if (hoWorkerIds.size > 1) {
                Text(
                    text = "${hoWorkerIds.size} ${t("ho_split_hint")}",
                    color = CN.ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CN.fontRounded,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = CN.hairline)
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(t("lam_chung_label"), color = CN.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                    Text(t("lam_chung_hint"), color = CN.secondary, fontSize = 11.sp, fontFamily = CN.fontBody, modifier = Modifier.padding(top = 2.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (lamChung) t("lam_chung_on") else t("lam_chung_off"),
                        color = if (lamChung) CN.accent else CN.tertiary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                    )
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(28.dp)
                            .clip(CircleShape)
                            .background(if (lamChung) CN.ink else CN.well)
                            .clickable(onClick = onToggleLamChung),
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(x = if (lamChung) 24.dp else 4.dp, y = 4.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(CN.surface),
                        )
                    }
                }
            }
        }
    }

    // Ink summary card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            .nookElevatedSurface(
                shape = RoundedCornerShape(26.dp),
                backgroundColor = CN.cardInkBg,
                elevation = 7.dp,
                borderColor = Color.White.copy(alpha = 0.18f),
            )
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = t("today_khoan_total"),
            color = CN.cardInkMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = CN.fontBody,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = CN.cardInkFg, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)) {
                    append(formatTodayNum(holeCount))
                    append(" ")
                }
                withStyle(SpanStyle(color = CN.cardInkMuted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)) {
                    append(unitLabel)
                }
            },
            fontFamily = CN.fontRounded,
        )
        if (pricePerHole > 0.0 && holeCount > 0.0) {
            val total = (holeCount * pricePerHole * 1000.0).roundToLong()
            Text(
                text = buildAnnotatedString {
                    append("${formatTodayNum(holeCount)} × ${formatTodayNum(pricePerHole)} ${t("currency_nghin")} = ")
                    withStyle(SpanStyle(color = CN.accent, fontWeight = FontWeight.ExtraBold)) {
                        append("${formatTodayVnd(total)} đ")
                    }
                },
                color = CN.cardInkMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = CN.fontRounded,
                modifier = Modifier.padding(top = 8.dp),
            )
            if (hoWorkerIds.size > 1) {
                Text(
                    text = "÷ ${hoWorkerIds.size} ${t("worker_unit_person")} (${t("doi_label")})",
                    color = CN.cardInkMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text(
                    text = "${t("per_person_label")}: ${formatTodayVnd((total.toDouble() / hoWorkerIds.size).roundToLong())} đ",
                    color = CN.cardInkFg,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }

    TodayAutoSaveFooter(status = autoSaveStatus, missingWorkerOrGarden = missingWorkerOrGarden, t = t)
}

@Composable
fun TodaySaoHectaSection(
    areaValue: Double,
    areaUnit: String,
    pricePerArea: Double,
    workerCount: Int,
    autoSaveStatus: String,
    missingWorkerOrGarden: Boolean,
    onAreaChange: (Double) -> Unit,
    onUnitChange: (String) -> Unit,
    onPriceChange: (Double) -> Unit,
    onWorkerCountChange: (Int) -> Unit,
    t: (String) -> String,
) {
    var areaDraft by remember(areaValue) { mutableStateOf(if (areaValue == 0.0) "" else formatTodayNum(areaValue)) }
    var priceDraft by remember(pricePerArea) { mutableStateOf(if (pricePerArea <= 0.0) "" else formatTodayNum(pricePerArea)) }
    var workerDraft by remember(workerCount) { mutableStateOf(workerCount.toString()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .nookElevatedSurface(RoundedCornerShape(24.dp), CN.canvas, elevation = 4.dp)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(t("sao_area_label"), color = CN.secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontBody)
                Spacer(Modifier.height(8.dp))
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    if (areaDraft.isEmpty()) {
                        Text("0", color = CN.ink.copy(alpha = 0.25f), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, fontFamily = CN.fontRounded)
                    }
                    BasicTextField(
                        value = areaDraft,
                        onValueChange = { raw ->
                            areaDraft = raw
                            onAreaChange((raw.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0))
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(color = CN.ink, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, fontFamily = CN.fontRounded, textAlign = TextAlign.Center, fontFeatureSettings = "tnum"),
                        cursorBrush = SolidColor(CN.ink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("met", "sao", "hecta").forEach { u ->
                        val active = areaUnit == u
                        Box(
                            modifier = Modifier
                                .nookElevatedSurface(
                                    shape = CircleShape,
                                    backgroundColor = if (active) CN.ink else CN.surface,
                                    elevation = 3.dp,
                                    borderColor = if (active) Color.White.copy(alpha = 0.18f) else null,
                                )
                                .clickable { onUnitChange(u) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(t("unit_$u"), color = if (active) CN.surface else CN.secondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .nookElevatedSurface(RoundedCornerShape(24.dp), CN.canvas, elevation = 4.dp)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(t("sao_price_label"), color = CN.secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontBody)
                Spacer(Modifier.height(8.dp))
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    if (priceDraft.isEmpty()) {
                        Text("0", color = CN.ink.copy(alpha = 0.25f), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, fontFamily = CN.fontRounded)
                    }
                    BasicTextField(
                        value = priceDraft,
                        onValueChange = { raw ->
                            priceDraft = raw
                            val v = raw.replace(',', '.').toDoubleOrNull()
                            if (v != null && v > 0.0) onPriceChange(v)
                            else if (raw.isEmpty()) onPriceChange(0.0)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(color = CN.ink, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, fontFamily = CN.fontRounded, textAlign = TextAlign.Center, fontFeatureSettings = "tnum"),
                        cursorBrush = SolidColor(CN.ink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("${t("currency_nghin")} đ/${t("unit_met")}·${t("unit_sao")}·${t("unit_hecta")}", color = CN.tertiary, fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFamily = CN.fontBody, textAlign = TextAlign.Center)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nookElevatedSurface(RoundedCornerShape(24.dp), CN.canvas, elevation = 4.dp)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(t("sao_workers_label"), color = CN.secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontBody, modifier = Modifier.padding(bottom = 12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .themeSurface(CircleShape, elevation = 4.dp)
                        .clickable { onWorkerCountChange((workerCount - 1).coerceAtLeast(1)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("−", color = CN.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, fontFamily = CN.fontRounded)
                }
                BasicTextField(
                    value = workerDraft,
                    onValueChange = { raw ->
                        workerDraft = raw
                        val v = raw.toIntOrNull()
                        if (v != null && v >= 1) onWorkerCountChange(v)
                        else if (raw.isEmpty()) onWorkerCountChange(1)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = TextStyle(color = CN.ink, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, fontFamily = CN.fontRounded, textAlign = TextAlign.Center, fontFeatureSettings = "tnum"),
                    cursorBrush = SolidColor(CN.ink),
                    modifier = Modifier.width(64.dp),
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .nookElevatedSurface(CircleShape, CN.ink, elevation = 4.dp, borderColor = Color.White.copy(alpha = 0.18f))
                        .clickable { onWorkerCountChange(workerCount + 1) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", color = CN.surface, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, fontFamily = CN.fontRounded)
                }
            }
            Text(t("worker_unit_person"), color = CN.tertiary, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            .nookElevatedSurface(
                shape = RoundedCornerShape(26.dp),
                backgroundColor = CN.cardInkBg,
                elevation = 7.dp,
                borderColor = Color.White.copy(alpha = 0.18f),
            )
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(t("today_khoan_total"), color = CN.cardInkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontBody, modifier = Modifier.padding(bottom = 4.dp))
        if (pricePerArea > 0.0) {
            val total = (pricePerArea * 1000.0).roundToLong()
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = CN.cardInkFg, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)) {
                        append(formatTodayVnd(total))
                        append(" ")
                    }
                    withStyle(SpanStyle(color = CN.cardInkMuted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)) {
                        append("đ")
                    }
                },
                fontFamily = CN.fontRounded,
            )
            if (workerCount > 1) {
                Text("÷ $workerCount ${t("worker_unit_person")}", color = CN.cardInkMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                Text(
                    text = "${t("per_person_label")}: ${formatTodayVnd((total.toDouble() / workerCount).roundToLong())} đ",
                    color = CN.accent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        } else {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = CN.cardInkFg, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)) {
                        append(formatTodayNum(areaValue))
                        append(" ")
                    }
                    withStyle(SpanStyle(color = CN.cardInkMuted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)) {
                        append(t("unit_$areaUnit"))
                    }
                },
                fontFamily = CN.fontRounded,
            )
        }
    }

    TodayAutoSaveFooter(status = autoSaveStatus, missingWorkerOrGarden = missingWorkerOrGarden, t = t)
}

@Composable
fun TodayKgGridSection(
    columns: List<List<Double>>,
    colCellBags: List<List<Double>>,
    pendingBagWeight: Double?,
    pendingTarget: Pair<Int, Int>?,
    colToDelete: Int?,
    readingScope: Any?, // null | "all" | Int | "swipe"
    speakingCellKey: String?,
    swipeHighlightKeys: Set<String>,
    readNumbersMode: Boolean,
    dailyTotal: Double,
    dailyTotalBags: Double,
    secondaryJobData: SecondaryJobData?,
    secTotalKg: Double,
    secIncome: Double,
    coopCount: Int,
    coopPartnerNames: List<String>,
    grossRawIncome: Double,
    displayIncome: Long,
    activeDayPrice: Double?,
    showIncome: Boolean,
    divideBy: Int?,
    autoSaveStatus: String,
    missingWorkerOrGarden: Boolean,
    pendingNewColFocus: Int?,
    onClearPendingNewColFocus: () -> Unit,
    onUpdateCell: (Int, Int, Double) -> Unit,
    onAddColumn: () -> Unit,
    onRequestDeleteCol: (Int) -> Unit,
    onConfirmDeleteColDialog: () -> Unit,
    onCancelDeleteCol: () -> Unit,
    onLongPressEmptyCol: (Int) -> Unit,
    onToggleReadColumn: (Int) -> Unit,
    onScheduleSpeakOnInput: (Int, Int, Double) -> Unit,
    onFlushPendingSpeak: (String?) -> Unit,
    onFinishSwipeRead: (List<Pair<String, Double>>, Boolean) -> Unit,
    onFocusedCellChange: (Pair<Int, Int>) -> Unit,
    onToggleIncome: () -> Unit,
    onDivideByChange: (Int?) -> Unit,
    onSpeakDailyTotal: (() -> Unit)? = null,
    onLongPressCell: ((Int, Int) -> Unit)? = null,
    t: (String) -> String,
) {
    val computedColBags = remember(columns, colCellBags) { computeColBagsFromCells(columns, colCellBags) }
    val focusMap = remember { mutableMapOf<Pair<Int, Int>, FocusRequester>() }
    val cellBoundsMap = remember { mutableStateMapOf<String, Rect>() }
    var pendingFocus by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showCustomDivide by remember { mutableStateOf(false) }
    var customDivideInput by remember { mutableStateOf("") }

    LaunchedEffect(pendingNewColFocus, columns.size) {
        if (pendingNewColFocus != null) {
            delay(50)
            runCatching { focusMap[pendingNewColFocus to 0]?.requestFocus() }
            onClearPendingNewColFocus()
        }
    }

    LaunchedEffect(pendingFocus, columns.size) {
        val target = pendingFocus ?: return@LaunchedEffect
        delay(40)
        runCatching { focusMap[target]?.requestFocus() }
        pendingFocus = null
    }

    // Column delete hint bar
    AnimatedVisibility(
        visible = colToDelete != null,
        enter = expandVertically(tween(180)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(180)) + fadeOut(tween(180)),
    ) {
        val delIdx = colToDelete ?: 0
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(CN.accentSoft)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TodayLucideTrash(size = 16.dp, color = CN.accent)
            Text(
                text = "${t("delete_col")} ${delIdx + 1}?",
                color = CN.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = CN.fontRounded,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(CN.accent)
                    .clickable(onClick = onConfirmDeleteColDialog)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(t("delete_col"), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onCancelDeleteCol)
                    .padding(6.dp),
            ) {
                TodayLucideX(size = 14.dp, color = CN.accent)
            }
        }
    }

    // Horizontal cell grid with swipe-to-read support when readNumbersMode is ON
    var localSwipeKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    val effectiveSwipeKeys = if (localSwipeKeys.isNotEmpty()) localSwipeKeys else swipeHighlightKeys

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (readNumbersMode) {
                    Modifier.pointerInput(columns, readNumbersMode) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val startPos = down.position
                            val visited = LinkedHashMap<String, Double>()
                            var dragged = false

                            fun hitTest(pos: Offset) {
                                // Convert local to root offset approx via bounds stored in root coordinates
                                // Note: for reliable hit testing inside a scrollable row we match against cell bounds relative to screen
                            }

                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                if (!dragged && hypot(change.position.x - startPos.x, change.position.y - startPos.y) > 16f) {
                                    dragged = true
                                }
                                if (dragged) {
                                    cellBoundsMap.entries.firstOrNull { it.value.contains(change.position) }?.let { (key, _) ->
                                        val parts = key.split("-")
                                        val ci = parts.getOrNull(0)?.toIntOrNull()
                                        val ri = parts.getOrNull(1)?.toIntOrNull()
                                        val v = if (ci != null && ri != null) columns.getOrNull(ci)?.getOrNull(ri) ?: 0.0 else 0.0
                                        if (v > 0.0 && !visited.containsKey(key)) {
                                            visited[key] = v
                                            localSwipeKeys = visited.keys.toSet()
                                        }
                                    }
                                }
                            }
                            if (visited.isNotEmpty()) {
                                onFinishSwipeRead(visited.entries.map { it.key to it.value }, dragged)
                            }
                            localSwipeKeys = emptySet()
                        }
                    }
                } else {
                    Modifier
                },
            )
            .horizontalScroll(rememberScrollState(), enabled = !readNumbersMode)
            .padding(start = 14.dp, end = 14.dp, bottom = 16.dp)
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        columns.forEachIndexed { cIdx, col ->
            val colTotal = col.sum()
            val baseColBags = computedColBags.getOrNull(cIdx) ?: 0.0
            val hasPendingInCol = pendingTarget?.first == cIdx && pendingBagWeight != null
            val displayBagCount = if (hasPendingInCol && pendingBagWeight != null) {
                ((baseColBags + pendingBagWeight) * 100.0).roundToLong() / 100.0
            } else {
                baseColBags
            }
            val isDel = colToDelete == cIdx
            val isReadingCol = readingScope == cIdx
            val isColHeadSpeaking = speakingCellKey == "col-head-$cIdx"
            val isColSumSpeaking = speakingCellKey == "col-sum-$cIdx"

            Column(
                modifier = Modifier
                    .width(96.dp)
                    .nookElevatedSurface(
                        shape = RoundedCornerShape(18.dp),
                        backgroundColor = if (isDel) CN.accentSoft else CN.canvas,
                        elevation = 4.dp,
                        borderColor = if (isDel) CN.accent.copy(alpha = 0.35f) else null,
                    )
                    .padding(6.dp),
            ) {
                // Header pill (long-press deletes empty col)
                val headerBg = when {
                    isDel || isColHeadSpeaking -> CN.accent
                    displayBagCount > 0.0 -> CN.accentSoft
                    else -> CN.well
                }
                val headerFg = when {
                    isDel || isColHeadSpeaking -> Color.White
                    displayBagCount > 0.0 -> CN.accent
                    else -> CN.secondary
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .height(28.dp)
                        .nookElevatedSurface(
                            shape = RoundedCornerShape(10.dp),
                            backgroundColor = headerBg,
                            elevation = 2.dp,
                            borderWidth = if ((isColHeadSpeaking || hasPendingInCol) && !isDel) 1.5.dp else 1.dp,
                            borderColor = when {
                                isColHeadSpeaking && !isDel -> CN.accentSoft
                                hasPendingInCol && !isDel -> CN.accent
                                isDel -> CN.accent.copy(alpha = 0.35f)
                                else -> null
                            },
                            showTopLip = false,
                        )
                        .pointerInput(cIdx, columns) {
                            detectTapGestures(
                                onLongPress = {
                                    val isEmpty = col.all { it <= 0.0 }
                                    if (isEmpty && columns.size > 1) {
                                        onLongPressEmptyCol(cIdx)
                                    }
                                },
                            )
                        }
                        .padding(start = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${formatBagCount(displayBagCount)} ${t("bao_unit")}",
                        color = headerFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                when {
                                    isReadingCol -> Color.White
                                    isDel || isColHeadSpeaking -> Color.White.copy(alpha = 0.22f)
                                    else -> Color.Black.copy(alpha = 0.06f)
                                },
                            )
                            .clickable { onToggleReadColumn(cIdx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isReadingCol) {
                            TodayLucideSquareFill(size = 10.dp, color = CN.accent)
                        } else {
                            TodayLucideVolume2(
                                size = 12.dp,
                                color = when {
                                    isDel || isColHeadSpeaking -> Color.White
                                    displayBagCount > 0.0 -> CN.accent
                                    else -> CN.secondary
                                },
                            )
                        }
                    }
                }

                // Cells
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    col.forEachIndexed { rIdx, value ->
                        val cellKey = "$cIdx-$rIdx"
                        val cellWeight = normalizeBagValue(colCellBags.getOrNull(cIdx)?.getOrNull(rIdx)).let { if (it > 0.0) it else 1.0 }
                        val isPendingCell = hasPendingInCol && pendingTarget?.second == rIdx
                        val isSpeakingThis = speakingCellKey == cellKey
                        val isSwipeQueued = !isSpeakingThis && cellKey in effectiveSwipeKeys
                        val badgeWeight = when {
                            value > 0.0 && cellWeight != 1.0 -> cellWeight
                            isPendingCell && pendingBagWeight != null -> pendingBagWeight
                            else -> null
                        }
                        var focused by remember { mutableStateOf(false) }
                        val fr = focusMap.getOrPut(cIdx to rIdx) { FocusRequester() }
                        val display = if (value == 0.0) "" else formatTodayNum(value)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .onGloballyPositioned { cellBoundsMap[cellKey] = it.boundsInRoot() }
                                .then(
                                    if (!readNumbersMode && onLongPressCell != null) {
                                        Modifier.pointerInput(cIdx, rIdx, onLongPressCell) {
                                            val longPressMs = viewConfiguration.longPressTimeoutMillis
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                                val startPos = down.position
                                                var moved = false
                                                val releasedBeforeTimeout = withTimeoutOrNull(longPressMs) {
                                                    while (true) {
                                                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                                        val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                                                        if (!change.pressed) return@withTimeoutOrNull true
                                                        if (hypot(change.position.x - startPos.x, change.position.y - startPos.y) > viewConfiguration.touchSlop) {
                                                            moved = true
                                                            return@withTimeoutOrNull true
                                                        }
                                                    }
                                                }
                                                if (releasedBeforeTimeout == null && !moved) {
                                                    onLongPressCell(cIdx, rIdx)
                                                }
                                            }
                                        }
                                    } else {
                                        Modifier
                                    },
                                )
                                .nookElevatedSurface(
                                    shape = RoundedCornerShape(11.dp),
                                    backgroundColor = if (isSpeakingThis || isSwipeQueued) CN.accentSoft else CN.surface,
                                    elevation = 2.dp,
                                    borderWidth = when {
                                        isSpeakingThis || focused -> 2.dp
                                        isSwipeQueued || isPendingCell -> 1.5.dp
                                        else -> 1.dp
                                    },
                                    borderColor = when {
                                        isSpeakingThis -> CN.accent
                                        focused -> if (isPendingCell || isSwipeQueued) CN.accent else CN.ink
                                        isSwipeQueued || isPendingCell -> CN.accent
                                        else -> null
                                    },
                                    showTopLip = false,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (display.isEmpty() && !focused) {
                                Text("—", color = CN.tertiary, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                            }
                            BasicTextField(
                                value = display,
                                onValueChange = { raw ->
                                    val digits = stripNonDigits(raw)
                                    val nextNum = digits.toDoubleOrNull() ?: 0.0
                                    onUpdateCell(cIdx, rIdx, nextNum)
                                    if (hasCellSeparator(raw)) {
                                        onFlushPendingSpeak(cellKey)
                                        val next = nextCellCoord(cIdx, rIdx, col.size, columns.size) { onAddColumn() }
                                        if (next != null) pendingFocus = next.col to next.row
                                    } else if (readNumbersMode) {
                                        onScheduleSpeakOnInput(cIdx, rIdx, nextNum)
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = {
                                    onFlushPendingSpeak(cellKey)
                                    val next = nextCellCoord(cIdx, rIdx, col.size, columns.size) { onAddColumn() }
                                    if (next != null) pendingFocus = next.col to next.row
                                }),
                                textStyle = TextStyle(
                                    color = if (isSpeakingThis) CN.accent else CN.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CN.fontRounded,
                                    textAlign = TextAlign.Center,
                                    fontFeatureSettings = "tnum",
                                ),
                                cursorBrush = SolidColor(CN.ink),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(fr)
                                    .onFocusChanged {
                                        if (it.isFocused) {
                                            onFlushPendingSpeak(null)
                                            onFocusedCellChange(cIdx to rIdx)
                                        } else if (focused) {
                                            onFlushPendingSpeak(cellKey)
                                        }
                                        focused = it.isFocused
                                    },
                            )
                            if (badgeWeight != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 2.dp, end = 4.dp)
                                        .clip(CircleShape)
                                        .background(if (isPendingCell) CN.accent else CN.accentSoft)
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = formatBagCount(badgeWeight),
                                        color = if (isPendingCell) Color.White else CN.accent,
                                        fontSize = 8.sp,
                                        lineHeight = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = CN.fontRounded,
                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                HorizontalDivider(thickness = 1.dp, color = CN.hairline)
                Spacer(Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isColSumSpeaking) Modifier.border(1.5.dp, CN.accent, RoundedCornerShape(8.dp)) else Modifier)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isColSumSpeaking) CN.accentSoft else Color.Transparent)
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = if (isColSumSpeaking) CN.accent else CN.ink, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)) {
                                append(formatTodayNum(colTotal))
                                append(" ")
                            }
                            withStyle(SpanStyle(color = if (isColSumSpeaking) CN.accent else CN.secondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)) {
                                append("kg")
                            }
                        },
                        fontFamily = CN.fontRounded,
                    )
                }
            }
        }

        // Add column dashed card
        val hairlineColor = CN.hairline
        Column(
            modifier = Modifier
                .width(78.dp)
                .fillMaxHeight()
                .heightIn(min = 120.dp)
                .clip(RoundedCornerShape(18.dp))
                .drawBehind {
                    drawRoundRect(
                        color = hairlineColor,
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                        ),
                    )
                }
                .clickable(onClick = onAddColumn)
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .nookElevatedSurface(CircleShape, CN.well, elevation = 3.dp, showTopLip = false),
                contentAlignment = Alignment.Center,
            ) {
                TodayLucidePlus(size = 16.dp, color = CN.ink)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = t("add_col"),
                color = CN.secondary,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = CN.fontRounded,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
            )
        }
    }

    // Daily Total Ink Summary Card
    val isGrandTotalSpeaking = speakingCellKey == "grand-total"
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            .nookElevatedSurface(
                shape = RoundedCornerShape(26.dp),
                backgroundColor = CN.cardInkBg,
                elevation = 7.dp,
                borderWidth = if (isGrandTotalSpeaking) 2.5.dp else 1.dp,
                borderColor = if (isGrandTotalSpeaking) CN.accent else Color.White.copy(alpha = 0.18f),
            ),
    ) {
        if (onSpeakDailyTotal != null) {
            val canSpeakTotal = dailyTotal > 0.0
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isGrandTotalSpeaking -> CN.accent
                            canSpeakTotal -> Color.White.copy(alpha = 0.14f)
                            else -> Color.White.copy(alpha = 0.06f)
                        },
                    )
                    .then(
                        if (canSpeakTotal) Modifier.clickable { onSpeakDailyTotal() } else Modifier,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                IcoVolumeOn(
                    size = 18.dp,
                    tint = when {
                        isGrandTotalSpeaking -> Color.White
                        canSpeakTotal -> CN.cardInkFg
                        else -> CN.cardInkMuted.copy(alpha = 0.45f)
                    },
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(t("daily_total"), color = CN.cardInkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontBody)
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = CN.cardInkFg, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.32).sp)) {
                            append(formatTodayNum(dailyTotal))
                        }
                        withStyle(SpanStyle(color = CN.cardInkMuted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)) {
                            append(" kg")
                        }
                    },
                    fontFamily = CN.fontRounded,
                    modifier = Modifier.padding(top = 4.dp),
                )
                if (SHOW_TODAY_BAG_BADGE && dailyTotalBags > 0.0) {
                    Row(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(CN.accent))
                        Text("${formatBagCount(dailyTotalBags)} ${t("bao_unit")}", color = CN.cardInkFg, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, fontFamily = CN.fontRounded)
                    }
                }
            }
            if (secondaryJobData != null && secTotalKg > 0.0) {
                Column(
                    modifier = Modifier
                        .nookElevatedSurface(
                            shape = RoundedCornerShape(20.dp),
                            backgroundColor = Color.White.copy(alpha = 0.10f),
                            elevation = 0.dp,
                            borderColor = Color.White.copy(alpha = 0.18f),
                            showTopLip = false,
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IcoKetHop(size = 12.dp, tint = CN.cardInkMuted)
                        Text(
                            text = secondaryJobData.name?.takeIf { it.isNotEmpty() } ?: t("secondary_job_label"),
                            color = CN.cardInkMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)) {
                                append(formatTodayNum(secTotalKg))
                                append(" ")
                            }
                            withStyle(SpanStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold)) {
                                append("kg")
                            }
                        },
                        color = CN.accent,
                        fontFamily = CN.fontRounded,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
        if (coopCount > 1) {
            Row(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IcoHopTac(size = 14.dp, tint = CN.accent)
                Text(
                    text = "${t("coop_with_label")} ${coopPartnerNames.joinToString(", ")} (÷$coopCount)",
                    color = CN.cardInkFg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = CN.fontRounded,
                )
            }
        }
        }
    }

    // Income Calculator
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .background(CN.accent)
                .clickable(onClick = onToggleIncome),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            IcoDollar(size = 16.dp, tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text(t("calc_income"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
        }

        AnimatedVisibility(
            visible = showIncome && activeDayPrice != null,
            enter = expandVertically(tween(200)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(200)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(CN.canvas)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${formatTodayNum(dailyTotal)} kg × ${formatTodayNum(activeDayPrice ?: 0.0)} ${t("price_unit")}",
                        color = CN.secondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    if (coopCount > 1) {
                        Row(
                            modifier = Modifier
                                .padding(bottom = 4.dp)
                                .clip(CircleShape)
                                .background(CN.accentSoft)
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IcoHopTac(size = 12.dp, tint = CN.accent)
                            Text(
                                text = "${t("coop_gross_label")}: ${formatTodayVnd(grossRawIncome.roundToLong())} đ ÷ $coopCount",
                                color = CN.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = CN.fontRounded,
                            )
                        }
                    }
                    if (secondaryJobData != null && secTotalKg > 0.0 && secIncome > 0.0) {
                        Text(
                            text = "+ ${formatTodayNum(secTotalKg)} kg × ${formatTodayNum(secondaryJobData.price ?: 0.0)} ${t("price_unit")} (${secondaryJobData.name?.takeIf { it.isNotEmpty() } ?: t("secondary_job_label")})",
                            color = CN.secondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Text(
                        text = if (coopCount > 1) t("per_person_label") else t("today_income"),
                        color = CN.secondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = CN.fontBody,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    Text(
                        text = "${formatTodayVnd(displayIncome)} đ",
                        color = CN.ink,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
                        fontFamily = CN.fontRounded,
                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                    if (divideBy != null) {
                        Text(
                            text = "÷ $divideBy = ${formatTodayVnd(displayIncome)} đ",
                            color = CN.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = CN.hairline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TodayLucideDivide(size = 16.dp, color = CN.secondary)
                    Text(t("divide_label"), color = CN.secondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontBody)
                    listOf(2, 3, 4).forEach { n ->
                        val active = divideBy == n
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) CN.ink else CN.surface)
                                .clickable {
                                    onDivideByChange(if (active) null else n)
                                    showCustomDivide = false
                                    customDivideInput = ""
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text("$n", color = if (active) CN.surface else CN.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                        }
                    }
                    if (showCustomDivide) {
                        val divFocus = remember { FocusRequester() }
                        LaunchedEffect(Unit) { runCatching { divFocus.requestFocus() } }
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .clip(CircleShape)
                                .background(CN.surface)
                                .border(2.dp, CN.ink, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (customDivideInput.isEmpty()) {
                                Text("?", color = CN.tertiary, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded)
                            }
                            BasicTextField(
                                value = customDivideInput,
                                onValueChange = { customDivideInput = it },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    val v = customDivideInput.toIntOrNull() ?: 0
                                    if (v >= 2) onDivideByChange(v)
                                    showCustomDivide = false
                                    customDivideInput = ""
                                }),
                                textStyle = TextStyle(color = CN.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = CN.fontRounded, textAlign = TextAlign.Center),
                                cursorBrush = SolidColor(CN.ink),
                                modifier = Modifier.fillMaxWidth().focusRequester(divFocus),
                            )
                        }
                    } else {
                        val isCustomActive = divideBy != null && divideBy !in listOf(2, 3, 4)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isCustomActive) CN.ink else CN.surface)
                                .clickable {
                                    showCustomDivide = true
                                    customDivideInput = ""
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = if (isCustomActive) "$divideBy" else "+",
                                color = if (isCustomActive) CN.surface else CN.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                            )
                        }
                    }
                    if (divideBy != null) {
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    onDivideByChange(null)
                                    showCustomDivide = false
                                    customDivideInput = ""
                                }
                                .padding(4.dp),
                        ) {
                            TodayLucideX(size = 16.dp, color = CN.tertiary)
                        }
                    }
                }
            }
        }
    }

    TodayAutoSaveFooter(status = autoSaveStatus, missingWorkerOrGarden = missingWorkerOrGarden, t = t)
}
