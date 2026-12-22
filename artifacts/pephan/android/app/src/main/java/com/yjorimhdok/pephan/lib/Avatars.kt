package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/avatars.ts
 */
const val WORKER_AVATARS_KEY = "pephan_worker_avatars"
const val OWNER_AVATARS_KEY = "pephan_owner_avatars"
const val PROFILE_AVATAR_KEY = "pephan_profile_avatar"

object AvatarStore {
    private val mapCache = mutableMapOf<String, MutableMap<String, String>>()
    private val _changed = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val changed: SharedFlow<String> = _changed.asSharedFlow()

    private fun readMap(prefs: SharedPreferences, storageKey: String): MutableMap<String, String> {
        mapCache[storageKey]?.let { return it }
        val result = try {
            val raw = prefs.getString(storageKey, null)
            if (raw.isNullOrEmpty()) {
                mutableMapOf()
            } else {
                val obj = JSONObject(raw)
                val map = mutableMapOf<String, String>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (!obj.isNull(k)) map[k] = obj.optString(k)
                }
                map
            }
        } catch (_: Throwable) {
            mutableMapOf()
        }
        mapCache[storageKey] = result
        return result
    }

    private fun writeMap(prefs: SharedPreferences, storageKey: String, map: Map<String, String>): Boolean =
        try {
            val obj = JSONObject()
            for ((k, v) in map) obj.put(k, v)
            prefs.edit().putString(storageKey, obj.toString()).apply()
            mapCache[storageKey] = map.toMutableMap()
            _changed.tryEmit(storageKey)
            true
        } catch (_: Throwable) {
            false
        }

    fun getWorkerAvatar(prefs: SharedPreferences, workerId: Int?): String? {
        if (workerId == null || workerId == 0) return null
        return readMap(prefs, WORKER_AVATARS_KEY)[workerId.toString()]
    }

    fun setWorkerAvatar(prefs: SharedPreferences, workerId: Int, dataUrl: String): Boolean {
        val map = readMap(prefs, WORKER_AVATARS_KEY)
        map[workerId.toString()] = dataUrl
        return writeMap(prefs, WORKER_AVATARS_KEY, map)
    }

    fun removeWorkerAvatar(prefs: SharedPreferences, workerId: Int) {
        val map = readMap(prefs, WORKER_AVATARS_KEY)
        val key = workerId.toString()
        if (key !in map) return
        map.remove(key)
        writeMap(prefs, WORKER_AVATARS_KEY, map)
    }

    fun getOwnerAvatar(prefs: SharedPreferences, ownerId: Int?): String? {
        if (ownerId == null || ownerId == 0) return null
        return readMap(prefs, OWNER_AVATARS_KEY)[ownerId.toString()]
    }

    fun setOwnerAvatar(prefs: SharedPreferences, ownerId: Int, dataUrl: String): Boolean {
        val map = readMap(prefs, OWNER_AVATARS_KEY)
        map[ownerId.toString()] = dataUrl
        return writeMap(prefs, OWNER_AVATARS_KEY, map)
    }

    fun removeOwnerAvatar(prefs: SharedPreferences, ownerId: Int) {
        val map = readMap(prefs, OWNER_AVATARS_KEY)
        val key = ownerId.toString()
        if (key !in map) return
        map.remove(key)
        writeMap(prefs, OWNER_AVATARS_KEY, map)
    }

    fun getProfileAvatar(prefs: SharedPreferences): String? =
        try {
            prefs.getString(PROFILE_AVATAR_KEY, null)?.takeIf { it.isNotEmpty() }
        } catch (_: Throwable) {
            null
        }

    fun setProfileAvatar(prefs: SharedPreferences, dataUrl: String): Boolean =
        try {
            prefs.edit().putString(PROFILE_AVATAR_KEY, dataUrl).apply()
            _changed.tryEmit(PROFILE_AVATAR_KEY)
            true
        } catch (_: Throwable) {
            false
        }

    fun removeProfileAvatar(prefs: SharedPreferences) {
        try {
            prefs.edit().remove(PROFILE_AVATAR_KEY).apply()
            _changed.tryEmit(PROFILE_AVATAR_KEY)
        } catch (_: Throwable) {}
    }

    fun invalidateCache(storageKey: String? = null) {
        if (storageKey == null) mapCache.clear() else mapCache.remove(storageKey)
    }
}

/**
 * Center-crop square and compress Bitmap to data URL (WebP 82% / JPEG 82% fallback).
 */
fun compressBitmapToAvatar(bitmap: Bitmap, outputSize: Int = 256): String {
    val srcW = bitmap.width
    val srcH = bitmap.height
    require(srcW > 0 && srcH > 0) { "invalid_dimensions" }

    val side = min(srcW, srcH)
    val sx = max(0, (srcW - side) / 2)
    val sy = max(0, (srcH - side) / 2)

    val cropped = Bitmap.createBitmap(bitmap, sx, sy, side, side)
    val scaled = Bitmap.createScaledBitmap(cropped, outputSize, outputSize, true)
    if (cropped !== bitmap && cropped !== scaled) cropped.recycle()

    val out = ByteArrayOutputStream()
    val mime: String
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        scaled.compress(Bitmap.CompressFormat.WEBP_LOSSY, 82, out)
        mime = "image/webp"
    } else {
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        mime = "image/jpeg"
    }
    if (scaled !== bitmap) scaled.recycle()

    val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    return "data:$mime;base64,$b64"
}
