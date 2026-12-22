package com.yjorimhdok.pephan.hooks

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Port 1:1 từ: artifacts/pephan/src/hooks/use-ui-theme.tsx
 */
enum class OSThemeKey(val raw: String) {
    Ios("ios"),
    ColorOS("coloros"),
    HarmonyOS("harmonyos"),
    OneUI("oneui"),
    HyperOS("hyperos"),
    Funtouch("funtouch"),
    ;

    companion object {
        fun fromRaw(v: String?): OSThemeKey? = entries.find { it.raw == v }
    }
}

data class UIPreset(
    val key: OSThemeKey,
    val brandName: String,
    val deviceBrand: String,
    val osVersion: String,
    val tagline: String,
    val swatch: Color,
    val accentColor: Color,
    val navBg: Color,
    val headerFrom: Color,
    val headerTo: Color,
    val cardRadiusDp: Int,
    val brandLetter: String,
    val brandLetterSecond: String? = null,
)

val OS_THEMES: List<UIPreset> = listOf(
    UIPreset(OSThemeKey.Ios, "Corner Nook", "Mist Grey", "Light", "Airy · Rounded · Monochrome", Color(0xFF15171C), Color(0xFFFF5533), Color(0xFFFFFFFF), Color(0xFF15171C), Color(0xFF15171C), 30, "C"),
    UIPreset(OSThemeKey.ColorOS, "OPPO ColorOS", "Corner Nook", "ColorOS 15", "Cool mist · Borderless white", Color(0xFF15171C), Color(0xFFFF5533), Color(0xFFFFFFFF), Color(0xFF15171C), Color(0xFF15171C), 30, "O"),
    UIPreset(OSThemeKey.HarmonyOS, "Huawei HarmonyOS", "Corner Nook", "HarmonyOS 4", "Cool mist · Borderless white", Color(0xFF15171C), Color(0xFFFF5533), Color(0xFFFFFFFF), Color(0xFF15171C), Color(0xFF15171C), 30, "H"),
    UIPreset(OSThemeKey.OneUI, "Samsung One UI", "Corner Nook", "One UI 7", "Cool mist · Borderless white", Color(0xFF15171C), Color(0xFFFF5533), Color(0xFFFFFFFF), Color(0xFF15171C), Color(0xFF15171C), 30, "S"),
    UIPreset(OSThemeKey.HyperOS, "Xiaomi HyperOS", "Corner Nook", "HyperOS 2", "Cool mist · Borderless white", Color(0xFF15171C), Color(0xFFFF5533), Color(0xFFFFFFFF), Color(0xFF15171C), Color(0xFF15171C), 30, "M", "i"),
    UIPreset(OSThemeKey.Funtouch, "Corner Nook", "Default", "Corner Nook", "Mist grey · White cards · Tomato accent", Color(0xFFFF5533), Color(0xFFFF5533), Color(0xFFFFFFFF), Color(0xFF15171C), Color(0xFF15171C), 30, "C"),
)

private const val UI_THEME_STORAGE_KEY = "pephan_ui_os_theme"

@Stable
class UIThemeStateHolder(private val prefs: SharedPreferences) {
    var osThemeKey: OSThemeKey by mutableStateOf(
        run {
            val saved = OSThemeKey.fromRaw(prefs.getString(UI_THEME_STORAGE_KEY, null))
            if (saved != null) return@run saved
            val legacy = prefs.getString("pephan_ui_accent", null)
            if (legacy == "emerald") OSThemeKey.ColorOS else OSThemeKey.Funtouch
        },
    )
        private set

    val preset: UIPreset
        get() = OS_THEMES.find { it.key == osThemeKey } ?: OS_THEMES.last()

    fun setOSThemeKey(key: OSThemeKey) {
        osThemeKey = key
        prefs.edit().putString(UI_THEME_STORAGE_KEY, key.raw).apply()
    }
}

val LocalUITheme = staticCompositionLocalOf<UIThemeStateHolder> {
    error("useUITheme must be used inside UIThemeProvider")
}

@Composable
fun UIThemeProvider(
    state: UIThemeStateHolder,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalUITheme provides state, content = content)
}

@Composable
fun useUITheme(): UIThemeStateHolder = LocalUITheme.current
