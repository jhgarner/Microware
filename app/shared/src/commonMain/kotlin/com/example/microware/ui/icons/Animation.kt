package com.example.microware.ui.icons

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.Easing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.sin

/** Rises from 0 to 1 and falls back again as [progress] goes from 0 to 1. */
internal fun bounce(progress: Float) = sin(progress * PI).toFloat()

data class Frame<T>(
    val start: T,
    val stop: T,
    val ease: Easing,
    val duration: Float,
    val during: (Float) -> Unit,
)

data class AnimBuilder<T>(
    val initial: T,
    val actions: MutableList<Frame<T>>,
    val lerp: (T, T, Float) -> T,
) {
    var at = 0f

    fun get(t: Float): T {
        if (t < 0) {
            return initial
        } else if (t > 1f) {
            return actions.lastOrNull()?.stop ?: initial
        }
        var remaining = t
        for (action in actions) {
            if (remaining <= action.duration) {
                action.during(remaining / action.duration)
                return lerp(
                    action.start,
                    action.stop,
                    action.ease.transform(remaining / action.duration),
                )
            }
            action.during(1f)
            remaining -= action.duration
        }
        return initial
    }

    fun hold(duration: Float = 1f - at, during: (Float) -> Unit = {}) {
        anim(actions.lastOrNull()?.stop ?: initial, duration, during = during)
    }

    fun track(action: () -> Unit) {
        hold(0f, during = { if (it == 1f) action() })
    }

    fun until(time: Float): Float = time - at

    fun anim(
        newValue: T,
        duration: Float,
        ease: Easing = EaseInOut,
        during: (Float) -> Unit = {},
    ) {
        at += duration
        val from = actions.lastOrNull()?.stop ?: initial
        actions.add(Frame(from, newValue, ease, duration, during))
    }
}

fun animate(t: Float, initial: Float = 0f, builder: AnimBuilder<Float>.() -> Unit): Float =
    animate(t, initial, ::lerp, builder)

fun animate(
    t: Float,
    initial: Offset,
    builder: AnimBuilder<Offset>.() -> Unit,
): Offset =
    animate(t, initial, ::lerp, builder)

fun <T> animate(
    t: Float,
    initial: T,
    lerp: (T, T, Float) -> T,
    builder: AnimBuilder<T>.() -> Unit,
): T {
    val state = AnimBuilder(initial, mutableListOf(), lerp)
    state.builder()
    return state.get(t)
}

