package com.example.microware.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

internal fun DrawScope.drawClockIcon() {
    val stroke = 2.dp.toPx()
    val radius = size.minDimension * .4f
    drawCircle(Palette.Navy.color, radius, style = Stroke(stroke))
    for (hand in listOf(Offset(0f, -radius * .6f), Offset(radius * .45f, 0f))) {
        drawLine(Palette.Navy.color, center, center + hand, stroke, StrokeCap.Round)
    }
}

@Preview
@Composable
fun ClockIconPreview() = Icon { drawClockIcon() }
