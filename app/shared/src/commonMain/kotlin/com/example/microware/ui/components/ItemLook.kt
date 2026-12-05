package com.example.microware.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.zIndex
import com.example.microware.ui.gestures.DragSource
import com.example.microware.ui.gestures.DragTarget
import com.example.microware.ui.gestures.Offer
import com.example.microware.ui.gestures.followPointer
import com.example.microware.util.Id
import com.example.microware.util.Identifiable

/** How one kind of item is drawn in a [Grid] and while it is dragged. */
class ItemLook<T : Identifiable<T>>(
    val size: (maxWidth: Dp) -> DpSize,
    val preview: @Composable (T) -> Unit,
) {
    @Composable
    fun Grid(
        items: List<T>,
        dragSource: DragSource<T>,
        dragTarget: DragTarget<T>,
        sourceId: Any,
        onMove: (Id, Int) -> Unit = { _, _ -> },
        onDrop: (Offer<T>, Int) -> Unit = { _, _ -> },
    ) = BoxWithConstraints {
        Grid(
            items = items,
            itemSize = size(maxWidth),
            dragSource = dragSource,
            dragTarget = dragTarget,
            onMove = onMove,
            sourceId = sourceId,
            onDrop = onDrop,
            preview = preview,
        )
    }

    @Composable
    fun Ghost(offer: Offer<T>, maxWidth: Dp) =
        GridCell(Modifier.zIndex(DragGhostZIndex).followPointer(offer).size(size(maxWidth))) {
            preview(offer.item)
        }
}
