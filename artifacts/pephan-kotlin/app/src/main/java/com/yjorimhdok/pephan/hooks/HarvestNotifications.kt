package com.yjorimhdok.pephan.hooks

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.notifKeys
import kotlinx.coroutines.delay
import org.json.JSONArray
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

/**
 * Port 1:1 từ: artifacts/pephan/src/hooks/use-harvest-notifications.ts
 */

private const val MIN_INTERVAL_MS = 3L * 60L * 1000L
private const val MAX_INTERVAL_MS = 8L * 60L * 1000L
private const val CHANNEL_ID = "pephan_harvest_updates"

private data class TodayWorkerStat(
    val id: Int,
    val name: String,
    var totalKg: Double,
)

private fun getRandomIntervalMs(): Long =
    (Random.nextDouble() * (MAX_INTERVAL_MS - MIN_INTERVAL_MS) + MIN_INTERVAL_MS).toLong()

private fun getTodayStats(prefs: SharedPreferences): List<TodayWorkerStat> =
    try {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        val workersArr = JSONArray(prefs.getString(KEYS.dbWorkers, "[]") ?: "[]")
        val recordsArr = JSONArray(prefs.getString(KEYS.dbRecords, "[]") ?: "[]")

        val stats = mutableListOf<TodayWorkerStat>()
        for (i in 0 until workersArr.length()) {
            val w = workersArr.optJSONObject(i) ?: continue
            stats.add(TodayWorkerStat(id = w.optInt("id"), name = w.optString("name", ""), totalKg = 0.0))
        }
        for (i in 0 until recordsArr.length()) {
            val r = recordsArr.optJSONObject(i) ?: continue
            if (r.optString("date") != today) continue
            val wid = r.optInt("workerId")
            val kg = r.optDouble("totalKg", 0.0)
            if (kg.isFinite() && kg > 0.0) {
                stats.find { it.id == wid }?.let { it.totalKg += kg }
            }
        }
        stats.filter { it.totalKg > 0.0 }.sortedByDescending { it.totalKg }
    } catch (_: Throwable) {
        emptyList()
    }

private fun getLang(prefs: SharedPreferences): String =
    try {
        prefs.getString("pephan_language", null)?.takeIf { it.isNotEmpty() } ?: "vi"
    } catch (_: Throwable) {
        "vi"
    }

private fun fKg(n: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    nf.maximumFractionDigits = 1
    return nf.format(n)
}

private fun buildMessage(prefs: SharedPreferences, stats: List<TodayWorkerStat>): String? {
    if (stats.isEmpty()) return null
    val isVi = getLang(prefs) == "vi"
    val rankEmojis = listOf("🏆", "🥈", "🥉")

    val options = mutableListOf<() -> String>()
    stats.take(3).forEachIndexed { i, w ->
        options.add { "${rankEmojis[i]} Top ${i + 1}: ${w.name} — ${fKg(w.totalKg)} kg" }
    }
    stats.forEach { w ->
        options.add {
            if (isVi) "👷 ${w.name} hôm nay: ${fKg(w.totalKg)} kg"
            else "👷 ${w.name} hruê anei: ${fKg(w.totalKg)} kg"
        }
    }
    val total = stats.sumOf { it.totalKg }
    options.add {
        if (isVi) "📊 Tổng hôm nay: ${fKg(total)} kg"
        else "📊 Jih hruê anei: ${fKg(total)} kg"
    }

    return options[Random.nextInt(options.size)]()
}

private fun fireNativeNotif(context: Context, title: String, body: String) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Cập nhật thu hoạch",
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
                nm.createNotificationChannel(channel)
            }
        }
        val smallIconRes = context.resources.getIdentifier(
            "ic_stat_icon_config_sample",
            "drawable",
            context.packageName,
        ).takeIf { it != 0 } ?: android.R.drawable.ic_dialog_info

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(smallIconRes)
            .setColor(Color.parseColor("#3B82F6"))
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(Random.nextInt(1_000_000), notif)
    } catch (_: Throwable) {
        // Silently ignore if notification permission/channel unavailable
    }
}

@Composable
fun HarvestNotificationsEffect(
    isActive: Boolean,
    prefs: SharedPreferences,
    onShowDynamicIsland: (message: String, durationMs: Long) -> Unit,
) {
    val context = LocalContext.current

    LaunchedEffect(isActive) {
        if (!isActive) return@LaunchedEffect
        while (true) {
            delay(getRandomIntervalMs())
            if (!prefs.getBoolean(notifKeys.harvestUpdatesEnabled, false)) continue
            val stats = getTodayStats(prefs)
            val message = buildMessage(prefs, stats) ?: continue
            onShowDynamicIsland(message, 5500L)
            val isVi = getLang(prefs) == "vi"
            val title = if (isVi) "PEPHAN – Cập nhật hôm nay" else "PEPHAN – Rêñ hruê anei"
            fireNativeNotif(context, title, message)
        }
    }
}
