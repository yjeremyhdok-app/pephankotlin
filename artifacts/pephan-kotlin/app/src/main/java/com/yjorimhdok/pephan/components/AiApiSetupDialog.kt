package com.yjorimhdok.pephan.components

import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yjorimhdok.pephan.components.icons.IcoCaiDat
import com.yjorimhdok.pephan.components.ui.consumeAndDismissKeyboard
import com.yjorimhdok.pephan.components.icons.IcoClose
import com.yjorimhdok.pephan.hooks.AppThemeMode
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.hooks.useTheme
import com.yjorimhdok.pephan.lib.getSavedGeminiApiKey
import com.yjorimhdok.pephan.lib.saveGeminiApiKey
import com.yjorimhdok.pephan.theme.CN
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.components.ui.ReportModalOpen

@Composable
private fun ApiEyeIcon(size: Dp, color: Color, visible: Boolean) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            val stroke = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val eye = Path().apply {
                moveTo(2.5f, 12f)
                cubicTo(5.5f, 6.5f, 8.8f, 4.5f, 12f, 4.5f)
                cubicTo(15.2f, 4.5f, 18.5f, 6.5f, 21.5f, 12f)
                cubicTo(18.5f, 17.5f, 15.2f, 19.5f, 12f, 19.5f)
                cubicTo(8.8f, 19.5f, 5.5f, 17.5f, 2.5f, 12f)
                close()
            }
            drawPath(eye, color, style = stroke)
            drawCircle(color, radius = 2.8f, center = Offset(12f, 12f), style = stroke)
            if (!visible) {
                drawLine(
                    color = color,
                    start = Offset(4f, 4f),
                    end = Offset(20f, 20f),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
fun ApiSetupGearButton(
    hasApiKey: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = useT()
    val isDark = useTheme().theme == AppThemeMode.Dark
    val dotColor = if (hasApiKey) {
        if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
    } else {
        CN.accent
    }

    Row(
        modifier = modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(CN.well)
            .border(1.dp, CN.hairline, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box {
            IcoCaiDat(size = 16.dp, tint = CN.ink)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.dp, CN.well, CircleShape),
            )
        }
        Text(
            text = t("api_setup_btn"),
            color = CN.ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = CN.fontRounded,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AiApiSetupDialog(
    open: Boolean,
    prefs: SharedPreferences,
    onClose: () -> Unit,
    onSaved: () -> Unit,
    onToast: (message: String, isError: Boolean) -> Unit,
) {
    if (!open) return

    val context = LocalContext.current
    val t = useT()
    val isDark = useTheme().theme == AppThemeMode.Dark

    var keyDraft by remember(open) { mutableStateOf(getSavedGeminiApiKey(prefs)) }
    var showKey by remember(open) { mutableStateOf(false) }
    var errorText by remember(open) { mutableStateOf<String?>(null) }

    val savedKey = remember(open) { getSavedGeminiApiKey(prefs) }
    val isConfigured = savedKey.isNotEmpty()

    LaunchedEffect(open) {
        if (open) {
            keyDraft = getSavedGeminiApiKey(prefs)
            errorText = null
            showKey = false
        }
    }

    val okBg = if (isDark) Color(0x2922C55E) else Color(0xFFE7F7EE)
    val okFg = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val warnBg = if (isDark) Color(0x29FF6A4A) else Color(0xFFFFE2DA)
    val warnFg = if (isDark) Color(0xFFFF866B) else Color(0xFFD94A2B)

    ReportModalOpen(true)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x7015171C))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .themeSurface(RoundedCornerShape(28.dp), elevation = 6.dp)
                    .consumeAndDismissKeyboard()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(CN.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoCaiDat(size = 20.dp, tint = CN.accent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("api_setup_title"),
                                color = CN.ink,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = t("api_setup_subtitle"),
                                color = CN.secondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = CN.fontBody,
                                maxLines = 2,
                                lineHeight = 15.sp,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CN.well)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoClose(size = 16.dp, tint = CN.ink)
                    }
                }

                // Status badge
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isConfigured) okBg else warnBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isConfigured) okFg else warnFg),
                    )
                    Text(
                        text = if (isConfigured) t("api_setup_configured") else t("api_setup_missing"),
                        color = if (isConfigured) okFg else warnFg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                    )
                }

                // Key input
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = t("api_setup_key_label"),
                            color = CN.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                        Text(
                            text = t("api_setup_paste"),
                            color = CN.accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(CN.accentSoft)
                                .clickable {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val pasted = cm?.primaryClip
                                        ?.takeIf { it.itemCount > 0 }
                                        ?.getItemAt(0)
                                        ?.coerceToText(context)
                                        ?.toString()
                                        .orEmpty()
                                        .trim()
                                    if (pasted.isNotEmpty()) {
                                        keyDraft = pasted
                                        errorText = null
                                        onToast(t("api_setup_pasted"), false)
                                    } else {
                                        onToast(t("api_setup_clipboard_empty"), true)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(CN.canvas)
                            .border(
                                width = 1.dp,
                                color = if (errorText != null) warnFg else CN.hairline,
                                shape = RoundedCornerShape(18.dp),
                            )
                            .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BasicTextField(
                            value = keyDraft,
                            onValueChange = {
                                keyDraft = it
                                if (errorText != null) errorText = null
                            },
                            singleLine = true,
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            textStyle = TextStyle(
                                color = CN.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = CN.fontBody,
                            ),
                            cursorBrush = SolidColor(CN.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (keyDraft.isEmpty()) {
                                    Text(
                                        text = t("api_setup_key_ph"),
                                        color = CN.tertiary,
                                        fontSize = 13.5.sp,
                                        fontFamily = CN.fontBody,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                inner()
                            },
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable { showKey = !showKey },
                            contentAlignment = Alignment.Center,
                        ) {
                            ApiEyeIcon(size = 16.dp, color = CN.ink, visible = showKey)
                        }
                    }

                    errorText?.let { err ->
                        Text(
                            text = err,
                            color = warnFg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CN.fontBody,
                        )
                    }

                    Text(
                        text = t("api_setup_hint"),
                        color = CN.secondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        fontFamily = CN.fontBody,
                    )
                }

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isConfigured) {
                        Box(
                            modifier = Modifier
                                .height(46.dp)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable {
                                    saveGeminiApiKey(prefs, "")
                                    keyDraft = ""
                                    onSaved()
                                    onToast(t("api_setup_deleted"), false)
                                    onClose()
                                }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = t("api_setup_delete"),
                                color = warnFg,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(CN.ink)
                            .clickable {
                                val cleaned = keyDraft.trim()
                                if (cleaned.isEmpty()) {
                                    errorText = t("api_setup_empty_err")
                                    return@clickable
                                }
                                saveGeminiApiKey(prefs, cleaned)
                                onSaved()
                                onToast(t("api_setup_saved"), false)
                                onClose()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = t("api_setup_save"),
                            color = CN.inkInverse,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                    }
                }
            }
        }
    }
}
