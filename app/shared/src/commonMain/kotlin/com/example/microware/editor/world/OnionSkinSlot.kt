package com.example.microware.editor.world

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.zIndex
import com.example.microware.Palette
import com.example.microware.game.model.Obj
import com.example.microware.game.model.World
import com.example.microware.game.sprite.drawFitted
import com.example.microware.ui.components.DrawerHandleZIndex
import com.example.microware.ui.components.HandleMorphDurationMillis
import com.example.microware.ui.components.HandleSize
import com.example.microware.ui.components.HandleSlot
import com.example.microware.ui.components.OverlayShadowElevation
import com.example.microware.ui.components.ToolbarState
import com.example.microware.ui.components.toolbarFrame
import com.example.microware.ui.gestures.dropTarget
import com.example.microware.ui.icons.drawOnionIcon
import com.example.microware.ui.layout.LocalToolbarSide
import com.example.microware.ui.layout.ToolbarSide
import com.example.microware.util.latest
import com.example.microware.util.toPx

private val BodySize = 44.dp
private val OutlineWidth = 2.dp
private val WellShade = 3.dp
private val BadgeSize = 18.dp

/** Room around the body for the badge, which is centered on its corner. */
private val BadgeRoom = BadgeSize / 2

/**
 * A slot beside the editor's handle, holding the object that shows as an onion skin while editing.
 * It comes out to be filled while something is dragged, and stays out until it is tapped empty,
 * riding along with the editor's handle when its drawer opens.
 */
@Composable
internal fun BoxWithConstraintsScope.OnionSkinSlot(
    toolbar: ToolbarState<Obj>,
    world: World,
    onionSkin: MutableState<Obj?>,
    available: Boolean,
) {
    val held = onionSkin.value?.let(world.objects::latest)
    val dragging = toolbar.drag.offer != null
    val clearable = held != null && !dragging
    var hovered by remember { mutableStateOf(false) }

    val frame = toolbarFrame()
    val handleSize = HandleSize.toPx()
    val out = frame.afterMiddleHandle(
        handleSize = handleSize,
        size = Size(width = (BodySize + BadgeRoom * 2).toPx(), height = (BodySize + BadgeRoom).toPx()),
        past = OutlineWidth.toPx(),
    )
    val target = when {
        !available -> frame.hiddenAtEdge(HandleSlot.Middle, out)
        toolbar.open == HandleSlot.Middle ->
            if (held != null) frame.onOpenDrawer(out, handleSize) else frame.behindOpenDrawer(out, handleSize)
        toolbar.open == null && (dragging || held != null) -> out
        else -> frame.hiddenAtEdge(HandleSlot.Middle, out)
    }
    val rect by animateRectAsState(
        targetValue = frame.toScreen(target),
        animationSpec = tween(HandleMorphDurationMillis),
    )

    Box(
        modifier = Modifier
            .zIndex(DrawerHandleZIndex)
            .align(AbsoluteAlignment.TopLeft)
            .absoluteOffset { rect.topLeft.round() }
            .requiredSize(with(LocalDensity.current) { rect.size.toDpSize() })
            .dropTarget(
                dragController = toolbar.drag,
                onEnter = { hovered = true },
                onExit = { hovered = false },
                onEnd = { hovered = false },
                onGiven = { onionSkin.value = it.item },
            )
            .then(if (clearable) Modifier.clearsOnTap { onionSkin.value = null } else Modifier),
    ) {
        SlotBody(held, outline = if (hovered) Palette.Cyan else Palette.Navy)
        ClearBadge(visible = clearable)
    }
}

private fun Modifier.clearsOnTap(clear: () -> Unit) =
    semantics { contentDescription = "Remove onion skin" }
        .clickable(interactionSource = null, indication = null, onClick = clear)

/** A square-cornered tray running off the toolbar's edge, with a well sunk into it. */
@Composable
private fun SlotBody(held: Obj?, outline: Palette) {
    val side = LocalToolbarSide.current
    Box(
        Modifier
            .absolutePadding(
                left = BadgeRoom,
                top = BadgeRoom,
                right = if (side == ToolbarSide.Right) 0.dp else BadgeRoom,
                bottom = if (side == ToolbarSide.Bottom) 0.dp else BadgeRoom,
            )
            .fillMaxSize()
            .shadow(OverlayShadowElevation, RectangleShape)
            .background(Palette.OffWhite.color)
            .border(OutlineWidth, outline.color),
    ) {
        Box(
            Modifier
                .align(if (side == ToolbarSide.Bottom) Alignment.TopCenter else AbsoluteAlignment.CenterLeft)
                .size(BodySize)
                .padding(5.dp)
                .drawBehind {
                    val shade = WellShade.toPx()
                    drawRect(Palette.LightGray.color)
                    drawRect(outline.color, size = Size(size.width, shade))
                    drawRect(outline.color, size = Size(shade, size.height))
                }
                .absolutePadding(left = WellShade, top = WellShade),
        ) {
            AnimatedContent(
                targetState = held,
                transitionSpec = { scaleIn() togetherWith scaleOut() },
                contentKey = { it?.id },
            ) { shown ->
                Canvas(Modifier.fillMaxSize().padding(3.dp)) {
                    if (shown == null) drawOnionIcon(outline.color) else drawFitted(shown.sprite)
                }
            }
        }
    }
}

/** Marks the slot as something to tap empty, on its corner farthest from the editor's handle. */
@Composable
private fun BoxScope.ClearBadge(visible: Boolean) {
    val corner = when (LocalToolbarSide.current) {
        ToolbarSide.Bottom -> AbsoluteAlignment.TopRight
        ToolbarSide.Right -> AbsoluteAlignment.BottomLeft
    }
    AnimatedVisibility(visible, Modifier.align(corner), enter = scaleIn(), exit = scaleOut()) {
        Canvas(Modifier.size(BadgeSize).background(Palette.Maroon.color, CircleShape).padding(5.5.dp)) {
            drawCross(Palette.OffWhite.color)
        }
    }
}

private fun DrawScope.drawCross(color: Color) {
    val stroke = 2.dp.toPx()
    drawLine(color, Offset.Zero, Offset(size.width, size.height), stroke, StrokeCap.Round)
    drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), stroke, StrokeCap.Round)
}
