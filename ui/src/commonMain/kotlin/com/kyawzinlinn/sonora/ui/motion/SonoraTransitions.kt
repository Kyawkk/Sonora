package com.kyawzinlinn.sonora.ui.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.unit.IntOffset

/**
 * App-wide screen motion, following Material 3 motion: short distances, emphasized easing,
 * pages are opaque (see ProvideNavAnimatedScope) and fades never overlap, so two pages never
 * show through each other. Translation / alpha / a light scale only — all GPU-cheap.
 */
object SonoraTransitions {
    private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    private val LinearOutSlowIn = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)
    private val FastOutLinearIn = CubicBezierEasing(0.4f, 0.0f, 1.0f, 1.0f)

    // Shared-axis timing: 280 ms continuous motion with immediate overlapping fades so there is
    // never a blank flash between screens; pages are opaque (see ProvideNavAnimatedScope).
    private const val AXIS_MS = 280
    private const val ENTER_FADE_MS = 210
    private const val EXIT_FADE_MS = 160
    private const val SLIDE_FRACTION = 12 // subtle 1/12 width travel for calm, GPU-cheap motion

    // --- Push / pop between screens (shared axis X) ---------------------------------------

    /** New screen slides in smoothly from the right with immediate fade. */
    val push: EnterTransition =
        slideInHorizontally(tween(AXIS_MS, easing = EmphasizedDecelerate)) { it / SLIDE_FRACTION } +
            fadeIn(tween(ENTER_FADE_MS, easing = LinearOutSlowIn))

    /** Old screen drifts left and fades out smoothly. */
    val pushExit: ExitTransition =
        slideOutHorizontally(tween(AXIS_MS, easing = EmphasizedDecelerate)) { -it / SLIDE_FRACTION } +
            fadeOut(tween(EXIT_FADE_MS, easing = FastOutLinearIn))

    /** Back: previous screen returns smoothly from the left (mirror of push). */
    val pop: EnterTransition =
        slideInHorizontally(tween(AXIS_MS, easing = EmphasizedDecelerate)) { -it / SLIDE_FRACTION } +
            fadeIn(tween(ENTER_FADE_MS, easing = LinearOutSlowIn))

    /**
     * Back: current screen slides right, subtly scales down and fades. During the predictive back
     * gesture this plays under the finger, so it reads like Android's own back preview.
     */
    val popExit: ExitTransition =
        slideOutHorizontally(tween(AXIS_MS, easing = EmphasizedDecelerate)) { it / SLIDE_FRACTION } +
            scaleOut(tween(AXIS_MS, easing = EmphasizedDecelerate), targetScale = 0.94f) +
            fadeOut(tween(EXIT_FADE_MS, easing = FastOutLinearIn))

    // --- Switching bottom-bar tabs (fast crossfade) ---------------------------------------

    /** Tabs aren't "deeper", so use a crisp crossfade with no full-screen scale jank. */
    val tabEnter: EnterTransition =
        fadeIn(tween(170, easing = LinearOutSlowIn))
    val tabExit: ExitTransition =
        fadeOut(tween(120, easing = FastOutLinearIn))

    // --- Now Playing sheet ----------------------------------------------------------------

    /** Interruptible springs on both enter and exit: rapid open/close never "jumps". */
    val sheetEnter: EnterTransition =
        slideInVertically(
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f, visibilityThreshold = IntOffset.VisibilityThreshold),
        ) { it } + fadeIn(tween(150, easing = LinearOutSlowIn))

    val sheetExit: ExitTransition =
        slideOutVertically(
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 500f, visibilityThreshold = IntOffset.VisibilityThreshold),
        ) { it } + fadeOut(tween(180, easing = EmphasizedAccelerate))
}
