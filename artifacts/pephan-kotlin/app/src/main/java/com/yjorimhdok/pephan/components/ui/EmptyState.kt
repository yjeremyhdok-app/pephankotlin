package com.yjorimhdok.pephan.components.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.icons.IcoPlus
import com.yjorimhdok.pephan.components.icons.IcoSearch
import com.yjorimhdok.pephan.theme.CN

/**
 * Port 1:1 từ: artifacts/pephan/src/components/ui/EmptyState.tsx
 */
data class EmptyStateAction(
    val label: String,
    val onClick: () -> Unit,
)

@Composable
fun EmptyState(
    variant: String, // "records" | "search" | "advances" | "workers" | "generic"
    title: String,
    description: String,
    action: EmptyStateAction? = null,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { 16 },
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .themeSurface(RoundedCornerShape(30.dp), elevation = 6.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val dashedColor = CN.tertiary
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(CN.canvas),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(64.dp)) {
                    drawRoundRect(
                        color = dashedColor,
                        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                        ),
                    )
                }
                if (variant == "search") {
                    IcoSearch(size = 24.dp, tint = CN.secondary)
                } else {
                    IcoPlus(size = 24.dp, tint = CN.secondary)
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = title,
                color = CN.ink,
                fontFamily = CN.fontRounded,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
            )

            if (description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))

                Text(
                    text = description,
                    color = CN.secondary,
                    fontFamily = CN.fontBody,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 260.dp),
                )
            }

            if (action != null) {
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .height(42.dp)
                        .nookElevatedSurface(
                            shape = RoundedCornerShape(999.dp),
                            backgroundColor = CN.accent,
                            elevation = 5.dp,
                            borderColor = Color.White.copy(alpha = 0.28f),
                        )
                        .clickable(onClick = action.onClick)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = action.label,
                        color = Color.White,
                        fontFamily = CN.fontRounded,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }
}
