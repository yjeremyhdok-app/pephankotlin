package com.yjorimhdok.pephan.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.yjorimhdok.pephan.MainActivity
import com.yjorimhdok.pephan.R
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.notifKeys
import com.yjorimhdok.pephan.lib.userKeys
import com.yjorimhdok.pephan.lib.workerKeys
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Hệ thống thông báo native trên thanh thông báo & màn hình khóa cho PEPHAN:
 * 1. Nhắc chấm công Làm công hàng ngày với 3 nút: Chấm công | Nghỉ | Tăng ca.
 * 2. Khi bấm Tăng ca, cập nhật ngay thông báo hỏi số tiếng với lựa chọn 1..6 giờ.
 * 3. Tự động đánh dấu Nghỉ (absent) nếu hết ngày mà chưa chấm công.
 * 4. Sau 30 phút kể từ lần sửa số kg cuối cùng ở hái khoán, báo tên người Nhất / Nhì / Bét (không hiện số kg).
 */
object PephanNotificationScheduler {

    const val PREFS_NAME = "pephan_prefs"

    const val CHANNEL_LAM_CONG = "pephan_lam_cong_attendance"
    const val CHANNEL_HAI_KHOAN = "pephan_hai_khoan_ranking"

    const val NOTIF_ID_ATTENDANCE = 4101
    const val NOTIF_ID_AUTO_ABSENT = 4102
    const val NOTIF_ID_RANKING = 4201

    const val ACTION_DAILY_LAM_CONG_REMINDER = "com.yjorimhdok.pephan.action.DAILY_LAM_CONG_REMINDER"
    const val ACTION_AUTO_MARK_ABSENT = "com.yjorimhdok.pephan.action.AUTO_MARK_ABSENT"
    const val ACTION_HAI_KHOAN_RANKING_DUE = "com.yjorimhdok.pephan.action.HAI_KHOAN_RANKING_DUE"
    const val ACTION_ATTENDANCE_WORKED = "com.yjorimhdok.pephan.action.ATTENDANCE_WORKED"
    const val ACTION_ATTENDANCE_ABSENT = "com.yjorimhdok.pephan.action.ATTENDANCE_ABSENT"
    const val ACTION_ATTENDANCE_OVERTIME_PROMPT = "com.yjorimhdok.pephan.action.ATTENDANCE_OVERTIME_PROMPT"
    const val ACTION_ATTENDANCE_SET_OVERTIME_HOURS = "com.yjorimhdok.pephan.action.ATTENDANCE_SET_OVERTIME_HOURS"

    const val EXTRA_DATE = "extra_date"
    const val EXTRA_HOURS = "extra_hours"

    private const val RC_DAILY_REMINDER = 5001
    private const val RC_AUTO_ABSENT = 5002
    private const val RC_RANKING_30M = 5003
    private const val RC_OPEN_APP = 5099
    private const val RC_ACT_WORKED = 5101
    private const val RC_ACT_ABSENT = 5102
    private const val RC_ACT_OVERTIME = 5103
    private const val RC_OT_HOUR_BASE = 5200 // + 1..6

    private const val DEFAULT_REMINDER_HOUR = 18
    private const val DEFAULT_REMINDER_MINUTE = 0
    private const val AUTO_ABSENT_HOUR = 23
    private const val AUTO_ABSENT_MINUTE = 55
    private const val RANKING_DELAY_MS = 30L * 60L * 1000L

    private val OVERTIME_HOUR_BUTTONS = listOf(
        1 to R.id.btn_ot_1,
        2 to R.id.btn_ot_2,
        3 to R.id.btn_ot_3,
        4 to R.id.btn_ot_4,
        5 to R.id.btn_ot_5,
        6 to R.id.btn_ot_6,
    )

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun formatDisplayDate(dateStr: String): String = try {
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val d = inFmt.parse(dateStr.take(10))
        if (d != null) outFmt.format(d) else dateStr
    } catch (_: Throwable) {
        dateStr
    }

    private fun formatShortDate(dateStr: String): String = try {
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("dd/MM", Locale.US)
        val d = inFmt.parse(dateStr.take(10))
        if (d != null) outFmt.format(d) else dateStr
    } catch (_: Throwable) {
        dateStr
    }

    private fun isSeparateAttendanceJob(jobType: String?): Boolean =
        !jobType.isNullOrEmpty() && jobType != "lam_cong"

    private fun activeAttendanceTarget(prefs: SharedPreferences): Triple<String, String, String>? {
        val uid = prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
        val wid = prefs.getString(userKeys.workerId(uid), null)?.takeIf { it.isNotEmpty() } ?: return null
        val gid = prefs.getString(userKeys.gardenId(uid), null)?.takeIf { it.isNotEmpty() } ?: return null
        if (wid == "none" || gid == "none") return null
        return Triple(uid, wid, gid)
    }

    private fun resolveAttendanceJobType(prefs: SharedPreferences, uid: String): String {
        val jt = prefs.getString(userKeys.jobType(uid), null)?.takeIf { it.isNotEmpty() } ?: "lam_cong"
        if (jt == "hai_ca_phe" || jt == "hai_tieu") {
            val mode = prefs.getString(userKeys.haiMode(uid, jt), "khoan") ?: "khoan"
            if (mode == "ngay") return jt
        }
        return "lam_cong"
    }

    private fun attendancePrefsKey(uid: String, wid: String, gid: String, jobType: String): String =
        if (isSeparateAttendanceJob(jobType)) {
            workerKeys.haiNgayAttendance(uid, wid, gid, jobType)
        } else {
            workerKeys.lcAttendance(uid, wid, gid)
        }

    private fun lookupName(prefs: SharedPreferences, key: String, idStr: String): String? {
        return try {
            val arr = JSONArray(prefs.getString(key, "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optInt("id").toString() == idStr) {
                    return obj.optString("name", "").takeIf { it.isNotEmpty() }
                }
            }
            null
        } catch (_: Throwable) {
            null
        }
    }

    fun isDateMarked(prefs: SharedPreferences, dateStr: String): Boolean {
        val target = activeAttendanceTarget(prefs) ?: return false
        val (uid, wid, gid) = target
        val jt = resolveAttendanceJobType(prefs, uid)
        val key = attendancePrefsKey(uid, wid, gid, jt)
        return try {
            val raw = prefs.getString(key, null) ?: return false
            val obj = JSONObject(raw)
            obj.has(dateStr.take(10))
        } catch (_: Throwable) {
            false
        }
    }

    fun recordAttendance(
        prefs: SharedPreferences,
        dateStr: String,
        status: String,
        overtimeHours: Double = 0.0,
    ): Boolean {
        val target = activeAttendanceTarget(prefs) ?: return false
        val (uid, wid, gid) = target
        val jt = resolveAttendanceJobType(prefs, uid)
        val key = attendancePrefsKey(uid, wid, gid, jt)
        val normalizedDate = dateStr.take(10)

        return try {
            val root = try {
                JSONObject(prefs.getString(key, "{}") ?: "{}")
            } catch (_: Throwable) {
                JSONObject()
            }
            val existing = root.optJSONObject(normalizedDate)
            val salary = prefs.getString(workerKeys.adminSalary(uid, wid), "200")?.toDoubleOrNull() ?: 200.0
            val otRate = prefs.getString(workerKeys.overtimeRate(uid, wid), "30")?.toDoubleOrNull() ?: 30.0
            val workerName = existing?.optString("workerName", "")?.takeIf { it.isNotEmpty() }
                ?: lookupName(prefs, KEYS.dbWorkers, wid)
            val gardenOwnerName = existing?.optString("gardenOwnerName", "")?.takeIf { it.isNotEmpty() }
                ?: lookupName(prefs, KEYS.dbGardens, gid)

            val rec = JSONObject().apply {
                put("status", status)
                put("overtimeHours", if (status == "absent") 0.0 else overtimeHours.coerceAtLeast(0.0))
                if (existing != null && existing.has("workerCount") && !existing.isNull("workerCount")) {
                    put("workerCount", existing.optInt("workerCount"))
                }
                if (!workerName.isNullOrEmpty()) put("workerName", workerName)
                if (!gardenOwnerName.isNullOrEmpty()) put("gardenOwnerName", gardenOwnerName)
                put(
                    "adminSalarySnapshot",
                    if (existing != null && existing.has("adminSalarySnapshot") && !existing.isNull("adminSalarySnapshot")) {
                        existing.optDouble("adminSalarySnapshot", salary)
                    } else {
                        salary
                    },
                )
                put(
                    "overtimeRateSnapshot",
                    if (existing != null && existing.has("overtimeRateSnapshot") && !existing.isNull("overtimeRateSnapshot")) {
                        existing.optDouble("overtimeRateSnapshot", otRate)
                    } else {
                        otRate
                    },
                )
                put("jobType", jt)
            }
            root.put(normalizedDate, rec)
            prefs.edit().putString(key, root.toString()).apply()
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        if (nm.getNotificationChannel(CHANNEL_LAM_CONG) == null) {
            val lamCongChannel = NotificationChannel(
                CHANNEL_LAM_CONG,
                "Chấm công Làm công",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Nhắc chấm công, tăng ca và tự động đánh dấu nghỉ trên thanh thông báo & màn hình khóa."
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
            }
            nm.createNotificationChannel(lamCongChannel)
        }

        if (nm.getNotificationChannel(CHANNEL_HAI_KHOAN) == null) {
            val rankingChannel = NotificationChannel(
                CHANNEL_HAI_KHOAN,
                "Xếp hạng Hái khoán",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Thông báo thứ hạng Nhất / Nhì / Bét sau 30 phút biên soạn số kg hái khoán."
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
            }
            nm.createNotificationChannel(rankingChannel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun smallIconRes(context: Context): Int =
        context.applicationInfo.icon.takeIf { it != 0 } ?: android.R.drawable.ic_popup_reminder

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            RC_OPEN_APP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun receiverPendingIntent(
        context: Context,
        requestCode: Int,
        action: String,
        dateStr: String? = null,
        hours: Int? = null,
    ): PendingIntent {
        val intent = Intent(context, PephanNotificationReceiver::class.java).apply {
            this.action = action
            if (dateStr != null) putExtra(EXTRA_DATE, dateStr)
            if (hours != null) putExtra(EXTRA_HOURS, hours)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun setAlarmSafe(am: AlarmManager, triggerAtMs: Long, pi: PendingIntent) {
        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            }
        } catch (_: SecurityException) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            } catch (_: Throwable) {
            }
        } catch (_: Throwable) {
        }
    }

    private fun nextOccurrenceMs(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis + 5_000L) {
            target.add(Calendar.DAY_OF_MONTH, 1)
        }
        return target.timeInMillis
    }

    fun isLamCongEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(notifKeys.lamCongEnabled, false)

    fun isAutoAbsentEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(notifKeys.autoAbsentEnabled, false)

    fun isRankingEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(notifKeys.rankingEnabled, false)

    fun isHarvestUpdatesEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(notifKeys.harvestUpdatesEnabled, false)

    fun setLamCongEnabled(context: Context, enabled: Boolean) {
        val appCtx = context.applicationContext
        prefs(appCtx).edit().putBoolean(notifKeys.lamCongEnabled, enabled).apply()
        if (enabled) {
            ensureChannels(appCtx)
        } else {
            try {
                NotificationManagerCompat.from(appCtx).cancel(NOTIF_ID_ATTENDANCE)
            } catch (_: Throwable) {
            }
        }
        scheduleDailyLamCongReminder(appCtx)
    }

    fun setAutoAbsentEnabled(context: Context, enabled: Boolean) {
        val appCtx = context.applicationContext
        val editor = prefs(appCtx).edit().putBoolean(notifKeys.autoAbsentEnabled, enabled)
        if (enabled) {
            // Avoid retroactively marking earlier days absent when the user newly enables this toggle
            editor.putString(notifKeys.autoAbsentStartDate, todayKey())
        }
        editor.apply()
        if (enabled) {
            ensureChannels(appCtx)
        } else {
            try {
                NotificationManagerCompat.from(appCtx).cancel(NOTIF_ID_AUTO_ABSENT)
            } catch (_: Throwable) {
            }
        }
        scheduleDailyAutoAbsentCheck(appCtx)
    }

    fun setRankingEnabled(context: Context, enabled: Boolean) {
        val appCtx = context.applicationContext
        prefs(appCtx).edit().putBoolean(notifKeys.rankingEnabled, enabled).apply()
        if (enabled) {
            ensureChannels(appCtx)
        } else {
            cancelRankingAlarm(appCtx)
            try {
                NotificationManagerCompat.from(appCtx).cancel(NOTIF_ID_RANKING)
            } catch (_: Throwable) {
            }
        }
    }

    fun setHarvestUpdatesEnabled(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit().putBoolean(notifKeys.harvestUpdatesEnabled, enabled).apply()
    }

    fun cancelRankingAlarm(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = receiverPendingIntent(appCtx, RC_RANKING_30M, ACTION_HAI_KHOAN_RANKING_DUE)
        am.cancel(pi)
    }

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        val p = prefs(appCtx)
        if (p.getString(notifKeys.autoAbsentStartDate, null).isNullOrEmpty()) {
            p.edit().putString(notifKeys.autoAbsentStartDate, todayKey()).apply()
        }
        ensureChannels(appCtx)
        scheduleDailyLamCongReminder(appCtx)
        scheduleDailyAutoAbsentCheck(appCtx)
        if (!isRankingEnabled(p)) {
            cancelRankingAlarm(appCtx)
        }
        autoMarkMissedLamCongDays(appCtx, includeToday = false)
    }

    fun scheduleDailyLamCongReminder(context: Context) {
        val appCtx = context.applicationContext
        val p = prefs(appCtx)
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = receiverPendingIntent(appCtx, RC_DAILY_REMINDER, ACTION_DAILY_LAM_CONG_REMINDER)
        val enabled = isLamCongEnabled(p)
        if (!enabled) {
            am.cancel(pi)
            return
        }
        val hour = p.getInt(notifKeys.lamCongHour, DEFAULT_REMINDER_HOUR)
        val minute = p.getInt(notifKeys.lamCongMinute, DEFAULT_REMINDER_MINUTE)
        setAlarmSafe(am, nextOccurrenceMs(hour, minute), pi)
    }

    fun scheduleDailyAutoAbsentCheck(context: Context) {
        val appCtx = context.applicationContext
        val p = prefs(appCtx)
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = receiverPendingIntent(appCtx, RC_AUTO_ABSENT, ACTION_AUTO_MARK_ABSENT)
        val enabled = isAutoAbsentEnabled(p)
        if (!enabled) {
            am.cancel(pi)
            return
        }
        setAlarmSafe(am, nextOccurrenceMs(AUTO_ABSENT_HOUR, AUTO_ABSENT_MINUTE), pi)
    }

    fun autoMarkMissedLamCongDays(context: Context, includeToday: Boolean): List<String> {
        val appCtx = context.applicationContext
        val p = prefs(appCtx)
        if (!isAutoAbsentEnabled(p)) return emptyList()
        if (activeAttendanceTarget(p) == null) return emptyList()

        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = todayKey()
        val startRaw = p.getString(notifKeys.autoAbsentStartDate, null)?.takeIf { it.isNotEmpty() } ?: run {
            p.edit().putString(notifKeys.autoAbsentStartDate, today).apply()
            if (!includeToday) return emptyList()
            today
        }

        val markedDates = mutableListOf<String>()
        try {
            val startDate = fmt.parse(startRaw.take(10)) ?: return emptyList()
            val endDate = fmt.parse(today) ?: return emptyList()
            val cal = Calendar.getInstance().apply { time = startDate }
            // Cap lookback to 31 days max for safety
            val minCal = Calendar.getInstance().apply {
                time = endDate
                add(Calendar.DAY_OF_MONTH, -31)
            }
            if (cal.before(minCal)) cal.time = minCal.time

            while (cal.time.before(endDate) || (includeToday && fmt.format(cal.time) == today)) {
                val dKey = fmt.format(cal.time)
                if (!isDateMarked(p, dKey)) {
                    if (recordAttendance(p, dKey, status = "absent", overtimeHours = 0.0)) {
                        markedDates.add(dKey)
                    }
                }
                cal.add(Calendar.DAY_OF_MONTH, 1)
            }
        } catch (_: Throwable) {
            return emptyList()
        }

        if (markedDates.isNotEmpty()) {
            postAutoAbsentNotification(appCtx, markedDates)
        }
        return markedDates
    }

    fun postLamCongAttendanceNotification(context: Context, dateStr: String = todayKey()) {
        val appCtx = context.applicationContext
        if (!isLamCongEnabled(prefs(appCtx))) return
        ensureChannels(appCtx)
        if (!canPostNotifications(appCtx)) return

        val workedPi = receiverPendingIntent(appCtx, RC_ACT_WORKED, ACTION_ATTENDANCE_WORKED, dateStr)
        val absentPi = receiverPendingIntent(appCtx, RC_ACT_ABSENT, ACTION_ATTENDANCE_ABSENT, dateStr)
        val overtimePi = receiverPendingIntent(appCtx, RC_ACT_OVERTIME, ACTION_ATTENDANCE_OVERTIME_PROMPT, dateStr)

        val displayDate = formatDisplayDate(dateStr)
        val body = "Hôm nay ($displayDate) bạn có đi làm hay tăng ca không? Nếu không chấm, app sẽ tự đánh dấu Nghỉ cuối ngày."

        val notif = NotificationCompat.Builder(appCtx, CHANNEL_LAM_CONG)
            .setSmallIcon(smallIconRes(appCtx))
            .setColor(Color.parseColor("#EA580C"))
            .setContentTitle("PEPHAN · Chấm công ngày $displayDate")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppPendingIntent(appCtx))
            .setAutoCancel(false)
            .setOnlyAlertOnce(false)
            .addAction(0, "Chấm công", workedPi)
            .addAction(0, "Nghỉ", absentPi)
            .addAction(0, "Tăng ca", overtimePi)
            .build()

        try {
            NotificationManagerCompat.from(appCtx).notify(NOTIF_ID_ATTENDANCE, notif)
        } catch (_: SecurityException) {
        }
    }

    fun postLamCongOvertimeHoursNotification(context: Context, dateStr: String = todayKey()) {
        val appCtx = context.applicationContext
        ensureChannels(appCtx)
        if (!canPostNotifications(appCtx)) return

        val compactViews = RemoteViews(appCtx.packageName, R.layout.notif_overtime_hours_compact).apply {
            setTextViewText(R.id.tv_ot_title, "Tăng ca bao nhiêu tiếng? (${formatShortDate(dateStr)})")
        }
        val expandedViews = RemoteViews(appCtx.packageName, R.layout.notif_overtime_hours).apply {
            setTextViewText(R.id.tv_ot_title, "Tăng ca bao nhiêu tiếng?")
            setTextViewText(R.id.tv_ot_subtitle, "Ngày ${formatDisplayDate(dateStr)} · Chọn số tiếng để xác nhận:")
        }

        OVERTIME_HOUR_BUTTONS.forEach { (hours, viewId) ->
            val pi = receiverPendingIntent(
                appCtx,
                RC_OT_HOUR_BASE + hours,
                ACTION_ATTENDANCE_SET_OVERTIME_HOURS,
                dateStr = dateStr,
                hours = hours,
            )
            compactViews.setOnClickPendingIntent(viewId, pi)
            expandedViews.setOnClickPendingIntent(viewId, pi)
        }

        val notif = NotificationCompat.Builder(appCtx, CHANNEL_LAM_CONG)
            .setSmallIcon(smallIconRes(appCtx))
            .setColor(Color.parseColor("#EA580C"))
            .setContentTitle("Tăng ca bao nhiêu tiếng?")
            .setContentText("Chọn từ 1 đến 6 tiếng để xác nhận ngay")
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(compactViews)
            .setCustomBigContentView(expandedViews)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppPendingIntent(appCtx))
            .setAutoCancel(false)
            .setOnlyAlertOnce(false)
            .build()

        try {
            NotificationManagerCompat.from(appCtx).notify(NOTIF_ID_ATTENDANCE, notif)
        } catch (_: SecurityException) {
        }
    }

    fun postAttendanceConfirmationNotification(
        context: Context,
        title: String,
        body: String,
    ) {
        val appCtx = context.applicationContext
        ensureChannels(appCtx)
        if (!canPostNotifications(appCtx)) return

        val notif = NotificationCompat.Builder(appCtx, CHANNEL_LAM_CONG)
            .setSmallIcon(smallIconRes(appCtx))
            .setColor(Color.parseColor("#16A34A"))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppPendingIntent(appCtx))
            .setAutoCancel(true)
            .setTimeoutAfter(8_000L)
            .build()

        try {
            NotificationManagerCompat.from(appCtx).notify(NOTIF_ID_ATTENDANCE, notif)
        } catch (_: SecurityException) {
        }
    }

    private fun postAutoAbsentNotification(context: Context, dates: List<String>) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return

        val summary = if (dates.size == 1) {
            "Ngày ${formatDisplayDate(dates.first())} chưa chấm công nên app đã tự đánh dấu Nghỉ."
        } else {
            "Đã tự đánh dấu Nghỉ ${dates.size} ngày chưa chấm công (gần nhất ${formatShortDate(dates.last())})."
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_LAM_CONG)
            .setSmallIcon(smallIconRes(context))
            .setColor(Color.parseColor("#6B7280"))
            .setContentTitle("PEPHAN · Tự động đánh dấu Nghỉ")
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppPendingIntent(context))
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_AUTO_ABSENT, notif)
        } catch (_: SecurityException) {
        }
    }

    fun scheduleHaiKhoanRankingAfter30Min(
        context: Context,
        dateStr: String,
        jobType: String?,
        gardenOwnerId: Int?,
    ) {
        val appCtx = context.applicationContext
        val p = prefs(appCtx)
        if (!isRankingEnabled(p)) {
            cancelRankingAlarm(appCtx)
            return
        }
        val normalizedJob = jobType?.takeIf { it.isNotEmpty() } ?: "hai_ca_phe"
        if (normalizedJob == "lam_cong") return

        // If hái cà phê / hái tiêu is in "ngay" mode, skip kg ranking notification
        if (normalizedJob == "hai_ca_phe" || normalizedJob == "hai_tieu") {
            val uid = p.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
            val mode = p.getString(userKeys.haiMode(uid, normalizedJob), "khoan") ?: "khoan"
            if (mode == "ngay") return
        }

        p.edit()
            .putString(notifKeys.lastRankingDate, dateStr.take(10))
            .putString(notifKeys.lastRankingJob, normalizedJob)
            .putInt(notifKeys.lastRankingOwner, gardenOwnerId ?: -1)
            .apply()

        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = receiverPendingIntent(appCtx, RC_RANKING_30M, ACTION_HAI_KHOAN_RANKING_DUE, dateStr.take(10))
        am.cancel(pi)
        setAlarmSafe(am, System.currentTimeMillis() + RANKING_DELAY_MS, pi)
    }

    fun postHaiKhoanRankingNotification(context: Context, overrideDate: String? = null) {
        val appCtx = context.applicationContext
        val p = prefs(appCtx)
        if (!isRankingEnabled(p)) return
        ensureChannels(appCtx)
        if (!canPostNotifications(appCtx)) return

        val dateStr = overrideDate?.takeIf { it.isNotEmpty() }
            ?: p.getString(notifKeys.lastRankingDate, null)?.takeIf { it.isNotEmpty() }
            ?: todayKey()
        val jobFilter = p.getString(notifKeys.lastRankingJob, null)?.takeIf { it.isNotEmpty() }
        val ownerFilter = p.getInt(notifKeys.lastRankingOwner, -1)

        val ranking = computeRankingNamesOnly(p, dateStr, jobFilter, ownerFilter)
        if (ranking.isEmpty()) return

        val body = when (ranking.size) {
            1 -> "Nhất: ${ranking[0]}"
            2 -> "Nhất: ${ranking[0]} · Bét: ${ranking[1]}"
            else -> "Nhất: ${ranking[0]} · Nhì: ${ranking[1]} · Bét: ${ranking.last()}"
        }

        val notif = NotificationCompat.Builder(appCtx, CHANNEL_HAI_KHOAN)
            .setSmallIcon(smallIconRes(appCtx))
            .setColor(Color.parseColor("#EA580C"))
            .setContentTitle("PEPHAN · Xếp hạng hái khoán (${formatShortDate(dateStr)})")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppPendingIntent(appCtx))
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(appCtx).notify(NOTIF_ID_RANKING, notif)
        } catch (_: SecurityException) {
        }
    }

    /**
     * Tính thứ hạng theo tổng sản lượng nhưng chỉ trả về DANH SÁCH TÊN (không trả về số kg).
     */
    private fun computeRankingNamesOnly(
        prefs: SharedPreferences,
        dateStr: String,
        jobFilter: String?,
        ownerFilter: Int,
    ): List<String> {
        return try {
            val workersArr = JSONArray(prefs.getString(KEYS.dbWorkers, "[]") ?: "[]")
            val recordsArr = JSONArray(prefs.getString(KEYS.dbRecords, "[]") ?: "[]")
            val nameMap = mutableMapOf<Int, String>()
            for (i in 0 until workersArr.length()) {
                val w = workersArr.optJSONObject(i) ?: continue
                val id = w.optInt("id")
                val name = w.optString("name", "").trim()
                if (name.isNotEmpty() && !name.startsWith("#")) {
                    nameMap[id] = name
                }
            }

            fun aggregate(useStrictFilter: Boolean): Map<Int, Double> {
                val totals = mutableMapOf<Int, Double>()
                for (i in 0 until recordsArr.length()) {
                    val r = recordsArr.optJSONObject(i) ?: continue
                    val rDate = r.optString("date", "").take(10)
                    if (rDate != dateStr.take(10)) continue
                    val rJob = r.optString("jobType", "hai_ca_phe").ifEmpty { "hai_ca_phe" }
                    if (rJob == "lam_cong") continue
                    if (useStrictFilter) {
                        if (!jobFilter.isNullOrEmpty() && rJob != jobFilter) continue
                        if (ownerFilter > 0 && r.optInt("gardenOwnerId") != ownerFilter) continue
                    }
                    val wid = r.optInt("workerId")
                    if (!nameMap.containsKey(wid)) continue
                    val amount = r.optDouble("totalKg", 0.0)
                    if (amount.isFinite() && amount > 0.0) {
                        totals[wid] = (totals[wid] ?: 0.0) + amount
                    }
                }
                return totals
            }

            val totals = aggregate(useStrictFilter = true).ifEmpty { aggregate(useStrictFilter = false) }
            totals.entries
                .sortedByDescending { it.value }
                .mapNotNull { nameMap[it.key] }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
