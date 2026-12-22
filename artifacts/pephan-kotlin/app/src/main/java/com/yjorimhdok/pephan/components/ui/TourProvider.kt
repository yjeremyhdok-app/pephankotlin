package com.yjorimhdok.pephan.components.ui

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.hooks.useT
import kotlin.math.roundToInt

/**
 * Port 1:1 từ: artifacts/pephan/src/components/ui/TourProvider.tsx
 */
object TourStepIds {
    const val SEARCH = "step-search"
    const val WORKER = "step-worker"
    const val GARDEN = "step-garden"
    const val TOTALS = "step-totals"
    val ALL = listOf(SEARCH, WORKER, GARDEN, TOTALS)
}

@Stable
class TourController(
    private val prefs: SharedPreferences,
    private val onTourDone: (() -> Unit)? = null,
) {
    var isActive by mutableStateOf(false)
        private set

    var currentStepIndex by mutableIntStateOf(0)
        private set

    internal val stepRects = mutableStateMapOf<String, Rect>()

    fun registerRect(stepId: String, rect: Rect) {
        stepRects[stepId] = rect
    }

    fun unregisterRect(stepId: String) {
        stepRects.remove(stepId)
    }

    fun startTour() {
        isActive = true
        currentStepIndex = 0
    }

    fun nextStep() {
        if (currentStepIndex < TourStepIds.ALL.size - 1) {
            currentStepIndex += 1
        } else {
            endTour()
        }
    }

    fun endTour() {
        isActive = false
        try {
            prefs.edit().putString("pephan_tour_done", "true").apply()
        } catch (_: Throwable) {}
        onTourDone?.invoke()
    }
}

val LocalTourController = staticCompositionLocalOf<TourController> {
    error("useTour must be used within TourProvider")
}

@Composable
fun useTour(): TourController = LocalTourController.current

/**
 * Compose equivalent of `data-tour-step="..."` DOM attribute.
 */
@Composable
fun Modifier.tourStep(stepId: String): Modifier {
    val tour = LocalTourController.current
    DisposableEffect(stepId, tour) {
        onDispose { tour.unregisterRect(stepId) }
    }
    return this.onGloballyPositioned { coords ->
        tour.registerRect(stepId, coords.boundsInRoot())
    }
}

private data class TourStepInfo(
    val id: String,
    val title: String,
    val description: String,
)

@Composable
fun TourProvider(
    prefs: SharedPreferences,
    onTourDone: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val controller = remember(prefs) { TourController(prefs, onTourDone) }
    val t = useT()
    val density = LocalDensity.current

    val tourSteps = listOf(
        TourStepInfo(TourStepIds.SEARCH, t("tour_step_search_title"), t("tour_step_search_desc")),
        TourStepInfo(TourStepIds.WORKER, t("tour_step_worker_title"), t("tour_step_worker_desc")),
        TourStepInfo(TourStepIds.GARDEN, t("tour_step_garden_title"), t("tour_step_garden_desc")),
        TourStepInfo(TourStepIds.TOTALS, t("tour_step_totals_title"), t("tour_step_totals_desc")),
    )

    CompositionLocalProvider(LocalTourController provides controller) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()

            AnimatedVisibility(
                visible = controller.isActive,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(100f),
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val containerW = constraints.maxWidth.toFloat()
                    val containerH = constraints.maxHeight.toFloat()
                    val currentStep = tourSteps.getOrNull(controller.currentStepIndex)
                    val rect = currentStep?.let { controller.stepRects[it.id] }
                    val padPx = with(density) { 8.dp.toPx() }
                    val gap12Px = with(density) { 12.dp.toPx() }
                    val h90Px = with(density) { 90.dp.toPx() }
                    val h50Px = with(density) { 50.dp.toPx() }
                    val w100Px = with(density) { 100.dp.toPx() }
                    val w212Px = with(density) { 212.dp.toPx() }

                    // Backdrop with cutout — always clickable to advance
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(rect) {
                                detectTapGestures { offset ->
                                    if (rect != null &&
                                        offset.x >= rect.left - padPx &&
                                        offset.x <= rect.right + padPx &&
                                        offset.y >= rect.top - padPx &&
                                        offset.y <= rect.bottom + padPx
                                    ) {
                                        return@detectTapGestures
                                    }
                                    controller.nextStep()
                                }
                            },
                    ) {
                        val path = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(Rect(0f, 0f, size.width, size.height))
                            if (rect != null) {
                                addRect(
                                    Rect(
                                        left = (rect.left - padPx).coerceAtLeast(0f),
                                        top = (rect.top - padPx).coerceAtLeast(0f),
                                        right = (rect.right + padPx).coerceAtMost(size.width),
                                        bottom = (rect.bottom + padPx).coerceAtMost(size.height),
                                    ),
                                )
                            }
                        }
                        drawPath(path = path, color = Color.Black.copy(alpha = 0.6f))
                    }

                    val tooltipTopPx = if (rect != null) {
                        if (rect.bottom + gap12Px > containerH - h90Px) {
                            rect.top - gap12Px - h90Px
                        } else {
                            rect.bottom + gap12Px
                        }
                    } else {
                        containerH / 2f - h50Px
                    }

                    val tooltipLeftPx = if (rect != null) {
                        (rect.left + rect.width / 2f - w100Px)
                            .coerceIn(gap12Px, (containerW - w212Px).coerceAtLeast(gap12Px))
                    } else {
                        containerW / 2f - w100Px
                    }

                    if (currentStep != null) {
                        AnimatedContent(
                            targetState = controller.currentStepIndex,
                            transitionSpec = {
                                (fadeIn(spring(stiffness = 400f, dampingRatio = 28f / (2f * kotlin.math.sqrt(400f)))) +
                                    scaleIn(initialScale = 0.92f) +
                                    slideInVertically { with(density) { 8.dp.roundToPx() } })
                                    .togetherWith(
                                        fadeOut(tween(120)) +
                                            scaleOut(targetScale = 0.92f) +
                                            slideOutVertically { with(density) { 8.dp.roundToPx() } },
                                    )
                            },
                            modifier = Modifier.offset {
                                IntOffset(tooltipLeftPx.roundToInt(), tooltipTopPx.roundToInt())
                            },
                            label = "tour_tooltip",
                        ) { idx ->
                            val step = tourSteps[idx]
                            Column(
                                modifier = Modifier
                                    .width(200.dp)
                                    .shadow(elevation = 16.dp, shape = RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {},
                                    )
                                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
                            ) {
                                Text(
                                    text = step.title,
                                    color = Color(0xFF1F2937), // text-gray-800
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp, // leading-tight
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(2.dp)) // mt-0.5
                                Text(
                                    text = step.description,
                                    color = Color(0xFF6B7280), // text-gray-500
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp, // leading-snug
                                )
                                Spacer(modifier = Modifier.height(8.dp)) // mt-2
                                Row(
                                    modifier = Modifier.width(176.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${idx + 1}/${tourSteps.size}",
                                        color = Color(0xFFD1D5DB), // text-gray-300
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp), // gap-1.5
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = t("tour_skip"),
                                            color = Color(0xFF9CA3AF), // text-gray-400
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier
                                                .clickable { controller.endTour() }
                                                .padding(horizontal = 6.dp, vertical = 2.dp), // px-1.5 py-0.5
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp)) // rounded-lg
                                                .background(Color(0xFF2563EB)) // bg-blue-600
                                                .clickable { controller.nextStep() }
                                                .padding(horizontal = 10.dp, vertical = 4.dp), // px-2.5 py-1
                                        ) {
                                            Text(
                                                text = if (idx < tourSteps.size - 1) t("tour_next") else t("tour_done"),
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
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
    }
}
