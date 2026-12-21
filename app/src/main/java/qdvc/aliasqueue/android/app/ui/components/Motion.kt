package qdvc.aliasqueue.android.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/*
 * The app's two motion vocabularies, and only two (spec A8/B7):
 *
 *  - Depth: a horizontal slide, for moving along a hierarchy (Used → record,
 *    Settings pages, and opening a full-screen view over the tabs).
 *  - Lateral: a non-directional scale-and-fade, for switching bottom-bar slots,
 *    which have no order relative to one another.
 *
 * Every AnimatedContent here snaps its size (`SizeTransform { snap() }`). The
 * default animates the container's height during the slide, which makes screens
 * of different heights drift in diagonally from a corner (Cursed Knowledge).
 *
 * `using` is a member of AnimatedContentTransitionScope, so it only resolves
 * inside a transitionSpec lambda, never in a helper function (Cursed Knowledge);
 * hence the transforms are built inline below.
 *
 * Each content lambda must switch on its own argument, never on outer state, or
 * the outgoing frame renders the new screen too (Cursed Knowledge).
 */

private const val DEPTH_MS = 280

/** Depth navigation between states of [T]; direction comes from [depthOf]. */
@Composable
fun <T> SlideNavHost(
    target: T,
    depthOf: (T) -> Int,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState = target,
        modifier = modifier,
        transitionSpec = {
            val deeper = depthOf(targetState) > depthOf(initialState)
            val transform: ContentTransform = if (deeper) {
                (slideInHorizontally(tween(DEPTH_MS)) { it } + fadeIn(tween(DEPTH_MS))) togetherWith
                    (slideOutHorizontally(tween(DEPTH_MS)) { -it / 4 } + fadeOut(tween(DEPTH_MS)))
            } else {
                (slideInHorizontally(tween(DEPTH_MS)) { -it / 4 } + fadeIn(tween(DEPTH_MS))) togetherWith
                    (slideOutHorizontally(tween(DEPTH_MS)) { it } + fadeOut(tween(DEPTH_MS)))
            }
            transform.using(SizeTransform(clip = false) { _, _ -> snap() })
        },
        label = "slide-nav",
        content = { content(it) },
    )
}

/**
 * A full-screen view laid over the tabs (Settings, Show large). Opening it is a
 * step deeper, so it slides in from the right and slides back out to the right;
 * the tabs underneath stay put. [content] receives null while nothing is shown.
 */
@Composable
fun <T : Any> OverlayHost(
    target: T?,
    modifier: Modifier = Modifier,
    content: @Composable (T?) -> Unit,
) {
    AnimatedContent(
        targetState = target,
        modifier = modifier,
        transitionSpec = {
            val transform: ContentTransform = if (targetState != null) {
                val enter = slideInHorizontally(tween(DEPTH_MS)) { it } + fadeIn(tween(DEPTH_MS))
                // Nothing to animate out when the tabs were showing (initial null).
                val exit = if (initialState == null) ExitTransition.None else fadeOut(tween(DEPTH_MS))
                enter togetherWith exit
            } else {
                EnterTransition.None togetherWith
                    (slideOutHorizontally(tween(DEPTH_MS)) { it } + fadeOut(tween(DEPTH_MS)))
            }
            transform.using(SizeTransform(clip = false) { _, _ -> snap() })
        },
        label = "overlay",
        content = { content(it) },
    )
}

/** The lateral (slot-switch) transition: arrive by scaling up, leave by receding. */
@Composable
fun <T> SlotSwitchHost(
    target: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState = target,
        modifier = modifier,
        transitionSpec = {
            val enter = scaleIn(initialScale = 0.92f, animationSpec = tween(280)) +
                fadeIn(animationSpec = tween(280))
            val exit = slideOutHorizontally(animationSpec = tween(220)) { -it / 6 } +
                fadeOut(animationSpec = tween(220))
            (enter togetherWith exit).using(SizeTransform(clip = false) { _, _ -> snap() })
        },
        label = "slot-switch",
        content = { content(it) },
    )
}
