package com.example.microware.editor.logic.debug

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.toSize
import com.example.microware.game.runtime.Activation
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.Offer
import com.example.microware.util.Id

/** Spots down both sides of the stage, where a game is least likely to be in the way. */
private val StartingSpots = listOf(.1f, .3f, .5f, .7f).flatMap { y -> listOf(Offset(0f, y), Offset(1f, y)) }

/** The logics being watched while the game plays, each through a chip that floats on the [stage]. */
@Stable
internal class LogicDebugger {
    val chips = mutableStateListOf<DebugChip>()
    val drag = DragController<DebugChip>()

    /** Where in the window chips can be. */
    var stage by mutableStateOf(Rect.Zero)

    /** Brings out the chip for [logic], which flies in [from] a place in the window. */
    fun debug(logic: Id, from: Offset) {
        val chip = chipFor(logic) ?: DebugChip(logic, freeSpot()).also(chips::add)
        chip.flight = Flight(from)
    }

    fun light(activation: Activation) {
        chipFor(activation.logic)?.glow?.light(activation)
    }

    fun fade(millis: Long) = chips.forEach { it.glow.fade(millis) }

    fun drop(offer: Offer<DebugChip>) {
        val chip = offer.item
        val size = chip.layout?.size?.toSize() ?: return
        chip.spot = stage.spotOf(offer.topLeftFor(size), size)
    }

    private fun chipFor(logic: Id) = chips.firstOrNull { it.logic == logic }

    private fun freeSpot() =
        StartingSpots.firstOrNull { spot -> chips.none { it.spot == spot } } ?: StartingSpots.last()
}

/**
 * Shows what [logic] is up to. Its [spot] is a fraction of the room there is to move on the stage,
 * so it is always somewhere on it.
 */
@Stable
internal class DebugChip(val logic: Id, spot: Offset) {
    var spot by mutableStateOf(spot)
    var flight by mutableStateOf<Flight?>(null)
    var layout: LayoutCoordinates? = null
    val glow = Glow()
}

/** A chip on its way [from] the button that it used to be. */
internal class Flight(val from: Offset) {
    val progress = Animatable(0f)
}

internal fun Rect.topLeftAt(spot: Offset, size: Size) =
    topLeft + Offset(spot.x * (width - size.width), spot.y * (height - size.height))

internal fun Rect.spotOf(topLeft: Offset, size: Size) = Offset(
    x = ((topLeft.x - left) / (width - size.width)).coerceIn(0f, 1f),
    y = ((topLeft.y - top) / (height - size.height)).coerceIn(0f, 1f),
)
