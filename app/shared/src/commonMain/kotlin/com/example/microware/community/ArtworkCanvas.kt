package com.example.microware.community

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.microware.editor.sprite.EditableCanvas
import com.example.microware.editor.sprite.SpriteEditorTool
import com.example.microware.game.sprite.Sprite
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.icons.drawSaveIcon
import com.example.microware.util.Id
import com.example.microware.util.attempt
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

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
        EditableCanvas(
            sprite = sprite,
            commit = editing.edit,
            resize = { _, offset -> offset },
            modifier = modifier,
            editorKey = editorKey,
            tools = listOf(SpriteEditorTool.Pen, SpriteEditorTool.Bucket, SpriteEditorTool.Select),
            positionEditor = {},
            trailingControls = { SaveButton(editing.save) },
        )
    }
}

@Composable
private fun SaveButton(save: suspend () -> Unit) {
    val scope = rememberCoroutineScope()
    IconButton(
        description = "Save",
        modifier = Modifier.size(64.dp),
        onClick = { scope.launch { attempt(save) } },
    ) { drawSaveIcon(it) }
}

internal fun DrawScope.drawFitted(sprite: Sprite) {
    val scale = min(size.width / sprite.width, size.height / sprite.height)
    val width = (sprite.width * scale).roundToInt()
    val height = (sprite.height * scale).roundToInt()
    drawImage(
        image = sprite.bitmap,
        dstOffset = IntOffset(
            ((size.width - width) / 2f).roundToInt(),
            ((size.height - height) / 2f).roundToInt(),
        ),
        dstSize = IntSize(width, height),
        filterQuality = FilterQuality.None,
    )
}
