package com.example.microware.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * The part of the values within [limits] that a slider shows. Zooming in shows fewer of them, which
 * makes each easier to hit. With [allowInfinity], null stands for infinity and follows the last limit.
 */
@Stable
internal class SliderZoom(private val limits: IntRange, private val allowInfinity: Boolean) {
    var shown by mutableStateOf(limits)
        private set

    /** What was shown before the last change, until that has finished animating. */
    var previouslyShown by mutableStateOf(limits)
        private set

    /** Whether the thumb is on its way to where zooming puts it. */
    var movesThumb by mutableStateOf(false)
        private set

    private var step by mutableStateOf(0)

    val endsInInfinity get() = allowInfinity && shown.last == limits.last
    private val lastIndex get() = shown.last - shown.first + if (endsInInfinity) 1 else 0

    fun fractionOf(value: Int?): Float {
        val index = if (value == null) lastIndex else value - shown.first
        return if (lastIndex == 0) 0f else index.toFloat() / lastIndex
    }

    fun valueAt(fraction: Float): Int? {
        val index = (fraction * lastIndex).roundToInt()
        return if (endsInInfinity && index == lastIndex) null else shown.first + index
    }

    /** Moves along just far enough to show [value]. */
    fun follow(value: Int) {
        val distance = value - value.coerceIn(shown)
        if (distance != 0) shown = shown.first + distance..shown.last + distance
    }

    fun zoomIn(value: Int?) {
        if (reach(step + 1) > 0) step++
        showAround(value)
    }

    fun zoomOut(value: Int?) {
        if (step > 0) step--
        showAround(value)
    }

    /** The values that zooming in on [value] would show, if there were no limits. */
    fun zoomedIn(value: Int?): IntRange = around(value, step + 1)

    fun finishChange(change: IntRange) {
        previouslyShown = change
    }

    fun finishMovingThumb() {
        movesThumb = false
    }

    private fun showAround(value: Int?) {
        movesThumb = true
        shown = if (step == 0) limits else around(value, step).let {
            it.first.coerceAtLeast(limits.first)..it.last.coerceAtMost(limits.last)
        }
    }

    private fun around(value: Int?, step: Int): IntRange {
        val center = value ?: limits.last
        return center - reach(step)..center + reach(step)
    }

    /** How far to either side of the value a zoom [step] shows, a tenth as far with each step. */
    private fun reach(step: Int) = ((limits.last - limits.first) / 10f.pow(step) / 2).roundToInt()
}
