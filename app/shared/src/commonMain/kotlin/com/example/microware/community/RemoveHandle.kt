package com.example.microware.community

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.microware.ui.components.ButtonHandle
import com.example.microware.ui.components.DrawerButtonState
import com.example.microware.ui.components.HandleType
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.dropTarget

/** A trash handle that appears while something [removable] is dragged and removes what it's given. */
@Composable
internal fun <T> BoxWithConstraintsScope.RemoveHandle(
    dragController: DragController<T>,
    wouldRemove: (Boolean) -> Unit,
    onRemove: (T) -> Unit,
    removable: (T) -> Boolean = { true },
) {
    var isHovered by remember { mutableStateOf(false) }
    fun hover(hovered: Boolean) {
        isHovered = hovered
        wouldRemove(hovered)
    }
    ButtonHandle(
        type = HandleType.Trash,
        highlight = isHovered,
        state = DrawerButtonState.Dragging.takeIf { dragController.offer?.item?.let(removable) == true },
        modifier = Modifier.dropTarget(
            dragController = dragController,
            onGiven = { onRemove(it.item) },
            onEnter = { hover(true) },
            onExit = { hover(false) },
            onEnd = { hover(false) },
        ),
    )
}
