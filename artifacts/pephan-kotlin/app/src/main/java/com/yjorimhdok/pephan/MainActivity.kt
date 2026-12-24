package com.yjorimhdok.pephan

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import com.yjorimhdok.pephan.hooks.AUTO_THEME_STORAGE_KEY
import com.yjorimhdok.pephan.hooks.AppThemeMode
import com.yjorimhdok.pephan.hooks.THEME_STORAGE_KEY
import com.yjorimhdok.pephan.hooks.computeAutoThemeForTime
import com.yjorimhdok.pephan.lib.AutoFileBackupManager
import com.yjorimhdok.pephan.lib.AvatarStore
import com.yjorimhdok.pephan.lib.GoogleDriveSyncManager
import com.yjorimhdok.pephan.lib.LocalDb
import com.yjorimhdok.pephan.lib.ParseBackupResult
import com.yjorimhdok.pephan.lib.SoundEngine
import com.yjorimhdok.pephan.lib.callGeminiVision
import com.yjorimhdok.pephan.lib.compressBitmapToAvatar
import com.yjorimhdok.pephan.lib.getSavedGeminiApiKey
import com.yjorimhdok.pephan.lib.parseBackupUri
import com.yjorimhdok.pephan.notifications.PephanNotificationScheduler
import com.yjorimhdok.pephan.pages.ScanAiMethod
import com.yjorimhdok.pephan.pages.ScanCaptureMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Entry point Jetpack Compose thay cho Capacitor BridgeActivity.
 * Giữ nguyên chế độ edge-to-edge và đấu nối đầy đủ các callback picker/backup/scan/toast
 * vào [PephanApp].
 */
class MainActivity : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var db: LocalDb
    private lateinit var sound: SoundEngine
    private lateinit var driveSyncManager: GoogleDriveSyncManager
    private lateinit var autoFileBackupManager: AutoFileBackupManager

    private var pendingAvatarPicked: ((String) -> Unit)? = null
    private var pendingBackupResult: ((ParseBackupResult?) -> Unit)? = null
    private var pendingScanPicked: ((Bitmap?) -> Unit)? = null
    private var pendingGoogleSignInDone: (() -> Unit)? = null

    private val autoRotateObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            super.onChange(selfChange)
            applyRotationLockPolicy()
        }
    }

    private val pickProfileAvatarLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            val bitmap = uri?.let { decodeBitmapSafely(it, maxDim = 1024) } ?: return@registerForActivityResult
            val dataUrl = compressBitmapToAvatar(bitmap)
            AvatarStore.setProfileAvatar(prefs, dataUrl)
        }

    private val pickEntityAvatarLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            val callback = pendingAvatarPicked
            pendingAvatarPicked = null
            if (callback == null || uri == null) return@registerForActivityResult
            val bitmap = decodeBitmapSafely(uri, maxDim = 1024) ?: return@registerForActivityResult
            callback(compressBitmapToAvatar(bitmap))
        }

    private val pickBackupFileLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            val callback = pendingBackupResult
            pendingBackupResult = null
            if (callback == null) return@registerForActivityResult
            if (uri == null) {
                callback(null)
                return@registerForActivityResult
            }
            callback(parseBackupUri(this, prefs, uri))
        }

    private val createAutoBackupFileLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
            if (uri == null) return@registerForActivityResult
            autoFileBackupManager.linkFile(uri, backupImmediately = true) { ok, msg ->
                Toast.makeText(this, msg, if (ok) Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show()
            }
        }

    private val openAutoBackupFileLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri == null) return@registerForActivityResult
            autoFileBackupManager.linkFile(uri, backupImmediately = false) { ok, msg ->
                Toast.makeText(this, msg, if (ok) Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show()
            }
        }

    private val pickScanGalleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            val callback = pendingScanPicked
            pendingScanPicked = null
            if (callback == null) return@registerForActivityResult
            val bitmap = uri?.let { decodeBitmapSafely(it, maxDim = 2048) }
            callback(bitmap)
        }

    private val captureScanCameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
            val callback = pendingScanPicked
            pendingScanPicked = null
            callback?.invoke(bitmap)
        }

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            // Re-ensure reminder & auto-absent alarms once user responds to notification prompt
            PephanNotificationScheduler.initialize(applicationContext)
        }

    private val requestScanCameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted: Boolean ->
            if (granted) {
                captureScanCameraLauncher.launch(null)
            } else {
                val callback = pendingScanPicked
                pendingScanPicked = null
                Toast.makeText(this, "Chưa cấp quyền camera", Toast.LENGTH_LONG).show()
                callback?.invoke(null)
            }
        }

    private val googleSignInLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val onDone = pendingGoogleSignInDone
            pendingGoogleSignInDone = null
            try {
                val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                val account = task.getResult(ApiException::class.java)
                if (account != null) {
                    driveSyncManager.handleGoogleSignInAccount(account, onCompleted = onDone)
                } else {
                    driveSyncManager.handleSignInError(null)
                }
            } catch (e: ApiException) {
                driveSyncManager.handleSignInError(e)
            } catch (e: Throwable) {
                driveSyncManager.handleSignInError(e)
            }
        }

    private val driveAuthRecoveryLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                driveSyncManager.retryAfterPermissionGranted()
            } else {
                driveSyncManager.clearRecoveryIntent()
                Toast.makeText(this, "Chưa cấp quyền sao lưu Google Drive", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        applyRotationLockPolicy()

        prefs = getSharedPreferences("pephan_prefs", Context.MODE_PRIVATE)
        db = LocalDb(prefs)
        sound = SoundEngine(prefs)
        driveSyncManager = GoogleDriveSyncManager(applicationContext, prefs)
        autoFileBackupManager = AutoFileBackupManager(applicationContext, prefs)
        PephanNotificationScheduler.initialize(applicationContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifGranted) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setupEdgeToEdge()

        setContent {
            PephanApp(
                prefs = prefs,
                db = db,
                sound = sound,
                driveSyncManager = driveSyncManager,
                autoFileBackupManager = autoFileBackupManager,
                onCreateAutoBackupFile = {
                    createAutoBackupFileLauncher.launch("pephan-auto-backup.json")
                },
                onLinkExistingAutoBackupFile = {
                    openAutoBackupFileLauncher.launch(arrayOf("application/json", "*/*"))
                },
                onSignInWithGoogle = {
                    driveSyncManager.setAuthLoading(true)
                    try {
                        val signInClient = driveSyncManager.buildSignInClient()
                        // Sign out silently first so the account chooser always opens cleanly
                        signInClient.signOut().addOnCompleteListener {
                            googleSignInLauncher.launch(signInClient.signInIntent)
                        }
                    } catch (e: Throwable) {
                        driveSyncManager.handleSignInError(e)
                    }
                },
                onLaunchDriveRecovery = { intent ->
                    try {
                        driveAuthRecoveryLauncher.launch(intent)
                    } catch (_: Throwable) {
                        driveSyncManager.clearRecoveryIntent()
                        Toast.makeText(this, "Không mở được màn hình cấp quyền Google Drive", Toast.LENGTH_LONG).show()
                    }
                },
                onPickProfileAvatar = {
                    pickProfileAvatarLauncher.launch("image/*")
                },
                onPickWorkerAvatar = { _, onPicked ->
                    pendingAvatarPicked = onPicked
                    pickEntityAvatarLauncher.launch("image/*")
                },
                onPickOwnerAvatar = { _, onPicked ->
                    pendingAvatarPicked = onPicked
                    pickEntityAvatarLauncher.launch("image/*")
                },
                onPickBackupFile = { onResult ->
                    pendingBackupResult = onResult
                    pickBackupFileLauncher.launch(arrayOf("application/json", "*/*"))
                },
                onPickScanImage = { mode, onPicked ->
                    pendingScanPicked = onPicked
                    when (mode) {
                        ScanCaptureMode.Camera -> {
                            val granted = ContextCompat.checkSelfPermission(
                                this,
                                Manifest.permission.CAMERA,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                captureScanCameraLauncher.launch(null)
                            } else {
                                requestScanCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                        ScanCaptureMode.Gallery -> pickScanGalleryLauncher.launch("image/*")
                    }
                },
                onScanWithAi = { method, imageBase64, mimeType, prompt ->
                    val apiKey = getSavedGeminiApiKey(prefs)
                    if (apiKey.isEmpty()) {
                        throw IllegalStateException("MISSING_API_KEY")
                    }
                    when (method) {
                        ScanAiMethod.Gemini -> callGeminiVision(
                            apiKey = apiKey,
                            imageBase64 = imageBase64,
                            mimeType = mimeType,
                            prompt = prompt,
                        )
                        ScanAiMethod.DeepSeek -> throw IllegalStateException(
                            "Hiện dùng Gemini API đã thiết lập, vui lòng chọn Gemini",
                        )
                    }
                },
                onCheckOnline = {
                    withContext(Dispatchers.IO) { checkOnline() }
                },
                onToast = { message, isError ->
                    Toast.makeText(
                        this,
                        message,
                        if (isError) Toast.LENGTH_LONG else Toast.LENGTH_SHORT,
                    ).show()
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        applyRotationLockPolicy()
        try {
            contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION),
                false,
                autoRotateObserver,
            )
        } catch (_: Throwable) {
        }
        applySystemBarAppearance()
        PephanNotificationScheduler.autoMarkMissedLamCongDays(applicationContext, includeToday = false)
    }

    override fun onPause() {
        try {
            contentResolver.unregisterContentObserver(autoRotateObserver)
        } catch (_: Throwable) {
        }
        super.onPause()
    }

    private fun isSystemAutoRotateEnabled(): Boolean = try {
        Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
    } catch (_: Throwable) {
        false
    }

    private fun applyRotationLockPolicy() {
        requestedOrientation = if (isSystemAutoRotateEnabled()) {
            ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    override fun onDestroy() {
        if (::driveSyncManager.isInitialized) {
            driveSyncManager.destroy()
        }
        if (::autoFileBackupManager.isInitialized) {
            autoFileBackupManager.destroy()
        }
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun setupEdgeToEdge() {
        val isDark = isNightMode()
        val barStyle = if (isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        applySystemBarAppearance()
    }

    private fun applySystemBarAppearance() {
        val isDark = isNightMode()
        window.decorView.setBackgroundColor(Color.parseColor(if (isDark) "#0F1114" else "#ECEEF2"))
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
    }

    private fun isNightMode(): Boolean {
        if (::prefs.isInitialized) {
            if (prefs.getBoolean(AUTO_THEME_STORAGE_KEY, false)) {
                return computeAutoThemeForTime() == AppThemeMode.Dark
            }
            return prefs.getString(THEME_STORAGE_KEY, "light") == "dark"
        }
        val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return nightMode == Configuration.UI_MODE_NIGHT_YES
    }

    private fun checkOnline(): Boolean {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Throwable) {
            false
        }
    }

    private fun decodeBitmapSafely(uri: Uri, maxDim: Int): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        var sampleSize = 1
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        while (largest / sampleSize > maxDim * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    } catch (_: Throwable) {
        null
    }
}
