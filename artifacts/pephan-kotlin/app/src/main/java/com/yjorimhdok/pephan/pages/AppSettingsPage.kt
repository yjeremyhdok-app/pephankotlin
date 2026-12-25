package com.yjorimhdok.pephan.pages

import android.Manifest
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.BackupDialogMode
import com.yjorimhdok.pephan.components.BackupImportOptions
import com.yjorimhdok.pephan.components.BackupWorkerDialog
import com.yjorimhdok.pephan.components.CloudDownloadIcon
import com.yjorimhdok.pephan.components.CloudIcon
import com.yjorimhdok.pephan.components.CloudUploadIcon
import com.yjorimhdok.pephan.components.DevicePhoneIcon
import com.yjorimhdok.pephan.components.DriveSignOutConfirmDialog
import com.yjorimhdok.pephan.components.GoogleLogoCanvas
import com.yjorimhdok.pephan.components.PinDialog
import com.yjorimhdok.pephan.components.PinDialogFlow
import com.yjorimhdok.pephan.components.SeasonalSettingsCard
import com.yjorimhdok.pephan.components.SignOutDoorIcon
import com.yjorimhdok.pephan.components.formatBackupTimestamp
import com.yjorimhdok.pephan.components.icons.IcoAlertCircle
import com.yjorimhdok.pephan.components.icons.IcoBaoMat
import com.yjorimhdok.pephan.components.icons.IcoBaomatOff
import com.yjorimhdok.pephan.components.icons.IcoDockClock
import com.yjorimhdok.pephan.components.icons.IcoHomNay
import com.yjorimhdok.pephan.components.icons.IcoKhoa
import com.yjorimhdok.pephan.components.icons.IcoMatTrang
import com.yjorimhdok.pephan.components.icons.IcoMatTroi
import com.yjorimhdok.pephan.components.icons.IcoNhapDuLieu
import com.yjorimhdok.pephan.components.icons.IcoTrophy
import com.yjorimhdok.pephan.components.icons.IcoXuatDuLieu
import com.yjorimhdok.pephan.notifications.PephanNotificationScheduler
import com.yjorimhdok.pephan.hooks.AppThemeMode
import com.yjorimhdok.pephan.hooks.Language
import com.yjorimhdok.pephan.hooks.useAppState
import com.yjorimhdok.pephan.hooks.useLamCong
import com.yjorimhdok.pephan.hooks.useLanguage
import com.yjorimhdok.pephan.hooks.useLocalData
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.hooks.useTheme
import com.yjorimhdok.pephan.lib.AppliedImportSummary
import com.yjorimhdok.pephan.lib.AutoFileBackupStatus
import com.yjorimhdok.pephan.lib.AutoFileBackupUiState
import com.yjorimhdok.pephan.lib.BackupWorkerSummary
import com.yjorimhdok.pephan.lib.DriveSyncStatus
import com.yjorimhdok.pephan.lib.DriveSyncUiState
import com.yjorimhdok.pephan.lib.ParseBackupResult
import com.yjorimhdok.pephan.lib.ParsedBackup
import com.yjorimhdok.pephan.lib.applySelectiveImport
import com.yjorimhdok.pephan.lib.clearPin
import com.yjorimhdok.pephan.lib.exportSelectedBackup
import com.yjorimhdok.pephan.lib.getCurrentWorkerSummaries
import com.yjorimhdok.pephan.lib.hasPin
import com.yjorimhdok.pephan.components.cornernook.PephanLogoMark
import com.yjorimhdok.pephan.components.ui.AirmailStripeBar
import com.yjorimhdok.pephan.components.ui.themeSurface
import com.yjorimhdok.pephan.theme.AIRMAIL_PERF_COLORS
import com.yjorimhdok.pephan.theme.AppDesignStyle
import com.yjorimhdok.pephan.theme.CN
import com.yjorimhdok.pephan.theme.CORNER_NOOK_COLORS
import com.yjorimhdok.pephan.theme.IOS_GLASS_COLORS
import com.yjorimhdok.pephan.theme.RIBBON_RELIEF_COLORS
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Port 1:1 từ: artifacts/pephan/src/pages/app-settings.tsx
 */
@Composable
private fun AsChevronRight(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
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
private fun AsCheckIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawPath(
                Path().apply { moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f) },
                color,
                style = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun AsXIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), 2.5f, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), 2.5f, StrokeCap.Round)
        }
    }
}

@Composable
private fun StyleMotifStrip(
    style: AppDesignStyle,
    modifier: Modifier = Modifier,
) {
    when (style) {
        AppDesignStyle.CornerNook -> {
            Row(
                modifier = modifier
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(CORNER_NOOK_COLORS.light.well)
                    .padding(horizontal = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(CORNER_NOOK_COLORS.light.ink),
                )
                Box(
                    modifier = Modifier
                        .weight(0.7f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(CORNER_NOOK_COLORS.light.tertiary),
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(CORNER_NOOK_COLORS.light.accent),
                )
            }
        }
        AppDesignStyle.RibbonRelief -> {
            Box(
                modifier = modifier
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                RIBBON_RELIEF_COLORS.light.canvasTop,
                                RIBBON_RELIEF_COLORS.light.ribbonLow,
                                RIBBON_RELIEF_COLORS.light.ribbonHigh,
                            ),
                        ),
                    ),
            )
        }
        AppDesignStyle.AirmailPerf -> {
            Canvas(
                modifier = modifier
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(AIRMAIL_PERF_COLORS.paper),
            ) {
                val stripeW = 8.dp.toPx()
                val gap = 6.dp.toPx()
                val period = stripeW + gap
                val h = size.height
                var x = -h
                var idx = 0
                while (x < size.width + h) {
                    val color = if (idx % 2 == 0) AIRMAIL_PERF_COLORS.vermilion else AIRMAIL_PERF_COLORS.ultramarine
                    val p = Path().apply {
                        moveTo(x, h)
                        lineTo(x + h * 0.7f, 0f)
                        lineTo(x + h * 0.7f + stripeW, 0f)
                        lineTo(x + stripeW, h)
                        close()
                    }
                    drawPath(p, color)
                    x += period
                    idx++
                }
            }
        }
        AppDesignStyle.IosGlass -> {
            Box(
                modifier = modifier
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFD8E6FF),
                                Color(0xFFC4ECFF),
                                Color(0xFFD7D4FF),
                                Color(0xFFFFDDF2),
                            ),
                        ),
                    )
                    .border(
                        width = 0.8.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.35f)),
                        ),
                        shape = RoundedCornerShape(999.dp),
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(IOS_GLASS_COLORS.systemCyan, IOS_GLASS_COLORS.systemBlue))),
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(IOS_GLASS_COLORS.systemIndigo.copy(alpha = 0.85f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(IOS_GLASS_COLORS.systemMint),
                    )
                }
            }
        }
    }
}

@Composable
private fun NotifToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(CN.canvas)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(CN.surface),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CN.fontRounded,
                color = CN.ink,
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = CN.fontBody,
                color = CN.secondary,
                lineHeight = 15.sp,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CN.surface,
                checkedTrackColor = CN.ink,
                uncheckedThumbColor = CN.surface,
                uncheckedTrackColor = CN.well,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

private const val SHOW_GOOGLE_DRIVE_BACKUP = false

private data class ImportStatusMsg(val ok: Boolean, val msg: String)

@Composable
fun AppSettingsPage(
    prefs: SharedPreferences,
    onNavigate: (String) -> Unit,
    /** Inject SAF JSON file picker that calls parseBackupUri and delivers ParseBackupResult */
    onPickBackupFile: ((onResult: (ParseBackupResult?) -> Unit) -> Unit)? = null,
    onDataImported: (() -> Unit)? = null,
    autoBackupState: AutoFileBackupUiState = AutoFileBackupUiState(),
    onCreateAutoBackupFile: (() -> Unit)? = null,
    onLinkExistingAutoBackupFile: (() -> Unit)? = null,
    onToggleAutoFileSync: ((Boolean) -> Unit)? = null,
    onAutoFileBackupNow: (() -> Unit)? = null,
    onParseAutoBackupFile: ((onResult: (ParseBackupResult) -> Unit) -> Unit)? = null,
    onUnlinkAutoBackupFile: (() -> Unit)? = null,
    driveState: DriveSyncUiState = DriveSyncUiState(),
    onSignInWithGoogle: (() -> Unit)? = null,
    onToggleAutoBackup: ((Boolean) -> Unit)? = null,
    onBackupNow: (() -> Unit)? = null,
    onRestoreFromDrive: (() -> Unit)? = null,
    onSignOut: ((backupFirst: Boolean) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeState = useTheme()
    val langState = useLanguage()
    val t = useT()
    val localData = useLocalData()
    val lamCong = useLamCong()
    val appState = useAppState()

    var pinHasPin by remember(prefs) { mutableStateOf(hasPin(prefs)) }
    var notifRankingEnabled by remember(prefs) {
        mutableStateOf(PephanNotificationScheduler.isRankingEnabled(prefs))
    }
    var notifLamCongEnabled by remember(prefs) {
        mutableStateOf(PephanNotificationScheduler.isLamCongEnabled(prefs))
    }
    var notifAutoAbsentEnabled by remember(prefs) {
        mutableStateOf(PephanNotificationScheduler.isAutoAbsentEnabled(prefs))
    }
    var notifPermWarning by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notifPermWarning = !granted
    }

    fun ensureNotifPermissionIfEnabling(enabling: Boolean) {
        if (!enabling) {
            notifPermWarning = false
            return
        }
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            PephanNotificationScheduler.canPostNotifications(context)
        }
        if (granted) {
            notifPermWarning = false
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } catch (_: Throwable) {
                notifPermWarning = true
            }
        } else {
            notifPermWarning = true
        }
    }

    var showPinCreate by remember { mutableStateOf(false) }
    var showPinChange by remember { mutableStateOf(false) }
    var showPinVerify by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pinSuccessMsg by remember { mutableStateOf<String?>(null) }
    var importStatus by remember { mutableStateOf<ImportStatusMsg?>(null) }

    var backupDialogOpen by remember { mutableStateOf(false) }
    var backupDialogMode by remember { mutableStateOf(BackupDialogMode.Export) }
    var dialogWorkers by remember { mutableStateOf<List<BackupWorkerSummary>>(emptyList()) }
    var pendingImport by remember { mutableStateOf<ParsedBackup?>(null) }
    var importSummary by remember { mutableStateOf<AppliedImportSummary?>(null) }

    fun showPinToast(msg: String) {
        pinSuccessMsg = msg
        scope.launch {
            delay(3000)
            if (pinSuccessMsg == msg) pinSuccessMsg = null
        }
    }

    fun showImportToast(ok: Boolean, msg: String) {
        importStatus = ImportStatusMsg(ok, msg)
        scope.launch {
            delay(4000)
            if (importStatus?.msg == msg) importStatus = null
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

    fun handleExport() {
        val summaries = getCurrentWorkerSummaries(
            prefs = prefs,
            workers = localData.workers,
            gardenOwners = localData.gardenOwners,
            records = localData.allRecords,
        )
        dialogWorkers = summaries
        pendingImport = null
        importSummary = null
        backupDialogMode = BackupDialogMode.Export
        backupDialogOpen = true
    }

    fun handleConfirmExport(selectedIds: List<Int>, selectAll: Boolean) {
        val result = exportSelectedBackup(
            context = context,
            prefs = prefs,
            allWorkers = localData.workers,
            allGardens = localData.gardenOwners,
            allRecords = localData.allRecords,
            selectedWorkerIds = selectedIds,
            selectAll = selectAll,
            attendance = lamCong.attendance,
            adminSalary = lamCong.adminSalary,
            overtimeRate = lamCong.overtimeRate,
        )
        backupDialogOpen = false
        val msg = when {
            langState.language == Language.Ede -> "Êpôr leh: ${result.fileName}"
            selectAll -> "Đã xuất toàn bộ dữ liệu!"
            else -> "Đã xuất dữ liệu (${result.exportedWorkers} người làm)!"
        }
        showImportToast(true, msg)
    }

    fun handlePickImport() {
        val picker = onPickBackupFile ?: return
        picker { parsedResult ->
            when (parsedResult) {
                null -> Unit
                is ParseBackupResult.Error -> showImportToast(false, parsedResult.error)
                is ParseBackupResult.Ok -> {
                    pendingImport = parsedResult.data
                    dialogWorkers = parsedResult.data.workerSummaries
                    importSummary = null
                    backupDialogMode = BackupDialogMode.Import
                    backupDialogOpen = true
                }
            }
        }
    }

    fun handleConfirmImport(selectedIds: List<Int>, selectAll: Boolean, options: BackupImportOptions) {
        val parsed = pendingImport ?: return
        val summary = applySelectiveImport(
            prefs = prefs,
            parsed = parsed,
            selectedWorkerIds = selectedIds,
            selectAll = selectAll,
            includePin = options.includePin,
            includeAdvances = options.includeAdvances,
        )
        localData.reloadAll()
        pinHasPin = hasPin(prefs)
        summary.primaryWorkerId?.let { appState.setWorkerId(it) }
        summary.primaryGardenOwnerId?.let { appState.setGardenOwnerId(it) }
        appState.reloadForUidChanged()
        onDataImported?.invoke()

        importSummary = summary
        backupDialogMode = BackupDialogMode.ImportSummary
        showImportToast(true, t("import_success"))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 672.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = t("menu_app_settings"),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 34.sp,
                letterSpacing = (-0.8).sp,
                fontFamily = CN.fontRounded,
                color = CN.ink,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            // ── DIRECT GOOGLE DRIVE BACKUP & SYNC (hidden) ──
            if (SHOW_GOOGLE_DRIVE_BACKUP) Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(CN.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val isSignedIn = driveState.isSignedIn && driveState.account != null
                val isBusy = driveState.authLoading ||
                    driveState.status == DriveSyncStatus.Syncing ||
                    driveState.status == DriveSyncStatus.Restoring
                val statusDotColor = when {
                    !isSignedIn -> CN.tertiary
                    driveState.status == DriveSyncStatus.Error || driveState.status == DriveSyncStatus.Offline -> CN.accent
                    driveState.status == DriveSyncStatus.Syncing || driveState.status == DriveSyncStatus.Restoring -> CN.accent
                    else -> Color(0xFF16A34A)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sao lưu Google Drive",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (isSignedIn) "Đồng bộ trực tiếp lên đám mây Google Drive" else "Kết nối trực tiếp để tự sao lưu & khôi phục",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            color = CN.secondary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusDotColor),
                    )
                }

                if (isSignedIn) {
                    val acct = driveState.account!!
                    val syncStatusText = when (driveState.status) {
                        DriveSyncStatus.Syncing -> "Đang sao lưu lên Google Drive..."
                        DriveSyncStatus.Restoring -> "Đang khôi phục từ Google Drive..."
                        DriveSyncStatus.Offline -> "Đang ngoại tuyến — sẽ tự đồng bộ khi có mạng"
                        DriveSyncStatus.Error -> driveState.lastError ?: "Lỗi đồng bộ Google Drive"
                        DriveSyncStatus.Success, DriveSyncStatus.Idle -> {
                            val ts = formatBackupTimestamp(driveState.lastBackupAtMs)
                            if (ts.isNotEmpty()) "Đã sao lưu lúc: $ts" else "Đã kết nối — sẵn sàng sao lưu"
                        }
                    }

                    // Connected Google account row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.canvas)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(CN.ink),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = acct.displayName.firstOrNull()?.uppercase() ?: acct.email.firstOrNull()?.uppercase() ?: "G",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.inkInverse,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = acct.displayName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = acct.email,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                                color = CN.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = syncStatusText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = CN.fontBody,
                                color = if (driveState.status == DriveSyncStatus.Error) CN.accent else CN.secondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = CN.accent,
                                strokeWidth = 2.2.dp,
                            )
                        }
                    }

                    // Auto-backup toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.canvas)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tự động sao lưu",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                                color = CN.ink,
                            )
                            Text(
                                text = "Tự gửi dữ liệu lên Google Drive sau mỗi thay đổi",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                                color = CN.secondary,
                            )
                        }
                        Switch(
                            checked = driveState.autoBackupEnabled,
                            onCheckedChange = { onToggleAutoBackup?.invoke(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CN.surface,
                                checkedTrackColor = CN.ink,
                                uncheckedThumbColor = CN.surface,
                                uncheckedTrackColor = CN.well,
                                uncheckedBorderColor = Color.Transparent,
                            ),
                        )
                    }

                    // Direct cloud Backup / Restore buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(CN.ink)
                                .clickable(enabled = !isBusy) { onBackupNow?.invoke() }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        ) {
                            CloudUploadIcon(size = 17.dp, color = CN.inkInverse, strokeWidth = 2.1f)
                            Text(
                                text = "Sao lưu ngay",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.inkInverse,
                                maxLines = 1,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable(enabled = !isBusy) { onRestoreFromDrive?.invoke() }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        ) {
                            CloudDownloadIcon(size = 17.dp, color = CN.ink, strokeWidth = 2.1f)
                            Text(
                                text = "Khôi phục",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.ink,
                                maxLines = 1,
                            )
                        }
                    }

                    // Disconnect button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(CN.accentSoft)
                            .clickable(enabled = !isBusy) { showSignOutConfirm = true }
                            .padding(vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "Ngắt kết nối Google Drive",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            color = CN.accent,
                        )
                    }
                } else {
                    // Not connected: direct Google Drive connection card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.canvas)
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(CN.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            CloudIcon(size = 19.dp, color = CN.ink, strokeWidth = 2.1f)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Chưa kết nối Google Drive",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.ink,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Kết nối tài khoản Google để sao lưu và khôi phục dữ liệu trực tiếp trên Google Drive, không cần lưu hay nhập file thủ công.",
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                                color = CN.secondary,
                            )
                        }
                    }

                    if (!driveState.authError.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(CN.accentSoft)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = driveState.authError,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = CN.fontBody,
                                color = CN.accent,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(CN.ink)
                            .clickable(enabled = !driveState.authLoading) { onSignInWithGoogle?.invoke() }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        if (driveState.authLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = CN.inkInverse,
                                strokeWidth = 2.2.dp,
                            )
                            Text(
                                text = "Đang kết nối Google Drive...",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.inkInverse,
                            )
                        } else {
                            CloudUploadIcon(size = 18.dp, color = CN.inkInverse, strokeWidth = 2.1f)
                            Text(
                                text = "Kết nối Google Drive",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.inkInverse,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // ── LIGHT / DARK MODE ──
            val sectionCardShape = RoundedCornerShape(CN.cardRadius.coerceAtMost(28.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(sectionCardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = t("display_mode_title"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                    color = CN.ink,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        Triple(AppThemeMode.Light, t("light_mode"), t("light_mode_desc")),
                        Triple(AppThemeMode.Dark, t("dark_mode"), t("dark_mode_desc")),
                    ).forEach { (mode, label, desc) ->
                        val active = themeState.theme == mode
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (active) CN.ink else CN.canvas)
                                .clickable { themeState.setTheme(mode) }
                                .padding(horizontal = 12.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (mode == AppThemeMode.Light) {
                                IcoMatTroi(size = 24.dp, tint = if (active) CN.inkInverse else CN.ink)
                            } else {
                                IcoMatTrang(size = 24.dp, tint = if (active) CN.inkInverse else CN.ink)
                            }
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = if (active) CN.inkInverse else CN.ink,
                            )
                            Text(
                                text = desc,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                                color = if (active) CN.cardInkMuted else CN.secondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                NotifToggleRow(
                    title = t("auto_theme_title"),
                    subtitle = t("auto_theme_sub"),
                    checked = themeState.autoTheme,
                    onCheckedChange = { enabled -> themeState.setAutoTheme(enabled) },
                    icon = {
                        IcoDockClock(
                            size = 20.dp,
                            tint = if (themeState.autoTheme) CN.ink else CN.secondary,
                        )
                    },
                )
            }

            // ── DESIGN STYLE PICKER (Corner Nook / Ribbon Relief / Airmail Perf / iOS Liquid Glass) ──
            val styleCardShape = RoundedCornerShape(CN.cardRadius.coerceAtMost(28.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(styleCardShape),
            ) {
                if (CN.isStamp) {
                    AirmailStripeBar(height = 5.dp)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            text = t("design_style_title"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            color = CN.ink,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = t("design_style_sub"),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            color = CN.secondary,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val styleSpecs = listOf(
                            Triple(
                                AppDesignStyle.CornerNook,
                                "Corner Nook",
                                t("style_corner_nook_desc"),
                            ),
                            Triple(
                                AppDesignStyle.RibbonRelief,
                                "Ribbon Relief",
                                t("style_ribbon_relief_desc"),
                            ),
                            Triple(
                                AppDesignStyle.AirmailPerf,
                                "Airmail Perf",
                                t("style_airmail_perf_desc"),
                            ),
                            Triple(
                                AppDesignStyle.IosGlass,
                                "iOS Liquid Glass",
                                t("style_ios_glass_desc"),
                            ),
                        )

                        styleSpecs.forEach { (style, name, desc) ->
                            val active = themeState.designStyle == style
                            val rowShape = RoundedCornerShape(
                                when (style) {
                                    AppDesignStyle.AirmailPerf -> 16.dp
                                    AppDesignStyle.RibbonRelief -> 20.dp
                                    AppDesignStyle.IosGlass -> 22.dp
                                    AppDesignStyle.CornerNook -> 22.dp
                                },
                            )
                            val activeAccent = when (style) {
                                AppDesignStyle.CornerNook -> CN.accent
                                AppDesignStyle.RibbonRelief -> RIBBON_RELIEF_COLORS.light.accent
                                AppDesignStyle.AirmailPerf -> AIRMAIL_PERF_COLORS.ultramarine
                                AppDesignStyle.IosGlass -> IOS_GLASS_COLORS.systemBlue
                            }
                            val rowBg = if (active) {
                                if (CN.isDark) CN.well else activeAccent.copy(alpha = 0.09f)
                            } else {
                                if (CN.isIos) CN.canvas.copy(alpha = 0.65f) else CN.canvas
                            }
                            val rowBorderColor = if (active) activeAccent else CN.hairline
                            val rowBorderWidth = if (active) 1.8.dp else 1.dp

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(rowBg)
                                .border(rowBorderWidth, rowBorderColor, rowShape)
                                .clickable { themeState.setDesignStyle(style) }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            PephanLogoMark(size = 44.dp, designStyle = style)

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    color = CN.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = desc,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = CN.fontBody,
                                    color = CN.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                StyleMotifStrip(
                                    style = style,
                                    modifier = Modifier
                                        .fillMaxWidth(0.78f)
                                        .padding(top = 2.dp),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (active) activeAccent else CN.surface)
                                    .border(
                                        width = if (active) 0.dp else 1.5.dp,
                                        color = if (active) Color.Transparent else CN.tertiary,
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (active) {
                                    AsCheckIcon(size = 14.dp, color = Color.White)
                                }
                            }
                        }
                    }
                }
                }
            }

            // ── LANGUAGE SELECTION ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(sectionCardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = t("lang_section_title"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        color = CN.ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = t("lang_section_sub"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                        color = CN.secondary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        Triple(Language.Vi, "VI", t("lang_vi_label") to t("lang_vi_sub")),
                        Triple(Language.Ede, "RAD", t("lang_ede_label") to t("lang_ede_sub")),
                    ).forEach { (lang, code, labels) ->
                        val active = langState.language == lang
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (active) CN.ink else CN.canvas)
                                .clickable { langState.setLanguage(lang) }
                                .padding(horizontal = 12.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (active) Color(0x24FFFFFF) else CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = code,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    color = if (active) CN.inkInverse else CN.ink,
                                )
                            }
                            Text(
                                text = labels.first,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = if (active) CN.inkInverse else CN.ink,
                            )
                            Text(
                                text = labels.second,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                                color = if (active) CN.cardInkMuted else CN.secondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // ── EXPORT / IMPORT BACKUP ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(sectionCardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = t("backup_section_title"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        color = CN.ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = t("backup_section_sub"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                        color = CN.secondary,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    importStatus?.let { st ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (st.ok) CN.well else CN.accentSoft)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (st.ok) AsCheckIcon(16.dp, CN.ink) else AsXIcon(16.dp, CN.accent)
                            Text(
                                text = st.msg,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = CN.fontRounded,
                                color = if (st.ok) CN.ink else CN.accent,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.canvas)
                            .clickable { requirePin { handleExport() } }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(CN.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoXuatDuLieu(size = 22.dp, tint = CN.ink)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("export_btn_title"),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.ink,
                            )
                            Text(
                                text = t("export_btn_sub"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                                color = CN.secondary,
                            )
                        }
                        AsChevronRight(16.dp, CN.tertiary)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(CN.canvas)
                            .clickable { handlePickImport() }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(CN.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            IcoNhapDuLieu(size = 22.dp, tint = CN.ink)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("import_btn_title"),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.ink,
                            )
                            Text(
                                text = t("import_btn_sub"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                                color = CN.secondary,
                            )
                        }
                        AsChevronRight(16.dp, CN.tertiary)
                    }
                }
            }

            // ── PASSCODE ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(sectionCardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = t("pin_section"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        color = CN.ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = t("pin_section_desc"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                        color = CN.secondary,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(CN.canvas)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CN.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (pinHasPin) {
                            IcoBaoMat(size = 20.dp, tint = CN.ink)
                        } else {
                            IcoBaomatOff(size = 20.dp, tint = CN.secondary)
                        }
                    }
                    Text(
                        text = if (pinHasPin) t("pin_set_ok") else t("pin_not_set"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        color = if (pinHasPin) CN.ink else CN.secondary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (pinHasPin) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(CN.accent),
                        )
                    }
                }

                pinSuccessMsg?.let { msg ->
                    Text(
                        text = msg,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CN.fontRounded,
                        color = CN.accent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (!pinHasPin) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(CN.ink)
                            .clickable { showPinCreate = true }
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        IcoKhoa(size = 18.dp, tint = CN.inkInverse)
                        Text(
                            text = t("pin_setup_btn"),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = CN.fontRounded,
                            color = CN.inkInverse,
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(CN.ink)
                                .clickable { showPinChange = true }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        ) {
                            IcoKhoa(size = 16.dp, tint = CN.inkInverse)
                            Text(
                                text = t("pin_change_btn"),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.inkInverse,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(CN.accentSoft)
                                .clickable {
                                    clearPin(prefs)
                                    pinHasPin = false
                                    showPinToast(t("pin_removed_ok"))
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        ) {
                            IcoBaomatOff(size = 16.dp, tint = CN.accent)
                            Text(
                                text = t("pin_remove_btn"),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = CN.fontRounded,
                                color = CN.accent,
                            )
                        }
                    }
                }
            }
            // ── SEASONAL DECORATIONS (default OFF) ──
            SeasonalSettingsCard(prefs = prefs)

            // ── NOTIFICATIONS (all default OFF) ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themeSurface(sectionCardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = t("notif_settings_title"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                        color = CN.ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = t("notif_settings_sub"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CN.fontBody,
                        color = CN.secondary,
                    )
                }

                NotifToggleRow(
                    title = t("notif_opt_ranking_title"),
                    subtitle = t("notif_opt_ranking_sub"),
                    checked = notifRankingEnabled,
                    onCheckedChange = { enabled ->
                        notifRankingEnabled = enabled
                        PephanNotificationScheduler.setRankingEnabled(context, enabled)
                        ensureNotifPermissionIfEnabling(enabled)
                    },
                    icon = { IcoTrophy(size = 20.dp, tint = if (notifRankingEnabled) CN.ink else CN.secondary) },
                )

                NotifToggleRow(
                    title = t("notif_opt_lamcong_title"),
                    subtitle = t("notif_opt_lamcong_sub"),
                    checked = notifLamCongEnabled,
                    onCheckedChange = { enabled ->
                        notifLamCongEnabled = enabled
                        PephanNotificationScheduler.setLamCongEnabled(context, enabled)
                        ensureNotifPermissionIfEnabling(enabled)
                    },
                    icon = { IcoHomNay(size = 20.dp, tint = if (notifLamCongEnabled) CN.ink else CN.secondary) },
                )

                NotifToggleRow(
                    title = t("notif_opt_auto_absent_title"),
                    subtitle = t("notif_opt_auto_absent_sub"),
                    checked = notifAutoAbsentEnabled,
                    onCheckedChange = { enabled ->
                        notifAutoAbsentEnabled = enabled
                        PephanNotificationScheduler.setAutoAbsentEnabled(context, enabled)
                        ensureNotifPermissionIfEnabling(enabled)
                    },
                    icon = { IcoDockClock(size = 20.dp, tint = if (notifAutoAbsentEnabled) CN.ink else CN.secondary) },
                )

                if (notifPermWarning) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(CN.canvas)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IcoAlertCircle(size = 16.dp, tint = CN.secondary)
                        Text(
                            text = t("notif_perm_hint"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = CN.fontBody,
                            color = CN.secondary,
                            lineHeight = 15.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

        }
    }

    if (showPinCreate) {
        PinDialog(
            prefs = prefs,
            flow = PinDialogFlow.Create,
            onSuccess = {
                showPinCreate = false
                pinHasPin = true
                showPinToast(t("pin_set_ok"))
            },
            onCancel = { showPinCreate = false },
        )
    }

    if (showPinChange) {
        PinDialog(
            prefs = prefs,
            flow = PinDialogFlow.Change,
            onSuccess = {
                showPinChange = false
                showPinToast(t("pin_changed_ok"))
            },
            onCancel = { showPinChange = false },
        )
    }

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

    BackupWorkerDialog(
        prefs = prefs,
        open = backupDialogOpen,
        mode = backupDialogMode,
        workers = dialogWorkers,
        fileName = pendingImport?.fileName,
        exportedAt = pendingImport?.exportedAt,
        hasDeletePin = pendingImport?.hasDeletePin ?: false,
        hasAdvances = pendingImport?.hasAdvances ?: false,
        importSummary = importSummary,
        onClose = { backupDialogOpen = false },
        onConfirmExport = ::handleConfirmExport,
        onConfirmImport = ::handleConfirmImport,
        onViewWorkerDetails = { wId, gId ->
            if (wId != null) appState.setWorkerId(wId)
            if (gId != null) appState.setGardenOwnerId(gId)
            backupDialogOpen = false
            onNavigate("/history")
        },
    )

    if (showSignOutConfirm && driveState.account != null) {
        DriveSignOutConfirmDialog(
            accountEmail = driveState.account.email,
            onConfirmSignOut = { backupFirst ->
                showSignOutConfirm = false
                onSignOut?.invoke(backupFirst)
            },
            onDismiss = { showSignOutConfirm = false },
        )
    }
}
