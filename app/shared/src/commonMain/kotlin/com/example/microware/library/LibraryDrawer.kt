package com.example.microware.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.microware.platform.SystemBackHandler
import com.example.microware.ui.components.DrawerSubscreen
import com.example.microware.ui.components.Handle
import com.example.microware.ui.components.HandleSlot
import com.example.microware.ui.components.SlidingIconSwitch
import com.example.microware.ui.components.Toolbar
import com.example.microware.ui.components.ToolbarState
import com.example.microware.ui.components.rememberToolbarState
import com.example.microware.ui.components.toolbarClearance
import com.example.microware.ui.components.trashHandle
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.DragSource
import com.example.microware.ui.gestures.Offer
import com.example.microware.ui.gestures.dragObserver
import com.example.microware.ui.icons.drawCartridge
import com.example.microware.ui.icons.drawGlobe
import com.example.microware.ui.icons.drawPadlock
import com.example.microware.ui.layout.insets
import com.example.microware.util.Identifiable

private object LibraryTrashSource

/**
 * The library, which keeps whatever is dropped on it. Its drawer holds the shelves, whose items
 * are dragged out through [source] into the game. Unlocking the drawer fills the screen so its
 * items can be rearranged between the shelves or thrown away. Without a [source], the library
 * only takes items in.
 */
@Composable
internal fun <T : Identifiable<T>> libraryHandle(
    toolbar: ToolbarState<T>,
    library: Library<T>,
    source: DragSource<T>?,
    keep: (Offer<T>) -> Unit = { library.save(it.item) },
): Handle<T> {
    var locked by remember(toolbar.open == HandleSlot.End) { mutableStateOf(true) }
    SystemBackHandler(enabled = !locked) { locked = true }

    return Handle(
        onDrop = keep,
        fullScreen = !locked,
        drawerPadding = 0.dp,
        drawer = source?.let {
            {
                if (locked) {
                    ShelvesPanel(library.available, locked = true, onLockedChange = { locked = it }) { shelf ->
                        library.look.Grid(
                            items = library.shelves[shelf],
                            dragSource = source,
                            dragTarget = toolbar.drag,
                            sourceId = shelf,
                        )
                    }
                } else {
                    UnlockedLibrary(library, onLock = { locked = true })
                }
            }
        },
    )
}

@Composable
private fun <T : Identifiable<T>> UnlockedLibrary(library: Library<T>, onLock: () -> Unit) {
    val controller = remember { DragController<T>() }

    DrawerSubscreen(Modifier.dragObserver(controller)) {
        ShelvesPanel(
            shelves = library.available,
            locked = false,
            onLockedChange = { if (it) onLock() },
            modifier = Modifier.padding(toolbarClearance()),
        ) { shelf ->
            library.look.Grid(
                items = library.shelves[shelf],
                dragSource = controller,
                dragTarget = controller,
                sourceId = shelf,
                onMove = { id, index -> library.update { moving(id, shelf, index) } },
                onDrop = { dropped, index -> library.update { placing(dropped.item, shelf, index) } },
            )
        }
        controller.offer?.let { library.look.Ghost(it, maxWidth) }
        Toolbar(
            state = rememberToolbarState(controller),
            trash = trashHandle(
                source = controller,
                sourceId = LibraryTrashSource,
                onDelete = { item -> library.update { removing(item.id) } },
            ) { source, garbage ->
                library.look.Grid(
                    items = garbage,
                    dragSource = source,
                    dragTarget = controller,
                    sourceId = LibraryTrashSource,
                )
            },
        )
    }
}

@Composable
private fun ShelvesPanel(
    shelves: List<Shelf>,
    locked: Boolean,
    onLockedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    shelf: @Composable (Shelf) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(
                start = insets.leftDp(),
                top = insets.topDp(),
                end = insets.rightDp(),
                bottom = insets.bottomDp(),
            )
            .then(modifier)
            .padding(12.dp),
    ) {
        LockSwitch(locked, onLockedChange)
        shelves.forEach { each ->
            ShelfIcon(each)
            Box(Modifier.weight(1f).fillMaxWidth()) { shelf(each) }
        }
    }
}

@Composable
private fun LockSwitch(locked: Boolean, onLockedChange: (Boolean) -> Unit) = SlidingIconSwitch(
    checked = locked,
    onCheckedChange = onLockedChange,
    description = "Library lock",
    stateDescription = if (locked) "Locked" else "Unlocked",
    firstIcon = { drawPadlock(open = true) },
    secondIcon = { drawPadlock(open = false) },
)

@Composable
private fun ShelfIcon(shelf: Shelf) = Canvas(Modifier.padding(4.dp).size(32.dp)) {
    when (shelf) {
        Shelf.Local -> drawCartridge()
        Shelf.Global -> drawGlobe()
    }
}

