package com.yjorimhdok.pephan.pages

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.components.OwnerAvatarIcon
import com.yjorimhdok.pephan.components.ui.ReportModalOpen
import com.yjorimhdok.pephan.components.PinDialog
import com.yjorimhdok.pephan.components.PinDialogFlow
import com.yjorimhdok.pephan.components.WorkerAvatarIcon
import com.yjorimhdok.pephan.components.icons.IcoCaPheLogo
import com.yjorimhdok.pephan.components.icons.IcoCayNong
import com.yjorimhdok.pephan.components.icons.IcoCheck
import com.yjorimhdok.pephan.components.icons.IcoClose
import com.yjorimhdok.pephan.components.icons.IcoCongViec
import com.yjorimhdok.pephan.components.icons.IcoCuoc
import com.yjorimhdok.pephan.components.icons.IcoKetHop
import com.yjorimhdok.pephan.components.icons.IcoPlus
import com.yjorimhdok.pephan.components.icons.IcoScale
import com.yjorimhdok.pephan.components.icons.IcoSua
import com.yjorimhdok.pephan.components.icons.IcoThemChu
import com.yjorimhdok.pephan.components.icons.IcoThemNguoi
import com.yjorimhdok.pephan.components.icons.IcoTieuLogo
import com.yjorimhdok.pephan.components.icons.IcoTinhBao
import com.yjorimhdok.pephan.components.icons.IcoTinhHecta
import com.yjorimhdok.pephan.components.icons.IcoTinhHo
import com.yjorimhdok.pephan.components.icons.IcoTinhKg
import com.yjorimhdok.pephan.components.icons.IcoXoa
import com.yjorimhdok.pephan.components.rememberOwnerAvatar
import com.yjorimhdok.pephan.components.rememberWorkerAvatar
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLamCong
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.AvatarStore
import com.yjorimhdok.pephan.lib.CALC_TYPES
import com.yjorimhdok.pephan.lib.JOB_TYPES
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.lib.hasPin
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import com.yjorimhdok.pephan.components.ui.themeSurface

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/settings.tsx
 */
private data class SettingsCustomJob(
    val key: String,
    val label: String,
    val calcType: String? = null,
)

private data class SettingsCombineMode(
    val enabled: Boolean = false,
    val jobs: List<String> = emptyList(),
)

private data class PendingEntityDelete(
    val id: Int,
    val name: String,
)

private data class PendingJobDelete(
    val key: String,
    val label: String,
)

private fun loadSettingsCombineMode(prefs: SharedPreferences): SettingsCombineMode =
    try {
        val raw = prefs.getString(KEYS.combineMode, null)
        if (raw.isNullOrEmpty()) {
            SettingsCombineMode()
        } else {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("jobs")
            val jobs = if (arr != null) {
                List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotEmpty() }
            } else {
                emptyList()
            }
            SettingsCombineMode(
                enabled = obj.optBoolean("enabled", false),
                jobs = jobs,
            )
        }
    } catch (_: Throwable) {
        SettingsCombineMode()
    }

private fun saveSettingsCombineMode(
    prefs: SharedPreferences,
    mode: SettingsCombineMode,
    onCombineChanged: (() -> Unit)?,
) {
    val obj = JSONObject().apply {
        put("enabled", mode.enabled)
        put("jobs", JSONArray().apply { mode.jobs.forEach { put(it) } })
    }
    prefs.edit().putString(KEYS.combineMode, obj.toString()).apply()
    onCombineChanged?.invoke()
}

private fun loadSettingsCustomJobs(prefs: SharedPreferences): List<SettingsCustomJob> {
    return try {
        val raw = prefs.getString(KEYS.customJobs, null) ?: return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.optJSONObject(i) ?: return@List null
            val key = obj.optString("key")
            val label = obj.optString("label")
            if (key.isEmpty()) return@List null
            val ct = if (obj.has("calcType") && !obj.isNull("calcType")) obj.optString("calcType").takeIf { it.isNotEmpty() } else null
            SettingsCustomJob(key = key, label = label, calcType = ct)
        }.filterNotNull()
    } catch (_: Throwable) {
        emptyList()
    }
}

private fun saveSettingsCustomJobs(prefs: SharedPreferences, jobs: List<SettingsCustomJob>) {
    val arr = JSONArray().apply {
        jobs.forEach { job ->
            put(JSONObject().apply {
                put("key", job.key)
                put("label", job.label)
                if (job.calcType != null) put("calcType", job.calcType) else put("calcType", JSONObject.NULL)
            })
        }
    }
    prefs.edit().putString(KEYS.customJobs, arr.toString()).apply()
}

@Composable
private fun WorkerAvatarPickerButton(
    prefs: SharedPreferences,
    workerId: Int,
    onPick: () -> Unit,
) {
    val avatarSrc = rememberWorkerAvatar(prefs, workerId)
    Box(modifier = Modifier.size(36.dp)) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onPick),
            contentAlignment = Alignment.Center,
        ) {
            WorkerAvatarIcon(
                prefs = prefs,
                size = 36.dp,
                workerId = workerId,
                src = avatarSrc,
                hasExplicitSrc = true,
            )
        }
        if (!avatarSrc.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(CN.ink)
                    .border(1.5.dp, CN.canvas, CircleShape)
                    .clickable { AvatarStore.removeWorkerAvatar(prefs, workerId) },
                contentAlignment = Alignment.Center,
            ) {
                IcoClose(size = 10.dp, tint = CN.inkInverse)
            }
        }
    }
}

@Composable
private fun OwnerAvatarPickerButton(
    prefs: SharedPreferences,
    ownerId: Int,
    onPick: () -> Unit,
) {
    val avatarSrc = rememberOwnerAvatar(prefs, ownerId)
    Box(modifier = Modifier.size(36.dp)) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onPick),
            contentAlignment = Alignment.Center,
        ) {
            OwnerAvatarIcon(
                prefs = prefs,
                size = 36.dp,
                ownerId = ownerId,
                src = avatarSrc,
                hasExplicitSrc = true,
            )
        }
        if (!avatarSrc.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(CN.ink)
                    .border(1.5.dp, CN.canvas, CircleShape)
                    .clickable { AvatarStore.removeOwnerAvatar(prefs, ownerId) },
                contentAlignment = Alignment.Center,
            ) {
                IcoClose(size = 10.dp, tint = CN.inkInverse)
            }
        }
    }
}

@Composable
fun SettingsPage(
    prefs: SharedPreferences,
    onNavigate: (String) -> Unit,
    onCombineChanged: (() -> Unit)? = null,
    onPickWorkerAvatar: ((workerId: Int, onPicked: (String) -> Unit) -> Unit)? = null,
    onPickOwnerAvatar: ((ownerId: Int, onPicked: (String) -> Unit) -> Unit)? = null,
) {
    val appState = useAppState()
    val localData = useLocalData()
    val lamCong = useLamCong()
    val t = useT()

    val workerId = appState.workerId
    val gardenOwnerId = appState.gardenOwnerId
    val jobType = appState.jobType
    val isLamCong = jobType == JOB_TYPES.LAM_CONG

    val workers = localData.workers
    val gardenOwners = localData.gardenOwners

    var pendingDeleteWorker by remember { mutableStateOf<PendingEntityDelete?>(null) }
    var pendingDeleteGarden by remember { mutableStateOf<PendingEntityDelete?>(null) }
    var showPinVerify by remember { mutableStateOf(false) }
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    var newWorkerName by remember { mutableStateOf("") }
    var newGardenName by remember { mutableStateOf("") }

    var editingWorkerId by remember { mutableStateOf<Int?>(null) }
    var editWorkerName by remember { mutableStateOf("") }
    var editingGardenId by remember { mutableStateOf<Int?>(null) }
    var editGardenName by remember { mutableStateOf("") }

    var customJobs by remember { mutableStateOf(loadSettingsCustomJobs(prefs)) }
    var showAddJob by remember { mutableStateOf(false) }
    var newJobName by remember { mutableStateOf("") }
    val newJobFocusRequester = remember { FocusRequester() }
    var pendingDeleteJob by remember { mutableStateOf<PendingJobDelete?>(null) }
    var pendingCalcJobKey by remember { mutableStateOf<String?>(null) }
    var combineMode by remember { mutableStateOf(loadSettingsCombineMode(prefs)) }
    var editingJobKey by remember { mutableStateOf<String?>(null) }
    var editJobName by remember { mutableStateOf("") }
    val editJobFocusRequester = remember { FocusRequester() }
    val workerEditFocusRequester = remember { FocusRequester() }
    val gardenEditFocusRequester = remember { FocusRequester() }

    LaunchedEffect(showAddJob) {
        if (showAddJob) {
            delay(50)
            runCatching { newJobFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(editingJobKey) {
        if (editingJobKey != null) {
            delay(50)
            runCatching { editJobFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(editingWorkerId) {
        if (editingWorkerId != null) {
            delay(50)
            runCatching { workerEditFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(editingGardenId) {
        if (editingGardenId != null) {
            delay(50)
            runCatching { gardenEditFocusRequester.requestFocus() }
        }
    }

    fun requirePin(action: () -> Unit) {
        if (hasPin(prefs)) {
            pendingPinAction = action
            showPinVerify = true
        } else {
            action()
        }
    }

    fun handleSaveWorker(id: Int) {
        val name = editWorkerName.trim()
        if (name.isNotEmpty()) localData.updateWorker(id, name)
        editingWorkerId = null
    }

    fun handleSaveGarden(id: Int) {
        val name = editGardenName.trim()
        if (name.isNotEmpty()) localData.updateGardenOwner(id, name)
        editingGardenId = null
    }

    fun handleStartEditJob(job: SettingsCustomJob) {
        val doEdit = {
            editingJobKey = job.key
            editJobName = job.label
        }
        requirePin(doEdit)
    }

    fun handleSaveJobName(key: String) {
        val label = editJobName.trim()
        if (label.isEmpty()) {
            editingJobKey = null
            return
        }
        val updated = customJobs.map { if (it.key == key) it.copy(label = label) else it }
        customJobs = updated
        saveSettingsCustomJobs(prefs, updated)
        editingJobKey = null
    }

    fun handleAddCustomJob() {
        val label = newJobName.trim()
        if (label.isEmpty()) return
        val key = "custom_${System.currentTimeMillis()}"
        val updated = customJobs + SettingsCustomJob(key = key, label = label, calcType = null)
        customJobs = updated
        saveSettingsCustomJobs(prefs, updated)
        newJobName = ""
        showAddJob = false
        appState.setJobType(key)
        pendingCalcJobKey = key
    }

    fun handleSelectCalcType(calcType: String) {
        val targetKey = pendingCalcJobKey ?: return
        val updated = customJobs.map { if (it.key == targetKey) it.copy(calcType = calcType) else it }
        customJobs = updated
        saveSettingsCustomJobs(prefs, updated)
        pendingCalcJobKey = null
        onNavigate("/")
    }

    fun confirmDeleteCustomJob() {
        val target = pendingDeleteJob ?: return
        val updated = customJobs.filterNot { it.key == target.key }
        customJobs = updated
        saveSettingsCustomJobs(prefs, updated)
        if (jobType == target.key) appState.setJobType(null)
        pendingDeleteJob = null
    }

    fun handleAddWorker() {
        val name = newWorkerName.trim()
        if (name.isEmpty()) return
        localData.createWorker(name)
        newWorkerName = ""
    }

    fun handleAddGarden() {
        val name = newGardenName.trim()
        if (name.isEmpty()) return
        localData.createGardenOwner(name)
        newGardenName = ""
    }

    fun confirmDeleteWorker() {
        val target = pendingDeleteWorker ?: return
        localData.deleteWorker(target.id)
        AvatarStore.removeWorkerAvatar(prefs, target.id)
        if (workerId == target.id) {
            appState.setWorkerId(null)
            lamCong.resetAll()
        }
        pendingDeleteWorker = null
    }

    fun confirmDeleteGarden() {
        val target = pendingDeleteGarden ?: return
        localData.deleteGardenOwner(target.id)
        AvatarStore.removeOwnerAvatar(prefs, target.id)
        if (gardenOwnerId == target.id) {
            appState.setGardenOwnerId(null)
            lamCong.resetAll()
        }
        pendingDeleteGarden = null
    }

    val haiKhoanOptions = listOf(
        Triple(JOB_TYPES.HAI_CA_PHE, t("job_hai_ca_phe"), t("ca_phe_price")),
        Triple(JOB_TYPES.HAI_TIEU, t("job_hai_tieu"), t("tieu_price")),
    )

    val tertiaryColor = CN.tertiary

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ── Title ───────────────────────────────────────────
            Text(
                text = t("settings_title"),
                color = CN.ink,
                fontSize = 32.sp,
                lineHeight = 33.6.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
                fontFamily = CN.fontRounded,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            // ── Job Type ────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(RoundedCornerShape(28.dp), elevation = 6.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(CN.well),
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoCongViec(size = 24.dp, tint = CN.ink)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("job_type_section"),
                            color = CN.ink,
                            fontSize = 16.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                        Text(
                            text = t("change_job"),
                            color = CN.secondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // ── Hái khoán cố định ───────────────
                    haiKhoanOptions.forEach { (key, label, desc) ->
                        val active = jobType == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (active) CN.ink else CN.canvas)
                                .clickable {
                                    appState.setJobType(key)
                                    onNavigate("/")
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (active) Color(0x24FFFFFF) else CN.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (key == JOB_TYPES.HAI_CA_PHE) {
                                    IcoCaPheLogo(size = 24.dp)
                                } else {
                                    IcoTieuLogo(size = 24.dp)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    color = if (active) CN.inkInverse else CN.ink,
                                    fontSize = 15.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = desc,
                                    color = if (active) CN.cardInkMuted else CN.secondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = CN.fontBody,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(CN.accent)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = t("in_use_badge"),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                            }
                        }
                    }

                    // ── Công việc làm khoán ─────────────
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        Text(
                            text = t("custom_job_section").uppercase(),
                            color = CN.secondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            fontFamily = CN.fontRounded,
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            customJobs.forEach { job ->
                                val active = jobType == job.key
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(if (active) CN.ink else CN.canvas),
                                ) {
                                    if (editingJobKey == job.key) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .themeSurface(CircleShape, elevation = 3.dp)
                                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                            ) {
                                                BasicTextField(
                                                    value = editJobName,
                                                    onValueChange = { editJobName = it },
                                                    singleLine = true,
                                                    cursorBrush = SolidColor(CN.ink),
                                                    textStyle = TextStyle(
                                                        color = CN.ink,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        fontFamily = CN.fontBody,
                                                    ),
                                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                                    keyboardActions = KeyboardActions(onDone = { handleSaveJobName(job.key) }),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(editJobFocusRequester),
                                                )
                                            }
                                            val canSave = editJobName.trim().isNotEmpty()
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .alpha(if (canSave) 1f else 0.4f)
                                                    .clip(CircleShape)
                                                    .background(CN.ink)
                                                    .clickable(enabled = canSave) { handleSaveJobName(job.key) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                IcoCheck(size = 16.dp, tint = CN.inkInverse)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(CN.well)
                                                    .clickable { editingJobKey = null },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                IcoClose(size = 16.dp, tint = CN.secondary)
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(end = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable {
                                                        appState.setJobType(job.key)
                                                        onNavigate("/")
                                                    }
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(if (active) Color(0x24FFFFFF) else CN.surface),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    IcoCayNong(
                                                        size = 20.dp,
                                                        tint = if (active) CN.inkInverse else CN.ink,
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = job.label,
                                                        color = if (active) CN.inkInverse else CN.ink,
                                                        fontSize = 14.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    if (!job.calcType.isNullOrEmpty()) {
                                                        val ctLabel = when (job.calcType) {
                                                            CALC_TYPES.HO -> t("calc_type_label_ho")
                                                            CALC_TYPES.SAO_HECTA -> t("calc_type_label_sao")
                                                            CALC_TYPES.BAO -> t("calc_type_label_bao")
                                                            CALC_TYPES.SAN_LUONG_KG -> t("calc_type_label_sl_kg")
                                                            else -> t("calc_type_label_kg")
                                                        }
                                                        Text(
                                                            text = ctLabel,
                                                            color = if (active) CN.cardInkMuted else CN.secondary,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = CN.fontRounded,
                                                        )
                                                    }
                                                }
                                                if (active) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .background(CN.accent)
                                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                                    ) {
                                                        Text(
                                                            text = t("in_use_badge"),
                                                            color = Color.White,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontFamily = CN.fontRounded,
                                                        )
                                                    }
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(if (active) Color(0x24FFFFFF) else CN.surface)
                                                    .clickable { handleStartEditJob(job) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                IcoSua(
                                                    size = 16.dp,
                                                    tint = if (active) CN.inkInverse else CN.secondary,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(CN.accentSoft)
                                                    .clickable {
                                                        pendingDeleteJob = PendingJobDelete(job.key, job.label)
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                IcoXoa(size = 16.dp, tint = CN.accent)
                                            }
                                        }
                                    }
                                }
                            }

                            if (!showAddJob) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .background(CN.canvas)
                                        .drawBehind {
                                            drawRoundRect(
                                                color = tertiaryColor,
                                                style = Stroke(
                                                    width = 1.5.dp.toPx(),
                                                    pathEffect = PathEffect.dashPathEffect(
                                                        floatArrayOf(12f, 8f),
                                                        0f,
                                                    ),
                                                ),
                                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                            )
                                        }
                                        .clickable { showAddJob = true }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                ) {
                                    IcoPlus(size = 16.dp, tint = CN.ink)
                                    Text(
                                        text = t("add_custom_job_btn"),
                                        color = CN.ink,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CN.canvas)
                                        .padding(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .themeSurface(CircleShape, elevation = 3.dp)
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                    ) {
                                        if (newJobName.isEmpty()) {
                                            Text(
                                                text = t("custom_job_name_ph"),
                                                color = CN.tertiary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = CN.fontBody,
                                            )
                                        }
                                        BasicTextField(
                                            value = newJobName,
                                            onValueChange = { newJobName = it },
                                            singleLine = true,
                                            cursorBrush = SolidColor(CN.ink),
                                            textStyle = TextStyle(
                                                color = CN.ink,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = CN.fontBody,
                                            ),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(onDone = { handleAddCustomJob() }),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(newJobFocusRequester),
                                        )
                                    }
                                    val canAdd = newJobName.trim().isNotEmpty()
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (canAdd) CN.ink else CN.well)
                                            .clickable(enabled = canAdd) { handleAddCustomJob() },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IcoCheck(
                                            size = 18.dp,
                                            tint = if (canAdd) CN.inkInverse else CN.tertiary,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .themeSurface(CircleShape, elevation = 3.dp)
                                            .clickable {
                                                showAddJob = false
                                                newJobName = ""
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IcoClose(size = 18.dp, tint = CN.secondary)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 1.dp,
                        color = CN.canvas,
                    )

                    // ── Làm công ────────────────────────
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isLamCong) CN.ink else CN.canvas)
                            .clickable {
                                appState.setJobType(JOB_TYPES.LAM_CONG)
                                onNavigate("/")
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isLamCong) Color(0x24FFFFFF) else CN.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoCuoc(
                                size = 20.dp,
                                tint = if (isLamCong) CN.inkInverse else CN.ink,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("job_lam_cong"),
                                color = if (isLamCong) CN.inkInverse else CN.ink,
                                fontSize = 15.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                            )
                            Text(
                                text = t("lam_cong_sub"),
                                color = if (isLamCong) CN.cardInkMuted else CN.secondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        if (isLamCong) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CN.accent)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = t("in_use_badge"),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                )
                            }
                        }
                    }
                }
            }

            // ── Kết hợp công việc ───────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(RoundedCornerShape(28.dp), elevation = 6.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(CN.well),
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoKetHop(size = 24.dp, tint = CN.ink)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("combine_section"),
                            color = CN.ink,
                            fontSize = 16.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                        Text(
                            text = t("combine_section_desc"),
                            color = CN.secondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }

                    val thumbOffset by animateDpAsState(
                        targetValue = if (combineMode.enabled) 22.dp else 0.dp,
                        animationSpec = tween(200),
                        label = "combineThumb",
                    )
                    Box(
                        modifier = Modifier
                            .width(54.dp)
                            .height(32.dp)
                            .clip(CircleShape)
                            .background(if (combineMode.enabled) CN.accent else CN.well)
                            .clickable {
                                requirePin {
                                    val next = combineMode.copy(enabled = !combineMode.enabled)
                                    combineMode = next
                                    saveSettingsCombineMode(prefs, next, onCombineChanged)
                                }
                            }
                            .padding(3.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(x = thumbOffset)
                                .size(26.dp)
                                .shadow(
                                    elevation = 4.dp,
                                    shape = CircleShape,
                                    ambientColor = Color(0x2415171C),
                                    spotColor = Color(0x2415171C),
                                )
                                .clip(CircleShape)
                                .background(Color.White),
                        )
                    }
                }

                if (hasPin(prefs)) {
                    Text(
                        text = t("combine_pin_hint"),
                        color = CN.tertiary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                if (combineMode.enabled) {
                    val allCombineJobs = listOf(
                        JOB_TYPES.HAI_CA_PHE to t("job_hai_ca_phe"),
                        JOB_TYPES.HAI_TIEU to t("job_hai_tieu"),
                    ) + customJobs.map { it.key to it.label } + listOf(
                        JOB_TYPES.LAM_CONG to t("job_lam_cong"),
                    )

                    HorizontalDivider(thickness = 1.dp, color = CN.canvas)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = t("combine_jobs_label").uppercase(),
                            color = CN.secondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            fontFamily = CN.fontRounded,
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 2.dp),
                        )
                        allCombineJobs.forEach { (key, label) ->
                            val checked = key in combineMode.jobs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (checked) CN.ink else CN.canvas)
                                    .clickable {
                                        val newJobs = if (checked) {
                                            combineMode.jobs.filterNot { it == key }
                                        } else {
                                            combineMode.jobs + key
                                        }
                                        val next = combineMode.copy(jobs = newJobs)
                                        combineMode = next
                                        saveSettingsCombineMode(prefs, next, onCombineChanged)
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (checked) CN.accent else CN.well),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (checked) {
                                        IcoCheck(size = 12.dp, tint = Color.White)
                                    }
                                }
                                Text(
                                    text = label,
                                    color = if (checked) CN.inkInverse else CN.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CN.fontRounded,
                                )
                            }
                        }
                    }
                }
            }

            // ── Workers ─────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(RoundedCornerShape(28.dp), elevation = 6.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(CN.well),
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoThemNguoi(size = 24.dp, tint = CN.ink)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isLamCong) t("manage_workers_lc") else t("manage_workers"),
                            color = CN.ink,
                            fontSize = 16.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                        Text(
                            text = t("worker_placeholder"),
                            color = CN.secondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(CN.well)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        if (newWorkerName.isEmpty()) {
                            Text(
                                text = if (isLamCong) t("worker_placeholder_lc") else t("worker_placeholder"),
                                color = CN.tertiary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                            )
                        }
                        BasicTextField(
                            value = newWorkerName,
                            onValueChange = { newWorkerName = it },
                            singleLine = true,
                            cursorBrush = SolidColor(CN.ink),
                            textStyle = TextStyle(
                                color = CN.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { handleAddWorker() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(CN.ink)
                            .clickable { handleAddWorker() },
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoPlus(size = 20.dp, tint = CN.inkInverse)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 256.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    workers.forEach { w ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(CN.canvas),
                        ) {
                            if (editingWorkerId == w.id) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .themeSurface(CircleShape, elevation = 3.dp)
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                    ) {
                                        BasicTextField(
                                            value = editWorkerName,
                                            onValueChange = { editWorkerName = it },
                                            singleLine = true,
                                            cursorBrush = SolidColor(CN.ink),
                                            textStyle = TextStyle(
                                                color = CN.ink,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFamily = CN.fontBody,
                                            ),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(onDone = { handleSaveWorker(w.id) }),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(workerEditFocusRequester),
                                        )
                                    }
                                    val canSave = editWorkerName.trim().isNotEmpty()
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(CN.ink)
                                            .clickable(enabled = canSave) { handleSaveWorker(w.id) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IcoCheck(size = 16.dp, tint = CN.inkInverse)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(CN.well)
                                            .clickable { editingWorkerId = null },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IcoClose(size = 16.dp, tint = CN.secondary)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    WorkerAvatarPickerButton(
                                        prefs = prefs,
                                        workerId = w.id,
                                        onPick = {
                                            onPickWorkerAvatar?.invoke(w.id) { dataUrl ->
                                                AvatarStore.setWorkerAvatar(prefs, w.id, dataUrl)
                                            }
                                        },
                                    )
                                    Text(
                                        text = w.name,
                                        color = CN.ink,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .themeSurface(CircleShape, elevation = 3.dp)
                                            .clickable {
                                                editingWorkerId = w.id
                                                editWorkerName = w.name
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IcoSua(size = 16.dp, tint = CN.secondary)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(CN.accentSoft)
                                            .clickable {
                                                pendingDeleteWorker = PendingEntityDelete(w.id, w.name)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IcoXoa(size = 16.dp, tint = CN.accent)
                                    }
                                }
                            }
                        }
                    }
                    if (workers.isEmpty()) {
                        Text(
                            text = t("no_workers_yet"),
                            color = CN.tertiary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            }

            // ── Garden Owners ───────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(RoundedCornerShape(28.dp), elevation = 6.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(CN.well),
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoThemChu(size = 24.dp, tint = CN.ink)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isLamCong) t("manage_gardens_lc") else t("manage_gardens"),
                            color = CN.ink,
                            fontSize = 16.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                        )
                        Text(
                            text = t("garden_placeholder"),
                            color = CN.secondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(CN.well)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        if (newGardenName.isEmpty()) {
                            Text(
                                text = if (isLamCong) t("garden_placeholder_lc") else t("garden_placeholder"),
                                color = CN.tertiary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                            )
                        }
                        BasicTextField(
                            value = newGardenName,
                            onValueChange = { newGardenName = it },
                            singleLine = true,
                            cursorBrush = SolidColor(CN.ink),
                            textStyle = TextStyle(
                                color = CN.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { handleAddGarden() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(CN.ink)
                            .clickable { handleAddGarden() },
                        contentAlignment = Alignment.Center,
                    ) {
                        IcoPlus(size = 20.dp, tint = CN.inkInverse)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 256.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    gardenOwners.forEach { g ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(CN.canvas),
                        ) {
                            if (editingGardenId == g.id) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .themeSurface(CircleShape, elevation = 3.dp)
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                    ) {
                                        BasicTextField(
                                            value = editGardenName,
                                            onValueChange = { editGardenName = it },
                                            singleLine = true,
                                            cursorBrush = SolidColor(CN.ink),
                                            textStyle = TextStyle(
                                                color = CN.ink,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFamily = CN.fontBody,
                                            ),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(onDone = { handleSaveGarden(g.id) }),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(gardenEditFocusRequester),
                                        )
                                    }
                                    val canSave = editGardenName.trim().isNotEmpty()
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(CN.ink)
                                            .clickable(enabled = canSave) { handleSaveGarden(g.id) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IcoCheck(size = 16.dp, tint = CN.inkInverse)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(CN.well)
                                            .clickable { editingGardenId = null },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IcoClose(size = 16.dp, tint = CN.secondary)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OwnerAvatarPickerButton(
                                        prefs = prefs,
                                        ownerId = g.id,
                                        onPick = {
                                            onPickOwnerAvatar?.invoke(g.id) { dataUrl ->
                                                AvatarStore.setOwnerAvatar(prefs, g.id, dataUrl)
                                            }
                                        },
                                    )
                                    Text(
                                        text = g.name,
                                        color = CN.ink,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .themeSurface(CircleShape, elevation = 3.dp)
                                            .clickable {
                                                editingGardenId = g.id
                                                editGardenName = g.name
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IcoSua(size = 16.dp, tint = CN.secondary)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(CN.accentSoft)
                                            .clickable {
                                                pendingDeleteGarden = PendingEntityDelete(g.id, g.name)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IcoXoa(size = 16.dp, tint = CN.accent)
                                    }
                                }
                            }
                        }
                    }
                    if (gardenOwners.isEmpty()) {
                        Text(
                            text = t("no_gardens_yet"),
                            color = CN.tertiary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            }
        }

        // ── Xác nhận xoá người làm ─────────────────────────
        val workerDeleteStats = remember(pendingDeleteWorker, localData.allRecords) {
            val target = pendingDeleteWorker ?: return@remember null
            val recs = localData.allRecords.filter { it.workerId == target.id }
            DeleteEntityStats(
                recordCount = recs.size,
                dayCount = recs.map { it.date }.distinct().size,
                totalKg = recs.sumOf { it.totalKg },
                relatedCount = recs.map { it.gardenOwnerId }.distinct().size,
                relatedLabel = t("del_stat_gardens"),
            )
        }
        SettingsConfirmDeleteModal(
            visible = pendingDeleteWorker != null,
            title = t("del_worker_title"),
            itemName = pendingDeleteWorker?.name.orEmpty(),
            roleLabel = if (isLamCong) t("worker_label_lc") else t("worker_label"),
            message = t("confirm_del_worker"),
            cancelLabel = t("del_job_cancel"),
            confirmLabel = t("del_job_confirm"),
            isActiveSelection = pendingDeleteWorker != null && workerId == pendingDeleteWorker?.id,
            requiresPin = pendingDeleteWorker != null && hasPin(prefs),
            stats = workerDeleteStats,
            avatar = pendingDeleteWorker?.let { target ->
                { WorkerAvatarIcon(prefs = prefs, size = 48.dp, workerId = target.id) }
            },
            t = t,
            onDismiss = { pendingDeleteWorker = null },
            onConfirm = { requirePin { confirmDeleteWorker() } },
        )

        // ── Xác nhận xoá chủ vườn ──────────────────────────
        val gardenDeleteStats = remember(pendingDeleteGarden, localData.allRecords) {
            val target = pendingDeleteGarden ?: return@remember null
            val recs = localData.allRecords.filter { it.gardenOwnerId == target.id }
            DeleteEntityStats(
                recordCount = recs.size,
                dayCount = recs.map { it.date }.distinct().size,
                totalKg = recs.sumOf { it.totalKg },
                relatedCount = recs.map { it.workerId }.distinct().size,
                relatedLabel = t("del_stat_workers"),
            )
        }
        SettingsConfirmDeleteModal(
            visible = pendingDeleteGarden != null,
            title = t("del_garden_title"),
            itemName = pendingDeleteGarden?.name.orEmpty(),
            roleLabel = if (isLamCong) t("garden_label_lc") else t("garden_label"),
            message = t("confirm_del_garden"),
            cancelLabel = t("del_job_cancel"),
            confirmLabel = t("del_job_confirm"),
            isActiveSelection = pendingDeleteGarden != null && gardenOwnerId == pendingDeleteGarden?.id,
            requiresPin = pendingDeleteGarden != null && hasPin(prefs),
            stats = gardenDeleteStats,
            avatar = pendingDeleteGarden?.let { target ->
                { OwnerAvatarIcon(prefs = prefs, size = 48.dp, ownerId = target.id) }
            },
            t = t,
            onDismiss = { pendingDeleteGarden = null },
            onConfirm = { requirePin { confirmDeleteGarden() } },
        )

        // ── Xác nhận xoá công việc ──────────────────────────
        SettingsConfirmDeleteModal(
            visible = pendingDeleteJob != null,
            title = t("del_job_title"),
            itemName = pendingDeleteJob?.label.orEmpty(),
            roleLabel = null,
            message = t("del_job_msg"),
            cancelLabel = t("del_job_cancel"),
            confirmLabel = t("del_job_confirm"),
            isActiveSelection = false,
            requiresPin = pendingDeleteJob != null && hasPin(prefs),
            stats = null,
            avatar = null,
            t = t,
            onDismiss = { pendingDeleteJob = null },
            onConfirm = { requirePin { confirmDeleteCustomJob() } },
        )

        // ── Chọn kiểu tính khoán ────────────────────────────
        if (pendingCalcJobKey != null) {
            ReportModalOpen(true)
            Dialog(
                onDismissRequest = {
                    pendingCalcJobKey = null
                    onNavigate("/")
                },
                properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x6115171C))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            pendingCalcJobKey = null
                            onNavigate("/")
                        },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                AnimatedVisibility(
                    visible = pendingCalcJobKey != null,
                    enter = slideInVertically(initialOffsetY = { it }),
                    exit = slideOutVertically(targetOffsetY = { it }),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 448.dp)
                            .shadow(
                                elevation = 24.dp,
                                shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
                                ambientColor = Color(0x1F15171C),
                                spotColor = Color(0x1F15171C),
                            )
                            .themeSurface(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), elevation = 12.dp, strongGlass = true)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {}
                            .navigationBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = 4.dp)
                                .width(40.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(CN.well),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = t("calc_type_dialog_title"),
                                color = CN.ink,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp,
                                fontFamily = CN.fontRounded,
                            )
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .clickable {
                                        pendingCalcJobKey = null
                                        onNavigate("/")
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                IcoClose(size = 16.dp, tint = CN.secondary)
                            }
                        }

                        val calcOpts = listOf(
                            Triple(CALC_TYPES.HO, t("calc_type_ho"), t("calc_type_ho_desc")),
                            Triple(CALC_TYPES.SAO_HECTA, t("calc_type_sao"), t("calc_type_sao_desc")),
                            Triple(CALC_TYPES.KG, t("calc_type_kg"), t("calc_type_kg_desc")),
                            Triple(CALC_TYPES.BAO, t("calc_type_bao"), t("calc_type_bao_desc")),
                            Triple(CALC_TYPES.SAN_LUONG_KG, t("calc_type_sl_kg"), t("calc_type_sl_kg_desc")),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            calcOpts.forEach { (key, title, desc) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CN.canvas)
                                        .clickable { handleSelectCalcType(key) }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .themeSurface(CircleShape, elevation = 3.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        when (key) {
                                            CALC_TYPES.HO -> IcoTinhHo(size = 24.dp, tint = CN.ink)
                                            CALC_TYPES.SAO_HECTA -> IcoTinhHecta(size = 24.dp, tint = CN.ink)
                                            CALC_TYPES.KG -> IcoTinhKg(size = 24.dp, tint = CN.ink)
                                            CALC_TYPES.BAO -> IcoTinhBao(size = 24.dp, tint = CN.ink)
                                            else -> IcoScale(size = 24.dp, tint = CN.ink)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            color = CN.ink,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                        )
                                        Text(
                                            text = desc,
                                            color = CN.secondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = CN.fontBody,
                                            modifier = Modifier.padding(top = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // ── PIN Verify Dialog ──────────────────────────────
        if (showPinVerify) {
            PinDialog(
                prefs = prefs,
                flow = PinDialogFlow.Verify,
                onSuccess = {
                    showPinVerify = false
                    pendingPinAction?.invoke()
                    pendingPinAction = null
                },
                onCancel = {
                    showPinVerify = false
                    pendingPinAction = null
                },
            )
        }
    }
}

private data class DeleteEntityStats(
    val recordCount: Int,
    val dayCount: Int,
    val totalKg: Double,
    val relatedCount: Int,
    val relatedLabel: String,
)

private fun formatDeleteKg(kg: Double): String {
    val rounded = kotlin.math.round(kg * 10.0) / 10.0
    val whole = rounded.toLong()
    val frac = kotlin.math.round((rounded - whole) * 10.0).toInt().let { kotlin.math.abs(it) }
    val wholeStr = whole.toString().reversed().chunked(3).joinToString(".").reversed()
    return if (frac == 0) "$wholeStr kg" else "$wholeStr,$frac kg"
}

@Composable
private fun SettingsConfirmDeleteModal(
    visible: Boolean,
    title: String,
    itemName: String,
    roleLabel: String?,
    message: String,
    cancelLabel: String,
    confirmLabel: String,
    isActiveSelection: Boolean,
    requiresPin: Boolean,
    stats: DeleteEntityStats?,
    avatar: (@Composable () -> Unit)?,
    t: (String) -> String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    if (visible) {
        val hasRecords = (stats?.recordCount ?: 0) > 0
        var acknowledged by remember(visible, itemName, stats?.recordCount) { mutableStateOf(false) }
        val canConfirm = !hasRecords || acknowledged

        ReportModalOpen(true)
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x6B15171C))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(170)) + scaleIn(initialScale = 0.93f),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.93f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 396.dp)
                            .shadow(
                                elevation = CN.dockShadowElevation,
                                shape = RoundedCornerShape(30.dp),
                                ambientColor = CN.dockShadow,
                                spotColor = CN.dockShadow,
                            )
                            .themeSurface(RoundedCornerShape(30.dp), elevation = 8.dp, strongGlass = true)
                            .clip(RoundedCornerShape(30.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {},
                    ) {
                        // Top danger accent bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(CN.accent),
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // Header row with close disc
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 36.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(CN.accentSoft)
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = t("del_irreversible_badge"),
                                            color = CN.accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = CN.fontRounded,
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        text = title,
                                        color = CN.ink,
                                        fontSize = 19.sp,
                                        lineHeight = 23.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.4).sp,
                                        fontFamily = CN.fontRounded,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(34.dp)
                                        .themeSurface(CircleShape, elevation = 3.dp)
                                        .clickable(onClick = onDismiss),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    IcoClose(size = 15.dp, tint = CN.secondary)
                                }
                            }

                            // Entity Identity Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .themeSurface(RoundedCornerShape(22.dp), elevation = 3.dp)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(modifier = Modifier.size(52.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .align(Alignment.Center)
                                            .clip(CircleShape)
                                            .background(if (avatar != null) CN.canvas else CN.accentSoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (avatar != null) {
                                            avatar()
                                        } else {
                                            IcoXoa(size = 24.dp, tint = CN.accent)
                                        }
                                    }
                                    if (avatar != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(CN.accent)
                                                .border(2.dp, CN.surface, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            IcoXoa(size = 11.dp, tint = Color.White)
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    if (!roleLabel.isNullOrEmpty() || isActiveSelection) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            if (!roleLabel.isNullOrEmpty()) {
                                                Text(
                                                    text = roleLabel,
                                                    color = CN.secondary,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = CN.fontRounded,
                                                    maxLines = 1,
                                                )
                                            }
                                            if (isActiveSelection) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(CN.ink)
                                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                                ) {
                                                    Text(
                                                        text = t("del_active_badge"),
                                                        color = CN.inkInverse,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = CN.fontRounded,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = itemName,
                                        color = CN.ink,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            // Real Impact Stats
                            if (stats != null && stats.recordCount > 0) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(CN.canvas)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = t("del_stat_days"),
                                                color = CN.secondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = "${stats.dayCount}",
                                                color = CN.ink,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                maxLines = 1,
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(CN.canvas)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = t("del_stat_kg"),
                                                color = CN.secondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CN.fontRounded,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = formatDeleteKg(stats.totalKg),
                                                color = CN.accent,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = CN.fontRounded,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${stats.recordCount} ${t("del_stat_records")}" +
                                            if (stats.relatedCount > 0) " · ${stats.relatedCount} ${stats.relatedLabel}" else "",
                                        color = CN.secondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = CN.fontRounded,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            } else if (stats != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(CN.canvas)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = t("del_no_data_safe"),
                                        color = CN.secondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = CN.fontBody,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }

                            // Warning callout
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(CN.accentSoft)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = message,
                                        color = CN.accent,
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = CN.fontBody,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (requiresPin) {
                                        Text(
                                            text = t("del_pin_required_hint"),
                                            color = CN.secondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = CN.fontRounded,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }

                            // Accidental-delete confirmation toggle (when entity has saved records)
                            if (hasRecords) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (acknowledged) CN.canvas else CN.well)
                                        .clickable { acknowledged = !acknowledged }
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (acknowledged) CN.accent else CN.surface)
                                            .border(
                                                width = 1.5.dp,
                                                color = if (acknowledged) CN.accent else CN.hairline,
                                                shape = RoundedCornerShape(7.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (acknowledged) {
                                            IcoCheck(size = 13.dp, tint = Color.White)
                                        }
                                    }
                                    Text(
                                        text = t("del_ack_checkbox"),
                                        color = if (acknowledged) CN.ink else CN.secondary,
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            // Action Buttons
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(CN.well)
                                        .clickable(onClick = onDismiss)
                                        .padding(vertical = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = cancelLabel,
                                        color = CN.ink,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .alpha(if (canConfirm) 1f else 0.38f)
                                        .clip(CircleShape)
                                        .background(CN.accent)
                                        .clickable(enabled = canConfirm, onClick = onConfirm)
                                        .padding(vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                ) {
                                    IcoXoa(size = 16.dp, tint = Color.White)
                                    Text(
                                        text = confirmLabel,
                                        color = Color.White,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CN.fontRounded,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
