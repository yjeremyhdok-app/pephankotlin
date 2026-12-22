package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/intro.ts
 */
private const val INTRO_KEY = KEYS.introSeen

fun hasSeenIntro(prefs: SharedPreferences): Boolean =
    prefs.getString(INTRO_KEY, null) == "true"

fun markIntroSeen(prefs: SharedPreferences) {
    prefs.edit().putString(INTRO_KEY, "true").apply()
}
