package com.example.microware.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.microware.ui.gestures.DragSource
import com.example.microware.util.Identifiable

/**
 * A trash that deletes whatever is dropped on it, and keeps it in its drawer so it can be dragged
 * back out through [source]. The drawer's grid tells it apart from new garbage by [sourceId].
 */
@Composable
internal fun <T : Identifiable<T>> trashHandle(
    source: DragSource<T>?,
    sourceId: Any,
    onHover: (Boolean) -> Unit = {},
    onDelete: (T) -> Unit,
    garbagePanel: @Composable (DragSource<T>, List<T>) -> Unit,
): Handle<T> {
    var trash by remember { mutableStateOf(Trash<T>()) }
    return Handle(
        onDrop = { offer ->
            if (!offer.originatesFromGrid(sourceId)) trash = trash.discard(offer.item)
            onDelete(offer.item)
        },
        onHover = onHover,
        drawer = source?.takeIf { trash.garbage.isNotEmpty() }?.let { { garbagePanel(it, trash.garbage) } },
    )
}
