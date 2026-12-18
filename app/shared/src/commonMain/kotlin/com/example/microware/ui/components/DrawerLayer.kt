package com.example.microware.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.AnimationVector4D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced

/**
 * The handles that share a screen. Handles in the same slot of a layer hand their position over
 * to each other, so a handle keeps moving smoothly when the page beneath it swaps in a different
 * toolbar, even one laid out in a different box.
 *
 * Handle positions are kept relative to the layer's [bounds], or to the whole window when it has
 * none, so they mean the same thing to every box in the layer.
 */
class DrawerLayer {
    internal val morphProgression = mutableMapOf<HandleSlot, Animatable<Float, AnimationVector1D>>()
    private val rectProgression = mutableStateMapOf<HandleSlot, Animatable<Rect, AnimationVector4D>>()
    internal var bounds: LayoutCoordinates? = null

    /** Where [layout] sits in this layer. */
    internal fun originOf(layout: LayoutCoordinates): Offset =
        (bounds ?: layout.findRootCoordinates()).localPositionOf(layout, Offset.Zero)

    /** Where the handle in [slot] is in this layer, once one has been placed there. */
    internal fun rectOf(slot: HandleSlot): Rect? = rectProgression[slot]?.value

    /** Moves the handle in [slot] to [target], starting [from] there when the slot has no handle yet. */
    internal suspend fun move(slot: HandleSlot, from: Rect, target: Rect) {
        rectProgression
            .getOrPut(slot) { Animatable(from, Rect.VectorConverter) }
            .animateTo(target, tween(durationMillis = HandleMorphDurationMillis))
    }
}

private val ScreenDrawerLayer = DrawerLayer()

internal val LocalDrawerLayer = staticCompositionLocalOf { ScreenDrawerLayer }

/** A screen of its own inside a drawer, whose handles and drawers sit above the drawer's content. */
@Composable
fun DrawerSubscreen(
    modifier: Modifier = Modifier,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    val layer = remember { DrawerLayer() }
    CompositionLocalProvider(LocalDrawerLayer provides layer) {
        BoxWithConstraints(modifier.fillMaxSize().onPlaced { layer.bounds = it }) {
            content()
        }
    }
}
