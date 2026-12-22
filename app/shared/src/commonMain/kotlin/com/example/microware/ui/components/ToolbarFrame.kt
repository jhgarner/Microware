package com.example.microware.ui.components

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalToolbarSide
import com.example.microware.ui.layout.ToolbarSide
import com.example.microware.ui.layout.insets
import com.example.microware.util.toPx

/** A handle's place along the toolbar. */
enum class HandleSlot { Start, Middle, End }

enum class ScreenEdge {
    Left, Top, Right, Bottom;

    fun reflected() = when (this) {
        Left -> Top
        Top -> Left
        Right -> Bottom
        Bottom -> Right
    }
}

/**
 * The screen as seen with the toolbar along its bottom, which is how handles and drawers are laid
 * out. With the toolbar on the right, that layout is reflected across the screen's diagonal, so
 * the trash moves to the top, the editor to the right and the library to the bottom.
 *
 * [left], [top], [right] and [bottom] are the screen's insets as seen in this frame. Whatever
 * slides out of sight goes [shadowRoom] further, so its shadow doesn't show either.
 */
internal class ToolbarFrame(
    side: ToolbarSide,
    screenWidth: Float,
    screenHeight: Float,
    insets: Insets,
    private val shadowRoom: Float,
) {
    private val reflected = side == ToolbarSide.Right

    val width = if (reflected) screenHeight else screenWidth
    val height = if (reflected) screenWidth else screenHeight
    val left = (if (reflected) insets.top() else insets.left()).toFloat()
    val top = (if (reflected) insets.left() else insets.top()).toFloat()
    val right = (if (reflected) insets.bottom() else insets.right()).toFloat()
    val bottom = (if (reflected) insets.right() else insets.bottom()).toFloat()

    fun toScreen(rect: Rect) = if (reflected) Rect(rect.top, rect.left, rect.bottom, rect.right) else rect

    fun edgeOf(slot: HandleSlot): ScreenEdge {
        val edge = when (slot) {
            HandleSlot.Start -> ScreenEdge.Left
            HandleSlot.Middle -> ScreenEdge.Bottom
            HandleSlot.End -> ScreenEdge.Right
        }
        return if (reflected) edge.reflected() else edge
    }

    /** A box right after the middle handle, showing [size] clear of the insets and running [past] the edge. */
    fun afterMiddleHandle(handleSize: Float, size: Size, past: Float): Rect {
        val start = (width + handleSize) / 2
        return Rect(start, height - bottom - size.height, start + size.width, height + past)
    }

    /** [rect] slid from the toolbar's edge along with the middle handle, to stand on its open drawer. */
    fun onOpenDrawer(rect: Rect, handleSize: Float) =
        rect.translate(0f, top + handleSize - (height - bottom))

    /** [rect] slid out of sight just behind the middle handle's open drawer. */
    fun behindOpenDrawer(rect: Rect, handleSize: Float) =
        rect.translate(0f, top + handleSize + shadowRoom - rect.top)

    /** The inset on the far side of the screen from [slot]'s edge. */
    fun farInset(slot: HandleSlot) = when (slot) {
        HandleSlot.Start -> right
        HandleSlot.Middle -> top
        HandleSlot.End -> left
    }

    /** [rect] slid out of sight past the edge [slot] is attached to. */
    fun hiddenAtEdge(slot: HandleSlot, rect: Rect) = when (slot) {
        HandleSlot.Start -> rect.translate(-rect.right - shadowRoom, 0f)
        HandleSlot.Middle -> rect.translate(0f, height - rect.top + shadowRoom)
        HandleSlot.End -> rect.translate(width - rect.left + shadowRoom, 0f)
    }

    /** [rect] slid [distance] into the edge [slot] is attached to. */
    fun tuckedIntoEdge(slot: HandleSlot, rect: Rect, distance: Float) = when (slot) {
        HandleSlot.Start -> rect.translate(-distance, 0f)
        HandleSlot.Middle -> rect.translate(0f, distance)
        HandleSlot.End -> rect.translate(distance, 0f)
    }

    /** [rect] slid across the screen from [slot]'s edge until it meets the far side's inset. */
    fun acrossScreen(slot: HandleSlot, rect: Rect) = when (slot) {
        HandleSlot.Start -> rect.translate(width - right - rect.right, 0f)
        HandleSlot.Middle -> rect.translate(0f, top - rect.top)
        HandleSlot.End -> rect.translate(left - rect.left, 0f)
    }

    /** [rect] slid across the screen from [slot]'s edge and out of sight past the far side. */
    fun pastFarSide(slot: HandleSlot, rect: Rect) = when (slot) {
        HandleSlot.Start -> rect.translate(width - rect.left + shadowRoom, 0f)
        HandleSlot.Middle -> rect.translate(0f, -rect.bottom - shadowRoom)
        HandleSlot.End -> rect.translate(-rect.right - shadowRoom, 0f)
    }
}

@Composable
internal fun BoxWithConstraintsScope.toolbarFrame() =
    ToolbarFrame(
        side = LocalToolbarSide.current,
        screenWidth = maxWidth.toPx(),
        screenHeight = maxHeight.toPx(),
        insets = insets,
        shadowRoom = OverlayShadowElevation.toPx() * 2,
    )
