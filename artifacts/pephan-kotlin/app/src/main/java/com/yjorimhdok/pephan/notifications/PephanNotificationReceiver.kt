package com.yjorimhdok.pephan.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Nhận sự kiện từ AlarmManager, khởi động lại máy, và các nút bấm trực tiếp
 * trên thanh thông báo / màn hình khóa (Chấm công, Nghỉ, Tăng ca, chọn 1..6 tiếng).
 */
class PephanNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val appCtx = context.applicationContext
        val prefs = PephanNotificationScheduler.prefs(appCtx)
        val dateStr = intent.getStringExtra(PephanNotificationScheduler.EXTRA_DATE)
            ?.takeIf { it.isNotEmpty() }
            ?: PephanNotificationScheduler.todayKey()

        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                PephanNotificationScheduler.initialize(appCtx)
            }

            PephanNotificationScheduler.ACTION_DAILY_LAM_CONG_REMINDER -> {
                if (!PephanNotificationScheduler.isLamCongEnabled(prefs)) return
                val today = PephanNotificationScheduler.todayKey()
                if (!PephanNotificationScheduler.isDateMarked(prefs, today)) {
                    PephanNotificationScheduler.postLamCongAttendanceNotification(appCtx, today)
                }
                PephanNotificationScheduler.scheduleDailyLamCongReminder(appCtx)
            }

            PephanNotificationScheduler.ACTION_AUTO_MARK_ABSENT -> {
                if (!PephanNotificationScheduler.isAutoAbsentEnabled(prefs)) return
                // Chỉ đánh dấu Nghỉ các ngày đã kết thúc (sau 23:59 / đã sang ngày mới)
                PephanNotificationScheduler.autoMarkMissedLamCongDays(appCtx, includeToday = false)
                PephanNotificationScheduler.scheduleDailyAutoAbsentCheck(appCtx)
            }

            PephanNotificationScheduler.ACTION_HAI_KHOAN_RANKING_DUE -> {
                if (!PephanNotificationScheduler.isRankingEnabled(prefs)) return
                PephanNotificationScheduler.postHaiKhoanRankingNotification(appCtx, dateStr)
            }

            PephanNotificationScheduler.ACTION_ATTENDANCE_WORKED -> {
                val ok = PephanNotificationScheduler.recordAttendance(
                    prefs = prefs,
                    dateStr = dateStr,
                    status = "worked",
                    overtimeHours = 0.0,
                )
                if (ok) {
                    PephanNotificationScheduler.postAttendanceConfirmationNotification(
                        context = appCtx,
                        title = "Đã chấm công thành công",
                        body = "Ngày ${shortDate(dateStr)}: Đã ghi nhận đi làm.",
                    )
                }
            }

            PephanNotificationScheduler.ACTION_ATTENDANCE_ABSENT -> {
                val ok = PephanNotificationScheduler.recordAttendance(
                    prefs = prefs,
                    dateStr = dateStr,
                    status = "absent",
                    overtimeHours = 0.0,
                )
                if (ok) {
                    PephanNotificationScheduler.postAttendanceConfirmationNotification(
                        context = appCtx,
                        title = "Đã đánh dấu Nghỉ",
                        body = "Ngày ${shortDate(dateStr)}: Đã ghi nhận nghỉ.",
                    )
                }
            }

            PephanNotificationScheduler.ACTION_ATTENDANCE_OVERTIME_PROMPT -> {
                PephanNotificationScheduler.recordAttendance(
                    prefs = prefs,
                    dateStr = dateStr,
                    status = "worked",
                    overtimeHours = 0.0,
                )
                PephanNotificationScheduler.postLamCongOvertimeHoursNotification(appCtx, dateStr)
            }

            PephanNotificationScheduler.ACTION_ATTENDANCE_SET_OVERTIME_HOURS -> {
                val hours = intent.getIntExtra(PephanNotificationScheduler.EXTRA_HOURS, 1).coerceIn(1, 24)
                val ok = PephanNotificationScheduler.recordAttendance(
                    prefs = prefs,
                    dateStr = dateStr,
                    status = "worked",
                    overtimeHours = hours.toDouble(),
                )
                if (ok) {
                    PephanNotificationScheduler.postAttendanceConfirmationNotification(
                        context = appCtx,
                        title = "Đã xác nhận tăng ca",
                        body = "Ngày ${shortDate(dateStr)}: Làm công + ${hours}h tăng ca.",
                    )
                }
            }
        }
    }

    private fun shortDate(dateStr: String): String = try {
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val d = inFmt.parse(dateStr.take(10))
        if (d != null) outFmt.format(d) else dateStr
    } catch (_: Throwable) {
        dateStr
    }
}
