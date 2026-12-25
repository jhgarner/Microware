package com.example.microware.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import com.example.microware.Palette
import com.example.microware.guide.Landmark
import com.example.microware.guide.LocalGuide
import com.example.microware.guide.landmark
import com.example.microware.util.toPx
import kotlin.math.roundToInt

private val SliderHeight = 72.dp
internal val SliderTrackY = 54.dp
internal val SliderTrackThickness = 6.dp
internal val SliderThumbHeight = 28.dp
internal val SliderThumbWidth = 4.dp
internal val SliderHorizontalPadding = 20.dp

@Composable
internal fun IntegerSlider(
    value: Int?,
    maxValue: Int,
    onValueChange: (Int?) -> Unit,
    activeColor: Palette,
    inactiveColor: Palette,
    allowInfinity: Boolean,
    minValue: Int,
    modifier: Modifier = Modifier,
) {
    val limits = minValue..maxValue
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val zoom = remember(limits, allowInfinity) { SliderZoom(limits, allowInfinity) }
    if (value != null) zoom.follow(value)
    val thumbFraction = animatedThumbFraction(value, zoom)
    val change = zoomChangeProgress(zoom)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(SliderHeight)
            .pointerInput(zoom) {
                followFinger { fraction -> latestOnValueChange(zoom.valueAt(fraction)) }
            },
    ) {
        val thumbX = lerp(SliderHorizontalPadding, maxWidth - SliderHorizontalPadding, thumbFraction)
        val goal = LocalGuide.current?.step?.sliderGoal?.let {
            guideToGoal(
                goal = it,
                shown = SliderRange(zoom.shown.first, zoom.shown.last, zoom.endsInInfinity),
                zoomedIn = zoom.zoomedIn(value),
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawEdgeDots(activeColor.color, SliderEdge.Start, change, zoom, limit = minValue)
            drawEdgeDots(inactiveColor.color, SliderEdge.End, change, zoom, limit = maxValue)
            drawTrack(activeColor.color, inactiveColor.color, thumbX.toPx())
        }
        if (goal is GoalGuidance.Aim) SliderGoal(goal)
        if (zoom.shown.first < zoom.shown.last) SliderTicks(activeColor, inactiveColor, zoom.shown, value)
        ValueIndicator(
            value = value,
            color = activeColor.color,
            modifier = Modifier.offset {
                IntOffset(
                    (thumbX - ValueIndicatorWidth / 2).toPx().roundToInt(),
                    (SliderTrackY - SliderThumbHeight / 2 - ValueIndicatorHeight).toPx().roundToInt(),
                )
            },
            zoomInModifier = Modifier.landmark(Landmark.ZoomIn.takeIf { goal == GoalGuidance.ZoomIn }),
            zoomOutModifier = Modifier.landmark(Landmark.ZoomOut.takeIf { goal == GoalGuidance.ZoomOut }),
            onZoomIn = { zoom.zoomIn(value) },
            onZoomOut = { zoom.zoomOut(value) },
        )
    }
}

/** Where the thumb is on the track. It keeps up with a finger, but takes its time when zooming. */
@Composable
private fun animatedThumbFraction(value: Int?, zoom: SliderZoom): Float {
    val target = zoom.fractionOf(value)
    val fraction = remember { Animatable(target) }
    LaunchedEffect(target, zoom.movesThumb) {
        if (zoom.movesThumb) {
            fraction.animateTo(target, tween(durationMillis = 180))
        } else {
            fraction.snapTo(target)
        }
        zoom.finishMovingThumb()
    }
    return fraction.value
}

/** How far along the change to the values that [zoom] now shows is. */
@Composable
private fun zoomChangeProgress(zoom: SliderZoom): Float {
    val shown = zoom.shown
    val progress = remember(zoom, shown) { Animatable(0f) }
    LaunchedEffect(progress) {
        try {
            progress.animateTo(1f, tween(durationMillis = 180))
        } finally {
            zoom.finishChange(shown)
        }
    }
    return progress.value
}

/** Reports how far along the track a finger is, from the moment that it touches the slider. */
private suspend fun PointerInputScope.followFinger(onMove: (fraction: Float) -> Unit) = awaitEachGesture {
    val padding = SliderHorizontalPadding.toPx()
    fun fractionAt(position: Offset) = ((position.x - padding) / (size.width - padding * 2f)).coerceIn(0f, 1f)

    val down = awaitFirstDown()
    onMove(fractionAt(down.position))
    drag(down.id) { change ->
        change.consume()
        onMove(fractionAt(change.position))
    }
}
