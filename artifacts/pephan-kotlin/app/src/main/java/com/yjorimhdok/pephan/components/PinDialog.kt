package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.components.ui.ReportModalOpen
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.savePin
import com.yjorimhdok.pephan.lib.verifyPin
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Port 1:1 từ: artifacts/pephan/src/components/PinDialog.tsx
 */
enum class PinDialogFlow(val raw: String) {
    Verify("verify"),
    Create("create"),
    Change("change"),
}

private const val DOT_COUNT = 4

@Composable
private fun LucideLockIcon(
    size: Dp,
    color: Color,
    strokeWidth: Float = 2.2f,
) {
    Canvas(modifier = Modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        scale(sx, sy, Offset.Zero) {
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(
                color = color,
                topLeft = Offset(3f, 11f),
                size = Size(18f, 11f),
                cornerRadius = CornerRadius(2f, 2f),
                style = stroke,
            )
            val shackle = Path().apply {
                moveTo(7f, 11f)
                lineTo(7f, 7f)
                cubicTo(7f, 4.24f, 9.24f, 2f, 12f, 2f)
                cubicTo(14.76f, 2f, 17f, 4.24f, 17f, 7f)
                lineTo(17f, 11f)
            }
            drawPath(path = shackle, color = color, style = stroke)
        }
    }
}

@Composable
private fun LucideDeleteIcon(
    size: Dp,
    color: Color,
    strokeWidth: Float = 2.2f,
) {
    Canvas(modifier = Modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        scale(sx, sy, Offset.Zero) {
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val outline = Path().apply {
                moveTo(10f, 5f)
                lineTo(20f, 5f)
                cubicTo(21.1f, 5f, 22f, 5.9f, 22f, 7f)
                lineTo(22f, 17f)
                cubicTo(22f, 18.1f, 21.1f, 19f, 20f, 19f)
                lineTo(10f, 19f)
                cubicTo(9.35f, 19f, 8.74f, 18.68f, 8.37f, 18.16f)
                lineTo(2.7f, 12.6f)
                cubicTo(2.3f, 12.22f, 2.3f, 11.78f, 2.7f, 11.4f)
                lineTo(8.37f, 5.84f)
                cubicTo(8.74f, 5.32f, 9.35f, 5f, 10f, 5f)
                close()
            }
            drawPath(path = outline, color = color, style = stroke)
            drawLine(color, Offset(12f, 9f), Offset(18f, 15f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(18f, 9f), Offset(12f, 15f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun PinPad(
    title: String,
    subtitle: String?,
    digits: String,
    onKey: (String) -> Unit,
    error: String?,
    shake: Boolean,
) {
    val keys = remember { listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "⌫") }
    val shakeX = remember { Animatable(0f) }

    LaunchedEffect(shake) {
        if (shake) {
            shakeX.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 350
                    0f at 0
                    -8f at 58
                    8f at 117
                    -8f at 175
                    8f at 233
                    0f at 350
                },
            )
        } else {
            shakeX.snapTo(0f)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp), // gap-5
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp), // gap-1
        ) {
            Text(
                text = title,
                color = CN.ink,
                fontSize = 20.sp, // text-xl
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.5).sp, // tracking-tight
                fontFamily = CN.fontRounded,
                textAlign = TextAlign.Center,
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    color = CN.secondary,
                    fontSize = 12.sp, // text-xs
                    fontWeight = FontWeight.Medium,
                    fontFamily = CN.fontBody,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Dots
        Row(
            modifier = Modifier
                .padding(vertical = 4.dp) // my-1
                .offset(x = shakeX.value.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), // gap-3.5
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(DOT_COUNT) { i ->
                val filled = i < digits.length
                val scale by animateFloatAsState(
                    targetValue = if (filled) 1.15f else 1f,
                    animationSpec = tween(150),
                    label = "pin_dot_$i",
                )
                Box(
                    modifier = Modifier
                        .size(16.dp) // w-4 h-4
                        .scale(scale)
                        .clip(CircleShape)
                        .background(
                            when {
                                error != null -> CN.accent
                                filled -> CN.ink
                                else -> CN.well
                            },
                        ),
                )
            }
        }

        // Error
        AnimatedVisibility(
            visible = error != null,
            enter = fadeIn(tween(150)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(120)),
        ) {
            Text(
                text = error.orEmpty(),
                color = CN.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = CN.fontRounded,
                modifier = Modifier.offset(y = (-8).dp), // -mt-2
            )
        }

        // Numpad
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp), // gap-2.5
        ) {
            for (row in 0 until 4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for (col in 0 until 3) {
                        val k = keys[row * 3 + col]
                        if (k.isEmpty()) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val interaction = remember { MutableInteractionSource() }
                            val pressed by interaction.collectIsPressedAsState()
                            val btnScale by animateFloatAsState(
                                targetValue = if (pressed) 0.95f else 1f,
                                animationSpec = tween(80),
                                label = "pin_key_$k",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp) // h-14
                                    .scale(btnScale)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(CN.well)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        onClick = { onKey(k) },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (k == "⌫") {
                                    LucideDeleteIcon(size = 20.dp, color = CN.ink, strokeWidth = 2.2f)
                                } else {
                                    Text(
                                        text = k,
                                        color = CN.ink,
                                        fontSize = 24.sp, // text-2xl
                                        fontWeight = FontWeight.Black,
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

@Composable
fun PinDialog(
    prefs: SharedPreferences,
    flow: PinDialogFlow,
    onSuccess: () -> Unit,
    onCancel: () -> Unit,
    onPinSaved: (() -> Unit)? = null,
) {
    val t = useT()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var step by remember(flow) { mutableIntStateOf(1) }
    var digits by remember(flow) { mutableStateOf("") }
    var newPinBuffer by remember(flow) { mutableStateOf("") }
    var error by remember(flow) { mutableStateOf<String?>(null) }
    var shake by remember(flow) { mutableStateOf(false) }

    val cardScale = remember { Animatable(0.94f) }
    val cardAlpha = remember { Animatable(0f) }
    val cardOffsetY = remember { Animatable(12f) }

    LaunchedEffect(Unit) {
        launch { cardAlpha.animateTo(1f, tween(180)) }
        launch { cardScale.animateTo(1f, spring(dampingRatio = 28f / (2f * kotlin.math.sqrt(300f)), stiffness = 300f)) }
        launch { cardOffsetY.animateTo(0f, spring(dampingRatio = 28f / (2f * kotlin.math.sqrt(300f)), stiffness = 300f)) }
    }

    fun triggerShake(msg: String) {
        error = msg
        shake = true
        scope.launch {
            delay(350)
            digits = ""
        }
        scope.launch {
            delay(400)
            shake = false
        }
    }

    fun evaluate(pin: String) {
        when (flow) {
            PinDialogFlow.Verify -> {
                if (verifyPin(prefs, pin)) {
                    onSuccess()
                } else {
                    triggerShake(t("pin_wrong"))
                }
            }

            PinDialogFlow.Create -> {
                if (step == 1) {
                    newPinBuffer = pin
                    digits = ""
                    error = null
                    step = 2
                } else {
                    if (pin == newPinBuffer) {
                        savePin(prefs, pin)
                        onPinSaved?.invoke()
                        onSuccess()
                    } else {
                        newPinBuffer = ""
                        step = 1
                        triggerShake(t("pin_mismatch"))
                    }
                }
            }

            PinDialogFlow.Change -> {
                when (step) {
                    1 -> {
                        if (verifyPin(prefs, pin)) {
                            digits = ""
                            error = null
                            step = 2
                        } else {
                            triggerShake(t("pin_wrong"))
                        }
                    }

                    2 -> {
                        newPinBuffer = pin
                        digits = ""
                        error = null
                        step = 3
                    }

                    else -> {
                        if (pin == newPinBuffer) {
                            savePin(prefs, pin)
                            onPinSaved?.invoke()
                            onSuccess()
                        } else {
                            newPinBuffer = ""
                            step = 2
                            triggerShake(t("pin_mismatch"))
                        }
                    }
                }
            }
        }
    }

    fun handleKey(k: String) {
        if (k == "⌫") {
            if (digits.isNotEmpty()) digits = digits.dropLast(1)
            error = null
            return
        }
        if (digits.length >= DOT_COUNT) return
        val next = digits + k
        digits = next
        error = null

        if (next.length < DOT_COUNT) return

        scope.launch {
            delay(80)
            evaluate(next)
        }
    }

    val key = "${flow.raw}-$step"
    val title = when (key) {
        "verify-1" -> t("pin_verify_title")
        "create-1", "create-2", "change-1", "change-2", "change-3" -> t("pin_create_title")
        else -> ""
    }
    val sub = when (key) {
        "verify-1" -> t("pin_verify_sub")
        "create-1" -> t("pin_create_step1")
        "create-2" -> t("pin_create_step2")
        "change-1" -> t("pin_change_step1")
        "change-2" -> t("pin_create_step1")
        "change-3" -> t("pin_create_step2")
        else -> null
    }

    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(60f)
            .background(Color(0x7A15171C)) // rgba(21,23,28,0.48)
            .padding(16.dp), // p-4
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 384.dp) // max-w-sm
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = cardAlpha.value
                    scaleX = cardScale.value
                    scaleY = cardScale.value
                    translationY = cardOffsetY.value.dp.toPx()
                }
                .shadow(elevation = CN.dockShadowElevation, shape = RoundedCornerShape(30.dp))
                .clip(RoundedCornerShape(30.dp))
                .background(CN.surface)
                .padding(24.dp), // p-6
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp), // mb-5
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(999.dp))
                        .background(CN.well)
                        .clickable { onCancel() }
                        .padding(horizontal = 12.dp, vertical = 6.dp), // px-3 py-1.5
                ) {
                    Text(
                        text = t("cancel_btn"),
                        color = CN.secondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(56.dp) // w-14 h-14
                        .clip(CircleShape)
                        .background(CN.ink),
                    contentAlignment = Alignment.Center,
                ) {
                    LucideLockIcon(size = 24.dp, color = CN.inkInverse, strokeWidth = 2.2f)
                }
            }

            AnimatedContent(
                targetState = key,
                transitionSpec = {
                    (fadeIn(tween(160)) + slideInHorizontally { with(density) { 16.dp.roundToPx() } })
                        .togetherWith(fadeOut(tween(160)) + slideOutHorizontally { with(density) { -16.dp.roundToPx() } })
                },
                label = "pin_step",
            ) {
                PinPad(
                    title = title,
                    subtitle = sub,
                    digits = digits,
                    onKey = ::handleKey,
                    error = error,
                    shake = shake,
                )
            }
        }
    }
    }
}
