package com.example.microware.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.microware.Palette

private const val PressedTop = .6f
private const val RaisedTop = .44f
private const val HandSize = .8f
private const val FingertipInset = .12f * HandSize
private const val BurstInnerRadius = .4f
private const val BurstOuterRadius = .6f
private val BurstCenter = Offset(.5f, .7f)
private val BurstAngles = listOf(-50f, -25f, 0f, 25f, 50f)

/** A button held down, which comes up to be pressed again as [t] advances. */
internal fun DrawScope.drawPressIcon(t: Float = 0f) {
    val lift = animate(t) {
        anim(1f, .3f)
        hold(.2f)
        anim(0f, .15f)
        hold()
    }
    drawPushButton(lift)
    drawPushingHand(fingertip = Offset(.5f, buttonTop(lift)))
}

/** A button that has just popped up, which is pressed and let go again as [t] advances. */
internal fun DrawScope.drawReleaseIcon(t: Float = 0f) {
    val lift = animate(t, 1f) {
        anim(0f, .2f)
        hold(.2f)
        anim(1.2f, .1f)
        anim(1f, .1f)
        hold()
    }
    val burst = animate(t, 1f) {
        anim(0f, .1f)
        hold(.35f)
        anim(1f, .2f)
        hold()
    }
    drawBurst(burst)
    drawPushButton(lift)
}

private fun buttonTop(lift: Float) = lerp(PressedTop, RaisedTop, lift)

/** The tapping hand turned over to point down at its [fingertip]. */
private fun DrawScope.drawPushingHand(fingertip: Offset) {
    val bottom = fingertip.y + FingertipInset
    val hand = fromPercents(
        Rect(fingertip.x - HandSize / 2, bottom - HandSize, fingertip.x + HandSize / 2, bottom),
    )
    rotate(180f, pivot = hand.center) {
        within(hand) { drawTapHand(TAP_START) }
    }
}

/** The button seen from the side, from pressed in at a [lift] of 0 to fully raised at 1. */
private fun DrawScope.drawPushButton(lift: Float) {
    drawOutlinedBlock(Rect(.24f, buttonTop(lift), .76f, .9f), corner = .12f, Palette.Red)
    drawOutlinedBlock(Rect(.1f, .76f, .9f, .92f), corner = .05f, Palette.LightGray)
}

private fun DrawScope.drawOutlinedBlock(bounds: Rect, corner: Float, color: Palette) {
    val block = fromPercents(bounds)
    val cornerRadius = CornerRadius(size.minDimension * corner)
    drawRoundRect(color.color, block.topLeft, block.size, cornerRadius)
    drawRoundRect(Color.Black, block.topLeft, block.size, cornerRadius, Stroke(2.dp.toPx()))
}

/** Lines fanned out above the button, shooting outwards as [progress] goes from 0 to 1. */
private fun DrawScope.drawBurst(progress: Float) {
    val center = fromPercents(BurstCenter)
    fun above(radius: Float) = center - Offset(0f, size.minDimension * radius)

    for (angle in BurstAngles) {
        rotate(angle, pivot = center) {
            drawLine(
                color = Palette.Orange.color,
                start = above(BurstInnerRadius),
                end = above(lerp(BurstInnerRadius, BurstOuterRadius, progress)),
                strokeWidth = size.minDimension * .08f,
            )
        }
    }
}

@Preview
@Composable
fun PressIconPreview() = Icon { drawPressIcon() }

@Preview
@Composable
fun PressAnimationPreview() = Animated { drawPressIcon(it) }

@Preview
@Composable
fun ReleaseIconPreview() = Icon { drawReleaseIcon() }

@Preview
@Composable
fun ReleaseAnimationPreview() = Animated { drawReleaseIcon(it) }
