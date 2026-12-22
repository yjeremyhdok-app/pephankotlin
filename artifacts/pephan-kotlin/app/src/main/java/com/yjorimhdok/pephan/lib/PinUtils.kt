package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/pin.ts
 */
private const val PIN_KEY = KEYS.deletePin

fun getStoredPin(prefs: SharedPreferences): String? =
    try {
        prefs.getString(PIN_KEY, null)?.takeIf { it.isNotEmpty() }
    } catch (_: Throwable) {
        null
    }

fun savePin(prefs: SharedPreferences, pin: String) {
    try {
        prefs.edit().putString(PIN_KEY, pin).apply()
    } catch (_: Throwable) {}
}

fun clearPin(prefs: SharedPreferences) {
    try {
        prefs.edit().remove(PIN_KEY).apply()
    } catch (_: Throwable) {}
}

fun hasPin(prefs: SharedPreferences): Boolean =
    !getStoredPin(prefs).isNullOrEmpty()

fun verifyPin(prefs: SharedPreferences, pin: String): Boolean {
    val stored = getStoredPin(prefs)
    return !stored.isNullOrEmpty() && stored == pin
}
