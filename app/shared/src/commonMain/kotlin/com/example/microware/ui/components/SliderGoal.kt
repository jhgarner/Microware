package com.example.microware.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.guide.Landmark
import com.example.microware.guide.landmark

/** The narrowest goal that a finger can be expected to hit. */
private val MinGoalWidth = 20.dp

/** The values a slider shows at its current zoom, which may have infinity after the [max]. */
internal class SliderRange(private val min: Int, max: Int, endsInInfinity: Boolean) {
    private val last = if (endsInInfinity) max + 1 else max
    private val values = min..if (endsInInfinity) Int.MAX_VALUE else max

    fun overlaps(goal: IntRange) = values.overlaps(goal)
    fun startsWithin(goal: IntRange) = min in goal
    fun endsWithin(goal: IntRange) = values.last in goal
    fun fractionOf(value: Int): Float = (value.coerceIn(min, last) - min) / (last - min).toFloat()
}

/** What gets a slider closer to its goal. */
internal sealed interface GoalGuidance {
    data class Aim(val start: Dp, val end: Dp) : GoalGuidance
    data object ZoomIn : GoalGuidance
    data object ZoomOut : GoalGuidance
}

/**
 * Leads to the [goal] on the track if it is easy to hit there. If not, zooming in helps as long as
 * that keeps the goal in view, given that it would show the [zoomedIn] values.
 */
internal fun BoxWithConstraintsScope.guideToGoal(
    goal: IntRange,
    shown: SliderRange,
    zoomedIn: IntRange,
): GoalGuidance {
    fun positionOf(value: Int) =
        SliderHorizontalPadding + (maxWidth - SliderHorizontalPadding * 2) * shown.fractionOf(value)

    // Anywhere past an end of the track counts as that end.
    val aim = GoalGuidance.Aim(
        start = if (shown.startsWithin(goal)) 0.dp else positionOf(goal.first),
        end = if (shown.endsWithin(goal)) maxWidth else positionOf(goal.last),
    )
    return when {
        !shown.overlaps(goal) -> GoalGuidance.ZoomOut
        aim.end - aim.start < MinGoalWidth && zoomedIn.overlaps(goal) -> GoalGuidance.ZoomIn
        else -> aim
    }
}

private fun IntRange.overlaps(other: IntRange) = first <= other.last && other.first <= last

/** Outlines the part of the track to [aim] for. */
@Composable
internal fun SliderGoal(aim: GoalGuidance.Aim) = Canvas(
    Modifier
        .offset(x = aim.start, y = SliderTrackY - SliderThumbHeight / 2)
        .width(aim.end - aim.start)
        .height(SliderThumbHeight)
        .landmark(Landmark.SliderGoal),
) {
    val corner = CornerRadius(6.dp.toPx())
    drawRoundRect(Palette.Yellow.color, cornerRadius = corner, alpha = .4f)
    drawRoundRect(
        color = Palette.Orange.color,
        cornerRadius = corner,
        style = Stroke(
            width = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
        ),
    )
}
