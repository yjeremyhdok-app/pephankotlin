package com.yjorimhdok.pephan.components.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import java.util.Locale

/**
 * Port 1:1 từ: artifacts/pephan/src/components/ui/AnimatedCounter.tsx
 */
@Composable
fun AnimatedCounter(
    value: Double,
    prefix: String = "",
    suffix: String = "",
    decimals: Int = 0,
    style: TextStyle = LocalTextStyle.current,
    modifier: Modifier = Modifier,
) {
    val animated by animateFloatAsState(
        targetValue = value.toFloat(),
        animationSpec = spring(
            dampingRatio = 15f / (2f * kotlin.math.sqrt(75f * 0.8f)),
            stiffness = 75f,
        ),
        label = "AnimatedCounter",
    )
    val raw = String.format(Locale.US, "%.${decimals}f", animated)
    val formatted = raw.replace(Regex("""\B(?=(\d{3})+(?!\d))"""), ",")
    Text(
        text = "$prefix$formatted$suffix",
        style = style,
        modifier = modifier,
    )
}
