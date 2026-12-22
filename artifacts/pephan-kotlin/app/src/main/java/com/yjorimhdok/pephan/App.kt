package com.yjorimhdok.pephan

import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.yjorimhdok.pephan.components.AppProviders
import com.yjorimhdok.pephan.components.CameraDocCaptureController
import com.yjorimhdok.pephan.components.CameraDocCapturePreview
import com.yjorimhdok.pephan.components.CameraQrScannerPreview
import com.yjorimhdok.pephan.components.IntroScreen
import com.yjorimhdok.pephan.components.QrDataSyncModal
import com.yjorimhdok.pephan.components.SplashScreen
import com.yjorimhdok.pephan.components.generateQrBitmap
import com.yjorimhdok.pephan.components.rememberDocImagePicker
import com.yjorimhdok.pephan.components.rememberQrImagePicker
import com.yjorimhdok.pephan.components.layout.MobileLayout
import com.yjorimhdok.pephan.components.ui.AuroraBackground
import com.yjorimhdok.pephan.components.ui.useDynamicIsland
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.LocalDb
import com.yjorimhdok.pephan.lib.ParseBackupResult
import com.yjorimhdok.pephan.lib.PrintPreviewHost
import com.yjorimhdok.pephan.lib.SoundEngine
import com.yjorimhdok.pephan.lib.hasSeenIntro
import com.yjorimhdok.pephan.pages.AboutPage
import com.yjorimhdok.pephan.pages.AdvancesPage
import com.yjorimhdok.pephan.pages.AppSettingsPage
import com.yjorimhdok.pephan.pages.HistoryPage
import com.yjorimhdok.pephan.pages.JobSelection
import com.yjorimhdok.pephan.pages.LanguageSelection
import com.yjorimhdok.pephan.pages.LoginPage
import com.yjorimhdok.pephan.pages.MenuPage
import com.yjorimhdok.pephan.pages.NotFound
import com.yjorimhdok.pephan.pages.PrintPage
import com.yjorimhdok.pephan.pages.ScanCaptureMode
import com.yjorimhdok.pephan.pages.ScanAiMethod
import com.yjorimhdok.pephan.pages.ScanPage
import com.yjorimhdok.pephan.pages.SearchPage
import com.yjorimhdok.pephan.pages.SettingsPage
import com.yjorimhdok.pephan.pages.TodayPage
import com.yjorimhdok.pephan.pages.TotalsPage
import com.yjorimhdok.pephan.pages.TranslationAdminPage

/**
 * Port 1:1 từ: artifacts/pephan/src/App.tsx
 * Giữ nguyên luồng Splash → LanguageSelection → IntroScreen → JobSelection → MobileLayout
 * và toàn bộ các màn hình + overlay tìm kiếm + đồng bộ QR + PrintPreviewHost.
 */
@Composable
fun PephanApp(
    prefs: SharedPreferences,
    db: LocalDb,
    sound: SoundEngine,
    onPickProfileAvatar: (() -> Unit)? = null,
    onPickWorkerAvatar: ((workerId: Int, onPicked: (String) -> Unit) -> Unit)? = null,
    onPickOwnerAvatar: ((ownerId: Int, onPicked: (String) -> Unit) -> Unit)? = null,
    onPickBackupFile: ((onResult: (ParseBackupResult?) -> Unit) -> Unit)? = null,
    onPickScanImage: ((mode: ScanCaptureMode, onPicked: (Bitmap?) -> Unit) -> Unit)? = null,
    onScanWithAi: (suspend (method: ScanAiMethod, imageBase64: String, mimeType: String, prompt: String) -> String)? = null,
    onCheckOnline: (suspend () -> Boolean)? = null,
    onToast: ((message: String, isError: Boolean) -> Unit)? = null,
    onSignInWithGoogle: (() -> Unit)? = null,
    onEnterGuestMode: (() -> Unit)? = null,
) {
    var splashDone by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        AppProviders(
            prefs = prefs,
            db = db,
            sound = sound,
        ) {
            AuroraBackground {
                if (!splashDone) {
                    SplashScreen(onDone = { splashDone = true })
                } else {
                    PephanRouter(
                        prefs = prefs,
                        sound = sound,
                        onPickProfileAvatar = onPickProfileAvatar,
                        onPickWorkerAvatar = onPickWorkerAvatar,
                        onPickOwnerAvatar = onPickOwnerAvatar,
                        onPickBackupFile = onPickBackupFile,
                        onPickScanImage = onPickScanImage,
                        onScanWithAi = onScanWithAi,
                        onCheckOnline = onCheckOnline,
                        onToast = onToast,
                        onSignInWithGoogle = onSignInWithGoogle,
                        onEnterGuestMode = onEnterGuestMode,
                    )
                }
            }
        }
        PrintPreviewHost()
    }
}

@Composable
private fun PephanRouter(
    prefs: SharedPreferences,
    sound: SoundEngine,
    onPickProfileAvatar: (() -> Unit)?,
    onPickWorkerAvatar: ((workerId: Int, onPicked: (String) -> Unit) -> Unit)?,
    onPickOwnerAvatar: ((ownerId: Int, onPicked: (String) -> Unit) -> Unit)?,
    onPickBackupFile: ((onResult: (ParseBackupResult?) -> Unit) -> Unit)?,
    onPickScanImage: ((mode: ScanCaptureMode, onPicked: (Bitmap?) -> Unit) -> Unit)?,
    onScanWithAi: (suspend (method: ScanAiMethod, imageBase64: String, mimeType: String, prompt: String) -> String)?,
    onCheckOnline: (suspend () -> Boolean)?,
    onToast: ((message: String, isError: Boolean) -> Unit)?,
    onSignInWithGoogle: (() -> Unit)?,
    onEnterGuestMode: (() -> Unit)?,
) {
    val appState = useAppState()
    val localData = useLocalData()
    val island = useDynamicIsland()

    val backStack = remember { mutableStateListOf("/") }
    val currentRoute = backStack.lastOrNull() ?: "/"

    var langSelected by remember {
        mutableStateOf(prefs.getString(KEYS.langSelected, null) == "true")
    }
    var introDone by remember { mutableStateOf(hasSeenIntro(prefs)) }
    var combineVersion by remember { mutableIntStateOf(0) }
    var calcTypeVersion by remember { mutableIntStateOf(0) }
    var nicknameVersion by remember { mutableIntStateOf(0) }

    val navigate: (String) -> Unit = { rawTarget ->
        val target = if (rawTarget == "/index.html") "/" else rawTarget
        if (target != currentRoute) {
            if (target == "/" || target == "/history" || target == "/totals" || target == "/advances" || target == "/menu") {
                backStack.clear()
                backStack.add(target)
            } else {
                backStack.add(target)
            }
        }
    }

    val goBack: () -> Unit = {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else if (currentRoute != "/") {
            backStack.clear()
            backStack.add("/")
        }
    }

    BackHandler(enabled = backStack.size > 1 || currentRoute != "/") {
        goBack()
    }

    if (!langSelected) {
        LanguageSelection(
            prefs = prefs,
            onSelect = {
                prefs.edit().putString(KEYS.langSelected, "true").apply()
                langSelected = true
            },
        )
        return
    }

    if (!introDone) {
        IntroScreen(
            prefs = prefs,
            onDone = { introDone = true },
        )
        return
    }

    if (appState.jobType.isNullOrEmpty() && currentRoute != "/settings") {
        JobSelection(
            prefs = prefs,
            onNavigate = navigate,
            onBackToLang = {
                prefs.edit().remove(KEYS.langSelected).apply()
                langSelected = false
            },
            onNicknameChanged = { nicknameVersion++ },
        )
        return
    }

    MobileLayout(
        prefs = prefs,
        sound = sound,
        currentRoute = currentRoute,
        onNavigate = navigate,
        onBack = goBack,
        calcTypeVersion = calcTypeVersion,
        onPickProfileAvatar = onPickProfileAvatar,
        searchOverlayContent = { onClose ->
            SearchPage(
                prefs = prefs,
                onNavigate = { dest ->
                    onClose()
                    navigate(dest)
                },
                onClose = onClose,
            )
        },
        qrSyncModalContent = { open, onClose, jobType, calcType, workerId, ownerId ->
            val context = LocalContext.current
            val docCaptureController = remember { CameraDocCaptureController() }
            val pickQrImage = rememberQrImagePicker()
            val pickDocImage = rememberDocImagePicker()
            QrDataSyncModal(
                prefs = prefs,
                sound = sound,
                open = open,
                onClose = onClose,
                jobType = jobType,
                calcType = calcType,
                defaultWorkerId = workerId,
                defaultOwnerId = ownerId,
                onToast = onToast,
                onRecordsChanged = {
                    localData.reloadAll()
                    combineVersion++
                },
                qrBitmapGenerator = { content, sizePx ->
                    generateQrBitmap(content, sizePx)
                },
                qrCameraPreviewContent = { onDecoded ->
                    CameraQrScannerPreview(onDecoded = onDecoded)
                },
                onPickQrImage = pickQrImage,
                docCameraPreviewContent = {
                    CameraDocCapturePreview(controller = docCaptureController)
                },
                onCaptureDocFrame = { onBitmapReady ->
                    docCaptureController.capture(context, onBitmapReady)
                },
                onPickDocImage = pickDocImage,
            )
        },
    ) {
        when (currentRoute) {
            "/", "/index.html" -> TodayPage(
                prefs = prefs,
                sound = sound,
                currentRoute = currentRoute,
                onShowDynamicIsland = { message, durationMs ->
                    island.show(message = message, durationMs = durationMs)
                },
                combineVersion = combineVersion,
            )
            "/history" -> HistoryPage(
                prefs = prefs,
                sound = sound,
                combineChangeTick = combineVersion,
            )
            "/totals" -> TotalsPage(
                prefs = prefs,
                sound = sound,
                currentRoute = currentRoute,
                onDayDeductChanged = { combineVersion++ },
                onRecordsChanged = {
                    localData.reloadAll()
                    combineVersion++
                },
            )
            "/print" -> PrintPage()
            "/advances" -> AdvancesPage(
                prefs = prefs,
                onAdvancesChanged = { combineVersion++ },
            )
            "/search" -> SearchPage(
                prefs = prefs,
                onNavigate = navigate,
            )
            "/settings" -> SettingsPage(
                prefs = prefs,
                onNavigate = navigate,
                onCombineChanged = {
                    combineVersion++
                    calcTypeVersion++
                },
                onPickWorkerAvatar = onPickWorkerAvatar,
                onPickOwnerAvatar = onPickOwnerAvatar,
            )
            "/app-settings" -> AppSettingsPage(
                prefs = prefs,
                onNavigate = navigate,
                onPickBackupFile = onPickBackupFile,
                onDataImported = {
                    localData.reloadAll()
                    combineVersion++
                    calcTypeVersion++
                },
            )
            "/about" -> AboutPage()
            "/menu" -> MenuPage(
                prefs = prefs,
                sound = sound,
                onNavigate = navigate,
                onPickProfileAvatar = onPickProfileAvatar,
                nicknameVersion = nicknameVersion,
            )
            "/scan" -> ScanPage(
                prefs = prefs,
                onNavigate = navigate,
                onPickImage = onPickScanImage,
                onScanWithAi = onScanWithAi,
                onCheckOnline = onCheckOnline,
                onToast = onToast,
            )
            "/login" -> LoginPage(
                onSignInWithGoogle = onSignInWithGoogle ?: {},
                onEnterGuestMode = onEnterGuestMode ?: { navigate("/") },
            )
            "/translation-admin" -> TranslationAdminPage(
                onBack = goBack,
            )
            else -> NotFound()
        }
    }
}
