package com.example.microware.editor.sprite

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.editor.sprite.selection.drawSelectToolIcon
import com.example.microware.game.sprite.scaled
import com.example.microware.game.sprite.tiled
import com.example.microware.game.sprite.transparent
import com.example.microware.guide.Landmark
import com.example.microware.guide.landmark
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.icons.drawBucketIcon
import com.example.microware.ui.icons.drawCheckIcon
import com.example.microware.ui.icons.drawPencilIcon
import com.example.microware.ui.icons.drawResetSizeIcon
import com.example.microware.ui.icons.drawResizeIcon
import com.example.microware.ui.layout.AlongToolbar
import com.example.microware.ui.layout.EndRoom
import com.example.microware.ui.layout.PeekingBar
import com.example.microware.ui.layout.StackScope
import com.example.microware.ui.layout.TowardToolbar

enum class SpriteEditorTool {
    Pen,
    Bucket,
    Select,
    Resize,
    Position,
}

private const val TransparentTileSizeDp = 16

@Composable
fun StackScope.SpriteToolPicker(
    selectedTool: SpriteEditorTool,
    onSelectTool: (SpriteEditorTool) -> Unit,
    tools: List<SpriteEditorTool> = SpriteEditorTool.entries,
    suggestedTool: SpriteEditorTool? = null,
) {
    AlongToolbar(Modifier.fillBreadth()) {
        for (tool in tools) {
            ToolButton(
                description = when (tool) {
                    SpriteEditorTool.Pen -> "Pen tool"
                    SpriteEditorTool.Bucket -> "Paint bucket tool"
                    SpriteEditorTool.Select -> "Select tool"
                    SpriteEditorTool.Resize -> "Resize tool"
                    SpriteEditorTool.Position -> "Position tool"
                },
                selected = selectedTool == tool,
                onClick = { onSelectTool(tool) },
                modifier = Modifier
                    .landmark(Landmark.DrawingTool(tool))
                    .landmark(Landmark.DrawingMove.takeIf { tool == suggestedTool }),
            ) {
                Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                    when (tool) {
                        SpriteEditorTool.Pen -> drawPencilIcon()
                        SpriteEditorTool.Bucket -> drawBucketIcon()
                        SpriteEditorTool.Select -> drawSelectToolIcon()
                        SpriteEditorTool.Resize -> drawResizeIcon()
                        SpriteEditorTool.Position -> {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension * .42f
                            val directions = listOf(
                                Offset(0f, -1f),
                                Offset(1f, 0f),
                                Offset(0f, 1f),
                                Offset(-1f, 0f),
                            )
                            val corners = directions.map { center + it * radius }
                            val headLength = .40f
                            val stroke = 2.dp.toPx()

                            corners.forEachIndexed { index, corner ->
                                val previousCorner = corners[(index - 1 + corners.size) % corners.size]
                                val nextCorner = corners[(index + 1) % corners.size]
                                val leftHead = corner + (previousCorner - corner) * headLength
                                val rightHead = corner + (nextCorner - corner) * headLength

                                drawLine(Color.Black, center, corner, stroke)
                                drawLine(Color.Black, leftHead, corner, stroke)
                                drawLine(Color.Black, rightHead, corner, stroke)
                            }
                            drawCircle(Color.Black, 1.5.dp.toPx(), center)
                        }
                    }
                }
            }
        }
    }
}

/** A tool that shrinks when there isn't room for every tool. */
@Composable
private fun StackScope.ToolButton(
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .weight(1f, fill = false)
            .padding(4.dp)
            .size(48.dp)
            .then(modifier)
            .semantics { contentDescription = description },
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Palette.Cyan.color else Palette.OffWhite.color,
            contentColor = Color.Black,
        ),
        shape = RectangleShape,
        border = BorderStroke(2.dp, Color.Black),
        contentPadding = PaddingValues(0.dp),
    ) {
        content()
    }
}

@Composable
fun SpriteColorPicker(
    selectedColor: Palette,
    onSelectColor: (Palette) -> Unit,
    modifier: Modifier = Modifier,
    bleed: EndRoom = EndRoom(),
    suggestedColor: Palette? = null,
) {
    PeekingBar(Palette.entries, itemSize = 48.dp, modifier, bleed) { color ->
        ColorPickerButton(color, selectedColor == color, isSuggested = suggestedColor == color) {
            onSelectColor(color)
        }
    }
}

/** Nothing can scroll before it has been laid out, which happens by the end of the current frame. */
private suspend fun awaitFirstLayout() = withFrameNanos {}

@Composable
private fun ColorPickerButton(
    color: Palette,
    isSelected: Boolean,
    isSuggested: Boolean,
    onClick: () -> Unit,
) {
    val scroller = remember { BringIntoViewRequester() }
    LaunchedEffect(isSuggested) {
        if (isSuggested) {
            awaitFirstLayout()
            scroller.bringIntoView()
        }
    }
    val clearBrush = if (color == Palette.Clear) {
        val tileSize = with(LocalDensity.current) { TransparentTileSizeDp.dp.roundToPx() }
        remember(tileSize) { tiled(scaled(transparent, tileSize, tileSize)) }
    } else {
        null
    }

    Button(
        onClick = onClick,
        modifier = Modifier
            .bringIntoViewRequester(scroller)
            .padding(4.dp)
            .size(40.dp)
            .landmark(Landmark.DrawingMove.takeIf { isSuggested }),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (color == Palette.Clear) Color.Transparent else color.color,
            contentColor = color.color,
        ),
        shape = RectangleShape,
        border = if (isSelected) BorderStroke(2.dp, Color.Black) else null,
        contentPadding = PaddingValues(0.dp),
    ) {
        if (clearBrush != null) {
            Box(modifier = Modifier.fillMaxSize().background(clearBrush))
        }
    }
}

@Composable
fun StackScope.ResizeOptions(
    canReset: Boolean,
    onReset: () -> Unit,
    onConfirm: () -> Unit,
    confirmModifier: Modifier = Modifier,
) {
    AlongToolbar(Modifier.fillBreadth()) {
        IconButton(
            description = "Reset size",
            modifier = Modifier.size(56.dp),
            enabled = canReset,
            onClick = onReset,
        ) { drawResetSizeIcon(it) }
        IconButton(
            description = "Confirm size",
            modifier = confirmModifier.size(56.dp),
            enabled = canReset,
            onClick = onConfirm,
        ) { drawCheckIcon() }
    }
}

@Preview(widthDp = 360)
@Composable
fun SpriteToolPickerPreview() {
    TowardToolbar(Modifier.background(Palette.OffWhite.color)) {
        SpriteToolPicker(selectedTool = SpriteEditorTool.Pen, onSelectTool = {})
        SpriteToolPicker(selectedTool = SpriteEditorTool.Bucket, onSelectTool = {})
    }
}

@Preview
@Composable
fun SpriteColorPickerPreview() {
    Column(Modifier.background(Palette.OffWhite.color)) {
        for (width in listOf(280.dp, 312.dp, 360.dp, 411.dp, 840.dp)) {
            SpriteColorPicker(Palette.Navy, {}, Modifier.width(width))
        }
    }
}

@Preview(widthDp = 360)
@Composable
fun ResizeOptionsPreview() {
    TowardToolbar(Modifier.background(Palette.OffWhite.color)) {
        ResizeOptions(canReset = false, onReset = {}, onConfirm = {})
        ResizeOptions(canReset = true, onReset = {}, onConfirm = {})
    }
}
