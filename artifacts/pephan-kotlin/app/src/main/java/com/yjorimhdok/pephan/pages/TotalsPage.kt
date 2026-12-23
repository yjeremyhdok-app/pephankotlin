package com.yjorimhdok.pephan.pages

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yjorimhdok.pephan.components.GardenSwitchFAB
import com.yjorimhdok.pephan.components.SwitchFAB
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.lib.SoundEngine
import com.yjorimhdok.pephan.pages.totals.CombineTotals
import com.yjorimhdok.pephan.pages.totals.HaiKhoanTotals
import com.yjorimhdok.pephan.pages.totals.LamCongTotals
import com.yjorimhdok.pephan.pages.totals.TotalsValidationToast
import com.yjorimhdok.pephan.pages.totals.totalsLoadCombineMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Port 1:1 từ TotalsPage trong: artifacts/pephan/src/pages/totals.tsx (lines 6812–6825).
 */
@Composable
fun TotalsPage(
    prefs: SharedPreferences,
    sound: SoundEngine,
    currentRoute: String = "/totals",
    onDayDeductChanged: () -> Unit = {},
    onRecordsChanged: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val appState = useAppState()
    val jobType = appState.jobType
    val combineMode = remember(prefs, jobType) { totalsLoadCombineMode(prefs) }
    val scope = rememberCoroutineScope()

    var toastMsg by remember { mutableStateOf<String?>(null) }
    val showToast: (String) -> Unit = { msg ->
        toastMsg = msg
        scope.launch {
            delay(2500L)
            if (toastMsg == msg) toastMsg = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 142.dp),
        ) {
            when {
                combineMode.enabled && combineMode.jobs.isNotEmpty() -> {
                    CombineTotals(prefs = prefs)
                }
                jobType == "lam_cong" -> {
                    LamCongTotals(
                        prefs = prefs,
                        onDayDeductChanged = onDayDeductChanged,
                        onShowToast = showToast,
                    )
                }
                else -> {
                    HaiKhoanTotals(
                        prefs = prefs,
                        onDayDeductChanged = onDayDeductChanged,
                        onShowToast = showToast,
                    )
                }
            }
        }

        // Validation Toast floating above dock
        if (!toastMsg.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 156.dp),
                contentAlignment = Alignment.Center,
            ) {
                TotalsValidationToast(message = toastMsg)
            }
        }

        SwitchFAB(
            prefs = prefs,
            sound = sound,
            currentRoute = currentRoute,
            onRecordsChanged = onRecordsChanged,
        )
        GardenSwitchFAB(
            prefs = prefs,
            sound = sound,
        )
    }
}
