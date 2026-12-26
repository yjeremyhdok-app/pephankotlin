package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.theme.CN
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Corner Nook settings card controlling seasonal decorations:
 * - Master ON/OFF switch (default OFF)
 * - Mode switch: By month group (T1–T3, T7–T9, T10–T11, T12) OR Custom effects
 * - Custom effect toggles: Snow, Christmas lights, Dry leaves, Spring flowers
 */
@Composable
fun SeasonalSettingsCard(prefs: SharedPreferences) {
    val t = useT()
    var config by remember(prefs) { mutableStateOf(SeasonalPrefs.load(prefs)) }

    fun update(transform: (SeasonalConfig) -> SeasonalConfig) {
        val next = transform(config)
        config = next
        SeasonalPrefs.save(prefs, next)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .themeSurface(RoundedCornerShape(28.dp), elevation = 6.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Card header
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = t("seasonal_settings_title"),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CN.fontRounded,
                color = CN.ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = t("seasonal_settings_sub"),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = CN.fontBody,
                color = CN.secondary,
            )
        }

        // Master ON/OFF switch (default OFF)
        SeasonalToggleRow(
            title = t("seasonal_master_title"),
            subtitle = t("seasonal_master_sub"),
            checked = config.enabled,
            onCheckedChange = { enabled -> update { it.copy(enabled = enabled) } },
            icon = {
                SeasonalSparkleIcon(
                    size = 20.dp,
                    color = if (config.enabled) CN.accent else CN.secondary,
                )
            },
        )

        // Sub-options visible when master toggle is ON
        AnimatedVisibility(
            visible = config.enabled,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Mode segmented selector: By Month vs Custom
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(CN.canvas)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        SeasonalMode.BY_MONTH to t("seasonal_mode_month"),
                        SeasonalMode.CUSTOM to t("seasonal_mode_custom"),
                    ).forEach { (mode, label) ->
                        val active = config.mode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) CN.ink else Color.Transparent)
                                .clickable { update { it.copy(mode = mode) } }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = if (active) CN.inkInverse else CN.secondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (config.mode == SeasonalMode.BY_MONTH) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = t("seasonal_months_hint"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = CN.fontBody,
                            color = CN.secondary,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SeasonalMonthChip(
                                modifier = Modifier.weight(1f),
                                label = t("seasonal_m_spring"),
                                sub = t("seasonal_m_spring_sub"),
                                selected = config.enableSpring,
                                onClick = { update { it.copy(enableSpring = !it.enableSpring) } },
                                icon = { selected ->
                                    SeasonalFlowerIcon(
                                        size = 18.dp,
                                        color = if (selected) Color(0xFFFFB7C5) else CN.secondary,
                                        centerColor = if (selected) Color(0xFFF5B727) else CN.tertiary,
                                    )
                                },
                            )
                            SeasonalMonthChip(
                                modifier = Modifier.weight(1f),
                                label = t("seasonal_m_autumn"),
                                sub = t("seasonal_m_autumn_sub"),
                                selected = config.enableAutumn,
                                onClick = { update { it.copy(enableAutumn = !it.enableAutumn) } },
                                icon = { selected ->
                                    SeasonalLeafIcon(
                                        size = 18.dp,
                                        color = if (selected) Color(0xFFE07A38) else CN.secondary,
                                    )
                                },
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SeasonalMonthChip(
                                modifier = Modifier.weight(1f),
                                label = t("seasonal_m_snow"),
                                sub = t("seasonal_m_snow_sub"),
                                selected = config.enableSnowMonths,
                                onClick = { update { it.copy(enableSnowMonths = !it.enableSnowMonths) } },
                                icon = { selected ->
                                    SeasonalSnowIcon(
                                        size = 18.dp,
                                        color = if (selected) Color(0xFF9AD0FF) else CN.secondary,
                                    )
                                },
                            )
                            SeasonalMonthChip(
                                modifier = Modifier.weight(1f),
                                label = t("seasonal_m_christmas"),
                                sub = t("seasonal_m_christmas_sub"),
                                selected = config.enableChristmas,
                                onClick = { update { it.copy(enableChristmas = !it.enableChristmas) } },
                                icon = { selected ->
                                    SeasonalBulbIcon(
                                        size = 18.dp,
                                        color = if (selected) Color(0xFFFFC53D) else CN.secondary,
                                        dotColor = if (selected) Color(0xFFFF4D4F) else CN.tertiary,
                                    )
                                },
                            )
                        }

                        Text(
                            text = t("seasonal_clean_months_note"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            color = CN.tertiary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = t("seasonal_custom_hint"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = CN.fontBody,
                            color = CN.secondary,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )

                        SeasonalToggleRow(
                            title = t("seasonal_fx_snow"),
                            subtitle = t("seasonal_fx_snow_sub"),
                            checked = config.customSnow,
                            onCheckedChange = { checked -> update { it.copy(customSnow = checked) } },
                            icon = {
                                SeasonalSnowIcon(
                                    size = 20.dp,
                                    color = if (config.customSnow) Color(0xFF66B2FF) else CN.secondary,
                                )
                            },
                        )

                        SeasonalToggleRow(
                            title = t("seasonal_fx_lights"),
                            subtitle = t("seasonal_fx_lights_sub"),
                            checked = config.customLights,
                            onCheckedChange = { checked -> update { it.copy(customLights = checked) } },
                            icon = {
                                SeasonalBulbIcon(
                                    size = 20.dp,
                                    color = if (config.customLights) Color(0xFFF5B727) else CN.secondary,
                                    dotColor = if (config.customLights) Color(0xFFE03E36) else CN.tertiary,
                                )
                            },
                        )

                        SeasonalToggleRow(
                            title = t("seasonal_fx_leaves"),
                            subtitle = t("seasonal_fx_leaves_sub"),
                            checked = config.customLeaves,
                            onCheckedChange = { checked -> update { it.copy(customLeaves = checked) } },
                            icon = {
                                SeasonalLeafIcon(
                                    size = 20.dp,
                                    color = if (config.customLeaves) Color(0xFFD96B27) else CN.secondary,
                                )
                            },
                        )

                        SeasonalToggleRow(
                            title = t("seasonal_fx_flowers"),
                            subtitle = t("seasonal_fx_flowers_sub"),
                            checked = config.customFlowers,
                            onCheckedChange = { checked -> update { it.copy(customFlowers = checked) } },
                            icon = {
                                SeasonalFlowerIcon(
                                    size = 20.dp,
                                    color = if (config.customFlowers) Color(0xFFF497AA) else CN.secondary,
                                    centerColor = if (config.customFlowers) Color(0xFFF5B727) else CN.tertiary,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonalToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(CN.canvas)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .themeSurface(CircleShape, elevation = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CN.fontRounded,
                color = CN.ink,
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = CN.fontBody,
                color = CN.secondary,
                lineHeight = 15.sp,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CN.surface,
                checkedTrackColor = CN.ink,
                uncheckedThumbColor = CN.surface,
                uncheckedTrackColor = CN.well,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun SeasonalMonthChip(
    modifier: Modifier = Modifier,
    label: String,
    sub: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Boolean) -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) CN.ink else CN.canvas)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon(selected)
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = CN.fontRounded,
            color = if (selected) CN.inkInverse else CN.ink,
        )
        Text(
            text = sub,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = CN.fontBody,
            color = if (selected) CN.cardInkMuted else CN.secondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SeasonalSparkleIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.42f
        val inner = r * 0.28f
        val p = Path().apply {
            moveTo(cx, cy - r)
            quadraticTo(cx + inner * 0.4f, cy - inner * 0.4f, cx + r, cy)
            quadraticTo(cx + inner * 0.4f, cy + inner * 0.4f, cx, cy + r)
            quadraticTo(cx - inner * 0.4f, cy + inner * 0.4f, cx - r, cy)
            quadraticTo(cx - inner * 0.4f, cy - inner * 0.4f, cx, cy - r)
            close()
        }
        drawPath(p, color)
    }
}

@Composable
private fun SeasonalSnowIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.40f
        val sw = (r * 0.22f).coerceAtLeast(1.8f)
        for (i in 0 until 3) {
            val a = i * (PI / 3.0)
            val dx = (cos(a) * r).toFloat()
            val dy = (sin(a) * r).toFloat()
            drawLine(color, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), sw, StrokeCap.Round)
        }
        drawCircle(color, r * 0.24f, Offset(cx, cy))
    }
}

@Composable
private fun SeasonalBulbIcon(size: Dp, color: Color, dotColor: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (w * 0.08f).coerceAtLeast(1.5f)
        val wire = Path().apply {
            moveTo(w * 0.08f, h * 0.30f)
            quadraticTo(w * 0.50f, h * 0.58f, w * 0.92f, h * 0.30f)
        }
        drawPath(wire, color, style = androidx.compose.ui.graphics.drawscope.Stroke(sw, cap = StrokeCap.Round))
        drawCircle(dotColor, w * 0.14f, Offset(w * 0.28f, h * 0.55f))
        drawCircle(color, w * 0.16f, Offset(w * 0.50f, h * 0.63f))
        drawCircle(dotColor, w * 0.14f, Offset(w * 0.72f, h * 0.55f))
    }
}

@Composable
private fun SeasonalLeafIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val s = this.size.minDimension * 0.40f
        rotate(degrees = 25f, pivot = c) {
            val p = Path().apply {
                moveTo(c.x, c.y - s)
                cubicTo(c.x + s * 0.85f, c.y - s * 0.3f, c.x + s * 0.7f, c.y + s * 0.65f, c.x, c.y + s * 0.9f)
                cubicTo(c.x - s * 0.7f, c.y + s * 0.65f, c.x - s * 0.85f, c.y - s * 0.3f, c.x, c.y - s)
                close()
            }
            drawPath(p, color)
        }
    }
}

@Composable
private fun SeasonalFlowerIcon(size: Dp, color: Color, centerColor: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension * 0.42f
        val dist = r * 0.54f
        val petalR = r * 0.42f
        for (i in 0 until 5) {
            val a = i * (2.0 * PI / 5.0)
            drawCircle(color, petalR, Offset(c.x + (cos(a) * dist).toFloat(), c.y + (sin(a) * dist).toFloat()))
        }
        drawCircle(centerColor, r * 0.25f, c)
    }
}
