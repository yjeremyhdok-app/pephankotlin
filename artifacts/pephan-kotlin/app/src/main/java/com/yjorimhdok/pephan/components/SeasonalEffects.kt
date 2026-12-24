package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.yjorimhdok.pephan.hooks.AppThemeMode
import com.yjorimhdok.pephan.hooks.useTheme
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Seasonal ambient effects (default OFF — enabled by user in App Settings):
 * - Mode "month":
 *     - Dec (12): Christmas — falling snow, snow drifts in corners, twinkling top string lights & holly accents
 *     - Oct–Nov (10–11): Winter snow — falling snow & subtle snow drifts in corners
 *     - Jul–Sep (7–9): Autumn — falling dry leaves & resting leaves in corners
 *     - Apr–Jun (4–6): None — clean canvas, zero overhead
 *     - Jan–Mar (1–3): Spring — falling blossoms/flowers & delicate corner flowers
 *   Each month group can be individually enabled or disabled.
 * - Mode "custom":
 *     - User picks any combination of effects regardless of calendar month:
 *       falling snow (+ corner drifts), Christmas string lights (+ holly), dry leaves, spring flowers.
 */
enum class AppSeason {
    SpringFlowers,
    None,
    AutumnLeaves,
    Snow,
    Christmas,
}

object SeasonalMode {
    const val BY_MONTH = "month"
    const val CUSTOM = "custom"
}

data class SeasonalConfig(
    val enabled: Boolean = false,
    val mode: String = SeasonalMode.BY_MONTH,
    val enableSpring: Boolean = true,      // T1–T3 (Hoa rơi)
    val enableAutumn: Boolean = true,      // T7–T9 (Lá khô)
    val enableSnowMonths: Boolean = true,  // T10–T11 (Tuyết rơi)
    val enableChristmas: Boolean = true,   // T12 (Giáng sinh)
    val customSnow: Boolean = true,
    val customLights: Boolean = true,
    val customLeaves: Boolean = false,
    val customFlowers: Boolean = false,
)

data class ActiveSeasonalEffects(
    val snow: Boolean = false,
    val drifts: Boolean = false,
    val lightsAndHolly: Boolean = false,
    val leaves: Boolean = false,
    val flowers: Boolean = false,
) {
    val hasAny: Boolean get() = snow || drifts || lightsAndHolly || leaves || flowers
}

object SeasonalPrefs {
    private const val KEY_ENABLED = "pephan_seasonal_enabled"
    private const val KEY_MODE = "pephan_seasonal_mode"
    private const val KEY_MONTH_SPRING = "pephan_seasonal_month_spring"
    private const val KEY_MONTH_AUTUMN = "pephan_seasonal_month_autumn"
    private const val KEY_MONTH_SNOW = "pephan_seasonal_month_snow"
    private const val KEY_MONTH_CHRISTMAS = "pephan_seasonal_month_christmas"
    private const val KEY_CUSTOM_SNOW = "pephan_seasonal_custom_snow"
    private const val KEY_CUSTOM_LIGHTS = "pephan_seasonal_custom_lights"
    private const val KEY_CUSTOM_LEAVES = "pephan_seasonal_custom_leaves"
    private const val KEY_CUSTOM_FLOWERS = "pephan_seasonal_custom_flowers"

    private val _state = MutableStateFlow<SeasonalConfig?>(null)
    val updates: StateFlow<SeasonalConfig?> = _state.asStateFlow()

    fun load(prefs: SharedPreferences): SeasonalConfig {
        val rawMode = prefs.getString(KEY_MODE, SeasonalMode.BY_MONTH)
        val mode = if (rawMode == SeasonalMode.CUSTOM) SeasonalMode.CUSTOM else SeasonalMode.BY_MONTH
        val config = SeasonalConfig(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            mode = mode,
            enableSpring = prefs.getBoolean(KEY_MONTH_SPRING, true),
            enableAutumn = prefs.getBoolean(KEY_MONTH_AUTUMN, true),
            enableSnowMonths = prefs.getBoolean(KEY_MONTH_SNOW, true),
            enableChristmas = prefs.getBoolean(KEY_MONTH_CHRISTMAS, true),
            customSnow = prefs.getBoolean(KEY_CUSTOM_SNOW, true),
            customLights = prefs.getBoolean(KEY_CUSTOM_LIGHTS, true),
            customLeaves = prefs.getBoolean(KEY_CUSTOM_LEAVES, false),
            customFlowers = prefs.getBoolean(KEY_CUSTOM_FLOWERS, false),
        )
        if (_state.value == null) {
            _state.value = config
        }
        return config
    }

    fun save(prefs: SharedPreferences, config: SeasonalConfig) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putString(KEY_MODE, config.mode)
            .putBoolean(KEY_MONTH_SPRING, config.enableSpring)
            .putBoolean(KEY_MONTH_AUTUMN, config.enableAutumn)
            .putBoolean(KEY_MONTH_SNOW, config.enableSnowMonths)
            .putBoolean(KEY_MONTH_CHRISTMAS, config.enableChristmas)
            .putBoolean(KEY_CUSTOM_SNOW, config.customSnow)
            .putBoolean(KEY_CUSTOM_LIGHTS, config.customLights)
            .putBoolean(KEY_CUSTOM_LEAVES, config.customLeaves)
            .putBoolean(KEY_CUSTOM_FLOWERS, config.customFlowers)
            .apply()
        _state.value = config
    }
}

fun getCurrentAppSeason(): AppSeason {
    val month = Calendar.getInstance().get(Calendar.MONTH) + 1 // 1..12
    return getSeasonForMonth(month)
}

fun getSeasonForMonth(month: Int): AppSeason = when (month) {
    12 -> AppSeason.Christmas
    10, 11 -> AppSeason.Snow
    7, 8, 9 -> AppSeason.AutumnLeaves
    1, 2, 3 -> AppSeason.SpringFlowers
    else -> AppSeason.None // 4, 5, 6
}

fun resolveActiveEffects(
    config: SeasonalConfig,
    month: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
): ActiveSeasonalEffects {
    if (!config.enabled) return ActiveSeasonalEffects()

    if (config.mode == SeasonalMode.CUSTOM) {
        return ActiveSeasonalEffects(
            snow = config.customSnow,
            drifts = config.customSnow,
            lightsAndHolly = config.customLights,
            leaves = config.customLeaves,
            flowers = config.customFlowers,
        )
    }

    return when (month) {
        12 -> if (config.enableChristmas) {
            ActiveSeasonalEffects(snow = true, drifts = true, lightsAndHolly = true)
        } else {
            ActiveSeasonalEffects()
        }

        10, 11 -> if (config.enableSnowMonths) {
            ActiveSeasonalEffects(snow = true, drifts = true)
        } else {
            ActiveSeasonalEffects()
        }

        7, 8, 9 -> if (config.enableAutumn) {
            ActiveSeasonalEffects(leaves = true)
        } else {
            ActiveSeasonalEffects()
        }

        1, 2, 3 -> if (config.enableSpring) {
            ActiveSeasonalEffects(flowers = true)
        } else {
            ActiveSeasonalEffects()
        }

        else -> ActiveSeasonalEffects() // 4, 5, 6
    }
}

private fun seasonToActiveEffects(season: AppSeason): ActiveSeasonalEffects = when (season) {
    AppSeason.Christmas -> ActiveSeasonalEffects(snow = true, drifts = true, lightsAndHolly = true)
    AppSeason.Snow -> ActiveSeasonalEffects(snow = true, drifts = true)
    AppSeason.AutumnLeaves -> ActiveSeasonalEffects(leaves = true)
    AppSeason.SpringFlowers -> ActiveSeasonalEffects(flowers = true)
    AppSeason.None -> ActiveSeasonalEffects()
}

private data class SeasonalParticle(
    val xFrac: Float,      // 0..1 base horizontal anchor
    val yStart: Float,     // 0..1 initial vertical progress
    val speed: Float,      // vertical fraction per second
    val sizeDp: Float,     // particle radius / size in dp
    val swayAmpDp: Float,  // horizontal sway amplitude in dp
    val swayFreq: Float,   // sway radians/sec
    val phase: Float,      // random phase offset
    val rotSpeed: Float,   // degrees per second
    val variant: Int,      // style/color variant
    val alpha: Float,      // base alpha multiplier
)

@Composable
fun SeasonalOverlay(
    modifier: Modifier = Modifier,
    isSplash: Boolean = false,
    prefs: SharedPreferences? = null,
    seasonOverride: AppSeason? = null,
) {
    val liveConfig by SeasonalPrefs.updates.collectAsState()
    val storedConfig = remember(prefs) { prefs?.let { SeasonalPrefs.load(it) } }
    val active = remember(seasonOverride, liveConfig, storedConfig) {
        if (seasonOverride != null) {
            seasonToActiveEffects(seasonOverride)
        } else {
            resolveActiveEffects(liveConfig ?: storedConfig ?: SeasonalConfig())
        }
    }
    if (!active.hasAny) return

    val isDark = useTheme().theme == AppThemeMode.Dark
    val density = LocalDensity.current
    val statusBarTopPx = with(density) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx()
    }

    val snowCount = if (!active.snow) 0 else if (isSplash) {
        if (active.lightsAndHolly) 34 else 30
    } else {
        if (active.lightsAndHolly) 22 else 20
    }
    val leafCount = if (!active.leaves) 0 else if (isSplash) 18 else 12
    val flowerCount = if (!active.flowers) 0 else if (isSplash) 20 else 13

    val snowParticles = remember(snowCount) {
        val rng = Random(1207 + 42)
        List(snowCount) { idx ->
            SeasonalParticle(
                xFrac = rng.nextFloat(),
                yStart = rng.nextFloat(),
                speed = 0.045f + rng.nextFloat() * 0.055f,
                sizeDp = if (idx % 4 == 0) 4.4f + rng.nextFloat() * 2.4f else 2.2f + rng.nextFloat() * 2.5f,
                swayAmpDp = 8f + rng.nextFloat() * 14f,
                swayFreq = 0.7f + rng.nextFloat() * 0.9f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                rotSpeed = (if (rng.nextBoolean()) 1f else -1f) * (16f + rng.nextFloat() * 26f),
                variant = if (idx % 4 == 0) 1 else 0,
                alpha = 0.55f + rng.nextFloat() * 0.35f,
            )
        }
    }

    val leafParticles = remember(leafCount) {
        val rng = Random(809 + 77)
        List(leafCount) { idx ->
            SeasonalParticle(
                xFrac = rng.nextFloat(),
                yStart = rng.nextFloat(),
                speed = 0.042f + rng.nextFloat() * 0.042f,
                sizeDp = 7.5f + rng.nextFloat() * 5.0f,
                swayAmpDp = 16f + rng.nextFloat() * 20f,
                swayFreq = 0.9f + rng.nextFloat() * 0.8f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                rotSpeed = (if (rng.nextBoolean()) 1f else -1f) * (28f + rng.nextFloat() * 38f),
                variant = idx % 4,
                alpha = 0.65f + rng.nextFloat() * 0.28f,
            )
        }
    }

    val flowerParticles = remember(flowerCount) {
        val rng = Random(303 + 19)
        List(flowerCount) { idx ->
            SeasonalParticle(
                xFrac = rng.nextFloat(),
                yStart = rng.nextFloat(),
                speed = 0.036f + rng.nextFloat() * 0.038f,
                sizeDp = if (idx % 3 == 0) 7.5f + rng.nextFloat() * 3.5f else 5.0f + rng.nextFloat() * 2.8f,
                swayAmpDp = 12f + rng.nextFloat() * 18f,
                swayFreq = 0.8f + rng.nextFloat() * 0.7f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                rotSpeed = (if (rng.nextBoolean()) 1f else -1f) * (20f + rng.nextFloat() * 28f),
                variant = idx % 4,
                alpha = 0.68f + rng.nextFloat() * 0.25f,
            )
        }
    }

    // Smooth continuous clock driving falling particles and twinkling lights
    var elapsedSec by remember { mutableLongStateOf(0L) }
    LaunchedEffect(active) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                elapsedSec = (now - start) / 1_000_000L
            }
        }
    }

    // Pre-resolve theme colors OUTSIDE Canvas (never call CN.* inside Canvas!)
    val snowCore = if (isDark) Color(0xFFF6FAFF) else Color(0xFFFFFFFF)
    val snowEdge = if (isDark) Color(0xFFD5E6FA) else Color(0xFFBBD3EC)
    val snowDriftTop = if (isDark) Color(0xFFEAF3FF) else Color(0xFFFFFFFF)
    val snowDriftShade = if (isDark) Color(0xFFAEC7E4) else Color(0xFFCFE0F0)
    val wireColor = if (isDark) Color(0xFF3E4A44) else Color(0xFF2D4339)
    val hollyGreen = if (isDark) Color(0xFF2E7D4F) else Color(0xFF1F6A40)
    val hollyGreenLight = if (isDark) Color(0xFF3E9C65) else Color(0xFF2F8A56)
    val berryRed = Color(0xFFE03E36)

    val christmasBulbColors = remember {
        listOf(
            Color(0xFFFF4D4F), // warm ruby red
            Color(0xFFFFC53D), // golden warm amber
            Color(0xFF36C275), // festive emerald
            Color(0xFF52B6FF), // frosty ice blue
        )
    }

    val autumnLeafPalette = remember(isDark) {
        if (isDark) {
            listOf(
                Color(0xFFE07A38),
                Color(0xFFC85A32),
                Color(0xFFD99A3B),
                Color(0xFFA84C2E),
            )
        } else {
            listOf(
                Color(0xFFD96B27),
                Color(0xFFB84924),
                Color(0xFFC98624),
                Color(0xFF8F3E21),
            )
        }
    }

    val springBlossomPalette = remember(isDark) {
        if (isDark) {
            listOf(
                Color(0xFFFFB7C5),
                Color(0xFFFFD1B3),
                Color(0xFFFFEEF2),
                Color(0xFFFFC6D9),
            )
        } else {
            listOf(
                Color(0xFFF497AA),
                Color(0xFFF6B48F),
                Color(0xFFFFE1E8),
                Color(0xFFEC849B),
            )
        }
    }
    val flowerCenter = Color(0xFFF5B727)

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = elapsedSec / 1000f
        val w = size.width
        val h = size.height
        val globalAlphaScale = if (isSplash) 1.0f else 0.72f

        // 1. Subtle corner seasonal ground accents & top lights
        if (active.drifts) {
            drawCornerSnowDrifts(
                w = w,
                h = h,
                topColor = snowDriftTop.copy(
                    alpha = if (active.lightsAndHolly) {
                        if (isDark) 0.34f else 0.88f
                    } else {
                        if (isDark) 0.28f else 0.82f
                    },
                ),
                shadeColor = snowDriftShade.copy(
                    alpha = if (active.lightsAndHolly) {
                        if (isDark) 0.22f else 0.55f
                    } else {
                        if (isDark) 0.18f else 0.48f
                    },
                ),
                accentAlpha = globalAlphaScale,
            )
        }

        if (active.leaves) {
            drawCornerAutumnLeaves(
                w = w,
                h = h,
                palette = autumnLeafPalette,
                alphaScale = globalAlphaScale * 0.88f,
            )
        }

        if (active.flowers) {
            drawCornerSpringBlossoms(
                w = w,
                h = h,
                palette = springBlossomPalette,
                centerColor = flowerCenter,
                alphaScale = globalAlphaScale * 0.88f,
            )
        }

        if (active.lightsAndHolly) {
            drawChristmasCornerHolly(
                w = w,
                topY = statusBarTopPx + 10.dp.toPx(),
                leafDark = hollyGreen,
                leafLight = hollyGreenLight,
                berry = berryRed,
                alpha = if (isSplash) 0.96f else 0.82f,
            )
            drawChristmasStringLights(
                w = w,
                topY = statusBarTopPx + 8.dp.toPx(),
                t = t,
                wireColor = wireColor.copy(alpha = if (isDark) 0.65f else 0.52f),
                bulbColors = christmasBulbColors,
                alphaScale = if (isSplash) 1f else 0.82f,
            )
        }

        // 2. Continuously drifting snow particles
        for (p in snowParticles) {
            val yFrac = (p.yStart + t * p.speed) % 1.12f - 0.06f
            val y = yFrac * h
            val swayPx = sin(t * p.swayFreq + p.phase) * p.swayAmpDp.dp.toPx()
            val x = p.xFrac * w + swayPx
            val rotDeg = (t * p.rotSpeed + p.phase * 57.3f) % 360f
            val edgeFade = when {
                yFrac < 0.02f -> ((yFrac + 0.06f) / 0.08f).coerceIn(0f, 1f)
                yFrac > 0.96f -> ((1.06f - yFrac) / 0.10f).coerceIn(0f, 1f)
                else -> 1f
            }
            val a = (p.alpha * edgeFade * globalAlphaScale).coerceIn(0f, 1f)
            if (a <= 0.01f) continue

            val sizePx = p.sizeDp.dp.toPx()
            if (p.variant == 1) {
                drawTinySnowflake(
                    center = Offset(x, y),
                    radius = sizePx,
                    rotDeg = rotDeg,
                    core = snowCore.copy(alpha = a),
                    edge = snowEdge.copy(alpha = a * 0.72f),
                )
            } else {
                drawCircle(
                    color = snowEdge.copy(alpha = a * (if (isDark) 0.25f else 0.36f)),
                    radius = sizePx * 1.45f,
                    center = Offset(x, y),
                )
                drawCircle(
                    color = snowCore.copy(alpha = a * (if (isDark) 0.85f else 0.95f)),
                    radius = sizePx * 0.78f,
                    center = Offset(x, y),
                )
            }
        }

        // 3. Continuously drifting dry autumn leaves
        for (p in leafParticles) {
            val yFrac = (p.yStart + t * p.speed) % 1.12f - 0.06f
            val y = yFrac * h
            val swayPx = sin(t * p.swayFreq + p.phase) * p.swayAmpDp.dp.toPx()
            val x = p.xFrac * w + swayPx
            val rotDeg = (t * p.rotSpeed + p.phase * 57.3f) % 360f
            val edgeFade = when {
                yFrac < 0.02f -> ((yFrac + 0.06f) / 0.08f).coerceIn(0f, 1f)
                yFrac > 0.96f -> ((1.06f - yFrac) / 0.10f).coerceIn(0f, 1f)
                else -> 1f
            }
            val a = (p.alpha * edgeFade * globalAlphaScale).coerceIn(0f, 1f)
            if (a <= 0.01f) continue

            val col = autumnLeafPalette[p.variant % autumnLeafPalette.size]
            drawDryLeaf(
                center = Offset(x, y),
                sizePx = p.sizeDp.dp.toPx(),
                rotDeg = rotDeg,
                fillColor = col.copy(alpha = a),
                veinColor = Color(0xFF4E2312).copy(alpha = a * 0.48f),
            )
        }

        // 4. Continuously drifting spring blossoms & petals
        for (p in flowerParticles) {
            val yFrac = (p.yStart + t * p.speed) % 1.12f - 0.06f
            val y = yFrac * h
            val swayPx = sin(t * p.swayFreq + p.phase) * p.swayAmpDp.dp.toPx()
            val x = p.xFrac * w + swayPx
            val rotDeg = (t * p.rotSpeed + p.phase * 57.3f) % 360f
            val edgeFade = when {
                yFrac < 0.02f -> ((yFrac + 0.06f) / 0.08f).coerceIn(0f, 1f)
                yFrac > 0.96f -> ((1.06f - yFrac) / 0.10f).coerceIn(0f, 1f)
                else -> 1f
            }
            val a = (p.alpha * edgeFade * globalAlphaScale).coerceIn(0f, 1f)
            if (a <= 0.01f) continue

            val col = springBlossomPalette[p.variant % springBlossomPalette.size]
            val sizePx = p.sizeDp.dp.toPx()
            if (p.variant == 2) {
                drawSinglePetal(
                    center = Offset(x, y),
                    sizePx = sizePx,
                    rotDeg = rotDeg,
                    color = col.copy(alpha = a),
                )
            } else {
                drawBlossomFlower(
                    center = Offset(x, y),
                    radius = sizePx,
                    rotDeg = rotDeg,
                    petalColor = col.copy(alpha = a),
                    centerColor = flowerCenter.copy(alpha = a * 0.92f),
                )
            }
        }
    }
}

private fun DrawScope.drawTinySnowflake(
    center: Offset,
    radius: Float,
    rotDeg: Float,
    core: Color,
    edge: Color,
) {
    val strokeW = (radius * 0.22f).coerceAtLeast(1.1f)
    rotate(degrees = rotDeg, pivot = center) {
        for (i in 0 until 3) {
            val angle = i * (PI / 3.0)
            val dx = (cos(angle) * radius).toFloat()
            val dy = (sin(angle) * radius).toFloat()
            drawLine(
                color = edge,
                start = Offset(center.x - dx, center.y - dy),
                end = Offset(center.x + dx, center.y + dy),
                strokeWidth = strokeW * 1.4f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = core,
                start = Offset(center.x - dx, center.y - dy),
                end = Offset(center.x + dx, center.y + dy),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(core, radius * 0.26f, center)
    }
}

private fun DrawScope.drawCornerSnowDrifts(
    w: Float,
    h: Float,
    topColor: Color,
    shadeColor: Color,
    accentAlpha: Float,
) {
    val driftH = 38.dp.toPx() * (0.85f + 0.15f * accentAlpha)
    val leftW = (w * 0.42f).coerceAtMost(190.dp.toPx())
    val rightW = (w * 0.44f).coerceAtMost(200.dp.toPx())

    // Bottom-left snow bank
    val leftBack = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h - driftH * 0.95f)
        cubicTo(
            leftW * 0.26f, h - driftH * 1.10f,
            leftW * 0.56f, h - driftH * 0.36f,
            leftW, h,
        )
        close()
    }
    drawPath(leftBack, color = shadeColor)

    val leftFront = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h - driftH * 0.68f)
        cubicTo(
            leftW * 0.22f, h - driftH * 0.80f,
            leftW * 0.50f, h - driftH * 0.22f,
            leftW * 0.82f, h,
        )
        close()
    }
    drawPath(leftFront, color = topColor)

    // Bottom-right snow bank
    val rightBack = Path().apply {
        moveTo(w, h)
        lineTo(w, h - driftH * 0.90f)
        cubicTo(
            w - rightW * 0.28f, h - driftH * 1.06f,
            w - rightW * 0.58f, h - driftH * 0.32f,
            w - rightW, h,
        )
        close()
    }
    drawPath(rightBack, color = shadeColor)

    val rightFront = Path().apply {
        moveTo(w, h)
        lineTo(w, h - driftH * 0.62f)
        cubicTo(
            w - rightW * 0.24f, h - driftH * 0.74f,
            w - rightW * 0.52f, h - driftH * 0.20f,
            w - rightW * 0.80f, h,
        )
        close()
    }
    drawPath(rightFront, color = topColor)
}

private fun DrawScope.drawChristmasStringLights(
    w: Float,
    topY: Float,
    t: Float,
    wireColor: Color,
    bulbColors: List<Color>,
    alphaScale: Float,
) {
    val segments = 2
    val segW = w / segments
    val sag = 16.dp.toPx()

    // Draping wire
    val wirePath = Path().apply {
        moveTo(0f, topY)
        for (i in 0 until segments) {
            val sx = i * segW
            quadraticTo(
                sx + segW * 0.5f, topY + sag * 2f,
                sx + segW, topY + (if (i == segments - 1) 0f else 2.dp.toPx()),
            )
        }
    }
    drawPath(
        path = wirePath,
        color = wireColor,
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
    )

    // Twinkling bulbs along the quadratic wire
    val bulbsPerSeg = 6
    val capW = 4.dp.toPx()
    val capH = 3.2.dp.toPx()
    val bulbR = 3.8.dp.toPx()

    var bulbIdx = 0
    for (i in 0 until segments) {
        val sx = i * segW
        val ex = sx + segW
        val ey = topY + (if (i == segments - 1) 0f else 2.dp.toPx())
        val cy = topY + sag * 2f
        val cx = sx + segW * 0.5f

        for (b in 1 until bulbsPerSeg) {
            val u = b.toFloat() / bulbsPerSeg.toFloat()
            val inv = 1f - u
            val bx = inv * inv * sx + 2f * inv * u * cx + u * u * ex
            val by = inv * inv * topY + 2f * inv * u * cy + u * u * ey

            val color = bulbColors[bulbIdx % bulbColors.size]
            val twinkle = 0.62f + 0.38f * sin(t * 2.4f + bulbIdx * 1.15f)
            val a = (twinkle * alphaScale).coerceIn(0.2f, 1f)

            // Soft glowing halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = a * 0.42f), Color.Transparent),
                    center = Offset(bx, by + bulbR * 1.7f),
                    radius = bulbR * 4.4f,
                ),
                radius = bulbR * 4.4f,
                center = Offset(bx, by + bulbR * 1.7f),
            )
            // Socket cap
            drawRoundRect(
                color = wireColor.copy(alpha = 0.9f),
                topLeft = Offset(bx - capW / 2f, by - 1.dp.toPx()),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
            // Bulb glass
            drawCircle(
                color = color.copy(alpha = a),
                radius = bulbR,
                center = Offset(bx, by + bulbR * 1.45f),
            )
            // Specular highlight dot
            drawCircle(
                color = Color.White.copy(alpha = a * 0.72f),
                radius = bulbR * 0.32f,
                center = Offset(bx - bulbR * 0.28f, by + bulbR * 1.18f),
            )
            bulbIdx++
        }
    }
}

private fun DrawScope.drawChristmasCornerHolly(
    w: Float,
    topY: Float,
    leafDark: Color,
    leafLight: Color,
    berry: Color,
    alpha: Float,
) {
    // Left top corner holly sprig
    val lx = 16.dp.toPx()
    val ly = topY + 6.dp.toPx()
    drawHollyLeaf(Offset(lx, ly), 13.dp.toPx(), 28f, leafDark.copy(alpha = alpha))
    drawHollyLeaf(Offset(lx, ly), 12.dp.toPx(), -36f, leafLight.copy(alpha = alpha))
    drawCircle(berry.copy(alpha = alpha), 3.1.dp.toPx(), Offset(lx + 1.5.dp.toPx(), ly + 1.dp.toPx()))
    drawCircle(berry.copy(alpha = alpha), 2.8.dp.toPx(), Offset(lx - 3.dp.toPx(), ly + 2.5.dp.toPx()))
    drawCircle(berry.copy(alpha = alpha), 2.6.dp.toPx(), Offset(lx + 0.5.dp.toPx(), ly - 3.2.dp.toPx()))

    // Right top corner holly sprig
    val rx = w - 16.dp.toPx()
    val ry = topY + 6.dp.toPx()
    drawHollyLeaf(Offset(rx, ry), 13.dp.toPx(), 152f, leafDark.copy(alpha = alpha))
    drawHollyLeaf(Offset(rx, ry), 12.dp.toPx(), 216f, leafLight.copy(alpha = alpha))
    drawCircle(berry.copy(alpha = alpha), 3.1.dp.toPx(), Offset(rx - 1.5.dp.toPx(), ry + 1.dp.toPx()))
    drawCircle(berry.copy(alpha = alpha), 2.8.dp.toPx(), Offset(rx + 3.dp.toPx(), ry + 2.5.dp.toPx()))
    drawCircle(berry.copy(alpha = alpha), 2.6.dp.toPx(), Offset(rx - 0.5.dp.toPx(), ry - 3.2.dp.toPx()))
}

private fun DrawScope.drawHollyLeaf(
    origin: Offset,
    len: Float,
    angleDeg: Float,
    color: Color,
) {
    rotate(degrees = angleDeg, pivot = origin) {
        val p = Path().apply {
            moveTo(origin.x, origin.y)
            quadraticTo(origin.x + len * 0.45f, origin.y - len * 0.46f, origin.x + len, origin.y)
            quadraticTo(origin.x + len * 0.45f, origin.y + len * 0.46f, origin.x, origin.y)
            close()
        }
        drawPath(p, color)
    }
}

private fun DrawScope.drawDryLeaf(
    center: Offset,
    sizePx: Float,
    rotDeg: Float,
    fillColor: Color,
    veinColor: Color,
) {
    rotate(degrees = rotDeg, pivot = center) {
        val p = Path().apply {
            moveTo(center.x, center.y - sizePx)
            cubicTo(
                center.x + sizePx * 0.85f, center.y - sizePx * 0.35f,
                center.x + sizePx * 0.72f, center.y + sizePx * 0.65f,
                center.x, center.y + sizePx * 0.92f,
            )
            cubicTo(
                center.x - sizePx * 0.72f, center.y + sizePx * 0.65f,
                center.x - sizePx * 0.85f, center.y - sizePx * 0.35f,
                center.x, center.y - sizePx,
            )
            close()
        }
        drawPath(p, fillColor)
        drawLine(
            color = veinColor,
            start = Offset(center.x, center.y - sizePx * 0.70f),
            end = Offset(center.x, center.y + sizePx * 1.15f),
            strokeWidth = (sizePx * 0.10f).coerceAtLeast(1f),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawCornerAutumnLeaves(
    w: Float,
    h: Float,
    palette: List<Color>,
    alphaScale: Float,
) {
    drawDryLeaf(Offset(18.dp.toPx(), h - 16.dp.toPx()), 11.dp.toPx(), -38f, palette[0].copy(alpha = 0.78f * alphaScale), Color(0xFF4E2312).copy(alpha = 0.35f * alphaScale))
    drawDryLeaf(Offset(38.dp.toPx(), h - 10.dp.toPx()), 9.dp.toPx(), 42f, palette[2].copy(alpha = 0.72f * alphaScale), Color(0xFF4E2312).copy(alpha = 0.30f * alphaScale))
    drawDryLeaf(Offset(w - 20.dp.toPx(), h - 15.dp.toPx()), 11.5.dp.toPx(), 34f, palette[1].copy(alpha = 0.78f * alphaScale), Color(0xFF4E2312).copy(alpha = 0.35f * alphaScale))
    drawDryLeaf(Offset(w - 42.dp.toPx(), h - 9.dp.toPx()), 8.5.dp.toPx(), -46f, palette[3].copy(alpha = 0.70f * alphaScale), Color(0xFF4E2312).copy(alpha = 0.30f * alphaScale))
}

private fun DrawScope.drawBlossomFlower(
    center: Offset,
    radius: Float,
    rotDeg: Float,
    petalColor: Color,
    centerColor: Color,
) {
    rotate(degrees = rotDeg, pivot = center) {
        val dist = radius * 0.54f
        val petalR = radius * 0.44f
        for (i in 0 until 5) {
            val a = i * (2.0 * PI / 5.0)
            val px = center.x + (cos(a) * dist).toFloat()
            val py = center.y + (sin(a) * dist).toFloat()
            drawCircle(color = petalColor, radius = petalR, center = Offset(px, py))
        }
        drawCircle(color = centerColor, radius = radius * 0.25f, center = center)
    }
}

private fun DrawScope.drawSinglePetal(
    center: Offset,
    sizePx: Float,
    rotDeg: Float,
    color: Color,
) {
    rotate(degrees = rotDeg, pivot = center) {
        val p = Path().apply {
            moveTo(center.x, center.y - sizePx * 0.7f)
            cubicTo(
                center.x + sizePx * 0.6f, center.y - sizePx * 0.2f,
                center.x + sizePx * 0.45f, center.y + sizePx * 0.6f,
                center.x, center.y + sizePx * 0.75f,
            )
            cubicTo(
                center.x - sizePx * 0.45f, center.y + sizePx * 0.6f,
                center.x - sizePx * 0.6f, center.y - sizePx * 0.2f,
                center.x, center.y - sizePx * 0.7f,
            )
            close()
        }
        drawPath(p, color)
    }
}

private fun DrawScope.drawCornerSpringBlossoms(
    w: Float,
    h: Float,
    palette: List<Color>,
    centerColor: Color,
    alphaScale: Float,
) {
    drawBlossomFlower(Offset(20.dp.toPx(), h - 18.dp.toPx()), 11.dp.toPx(), 12f, palette[0].copy(alpha = 0.80f * alphaScale), centerColor.copy(alpha = 0.85f * alphaScale))
    drawBlossomFlower(Offset(40.dp.toPx(), h - 11.dp.toPx()), 7.8.dp.toPx(), 42f, palette[1].copy(alpha = 0.76f * alphaScale), centerColor.copy(alpha = 0.85f * alphaScale))
    drawBlossomFlower(Offset(w - 22.dp.toPx(), h - 17.dp.toPx()), 11.5.dp.toPx(), -18f, palette[3].copy(alpha = 0.80f * alphaScale), centerColor.copy(alpha = 0.85f * alphaScale))
    drawBlossomFlower(Offset(w - 42.dp.toPx(), h - 10.dp.toPx()), 8.dp.toPx(), 24f, palette[2].copy(alpha = 0.82f * alphaScale), centerColor.copy(alpha = 0.85f * alphaScale))
}
