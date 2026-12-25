package com.yjorimhdok.pephan.hooks

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.userKeys
import com.yjorimhdok.pephan.lib.workerKeys
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Port 1:1 từ: artifacts/pephan/src/hooks/use-lam-cong.tsx
 */
enum class DayStatus(val raw: String) {
    Worked("worked"),
    Absent("absent"),
    ;

    companion object {
        fun fromRaw(v: String?): DayStatus =
            if (v == "absent") Absent else Worked
    }
}

data class DayRecord(
    val status: DayStatus,
    val overtimeHours: Double,
    val workerCount: Int? = null,
    val customHours: Double? = null,
    val workerName: String? = null,
    val gardenOwnerName: String? = null,
    val adminSalarySnapshot: Double? = null,
    val overtimeRateSnapshot: Double? = null,
    val jobType: String? = null,
)

/** A closed work period — date range only; attendance data stays in lcAttendance. */
data class WorkPeriod(
    val id: String,
    val startDate: String, // "yyyy-MM-dd"
    val endDate: String,   // "yyyy-MM-dd"
    val dates: List<String>? = null,
    val boundarySource: String? = null, // "selected" | "migrated"
)

fun periodContainsDate(period: WorkPeriod, date: String): Boolean {
    val normalizedDate = date.take(10)
    if (!period.dates.isNullOrEmpty()) return normalizedDate in period.dates
    return normalizedDate >= period.startDate.take(10) && normalizedDate <= period.endDate.take(10)
}

fun calcDayIncome(
    adminSalary: Double,
    overtimeRate: Double,
    overtimeHours: Double,
    customHours: Double? = null,
): Double {
    if (customHours != null && customHours > 0.0) {
        return ((adminSalary / 8.0) * customHours) * 1000.0
    }
    return (adminSalary + overtimeRate * overtimeHours) * 1000.0
}

@Stable
class LamCongStateHolder(
    private val prefs: SharedPreferences,
    private val appState: AppStateHolder,
) {
    private fun getUid(): String =
        try {
            prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
        } catch (_: Throwable) {
            "guest"
        }

    private fun getWid(): String =
        try {
            prefs.getString(userKeys.workerId(getUid()), null)?.takeIf { it.isNotEmpty() } ?: "none"
        } catch (_: Throwable) {
            "none"
        }

    private fun getGid(): String =
        try {
            prefs.getString(userKeys.gardenId(getUid()), null)?.takeIf { it.isNotEmpty() } ?: "none"
        } catch (_: Throwable) {
            "none"
        }

    private fun isSeparateAttendanceJob(jobType: String?): Boolean =
        !jobType.isNullOrEmpty() && jobType != "lam_cong"

    private fun normalizeJobType(jobType: String?): String =
        if (jobType.isNullOrEmpty()) "hai_ca_phe" else jobType

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun isNextCalendarDate(previous: String, next: String): Boolean {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val date = fmt.parse(previous.take(10)) ?: return false
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                time = date
                add(Calendar.DAY_OF_MONTH, 1)
            }
            fmt.format(cal.time) == next.take(10)
        } catch (_: Throwable) {
            false
        }
    }

    private fun parseAttendance(raw: String?): MutableMap<String, DayRecord> {
        val out = linkedMapOf<String, DayRecord>()
        if (raw.isNullOrEmpty()) return out
        try {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val date = keys.next()
                val rec = obj.optJSONObject(date) ?: continue
                out[date] = DayRecord(
                    status = DayStatus.fromRaw(rec.optString("status")),
                    overtimeHours = rec.optDouble("overtimeHours", 0.0).let { if (it.isFinite()) it else 0.0 },
                    workerCount = if (rec.has("workerCount") && !rec.isNull("workerCount")) rec.optInt("workerCount") else null,
                    customHours = if (rec.has("customHours") && !rec.isNull("customHours")) rec.optDouble("customHours") else null,
                    workerName = if (rec.has("workerName") && !rec.isNull("workerName")) rec.optString("workerName") else null,
                    gardenOwnerName = if (rec.has("gardenOwnerName") && !rec.isNull("gardenOwnerName")) rec.optString("gardenOwnerName") else null,
                    adminSalarySnapshot = if (rec.has("adminSalarySnapshot") && !rec.isNull("adminSalarySnapshot")) rec.optDouble("adminSalarySnapshot") else null,
                    overtimeRateSnapshot = if (rec.has("overtimeRateSnapshot") && !rec.isNull("overtimeRateSnapshot")) rec.optDouble("overtimeRateSnapshot") else null,
                    jobType = if (rec.has("jobType") && !rec.isNull("jobType")) rec.optString("jobType") else null,
                )
            }
        } catch (_: Throwable) {}
        return out
    }

    private fun attendanceToJson(map: Map<String, DayRecord>): String =
        JSONObject().apply {
            map.forEach { (date, rec) ->
                put(date, JSONObject().apply {
                    put("status", rec.status.raw)
                    put("overtimeHours", rec.overtimeHours)
                    if (rec.workerCount != null) put("workerCount", rec.workerCount)
                    if (rec.customHours != null) put("customHours", rec.customHours)
                    if (rec.workerName != null) put("workerName", rec.workerName)
                    if (rec.gardenOwnerName != null) put("gardenOwnerName", rec.gardenOwnerName)
                    if (rec.adminSalarySnapshot != null) put("adminSalarySnapshot", rec.adminSalarySnapshot)
                    if (rec.overtimeRateSnapshot != null) put("overtimeRateSnapshot", rec.overtimeRateSnapshot)
                    if (rec.jobType != null) put("jobType", rec.jobType)
                })
            }
        }.toString()

    private fun loadAttendance(uid: String, wid: String, gid: String, jobType: String?): Map<String, DayRecord> {
        val legacy = parseAttendance(prefs.getString(workerKeys.lcAttendance(uid, wid, gid), null))
        if (!isSeparateAttendanceJob(jobType)) return legacy

        val legacyForJob = legacy.filterValues { it.jobType == jobType }
        val separate = parseAttendance(prefs.getString(workerKeys.haiNgayAttendance(uid, wid, gid, jobType!!), null))
        return LinkedHashMap<String, DayRecord>().apply {
            putAll(legacyForJob)
            putAll(separate)
        }
    }

    private fun saveAttendance(uid: String, wid: String, gid: String, jobType: String?, map: Map<String, DayRecord>) {
        val key = if (isSeparateAttendanceJob(jobType)) {
            workerKeys.haiNgayAttendance(uid, wid, gid, jobType!!)
        } else {
            workerKeys.lcAttendance(uid, wid, gid)
        }
        prefs.edit().putString(key, attendanceToJson(map)).apply()
    }

    private fun loadRecordedDates(uid: String, wid: String, gid: String, jobType: String?): List<String> {
        val dates = mutableSetOf<String>()
        try {
            val raw = prefs.getString(KEYS.dbRecords, "[]") ?: "[]"
            val arr = JSONArray(raw)
            val wantedJob = normalizeJobType(jobType)
            for (i in 0 until arr.length()) {
                val rec = arr.optJSONObject(i) ?: continue
                val d = rec.optString("date", "")
                if (
                    rec.optInt("workerId").toString() == wid &&
                    rec.optInt("gardenOwnerId").toString() == gid &&
                    normalizeJobType(rec.optString("jobType", null)) == wantedJob &&
                    d.isNotEmpty()
                ) {
                    dates.add(d.take(10))
                }
            }
        } catch (_: Throwable) {}

        val att = loadAttendance(uid, wid, gid, jobType)
        att.forEach { (date, rec) ->
            if (rec.status == DayStatus.Worked) dates.add(date.take(10))
        }
        return dates.sorted()
    }

    private fun periodsToJson(list: List<WorkPeriod>): String =
        JSONArray().apply {
            list.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("startDate", p.startDate)
                    put("endDate", p.endDate)
                    if (p.dates != null) put("dates", JSONArray().apply { p.dates.forEach { put(it) } })
                    if (p.boundarySource != null) put("boundarySource", p.boundarySource)
                })
            }
        }.toString()

    private fun loadPeriods(uid: String, wid: String, gid: String, jobType: String?): List<WorkPeriod> {
        return try {
            val key = if (isSeparateAttendanceJob(jobType)) {
                workerKeys.khoanPeriods(jobType!!, uid, wid, gid)
            } else {
                workerKeys.lcPeriods(uid, wid, gid)
            }
            val rawStr = prefs.getString(key, null) ?: return emptyList()
            val arr = JSONArray(rawStr)
            val normalized = List(arr.length()) { i ->
                val obj = arr.optJSONObject(i) ?: return@List null
                val dates = obj.optJSONArray("dates")?.let { da ->
                    List(da.length()) { di -> da.optString(di).take(10) }.distinct().sorted()
                }
                WorkPeriod(
                    id = obj.optString("id"),
                    startDate = obj.optString("startDate").take(10),
                    endDate = obj.optString("endDate").take(10),
                    dates = dates,
                    boundarySource = if (obj.has("boundarySource") && !obj.isNull("boundarySource")) obj.optString("boundarySource") else null,
                )
            }.filterNotNull()

            val recordedDates = loadRecordedDates(uid, wid, gid, jobType)
            val repaired = normalized.mapIndexed { index, period ->
                val previousEnd = if (index > 0) normalized[index - 1].endDate else null
                val sourceDates = if (!period.dates.isNullOrEmpty()) {
                    period.dates
                } else {
                    recordedDates.filter { d ->
                        d <= period.endDate && (previousEnd == null || d > previousEnd)
                    }
                }
                if (sourceDates.isEmpty()) return@mapIndexed period

                val legacyEndWasToday = period.boundarySource == null && period.endDate == todayKey()
                val dates = if (legacyEndWasToday) {
                    val acc = mutableListOf<String>()
                    for (d in sourceDates) {
                        if (acc.isEmpty() || isNextCalendarDate(acc.last(), d)) acc.add(d)
                    }
                    acc
                } else {
                    sourceDates
                }
                val repairedEndDate = if (legacyEndWasToday && dates.isNotEmpty()) dates.last() else period.endDate
                period.copy(
                    startDate = dates.first(),
                    endDate = repairedEndDate,
                    dates = dates,
                    boundarySource = if (legacyEndWasToday) "migrated" else period.boundarySource,
                )
            }

            if (repaired != normalized) {
                prefs.edit().putString(key, periodsToJson(repaired)).apply()
            }
            repaired
        } catch (_: Throwable) {
            emptyList()
        }
    }

    var attendance: Map<String, DayRecord> by mutableStateOf(
        loadAttendance(getUid(), getWid(), getGid(), appState.jobType),
    )
        private set

    var adminSalary: Int by mutableIntStateOf(
        prefs.getString(workerKeys.adminSalary(getUid(), getWid()), "200")?.toIntOrNull() ?: 200,
    )
        private set

    var overtimeRate: Int by mutableIntStateOf(
        prefs.getString(workerKeys.overtimeRate(getUid(), getWid()), "30")?.toIntOrNull() ?: 30,
    )
        private set

    var currentOvertimeHours: Double by mutableDoubleStateOf(0.0)
        private set

    var periods: List<WorkPeriod> by mutableStateOf(
        loadPeriods(getUid(), getWid(), getGid(), appState.jobType),
    )
        private set

    fun reload() {
        val u = getUid()
        val w = getWid()
        val g = getGid()
        val jt = appState.jobType
        attendance = loadAttendance(u, w, g, jt)
        periods = loadPeriods(u, w, g, jt)
        adminSalary = prefs.getString(workerKeys.adminSalary(u, w), "200")?.toIntOrNull() ?: 200
        overtimeRate = prefs.getString(workerKeys.overtimeRate(u, w), "30")?.toIntOrNull() ?: 30
        currentOvertimeHours = 0.0
    }

    fun markDay(
        date: String,
        status: DayStatus,
        overtimeHours: Double = 0.0,
        workerCount: Int? = null,
        customHours: Double? = null,
        workerName: String? = null,
        gardenOwnerName: String? = null,
        salarySnap: Double? = null,
        otRateSnap: Double? = null,
        jobTypeArg: String? = null,
    ) {
        val u = getUid()
        val w = getWid()
        val g = getGid()
        val jt = appState.jobType
        val effectiveJobType = jobTypeArg ?: if (isSeparateAttendanceJob(jt)) jt else "lam_cong"
        val existing = attendance[date]
        val record = DayRecord(
            status = status,
            overtimeHours = if (customHours != null) 0.0 else overtimeHours,
            workerCount = workerCount ?: existing?.workerCount,
            customHours = customHours,
            workerName = workerName ?: existing?.workerName,
            gardenOwnerName = gardenOwnerName ?: existing?.gardenOwnerName,
            adminSalarySnapshot = salarySnap ?: existing?.adminSalarySnapshot,
            overtimeRateSnapshot = otRateSnap ?: existing?.overtimeRateSnapshot,
            jobType = effectiveJobType,
        )
        val updated = LinkedHashMap(attendance).apply { put(date, record) }
        attendance = updated
        saveAttendance(u, w, g, effectiveJobType, updated)
    }

    fun setAdminSalaryDisplay(v: Int) {
        adminSalary = v
    }

    fun setOvertimeRateDisplay(v: Int) {
        overtimeRate = v
    }

    fun unmarkDay(date: String) {
        val u = getUid()
        val w = getWid()
        val g = getGid()
        val jt = appState.jobType
        val updated = LinkedHashMap(attendance).apply { remove(date) }
        attendance = updated
        saveAttendance(u, w, g, jt, updated)
        if (isSeparateAttendanceJob(jt)) {
            val legacyKey = workerKeys.lcAttendance(u, w, g)
            val legacy = parseAttendance(prefs.getString(legacyKey, null))
            if (legacy[date]?.jobType == jt) {
                legacy.remove(date)
                prefs.edit().putString(legacyKey, attendanceToJson(legacy)).apply()
            }
        }
    }

    fun resetAll() {
        val u = getUid()
        val w = getWid()
        val g = getGid()
        val jt = appState.jobType
        attendance = emptyMap()
        val key = if (isSeparateAttendanceJob(jt)) {
            workerKeys.haiNgayAttendance(u, w, g, jt!!)
        } else {
            workerKeys.lcAttendance(u, w, g)
        }
        prefs.edit().remove(key).apply()
        if (isSeparateAttendanceJob(jt)) {
            val legacyKey = workerKeys.lcAttendance(u, w, g)
            val remaining = parseAttendance(prefs.getString(legacyKey, null)).filterValues { it.jobType != jt }
            prefs.edit().putString(legacyKey, attendanceToJson(remaining)).apply()
        }
    }

    fun clearDisplay() {
        attendance = emptyMap()
    }

    @JvmName("updateAdminSalary")
    fun setAdminSalary(v: Int) {
        val u = getUid()
        val w = getWid()
        adminSalary = v
        prefs.edit().putString(workerKeys.adminSalary(u, w), v.toString()).apply()
    }

    @JvmName("updateOvertimeRate")
    fun setOvertimeRate(v: Int) {
        val u = getUid()
        val w = getWid()
        overtimeRate = v
        prefs.edit().putString(workerKeys.overtimeRate(u, w), v.toString()).apply()
    }

    @JvmName("updateCurrentOvertimeHours")
    fun setCurrentOvertimeHours(h: Double) {
        currentOvertimeHours = h
    }

    fun updateDayWorkerCount(date: String, count: Int): Boolean {
        val u = getUid()
        val w = getWid()
        val g = getGid()
        val existing = attendance[date] ?: return false
        val updated = LinkedHashMap(attendance).apply { put(date, existing.copy(workerCount = count)) }
        attendance = updated
        saveAttendance(u, w, g, appState.jobType, updated)
        return true
    }

    fun endPeriod(endDate: String, sourceDates: List<String>? = null): Boolean {
        val u = getUid()
        val w = getWid()
        val g = getGid()
        val jt = appState.jobType

        val periodDates = sourceDates ?: attendance
            .filterValues { it.jobType.isNullOrEmpty() || it.jobType == "lam_cong" }
            .keys.sorted()
        val allRecordedDates = loadRecordedDates(u, w, g, jt)
        val completePeriodDates = (allRecordedDates + periodDates.map { it.take(10) }).distinct().sorted()

        val startDate = if (periods.isEmpty()) {
            if (completePeriodDates.isEmpty()) return false
            completePeriodDates.first()
        } else {
            val lastEnd = periods.last().endDate
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = fmt.parse(lastEnd.take(10)) ?: return false
            val cal = Calendar.getInstance().apply {
                time = parsed
                add(Calendar.DAY_OF_MONTH, 1)
            }
            fmt.format(cal.time)
        }

        val workedInRange = completePeriodDates.filter { it >= startDate && it <= endDate }
        if (workedInRange.isEmpty()) return false

        val newPeriod = WorkPeriod(
            id = "period_${System.currentTimeMillis()}",
            startDate = startDate,
            endDate = endDate,
            dates = workedInRange.distinct().sorted(),
            boundarySource = "selected",
        )

        val updatedPeriods = periods + newPeriod
        periods = updatedPeriods
        val key = if (isSeparateAttendanceJob(jt)) {
            workerKeys.khoanPeriods(jt!!, u, w, g)
        } else {
            workerKeys.lcPeriods(u, w, g)
        }
        prefs.edit().putString(key, periodsToJson(updatedPeriods)).apply()
        return true
    }
}

val LocalLamCong = staticCompositionLocalOf<LamCongStateHolder> {
    error("useLamCong must be inside LamCongProvider")
}

@Composable
fun LamCongProvider(
    state: LamCongStateHolder,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLamCong provides state, content = content)
}

@Composable
fun useLamCong(): LamCongStateHolder = LocalLamCong.current
