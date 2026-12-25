package com.yjorimhdok.pephan.hooks

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

import com.yjorimhdok.pephan.theme.AppDesignStyle
import java.util.Calendar

/**
 * Port 1:1 từ: artifacts/pephan/src/hooks/use-theme.tsx
 */
enum class AppThemeMode(val raw: String) {
    Light("light"),
    Dark("dark"),
    ;

    companion object {
        fun fromRaw(v: String?): AppThemeMode =
            if (v == "dark") Dark else Light
    }
}

const val THEME_STORAGE_KEY = "pephan_theme"
const val AUTO_THEME_STORAGE_KEY = "pephan_theme_auto"
const val DESIGN_STYLE_STORAGE_KEY = "pephan_design_style"

/**
 * Auto schedule requested by user:
 * - Dark mode ON from 17:30 (inclusive) until 06:00 (exclusive)
 * - Light mode ON from 06:00 (inclusive) until 17:30 (exclusive)
 */
fun computeAutoThemeForTime(calendar: Calendar = Calendar.getInstance()): AppThemeMode {
    val minutesOfDay = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    val darkStart = 17 * 60 + 30 // 17:30
    val darkEnd = 6 * 60         // 06:00
    return if (minutesOfDay >= darkStart || minutesOfDay < darkEnd) {
        AppThemeMode.Dark
    } else {
        AppThemeMode.Light
    }
}

@Stable
class ThemeStateHolder(private val prefs: SharedPreferences) {
    var designStyle: AppDesignStyle by mutableStateOf(
        AppDesignStyle.fromRaw(prefs.getString(DESIGN_STYLE_STORAGE_KEY, AppDesignStyle.CornerNook.raw)),
    )
        private set

    var autoTheme: Boolean by mutableStateOf(
        prefs.getBoolean(AUTO_THEME_STORAGE_KEY, false),
    )
        private set

    var theme: AppThemeMode by mutableStateOf(
        if (prefs.getBoolean(AUTO_THEME_STORAGE_KEY, false)) {
            computeAutoThemeForTime().also { computed ->
                prefs.edit().putString(THEME_STORAGE_KEY, computed.raw).apply()
            }
        } else {
            AppThemeMode.fromRaw(prefs.getString(THEME_STORAGE_KEY, "light"))
        },
    )
        private set

    @JvmName("updateDesignStyle")
    fun setDesignStyle(style: AppDesignStyle) {
        designStyle = style
        prefs.edit().putString(DESIGN_STYLE_STORAGE_KEY, style.raw).apply()
    }

    @JvmName("updateTheme")
    fun setTheme(t: AppThemeMode) {
        theme = t
        val editor = prefs.edit().putString(THEME_STORAGE_KEY, t.raw)
        if (autoTheme) {
            autoTheme = false
            editor.putBoolean(AUTO_THEME_STORAGE_KEY, false)
        }
        editor.apply()
    }

    @JvmName("updateAutoTheme")
    fun setAutoTheme(enabled: Boolean) {
        autoTheme = enabled
        val editor = prefs.edit().putBoolean(AUTO_THEME_STORAGE_KEY, enabled)
        if (enabled) {
            val target = computeAutoThemeForTime()
            theme = target
            editor.putString(THEME_STORAGE_KEY, target.raw)
        }
        editor.apply()
    }

    fun applyAutoThemeIfEnabled() {
        if (!autoTheme) return
        val target = computeAutoThemeForTime()
        if (theme != target) {
            theme = target
            prefs.edit().putString(THEME_STORAGE_KEY, target.raw).apply()
        }
    }

    fun toggleTheme() {
        setTheme(if (theme == AppThemeMode.Light) AppThemeMode.Dark else AppThemeMode.Light)
    }
}

val LocalThemeState = staticCompositionLocalOf<ThemeStateHolder> {
    error("useTheme must be used inside ThemeProvider")
}

@Composable
fun AppThemeProvider(
    state: ThemeStateHolder,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalThemeState provides state, content = content)
}

@Composable
fun useTheme(): ThemeStateHolder = LocalThemeState.current
