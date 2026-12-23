package com.example.microware.editor.world

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.padding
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
import com.example.microware.editor.logic.LogicTagPicker
import com.example.microware.editor.sprite.EditableCanvas
import com.example.microware.game.events.WorldEvent
import com.example.microware.game.model.Obj
import com.example.microware.game.model.World
import com.example.microware.game.sprite.Sprite
import com.example.microware.guide.Landmark
import com.example.microware.guide.LocalGuide
import com.example.microware.guide.landmark
import com.example.microware.library.Library
import com.example.microware.library.libraryHandle
import com.example.microware.ui.components.Handle
import com.example.microware.ui.components.HandleSlot
import com.example.microware.ui.components.Toolbar
import com.example.microware.ui.components.ToolbarState
import com.example.microware.ui.components.trashHandle
import com.example.microware.ui.gestures.DragSource
import com.example.microware.util.latest
import com.example.microware.util.modify
import com.example.microware.util.ownOrCopy

private object ObjectTrashGridSource

@Composable
fun BoxWithConstraintsScope.WorldEditToolbar(
    toolbar: ToolbarState<Obj>,
    dragSource: DragSource<Obj>?,
    world: World,
    library: Library<Obj>,
    handler: (WorldEvent) -> Unit,
    willBeDeleted: MutableState<Boolean>,
    onionSkin: MutableState<Obj?>,
) {
    val sketch = LocalGuide.current?.sketch
    var editing by remember { mutableStateOf(Obj(20, 20)) }
    fun edit(obj: Obj) {
        editing = obj
        onionSkin.modify { it?.let(world.objects::latest) }
        toolbar.open(HandleSlot.Middle)
    }

    Toolbar(
        state = toolbar,
        trash = trashHandle(
            source = dragSource,
            sourceId = ObjectTrashGridSource,
            onHover = { willBeDeleted.value = it },
            onDelete = { obj -> handler { it.copy(objects = it.objects.removeAll { each -> each.id == obj.id }) } },
        ) { source, garbage ->
            ObjectTable(
                items = garbage,
                dragSource = source,
                dragTarget = toolbar.drag,
                sourceId = ObjectTrashGridSource,
            )
        },
        editor = Handle(
            onTap = { edit(Obj(20, 20)) },
            onDrop = { edit(world.objects.ownOrCopy(it.item)) },
        ) {
            EditorDrawer {
                ObjectEditor(world, editing, onionSkin = sketch ?: onionSkin.value?.sprite) { changed ->
                    editing = changed
                    handler { it.upsertObject(changed) }
                }
            }
        },
        library = libraryHandle(toolbar, library, dragSource),
    )
}

/** Paints, places and tags [obj] over an [onionSkin], handing every change to [save]. */
@Composable
private fun ObjectEditor(world: World, obj: Obj, onionSkin: Sprite?, save: (Obj) -> Unit) = EditableCanvas(
    sprite = obj.sprite,
    commit = { save(obj.copy(sprite = it)) },
    resize = { resizedSprite, offset ->
        world.clamped(obj.copy(offset = offset, sprite = resizedSprite))
            .also(save)
            .offset
    },
    positionEditor = {
        ObjectPositionEditor(world, obj) { position ->
            save(world.clamped(obj.copy(offset = Offset(position.x.toFloat(), position.y.toFloat()))))
        }
    },
    trailingControls = {
        LogicTagPicker(
            selectedTags = obj.tags,
            onToggleTag = { save(obj.toggleTag(it)) },
            modifier = Modifier.padding(8.dp).landmark(Landmark.ObjectTags),
        )
    },
    editorKey = obj.id,
    spriteOffset = obj.offset,
    onionSkin = onionSkin,
)
