package com.example.microware.guide

import androidx.compose.animation.core.EaseInOut
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.ui.icons.TAP_DOWN
import com.example.microware.ui.icons.TAP_START
import com.example.microware.ui.icons.animate
import com.example.microware.ui.icons.drawTapHand
import com.example.microware.ui.icons.within
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val HandSize = 56.dp
private val CornerSize = 8.dp

/** Where the fingertip is within the hand's icon. */
private val Fingertip = Offset(.5f, .2f)

internal fun DrawScope.drawDimness(alpha: Float, lit: List<Rect>) {
    val corner = CornerRadius(CornerSize.toPx())
    val holes = Path().apply { lit.forEach { addRoundRect(RoundRect(it, corner)) } }
    clipPath(holes, ClipOp.Difference) { drawRect(Palette.Navy.color, alpha = alpha) }
}

/** An outline around the [target], which jumps outward with every [nudge]. */
internal fun DrawScope.drawFocus(target: Rect, nudge: Float) {
    val outline = target.inflate(2.dp.toPx() + 10.dp.toPx() * nudge)
    for ((color, width) in listOf(Palette.Navy to 7.dp, Palette.Yellow to 4.dp)) {
        drawRoundRect(
            color = color.color,
            topLeft = outline.topLeft,
            size = outline.size,
            cornerRadius = CornerRadius(CornerSize.toPx()),
            style = Stroke(width.toPx()),
        )
    }
}

/** Taps the edge of the [target], from whichever side leaves room for the hand. */
internal fun DrawScope.drawTapHint(target: Rect, t: Float) {
    val fromAbove = target.bottom + HandSize.toPx() * .6f > size.height
    val lift = 14.dp.toPx() * animate(t, 1f) {
        anim(0f, .25f)
        hold(.15f)
        anim(1f, .25f)
    }
    val reach = minOf(target.height / 4, 12.dp.toPx())
    if (fromAbove) {
        val tip = Offset(target.center.x, target.top + reach - lift)
        rotate(180f, pivot = tip) { drawHand(tip, pressed = false) }
    } else {
        drawHand(Offset(target.center.x, target.bottom - reach + lift), pressed = false)
    }
}

internal fun DrawScope.drawDragHint(from: Offset, to: Offset, t: Float) {
    val travelled = EaseInOut.transform(((t - .2f) / .6f).coerceIn(0f, 1f))
    drawHand(lerp(from, to, travelled), pressed = t in .15f..<.85f)
}

/** Slides a finger rightward along the [target]. */
internal fun DrawScope.drawSlideHint(target: Rect, t: Float) {
    drawDragHint(from = target.slideStart, to = target.slideEnd, t)
}

/** A slider's track runs low within it, beneath the buttons that zoom in and out. */
internal val Rect.slideStart get() = Offset(left + width * .3f, top + height * .75f)
internal val Rect.slideEnd get() = Offset(left + width * .6f, top + height * .75f)

internal fun DrawScope.drawScribbleHint(target: Rect, t: Float) {
    val angle = t * 2 * PI.toFloat()
    val swing = Offset(cos(angle), sin(angle)) * target.minDimension * .2f
    drawHand(target.center + swing, pressed = true)
}

private fun DrawScope.drawHand(tip: Offset, pressed: Boolean) {
    val hand = Size(HandSize.toPx(), HandSize.toPx())
    val origin = tip - Offset(hand.width * Fingertip.x, hand.height * Fingertip.y)
    if (pressed) drawCircle(Palette.Cyan.color, radius = hand.width * .22f, center = tip)
    within(Rect(origin, hand)) { drawTapHand(if (pressed) TAP_DOWN else TAP_START) }
}
