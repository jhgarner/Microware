package com.example.microware.ui.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

/** A small red cross that marks whatever is drawn around it as being discarded. */
internal fun DrawScope.drawCross() {
    val near = .35f
    val far = .65f
    drawCrossStroke(Offset(near, near), Offset(far, far))
    drawCrossStroke(Offset(far, near), Offset(near, far))
}

private fun DrawScope.drawCrossStroke(start: Offset, end: Offset) = drawLine(
    color = Palette.Red.color,
    start = fromPercents(start),
    end = fromPercents(end),
    strokeWidth = 3.dp.toPx(),
    cap = StrokeCap.Round,
)
