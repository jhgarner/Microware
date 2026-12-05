package com.example.microware.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.AnimationVector4D
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect

/**
 * The handles, drawers and scrim that share a screen. Handles on the same edge of a layer hand
 * their position over to each other, so a handle keeps moving smoothly when the page beneath it
 * swaps in a different toolbar.
 */
class DrawerLayer {
    internal var scrimOpen by mutableStateOf(false)
    internal val morphProgression = mutableMapOf<HandleEdge, Animatable<Float, AnimationVector1D>>()
    internal val rectProgression = mutableMapOf<HandleEdge, Animatable<Rect, AnimationVector4D>>()
}

private val ScreenDrawerLayer = DrawerLayer()

internal val LocalDrawerLayer = staticCompositionLocalOf { ScreenDrawerLayer }

/** A screen of its own inside a drawer, whose handles and drawers sit above the drawer's content. */
@Composable
fun DrawerSubscreen(
    modifier: Modifier = Modifier,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    CompositionLocalProvider(LocalDrawerLayer provides remember { DrawerLayer() }) {
        BoxWithConstraints(modifier.fillMaxSize()) {
            content()
            Scrim()
        }
    }
}
