package com.yjorimhdok.pephan

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.yjorimhdok.pephan.components.AppProviders
import com.yjorimhdok.pephan.components.CameraDocCaptureController
import com.yjorimhdok.pephan.components.CameraDocCapturePreview
import com.yjorimhdok.pephan.components.CameraQrScannerPreview
import com.yjorimhdok.pephan.components.DrivePromptDialog
import com.yjorimhdok.pephan.components.IntroScreen
import com.yjorimhdok.pephan.components.LamCongQrSyncModal
import com.yjorimhdok.pephan.components.QrDataSyncModal
import com.yjorimhdok.pephan.components.SeasonalOverlay
import com.yjorimhdok.pephan.components.SplashScreen
import com.yjorimhdok.pephan.components.generateQrBitmap
import com.yjorimhdok.pephan.components.rememberDocImagePicker
import com.yjorimhdok.pephan.components.rememberQrImagePicker
import com.yjorimhdok.pephan.components.layout.MobileLayout
import com.yjorimhdok.pephan.components.ui.AuroraBackground
import com.yjorimhdok.pephan.components.ui.dismissKeyboardOnTap
import com.yjorimhdok.pephan.components.ui.useDynamicIsland
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLamCong
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.AutoFileBackupManager
import com.yjorimhdok.pephan.lib.AutoFileBackupUiState
import com.yjorimhdok.pephan.lib.DriveSyncUiState
import com.yjorimhdok.pephan.lib.GoogleDriveSyncManager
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
import com.yjorimhdok.pephan.theme.CNMotion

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
    driveSyncManager: GoogleDriveSyncManager? = null,
    autoFileBackupManager: AutoFileBackupManager? = null,
    onCreateAutoBackupFile: (() -> Unit)? = null,
    onLinkExistingAutoBackupFile: (() -> Unit)? = null,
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
    onLaunchDriveRecovery: ((Intent) -> Unit)? = null,
) {
    var splashDone by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().dismissKeyboardOnTap()) {
        AppProviders(
            prefs = prefs,
            db = db,
            sound = sound,
        ) {
            AuroraBackground {
                if (!splashDone) {
                    SplashScreen(prefs = prefs, onDone = { splashDone = true })
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        PephanRouter(
                            prefs = prefs,
                            sound = sound,
                            driveSyncManager = driveSyncManager,
                            autoFileBackupManager = autoFileBackupManager,
                            onCreateAutoBackupFile = onCreateAutoBackupFile,
                            onLinkExistingAutoBackupFile = onLinkExistingAutoBackupFile,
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
                            onLaunchDriveRecovery = onLaunchDriveRecovery,
                        )
                        SeasonalOverlay(isSplash = false, prefs = prefs)
                    }
                }
            }
            PrintPreviewHost()
        }
    }
}

@Composable
private fun PephanRouter(
    prefs: SharedPreferences,
    sound: SoundEngine,
    driveSyncManager: GoogleDriveSyncManager?,
    autoFileBackupManager: AutoFileBackupManager?,
    onCreateAutoBackupFile: (() -> Unit)?,
    onLinkExistingAutoBackupFile: (() -> Unit)?,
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
    onLaunchDriveRecovery: ((Intent) -> Unit)?,
) {
    val appState = useAppState()
    val localData = useLocalData()
    val lamCong = useLamCong()
    val t = useT()
    val island = useDynamicIsland()

    val driveState by (driveSyncManager?.state?.collectAsState() ?: remember { mutableStateOf(DriveSyncUiState(authMode = "guest")) })
    val autoBackupState by (autoFileBackupManager?.state?.collectAsState() ?: remember { mutableStateOf(AutoFileBackupUiState()) })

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

    val reloadAccountData: () -> Unit = {
        localData.reloadAll()
        appState.reloadForUidChanged()
        lamCong.reload()
        combineVersion++
        calcTypeVersion++
        nicknameVersion++
    }

    DisposableEffect(driveSyncManager) {
        driveSyncManager?.setOnDataRestoredCallback {
            reloadAccountData()
        }
        onDispose { }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, prefs) {
        val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key != null && (key.startsWith("pephan_lc_attendance_") || key.startsWith("pephan_hai_ngay_attendance_"))) {
                lamCong.reload()
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                lamCong.reload()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    LaunchedEffect(driveState.recoveryIntent) {
        val intent = driveState.recoveryIntent
        if (intent != null && onLaunchDriveRecovery != null) {
            onLaunchDriveRecovery(intent)
        }
    }

    val handleEnterGuest: () -> Unit = {
        driveSyncManager?.enterGuestMode()
        onEnterGuestMode?.invoke()
        if (currentRoute == "/login") navigate("/")
    }

    val handleGoogleSignIn: () -> Unit = {
        driveSyncManager?.clearAuthError()
        onSignInWithGoogle?.invoke()
    }

    // Automatically return to main flow once signed in from /login route
    LaunchedEffect(driveState.isSignedIn, currentRoute) {
        if (driveState.isSignedIn && currentRoute == "/login") {
            navigate("/")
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

    // Login screen hidden: always operate directly in local mode with automatic Google Drive backup
    LaunchedEffect(driveState.hasChosenAuth) {
        if (driveSyncManager != null && !driveState.hasChosenAuth) {
            driveSyncManager.enterGuestMode()
        }
    }

    driveState.pendingPrompt?.let { prompt ->
        DrivePromptDialog(
            prompt = prompt,
            onConfirmRestore = {
                driveSyncManager?.confirmRestoreFromPending { ok, msg ->
                    onToast?.invoke(msg, !ok)
                }
            },
            onConfirmMigrateGuest = {
                driveSyncManager?.confirmMigrateGuestData { ok, msg ->
                    onToast?.invoke(msg, !ok)
                }
            },
            onDismiss = {
                driveSyncManager?.dismissPendingPrompt(uploadLocalAfterDismiss = false)
            },
        )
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
        lamCongQrSyncModalContent = { open, onClose, workerId, ownerId ->
            LamCongQrSyncModal(
                open = open,
                prefs = prefs,
                localData = localData,
                workers = localData.workers,
                gardenOwners = localData.gardenOwners,
                currentWorkerId = workerId,
                currentOwnerId = ownerId,
                adminSalary = lamCong.adminSalary,
                overtimeRate = lamCong.overtimeRate,
                onClose = onClose,
                onImported = { lamCong.reload() },
                onShowToast = { msg -> onToast?.invoke(msg, false) },
                t = t,
            )
        },
    ) {
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = {
                val enter = fadeIn(tween(260, easing = CNMotion.EaseOutExpo)) +
                    slideInVertically(tween(280, easing = CNMotion.EaseOutExpo)) { (it * 0.025f).toInt() } +
                    scaleIn(tween(280, easing = CNMotion.EaseOutExpo), initialScale = 0.988f)
                val exit = fadeOut(tween(150, easing = CNMotion.EaseOutSoft)) +
                    scaleOut(tween(150, easing = CNMotion.EaseOutSoft), targetScale = 0.992f)
                (enter togetherWith exit).using(SizeTransform(clip = false))
            },
            label = "app_route_transition",
        ) { route ->
        when (route) {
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
            "/app-settings", "/login" -> AppSettingsPage(
                prefs = prefs,
                onNavigate = navigate,
                onPickBackupFile = onPickBackupFile,
                onDataImported = {
                    localData.reloadAll()
                    lamCong.reload()
                    combineVersion++
                    calcTypeVersion++
                },
                autoBackupState = autoBackupState,
                onCreateAutoBackupFile = onCreateAutoBackupFile,
                onLinkExistingAutoBackupFile = onLinkExistingAutoBackupFile,
                onToggleAutoFileSync = { enabled -> autoFileBackupManager?.setAutoSyncEnabled(enabled) },
                onAutoFileBackupNow = {
                    autoFileBackupManager?.backupNow { ok, msg ->
                        onToast?.invoke(msg, !ok)
                    }
                },
                onParseAutoBackupFile = { onResult ->
                    autoFileBackupManager?.parseLinkedFile(onResult)
                },
                onUnlinkAutoBackupFile = {
                    autoFileBackupManager?.unlinkFile()
                    onToast?.invoke("Đã ngắt liên kết file sao lưu", false)
                },
                driveState = driveState,
                onSignInWithGoogle = handleGoogleSignIn,
                onToggleAutoBackup = { enabled -> driveSyncManager?.setAutoBackupEnabled(enabled) },
                onBackupNow = {
                    driveSyncManager?.triggerManualBackup { ok, msg ->
                        onToast?.invoke(msg, !ok)
                    }
                },
                onRestoreFromDrive = {
                    driveSyncManager?.triggerManualRestoreCheck { ok, msg ->
                        onToast?.invoke(msg, !ok)
                    }
                },
                onSignOut = { backupFirst ->
                    driveSyncManager?.signOut(backupBeforeSignOut = backupFirst) {
                        backStack.clear()
                        backStack.add("/")
                    }
                },
            )
            "/about" -> AboutPage()
            "/menu" -> MenuPage(
                prefs = prefs,
                sound = sound,
                onNavigate = navigate,
                onPickProfileAvatar = onPickProfileAvatar,
                nicknameVersion = nicknameVersion,
                driveState = driveState,
                autoBackupState = autoBackupState,
            )
            "/scan" -> ScanPage(
                prefs = prefs,
                onNavigate = navigate,
                onPickImage = onPickScanImage,
                onScanWithAi = onScanWithAi,
                onCheckOnline = onCheckOnline,
                onToast = onToast,
            )
            "/translation-admin" -> TranslationAdminPage(
                onBack = goBack,
            )
            else -> NotFound()
        }
        }
    }
}
