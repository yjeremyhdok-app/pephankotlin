package com.yjorimhdok.pephan.lib

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.provider.OpenableColumns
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val KEY_AUTO_FILE_URI = "pephan_auto_backup_uri"
private const val KEY_AUTO_FILE_NAME = "pephan_auto_backup_name"
private const val KEY_AUTO_FILE_ENABLED = "pephan_auto_backup_enabled"
private const val KEY_AUTO_FILE_LAST_MS = "pephan_auto_backup_last_ms"
private const val AUTO_SYNC_DEBOUNCE_MS = 4_000L

enum class AutoFileBackupStatus {
    Idle,
    Syncing,
    Success,
    Error,
}

data class AutoFileBackupUiState(
    val linkedUri: String? = null,
    val fileName: String? = null,
    val autoSyncEnabled: Boolean = true,
    val status: AutoFileBackupStatus = AutoFileBackupStatus.Idle,
    val lastSyncAtMs: Long = 0L,
    val lastError: String? = null,
) {
    val isLinked: Boolean get() = !linkedUri.isNullOrBlank()
}

private fun isAutoBackupMetaKey(key: String): Boolean =
    key.startsWith("pephan_auto_backup_") ||
        key == "pephan_auth_mode" ||
        key.startsWith("pephan_google_") ||
        key.startsWith("pephan_drive_") ||
        key == "pephan_local_updated_ms_" ||
        key.startsWith("pephan_local_updated_ms_")

private fun formatBackupIsoUtc(ms: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("UTC")
    return fmt.format(Date(ms))
}

/**
 * Tự động sao lưu / khôi phục dữ liệu ra file JSON liên kết qua Android SAF.
 * Người dùng có thể chọn lưu trực tiếp vào thư mục Google Drive (qua trình chọn file hệ thống)
 * mà không cần đăng nhập Google OAuth hay cấu hình SHA-1 / Google Cloud Console.
 *
 * Định dạng JSON tương thích 100% với BackupSelective (parseBackupJson / Nhập dữ liệu).
 */
class AutoFileBackupManager(
    private val appContext: Context,
    private val prefs: SharedPreferences,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var debounceJob: Job? = null
    private var suppressListener = false

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<AutoFileBackupUiState> = _state.asStateFlow()

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (suppressListener || key.isNullOrEmpty()) return@OnSharedPreferenceChangeListener
        if (!key.startsWith("pephan_")) return@OnSharedPreferenceChangeListener
        if (isAutoBackupMetaKey(key)) return@OnSharedPreferenceChangeListener
        if (!_state.value.isLinked || !_state.value.autoSyncEnabled) return@OnSharedPreferenceChangeListener
        scheduleAutoSync()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
    }

    private fun loadInitialState(): AutoFileBackupUiState {
        val uri = prefs.getString(KEY_AUTO_FILE_URI, null)?.takeIf { it.isNotBlank() }
        val name = prefs.getString(KEY_AUTO_FILE_NAME, null)?.takeIf { it.isNotBlank() }
        val enabled = prefs.getBoolean(KEY_AUTO_FILE_ENABLED, true)
        val lastMs = prefs.getLong(KEY_AUTO_FILE_LAST_MS, 0L)
        return AutoFileBackupUiState(
            linkedUri = uri,
            fileName = name,
            autoSyncEnabled = enabled,
            status = AutoFileBackupStatus.Idle,
            lastSyncAtMs = lastMs,
        )
    }

    fun destroy() {
        debounceJob?.cancel()
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
    }

    fun linkFile(
        uri: Uri,
        backupImmediately: Boolean,
        onDone: ((ok: Boolean, msg: String) -> Unit)? = null,
    ) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            appContext.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (_: Throwable) {
            try {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: Throwable) {
                // Provider may still allow temporary access in current session
            }
        }

        val displayName = resolveDisplayName(uri) ?: "pephan-auto-backup.json"
        suppressListener = true
        try {
            prefs.edit()
                .putString(KEY_AUTO_FILE_URI, uri.toString())
                .putString(KEY_AUTO_FILE_NAME, displayName)
                .putBoolean(KEY_AUTO_FILE_ENABLED, true)
                .apply()
        } finally {
            suppressListener = false
        }
        _state.value = _state.value.copy(
            linkedUri = uri.toString(),
            fileName = displayName,
            autoSyncEnabled = true,
            status = AutoFileBackupStatus.Idle,
            lastError = null,
        )

        if (backupImmediately) {
            backupNow(onDone)
        } else {
            onDone?.invoke(true, "Đã liên kết file: $displayName")
        }
    }

    fun unlinkFile() {
        debounceJob?.cancel()
        val existingUri = _state.value.linkedUri
        if (!existingUri.isNullOrBlank()) {
            try {
                val parsed = Uri.parse(existingUri)
                appContext.contentResolver.releasePersistableUriPermission(
                    parsed,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (_: Throwable) {
                // Ignore if permission was already released or not persistable
            }
        }
        suppressListener = true
        try {
            prefs.edit()
                .remove(KEY_AUTO_FILE_URI)
                .remove(KEY_AUTO_FILE_NAME)
                .remove(KEY_AUTO_FILE_LAST_MS)
                .apply()
        } finally {
            suppressListener = false
        }
        _state.value = AutoFileBackupUiState(
            linkedUri = null,
            fileName = null,
            autoSyncEnabled = true,
            status = AutoFileBackupStatus.Idle,
            lastSyncAtMs = 0L,
            lastError = null,
        )
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        suppressListener = true
        try {
            prefs.edit().putBoolean(KEY_AUTO_FILE_ENABLED, enabled).apply()
        } finally {
            suppressListener = false
        }
        _state.value = _state.value.copy(autoSyncEnabled = enabled)
        if (enabled && _state.value.isLinked) {
            scheduleAutoSync()
        } else {
            debounceJob?.cancel()
        }
    }

    fun scheduleAutoSync() {
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(AUTO_SYNC_DEBOUNCE_MS)
            if (_state.value.isLinked && _state.value.autoSyncEnabled) {
                backupNow(onDone = null)
            }
        }
    }

    fun backupNow(onDone: ((ok: Boolean, msg: String) -> Unit)? = null) {
        val uriStr = _state.value.linkedUri
        if (uriStr.isNullOrBlank()) {
            onDone?.invoke(false, "Chưa liên kết file sao lưu")
            return
        }
        _state.value = _state.value.copy(status = AutoFileBackupStatus.Syncing, lastError = null)
        val targetUri = Uri.parse(uriStr)

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                writeBackupToUri(targetUri)
            }
            if (result.first) {
                val nowMs = System.currentTimeMillis()
                suppressListener = true
                try {
                    prefs.edit().putLong(KEY_AUTO_FILE_LAST_MS, nowMs).apply()
                } finally {
                    suppressListener = false
                }
                _state.value = _state.value.copy(
                    status = AutoFileBackupStatus.Success,
                    lastSyncAtMs = nowMs,
                    lastError = null,
                )
                onDone?.invoke(true, result.second)
            } else {
                _state.value = _state.value.copy(
                    status = AutoFileBackupStatus.Error,
                    lastError = result.second,
                )
                onDone?.invoke(false, result.second)
            }
        }
    }

    fun parseLinkedFile(onResult: (ParseBackupResult) -> Unit) {
        val uriStr = _state.value.linkedUri
        if (uriStr.isNullOrBlank()) {
            onResult(ParseBackupResult.Error("Chưa liên kết file sao lưu"))
            return
        }
        scope.launch {
            val parsed = withContext(Dispatchers.IO) {
                parseBackupUri(appContext, prefs, Uri.parse(uriStr))
            }
            onResult(parsed)
        }
    }

    private fun resolveDisplayName(uri: Uri): String? = try {
        appContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
            } else {
                null
            }
        }
    } catch (_: Throwable) {
        null
    }

    private fun writeBackupToUri(uri: Uri): Pair<Boolean, String> {
        return try {
            val jsonText = buildFullBackupJson()
            val out = appContext.contentResolver.openOutputStream(uri, "wt")
                ?: appContext.contentResolver.openOutputStream(uri)
                ?: return false to "Không thể ghi vào file sao lưu (hãy chọn lại file)"
            out.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(jsonText)
                writer.flush()
            }
            true to "Đã tự động sao lưu lên ${_state.value.fileName ?: "file liên kết"}"
        } catch (e: SecurityException) {
            false to "Mất quyền ghi file — hãy liên kết lại file trên Google Drive"
        } catch (e: Throwable) {
            false to (e.message?.takeIf { it.isNotBlank() } ?: "Không thể ghi file sao lưu")
        }
    }

    /**
     * Xuất toàn bộ dữ liệu theo định dạng PEPHAN v2.1 (raw + data) tương thích BackupSelective.
     */
    private fun buildFullBackupJson(): String {
        val rawObj = JSONObject()
        for ((k, v) in prefs.all) {
            if (!k.startsWith("pephan_") || v == null) continue
            if (isAutoBackupMetaKey(k)) continue
            when (v) {
                is String -> rawObj.put(k, v)
                is Boolean -> rawObj.put(k, v)
                is Int -> rawObj.put(k, v)
                is Long -> rawObj.put(k, v)
                is Float -> rawObj.put(k, v.toDouble())
            }
        }

        val workersArr = safeJsonArray(prefs.getString(KEYS.dbWorkers, null))
        val gardensArr = safeJsonArray(prefs.getString(KEYS.dbGardenOwners, null))
        val recordsArr = safeJsonArray(prefs.getString(KEYS.dbRecords, null))
        val customJobsArr = safeJsonArray(prefs.getString("pephan_custom_hai_khoans", null))

        val payload = JSONObject()
            .put("appName", "PEPHAN")
            .put("version", "2.1")
            .put("exportScope", "all")
            .put("exportedAt", formatBackupIsoUtc(System.currentTimeMillis()))
            .put(
                "data",
                JSONObject()
                    .put("workers", workersArr)
                    .put("gardenOwners", gardensArr)
                    .put("records", recordsArr)
                    .put("customJobs", customJobsArr),
            )
            .put("raw", rawObj)

        return payload.toString(2)
    }

    private fun safeJsonArray(raw: String?): JSONArray = try {
        if (raw.isNullOrBlank()) JSONArray() else JSONArray(raw)
    } catch (_: Throwable) {
        JSONArray()
    }
}
