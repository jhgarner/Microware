package com.example.microware.ui.icons

import androidx.compose.animation.core.EaseInOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

private const val GearTeeth = 8

/** A gear, which makes a quarter turn. */
internal fun DrawScope.drawSettingsIcon(t: Float = 0f) = rotate(90f * EaseInOut.transform(t)) {
    val outline = 2.dp.toPx()
    drawGear(Color.Black, outline)
    drawGear(Palette.Purple.color)
    drawCircle(Color.Black, size.minDimension * .12f + outline)
    drawCircle(Palette.OffWhite.color, size.minDimension * .12f)
}

private fun DrawScope.drawGear(color: Color, outline: Float = 0f) {
    drawCircle(color, size.minDimension * .28f + outline)
    repeat(GearTeeth) { tooth ->
        rotate(360f * tooth / GearTeeth) {
            drawLine(
                color = color,
                start = center,
                end = center - Offset(0f, size.minDimension * .4f + outline),
                strokeWidth = size.minDimension * .13f + outline * 2,
            )
        }
    }
}

@Preview
@Composable
fun SettingsIconPreview() = Icon { drawSettingsIcon() }

@Preview
@Composable
fun SettingsAnimationPreview() = Animated { drawSettingsIcon(it) }
