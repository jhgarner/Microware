package com.example.microware.guide

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A touch in progress that the guide let through, and the cue it [follows], if any. */
internal class GuidedTouch(val follows: Cue?)

internal class GuideSurfaceState {
    lateinit var coordinates: LayoutCoordinates

    var touch by mutableStateOf<GuidedTouch?>(null)

    fun boundsOf(layout: LayoutCoordinates): Rect = coordinates.localBoundingBoxOf(layout)
}

internal val LocalGuideSurface = staticCompositionLocalOf<GuideSurfaceState?> { null }

/**
 * Lets the guide, if there is one, light up and hold back [content]. Each window needs a surface of
 * its own, so popups have one too.
 */
@Composable
fun GuideSurface(content: @Composable () -> Unit) {
    val guide = LocalGuide.current ?: return content()
    val surface = remember { GuideSurfaceState() }
    val nudge = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(
        Modifier
            .onPlaced { surface.coordinates = it }
            .holdingBackTouches(guide, surface) {
                scope.launch {
                    nudge.snapTo(1f)
                    nudge.animateTo(0f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium))
                }
            },
    ) {
        CompositionLocalProvider(LocalGuideSurface provides surface, content = content)
        GuideLight(guide, surface, nudge = { nudge.value }, Modifier.matchParentSize())
    }
}

/** Dims everything but what the guide has lit, and acts out the gesture to make. */
@Composable
private fun GuideLight(guide: Guide, surface: GuideSurfaceState, nudge: () -> Float, modifier: Modifier) {
    val cue = guide.cue
    val target = cue?.let { guide.boundsOf(it.start, surface) }
    val touch = surface.touch
    val dragging = touch?.follows is Cue.Drag && cue is Cue.Drag
    val dimness by animateFloatAsState(if (dragging) DimnessWhileDragging else Dimness)
    Canvas(modifier) { drawDimness(dimness, guide.litIn(surface)) }

    if (target == null || cue is Cue.Play) return
    val focus by animateRectAsState(target, spring(stiffness = Spring.StiffnessMediumLow))
    Canvas(modifier) { drawFocus(focus, nudge()) }

    if (touch?.follows == cue) return
    if (cue is Cue.Trace && !rememberIsHesitating(touch)) return
    key(cue) {
        val time by rememberInfiniteTransition().animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(HintDurationMillis, easing = LinearEasing)),
        )
        Canvas(modifier) {
            when {
                cue is Cue.Drag -> guide.boundsOf(cue.end, surface)?.let { end ->
                    drawDragHint(from = target.center, to = end.center, time, cue.holds)
                }
                cue is Cue.Trace -> {
                    val from = guide.boundsOf(cue.from, surface)
                    val to = guide.boundsOf(cue.to, surface)
                    if (from != null && to != null) drawDragHint(from.center, to.center, time)
                }
                cue is Cue.Pinch -> drawPinchHint(target, time, cue.out)
                cue is Cue.Scribble -> drawScribbleHint(target, time)
                cue is Cue.Slide -> guide.boundsOf(cue.end, surface)?.let { end ->
                    drawDragHint(from = target.slideStart, to = end.center, time)
                }
                else -> drawTapHint(target, time)
            }
        }
    }
}

/** Whether it has been a moment since the last [touch], so that hints stay out of the way of drawing. */
@Composable
private fun rememberIsHesitating(touch: GuidedTouch?): Boolean {
    val hesitating by produceState(initialValue = false, touch) {
        value = false
        delay(HesitationMillis)
        value = true
    }
    return hesitating
}

private const val Dimness = .6f
private const val DimnessWhileDragging = .2f
private const val HintDurationMillis = 1800
private const val HesitationMillis = 1200L

/** Swallows every touch that begins somewhere the guide isn't using, telling [onRefused]. */
private fun Modifier.holdingBackTouches(guide: Guide, surface: GuideSurfaceState, onRefused: () -> Unit) =
    pointerInput(guide, surface) {
        fun isRefused(position: Offset) = guide.usableIn(surface).none { it.contains(position) }

        awaitPointerEventScope {
            val refused = mutableSetOf<PointerId>()
            while (true) {
                val changes = awaitPointerEvent(PointerEventPass.Initial).changes
                for (change in changes) {
                    if (change.changedToDown()) {
                        if (isRefused(change.position)) {
                            refused += change.id
                            onRefused()
                        } else if (surface.touch == null) {
                            surface.touch = GuidedTouch(guide.cueAt(change.position, surface))
                        }
                    }
                    if (change.id in refused) change.consume()
                }
                if (changes.none { it.pressed && it.id !in refused }) surface.touch = null
                refused -= changes.filterNot { it.pressed }.map { it.id }
            }
        }
    }
