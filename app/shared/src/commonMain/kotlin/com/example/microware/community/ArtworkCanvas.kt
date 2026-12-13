package com.example.microware.community

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.microware.editor.sprite.EditableCanvas
import com.example.microware.editor.sprite.SpriteEditorTool
import com.example.microware.game.sprite.Sprite
import com.example.microware.util.Id
import kotlin.math.min
import kotlin.math.roundToInt

/** Community artwork that only its owner can draw on. Everyone else sees it as it is. */
@Composable
internal fun ArtworkCanvas(
    sprite: Sprite,
    editorKey: Id,
    onEdit: ((Sprite) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (onEdit == null) {
        Canvas(modifier.fillMaxSize().padding(12.dp)) { drawFitted(sprite) }
    } else {
        EditableCanvas(
            sprite = sprite,
            commit = onEdit,
            resize = { _, _ -> },
            modifier = modifier,
            editorKey = editorKey,
            tools = listOf(SpriteEditorTool.Pen, SpriteEditorTool.Bucket, SpriteEditorTool.Select),
            showLogicTagPicker = false,
            positionEditor = {},
        )
    }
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
