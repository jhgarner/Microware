package com.example.microware.editor.logic

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.microware.game.events.LogicsEvent
import com.example.microware.game.model.Logic
import com.example.microware.ui.components.toolbarClearance
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.layout.insets
import com.example.microware.util.Id
import kotlinx.collections.immutable.toPersistentList

internal class LogicEditorState {
    val dragController = DragController<Logic>()
    val willBeDeleted = mutableStateOf(false)
}

@Composable
internal fun rememberLogicEditorState(): LogicEditorState = remember { LogicEditorState() }

@Composable
internal fun LogicEditorContent(
    logics: List<Logic>,
    handler: (LogicsEvent) -> Unit,
    state: LogicEditorState,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    val dragController = state.dragController

    fun applyLogicsChange(updatedLogics: List<Logic>) {
        handler { updatedLogics.toPersistentList() }
    }

    fun handleLogicDrop(logic: Logic, targetIndex: Int) {
        val updatedLogics = logics.toMutableList().apply {
            add(targetIndex, logic.newId())
        }
        applyLogicsChange(updatedLogics)
    }

    fun handleLogicMove(id: Id, targetIndex: Int) {
        val sourceIndex = logics.indexOfFirst { it.id == id }
        if (sourceIndex == targetIndex) return

        val updatedLogics = logics.toMutableList().apply {
            val logic = removeAt(sourceIndex)
            add(targetIndex, logic)
        }
        applyLogicsChange(updatedLogics)
    }

    Column(
        modifier
            .padding(insets.asPadding())
            .padding(toolbarClearance()),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(
                    start = 8.dp,
                    end = 8.dp,
                ),
        ) {
            LogicTable(
                items = logics,
                dragController = dragController,
                sourceId = LogicListDragSource,
                onMove = ::handleLogicMove,
                onDrop = { offer, targetIndex -> handleLogicDrop(offer.item, targetIndex) },
                showsGhost = true,
            )
        }
    }
}
