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
 * Supports 4 complete visual design languages (each with full Light & Dark palettes):
 * - Corner Nook (default monochrome mist grey + Tomato)
 * - Ribbon Relief (chalk + morning sky wash + pine ink + amber-to-poppy topographic ribbon)
 * - Airmail Perf (ice-blue sky + perforated white stamps + navy ink + ultramarine + vermilion)
 * - iOS Liquid Glass (luminous mesh sky + translucent frosted glass + specular rims + System Blue)
 */

enum class AppDesignStyle(val raw: String) {
    CornerNook("corner_nook"),
    RibbonRelief("ribbon_relief"),
    AirmailPerf("airmail_perf"),
    IosGlass("ios_glass"),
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
    // Extended design-system tokens
    val spark: Color = accent,
    val canvasTop: Color = canvas,
    val canvasBottom: Color = canvas,
    val sunGlow: Color = Color.Transparent,
    val orbSecondary: Color = Color.Transparent,
    val orbTertiary: Color = Color.Transparent,
    val ribbonLow: Color = accent,
    val ribbonHigh: Color = accent,
    val cardBorder: Color = Color.Transparent,
    val rimTop: Color = Color.Transparent,
    val rimBottom: Color = Color.Transparent,
    val glassSheen: Color = Color.Transparent,
    val cardRadius: Dp = 30.dp,
    val pillRadius: Dp = 24.dp,
    val buttonRadius: Dp = 999.dp,
    val sheetRadius: Dp = 30.dp,
    val dialogRadius: Dp = 30.dp,
    val dockRadius: Dp = 999.dp,
    val borderWidth: Dp = 0.dp,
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
        pillRadius = 24.dp,
        buttonRadius = 999.dp,
        sheetRadius = 30.dp,
        dialogRadius = 30.dp,
        dockRadius = 999.dp,
        borderWidth = 0.dp,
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
        pillRadius = 24.dp,
        buttonRadius = 999.dp,
        sheetRadius = 30.dp,
        dialogRadius = 30.dp,
        dockRadius = 999.dp,
        borderWidth = 0.dp,
        windowBgArgb = 0xFF0F1114.toInt(),
    )
}

/** Ribbon Relief tokens — topographic outdoor instrument aesthetic */
object RIBBON_RELIEF_COLORS {
    val light = CornerNookPalette(
        canvas = Color(0xFFF4F5EF),
        surface = Color(0xFFFFFFFF),
        well = Color(0xFFE7ECE4),
        hairline = Color(0xFFD5DDD4),
        ink = Color(0xFF0E2A26),
        inkInverse = Color(0xFFFFFFFF),
        text = Color(0xFF1B3A35),
        secondary = Color(0xFF536968),
        tertiary = Color(0xFF90A2A0),
        accent = Color(0xFFFF4A26),
        accentSoft = Color(0xFFFFE5DD),
        cardInkBg = Color(0xFF0E2A26),
        cardInkFg = Color(0xFFF4F5EF),
        cardInkMuted = Color(0xB3F4F5EF),
        dockShadow = Color(0x2612356B),        // blue-tinted shadow #12356B
        dockShadowElevation = 18.dp,
        spark = Color(0xFFFF4A26),
        canvasTop = Color(0xFFB5DCF5),         // crisp morning sky wash
        canvasBottom = Color(0xFFF4F5EF),      // warm chalk canvas
        sunGlow = Color(0xD9FFF2C7),           // warm cream sun bloom
        orbSecondary = Color(0x241E7F57),      // faint sage horizon glow
        ribbonLow = Color(0xFFFFB534),         // amber valley
        ribbonHigh = Color(0xFFFF4A26),        // poppy summit
        cardBorder = Color(0xFFD4DDD3),
        rimTop = Color(0xFFFFFFFF),
        rimBottom = Color(0xFFCBD6CC),
        glassSheen = Color(0x40FFFFFF),
        cardRadius = 24.dp,
        pillRadius = 18.dp,
        buttonRadius = 999.dp,
        sheetRadius = 28.dp,
        dialogRadius = 26.dp,
        dockRadius = 999.dp,
        borderWidth = 1.dp,
        windowBgArgb = 0xFFB5DCF5.toInt(),
    )

    val dark = CornerNookPalette(
        canvas = Color(0xFF0A1412),
        surface = Color(0xFF13221E),
        well = Color(0xFF1C2E29),
        hairline = Color(0xFF283D37),
        ink = Color(0xFFEEF3EC),
        inkInverse = Color(0xFF0A1412),
        text = Color(0xFFD4E0D9),
        secondary = Color(0xFF98ACA8),
        tertiary = Color(0xFF607470),
        accent = Color(0xFFFF5C3A),
        accentSoft = Color(0xFF3E2019),
        cardInkBg = Color(0xFF19302A),
        cardInkFg = Color(0xFFEEF3EC),
        cardInkMuted = Color(0xB3EEF3EC),
        dockShadow = Color(0x99000000),
        dockShadowElevation = 24.dp,
        spark = Color(0xFFFF5C3A),
        canvasTop = Color(0xFF0F2D3D),         // deep alpine dusk wash
        canvasBottom = Color(0xFF0A1412),
        sunGlow = Color(0x6658431B),           // warm dusk horizon glow
        orbSecondary = Color(0x281E7F57),
        ribbonLow = Color(0xFFFFC04D),
        ribbonHigh = Color(0xFFFF5C3A),
        cardBorder = Color(0xFF2A403A),
        rimTop = Color(0xFF3B574F),
        rimBottom = Color(0xFF162722),
        glassSheen = Color(0x18FFFFFF),
        cardRadius = 24.dp,
        pillRadius = 18.dp,
        buttonRadius = 999.dp,
        sheetRadius = 28.dp,
        dialogRadius = 26.dp,
        dockRadius = 999.dp,
        borderWidth = 1.dp,
        windowBgArgb = 0xFF0F2D3D.toInt(),
    )

    val rideLow = Color(0xFF62CDF2)
    val rideHigh = Color(0xFF2456E0)
    val hikeLow = Color(0xFFC9DB4A)
    val hikeHigh = Color(0xFF1E7F57)
}

/** Airmail Perf tokens — vintage postage stamp / Swiss editorial airmail aesthetic */
object AIRMAIL_PERF_COLORS {
    val light = CornerNookPalette(
        canvas = Color(0xFFE4EEFC),
        surface = Color(0xFFFFFFFF),
        well = Color(0xFFD9E4F9),
        hairline = Color(0xFFC3D2F0),          // crisp perforation blue
        ink = Color(0xFF0D1440),               // deep navy ink
        inkInverse = Color(0xFFFFFFFF),
        text = Color(0xFF192258),
        secondary = Color(0xFF606B94),
        tertiary = Color(0xFF8F9BC0),
        accent = Color(0xFF1F3BFF),            // ultramarine primary action & stamp
        accentSoft = Color(0xFFE1E7FF),        // soft ultramarine wash
        cardInkBg = Color(0xFF0D1440),
        cardInkFg = Color(0xFFFDFEFF),
        cardInkMuted = Color(0xB3FDFEFF),
        dockShadow = Color(0x2B0D1440),
        dockShadowElevation = 20.dp,
        spark = Color(0xFFFF4B2B),             // vermilion airmail spark
        canvasTop = Color(0xFFD0E1FA),
        canvasBottom = Color(0xFFF6F9FF),
        sunGlow = Color(0xCCFFFFFF),           // soft white sky glow
        orbSecondary = Color(0x181F3BFF),
        ribbonLow = Color(0xFF5670FF),
        ribbonHigh = Color(0xFF1F3BFF),
        cardBorder = Color(0xFFC3D2F0),
        rimTop = Color(0xFFFFFFFF),
        rimBottom = Color(0xFFB3C5EB),
        glassSheen = Color(0x33FFFFFF),
        cardRadius = 18.dp,
        pillRadius = 14.dp,
        buttonRadius = 14.dp,                  // distinctive rounded-square stamp button
        sheetRadius = 22.dp,
        dialogRadius = 20.dp,
        dockRadius = 24.dp,
        borderWidth = 1.dp,
        windowBgArgb = 0xFFD0E1FA.toInt(),
    )

    val dark = CornerNookPalette(
        canvas = Color(0xFF0A0F2E),
        surface = Color(0xFF151C48),
        well = Color(0xFF1F2861),
        hairline = Color(0xFF2B3675),          // dark perforation
        ink = Color(0xFFF1F4FF),
        inkInverse = Color(0xFF0A0F2E),
        text = Color(0xFFD6DEFA),
        secondary = Color(0xFF94A0CA),
        tertiary = Color(0xFF5F6C99),
        accent = Color(0xFF6B81FF),            // luminous ultramarine for dark mode
        accentSoft = Color(0xFF24327A),
        cardInkBg = Color(0xFF1B245C),
        cardInkFg = Color(0xFFF1F4FF),
        cardInkMuted = Color(0xB3F1F4FF),
        dockShadow = Color(0x99000000),
        dockShadowElevation = 24.dp,
        spark = Color(0xFFFF684A),             // vermilion spark
        canvasTop = Color(0xFF060A21),
        canvasBottom = Color(0xFF111842),
        sunGlow = Color(0x338FA2FF),
        orbSecondary = Color(0x22FF4B2B),
        ribbonLow = Color(0xFF4254CC),
        ribbonHigh = Color(0xFF6B81FF),
        cardBorder = Color(0xFF2E3A7E),
        rimTop = Color(0xFF4353A3),
        rimBottom = Color(0xFF192154),
        glassSheen = Color(0x18FFFFFF),
        cardRadius = 18.dp,
        pillRadius = 14.dp,
        buttonRadius = 14.dp,
        sheetRadius = 22.dp,
        dialogRadius = 20.dp,
        dockRadius = 24.dp,
        borderWidth = 1.dp,
        windowBgArgb = 0xFF060A21.toInt(),
    )

    val vermilion = Color(0xFFFF4B2B)
    val ultramarine = Color(0xFF1F3BFF)
    val paper = Color(0xFFFDFEFF)
}

/** iOS Liquid Glass tokens — authentic iOS 26 Tahoe translucent glass & SF aesthetic */
object IOS_GLASS_COLORS {
    val light = CornerNookPalette(
        canvas = Color(0xFFEEF2F9),
        surface = Color(0xCCFFFFFF),           // translucent frosted white glass
        well = Color(0x99E5EAF5),              // cool translucent well
        hairline = Color(0x668E95A5),          // crisp subtle iOS separator
        ink = Color(0xFF000000),               // true iOS primary label
        inkInverse = Color(0xFFFFFFFF),
        text = Color(0xFF1C1C1E),
        secondary = Color(0xFF6C6C72),         // iOS secondary label
        tertiary = Color(0xFF98989F),          // iOS tertiary label
        accent = Color(0xFF007AFF),            // true iOS System Blue
        accentSoft = Color(0x26007AFF),        // translucent blue tint
        cardInkBg = Color(0xFF0D2357),         // deep luminous sapphire hero
        cardInkFg = Color(0xFFFFFFFF),
        cardInkMuted = Color(0xB8FFFFFF),
        dockShadow = Color(0x241B2B4E),
        dockShadowElevation = 24.dp,
        spark = Color(0xFFFF3B30),             // true iOS System Red
        canvasTop = Color(0xFFD8E6FF),         // cool luminous iOS sky
        canvasBottom = Color(0xFFF5F2FA),      // soft pearl tint
        sunGlow = Color(0xC0C4ECFF),           // cyan atmospheric orb
        orbSecondary = Color(0x99FFDDF2),      // delicate rose pearl orb
        orbTertiary = Color(0x88D7D4FF),       // subtle periwinkle orb
        ribbonLow = Color(0xFF32ADE6),         // iOS System Cyan
        ribbonHigh = Color(0xFF007AFF),        // iOS System Blue
        cardBorder = Color(0xCCFFFFFF),        // bright glass rim
        rimTop = Color(0xF5FFFFFF),            // top specular glass edge
        rimBottom = Color(0x428CA0C4),         // subtle bottom refraction edge
        glassSheen = Color(0x70FFFFFF),        // glossy top surface sheen
        cardRadius = 24.dp,
        pillRadius = 22.dp,
        buttonRadius = 999.dp,
        sheetRadius = 36.dp,                   // generous iOS sheet curve
        dialogRadius = 28.dp,
        dockRadius = 999.dp,                   // iconic iOS Liquid Glass pill
        borderWidth = 1.dp,
        windowBgArgb = 0xFFD8E6FF.toInt(),
    )

    val dark = CornerNookPalette(
        canvas = Color(0xFF000000),            // pure OLED iOS background
        surface = Color(0xBD1C1C22),           // smoked translucent glass
        well = Color(0xB32C2C33),
        hairline = Color(0x52FFFFFF),
        ink = Color(0xFFFFFFFF),
        inkInverse = Color(0xFF000000),
        text = Color(0xFFF2F2F7),
        secondary = Color(0xFF98989F),
        tertiary = Color(0xFF63636A),
        accent = Color(0xFF0A84FF),            // true iOS Dark System Blue
        accentSoft = Color(0x330A84FF),
        cardInkBg = Color(0xFF10244D),         // deep obsidian sapphire glass
        cardInkFg = Color(0xFFFFFFFF),
        cardInkMuted = Color(0xB8FFFFFF),
        dockShadow = Color(0xB3000000),
        dockShadowElevation = 28.dp,
        spark = Color(0xFFFF453A),             // true iOS Dark System Red
        canvasTop = Color(0xFF050B1F),         // deep midnight sapphire
        canvasBottom = Color(0xFF05050A),
        sunGlow = Color(0x550A4DA8),           // glowing sapphire orb
        orbSecondary = Color(0x454A1C6E),      // subtle deep violet orb
        orbTertiary = Color(0x380A6B78),       // deep cyan orb
        ribbonLow = Color(0xFF64D2FF),         // iOS Dark Cyan
        ribbonHigh = Color(0xFF0A84FF),        // iOS Dark Blue
        cardBorder = Color(0x2EFFFFFF),        // crisp smoked glass rim
        rimTop = Color(0x4DFFFFFF),            // top specular edge
        rimBottom = Color(0x14FFFFFF),         // bottom subtle rim
        glassSheen = Color(0x26FFFFFF),
        cardRadius = 24.dp,
        pillRadius = 22.dp,
        buttonRadius = 999.dp,
        sheetRadius = 36.dp,
        dialogRadius = 28.dp,
        dockRadius = 999.dp,
        borderWidth = 0.85.dp,
        windowBgArgb = 0xFF000000.toInt(),
    )

    val systemBlue = Color(0xFF007AFF)
    val systemCyan = Color(0xFF32ADE6)
    val systemIndigo = Color(0xFF5856D6)
    val systemMint = Color(0xFF00C7BE)
    val systemRed = Color(0xFFFF3B30)
}

fun paletteFor(style: AppDesignStyle, darkTheme: Boolean): CornerNookPalette = when (style) {
    AppDesignStyle.CornerNook -> if (darkTheme) CORNER_NOOK_COLORS.dark else CORNER_NOOK_COLORS.light
    AppDesignStyle.RibbonRelief -> if (darkTheme) RIBBON_RELIEF_COLORS.dark else RIBBON_RELIEF_COLORS.light
    AppDesignStyle.AirmailPerf -> if (darkTheme) AIRMAIL_PERF_COLORS.dark else AIRMAIL_PERF_COLORS.light
    AppDesignStyle.IosGlass -> if (darkTheme) IOS_GLASS_COLORS.dark else IOS_GLASS_COLORS.light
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

    val isIos: Boolean @Composable @ReadOnlyComposable get() = style == AppDesignStyle.IosGlass
    val isRelief: Boolean @Composable @ReadOnlyComposable get() = style == AppDesignStyle.RibbonRelief
    val isStamp: Boolean @Composable @ReadOnlyComposable get() = style == AppDesignStyle.AirmailPerf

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
    val orbSecondary: Color @Composable @ReadOnlyComposable get() = colors.orbSecondary
    val orbTertiary: Color @Composable @ReadOnlyComposable get() = colors.orbTertiary
    val ribbonLow: Color @Composable @ReadOnlyComposable get() = colors.ribbonLow
    val ribbonHigh: Color @Composable @ReadOnlyComposable get() = colors.ribbonHigh
    val cardBorder: Color @Composable @ReadOnlyComposable get() = colors.cardBorder
    val rimTop: Color @Composable @ReadOnlyComposable get() = colors.rimTop
    val rimBottom: Color @Composable @ReadOnlyComposable get() = colors.rimBottom
    val glassSheen: Color @Composable @ReadOnlyComposable get() = colors.glassSheen
    val cardRadius: Dp @Composable @ReadOnlyComposable get() = colors.cardRadius
    val pillRadius: Dp @Composable @ReadOnlyComposable get() = colors.pillRadius
    val buttonRadius: Dp @Composable @ReadOnlyComposable get() = colors.buttonRadius
    val sheetRadius: Dp @Composable @ReadOnlyComposable get() = colors.sheetRadius
    val dialogRadius: Dp @Composable @ReadOnlyComposable get() = colors.dialogRadius
    val dockRadius: Dp @Composable @ReadOnlyComposable get() = colors.dockRadius
    val borderWidth: Dp @Composable @ReadOnlyComposable get() = colors.borderWidth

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
