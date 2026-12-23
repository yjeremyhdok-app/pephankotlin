package com.yjorimhdok.pephan.components.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.theme.CN

/**
 * Text label that automatically shrinks font size step-by-step when content would overflow
 * its tight pill/button container, showing full text cleanly without "..." ellipsis.
 */
@Composable
fun AutoFitText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = CN.fontRounded,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    maxFontSize: TextUnit = 11.5.sp,
    minFontSize: TextUnit = 7.sp,
    stepSp: Float = 0.5f,
    maxLines: Int = 2,
    textAlign: TextAlign = TextAlign.Center,
) {
    var fontSize by remember(text, maxFontSize, maxLines) { mutableStateOf(maxFontSize) }

    Text(
        text = text,
        color = color,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontSize = fontSize,
        lineHeight = (fontSize.value * 1.16f).sp,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Clip,
        modifier = modifier,
        onTextLayout = { result ->
            if ((result.didOverflowWidth || result.didOverflowHeight) && fontSize.value > minFontSize.value) {
                fontSize = (fontSize.value - stepSp).coerceAtLeast(minFontSize.value).sp
            }
        },
    )
}
