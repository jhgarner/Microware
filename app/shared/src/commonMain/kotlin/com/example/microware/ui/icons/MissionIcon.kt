package com.example.microware.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.tooling.preview.Preview
import com.example.microware.Palette

/** A graduation cap that hops while its tassel swings. */
internal fun DrawScope.drawMissionIcon(t: Float = 0f) {
    val hop = animate(t) {
        anim(.12f, .25f)
        anim(0f, .25f)
    }
    val swing = animate(t) {
        anim(-28f, .25f)
        anim(22f, .25f)
        anim(-12f, .2f)
        anim(0f, .2f)
    }
    val outline = Stroke(size.minDimension * .05f, join = StrokeJoin.Round)

    translate(top = -hop * size.height) {
        val cap = Path().apply {
            moveTo(size.width * .25f, size.height * .45f)
            lineTo(size.width * .25f, size.height * .7f)
            quadraticTo(size.width * .5f, size.height * .92f, size.width * .75f, size.height * .7f)
            lineTo(size.width * .75f, size.height * .45f)
            close()
        }
        val board = Path().apply {
            moveTo(size.width * .5f, size.height * .18f)
            lineTo(size.width * .96f, size.height * .4f)
            lineTo(size.width * .5f, size.height * .62f)
            lineTo(size.width * .04f, size.height * .4f)
            close()
        }
        for ((shape, color) in listOf(cap to Palette.Navy, board to Palette.Cyan)) {
            drawPath(shape, color.color)
            drawPath(shape, Palette.Black.color, style = outline)
        }

        val knot = fromPercents(Offset(.86f, .44f))
        rotate(swing, pivot = knot) {
            val end = fromPercents(Offset(.86f, .74f))
            drawLine(Palette.Orange.color, knot, end, size.minDimension * .06f, StrokeCap.Round)
            drawCircle(Palette.Orange.color, size.minDimension * .07f, end)
        }
    }
}

@Preview
@Composable
fun MissionIconPreview() = Icon { drawMissionIcon() }

@Preview
@Composable
fun MissionIconAnimation() = Animated { drawMissionIcon(it) }
