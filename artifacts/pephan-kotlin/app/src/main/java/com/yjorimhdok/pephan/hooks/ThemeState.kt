package com.yjorimhdok.pephan.hooks

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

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

private const val THEME_STORAGE_KEY = "pephan_theme"

@Stable
class ThemeStateHolder(private val prefs: SharedPreferences) {
    var theme: AppThemeMode by mutableStateOf(
        AppThemeMode.fromRaw(prefs.getString(THEME_STORAGE_KEY, "light")),
    )
        private set

    @JvmName("updateTheme")
    fun setTheme(t: AppThemeMode) {
        theme = t
        prefs.edit().putString(THEME_STORAGE_KEY, t.raw).apply()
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
