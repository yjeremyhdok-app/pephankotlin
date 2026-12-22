package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences
import org.json.JSONArray

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/slots-utils.ts
 */
data class WorkerSlot(
    val name: String = "",
    val hours: Double = 8.0,
    val overtimeHours: Double = 0.0,
)

data class SlotGroup(
    val hours: Double,
    val overtimeHours: Double,
    val count: Int,
    val total: Double,
    val names: List<String>,
)

private val DEFAULT_SLOT = WorkerSlot(name = "", hours = 8.0, overtimeHours = 0.0)

private fun getSlotsKey(prefs: SharedPreferences, dateStr: String): String =
    try {
        val uid = prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
        val wid = prefs.getString(userKeys.workerId(uid), null)?.takeIf { it.isNotEmpty() } ?: "none"
        workerKeys.wslots(uid, wid, dateStr)
    } catch (_: Throwable) {
        "pephan_wslots_guest_none_$dateStr"
    }

fun loadSlots(prefs: SharedPreferences, dateStr: String): List<WorkerSlot> =
    try {
        val raw = prefs.getString(getSlotsKey(prefs, dateStr), null)
        if (raw.isNullOrEmpty()) {
            emptyList()
        } else {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.optJSONObject(i)
                if (obj == null) {
                    DEFAULT_SLOT
                } else {
                    WorkerSlot(
                        name = obj.optString("name", ""),
                        hours = obj.optDouble("hours", 8.0).let { if (it.isFinite()) it else 8.0 },
                        overtimeHours = obj.optDouble("overtimeHours", 0.0).let { if (it.isFinite()) it else 0.0 },
                    )
                }
            }
        }
    } catch (_: Throwable) {
        emptyList()
    }

fun calcSlotIncome(slot: WorkerSlot, adminSalary: Double, overtimeRate: Double): Double {
    if (slot.hours != 8.0) return ((adminSalary / 8.0) * slot.hours) * 1000.0
    return (adminSalary + overtimeRate * slot.overtimeHours) * 1000.0
}

fun getSlotBreakdown(
    prefs: SharedPreferences,
    dateStr: String,
    workerCount: Int,
    adminSalary: Double,
    overtimeRate: Double,
): List<SlotGroup> {
    val slots = loadSlots(prefs, dateStr)
    val map = LinkedHashMap<String, SlotGroup>()
    for (i in 0 until workerCount) {
        val slot = slots.getOrNull(i) ?: DEFAULT_SLOT
        val h = if (slot.hours != 0.0) slot.hours else 8.0
        val ot = slot.overtimeHours
        val key = "$h-$ot"
        val prev = map[key] ?: SlotGroup(hours = h, overtimeHours = ot, count = 0, total = 0.0, names = emptyList())
        map[key] = prev.copy(
            count = prev.count + 1,
            names = prev.names + slot.name,
            total = prev.total + calcSlotIncome(slot.copy(hours = h, overtimeHours = ot), adminSalary, overtimeRate),
        )
    }
    return map.values.toList()
}

fun calcSlotsTotalIncome(
    prefs: SharedPreferences,
    dateStr: String,
    workerCount: Int,
    adminSalary: Double,
    overtimeRate: Double,
): Double {
    val slots = loadSlots(prefs, dateStr)
    val hasCustomSlots = slots.isNotEmpty() &&
        slots.take(workerCount).any { it.hours != 8.0 || it.overtimeHours != 0.0 }
    if (!hasCustomSlots) return 0.0
    return (0 until workerCount).sumOf { i ->
        calcSlotIncome(slots.getOrNull(i) ?: DEFAULT_SLOT, adminSalary, overtimeRate)
    }
}
