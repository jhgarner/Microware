package com.example.microware.editor.sprite.selection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.editor.sprite.goal.DrawingMove
import com.example.microware.editor.sprite.goal.DrawingStep
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.SpriteBounds
import com.example.microware.guide.Landmark
import com.example.microware.guide.landmark
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.layout.AlongToolbar
import com.example.microware.ui.layout.StackScope
import com.example.microware.ui.layout.TowardToolbar

private class SelectionTransform(
    val description: String,
    val transform: (FloatingSelection) -> FloatingSelection,
    val move: DrawingMove? = null,
    val icon: DrawScope.(Float) -> Unit,
)

private val transforms = listOf(
    SelectionTransform("Copy selection", FloatingSelection::copied, DrawingMove.Copy) { drawCopyIcon(it) },
    SelectionTransform("Rotate selection left", FloatingSelection::rotatedCounterClockwise) {
        drawRotateIcon(clockwise = false, it)
    },
    SelectionTransform("Rotate selection right", FloatingSelection::rotatedClockwise) {
        drawRotateIcon(clockwise = true, it)
    },
    SelectionTransform(
        description = "Flip selection horizontally",
        transform = FloatingSelection::flippedHorizontally,
        move = DrawingMove.Flip(DrawingStep.Mirror.Across),
    ) {
        drawFlipIcon(vertical = false, it)
    },
    SelectionTransform(
        description = "Flip selection vertically",
        transform = FloatingSelection::flippedVertically,
        move = DrawingMove.Flip(DrawingStep.Mirror.Down),
    ) {
        drawFlipIcon(vertical = true, it)
    },
)

@Composable
internal fun StackScope.SelectionOptions(
    selection: FloatingSelection?,
    onDeselect: () -> Unit,
    onChange: (FloatingSelection) -> Unit,
    suggestedMove: DrawingMove? = null,
) {
    fun Modifier.moveLandmark(move: DrawingMove?) =
        landmark(Landmark.DrawingMove.takeIf { move != null && move == suggestedMove })

    AlongToolbar(Modifier.fillBreadth().landmark(Landmark.DrawingOptions)) {
        SelectionButton(
            description = "Deselect",
            modifier = Modifier.moveLandmark(DrawingMove.Deselect),
            onClick = onDeselect.takeIf { selection != null },
        ) { drawDeselectIcon(it) }
        for (transform in transforms) {
            SelectionButton(
                description = transform.description,
                modifier = Modifier.moveLandmark(transform.move),
                onClick = selection?.let { { onChange(transform.transform(it)) } },
                icon = transform.icon,
            )
        }
    }
}

/** A button that shrinks when there isn't room for every option. */
@Composable
private fun StackScope.SelectionButton(
    description: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?,
    icon: DrawScope.(Float) -> Unit,
) {
    IconButton(
        description = description,
        modifier = modifier.weight(1f, fill = false).size(56.dp),
        enabled = onClick != null,
        onClick = { onClick?.invoke() },
        icon = icon,
    )
}

@Preview(widthDp = 360)
@Composable
fun SelectionOptionsPreview() {
    val selection = FloatingSelection.lift(Sprite.solid(4, 4, Palette.Navy), SpriteBounds(0, 0, 2, 2))
    TowardToolbar(Modifier.background(Palette.OffWhite.color)) {
        SelectionOptions(selection = null, onDeselect = {}, onChange = {})
        SelectionOptions(selection = selection, onDeselect = {}, onChange = {})
    }
}
