package com.yjorimhdok.pephan.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Centralized Design System Tokens for PEPHAN.
 * Supports 3 selectable visual themes (each with full Light & Dark palettes):
 * - Corner Nook (default monochrome mist grey + Tomato)
 * - Ribbon Relief (chalk + morning sky wash + pine ink + amber-to-poppy ribbon)
 * - Airmail Perf (ice-blue sky + perforated white stamps + navy ink + ultramarine + vermilion spark)
 */

enum class AppDesignStyle(val raw: String) {
    CornerNook("corner_nook"),
    RibbonRelief("ribbon_relief"),
    AirmailPerf("airmail_perf"),
    ;

    companion object {
        fun fromRaw(v: String?): AppDesignStyle =
            entries.find { it.raw == v } ?: CornerNook
    }
}

@Immutable
data class CornerNookPalette(
    val canvas: Color,
    val surface: Color,
    val well: Color,
    val hairline: Color,
    val ink: Color,
    val inkInverse: Color,
    val text: Color,
    val secondary: Color,
    val tertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val cardInkBg: Color,
    val cardInkFg: Color,
    val cardInkMuted: Color,
    val dockShadow: Color,
    val dockShadowElevation: Dp,
    // Extended design-system tokens for Ribbon Relief & Airmail Perf
    val spark: Color = accent,
    val canvasTop: Color = canvas,
    val canvasBottom: Color = canvas,
    val sunGlow: Color = Color.Transparent,
    val ribbonLow: Color = accent,
    val ribbonHigh: Color = accent,
    val cardBorder: Color = Color.Transparent,
    val cardRadius: Dp = 30.dp,
    val dockRadius: Dp = 999.dp,
    val windowBgArgb: Int = 0xFFECEEF2.toInt(),
)

object CORNER_NOOK_COLORS {
    val light = CornerNookPalette(
        canvas = Color(0xFFECEEF2),
        surface = Color(0xFFFFFFFF),
        well = Color(0xFFE1E4EA),
        hairline = Color(0xFFD9DCE3),
        ink = Color(0xFF15171C),
        inkInverse = Color(0xFFFFFFFF),
        text = Color(0xFF2A2D34),
        secondary = Color(0xFF6A6F7A),
        tertiary = Color(0xFFA3A8B2),
        accent = Color(0xFFFF5533),
        accentSoft = Color(0xFFFFE2DA),
        cardInkBg = Color(0xFF15171C),
        cardInkFg = Color(0xFFFFFFFF),
        cardInkMuted = Color(0x9EFFFFFF),
        dockShadow = Color(0x1A15171C),
        dockShadowElevation = 22.dp,
        spark = Color(0xFFFF5533),
        canvasTop = Color(0xFFECEEF2),
        canvasBottom = Color(0xFFECEEF2),
        sunGlow = Color.Transparent,
        ribbonLow = Color(0xFFFF7A59),
        ribbonHigh = Color(0xFFFF5533),
        cardBorder = Color.Transparent,
        cardRadius = 30.dp,
        dockRadius = 999.dp,
        windowBgArgb = 0xFFECEEF2.toInt(),
    )

    val dark = CornerNookPalette(
        canvas = Color(0xFF0F1114),
        surface = Color(0xFF1B1E23),
        well = Color(0xFF262A31),
        hairline = Color(0xFF2F343C),
        ink = Color(0xFFF3F4F6),
        inkInverse = Color(0xFF0F1114),
        text = Color(0xFFDFE1E6),
        secondary = Color(0xFF9499A3),
        tertiary = Color(0xFF636872),
        accent = Color(0xFFFF6A4A),
        accentSoft = Color(0xFF47211A),
        cardInkBg = Color(0xFF23272F),
        cardInkFg = Color(0xFFF3F4F6),
        cardInkMuted = Color(0x9EF3F4F6),
        dockShadow = Color(0x80000000),
        dockShadowElevation = 28.dp,
        spark = Color(0xFFFF6A4A),
        canvasTop = Color(0xFF0F1114),
        canvasBottom = Color(0xFF0F1114),
        sunGlow = Color.Transparent,
        ribbonLow = Color(0xFFFF8A6B),
        ribbonHigh = Color(0xFFFF6A4A),
        cardBorder = Color.Transparent,
        cardRadius = 30.dp,
        dockRadius = 999.dp,
        windowBgArgb = 0xFF0F1114.toInt(),
    )
}

/** Ribbon Relief tokens — mirrored from https://stringers.io/styles/cards/ribbon-relief.md */
object RIBBON_RELIEF_COLORS {
    val light = CornerNookPalette(
        canvas = Color(0xFFF4F5EF),
        surface = Color(0xFFFFFFFF),
        well = Color(0xFFE9EDE6),
        hairline = Color(0xFFDCE2DB),
        ink = Color(0xFF0E2A26),
        inkInverse = Color(0xFFFFFFFF),
        text = Color(0xFF1B3A35),
        secondary = Color(0xFF56696A),
        tertiary = Color(0xFF97A6A4),
        accent = Color(0xFFFF4A26),
        accentSoft = Color(0xFFFFE5DD),
        cardInkBg = Color(0xFF0E2A26),
        cardInkFg = Color(0xFFF4F5EF),
        cardInkMuted = Color(0xA6F4F5EF),
        dockShadow = Color(0x1F12356B),        // blue-tinted shadow #12356B
        dockShadowElevation = 18.dp,
        spark = Color(0xFFFF4A26),
        canvasTop = Color(0xFFBFE1F6),         // morning sky wash
        canvasBottom = Color(0xFFF4F5EF),      // chalk canvas
        sunGlow = Color(0xCCFFF4D2),           // cream sun bloom
        ribbonLow = Color(0xFFFFB534),         // amber valley
        ribbonHigh = Color(0xFFFF4A26),        // poppy summit
        cardBorder = Color(0xFFDCE2DB),
        cardRadius = 24.dp,
        dockRadius = 999.dp,
        windowBgArgb = 0xFFBFE1F6.toInt(),
    )

    val dark = CornerNookPalette(
        canvas = Color(0xFF0B1614),
        surface = Color(0xFF15231F),
        well = Color(0xFF1E2E2A),
        hairline = Color(0xFF2A3B36),
        ink = Color(0xFFEEF3EC),
        inkInverse = Color(0xFF0B1614),
        text = Color(0xFFD7E1DB),
        secondary = Color(0xFF9DB0AC),
        tertiary = Color(0xFF647672),
        accent = Color(0xFFFF5C3A),
        accentSoft = Color(0xFF3E2019),
        cardInkBg = Color(0xFF1B2E29),
        cardInkFg = Color(0xFFEEF3EC),
        cardInkMuted = Color(0xA6EEF3EC),
        dockShadow = Color(0x88000000),
        dockShadowElevation = 24.dp,
        spark = Color(0xFFFF5C3A),
        canvasTop = Color(0xFF12303F),         // dusk sky wash
        canvasBottom = Color(0xFF0B1614),
        sunGlow = Color(0x664A3A1C),           // warm dusk glow
        ribbonLow = Color(0xFFFFC04D),
        ribbonHigh = Color(0xFFFF5C3A),
        cardBorder = Color(0xFF2A3B36),
        cardRadius = 24.dp,
        dockRadius = 999.dp,
        windowBgArgb = 0xFF12303F.toInt(),
    )

    // Movement ramp accents for preview motifs
    val rideLow = Color(0xFF62CDF2)
    val rideHigh = Color(0xFF2456E0)
    val hikeLow = Color(0xFFC9DB4A)
    val hikeHigh = Color(0xFF1E7F57)
}

/** Airmail Perf tokens — mirrored from https://stringers.io/styles/cards/airmail-perf.md */
object AIRMAIL_PERF_COLORS {
    val light = CornerNookPalette(
        canvas = Color(0xFFE6EFFC),
        surface = Color(0xFFFFFFFF),
        well = Color(0xFFDCE6FA),
        hairline = Color(0xFFC9D6F2),          // perforation blue
        ink = Color(0xFF0D1440),               // deep navy ink
        inkInverse = Color(0xFFFFFFFF),
        text = Color(0xFF1B2358),
        secondary = Color(0xFF6C7699),
        tertiary = Color(0xFF96A0C4),
        accent = Color(0xFF1F3BFF),            // ultramarine primary action & stamp
        accentSoft = Color(0xFFE2E8FF),        // soft ultramarine wash
        cardInkBg = Color(0xFF0D1440),
        cardInkFg = Color(0xFFFDFEFF),
        cardInkMuted = Color(0xA6FDFEFF),
        dockShadow = Color(0x260D1440),
        dockShadowElevation = 20.dp,
        spark = Color(0xFFFF4B2B),             // vermilion spark (dots, tiny badges)
        canvasTop = Color(0xFFD5E4FB),
        canvasBottom = Color(0xFFF4F8FF),
        sunGlow = Color(0xB3FFFFFF),           // soft white sky glow
        ribbonLow = Color(0xFF8FA2FF),
        ribbonHigh = Color(0xFF1F3BFF),
        cardBorder = Color(0xFFC9D6F2),
        cardRadius = 20.dp,
        dockRadius = 28.dp,
        windowBgArgb = 0xFFD5E4FB.toInt(),
    )

    val dark = CornerNookPalette(
        canvas = Color(0xFF0B1030),
        surface = Color(0xFF161D4A),
        well = Color(0xFF202963),
        hairline = Color(0xFF2A3470),          // dark perforation
        ink = Color(0xFFF1F4FF),
        inkInverse = Color(0xFF0B1030),
        text = Color(0xFFD8DFFA),
        secondary = Color(0xFF97A1C8),
        tertiary = Color(0xFF626E99),
        accent = Color(0xFF6F84FF),            // bright ultramarine for dark mode
        accentSoft = Color(0xFF253278),
        cardInkBg = Color(0xFF1F2863),
        cardInkFg = Color(0xFFF1F4FF),
        cardInkMuted = Color(0xA6F1F4FF),
        dockShadow = Color(0x88000000),
        dockShadowElevation = 24.dp,
        spark = Color(0xFFFF6A4D),             // vermilion spark
        canvasTop = Color(0xFF070B24),
        canvasBottom = Color(0xFF10163D),
        sunGlow = Color(0x2E8FA2FF),
        ribbonLow = Color(0xFF4354C8),
        ribbonHigh = Color(0xFF6F84FF),
        cardBorder = Color(0xFF2A3470),
        cardRadius = 20.dp,
        dockRadius = 28.dp,
        windowBgArgb = 0xFF070B24.toInt(),
    )

    val vermilion = Color(0xFFFF4B2B)
    val ultramarine = Color(0xFF1F3BFF)
    val paper = Color(0xFFFDFEFF)
}

fun paletteFor(style: AppDesignStyle, darkTheme: Boolean): CornerNookPalette = when (style) {
    AppDesignStyle.CornerNook -> if (darkTheme) CORNER_NOOK_COLORS.dark else CORNER_NOOK_COLORS.light
    AppDesignStyle.RibbonRelief -> if (darkTheme) RIBBON_RELIEF_COLORS.dark else RIBBON_RELIEF_COLORS.light
    AppDesignStyle.AirmailPerf -> if (darkTheme) AIRMAIL_PERF_COLORS.dark else AIRMAIL_PERF_COLORS.light
}

/** Six pastel identity discs reserved exclusively for avatars */
@Immutable
data class AvatarPastel(
    val key: String,
    val bg: Color,
    val fg: Color,
)

val AVATAR_PASTELS: List<AvatarPastel> = listOf(
    AvatarPastel(key = "butter", bg = Color(0xFFF8D66B), fg = Color(0xFF5C4404)),
    AvatarPastel(key = "sky", bg = Color(0xFF9CC7FF), fg = Color(0xFF0E3C73)),
    AvatarPastel(key = "mint", bg = Color(0xFF9EE2C1), fg = Color(0xFF0F4D32)),
    AvatarPastel(key = "lilac", bg = Color(0xFFCDBBFF), fg = Color(0xFF3B2378)),
    AvatarPastel(key = "peach", bg = Color(0xFFFFB999), fg = Color(0xFF6B290E)),
    AvatarPastel(key = "rose", bg = Color(0xFFFFA3BB), fg = Color(0xFF6B122B)),
)

object CORNER_NOOK_RADII {
    val photoHero: Dp = 34.dp
    val photo: Dp = 30.dp
    val photoSmall: Dp = 26.dp
    val nook: Dp = 20.dp
    val card: Dp = 30.dp
    val tile: Dp = 26.dp
    val dayTile: Dp = 11.dp
    val pill: Dp = 9999.dp
}

object CORNER_NOOK_SPACING {
    val margin: Dp = 20.dp
    val nookGap: Dp = 7.dp
    val avatarNook: Dp = 40.dp
    val cardPadding: Dp = 16.dp
    val cardGap: Dp = 10.dp
    val sectionGap: Dp = 22.dp
    val dockHeight: Dp = 64.dp
}

object CORNER_NOOK_FONTS {
    val rounded: FontFamily = FontFamily.SansSerif
    val body: FontFamily = FontFamily.SansSerif
    val mono: FontFamily = FontFamily.Monospace
}

object CornerNookFonts {
    val Rounded: FontFamily get() = CORNER_NOOK_FONTS.rounded
    val Body: FontFamily get() = CORNER_NOOK_FONTS.body
    val Mono: FontFamily get() = CORNER_NOOK_FONTS.mono
}

val LocalCornerNookPalette = staticCompositionLocalOf { CORNER_NOOK_COLORS.light }
val LocalCornerNookIsDark = staticCompositionLocalOf { false }
val LocalAppDesignStyle = staticCompositionLocalOf { AppDesignStyle.CornerNook }

/**
 * Semantic theme accessor. Automatically returns the active design style's Light/Dark tokens.
 */
object CN {
    val colors: CornerNookPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalCornerNookPalette.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalCornerNookIsDark.current

    val style: AppDesignStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalAppDesignStyle.current

    val canvas: Color @Composable @ReadOnlyComposable get() = colors.canvas
    val surface: Color @Composable @ReadOnlyComposable get() = colors.surface
    val well: Color @Composable @ReadOnlyComposable get() = colors.well
    val hairline: Color @Composable @ReadOnlyComposable get() = colors.hairline
    val ink: Color @Composable @ReadOnlyComposable get() = colors.ink
    val inkInverse: Color @Composable @ReadOnlyComposable get() = colors.inkInverse
    val text: Color @Composable @ReadOnlyComposable get() = colors.text
    val secondary: Color @Composable @ReadOnlyComposable get() = colors.secondary
    val tertiary: Color @Composable @ReadOnlyComposable get() = colors.tertiary
    val accent: Color @Composable @ReadOnlyComposable get() = colors.accent
    val accentSoft: Color @Composable @ReadOnlyComposable get() = colors.accentSoft
    val cardInkBg: Color @Composable @ReadOnlyComposable get() = colors.cardInkBg
    val cardInkFg: Color @Composable @ReadOnlyComposable get() = colors.cardInkFg
    val cardInkMuted: Color @Composable @ReadOnlyComposable get() = colors.cardInkMuted
    val dockShadow: Color @Composable @ReadOnlyComposable get() = colors.dockShadow
    val dockShadowElevation: Dp @Composable @ReadOnlyComposable get() = colors.dockShadowElevation

    // Extended tokens
    val spark: Color @Composable @ReadOnlyComposable get() = colors.spark
    val canvasTop: Color @Composable @ReadOnlyComposable get() = colors.canvasTop
    val canvasBottom: Color @Composable @ReadOnlyComposable get() = colors.canvasBottom
    val sunGlow: Color @Composable @ReadOnlyComposable get() = colors.sunGlow
    val ribbonLow: Color @Composable @ReadOnlyComposable get() = colors.ribbonLow
    val ribbonHigh: Color @Composable @ReadOnlyComposable get() = colors.ribbonHigh
    val cardBorder: Color @Composable @ReadOnlyComposable get() = colors.cardBorder
    val cardRadius: Dp @Composable @ReadOnlyComposable get() = colors.cardRadius
    val dockRadius: Dp @Composable @ReadOnlyComposable get() = colors.dockRadius

    val fontRounded: FontFamily get() = CORNER_NOOK_FONTS.rounded
    val fontBody: FontFamily get() = CORNER_NOOK_FONTS.body
    val fontMono: FontFamily get() = CORNER_NOOK_FONTS.mono
}

@Composable
fun CornerNookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    designStyle: AppDesignStyle = AppDesignStyle.CornerNook,
    content: @Composable () -> Unit,
) {
    val palette = paletteFor(designStyle, darkTheme)
    CompositionLocalProvider(
        LocalCornerNookPalette provides palette,
        LocalCornerNookIsDark provides darkTheme,
        LocalAppDesignStyle provides designStyle,
        content = content,
    )
}

/**
 * Deterministic pastel avatar color pair from any name or ID.
 */
fun getAvatarPastel(seed: Any? = null): AvatarPastel {
    val s = seed?.toString() ?: "P"
    var hash = 0
    for (i in s.indices) {
        hash = hash * 31 + s[i].code
    }
    val idx = (abs(hash.toLong()) % AVATAR_PASTELS.size).toInt()
    return AVATAR_PASTELS[idx]
}

/**
 * Extract uppercase initial cleanly (preserving Vietnamese letters).
 */
fun getInitials(name: String?): String {
    val cleaned = name?.trim().orEmpty()
    if (cleaned.isEmpty()) return "?"
    val parts = cleaned.split(Regex("\\s+"))
    if (parts.size == 1) return parts[0].take(1).uppercase()
    return (parts.first().take(1) + parts.last().take(1)).uppercase().take(1)
}
