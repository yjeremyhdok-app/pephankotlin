package com.yjorimhdok.pephan.pages

import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.components.icons.IcoGlobe
import com.yjorimhdok.pephan.hooks.Language
import com.yjorimhdok.pephan.hooks.useLanguage
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.theme.CN
import com.yjorimhdok.pephan.components.ui.themeSurface

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/LanguageSelection.tsx
 */
private data class LangChoice(
    val code: Language,
    val logo: String,
    val ready: Boolean,
)

private val LANGS = listOf(
    LangChoice(Language.Vi, "VI", true),
    LangChoice(Language.Ede, "RAD", true),
)

@Composable
private fun LangCheckIcon(color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawPath(
                Path().apply {
                    moveTo(20f, 6f)
                    lineTo(9f, 17f)
                    lineTo(4f, 12f)
                },
                color = color,
                style = Stroke(2.75f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
fun LanguageSelection(
    prefs: SharedPreferences,
    onSelect: () -> Unit,
) {
    val t = useT()
    val langState = useLanguage()

    fun handlePick(code: Language) {
        langState.setLanguage(code)
        try {
            prefs.edit().putString("pephan_language", code.code).apply()
        } catch (_: Throwable) {}
        onSelect()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(9999f)
            .background(CN.canvas)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 384.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header icon + dot badge
            Box(
                modifier = Modifier
                    .padding(bottom = 20.dp)
                    .size(80.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(CN.ink),
                    contentAlignment = Alignment.Center,
                ) {
                    IcoGlobe(size = 40.dp, tint = CN.inkInverse)
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(CN.accent)
                        .border(3.dp, CN.canvas, CircleShape),
                )
            }

            Text(
                text = t("lang_sel_title"),
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.7).sp,
                lineHeight = 34.sp,
                fontFamily = CN.fontRounded,
                color = CN.ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = t("lang_sel_sub"),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = CN.fontBody,
                color = CN.secondary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(32.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LANGS.forEach { lang ->
                    val label = if (lang.code == Language.Vi) t("vi_label") else t("ede_label")
                    val sub = if (lang.code == Language.Vi) t("vi_sub") else t("ede_sub")
                    val isSelected = langState.language == lang.code

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .themeSurface(RoundedCornerShape(28.dp), elevation = 6.dp)
                            .clickable { handlePick(lang.code) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) CN.ink else CN.well),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = lang.logo,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp,
                                fontFamily = CN.fontRounded,
                                color = if (isSelected) CN.inkInverse else CN.ink,
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = sub,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                                color = CN.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) CN.ink else CN.canvas),
                            contentAlignment = Alignment.Center,
                        ) {
                            LangCheckIcon(color = if (isSelected) CN.inkInverse else CN.secondary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = t("lang_can_change"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = CN.fontBody,
                color = CN.tertiary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
