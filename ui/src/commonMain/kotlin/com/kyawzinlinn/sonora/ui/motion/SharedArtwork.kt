package com.kyawzinlinn.sonora.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.layout.statusBarsPadding

/*
 * Shared artwork between screens: a playlist/album cover or an artist photo flies from the
 * card you tapped into the header of the page it opens (and back again on back / predictive back).
 *
 * How it fits together:
 *  - The app shell provides the SharedTransitionScope and, per destination, the navigation
 *    AnimatedVisibilityScope.
 *  - A card, when tapped, leaves an [ArtworkHandoff] note (target id, transition key, artwork,
 *    title). Callers keep navigating by id as before.
 *  - The destination takes the note for its id, shows its real header straight away with that
 *    artwork (so there's something to fly to on the first frame), and tags its header artwork with
 *    the same key.
 */

/** Set by the app shell around the NavHost. */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/** Set by the app shell inside each navigation destination. */
val LocalNavAnimatedScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Set by the app shell; cards write to it, destinations read from it. */
val LocalArtworkHandoff = staticCompositionLocalOf<ArtworkHandoff?> { null }

data class PendingArtwork(
    /** Playlist / album / artist id the tapped card opens. */
    val targetId: String,
    /** Unique per card on screen (includes its row), so duplicates don't clash. */
    val key: String,
    val artworkUrl: String?,
    val title: String,
)

class ArtworkHandoff {
    private var pending: PendingArtwork? = null

    fun prepare(artwork: PendingArtwork) {
        pending = artwork
    }

    /** Returns the note if it was left for [targetId], and clears it. */
    fun take(targetId: String): PendingArtwork? =
        pending?.takeIf { it.targetId == targetId }?.also { pending = null }
}

/** For a destination screen: the artwork handed over by the card that opened it, if any. */
@Composable
fun rememberArtworkHandoff(targetId: String): PendingArtwork? {
    val handoff = LocalArtworkHandoff.current
    return remember(targetId) { handoff?.take(targetId) }
}

/**
 * Wraps one navigation destination: provides its navigation scope (for shared artwork) and gives
 * the page a solid background, so during transitions the page underneath never shows through.
 */
@Composable
fun ProvideNavAnimatedScope(
    scope: AnimatedVisibilityScope,
    /** True for pages that draw under the status bar themselves (Home's glass bar, detail heroes). */
    edgeToEdge: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalNavAnimatedScope provides scope) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Background first, so the status-bar strip is painted too.
                .background(MaterialTheme.colorScheme.background)
                .then(if (edgeToEdge) Modifier else Modifier.statusBarsPadding()),
        ) {
            content()
        }
    }
}

private val ArtworkBoundsTransform = BoundsTransform { _, _ ->
    spring(
        dampingRatio = 0.92f,
        stiffness = 320f,
        visibilityThreshold = Rect.VisibilityThreshold,
    )
}

private val TitleBoundsTransform = BoundsTransform { _, _ ->
    spring(
        dampingRatio = 0.94f,
        stiffness = 340f,
        visibilityThreshold = Rect.VisibilityThreshold,
    )
}

/**
 * Returns a click handler that records an [ArtworkHandoff] note before invoking [onClick],
 * avoiding duplicated handoff boilerplate across playlist, album, and artist cards.
 */
@Composable
fun rememberSharedArtworkClick(
    targetId: String,
    sharedKey: String?,
    artworkUrl: String?,
    title: String,
    onClick: () -> Unit,
): () -> Unit {
    val handoff = LocalArtworkHandoff.current
    return remember(handoff, targetId, sharedKey, artworkUrl, title, onClick) {
        {
            if (sharedKey != null) {
                handoff?.prepare(PendingArtwork(targetId, sharedKey, artworkUrl, title))
            }
            onClick()
        }
    }
}

/**
 * Marks artwork as shared under [key]. No-op when [key] is null or outside navigation
 * (previews, Now Playing), so it is safe to apply unconditionally.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedArtwork(key: String?, shape: Shape): Modifier {
    val transitionScope = LocalSharedTransitionScope.current
    val navScope = LocalNavAnimatedScope.current
    if (key == null || transitionScope == null || navScope == null) return this
    return with(transitionScope) {
        this@sharedArtwork.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = navScope,
            boundsTransform = ArtworkBoundsTransform,
            clipInOverlayDuringTransition = OverlayClip(shape),
            zIndexInOverlay = 1f,
        )
    }
}

/**
 * Marks a card or header title as shared under `"title:$key"` using [SharedTransitionScope.sharedBounds]
 * so the title glides smoothly between cards/rows and detail headers.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedTitle(key: String?): Modifier {
    val transitionScope = LocalSharedTransitionScope.current
    val navScope = LocalNavAnimatedScope.current
    if (key == null || transitionScope == null || navScope == null) return this
    return with(transitionScope) {
        this@sharedTitle.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "title:$key"),
            animatedVisibilityScope = navScope,
            boundsTransform = TitleBoundsTransform,
            zIndexInOverlay = 2f,
        )
    }
}
