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

    // Material shared-axis timing: 300 ms total; the outgoing page is fully faded by ~90 ms and
    // the incoming page fades in after that. No overlapping fades = no "double exposure".
    private const val AXIS_MS = 320
    private const val FADE_OUT_MS = 90
    private const val FADE_IN_DELAY_MS = 90
    private const val FADE_IN_MS = AXIS_MS - FADE_IN_DELAY_MS
    private const val SLIDE_FRACTION = 10 // pages travel 1/10 of the width

    // --- Push / pop between screens (shared axis X) ---------------------------------------

    /** New screen slides in a short way from the right, fading in after the old one is gone. */
    val push: EnterTransition =
        slideInHorizontally(tween(AXIS_MS, easing = EmphasizedDecelerate)) { it / SLIDE_FRACTION } +
            fadeIn(tween(FADE_IN_MS, delayMillis = FADE_IN_DELAY_MS, easing = LinearOutSlowIn))

    /** Old screen moves the same distance left and fades out quickly. */
    val pushExit: ExitTransition =
        slideOutHorizontally(tween(AXIS_MS, easing = EmphasizedDecelerate)) { -it / SLIDE_FRACTION } +
            fadeOut(tween(FADE_OUT_MS, easing = FastOutLinearIn))

    /** Back: previous screen returns from the left (mirror of push). */
    val pop: EnterTransition =
        slideInHorizontally(tween(AXIS_MS, easing = EmphasizedDecelerate)) { -it / SLIDE_FRACTION } +
            fadeIn(tween(FADE_IN_MS, delayMillis = FADE_IN_DELAY_MS, easing = LinearOutSlowIn))

    /**
     * Back: current screen slides right, shrinks a little and fades. During the predictive back
     * gesture this plays under the finger, so it reads like Android's own back preview.
     */
    val popExit: ExitTransition =
        slideOutHorizontally(tween(AXIS_MS, easing = EmphasizedDecelerate)) { it / SLIDE_FRACTION } +
            scaleOut(tween(AXIS_MS, easing = EmphasizedDecelerate), targetScale = 0.92f) +
            fadeOut(tween(FADE_OUT_MS + 60, easing = FastOutLinearIn))

    // --- Switching bottom-bar tabs (fade through) -----------------------------------------

    /** Tabs aren't "deeper", so no sideways motion: old fades out, new fades + settles in. */
    val tabEnter: EnterTransition =
        fadeIn(tween(210, delayMillis = FADE_IN_DELAY_MS, easing = LinearOutSlowIn)) +
            scaleIn(tween(210, delayMillis = FADE_IN_DELAY_MS, easing = EmphasizedDecelerate), initialScale = 0.96f)
    val tabExit: ExitTransition = fadeOut(tween(FADE_OUT_MS, easing = FastOutLinearIn))

    // --- Now Playing sheet ----------------------------------------------------------------

    /** Springs are interruptible: tapping the mini player twice never "jumps". */
    val sheetEnter: EnterTransition =
        slideInVertically(
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f, visibilityThreshold = IntOffset.VisibilityThreshold),
        ) { it } + fadeIn(tween(160))

    val sheetExit: ExitTransition =
        slideOutVertically(tween(300, easing = EmphasizedAccelerate)) { it } +
            fadeOut(tween(200, delayMillis = 100))
}
