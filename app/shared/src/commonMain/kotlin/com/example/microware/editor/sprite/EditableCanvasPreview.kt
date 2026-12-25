package com.example.microware.editor.sprite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.game.sprite.Sprite
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import com.example.microware.ui.layout.LocalToolbarSide
import com.example.microware.ui.layout.ToolbarSide

@Preview(widthDp = 360, heightDp = 640)
@Composable
fun EditableCanvasPreview() = EditableCanvasExample()

@Preview(widthDp = 360, heightDp = 640)
@Composable
fun EditableCanvasWithInsetsPreview() = EditableCanvasExample(gestureInsets)

@Preview(widthDp = 360, heightDp = 640)
@Composable
fun EditableCanvasBucketPreview() =
    EditableCanvasExample(gestureInsets, tools = listOf(SpriteEditorTool.Bucket, SpriteEditorTool.Pen))

@Preview(widthDp = 640, heightDp = 360)
@Composable
fun EditableCanvasLandscapePreview() = CompositionLocalProvider(LocalToolbarSide provides ToolbarSide.Right) {
    EditableCanvasExample(gestureInsets)
}

private val gestureInsets = WindowInsets(left = 30.dp, top = 24.dp, right = 30.dp, bottom = 32.dp)

@Composable
private fun EditableCanvasExample(
    window: WindowInsets = WindowInsets(),
    tools: List<SpriteEditorTool> = SpriteEditorTool.entries,
) {
    var sprite by remember {
        mutableStateOf(
            Sprite.pattern(24, 24) { index ->
                val row = index / 24
                val col = index % 24
                when {
                    row in 7..9 && (col in 6..8 || col in 15..17) -> Palette.Navy
                    row in 16..17 && col in 8..15 -> Palette.Navy
                    row in 3..20 && col in 3..20 -> Palette.Yellow
                    else -> Palette.Clear
                }
            },
        )
    }
    CompositionLocalProvider(LocalInsets provides Insets(window, LocalDensity.current)) {
        EditableCanvas(
            sprite = sprite,
            commit = { sprite = it },
            resize = { resized, offset ->
                sprite = resized
                offset
            },
            modifier = Modifier.background(Palette.OffWhite.color),
            tools = tools,
            positionEditor = {},
        )
    }
}
