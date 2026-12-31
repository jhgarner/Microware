package com.example.microware.editor.logic

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.example.microware.editor.EditorDrawer
import com.example.microware.editor.logic.circuit.circuitBoard
import com.example.microware.game.events.LogicEvent
import com.example.microware.game.events.LogicsEvent
import com.example.microware.game.model.Logic
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Trigger
import com.example.microware.library.Library
import com.example.microware.library.libraryHandle
import com.example.microware.ui.components.Handle
import com.example.microware.ui.components.HandleSlot
import com.example.microware.ui.components.Toolbar
import com.example.microware.ui.components.rememberToolbarState
import com.example.microware.ui.components.trashHandle
import com.example.microware.ui.gestures.DragController
import com.example.microware.util.latest
import com.example.microware.util.ownOrCopy
import com.example.microware.util.upserting

@Composable
internal fun BoxWithConstraintsScope.LogicEditToolbar(
    dragController: DragController<Logic>,
    logics: List<Logic>,
    usedTags: Set<LogicTag>,
    library: Library<Logic>,
    handler: (LogicsEvent) -> Unit,
    willBeDeleted: MutableState<Boolean>,
    onDebug: ((Logic, from: Offset) -> Unit)? = null,
) {
    val toolbar = rememberToolbarState(dragController)
    var editing by remember { mutableStateOf<Logic?>(null) }
    fun edit(logic: Logic?) {
        editing = logic
        toolbar.open(HandleSlot.Middle)
    }

    fun create(trigger: Trigger) {
        val created = Logic(trigger)
        handler { it.addingAt(0, created) }
        editing = created
    }

    fun update(logic: Logic, event: LogicEvent) = handler { logics ->
        val changed = event.modifyLogic(logics.latest(logic))
        editing = changed
        logics.upserting(changed)
    }

    /** Saves [logic] first, since one that came from the library may not be in the game yet. */
    fun debug(logic: Logic, from: Offset) {
        update(logic) { it }
        toolbar.close()
        onDebug?.invoke(logic, from)
    }

    Toolbar(
        state = toolbar,
        trash = trashHandle(
            source = dragController,
            sourceId = LogicTrashDragSource,
            onHover = { willBeDeleted.value = it },
            onDelete = { logic -> handler { it.removeAll { each -> each.id == logic.id } } },
        ) { _, garbage ->
            BoxWithConstraints {
                LogicTable(
                    items = garbage,
                    dragController = dragController,
                    sourceId = LogicTrashDragSource,
                )
            }
        },
        editor = Handle(
            onTap = { edit(null) },
            onDrop = { edit(logics.ownOrCopy(it.item)) },
            drawerPadding = 0.dp,
        ) {
            Box(Modifier.fillMaxSize().circuitBoard()) {
                EditorDrawer {
                    LogicBuilder(
                        logic = editing,
                        usedTags = usedTags,
                        create = ::create,
                        update = { event -> editing?.let { update(it, event) } },
                        onDebug = onDebug?.let { { from -> editing?.let { debug(it, from) } } },
                    )
                }
            }
        },
        library = libraryHandle(toolbar, library, dragController),
    )
}
