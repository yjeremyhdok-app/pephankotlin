package com.yjorimhdok.pephan.lib

import android.accounts.Account
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
private const val DRIVE_BACKUP_FILE_NAME = "pephan-backup-v1.json"
private const val DRIVE_CLOUD_FORMAT = "pephan-cloud-v1"
private const val AUTO_BACKUP_DEBOUNCE_MS = 4_000L

// Global device/auth preference keys (never overwritten or wiped when switching accounts)
private const val KEY_AUTH_MODE = "pephan_auth_mode"          // "google" | "guest" | ""
private const val KEY_GOOGLE_UID = "pephan_google_uid"
private const val KEY_GOOGLE_EMAIL = "pephan_google_email"
private const val KEY_GOOGLE_NAME = "pephan_google_name"
private const val KEY_GOOGLE_PHOTO = "pephan_google_photo"
private const val KEY_DRIVE_AUTO_BACKUP = "pephan_drive_auto_backup"
private const val KEY_DRIVE_LAST_BACKUP_PREFIX = "pephan_drive_last_backup_"
private const val KEY_LOCAL_UPDATED_PREFIX = "pephan_local_updated_ms_"

private val DEVICE_ONLY_KEYS = setOf(
    "pephan_theme",
    "pephan_language",
    "pephan_lang_selected",
    "pephan_intro_seen_v1",
    "pephan_tour_done",
    "pephan_sound_enabled",
    "pephan_gemini_api_key",
    KEYS.currentUid,
    KEY_AUTH_MODE,
    KEY_GOOGLE_UID,
    KEY_GOOGLE_EMAIL,
    KEY_GOOGLE_NAME,
    KEY_GOOGLE_PHOTO,
    KEY_DRIVE_AUTO_BACKUP,
)

private fun isAccountDataKey(key: String): Boolean {
    if (!key.startsWith("pephan_")) return false
    if (key in DEVICE_ONLY_KEYS) return false
    if (key.startsWith(KEY_DRIVE_LAST_BACKUP_PREFIX)) return false
    if (key.startsWith(KEY_LOCAL_UPDATED_PREFIX)) return false
    if (key.startsWith("pephan_auth_") || key.startsWith("pephan_google_") || key.startsWith("pephan_drive_")) return false
    return true
}

data class GoogleAccountInfo(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String? = null,
)

enum class DriveSyncStatus {
    Idle,
    Syncing,
    Restoring,
    Success,
    Offline,
    Error,
}

data class DriveBackupMeta(
    val fileId: String,
    val updatedAtMs: Long,
    val updatedAtIso: String,
    val workerCount: Int,
    val recordCount: Int,
    val rawJson: String,
)

data class DrivePendingPrompt(
    val type: DrivePromptType,
    val accountEmail: String,
    val cloudMeta: DriveBackupMeta? = null,
    val localWorkerCount: Int = 0,
    val localRecordCount: Int = 0,
    val localUpdatedAtMs: Long = 0L,
)

enum class DrivePromptType {
    /** Signed into an account whose Drive backup is different/newer than local data */
    RestoreCloudBackup,
    /** Signed in from Guest mode with local data and Drive has no backup yet */
    MigrateGuestData,
}

data class DriveSyncUiState(
    val authMode: String = "", // "" | "google" | "guest"
    val account: GoogleAccountInfo? = null,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val autoBackupEnabled: Boolean = true,
    val status: DriveSyncStatus = DriveSyncStatus.Idle,
    val lastBackupAtMs: Long = 0L,
    val lastError: String? = null,
    val pendingPrompt: DrivePendingPrompt? = null,
    val recoveryIntent: Intent? = null,
) {
    val isSignedIn: Boolean get() = authMode == "google" && account != null
    val isGuest: Boolean get() = authMode == "guest"
    val hasChosenAuth: Boolean get() = authMode == "google" || authMode == "guest"
}

private fun hashEmailToUid(email: String): String {
    val normalized = email.trim().lowercase(Locale.US)
    val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
    val hex = buildString {
        for (i in 0 until 8) {
            append(String.format(Locale.US, "%02x", digest[i]))
        }
    }
    return "g_$hex"
}

private fun formatNowIsoUtc(ms: Long = System.currentTimeMillis()): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("UTC")
    return fmt.format(Date(ms))
}

private fun parseIsoToMs(iso: String): Long {
    if (iso.isBlank()) return 0L
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
    )
    for (p in patterns) {
        try {
            val fmt = SimpleDateFormat(p, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val d = fmt.parse(iso)
            if (d != null) return d.time
        } catch (_: Throwable) {
            // Try next pattern
        }
    }
    return 0L
}

private fun accountStorePrefs(context: Context, uid: String): SharedPreferences {
    val safeUid = uid.replace(Regex("[^a-zA-Z0-9_]"), "_").ifBlank { "guest" }
    return context.getSharedPreferences("pephan_acct_$safeUid", Context.MODE_PRIVATE)
}

private fun snapshotCountsFromPrefs(prefs: SharedPreferences): Pair<Int, Int> {
    val workers = try {
        JSONArray(prefs.getString(KEYS.dbWorkers, "[]") ?: "[]").length()
    } catch (_: Throwable) {
        0
    }
    val records = try {
        JSONArray(prefs.getString(KEYS.dbRecords, "[]") ?: "[]").length()
    } catch (_: Throwable) {
        0
    }
    return workers to records
}

private fun hasAnyAccountData(prefs: SharedPreferences): Boolean {
    val (workers, records) = snapshotCountsFromPrefs(prefs)
    if (workers > 0 || records > 0) return true
    val gardens = try {
        JSONArray(prefs.getString(KEYS.dbGardens, "[]") ?: "[]").length()
    } catch (_: Throwable) {
        0
    }
    if (gardens > 0) return true
    for ((k, v) in prefs.all) {
        if (!isAccountDataKey(k) || v == null) continue
        if (k.startsWith("pephan_lc_attendance_") || k.startsWith("pephan_hai_ngay_attendance_") || k.startsWith("pephan_advances_")) {
            val s = v.toString()
            if (s.isNotBlank() && s != "{}" && s != "[]") return true
        }
    }
    return false
}

/** Saves all current account-data keys from [mainPrefs] into the isolated store for [uid]. */
private fun saveSnapshotToStore(context: Context, mainPrefs: SharedPreferences, uid: String) {
    val store = accountStorePrefs(context, uid)
    val ed = store.edit().clear()
    for ((k, v) in mainPrefs.all) {
        if (!isAccountDataKey(k) || v == null) continue
        putAnyPref(ed, k, v)
    }
    ed.apply()
}

/** Clears all account-data keys from [mainPrefs] (preserving theme/language/API key/auth). */
private fun clearActiveAccountKeys(mainPrefs: SharedPreferences) {
    val ed = mainPrefs.edit()
    for (k in mainPrefs.all.keys) {
        if (isAccountDataKey(k)) {
            ed.remove(k)
        }
    }
    ed.apply()
}

/** Loads the isolated snapshot for [uid] into [mainPrefs] (replaces active account data keys). */
private fun loadSnapshotIntoMain(context: Context, mainPrefs: SharedPreferences, uid: String) {
    val store = accountStorePrefs(context, uid)
    val ed = mainPrefs.edit()
    for (k in mainPrefs.all.keys) {
        if (isAccountDataKey(k)) {
            ed.remove(k)
        }
    }
    for ((k, v) in store.all) {
        if (!isAccountDataKey(k) || v == null) continue
        putAnyPref(ed, k, v)
    }
    ed.putString(KEYS.currentUid, uid)
    ed.apply()
    setGlobalUserId(uid)
}

private fun putAnyPref(editor: SharedPreferences.Editor, key: String, value: Any) {
    when (value) {
        is String -> editor.putString(key, value)
        is Boolean -> editor.putBoolean(key, value)
        is Int -> editor.putInt(key, value)
        is Long -> editor.putLong(key, value)
        is Float -> editor.putFloat(key, value)
        is Set<*> -> @Suppress("UNCHECKED_CAST") editor.putStringSet(key, value.filterIsInstance<String>().toSet())
    }
}

private fun exportAccountCloudJson(mainPrefs: SharedPreferences, uid: String, updatedAtMs: Long): String {
    val prefsObj = JSONObject()
    for ((k, v) in mainPrefs.all) {
        if (!isAccountDataKey(k) || v == null) continue
        val entry = JSONObject()
        when (v) {
            is String -> entry.put("t", "s").put("v", v)
            is Boolean -> entry.put("t", "b").put("v", v)
            is Int -> entry.put("t", "i").put("v", v)
            is Long -> entry.put("t", "l").put("v", v)
            is Float -> entry.put("t", "f").put("v", v.toDouble())
            else -> continue
        }
        prefsObj.put(k, entry)
    }
    val (workerCount, recordCount) = snapshotCountsFromPrefs(mainPrefs)
    return JSONObject()
        .put("appName", "PEPHAN")
        .put("format", DRIVE_CLOUD_FORMAT)
        .put("accountKey", uid)
        .put("updatedAtMs", updatedAtMs)
        .put("updatedAt", formatNowIsoUtc(updatedAtMs))
        .put("workerCount", workerCount)
        .put("recordCount", recordCount)
        .put("prefs", prefsObj)
        .toString()
}

private fun parseDriveBackupMeta(fileId: String, modifiedTimeIso: String, rawJson: String): DriveBackupMeta? {
    return try {
        val obj = JSONObject(rawJson)
        if (obj.optString("appName") != "PEPHAN") return null
        val prefsObj = obj.optJSONObject("prefs")
        val dataObj = obj.optJSONObject("data")
        if (prefsObj == null && dataObj == null) return null

        val tsMs = obj.optLong("updatedAtMs", 0L).takeIf { it > 0L }
            ?: parseIsoToMs(obj.optString("updatedAt").ifBlank { modifiedTimeIso })
        val workers = obj.optInt("workerCount", -1).takeIf { it >= 0 }
            ?: try {
                val rawW = prefsObj?.optJSONObject(KEYS.dbWorkers)?.optString("v")
                if (rawW != null) JSONArray(rawW).length()
                else dataObj?.optJSONArray("workers")?.length() ?: 0
            } catch (_: Throwable) {
                0
            }
        val records = obj.optInt("recordCount", -1).takeIf { it >= 0 }
            ?: try {
                val rawR = prefsObj?.optJSONObject(KEYS.dbRecords)?.optString("v")
                if (rawR != null) JSONArray(rawR).length()
                else dataObj?.optJSONArray("records")?.length() ?: 0
            } catch (_: Throwable) {
                0
            }

        DriveBackupMeta(
            fileId = fileId,
            updatedAtMs = tsMs,
            updatedAtIso = obj.optString("updatedAt").ifBlank { modifiedTimeIso },
            workerCount = workers,
            recordCount = records,
            rawJson = rawJson,
        )
    } catch (_: Throwable) {
        null
    }
}

private fun applyCloudJsonToMain(context: Context, mainPrefs: SharedPreferences, rawJson: String, targetUid: String): Boolean {
    return try {
        val obj = JSONObject(rawJson)
        if (obj.optString("appName") != "PEPHAN") return false
        val prefsObj = obj.optJSONObject("prefs") ?: return false

        val ed = mainPrefs.edit()
        for (k in mainPrefs.all.keys) {
            if (isAccountDataKey(k)) {
                ed.remove(k)
            }
        }
        val keys = prefsObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (!isAccountDataKey(k)) continue
            val entry = prefsObj.optJSONObject(k) ?: continue
            val t = entry.optString("t")
            when (t) {
                "s" -> ed.putString(k, entry.optString("v", ""))
                "b" -> ed.putBoolean(k, entry.optBoolean("v", false))
                "i" -> ed.putInt(k, entry.optInt("v", 0))
                "l" -> ed.putLong(k, entry.optLong("v", 0L))
                "f" -> {
                    val d = entry.optDouble("v", 0.0)
                    if (d.isFinite()) ed.putFloat(k, d.toFloat())
                }
            }
        }
        val updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
        ed.putString(KEYS.currentUid, targetUid)
        ed.putLong(KEY_LOCAL_UPDATED_PREFIX + targetUid, updatedAtMs)
        ed.putLong(KEY_DRIVE_LAST_BACKUP_PREFIX + targetUid, updatedAtMs)
        ed.apply()
        setGlobalUserId(targetUid)
        saveSnapshotToStore(context, mainPrefs, targetUid)
        true
    } catch (_: Throwable) {
        false
    }
}

private fun isNetworkConnected(context: Context): Boolean {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } catch (_: Throwable) {
        false
    }
}

private fun formatDriveErrorMessage(code: Int, rawBody: String): String {
    val apiMsg = try {
        JSONObject(rawBody).optJSONObject("error")?.optString("message").orEmpty()
    } catch (_: Throwable) {
        ""
    }
    return when {
        code == 401 -> "Phiên đăng nhập Google đã hết hạn, vui lòng đăng nhập lại"
        code == 403 && apiMsg.lowercase(Locale.US).contains("drive api") ->
            "Chưa bật Google Drive API trong Google Cloud Console"
        code == 403 -> "Tài khoản chưa cấp quyền sao lưu Google Drive"
        code == 429 -> "Đã vượt giới hạn Google Drive, vui lòng thử lại sau"
        apiMsg.isNotEmpty() -> apiMsg.take(140)
        else -> "Lỗi Google Drive (HTTP $code)"
    }
}

/**
 * Singleton manager handling:
 * - Native Google Sign-In (`play-services-auth`) with least-privilege `drive.appdata` scope
 * - In-memory OAuth access token caching (never written to disk)
 * - Per-account isolated SharedPreferences snapshots (Guest vs Google Account A vs Account B)
 * - Google Drive REST API v3 backup/restore in hidden `appDataFolder`
 * - Debounced automatic background backup when data changes
 */
class GoogleDriveSyncManager(
    private val appContext: Context,
    private val mainPrefs: SharedPreferences,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<DriveSyncUiState> = _state.asStateFlow()

    @Volatile
    private var cachedAccessToken: String? = null

    @Volatile
    private var cachedAccountEmail: String? = null

    @Volatile
    private var suppressPrefListener: Boolean = false

    @Volatile
    private var initialCloudSyncDone: Boolean = false

    private var autoBackupJob: Job? = null
    private var onDataChangedCallback: (() -> Unit)? = null

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (suppressPrefListener || key == null) return@OnSharedPreferenceChangeListener
        if (!isAccountDataKey(key)) return@OnSharedPreferenceChangeListener
        val current = _state.value
        val activeUid = current.account?.uid ?: "guest"
        mainPrefs.edit().putLong(KEY_LOCAL_UPDATED_PREFIX + activeUid, System.currentTimeMillis()).apply()
        if (current.isSignedIn && current.autoBackupEnabled && initialCloudSyncDone) {
            scheduleAutoBackup()
        }
    }

    init {
        mainPrefs.registerOnSharedPreferenceChangeListener(prefListener)
        val initialUid = _state.value.account?.uid ?: "guest"
        setGlobalUserId(initialUid)
        if (_state.value.isSignedIn) {
            // Check quietly on startup if Drive has a newer backup
            scope.launch {
                val acct = _state.value.account ?: return@launch
                if (!isNetworkConnected(appContext)) {
                    _state.value = _state.value.copy(status = DriveSyncStatus.Offline)
                    return@launch
                }
                checkCloudOnSessionResume(acct)
            }
        }
    }

    fun setOnDataRestoredCallback(cb: () -> Unit) {
        onDataChangedCallback = cb
    }

    fun destroy() {
        autoBackupJob?.cancel()
        mainPrefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        cachedAccessToken = null
        cachedAccountEmail = null
    }

    fun buildSignInClient(): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
            .requestScopes(Scope(DRIVE_APPDATA_SCOPE))
            .build()
        return GoogleSignIn.getClient(appContext, gso)
    }

    fun clearAuthError() {
        _state.value = _state.value.copy(authError = null)
    }

    fun clearRecoveryIntent() {
        _state.value = _state.value.copy(recoveryIntent = null)
    }

    fun enterGuestMode() {
        val prevMode = _state.value.authMode
        val prevUid = _state.value.account?.uid ?: "guest"
        suppressPrefListener = true
        try {
            if (prevMode == "google" && prevUid != "guest") {
                saveSnapshotToStore(appContext, mainPrefs, prevUid)
                loadSnapshotIntoMain(appContext, mainPrefs, "guest")
            } else {
                mainPrefs.edit().putString(KEYS.currentUid, "guest").apply()
                setGlobalUserId("guest")
            }
            mainPrefs.edit()
                .putString(KEY_AUTH_MODE, "guest")
                .remove(KEY_GOOGLE_UID)
                .remove(KEY_GOOGLE_EMAIL)
                .remove(KEY_GOOGLE_NAME)
                .remove(KEY_GOOGLE_PHOTO)
                .apply()
        } finally {
            suppressPrefListener = false
        }
        cachedAccessToken = null
        cachedAccountEmail = null
        initialCloudSyncDone = false
        autoBackupJob?.cancel()
        _state.value = DriveSyncUiState(
            authMode = "guest",
            account = null,
            autoBackupEnabled = _state.value.autoBackupEnabled,
            status = DriveSyncStatus.Idle,
        )
        onDataChangedCallback?.invoke()
    }

    fun setAuthLoading(loading: Boolean) {
        _state.value = _state.value.copy(authLoading = loading, authError = if (loading) null else _state.value.authError)
    }

    fun handleSignInError(exception: Throwable?) {
        val message = when (exception) {
            is ApiException -> when (exception.statusCode) {
                12501 -> "Đã hủy đăng nhập Google"
                7 -> "Không có kết nối mạng, vui lòng kiểm tra Internet"
                10 -> "Chưa cấu hình SHA-1 / OAuth Android Client ID trong Google Cloud Console (mã lỗi 10)"
                12500 -> "Không thể đăng nhập Google trên thiết bị này (mã lỗi 12500)"
                else -> "Đăng nhập Google thất bại (mã ${exception.statusCode})"
            }
            else -> exception?.message?.takeIf { it.isNotBlank() } ?: "Không thể đăng nhập Google"
        }
        _state.value = _state.value.copy(
            authLoading = false,
            authError = message,
        )
    }

    fun handleGoogleSignInAccount(account: GoogleSignInAccount, onCompleted: (() -> Unit)? = null) {
        val email = account.email?.trim().orEmpty()
        if (email.isEmpty()) {
            _state.value = _state.value.copy(
                authLoading = false,
                authError = "Không lấy được email tài khoản Google",
            )
            return
        }
        val newUid = hashEmailToUid(email)
        val info = GoogleAccountInfo(
            uid = newUid,
            email = email,
            displayName = account.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@"),
            photoUrl = account.photoUrl?.toString(),
        )

        val prevMode = _state.value.authMode
        val prevUid = _state.value.account?.uid ?: "guest"
        val cameFromGuest = prevMode != "google"
        val guestHadData = cameFromGuest && hasAnyAccountData(mainPrefs)
        val (guestWorkers, guestRecords) = if (guestHadData) snapshotCountsFromPrefs(mainPrefs) else (0 to 0)

        suppressPrefListener = true
        try {
            // Save outgoing account/guest snapshot before switching
            if (prevUid != newUid) {
                saveSnapshotToStore(appContext, mainPrefs, prevUid)
                loadSnapshotIntoMain(appContext, mainPrefs, newUid)
            } else {
                mainPrefs.edit().putString(KEYS.currentUid, newUid).apply()
                setGlobalUserId(newUid)
            }
            mainPrefs.edit()
                .putString(KEY_AUTH_MODE, "google")
                .putString(KEY_GOOGLE_UID, info.uid)
                .putString(KEY_GOOGLE_EMAIL, info.email)
                .putString(KEY_GOOGLE_NAME, info.displayName)
                .putString(KEY_GOOGLE_PHOTO, info.photoUrl ?: "")
                .apply()
        } finally {
            suppressPrefListener = false
        }

        val lastBackup = mainPrefs.getLong(KEY_DRIVE_LAST_BACKUP_PREFIX + newUid, 0L)
        cachedAccessToken = null
        cachedAccountEmail = info.email
        initialCloudSyncDone = false
        _state.value = _state.value.copy(
            authMode = "google",
            account = info,
            authLoading = false,
            authError = null,
            status = DriveSyncStatus.Syncing,
            lastBackupAtMs = lastBackup,
            lastError = null,
            pendingPrompt = null,
        )
        onDataChangedCallback?.invoke()

        scope.launch {
            syncAfterSignIn(
                info = info,
                cameFromGuestWithData = guestHadData,
                guestWorkers = guestWorkers,
                guestRecords = guestRecords,
            )
            onCompleted?.invoke()
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        mainPrefs.edit().putBoolean(KEY_DRIVE_AUTO_BACKUP, enabled).apply()
        _state.value = _state.value.copy(autoBackupEnabled = enabled)
        if (enabled && _state.value.isSignedIn && initialCloudSyncDone) {
            scheduleAutoBackup()
        } else if (!enabled) {
            autoBackupJob?.cancel()
        }
    }

    fun signOut(backupBeforeSignOut: Boolean = false, onDone: (() -> Unit)? = null) {
        scope.launch {
            val currentAcct = _state.value.account
            if (backupBeforeSignOut && currentAcct != null && isNetworkConnected(appContext)) {
                backupNowSuspend(currentAcct, silent = true)
            }
            val tokenToClear = cachedAccessToken
            cachedAccessToken = null
            cachedAccountEmail = null
            if (!tokenToClear.isNullOrEmpty()) {
                withContext(Dispatchers.IO) {
                    try {
                        GoogleAuthUtil.clearToken(appContext, tokenToClear)
                    } catch (_: Throwable) {
                        // Ignore cleanup failure
                    }
                }
            }
            try {
                buildSignInClient().signOut()
            } catch (_: Throwable) {
                // Ignore Play Services sign-out failure
            }

            autoBackupJob?.cancel()
            initialCloudSyncDone = false

            suppressPrefListener = true
            try {
                if (currentAcct != null) {
                    saveSnapshotToStore(appContext, mainPrefs, currentAcct.uid)
                }
                loadSnapshotIntoMain(appContext, mainPrefs, "guest")
                mainPrefs.edit()
                    .putString(KEY_AUTH_MODE, "")
                    .remove(KEY_GOOGLE_UID)
                    .remove(KEY_GOOGLE_EMAIL)
                    .remove(KEY_GOOGLE_NAME)
                    .remove(KEY_GOOGLE_PHOTO)
                    .apply()
            } finally {
                suppressPrefListener = false
            }

            _state.value = DriveSyncUiState(
                authMode = "",
                account = null,
                autoBackupEnabled = _state.value.autoBackupEnabled,
                status = DriveSyncStatus.Idle,
            )
            onDataChangedCallback?.invoke()
            onDone?.invoke()
        }
    }

    fun triggerManualBackup(onResult: ((Boolean, String) -> Unit)? = null) {
        val acct = _state.value.account ?: return
        scope.launch {
            val (ok, msg) = backupNowSuspend(acct, silent = false)
            onResult?.invoke(ok, msg)
        }
    }

    fun triggerManualRestoreCheck(onResult: ((Boolean, String) -> Unit)? = null) {
        val acct = _state.value.account ?: return
        scope.launch {
            if (!isNetworkConnected(appContext)) {
                _state.value = _state.value.copy(status = DriveSyncStatus.Offline, lastError = "Không có kết nối mạng")
                onResult?.invoke(false, "Không có kết nối mạng")
                return@launch
            }
            _state.value = _state.value.copy(status = DriveSyncStatus.Restoring, lastError = null)
            val result = fetchCloudBackupMeta(acct)
            when (result) {
                is CloudFetchResult.Ok -> {
                    val meta = result.meta
                    if (meta == null) {
                        _state.value = _state.value.copy(status = DriveSyncStatus.Idle)
                        onResult?.invoke(false, "Chưa có bản sao lưu nào trên Google Drive")
                    } else {
                        val (localW, localR) = snapshotCountsFromPrefs(mainPrefs)
                        _state.value = _state.value.copy(
                            status = DriveSyncStatus.Idle,
                            pendingPrompt = DrivePendingPrompt(
                                type = DrivePromptType.RestoreCloudBackup,
                                accountEmail = acct.email,
                                cloudMeta = meta,
                                localWorkerCount = localW,
                                localRecordCount = localR,
                                localUpdatedAtMs = mainPrefs.getLong(KEY_LOCAL_UPDATED_PREFIX + acct.uid, 0L),
                            ),
                        )
                    }
                }
                is CloudFetchResult.NeedsRecovery -> {
                    _state.value = _state.value.copy(
                        status = DriveSyncStatus.Error,
                        recoveryIntent = result.intent,
                        lastError = "Cần cấp quyền Google Drive",
                    )
                    onResult?.invoke(false, "Vui lòng cấp quyền sao lưu Google Drive")
                }
                is CloudFetchResult.Error -> {
                    _state.value = _state.value.copy(status = DriveSyncStatus.Error, lastError = result.message)
                    onResult?.invoke(false, result.message)
                }
            }
        }
    }

    fun confirmRestoreFromPending(onResult: ((Boolean, String) -> Unit)? = null) {
        val prompt = _state.value.pendingPrompt ?: return
        val acct = _state.value.account ?: return
        val meta = prompt.cloudMeta ?: return
        _state.value = _state.value.copy(pendingPrompt = null, status = DriveSyncStatus.Restoring)
        val ok = applyCloudJsonSafely(meta.rawJson, acct.uid)
        initialCloudSyncDone = true
        if (ok) {
            _state.value = _state.value.copy(
                status = DriveSyncStatus.Success,
                lastBackupAtMs = meta.updatedAtMs,
                lastError = null,
            )
            onDataChangedCallback?.invoke()
            onResult?.invoke(true, "Đã khôi phục dữ liệu từ Google Drive!")
        } else {
            _state.value = _state.value.copy(
                status = DriveSyncStatus.Error,
                lastError = "Không thể khôi phục bản sao lưu",
            )
            onResult?.invoke(false, "Không thể khôi phục bản sao lưu")
        }
    }

    fun confirmMigrateGuestData(onResult: ((Boolean, String) -> Unit)? = null) {
        val acct = _state.value.account ?: return
        _state.value = _state.value.copy(pendingPrompt = null)
        suppressPrefListener = true
        try {
            loadSnapshotIntoMain(appContext, mainPrefs, "guest")
            // Save guest data into the Google account's isolated snapshot
            saveSnapshotToStore(appContext, mainPrefs, acct.uid)
            mainPrefs.edit()
                .putString(KEYS.currentUid, acct.uid)
                .putLong(KEY_LOCAL_UPDATED_PREFIX + acct.uid, System.currentTimeMillis())
                .apply()
            setGlobalUserId(acct.uid)
        } finally {
            suppressPrefListener = false
        }
        initialCloudSyncDone = true
        onDataChangedCallback?.invoke()
        scope.launch {
            val (ok, msg) = backupNowSuspend(acct, silent = false)
            onResult?.invoke(ok, msg)
        }
    }

    fun dismissPendingPrompt(uploadLocalAfterDismiss: Boolean = false) {
        _state.value = _state.value.copy(pendingPrompt = null)
        initialCloudSyncDone = true
        if (uploadLocalAfterDismiss && _state.value.isSignedIn && _state.value.autoBackupEnabled) {
            scheduleAutoBackup()
        }
    }

    fun retryAfterPermissionGranted() {
        val acct = _state.value.account ?: return
        _state.value = _state.value.copy(recoveryIntent = null)
        cachedAccessToken = null
        scope.launch {
            syncAfterSignIn(
                info = acct,
                cameFromGuestWithData = false,
                guestWorkers = 0,
                guestRecords = 0,
            )
        }
    }

    private fun scheduleAutoBackup() {
        autoBackupJob?.cancel()
        autoBackupJob = scope.launch {
            delay(AUTO_BACKUP_DEBOUNCE_MS)
            val current = _state.value
            if (!current.isSignedIn || !current.autoBackupEnabled) return@launch
            val acct = current.account ?: return@launch
            if (!isNetworkConnected(appContext)) {
                _state.value = _state.value.copy(status = DriveSyncStatus.Offline)
                return@launch
            }
            backupNowSuspend(acct, silent = true)
        }
    }

    private suspend fun checkCloudOnSessionResume(acct: GoogleAccountInfo) {
        val result = fetchCloudBackupMeta(acct)
        if (result is CloudFetchResult.Ok) {
            val meta = result.meta
            if (meta != null) {
                val localTs = mainPrefs.getLong(KEY_LOCAL_UPDATED_PREFIX + acct.uid, 0L)
                val localHasData = hasAnyAccountData(mainPrefs)
                if (!localHasData) {
                    if (applyCloudJsonSafely(meta.rawJson, acct.uid)) {
                        _state.value = _state.value.copy(
                            status = DriveSyncStatus.Success,
                            lastBackupAtMs = meta.updatedAtMs,
                            lastError = null,
                        )
                        onDataChangedCallback?.invoke()
                    }
                } else if (meta.updatedAtMs > localTs + 5_000L) {
                    val (lw, lr) = snapshotCountsFromPrefs(mainPrefs)
                    _state.value = _state.value.copy(
                        status = DriveSyncStatus.Idle,
                        lastBackupAtMs = maxOf(_state.value.lastBackupAtMs, meta.updatedAtMs),
                        pendingPrompt = DrivePendingPrompt(
                            type = DrivePromptType.RestoreCloudBackup,
                            accountEmail = acct.email,
                            cloudMeta = meta,
                            localWorkerCount = lw,
                            localRecordCount = lr,
                            localUpdatedAtMs = localTs,
                        ),
                    )
                }
            }
        }
        initialCloudSyncDone = true
    }

    private suspend fun syncAfterSignIn(
        info: GoogleAccountInfo,
        cameFromGuestWithData: Boolean,
        guestWorkers: Int,
        guestRecords: Int,
    ) {
        if (!isNetworkConnected(appContext)) {
            initialCloudSyncDone = true
            _state.value = _state.value.copy(
                status = DriveSyncStatus.Offline,
                lastError = "Đang ngoại tuyến — sẽ tự đồng bộ khi có mạng",
            )
            return
        }

        val fetch = fetchCloudBackupMeta(info)
        when (fetch) {
            is CloudFetchResult.NeedsRecovery -> {
                _state.value = _state.value.copy(
                    status = DriveSyncStatus.Error,
                    recoveryIntent = fetch.intent,
                    lastError = "Vui lòng cấp quyền sao lưu Google Drive",
                )
            }
            is CloudFetchResult.Error -> {
                initialCloudSyncDone = true
                _state.value = _state.value.copy(
                    status = DriveSyncStatus.Error,
                    lastError = fetch.message,
                )
            }
            is CloudFetchResult.Ok -> {
                val cloudMeta = fetch.meta
                val localHasData = hasAnyAccountData(mainPrefs)
                val (localW, localR) = snapshotCountsFromPrefs(mainPrefs)
                val localUpdatedAt = mainPrefs.getLong(KEY_LOCAL_UPDATED_PREFIX + info.uid, 0L)

                when {
                    // Cloud backup exists and this device has no local data for this account -> auto restore!
                    cloudMeta != null && !localHasData -> {
                        val ok = applyCloudJsonSafely(cloudMeta.rawJson, info.uid)
                        initialCloudSyncDone = true
                        if (ok) {
                            _state.value = _state.value.copy(
                                status = DriveSyncStatus.Success,
                                lastBackupAtMs = cloudMeta.updatedAtMs,
                                lastError = null,
                            )
                            onDataChangedCallback?.invoke()
                        } else {
                            _state.value = _state.value.copy(
                                status = DriveSyncStatus.Error,
                                lastError = "Bản sao lưu trên Drive bị lỗi",
                            )
                        }
                    }
                    // Both cloud and local exist -> prompt only if cloud is newer (or differs meaningfully)
                    cloudMeta != null && localHasData && cloudMeta.updatedAtMs > localUpdatedAt + 5_000L -> {
                        _state.value = _state.value.copy(
                            status = DriveSyncStatus.Idle,
                            lastBackupAtMs = cloudMeta.updatedAtMs,
                            pendingPrompt = DrivePendingPrompt(
                                type = DrivePromptType.RestoreCloudBackup,
                                accountEmail = info.email,
                                cloudMeta = cloudMeta,
                                localWorkerCount = localW,
                                localRecordCount = localR,
                                localUpdatedAtMs = localUpdatedAt,
                            ),
                        )
                    }
                    // No cloud backup yet, user came from Guest mode with local data -> ask to migrate
                    cloudMeta == null && !localHasData && cameFromGuestWithData -> {
                        _state.value = _state.value.copy(
                            status = DriveSyncStatus.Idle,
                            pendingPrompt = DrivePendingPrompt(
                                type = DrivePromptType.MigrateGuestData,
                                accountEmail = info.email,
                                localWorkerCount = guestWorkers,
                                localRecordCount = guestRecords,
                            ),
                        )
                    }
                    // Local is newer or cloud empty while local already has data -> upload immediately
                    localHasData && _state.value.autoBackupEnabled -> {
                        initialCloudSyncDone = true
                        backupNowSuspend(info, silent = true)
                    }
                    else -> {
                        initialCloudSyncDone = true
                        _state.value = _state.value.copy(
                            status = DriveSyncStatus.Idle,
                            lastBackupAtMs = cloudMeta?.updatedAtMs ?: 0L,
                        )
                    }
                }
            }
        }
    }

    private fun applyCloudJsonSafely(rawJson: String, targetUid: String): Boolean {
        suppressPrefListener = true
        return try {
            applyCloudJsonToMain(appContext, mainPrefs, rawJson, targetUid)
        } finally {
            suppressPrefListener = false
        }
    }

    private sealed class CloudFetchResult {
        data class Ok(val meta: DriveBackupMeta?) : CloudFetchResult()
        data class NeedsRecovery(val intent: Intent) : CloudFetchResult()
        data class Error(val message: String) : CloudFetchResult()
    }

    private suspend fun getAccessToken(email: String, forceRefresh: Boolean = false): TokenResult =
        withContext(Dispatchers.IO) {
            if (!forceRefresh && cachedAccountEmail == email && !cachedAccessToken.isNullOrEmpty()) {
                return@withContext TokenResult.Ok(cachedAccessToken!!)
            }
            if (forceRefresh && !cachedAccessToken.isNullOrEmpty()) {
                try {
                    GoogleAuthUtil.clearToken(appContext, cachedAccessToken!!)
                } catch (_: Throwable) {
                    // Ignore
                }
                cachedAccessToken = null
            }
            return@withContext try {
                val account = Account(email, "com.google")
                val token = GoogleAuthUtil.getToken(appContext, account, "oauth2:$DRIVE_APPDATA_SCOPE")
                cachedAccessToken = token
                cachedAccountEmail = email
                TokenResult.Ok(token)
            } catch (e: UserRecoverableAuthException) {
                val intent = e.intent
                if (intent != null) TokenResult.NeedsRecovery(intent)
                else TokenResult.Error("Cần cấp quyền truy cập Google Drive")
            } catch (e: Throwable) {
                TokenResult.Error(e.message?.takeIf { it.isNotBlank() } ?: "Không thể lấy quyền truy cập Google Drive")
            }
        }

    private sealed class TokenResult {
        data class Ok(val token: String) : TokenResult()
        data class NeedsRecovery(val intent: Intent) : TokenResult()
        data class Error(val message: String) : TokenResult()
    }

    private suspend fun fetchCloudBackupMeta(acct: GoogleAccountInfo): CloudFetchResult {
        var tokenAttempt = 0
        while (tokenAttempt < 2) {
            val tokenRes = getAccessToken(acct.email, forceRefresh = tokenAttempt > 0)
            when (tokenRes) {
                is TokenResult.NeedsRecovery -> return CloudFetchResult.NeedsRecovery(tokenRes.intent)
                is TokenResult.Error -> return CloudFetchResult.Error(tokenRes.message)
                is TokenResult.Ok -> {
                    val outcome = withContext(Dispatchers.IO) {
                        findAndDownloadDriveBackup(tokenRes.token)
                    }
                    if (outcome.httpCode == 401 && tokenAttempt == 0) {
                        tokenAttempt++
                        continue
                    }
                    return outcome.result
                }
            }
        }
        return CloudFetchResult.Error("Phiên đăng nhập Google đã hết hạn")
    }

    private data class DriveDownloadOutcome(val httpCode: Int, val result: CloudFetchResult)

    private fun findAndDownloadDriveBackup(token: String): DriveDownloadOutcome {
        return try {
            val q = URLEncoder.encode("name = '$DRIVE_BACKUP_FILE_NAME' and trashed = false", "UTF-8")
            val listUrl = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$q&fields=files(id,name,modifiedTime,size)&orderBy=modifiedTime%20desc&pageSize=5"
            val listConn = (URL(listUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Authorization", "Bearer $token")
            }
            val listCode = listConn.responseCode
            val listBody = readStream(if (listCode in 200..299) listConn.inputStream else listConn.errorStream)
            listConn.disconnect()

            if (listCode !in 200..299) {
                return DriveDownloadOutcome(listCode, CloudFetchResult.Error(formatDriveErrorMessage(listCode, listBody)))
            }
            val files = JSONObject(listBody).optJSONArray("files")
            if (files == null || files.length() == 0) {
                return DriveDownloadOutcome(200, CloudFetchResult.Ok(null))
            }
            val first = files.getJSONObject(0)
            val fileId = first.optString("id")
            val modifiedTime = first.optString("modifiedTime")
            if (fileId.isBlank()) {
                return DriveDownloadOutcome(200, CloudFetchResult.Ok(null))
            }

            val dlUrl = "https://www.googleapis.com/drive/v3/files/${URLEncoder.encode(fileId, "UTF-8")}?alt=media"
            val dlConn = (URL(dlUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Authorization", "Bearer $token")
            }
            val dlCode = dlConn.responseCode
            val dlBody = readStream(if (dlCode in 200..299) dlConn.inputStream else dlConn.errorStream)
            dlConn.disconnect()

            if (dlCode !in 200..299) {
                return DriveDownloadOutcome(dlCode, CloudFetchResult.Error(formatDriveErrorMessage(dlCode, dlBody)))
            }
            val meta = parseDriveBackupMeta(fileId, modifiedTime, dlBody)
            DriveDownloadOutcome(200, CloudFetchResult.Ok(meta))
        } catch (e: Throwable) {
            DriveDownloadOutcome(0, CloudFetchResult.Error("Không thể kết nối Google Drive"))
        }
    }

    private suspend fun backupNowSuspend(acct: GoogleAccountInfo, silent: Boolean): Pair<Boolean, String> {
        if (!isNetworkConnected(appContext)) {
            _state.value = _state.value.copy(status = DriveSyncStatus.Offline)
            return false to "Không có kết nối mạng"
        }

        _state.value = _state.value.copy(status = DriveSyncStatus.Syncing, lastError = null)
        val nowMs = System.currentTimeMillis()
        saveSnapshotToStore(appContext, mainPrefs, acct.uid)
        val jsonPayload = exportAccountCloudJson(mainPrefs, acct.uid, nowMs)

        var tokenAttempt = 0
        while (tokenAttempt < 2) {
            val tokenRes = getAccessToken(acct.email, forceRefresh = tokenAttempt > 0)
            when (tokenRes) {
                is TokenResult.NeedsRecovery -> {
                    _state.value = _state.value.copy(
                        status = DriveSyncStatus.Error,
                        recoveryIntent = tokenRes.intent,
                        lastError = "Cần cấp quyền sao lưu Google Drive",
                    )
                    return false to "Cần cấp quyền sao lưu Google Drive"
                }
                is TokenResult.Error -> {
                    _state.value = _state.value.copy(
                        status = DriveSyncStatus.Error,
                        lastError = tokenRes.message,
                    )
                    return false to tokenRes.message
                }
                is TokenResult.Ok -> {
                    val upload = withContext(Dispatchers.IO) {
                        uploadDriveBackup(tokenRes.token, jsonPayload)
                    }
                    if (upload.httpCode == 401 && tokenAttempt == 0) {
                        tokenAttempt++
                        continue
                    }
                    return if (upload.ok) {
                        mainPrefs.edit()
                            .putLong(KEY_DRIVE_LAST_BACKUP_PREFIX + acct.uid, nowMs)
                            .putLong(KEY_LOCAL_UPDATED_PREFIX + acct.uid, nowMs)
                            .apply()
                        _state.value = _state.value.copy(
                            status = DriveSyncStatus.Success,
                            lastBackupAtMs = nowMs,
                            lastError = null,
                        )
                        true to "Đã sao lưu lên Google Drive!"
                    } else {
                        _state.value = _state.value.copy(
                            status = DriveSyncStatus.Error,
                            lastError = upload.errorMsg,
                        )
                        false to upload.errorMsg
                    }
                }
            }
        }
        return false to "Không thể sao lưu lên Google Drive"
    }

    private data class UploadOutcome(val ok: Boolean, val httpCode: Int, val errorMsg: String = "")

    private fun uploadDriveBackup(token: String, jsonPayload: String): UploadOutcome {
        return try {
            val existingId = findExistingBackupFileId(token)
            val boundary = "pephan_${UUID.randomUUID().toString().replace("-", "")}"
            val metadata = if (existingId == null) {
                JSONObject()
                    .put("name", DRIVE_BACKUP_FILE_NAME)
                    .put("parents", JSONArray().put("appDataFolder"))
                    .put("mimeType", "application/json")
                    .toString()
            } else {
                JSONObject()
                    .put("name", DRIVE_BACKUP_FILE_NAME)
                    .put("mimeType", "application/json")
                    .toString()
            }

            val url = if (existingId == null) {
                "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,modifiedTime"
            } else {
                "https://www.googleapis.com/upload/drive/v3/files/${URLEncoder.encode(existingId, "UTF-8")}?uploadType=multipart&fields=id,modifiedTime"
            }

            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                // HttpURLConnection doesn't always accept PATCH directly on older Android; use POST + X-HTTP-Method-Override
                if (existingId != null) {
                    requestMethod = "POST"
                    setRequestProperty("X-HTTP-Method-Override", "PATCH")
                } else {
                    requestMethod = "POST"
                }
                connectTimeout = 15_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            }

            val body = buildString {
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(metadata).append("\r\n")
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(jsonPayload).append("\r\n")
                append("--").append(boundary).append("--\r\n")
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
            }
            val code = conn.responseCode
            val respBody = readStream(if (code in 200..299) conn.inputStream else conn.errorStream)
            conn.disconnect()

            if (code in 200..299) {
                UploadOutcome(ok = true, httpCode = code)
            } else {
                UploadOutcome(ok = false, httpCode = code, errorMsg = formatDriveErrorMessage(code, respBody))
            }
        } catch (_: Throwable) {
            UploadOutcome(ok = false, httpCode = 0, errorMsg = "Lỗi kết nối Google Drive khi sao lưu")
        }
    }

    private fun findExistingBackupFileId(token: String): String? {
        val q = URLEncoder.encode("name = '$DRIVE_BACKUP_FILE_NAME' and trashed = false", "UTF-8")
        val listUrl = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$q&fields=files(id)&orderBy=modifiedTime%20desc&pageSize=1"
        val conn = (URL(listUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Authorization", "Bearer $token")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) return null
            val body = readStream(conn.inputStream)
            val arr = JSONObject(body).optJSONArray("files") ?: return null
            if (arr.length() == 0) null else arr.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
        } finally {
            conn.disconnect()
        }
    }

    private fun readStream(stream: java.io.InputStream?): String {
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }

    private fun loadInitialState(): DriveSyncUiState {
        val mode = mainPrefs.getString(KEY_AUTH_MODE, "").orEmpty()
        val autoBackup = mainPrefs.getBoolean(KEY_DRIVE_AUTO_BACKUP, true)
        if (mode == "google") {
            val uid = mainPrefs.getString(KEY_GOOGLE_UID, "").orEmpty()
            val email = mainPrefs.getString(KEY_GOOGLE_EMAIL, "").orEmpty()
            val name = mainPrefs.getString(KEY_GOOGLE_NAME, "").orEmpty()
            val photo = mainPrefs.getString(KEY_GOOGLE_PHOTO, "").orEmpty().takeIf { it.isNotBlank() }
            if (uid.isNotBlank() && email.isNotBlank()) {
                return DriveSyncUiState(
                    authMode = "google",
                    account = GoogleAccountInfo(
                        uid = uid,
                        email = email,
                        displayName = name.ifBlank { email.substringBefore("@") },
                        photoUrl = photo,
                    ),
                    autoBackupEnabled = autoBackup,
                    lastBackupAtMs = mainPrefs.getLong(KEY_DRIVE_LAST_BACKUP_PREFIX + uid, 0L),
                )
            }
        }
        return DriveSyncUiState(
            authMode = if (mode == "guest") "guest" else "",
            account = null,
            autoBackupEnabled = autoBackup,
        )
    }
}
