package com.example.microware.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

private val CellCornerRadius = 8.dp
private val CellShape = RoundedCornerShape(CellCornerRadius)
private val CellBorderWidth = 2.dp

/** The card a grid item is drawn on, whether it rests in its cell or follows a drag. */
@Composable
fun GridCell(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Box(
    modifier = modifier
        .clip(CellShape)
        .background(Palette.OffWhite.color)
        .border(CellBorderWidth, Palette.DarkGray.color, CellShape),
    propagateMinConstraints = true,
) {
    content()
}

/** Outlines the empty cell a dragged item will land in. */
fun Modifier.dropCellOutline(): Modifier = drawBehind {
    val inset = CellBorderWidth.toPx() / 2
    drawRoundRect(
        color = Palette.DarkGray.color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - 2 * inset, size.height - 2 * inset),
        cornerRadius = CornerRadius(CellCornerRadius.toPx() - inset),
        style = Stroke(
            width = CellBorderWidth.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
        ),
    )
}
