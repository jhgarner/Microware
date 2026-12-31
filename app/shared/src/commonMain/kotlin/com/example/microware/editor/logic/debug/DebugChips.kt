package com.example.microware.editor.logic.debug

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.example.microware.Palette
import com.example.microware.editor.logic.SmallTriggerChip
import com.example.microware.game.model.Logic
import com.example.microware.game.model.Trigger
import com.example.microware.ui.components.DragGhostZIndex
import com.example.microware.ui.components.DrawerPanelZIndex
import com.example.microware.ui.components.Handle
import com.example.microware.ui.components.Toolbar
import com.example.microware.ui.components.rememberToolbarState
import com.example.microware.ui.gestures.dragSource
import com.example.microware.ui.gestures.dropTarget
import com.example.microware.ui.gestures.placedInWindow
import com.example.microware.util.byId

private const val FlightMillis = 650
private const val ScaleAtTakeoff = .6f
private const val HeldScale = 1.1f

/** Leaves room for wires to bend around on their way out of a chip at the very edge. */
private val StageMargin = 10.dp

/** The area that chips can be dragged around in. */
@Composable
internal fun DebugStage(debugger: LogicDebugger, modifier: Modifier) =
    Box(modifier.padding(StageMargin).onGloballyPositioned { debugger.stage = it.boundsInWindow() })

/** A trash that comes out while a chip is dragged. */
@Composable
internal fun BoxWithConstraintsScope.DebugToolbar(debugger: LogicDebugger) = Toolbar(
    state = rememberToolbarState(debugger.drag),
    trash = Handle(onDrop = { debugger.chips.remove(it.item) }),
)

/**
 * The chips floating above the player. They [slide] along with its page, and are out of sight
 * whenever it is, except while they fly there from the drawer.
 */
@Composable
internal fun DebugChips(debugger: LogicDebugger, logics: List<Logic>, slide: () -> Offset?) {
    val pageVisible by remember { derivedStateOf { slide() != null } }
    val flying = debugger.chips.any { it.flight != null }
    Box(
        Modifier
            .zIndex(if (flying) DrawerPanelZIndex else DragGhostZIndex)
            .fillMaxSize()
            .dropTarget(debugger.drag, onGiven = debugger::drop),
    ) {
        for (chip in debugger.chips) key(chip.logic) {
            val logic = logics.byId(chip.logic)
            if (logic != null && (pageVisible || chip.flight != null)) {
                FloatingChip(debugger, chip, logic.trigger, slide = { slide() ?: Offset.Zero })
            }
        }
    }
}

@Composable
private fun FloatingChip(debugger: LogicDebugger, chip: DebugChip, trigger: Trigger, slide: () -> Offset) {
    fun offer() = debugger.drag.offer?.takeIf { it.item == chip }

    fun topLeft(size: Size): Offset {
        val stage = debugger.stage
        val resting = stage.topLeftAt(chip.spot, size)
        val offer = offer()
        val flight = chip.flight
        return when {
            offer != null -> stage.topLeftAt(stage.spotOf(offer.topLeftFor(size), size), size)
            flight != null -> lerp(flight.from, resting, flight.progress.value)
            else -> resting + slide()
        }
    }

    chip.flight?.let { flight ->
        LaunchedEffect(flight) {
            flight.progress.animateTo(1f, tween(FlightMillis, easing = FastOutSlowInEasing))
            chip.flight = null
        }
    }
    Box(
        Modifier
            .placedInWindow(::topLeft)
            .onPlaced { chip.layout = it }
            .semantics { contentDescription = "Drag debug chip" }
            .dragSource(debugger.drag, from = debugger, item = chip)
            .graphicsLayer {
                val scale = when {
                    offer() != null -> HeldScale
                    else -> lerp(ScaleAtTakeoff, 1f, chip.flight?.progress?.value ?: 1f)
                }
                scaleX = scale
                scaleY = scale
            }
            .glowing { chip.glow.of(Light.Chip) },
    ) { SmallTriggerChip(trigger) }
}

private fun Modifier.glowing(brightness: () -> Float) = drawWithContent {
    drawHalo(size.toRect(), brightness())
    drawContent()
    drawRect(Palette.Yellow.color, alpha = brightness() * .35f)
}
