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
 * Port 1:1 từ: artifacts/pephan/src/theme/cornerNook.ts
 * (Các giá trị inkInverse, cardInk*, dockShadow lấy đúng từ CSS variables trong src/index.css)
 *
 * Centralized "Corner Nook" Design Tokens
 * Single source of truth mirrored from /DESIGN.md.
 */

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
)

object CORNER_NOOK_COLORS {
    val light = CornerNookPalette(
        canvas = Color(0xFFECEEF2),
        surface = Color(0xFFFFFFFF),
        well = Color(0xFFE1E4EA),
        hairline = Color(0xFFD9DCE3),
        ink = Color(0xFF15171C),
        inkInverse = Color(0xFFFFFFFF),        // --cn-ink-inverse (src/index.css)
        text = Color(0xFF2A2D34),
        secondary = Color(0xFF6A6F7A),
        tertiary = Color(0xFFA3A8B2),
        accent = Color(0xFFFF5533),
        accentSoft = Color(0xFFFFE2DA),
        cardInkBg = Color(0xFF15171C),         // --cn-card-ink-bg (src/index.css)
        cardInkFg = Color(0xFFFFFFFF),         // --cn-card-ink-fg (src/index.css)
        cardInkMuted = Color(0x9EFFFFFF),      // rgba(255, 255, 255, 0.62)
        dockShadow = Color(0x1A15171C),        // rgba(21, 23, 28, 0.10)
        dockShadowElevation = 22.dp,           // 0 10px 22px
    )

    val dark = CornerNookPalette(
        canvas = Color(0xFF0F1114),
        surface = Color(0xFF1B1E23),
        well = Color(0xFF262A31),
        hairline = Color(0xFF2F343C),
        ink = Color(0xFFF3F4F6),
        inkInverse = Color(0xFF0F1114),        // --cn-ink-inverse (src/index.css)
        text = Color(0xFFDFE1E6),
        secondary = Color(0xFF9499A3),
        tertiary = Color(0xFF636872),
        accent = Color(0xFFFF6A4A),
        accentSoft = Color(0xFF47211A),
        cardInkBg = Color(0xFF23272F),         // --cn-card-ink-bg (src/index.css)
        cardInkFg = Color(0xFFF3F4F6),         // --cn-card-ink-fg (src/index.css)
        cardInkMuted = Color(0x9EF3F4F6),      // rgba(243, 244, 246, 0.62)
        dockShadow = Color(0x80000000),        // rgba(0, 0, 0, 0.50)
        dockShadowElevation = 28.dp,           // 0 12px 28px
    )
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

/**
 * Font families mapped from cornerNook.ts:
 * - rounded: 'Nunito', fallback sans-serif
 * - body: 'Be Vietnam Pro', fallback sans-serif
 *
 * (Giữ default SansSerif cho tới khi port resource font .ttf vào res/font/.)
 */
object CORNER_NOOK_FONTS {
    val rounded: FontFamily = FontFamily.SansSerif
    val body: FontFamily = FontFamily.SansSerif
}

object CornerNookFonts {
    val Rounded: FontFamily get() = CORNER_NOOK_FONTS.rounded
    val Body: FontFamily get() = CORNER_NOOK_FONTS.body
}

val LocalCornerNookPalette = staticCompositionLocalOf { CORNER_NOOK_COLORS.light }
val LocalCornerNookIsDark = staticCompositionLocalOf { false }

/**
 * Semantic theme accessor tương đương object `CN` trong cornerNook.ts.
 * Tự động trả về Light hoặc Dark token theo theme hiện tại.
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

    val fontRounded: FontFamily get() = CORNER_NOOK_FONTS.rounded
    val fontBody: FontFamily get() = CORNER_NOOK_FONTS.body
}

@Composable
fun CornerNookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) CORNER_NOOK_COLORS.dark else CORNER_NOOK_COLORS.light
    CompositionLocalProvider(
        LocalCornerNookPalette provides palette,
        LocalCornerNookIsDark provides darkTheme,
        content = content,
    )
}

/**
 * Deterministic pastel avatar color pair from any name or ID.
 * Khớp chính xác phép hash 32-bit `(hash * 31 + s.charCodeAt(i)) | 0` bên JS.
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
 * Giữ nguyên hành vi 1:1 của bản web: `.slice(0, 1)` nên trả về 1 ký tự viết hoa.
 */
fun getInitials(name: String?): String {
    val cleaned = name?.trim().orEmpty()
    if (cleaned.isEmpty()) return "?"
    val parts = cleaned.split(Regex("\\s+"))
    if (parts.size == 1) return parts[0].take(1).uppercase()
    return (parts.first().take(1) + parts.last().take(1)).uppercase().take(1)
}
