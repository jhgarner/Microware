package com.example.microware.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.microware.platform.SystemBackHandler
import com.example.microware.ui.components.DrawerHandleState
import com.example.microware.ui.components.DrawerSubscreen
import com.example.microware.ui.components.DrawerWithHandle
import com.example.microware.ui.components.HandleEdge
import com.example.microware.ui.components.HandleSize
import com.example.microware.ui.components.HandleType
import com.example.microware.ui.components.SlidingIconSwitch
import com.example.microware.ui.components.TrashGap
import com.example.microware.ui.components.TrashHandle
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.DragSource
import com.example.microware.ui.gestures.DragTarget
import com.example.microware.ui.gestures.dragObserver
import com.example.microware.ui.icons.drawCartridge
import com.example.microware.ui.icons.drawGlobe
import com.example.microware.ui.icons.drawPadlock
import com.example.microware.ui.layout.insets
import com.example.microware.util.Identifiable

private object LibraryTrashSource

/**
 * The library drawer. While locked, its items are dragged out into the game. Unlocking it fills
 * the screen so its items can be rearranged between the shelves or thrown away.
 */
@Composable
internal fun <T : Identifiable<T>> BoxWithConstraintsScope.LibraryDrawer(
    state: DrawerHandleState<T, DragSource<T>>?,
    gameDragTarget: DragTarget<T>,
    setExpanded: (HandleEdge?) -> Unit,
    library: Library<T>,
) {
    var locked by remember(state?.data != null) { mutableStateOf(true) }
    SystemBackHandler(enabled = !locked) { locked = true }

    DrawerWithHandle(
        handleType = HandleType.Library,
        state = state,
        setExpanded = setExpanded,
        fullScreen = !locked,
        contentPadding = 0.dp,
    ) { gameDragSource ->
        if (locked) {
            ShelvesPanel(library.available, locked = true, onLockedChange = { locked = it }) { shelf ->
                library.look.Grid(
                    items = library.shelves[shelf],
                    dragSource = gameDragSource,
                    dragTarget = gameDragTarget,
                    sourceId = shelf,
                )
            }
        } else {
            UnlockedLibrary(library, onLock = { locked = true })
        }
    }
}

@Composable
private fun <T : Identifiable<T>> UnlockedLibrary(library: Library<T>, onLock: () -> Unit) {
    val controller = remember { DragController<T>() }
    val offer = controller.offer
    var trashOpen by remember { mutableStateOf(false) }.apply { if (offer != null) value = false }

    DrawerSubscreen(Modifier.dragObserver(controller)) {
        ShelvesPanel(
            shelves = library.available,
            locked = false,
            onLockedChange = { if (it) onLock() },
            bottomGap = HandleSize + TrashGap,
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
        offer?.let { library.look.Ghost(it, maxWidth) }
        TrashHandle(
            dragTarget = controller,
            dragSource = controller,
            trashSourceId = LibraryTrashSource,
            activeEdge = HandleEdge.Left.takeIf { trashOpen },
            setExpanded = { trashOpen = it == HandleEdge.Left },
            willBeDeleted = {},
            onDelete = { item -> library.update { removing(item.id) } },
        ) { source, garbage ->
            library.look.Grid(
                items = garbage,
                dragSource = source,
                dragTarget = controller,
                sourceId = LibraryTrashSource,
            )
        }
    }
}

@Composable
private fun ShelvesPanel(
    shelves: List<Shelf>,
    locked: Boolean,
    onLockedChange: (Boolean) -> Unit,
    bottomGap: Dp = 0.dp,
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
            .padding(12.dp),
    ) {
        LockSwitch(locked, onLockedChange)
        shelves.forEach { each ->
            ShelfIcon(each)
            Box(Modifier.weight(1f).fillMaxWidth()) { shelf(each) }
        }
        Spacer(Modifier.height(bottomGap))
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

