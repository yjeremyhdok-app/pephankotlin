package com.yjorimhdok.pephan.pages

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.components.icons.IcoCaPheLogo
import com.yjorimhdok.pephan.components.icons.IcoCongViec
import com.yjorimhdok.pephan.components.icons.IcoCuoc
import com.yjorimhdok.pephan.components.icons.IcoLeaf
import com.yjorimhdok.pephan.components.icons.IcoScale
import com.yjorimhdok.pephan.components.icons.IcoTieuLogo
import com.yjorimhdok.pephan.components.icons.IcoTinhBao
import com.yjorimhdok.pephan.components.icons.IcoTinhHecta
import com.yjorimhdok.pephan.components.icons.IcoTinhHo
import com.yjorimhdok.pephan.components.icons.IcoTinhKg
import com.yjorimhdok.pephan.components.icons.IcoXinChao
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.theme.CN
import org.json.JSONArray
import org.json.JSONObject

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/JobSelection.tsx
 */
private const val JS_CUSTOM_JOBS_KEY = "pephan_custom_hai_khoans"

private data class JsCustomJob(val key: String, val label: String, val calcType: String? = null)

private fun loadCustomJobs(prefs: SharedPreferences): List<JsCustomJob> = try {
    val arr = JSONArray(prefs.getString(JS_CUSTOM_JOBS_KEY, "[]") ?: "[]")
    buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                JsCustomJob(
                    key = o.optString("key"),
                    label = o.optString("label"),
                    calcType = if (o.has("calcType") && !o.isNull("calcType")) o.optString("calcType") else null,
                ),
            )
        }
    }
} catch (_: Throwable) {
    emptyList()
}

private fun writeCustomJobs(prefs: SharedPreferences, list: List<JsCustomJob>) {
    val arr = JSONArray()
    list.forEach { j ->
        arr.put(
            JSONObject().apply {
                put("key", j.key)
                put("label", j.label)
                if (j.calcType != null) put("calcType", j.calcType)
            },
        )
    }
    prefs.edit().putString(JS_CUSTOM_JOBS_KEY, arr.toString()).apply()
}

private fun saveCustomJob(prefs: SharedPreferences, label: String): String {
    val key = "custom_${System.currentTimeMillis()}"
    writeCustomJobs(prefs, loadCustomJobs(prefs) + JsCustomJob(key, label))
    return key
}

private fun updateCustomJobCalcType(prefs: SharedPreferences, key: String, calcType: String) {
    writeCustomJobs(
        prefs,
        loadCustomJobs(prefs).map { if (it.key == key) it.copy(calcType = calcType) else it },
    )
}

private fun removeCustomJob(prefs: SharedPreferences, key: String) {
    writeCustomJobs(prefs, loadCustomJobs(prefs).filterNot { it.key == key })
}

private enum class JobStep { Main, HaiKhoan, LamKhoan, CalcType, People, Nickname }

@Composable
private fun JsChevronRight(size: Dp, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawPath(
                Path().apply { moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f) },
                color,
                style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun JsPlusIcon(size: Dp, color: Color, strokeWidth: Float = 2.6f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(12f, 5f), Offset(12f, 19f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(5f, 12f), Offset(19f, 12f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun JsXIcon(size: Dp, color: Color, strokeWidth: Float = 2.5f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun JsCheckIcon(size: Dp, color: Color, strokeWidth: Float = 3f) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawPath(
                Path().apply { moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f) },
                color,
                style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobSelection(
    prefs: SharedPreferences,
    onNavigate: (String) -> Unit,
    onBackToLang: (() -> Unit)? = null,
    onNicknameChanged: ((String) -> Unit)? = null,
) {
    val appState = useAppState()
    val localData = useLocalData()
    val t = useT()

    var step by remember { mutableStateOf(JobStep.Main) }
    var showCustom by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var pendingCustomKey by remember { mutableStateOf<String?>(null) }
    var nicknameInput by remember { mutableStateOf("") }
    var workerInput by remember { mutableStateOf("") }
    var ownerInput by remember { mutableStateOf("") }
    var jobsVersion by remember { mutableIntStateOf(0) }

    val savedCustomJobs = remember(prefs, jobsVersion) { loadCustomJobs(prefs) }
    val workers = localData.workers
    val gardenOwners = localData.gardenOwners

    fun getNickname(): String? = try {
        prefs.getString("pephan_nickname", null)?.takeIf { it.isNotEmpty() }
    } catch (_: Throwable) {
        null
    }

    fun saveNickname(name: String) {
        prefs.edit().putString("pephan_nickname", name).apply()
        onNicknameChanged?.invoke(name)
    }

    fun goToJob(type: String) {
        appState.setJobType(type)
        onNavigate("/")
    }

    fun advanceAfterPeople(targetJob: String?) {
        if (getNickname() == null) {
            step = JobStep.Nickname
            return
        }
        if (targetJob != null) goToJob(targetJob)
    }

    fun selectJob(type: String) {
        val customJob = loadCustomJobs(prefs).find { it.key == type }
        if (customJob != null && customJob.calcType.isNullOrEmpty()) {
            pendingCustomKey = type
            step = JobStep.CalcType
            return
        }
        if (workers.isEmpty() || gardenOwners.isEmpty()) {
            pendingCustomKey = type
            step = JobStep.People
            return
        }
        if (getNickname() == null) {
            pendingCustomKey = type
            step = JobStep.Nickname
            return
        }
        goToJob(type)
    }

    fun handleAddWorker() {
        val name = workerInput.trim()
        if (name.isEmpty()) return
        val created = localData.createWorker(name)
        if (appState.workerId == null) appState.setWorkerId(created.id)
        workerInput = ""
    }

    fun handleAddOwner() {
        val name = ownerInput.trim()
        if (name.isEmpty()) return
        val created = localData.createGardenOwner(name)
        if (appState.gardenOwnerId == null) appState.setGardenOwnerId(created.id)
        ownerInput = ""
    }

    fun handlePeopleContinue() {
        val wName = workerInput.trim()
        if (wName.isNotEmpty()) {
            val created = localData.createWorker(wName)
            if (appState.workerId == null) appState.setWorkerId(created.id)
            workerInput = ""
        }
        val oName = ownerInput.trim()
        if (oName.isNotEmpty()) {
            val created = localData.createGardenOwner(oName)
            if (appState.gardenOwnerId == null) appState.setGardenOwnerId(created.id)
            ownerInput = ""
        }
        advanceAfterPeople(pendingCustomKey)
    }

    fun handleCustomSubmit() {
        val label = customName.trim()
        if (label.isEmpty()) return
        val key = saveCustomJob(prefs, label)
        jobsVersion += 1
        pendingCustomKey = key
        step = JobStep.CalcType
    }

    fun handleCalcTypeSelect(calcType: String) {
        val key = pendingCustomKey ?: return
        updateCustomJobCalcType(prefs, key, calcType)
        jobsVersion += 1
        selectJob(key)
    }

    fun handleNicknameSubmit() {
        val name = nicknameInput.trim()
        if (name.isNotEmpty()) saveNickname(name)
        pendingCustomKey?.let { goToJob(it) }
    }

    @Composable
    fun BackButton(onClick: () -> Unit) {
        Row(
            modifier = Modifier
                .padding(bottom = 12.dp)
                .clip(CircleShape)
                .background(CN.surface)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            JsChevronRight(size = 16.dp, color = CN.ink, modifier = Modifier.rotate(180f))
            Text(
                text = t("go_back"),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = CN.fontRounded,
                color = CN.ink,
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(9999f)
            .background(CN.canvas)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (fadeIn() + slideInHorizontally { if (targetState.ordinal >= initialState.ordinal) 24 else -24 }) togetherWith
                    (fadeOut() + slideOutHorizontally { if (targetState.ordinal >= initialState.ordinal) -24 else 24 })
            },
            modifier = Modifier
                .widthIn(max = 384.dp)
                .fillMaxWidth(),
            label = "jobStep",
        ) { currentStep ->
            when (currentStep) {
                JobStep.Main -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (onBackToLang != null) BackButton(onBackToLang)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = t("job_sel_title"),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.7).sp,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = t("job_sel_sub"),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            color = CN.secondary,
                            textAlign = TextAlign.Center,
                        )
                    }

                    data class MainItem(val icon: @Composable () -> Unit, val title: String, val sub: String, val arrow: Boolean, val onClick: () -> Unit)
                    listOf(
                        MainItem({ IcoLeaf(size = 24.dp, tint = CN.ink) }, t("hai_khoan"), t("hai_khoan_sub"), true) {
                            showCustom = false
                            step = JobStep.HaiKhoan
                        },
                        MainItem({ IcoCuoc(size = 24.dp, tint = CN.ink) }, t("job_lam_cong"), t("lam_cong_sub"), false) {
                            selectJob("lam_cong")
                        },
                        MainItem({ IcoCongViec(size = 24.dp, tint = CN.ink) }, t("badge_lam_khoan"), t("custom_job_section"), true) {
                            showCustom = false
                            step = JobStep.LamKhoan
                        },
                    ).forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(CN.surface)
                                .clickable(onClick = item.onClick)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                item.icon()
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    color = CN.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.sub,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = CN.fontBody,
                                    color = CN.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (item.arrow) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(CN.canvas),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    JsChevronRight(size = 16.dp, color = CN.secondary)
                                }
                            }
                        }
                    }

                    Text(
                        text = t("change_in_settings"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                        color = CN.tertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    )
                }

                JobStep.HaiKhoan -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BackButton { step = JobStep.Main }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = t("hai_khoan"),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.65).sp,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = t("pick_hai_type"),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            color = CN.secondary,
                        )
                    }

                    listOf(
                        Triple("hai_ca_phe", t("job_hai_ca_phe"), t("ca_phe_price")),
                        Triple("hai_tieu", t("job_hai_tieu"), t("tieu_price")),
                    ).forEach { (key, title, sub) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(CN.surface)
                                .clickable { selectJob(key) }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (key == "hai_ca_phe") IcoCaPheLogo(size = 32.dp) else IcoTieuLogo(size = 32.dp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    color = CN.ink,
                                )
                                Text(
                                    text = sub,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = CN.fontBody,
                                    color = CN.secondary,
                                )
                            }
                            JsChevronRight(size = 16.dp, color = CN.tertiary)
                        }
                    }
                }

                JobStep.LamKhoan -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BackButton { step = JobStep.Main }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = t("badge_lam_khoan"),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.65).sp,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = t("custom_job_section"),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            color = CN.secondary,
                        )
                    }

                    savedCustomJobs.forEach { job ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(CN.surface)
                                .clickable { selectJob(job.key) }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                IcoLeaf(size = 24.dp, tint = CN.ink)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = job.label,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    color = CN.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = t("badge_lam_khoan"),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = CN.fontBody,
                                    color = CN.secondary,
                                )
                            }
                        }
                    }

                    if (!showCustom) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(CN.surface)
                                .border(2.dp, CN.hairline, RoundedCornerShape(26.dp))
                                .clickable { showCustom = true }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        ) {
                            JsPlusIcon(size = 20.dp, color = CN.ink)
                            Text(
                                text = t("add_custom_job_btn"),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.ink,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(CN.surface)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BasicTextField(
                                value = customName,
                                onValueChange = { customName = it },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { handleCustomSubmit() }),
                                textStyle = TextStyle(
                                    color = CN.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = CN.fontBody,
                                ),
                                cursorBrush = SolidColor(CN.accent),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                decorationBox = { inner ->
                                    Box {
                                        if (customName.isEmpty()) {
                                            Text(
                                                text = t("job_name_placeholder"),
                                                color = CN.tertiary,
                                                fontSize = 14.sp,
                                            )
                                        }
                                        inner()
                                    }
                                },
                            )
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CN.ink)
                                    .clickable { handleCustomSubmit() },
                                contentAlignment = Alignment.Center,
                            ) {
                                JsCheckIcon(size = 16.dp, color = CN.inkInverse)
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .clickable {
                                        showCustom = false
                                        customName = ""
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                JsXIcon(size = 16.dp, color = CN.secondary)
                            }
                        }
                    }
                }

                JobStep.CalcType -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BackButton {
                        pendingCustomKey?.let {
                            removeCustomJob(prefs, it)
                            jobsVersion += 1
                            pendingCustomKey = null
                        }
                        step = JobStep.LamKhoan
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = t("calc_type_dialog_title"),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = t("change_in_settings"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            color = CN.secondary,
                        )
                    }

                    data class CalcOpt(val key: String, val icon: @Composable () -> Unit, val label: String, val sub: String)
                    listOf(
                        CalcOpt("kg", { IcoTinhKg(size = 28.dp, tint = CN.ink) }, t("calc_type_kg"), t("calc_type_kg_desc")),
                        CalcOpt("bao", { IcoTinhBao(size = 28.dp, tint = CN.ink) }, t("calc_type_bao"), t("calc_type_bao_desc")),
                        CalcOpt("san_luong_kg", { IcoScale(size = 28.dp, tint = CN.ink) }, t("calc_type_sl_kg"), t("calc_type_sl_kg_desc")),
                        CalcOpt("ho", { IcoTinhHo(size = 28.dp, tint = CN.ink) }, t("calc_type_ho"), t("calc_type_ho_desc")),
                        CalcOpt("sao_hecta", { IcoTinhHecta(size = 28.dp, tint = CN.ink) }, t("calc_type_sao"), t("calc_type_sao_desc")),
                    ).forEach { opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(CN.surface)
                                .clickable { handleCalcTypeSelect(opt.key) }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                opt.icon()
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = opt.label,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    color = CN.ink,
                                )
                                Text(
                                    text = opt.sub,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = CN.fontBody,
                                    color = CN.secondary,
                                )
                            }
                        }
                    }
                }

                JobStep.People -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    BackButton { step = JobStep.Main }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = t("people_title"),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = t("people_sub"),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            color = CN.secondary,
                            textAlign = TextAlign.Center,
                        )
                    }

                    // Workers card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(CN.surface)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(CN.ink),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val iconColor = CN.inkInverse
                                    Canvas(modifier = Modifier.size(18.dp)) {
                                        scale(size.width / 24f, size.height / 24f, Offset.Zero) {
                                            drawCircle(iconColor, 4.5f, Offset(12f, 8f))
                                            drawPath(
                                                Path().apply {
                                                    moveTo(4.5f, 20.5f)
                                                    cubicTo(4.5f, 16.63f, 7.86f, 13.5f, 12f, 13.5f)
                                                    cubicTo(16.14f, 13.5f, 19.5f, 16.63f, 19.5f, 20.5f)
                                                },
                                                iconColor,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = t("people_worker_label"),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    color = CN.ink,
                                )
                            }
                            Text(
                                text = workers.size.toString(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.secondary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            BasicTextField(
                                value = workerInput,
                                onValueChange = { workerInput = it },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { handleAddWorker() }),
                                textStyle = TextStyle(color = CN.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontRounded),
                                cursorBrush = SolidColor(CN.accent),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                decorationBox = { inner ->
                                    Box {
                                        if (workerInput.isEmpty()) Text(t("people_worker_placeholder"), color = CN.tertiary, fontSize = 14.sp)
                                        inner()
                                    }
                                },
                            )
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CN.ink)
                                    .clickable { handleAddWorker() },
                                contentAlignment = Alignment.Center,
                            ) {
                                JsPlusIcon(size = 16.dp, color = CN.inkInverse, strokeWidth = 2.8f)
                            }
                        }

                        if (workers.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                workers.forEach { w ->
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(CN.well)
                                            .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = w.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = CN.fontRounded,
                                            color = CN.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(CN.surface)
                                                .clickable {
                                                    val remaining = workers.filter { it.id != w.id }
                                                    localData.deleteWorker(w.id)
                                                    if (appState.workerId == w.id) appState.setWorkerId(remaining.firstOrNull()?.id)
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            JsXIcon(size = 12.dp, color = CN.secondary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Garden owners card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(CN.surface)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(CN.well),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val inkColor = CN.ink
                                    val accentColor = CN.accent
                                    Canvas(modifier = Modifier.size(18.dp)) {
                                        scale(size.width / 24f, size.height / 24f, Offset.Zero) {
                                            drawCircle(inkColor, 4f, Offset(11f, 9.5f))
                                            drawPath(
                                                Path().apply {
                                                    moveTo(4f, 20.5f)
                                                    cubicTo(4f, 17f, 7.13f, 14f, 11f, 14f)
                                                    cubicTo(14.87f, 14f, 18f, 17f, 18f, 20.5f)
                                                },
                                                inkColor,
                                            )
                                            drawPath(
                                                Path().apply {
                                                    moveTo(15f, 7.5f)
                                                    lineTo(16f, 5f)
                                                    lineTo(17.8f, 6.8f)
                                                    lineTo(19.6f, 4.5f)
                                                    lineTo(21f, 7f)
                                                    lineTo(21f, 10f)
                                                    lineTo(15f, 10f)
                                                    close()
                                                },
                                                accentColor,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = t("people_owner_label"),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    color = CN.ink,
                                )
                            }
                            Text(
                                text = gardenOwners.size.toString(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.secondary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            BasicTextField(
                                value = ownerInput,
                                onValueChange = { ownerInput = it },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { handleAddOwner() }),
                                textStyle = TextStyle(color = CN.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontRounded),
                                cursorBrush = SolidColor(CN.accent),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(CN.well)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                decorationBox = { inner ->
                                    Box {
                                        if (ownerInput.isEmpty()) Text(t("people_owner_placeholder"), color = CN.tertiary, fontSize = 14.sp)
                                        inner()
                                    }
                                },
                            )
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CN.accent)
                                    .clickable { handleAddOwner() },
                                contentAlignment = Alignment.Center,
                            ) {
                                JsPlusIcon(size = 16.dp, color = Color.White, strokeWidth = 2.8f)
                            }
                        }

                        if (gardenOwners.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                gardenOwners.forEach { g ->
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(CN.well)
                                            .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = g.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = CN.fontRounded,
                                            color = CN.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(CN.surface)
                                                .clickable {
                                                    val remaining = gardenOwners.filter { it.id != g.id }
                                                    localData.deleteGardenOwner(g.id)
                                                    if (appState.gardenOwnerId == g.id) appState.setGardenOwnerId(remaining.firstOrNull()?.id)
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            JsXIcon(size = 12.dp, color = CN.secondary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(CN.ink)
                            .clickable { handlePeopleContinue() }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = t("people_continue"),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            color = CN.inkInverse,
                        )
                    }

                    Text(
                        text = t("people_skip"),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        color = CN.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .clickable { advanceAfterPeople(pendingCustomKey) }
                            .padding(vertical = 6.dp),
                    )
                }

                JobStep.Nickname -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    BackButton { step = JobStep.People }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(CN.ink),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoXinChao(size = 40.dp, tint = CN.inkInverse)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = t("nickname_title"),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = t("nickname_sub"),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            color = CN.secondary,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(CN.surface)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BasicTextField(
                            value = nicknameInput,
                            onValueChange = { nicknameInput = it },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { handleNicknameSubmit() }),
                            textStyle = TextStyle(color = CN.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = CN.fontRounded),
                            cursorBrush = SolidColor(CN.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(CN.well)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            decorationBox = { inner ->
                                Box {
                                    if (nicknameInput.isEmpty()) Text(t("nickname_placeholder"), color = CN.tertiary, fontSize = 15.sp)
                                    inner()
                                }
                            },
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(CN.ink)
                                .clickable { handleNicknameSubmit() }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = t("nickname_confirm"),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.inkInverse,
                            )
                        }
                    }

                    Text(
                        text = t("nickname_skip"),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        color = CN.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .clickable { pendingCustomKey?.let { goToJob(it) } }
                            .padding(vertical = 8.dp),
                    )
                }
            }
        }
    }
}
