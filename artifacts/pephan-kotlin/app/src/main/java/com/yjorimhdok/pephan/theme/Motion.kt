package com.yjorimhdok.pephan.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.IntOffset

/**
 * Shared silky motion tokens matching SplashScreen & IntroScreen.
 * GPU-friendly damping and curves so every tap, sheet, and route transition feels soft and responsive.
 */
object CNMotion {
    val EaseOutExpo = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseOutSoft = FastOutSlowInEasing

    /** Tactile, slightly buoyant spring for button/card press feedback. */
    val PressSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.68f,
        stiffness = 400f,
    )

    /** Gentle damped spring for panels, sheets, and floating bars. */
    val PanelSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.80f,
        stiffness = 300f,
    )

    val OffsetSpring: SpringSpec<IntOffset> = spring(
        dampingRatio = 0.82f,
        stiffness = 300f,
    )

    /** Slightly firmer spring for indicator pills and toggles. */
    val IndicatorSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.74f,
        stiffness = 420f,
    )
}
