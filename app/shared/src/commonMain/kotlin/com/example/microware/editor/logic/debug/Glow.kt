package com.example.microware.editor.logic.debug

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.game.runtime.Activation
import com.example.microware.game.runtime.ObjectState

private const val FadeMillis = 900f
private const val HaloRings = 4
private val HaloRingWidth = 2.5.dp

/** Something that lights up when a debugged logic goes off. */
internal sealed interface Light {
    data object Chip : Light
    data class Input(val from: ObjectState) : Light
    data class Output(val to: ObjectState) : Light
    data class Target(val obj: ObjectState) : Light
}

/** How brightly each [Light] shines, from 1 when it has just come on down to 0. */
@Stable
internal class Glow {
    private val brightness = mutableStateMapOf<Light, Float>()

    fun of(light: Light): Float = brightness[light] ?: 0f

    fun light(activation: Activation) {
        brightness[Light.Chip] = 1f
        for (source in activation.sources) brightness[Light.Input(source)] = 1f
        for (effect in activation.effects) {
            brightness[Light.Output(effect.mover)] = 1f
            effect.target?.let { brightness[Light.Target(it)] = 1f }
        }
    }

    fun fade(millis: Long) {
        for ((light, current) in brightness.toMap()) {
            val faded = current - millis / FadeMillis
            if (faded > 0f) brightness[light] = faded else brightness.remove(light)
        }
    }
}

/** Light spilling out around [bounds]. */
internal fun DrawScope.drawHalo(bounds: Rect, brightness: Float) {
    if (brightness == 0f) return
    for (ring in 1..HaloRings) {
        val spread = HaloRingWidth.toPx() * ring
        val halo = bounds.inflate(spread)
        drawRoundRect(
            color = Palette.Yellow.color,
            topLeft = halo.topLeft,
            size = halo.size,
            cornerRadius = CornerRadius(spread),
            alpha = brightness * .35f,
        )
    }
}
