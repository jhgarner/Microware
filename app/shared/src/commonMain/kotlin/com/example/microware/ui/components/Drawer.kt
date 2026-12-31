package com.example.microware.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.example.microware.Palette
import com.example.microware.util.toPx

val HandleSize = 56.dp
val OverlayShadowElevation = 8.dp

internal const val DrawerSlideMillis = 180

internal const val DrawerHandleZIndex = 0.99f
internal const val DrawerScrimZIndex = 0.98f
internal const val DragGhostZIndex = 0.985f
internal const val DrawerPanelZIndex = 1f

/**
 * A panel that slides in from the edge of the handle in [slot], leaving room for that handle on
 * the far side of the screen unless it is [fullScreen].
 */
@Composable
internal fun BoxWithConstraintsScope.Drawer(
    slot: HandleSlot,
    open: Boolean,
    fullScreen: Boolean,
    contentPadding: Dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val openness by animateFloatAsState(if (open) 1f else 0f, tween(DrawerSlideMillis))
    val fill by animateFloatAsState(if (fullScreen) 1f else 0f, tween(DrawerSlideMillis))
    val frame = toolbarFrame()
    val handleRoom = lerp(HandleSize.toPx() + frame.farInset(slot), 0f, fill)
    val opened = when (slot) {
        HandleSlot.Start -> Rect(0f, 0f, frame.width - handleRoom, frame.height)
        HandleSlot.Middle -> Rect(0f, handleRoom, frame.width, frame.height)
        HandleSlot.End -> Rect(handleRoom, 0f, frame.width, frame.height)
    }
    val rect = frame.toScreen(lerp(frame.hiddenAtEdge(slot, opened), opened, openness))
    val size = with(LocalDensity.current) { rect.size.toDpSize() }

    Box(
        modifier = Modifier
            .zIndex(DrawerPanelZIndex)
            .align(AbsoluteAlignment.TopLeft)
            .absoluteOffset { rect.topLeft.round() }
            .requiredSize(size)
            .shadow(OverlayShadowElevation, RectangleShape)
            .background(Palette.OffWhite.color, RectangleShape)
            .padding(contentPadding),
    ) {
        if (open) content()
    }
}
