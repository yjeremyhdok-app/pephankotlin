package com.yjorimhdok.pephan.lib

import java.util.Calendar
import java.util.Date

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/day-utils.ts
 */
private val DAY_KEYS = listOf(
    "day_sun",
    "day_mon",
    "day_tue",
    "day_wed",
    "day_thu",
    "day_fri",
    "day_sat",
)

fun getDayName(date: Date, t: (String) -> String): String {
    val cal = Calendar.getInstance()
    cal.time = date
    val index = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0 = Sun .. 6 = Sat
    return t(DAY_KEYS[index])
}
