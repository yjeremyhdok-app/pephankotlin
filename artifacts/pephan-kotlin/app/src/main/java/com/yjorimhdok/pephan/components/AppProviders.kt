package com.yjorimhdok.pephan.components

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.yjorimhdok.pephan.components.ui.DynamicIslandController
import com.yjorimhdok.pephan.components.ui.DynamicIslandProvider
import com.yjorimhdok.pephan.components.ui.NotificationProvider
import com.yjorimhdok.pephan.components.ui.TourProvider
import com.yjorimhdok.pephan.hooks.AppProvider
import com.yjorimhdok.pephan.hooks.AppStateHolder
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

    AppThemeProvider(state = themeState) {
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
