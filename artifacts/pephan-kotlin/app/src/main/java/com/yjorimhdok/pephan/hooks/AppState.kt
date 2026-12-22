package com.yjorimhdok.pephan.hooks

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.userKeys
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Port 1:1 từ: artifacts/pephan/src/hooks/use-app-state.tsx
 */
@Stable
class AppStateHolder(private val prefs: SharedPreferences) {
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun getUid(): String =
        try {
            prefs.getString(KEYS.currentUid, null)?.takeIf { it.isNotEmpty() } ?: "guest"
        } catch (_: Throwable) {
            "guest"
        }

    private fun loadPriceForWorker(uid: String, id: Int?): Double? {
        if (id == null || id == 0) return null
        val saved = prefs.getString(userKeys.price(uid, id), null) ?: return null
        return saved.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    var workerId: Int? by mutableStateOf(
        prefs.getString(userKeys.workerId(getUid()), null)?.toIntOrNull(),
    )
        private set

    var gardenOwnerId: Int? by mutableStateOf(
        prefs.getString(userKeys.gardenId(getUid()), null)?.toIntOrNull(),
    )
        private set

    var selectedDate: String by mutableStateOf(dateFmt.format(Date()))

    var jobType: String? by mutableStateOf(
        prefs.getString(userKeys.jobType(getUid()), null)?.takeIf { it.isNotEmpty() },
    )
        private set

    var selectedPrice: Double? by mutableStateOf(
        loadPriceForWorker(
            getUid(),
            prefs.getString(userKeys.workerId(getUid()), null)?.toIntOrNull(),
        ),
    )
        private set

    var historyHighlight: String? by mutableStateOf(null)

    var workerCount: Int by mutableIntStateOf(
        prefs.getString(userKeys.workerCount(getUid()), null)?.toIntOrNull() ?: 1,
    )
        private set

    var onWorkerChanged: (() -> Unit)? = null
    var onGardenChanged: (() -> Unit)? = null

    @JvmName("updateWorkerId")
    fun setWorkerId(id: Int?) {
        val u = getUid()
        workerId = id
        prefs.edit().apply {
            if (id != null && id != 0) putString(userKeys.workerId(u), id.toString())
            else remove(userKeys.workerId(u))
        }.apply()
        selectedPrice = loadPriceForWorker(u, id)
        onWorkerChanged?.invoke()
    }

    @JvmName("updateGardenOwnerId")
    fun setGardenOwnerId(id: Int?) {
        val u = getUid()
        gardenOwnerId = id
        prefs.edit().apply {
            if (id != null && id != 0) putString(userKeys.gardenId(u), id.toString())
            else remove(userKeys.gardenId(u))
        }.apply()
        onGardenChanged?.invoke()
    }

    @JvmName("updateJobType")
    fun setJobType(type: String?) {
        val u = getUid()
        jobType = type
        prefs.edit().apply {
            if (!type.isNullOrEmpty()) putString(userKeys.jobType(u), type)
            else remove(userKeys.jobType(u))
        }.apply()
    }

    fun setSelectedPrice(price: Double) {
        val u = getUid()
        selectedPrice = price
        val wId = workerId
        if (wId != null && wId != 0) {
            prefs.edit().putString(userKeys.price(u, wId), price.toString()).apply()
        }
    }

    @JvmName("updateWorkerCount")
    fun setWorkerCount(count: Int) {
        val u = getUid()
        val clamped = count.coerceIn(1, 15)
        workerCount = clamped
        prefs.edit().putString(userKeys.workerCount(u), clamped.toString()).apply()
    }

    fun reloadForUidChanged() {
        val newUid = getUid()
        val wId = prefs.getString(userKeys.workerId(newUid), null)?.toIntOrNull()
        workerId = wId
        gardenOwnerId = prefs.getString(userKeys.gardenId(newUid), null)?.toIntOrNull()
        jobType = prefs.getString(userKeys.jobType(newUid), null)?.takeIf { it.isNotEmpty() }
        selectedPrice = loadPriceForWorker(newUid, wId)
        selectedDate = dateFmt.format(Date())
        workerCount = prefs.getString(userKeys.workerCount(newUid), null)?.toIntOrNull() ?: 1
    }
}

val LocalAppState = staticCompositionLocalOf<AppStateHolder> {
    error("useAppState must be used within AppProvider")
}

@Composable
fun AppProvider(
    state: AppStateHolder,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalAppState provides state, content = content)
}

@Composable
fun useAppState(): AppStateHolder = LocalAppState.current
