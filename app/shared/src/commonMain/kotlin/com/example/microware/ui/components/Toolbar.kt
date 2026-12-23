package com.example.microware.ui.components

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.microware.guide.Landmark
import com.example.microware.guide.LocalGuide
import com.example.microware.guide.landmark
import com.example.microware.platform.SystemBackHandler
import com.example.microware.ui.gestures.DragTarget
import com.example.microware.ui.layout.LocalToolbarSide
import com.example.microware.ui.layout.ToolbarSide
import com.example.microware.ui.gestures.Offer
import com.example.microware.ui.gestures.dropTarget

/**
 * What a toolbar handle does. Tapping it runs [onTap] and then opens its [drawer], if it has one.
 * While something is dragged, it comes all the way out when it [accepts] the item, so the item
 * can be dropped on it, and tells [onHover] whenever the item is held over it. The editor handle
 * shows an eye instead of a pencil when dropping an item only [views] it.
 */
class Handle<T>(
    val onTap: (() -> Unit)? = null,
    val onDrop: ((Offer<T>) -> Unit)? = null,
    val accepts: (T) -> Boolean = { true },
    val onHover: (Boolean) -> Unit = {},
    val views: Boolean = false,
    val fullScreen: Boolean = false,
    val drawerPadding: Dp = 12.dp,
    val drawer: (@Composable () -> Unit)? = null,
)

/** Which of a toolbar's drawers is open. Drawers close as soon as something is dragged. */
@Stable
class ToolbarState<T>(val drag: DragTarget<T>) {
    private var opened by mutableStateOf<HandleSlot?>(null)

    val open: HandleSlot? get() = opened.takeIf { drag.offer == null }

    fun open(slot: HandleSlot) {
        opened = slot
    }

    fun close() {
        opened = null
    }
}

@Composable
fun <T> rememberToolbarState(drag: DragTarget<T>): ToolbarState<T> {
    val state = remember(drag) { ToolbarState(drag) }
    val dragging by remember(drag) { derivedStateOf { drag.offer != null } }
    LaunchedEffect(dragging) { if (dragging) state.close() }
    return state
}

/**
 * The trash, editor and library handles along the toolbar, with their drawers. One drawer opens
 * at a time, and the other handles hide until it closes. Going back closes it. While there is a
 * guide, the trash stays hidden, and so does the library until the guide leads there.
 */
@Composable
fun <T> BoxWithConstraintsScope.Toolbar(
    state: ToolbarState<T>,
    trash: Handle<T>? = null,
    editor: Handle<T>? = null,
    library: Handle<T>? = null,
) {
    SystemBackHandler(enabled = state.open != null, onBack = state::close)
    Scrim(visible = state.open != null)
    val guide = LocalGuide.current
    ToolbarHandle(state, HandleSlot.Start, trash.takeIf { guide == null })
    ToolbarHandle(state, HandleSlot.Middle, editor)
    ToolbarHandle(state, HandleSlot.End, library.takeIf { guide == null || guide.step.leadsTo(Landmark.OpenLibrary) })
}

/** Padding that keeps content clear of the toolbar's handles, on whichever side the toolbar is. */
@Composable
fun toolbarClearance(room: Dp = HandleSize + TrashGap): PaddingValues = when (LocalToolbarSide.current) {
    ToolbarSide.Bottom -> PaddingValues(bottom = room)
    ToolbarSide.Right -> PaddingValues(end = room)
}

/** A toolbar with every handle tucked away, for pages with nothing to drag or open. */
@Composable
fun BoxWithConstraintsScope.HiddenToolbar() {
    ButtonHandle(HandleType.Trash)
    ButtonHandle(HandleType.Create)
    ButtonHandle(HandleType.Library)
}

@Composable
private fun <T> BoxWithConstraintsScope.ToolbarHandle(
    toolbar: ToolbarState<T>,
    slot: HandleSlot,
    handle: Handle<T>?,
) {
    val offer = toolbar.drag.offer
    val drop = handle?.onDrop?.takeIf { offer != null && handle.accepts(offer.item) }
    val tap = when (handle?.drawer) {
        null -> handle?.onTap
        else -> fun() {
            handle.onTap?.invoke()
            toolbar.open(slot)
        }
    }
    val state = when {
        offer != null -> if (drop != null) HandleState.Receiving else HandleState.Gone
        toolbar.open == slot -> HandleState.Open(onClose = toolbar::close, covered = handle?.fullScreen == true)
        toolbar.open == null && tap != null -> HandleState.Resting(tap)
        else -> HandleState.Gone
    }
    var hovered by remember { mutableStateOf(false) }
    fun hover(over: Boolean) {
        hovered = over
        handle?.onHover(over)
    }

    handle?.drawer?.let { drawer ->
        Drawer(slot, toolbar.open == slot, handle.fullScreen, handle.drawerPadding) { drawer() }
    }
    ButtonHandle(
        type = slot.handleType(dragging = offer != null, views = handle?.views == true),
        state = state,
        highlight = hovered,
        floating = slot == HandleSlot.Middle && handle?.drawer == null,
        modifier = Modifier.landmark(state.landmark(slot)).then(drop?.let {
            Modifier.dropTarget(
                dragController = toolbar.drag,
                onEnter = { hover(true) },
                onExit = { hover(false) },
                onEnd = { hover(false) },
                onGiven = drop,
            )
        } ?: Modifier),
    )
}

private fun HandleState.landmark(slot: HandleSlot): Landmark? = when (this) {
    HandleState.Gone -> null
    is HandleState.Resting, HandleState.Receiving -> when (slot) {
        HandleSlot.Start -> null
        HandleSlot.Middle -> Landmark.OpenEditor
        HandleSlot.End -> Landmark.OpenLibrary
    }
    is HandleState.Open -> when (slot) {
        HandleSlot.Start -> null
        HandleSlot.Middle -> Landmark.CloseEditor
        HandleSlot.End -> Landmark.CloseLibrary
    }
}

private fun HandleSlot.handleType(dragging: Boolean, views: Boolean) = when (this) {
    HandleSlot.Start -> HandleType.Trash
    HandleSlot.Middle -> when {
        !dragging -> HandleType.Create
        views -> HandleType.View
        else -> HandleType.Edit
    }
    HandleSlot.End -> HandleType.Library
}
