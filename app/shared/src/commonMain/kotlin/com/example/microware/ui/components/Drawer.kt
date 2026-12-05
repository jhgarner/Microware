package com.example.microware.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.round
import androidx.compose.ui.zIndex
import com.example.microware.Palette
import com.example.microware.ui.layout.insets
import com.example.microware.util.toPx

val HandleSize = 56.dp
val OverlayShadowElevation = 8.dp

internal const val DrawerHandleZIndex = 0.99f
internal const val DrawerScrimZIndex = 0.98f
internal const val DragGhostZIndex = 0.985f
internal const val DrawerPanelZIndex = 1f

data class DrawerState<Data>(val data: Data)

/** The room an open drawer leaves for its handle on the far side of the screen. */
@Composable
internal fun HandleEdge.openHandleSize(): Dp = HandleSize + when (this) {
    HandleEdge.Left -> insets.rightDp()
    HandleEdge.Right -> insets.leftDp()
    HandleEdge.Bottom -> insets.topDp()
}

/**
 * A panel that slides in from [placement], leaving room for its handle unless it is [fullScreen].
 */
@Composable
fun <Data> Drawer(
    placement: HandleEdge,
    state: DrawerState<Data>?,
    modifier: Modifier = Modifier,
    fullScreen: Boolean = false,
    contentPadding: Dp = 12.dp,
    content: @Composable BoxScope.(Data) -> Unit,
) {
    LocalDrawerLayer.current.scrimOpen = state != null
    val openness = remember { Animatable(0f) }
    LaunchedEffect(state == null) {
        openness.animateTo(if (state != null) 1f else 0f, tween(durationMillis = 180))
    }
    val fill by animateFloatAsState(if (fullScreen) 1f else 0f, tween(durationMillis = 180))

    BoxWithConstraints(modifier = modifier.fillMaxSize().zIndex(DrawerPanelZIndex)) {
        val handleSize = placement.openHandleSize()
        val handleGap = lerp(handleSize, 0.dp, fill)
        val handleGapPx = handleGap.toPx()
        val drawerSize = when (placement) {
            HandleEdge.Left, HandleEdge.Right -> DpSize(maxWidth - handleGap, maxHeight)
            HandleEdge.Bottom -> DpSize(maxWidth, maxHeight - handleGap)
        }
        val closedOffset = when (placement) {
            HandleEdge.Left -> Offset(-maxWidth.toPx() - handleSize.toPx(), 0f)
            HandleEdge.Right -> Offset(maxWidth.toPx(), 0f)
            HandleEdge.Bottom -> Offset(0f, maxHeight.toPx())
        }
        val expandedOffset = when (placement) {
            HandleEdge.Left -> Offset.Zero
            HandleEdge.Right -> Offset(handleGapPx, 0f)
            HandleEdge.Bottom -> Offset(0f, handleGapPx)
        }
        val panelShape = RoundedCornerShape(0.dp)

        Box(
            modifier = Modifier
                .offset { lerp(closedOffset, expandedOffset, openness.value).round() }
                .requiredSize(drawerSize)
                .shadow(OverlayShadowElevation, panelShape)
                .background(Palette.OffWhite.color, panelShape)
                .padding(contentPadding),
        ) {
            state?.let { content(it.data) }
        }
    }
}
