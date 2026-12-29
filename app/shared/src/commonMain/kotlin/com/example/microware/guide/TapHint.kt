package com.example.microware.guide

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect

private const val HintDurationMillis = 1800

/** Goes from 0 to 1 every time a hint plays. */
@Composable
internal fun rememberHintTime(): State<Float> = rememberInfiniteTransition().animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(HintDurationMillis, easing = LinearEasing)),
)

/** A hand that suggests tapping the [target] within these bounds, without getting in the way of touches. */
@Composable
internal fun TapHint(modifier: Modifier = Modifier, target: (Size) -> Rect = Size::toRect) {
    val time by rememberHintTime()
    Canvas(modifier) { drawTapHint(target(size), time) }
}
