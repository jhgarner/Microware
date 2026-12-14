package com.example.microware.editor.world

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.example.microware.editor.ExpandedSide
import com.example.microware.editor.Toolbar
import com.example.microware.editor.logic.LogicTagPicker
import com.example.microware.editor.sprite.EditableCanvas
import com.example.microware.game.events.WorldEvent
import com.example.microware.game.model.Obj
import com.example.microware.game.model.World
import com.example.microware.library.Library
import com.example.microware.ui.components.HandleEdge
import com.example.microware.ui.gestures.DragSource
import com.example.microware.ui.gestures.DragTarget

private object ObjectTrashGridSource

private sealed interface Expanded {
    fun edge(): ExpandedSide<ObjUpdater>

    data object Trash : Expanded {
        override fun edge() = ExpandedSide.Trash<ObjUpdater>()
    }

    data class Editor(val obj: Obj, val setExpanded: (Expanded) -> Unit) : Expanded {
        override fun edge() = ExpandedSide.Editor(ObjUpdater(obj, setExpanded))
    }

    data object Library : Expanded {
        override fun edge() = ExpandedSide.Library<ObjUpdater>()
    }

    companion object {
        fun fromEdge(edge: HandleEdge?, setExpanded: (Expanded) -> Unit): Expanded? = when (edge) {
            null -> null
            HandleEdge.Left -> Trash
            HandleEdge.Bottom -> Editor(Obj(20, 20), setExpanded)
            HandleEdge.Right -> Library
        }
    }
}

private data class ObjUpdater(val obj: Obj, val setExpanded: (Expanded) -> Unit)

@Composable
fun BoxWithConstraintsScope.WorldEditToolbar(
    dragTarget: DragTarget<Obj>,
    dragSource: DragSource<Obj>?,
    world: World,
    library: Library<Obj>,
    handler: (WorldEvent) -> Unit,
    willBeDeleted: MutableState<Boolean>,
) {
    Toolbar(
        dragTarget = dragTarget,
        dragSource = dragSource,
        willBeDeleted = { willBeDeleted.value = it },
        library = library,
        fromEdge = Expanded::fromEdge,
        dropOnEditor = Expanded::Editor,
        expandToEdge = { it.edge() },
        handler = { action -> handler { world -> world.copy(objects = action(world.objects)) } },
        garbagePanel = { source, garbage ->
            ObjectTable(
                items = garbage,
                dragSource = source,
                dragTarget = dragTarget,
                sourceId = ObjectTrashGridSource,
            )
        },
        editorPanel = { objUpdater ->
            val obj = objUpdater.obj
            val setExpanded = objUpdater.setExpanded
            EditableCanvas(
                sprite = obj.sprite,
                commit = { committedSprite ->
                    val newObj = obj.copy(sprite = committedSprite)
                    setExpanded(Expanded.Editor(newObj, setExpanded))
                    handler { world -> world.upsertObject(newObj) }
                },
                resize = { resizedSprite, offset ->
                    val newObj = obj.copy(
                        offset = offset,
                        sprite = resizedSprite,
                    )
                    setExpanded(Expanded.Editor(world.clamped(newObj), setExpanded))
                    handler { world -> world.upsertObject(newObj) }
                },
                positionEditor = {
                    ObjectPositionEditor(world, obj) { position ->
                        val newObj = world.clamped(
                            obj.copy(
                                offset = Offset(position.x.toFloat(), position.y.toFloat()),
                            ),
                        )
                        setExpanded(Expanded.Editor(newObj, setExpanded))
                        handler { world -> world.upsertObject(newObj) }
                    }
                },
                trailingControls = {
                    LogicTagPicker(
                        selectedTags = obj.tags,
                        onToggleTag = { tag ->
                            val newObj = obj.toggleTag(tag)
                            setExpanded(Expanded.Editor(newObj, setExpanded))
                            handler { world -> world.upsertObject(newObj) }
                        },
                        modifier = Modifier.padding(8.dp),
                    )
                },
                editorKey = obj.id,
                spriteOffset = obj.offset,
            )
        },
    )
}
