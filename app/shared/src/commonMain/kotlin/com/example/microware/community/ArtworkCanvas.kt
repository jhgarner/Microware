package com.example.microware.community

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.microware.editor.sprite.EditableCanvas
import com.example.microware.editor.sprite.SpriteEditorTool
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.drawFitted
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.icons.drawSaveIcon
import com.example.microware.util.Id
import com.example.microware.util.attempt
import kotlinx.coroutines.launch

/** How the owner of some community artwork draws on it and saves what they drew. */
internal class ArtworkEditing(val edit: (Sprite) -> Unit, val save: suspend () -> Unit)

/** Community artwork that only its owner can draw on. Everyone else sees it as it is. */
@Composable
internal fun ArtworkCanvas(
    sprite: Sprite,
    editorKey: Id,
    editing: ArtworkEditing?,
    modifier: Modifier = Modifier,
) {
    if (editing == null) {
        Canvas(modifier.fillMaxSize().padding(12.dp)) { drawFitted(sprite) }
    } else {
        ArtworkEditor(sprite, editorKey, editing.edit, modifier) { SaveButton(editing.save) }
    }
}

/** Draws on artwork that always keeps its size. */
@Composable
internal fun ArtworkEditor(
    sprite: Sprite,
    editorKey: Id,
    onEdit: (Sprite) -> Unit,
    modifier: Modifier = Modifier,
    trailingControls: @Composable () -> Unit = {},
) = EditableCanvas(
    sprite = sprite,
    commit = onEdit,
    resize = { _, offset -> offset },
    modifier = modifier,
    editorKey = editorKey,
    tools = listOf(SpriteEditorTool.Pen, SpriteEditorTool.Bucket, SpriteEditorTool.Select),
    positionEditor = {},
    trailingControls = trailingControls,
)

@Composable
internal fun SaveButton(save: suspend () -> Unit) {
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    IconButton(
        description = "Save",
        modifier = Modifier.size(64.dp),
        onClick = {
            if (!saving) {
                saving = true
                scope.launch {
                    attempt(save)
                    saving = false
                }
            }
        },
    ) { drawSaveIcon(it) }
}
