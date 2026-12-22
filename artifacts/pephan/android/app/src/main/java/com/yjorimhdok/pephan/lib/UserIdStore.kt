package com.yjorimhdok.pephan.lib

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/user-id-store.ts
 */
private var _userId: String = "guest"

fun setGlobalUserId(id: String) {
    _userId = id
}

fun getGlobalUserId(): String = _userId
