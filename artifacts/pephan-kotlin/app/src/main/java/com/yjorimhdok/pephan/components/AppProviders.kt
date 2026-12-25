package com.yjorimhdok.pephan.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import com.yjorimhdok.pephan.components.ui.DynamicIslandController
import com.yjorimhdok.pephan.components.ui.DynamicIslandProvider
import com.yjorimhdok.pephan.components.ui.NotificationProvider
import com.yjorimhdok.pephan.components.ui.TourProvider
import com.yjorimhdok.pephan.hooks.AppProvider
import com.yjorimhdok.pephan.hooks.AppStateHolder
import com.yjorimhdok.pephan.hooks.AppThemeMode
import com.yjorimhdok.pephan.hooks.AppThemeProvider
import com.yjorimhdok.pephan.hooks.LamCongProvider
import com.yjorimhdok.pephan.hooks.LamCongStateHolder
import com.yjorimhdok.pephan.hooks.LanguageProvider
import com.yjorimhdok.pephan.hooks.LanguageStateHolder
import com.yjorimhdok.pephan.hooks.LocalDataProvider
import com.yjorimhdok.pephan.hooks.LocalDataStateHolder
import com.yjorimhdok.pephan.hooks.ThemeStateHolder
import com.yjorimhdok.pephan.hooks.UIThemeProvider
import com.yjorimhdok.pephan.hooks.UIThemeStateHolder
import com.yjorimhdok.pephan.lib.LocalDb
import com.yjorimhdok.pephan.lib.SoundEngine
import com.yjorimhdok.pephan.theme.CornerNookTheme
import com.yjorimhdok.pephan.theme.paletteFor

/**
 * Port 1:1 từ: artifacts/pephan/src/components/AppProviders.tsx
 * Gom toàn bộ providers vào một composable duy nhất.
 * Note: Không cần QueryClientProvider vì toàn bộ dữ liệu chạy offline-first qua LocalDb.
 */
@Composable
fun AppProviders(
    prefs: SharedPreferences,
    db: LocalDb,
    sound: SoundEngine? = null,
    onTourDone: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val themeState = remember(prefs) { ThemeStateHolder(prefs) }
    val uiThemeState = remember(prefs) { UIThemeStateHolder(prefs) }
    val languageState = remember(prefs) { LanguageStateHolder(prefs) }
    val localDataState = remember(db) { LocalDataStateHolder(db) }
    val dynamicIsland = remember(sound) { DynamicIslandController(sound) }
    val appState = remember(prefs) { AppStateHolder(prefs) }
    val lamCongState = remember(prefs, appState) { LamCongStateHolder(prefs, appState) }

    LaunchedEffect(appState.workerId, appState.gardenOwnerId, appState.jobType) {
        lamCongState.reload()
    }

    LaunchedEffect(themeState.autoTheme) {
        if (!themeState.autoTheme) return@LaunchedEffect
        while (true) {
            themeState.applyAutoThemeIfEnabled()
            delay(20_000L)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, themeState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                themeState.applyAutoThemeIfEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isDark = themeState.theme == AppThemeMode.Dark
    val designStyle = themeState.designStyle
    val activePalette = remember(designStyle, isDark) { paletteFor(designStyle, isDark) }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity()
            if (activity != null) {
                val window = activity.window
                window.decorView.setBackgroundColor(activePalette.windowBgArgb)
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    AppThemeProvider(state = themeState) {
        CornerNookTheme(darkTheme = isDark, designStyle = designStyle) {
            UIThemeProvider(state = uiThemeState) {
                LanguageProvider(state = languageState) {
                    LocalDataProvider(state = localDataState) {
                        DynamicIslandProvider(controller = dynamicIsland) {
                            NotificationProvider {
                                TourProvider(prefs = prefs, onTourDone = onTourDone) {
                                    AppProvider(state = appState) {
                                        LamCongProvider(state = lamCongState) {
                                            content()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
