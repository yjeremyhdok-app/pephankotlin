package com.yjorimhdok.pephan.components.ui

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.lib.KEYS
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random
import com.yjorimhdok.pephan.components.ui.themeSurface

/**
 * Port 1:1 từ: artifacts/pephan/src/components/ui/NotificationCenter.tsx
 */
private val PERSISTENT_IDS = setOf("no_worker", "no_garden")

data class AppEvent(
    val id: String,
    val message: String,
    val icon: (@Composable () -> Unit)? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val type: String = "info", // "info" | "reminder"
    val action: (() -> Unit)? = null,
    val actionLabel: String? = null,
)

@Stable
class NotificationController(private val scope: CoroutineScope) {
    val events = mutableStateListOf<AppEvent>()
    var reminders by mutableStateOf<List<AppEvent>>(emptyList())
    var isOpen by mutableStateOf(false)

    fun addEvent(message: String, icon: (@Composable () -> Unit)? = null) {
        val id = Random.nextInt(100000, 999999).toString(36)
        val newEvent = AppEvent(
            id = id,
            message = message,
            icon = icon,
            timestamp = System.currentTimeMillis(),
            type = "info",
        )
        events.add(0, newEvent)
        while (events.size > 10) {
            events.removeAt(events.lastIndex)
        }
        scope.launch {
            delay(5000)
            events.removeAll { it.id == id }
        }
    }

    fun removeEvent(id: String) {
        events.removeAll { it.id == id }
    }

    fun removeReminder(id: String) {
        reminders = reminders.filterNot { it.id == id }
    }

    fun clearAll() {
        events.clear()
    }
}

val LocalNotificationController = staticCompositionLocalOf<NotificationController> {
    error("useNotification must be used within NotificationProvider")
}

@Composable
fun useNotification(): NotificationController = LocalNotificationController.current

fun getSmartReminders(
    prefs: SharedPreferences,
    navigate: (String) -> Unit,
    t: (String) -> String,
): List<AppEvent> {
    val reminders = mutableListOf<AppEvent>()
    try {
        val workers = JSONArray(prefs.getString(KEYS.dbWorkers, "[]") ?: "[]")
        val gardens = JSONArray(prefs.getString(KEYS.dbGardens, "[]") ?: "[]")

        if (workers.length() == 0) {
            reminders.add(
                AppEvent(
                    id = "no_worker",
                    message = t("notif_no_worker_empty"),
                    type = "reminder",
                    action = { navigate("/settings") },
                    actionLabel = t("notif_setup"),
                ),
            )
        }

        if (gardens.length() == 0) {
            reminders.add(
                AppEvent(
                    id = "no_garden",
                    message = t("notif_no_garden_empty"),
                    type = "reminder",
                    action = { navigate("/settings") },
                    actionLabel = t("notif_setup"),
                ),
            )
        }

        if (workers.length() > 0 && gardens.length() > 0) {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val records = JSONArray(prefs.getString(KEYS.dbRecords, "[]") ?: "[]")
            var hasRecordToday = false
            for (i in 0 until records.length()) {
                if (records.optJSONObject(i)?.optString("date") == today) {
                    hasRecordToday = true
                    break
                }
            }
            if (!hasRecordToday) {
                reminders.add(
                    AppEvent(
                        id = "no_record_today",
                        message = t("notif_no_record_today"),
                        type = "reminder",
                        action = { navigate("/") },
                        actionLabel = t("notif_add_now"),
                    ),
                )
            }
        }
    } catch (_: Throwable) {}
    return reminders
}

@Composable
private fun LucideBellIcon(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        scale(sx, sy, Offset.Zero) {
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val body = Path().apply {
                moveTo(6f, 8f)
                cubicTo(6f, 4.686f, 8.686f, 2f, 12f, 2f)
                cubicTo(15.314f, 2f, 18f, 4.686f, 18f, 8f)
                cubicTo(18f, 15f, 21f, 17f, 21f, 17f)
                lineTo(3f, 17f)
                cubicTo(3f, 17f, 6f, 15f, 6f, 8f)
            }
            drawPath(body, color = color, style = stroke)
            val clapper = Path().apply {
                moveTo(10.3f, 21f)
                cubicTo(10.65f, 21.6f, 11.29f, 22f, 12f, 22f)
                cubicTo(12.71f, 22f, 13.35f, 21.6f, 13.7f, 21f)
            }
            drawPath(clapper, color = color, style = stroke)
        }
    }
}

@Composable
private fun LucideCloseIcon(size: Dp, color: Color, strokeWidth: Float = 2.2f) {
    Canvas(modifier = Modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        scale(sx, sy, Offset.Zero) {
            drawLine(color, Offset(18f, 6f), Offset(6f, 18f), strokeWidth, StrokeCap.Round)
            drawLine(color, Offset(6f, 6f), Offset(18f, 18f), strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun LucideChevronRightIcon(size: Dp, color: Color, strokeWidth: Float = 2.4f) {
    Canvas(modifier = Modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        scale(sx, sy, Offset.Zero) {
            val p = Path().apply {
                moveTo(9f, 18f)
                lineTo(15f, 12f)
                lineTo(9f, 6f)
            }
            drawPath(p, color = color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun NotificationProvider(content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val controller = remember(scope) { NotificationController(scope) }

    CompositionLocalProvider(LocalNotificationController provides controller) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
            NotificationCenter(controller)
        }
    }
}

@Composable
private fun NotificationCenter(controller: NotificationController) {
    val t = useT()
    val totalCount = controller.events.size + controller.reminders.size

    // Backdrop
    AnimatedVisibility(
        visible = controller.isOpen,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(180)),
        modifier = Modifier
            .fillMaxSize()
            .zIndex(200f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6B15171C)) // rgba(21,23,28,0.42)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { controller.isOpen = false },
                ),
        )
    }

    // Panel
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(201f),
        contentAlignment = Alignment.TopCenter,
    ) {
        val maxSheetHeight = maxHeight * 0.82f

        AnimatedVisibility(
            visible = controller.isOpen,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 30f / (2f * kotlin.math.sqrt(340f)), stiffness = 340f),
                initialOffsetY = { -it },
            ) + fadeIn(tween(160)),
            exit = slideOutVertically(
                animationSpec = spring(dampingRatio = 30f / (2f * kotlin.math.sqrt(340f)), stiffness = 340f),
                targetOffsetY = { -it },
            ) + fadeOut(tween(140)),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 512.dp) // max-w-lg
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .shadow(
                        elevation = CN.dockShadowElevation,
                        shape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp),
                    )
                    .themeSurface(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp), elevation = 6.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp), // px-5 pt-5 pb-3
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp), // gap-2.5
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp) // w-9 h-9
                                .clip(CircleShape)
                                .background(CN.well),
                            contentAlignment = Alignment.Center,
                        ) {
                            LucideBellIcon(size = 16.dp, color = CN.ink, strokeWidth = 2.2f)
                        }
                        Text(
                            text = t("notif_title"),
                            color = CN.ink,
                            fontSize = 20.sp, // text-xl
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.5).sp,
                            fontFamily = CN.fontRounded,
                        )
                        if (totalCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(CN.accent)
                                    .padding(horizontal = 8.dp, vertical = 2.dp), // px-2 py-0.5
                            ) {
                                Text(
                                    text = totalCount.toString(),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp), // gap-2
                    ) {
                        if (controller.events.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(CN.well)
                                    .clickable { controller.clearAll() }
                                    .padding(horizontal = 12.dp, vertical = 6.dp), // px-3 py-1.5
                            ) {
                                Text(
                                    text = t("notif_clear_all"),
                                    color = CN.ink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = CN.fontRounded,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp) // w-8 h-8
                                .clip(CircleShape)
                                .background(CN.well)
                                .clickable { controller.isOpen = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            LucideCloseIcon(size = 16.dp, color = CN.ink, strokeWidth = 2.2f)
                        }
                    }
                }

                // Content
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp), // px-4 pb-3
                    verticalArrangement = Arrangement.spacedBy(12.dp), // space-y-3
                ) {
                    if (totalCount == 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp), // py-12
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp), // gap-3
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp) // w-14 h-14
                                    .clip(CircleShape)
                                    .background(CN.well),
                                contentAlignment = Alignment.Center,
                            ) {
                                LucideBellIcon(size = 24.dp, color = CN.tertiary, strokeWidth = 2f)
                            }
                            Text(
                                text = t("notif_empty"),
                                color = CN.secondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = CN.fontBody,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        if (controller.reminders.isNotEmpty()) {
                            Column {
                                Text(
                                    text = t("notif_section_reminders").uppercase(),
                                    color = CN.tertiary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 11.sp * 0.08f,
                                    fontFamily = CN.fontRounded,
                                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp), // px-1 mb-2
                                )
                                controller.reminders.forEach { item ->
                                    NotifItem(
                                        item = item,
                                        onRemove = { controller.removeReminder(it) },
                                        onClose = { controller.isOpen = false },
                                    )
                                }
                            }
                        }
                        if (controller.events.isNotEmpty()) {
                            Column {
                                Text(
                                    text = t("notif_section_activity").uppercase(),
                                    color = CN.tertiary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 11.sp * 0.08f,
                                    fontFamily = CN.fontRounded,
                                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                                )
                                controller.events.forEach { item ->
                                    NotifItem(
                                        item = item,
                                        onRemove = { controller.removeEvent(it) },
                                        onClose = { controller.isOpen = false },
                                    )
                                }
                            }
                        }
                    }
                }

                // Drag handle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { controller.isOpen = false }
                        .padding(vertical = 12.dp), // py-3
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp) // w-10
                            .height(4.dp) // h-1
                            .clip(RoundedCornerShape(999.dp))
                            .background(CN.well),
                    )
                }
            }
        }
    }
}

@Composable
private fun NotifItem(
    item: AppEvent,
    onRemove: (String) -> Unit,
    onClose: () -> Unit,
) {
    val isPersistent = item.id in PERSISTENT_IDS

    LaunchedEffect(item.id, isPersistent) {
        if (isPersistent) return@LaunchedEffect
        delay(5000)
        onRemove(item.id)
    }

    val isReminder = item.type == "reminder"
    val timeText = remember(item.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp) // mb-2
            .clip(RoundedCornerShape(20.dp))
            .background(if (isReminder) CN.accentSoft else CN.canvas)
            .padding(14.dp), // p-3.5
        horizontalArrangement = Arrangement.spacedBy(12.dp), // gap-3
        verticalAlignment = Alignment.Top,
    ) {
        item.icon?.let { iconContent ->
            Box(modifier = Modifier.padding(top = 2.dp)) {
                iconContent()
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.message,
                color = CN.ink,
                fontSize = 14.sp,
                lineHeight = 22.sp, // leading-relaxed
                fontWeight = FontWeight.Medium,
                fontFamily = CN.fontBody,
            )
            if (item.action != null && !item.actionLabel.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(6.dp)) // mt-1.5
                Row(
                    modifier = Modifier.clickable {
                        onClose()
                        item.action.invoke()
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp), // gap-1
                ) {
                    Text(
                        text = item.actionLabel,
                        color = if (isReminder) CN.accent else CN.ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = CN.fontRounded,
                    )
                    LucideChevronRightIcon(
                        size = 14.dp,
                        color = if (isReminder) CN.accent else CN.ink,
                        strokeWidth = 2.4f,
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(4.dp)) // mt-1
                Text(
                    text = timeText,
                    color = CN.tertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    fontFamily = CN.fontBody,
                )
            }
        }

        Box(
            modifier = Modifier
                .clickable { onRemove(item.id) }
                .padding(4.dp), // p-1
        ) {
            LucideCloseIcon(size = 16.dp, color = CN.secondary, strokeWidth = 2.2f)
        }
    }
}
