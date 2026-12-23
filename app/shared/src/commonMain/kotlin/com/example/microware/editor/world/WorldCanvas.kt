package com.example.microware.editor.world

import com.example.microware.guide.Landmark
import com.example.microware.guide.LocalGuide
import com.example.microware.guide.landmark
import com.example.microware.ui.components.toolbarClearance
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.toOffset
import com.example.microware.Palette
import com.example.microware.game.events.WorldEvent
import com.example.microware.game.model.Obj
import com.example.microware.game.model.World
import com.example.microware.game.model.WorldHeight
import com.example.microware.game.model.WorldWidth
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.Offer
import com.example.microware.ui.gestures.dropTarget
import com.example.microware.ui.gestures.obj
import com.example.microware.ui.layout.insets
import com.example.microware.util.roundToPx
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

internal class WorldEditorState {
    val dragController = DragController<Obj>()
    val mutableWillBeDeleted = mutableStateOf(false)
    val onionSkin = mutableStateOf<Obj?>(null)
}

@Composable
internal fun rememberWorldEditorState(): WorldEditorState = remember { WorldEditorState() }

@Composable
internal fun WorldEditorContent(
    world: World,
    handler: (WorldEvent) -> Unit,
    state: WorldEditorState,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    val offer = state.dragController.offer

    Column(
        modifier = modifier
            .padding(insets.asPadding())
            .padding(toolbarClearance()),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val availableWidth = maxWidth.roundToPx()
            val availableHeight = maxHeight.roundToPx()
            val fitScale = min(
                availableWidth.toFloat() / WorldWidth,
                availableHeight.toFloat() / WorldHeight,
            )
            val scale = if (fitScale >= 1f) floor(fitScale) else fitScale
            val worldWidth = (WorldWidth * scale).roundToInt()
            val worldHeight = (WorldHeight * scale).roundToInt()
            val origin = IntOffset(
                ((availableWidth - worldWidth) / 2).coerceAtLeast(0),
                ((availableHeight - worldHeight) / 2).coerceAtLeast(0),
            )
            var boxInWindow by remember { mutableStateOf(Offset.Zero) }

            fun Offer<Obj>.placedObj(): Obj {
                val spriteSize = Size(obj.sprite.width * scale, obj.sprite.height * scale)
                val topLeft = topLeftFor(spriteSize) - boxInWindow - origin.toOffset()
                return obj.copy(offset = topLeft / scale)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { boxInWindow = it.positionInWindow() }
                    .dropTarget(
                        dragController = state.dragController,
                        onGiven = { offer ->
                            val obj = world.clamped(offer.placedObj())
                            handler { world ->
                                if (offer.from is World) {
                                    world.updateObject(obj)
                                } else {
                                    world.addObject(obj.newId())
                                }
                            }
                        },
                    ),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        Palette.Black.color,
                        topLeft = origin.toOffset(),
                        size = Size(worldWidth.toFloat(), worldHeight.toFloat()),
                        style = Stroke(width = 2f),
                    )
                }
                for (obj in world.objects) {
                    WorldSprite(
                        obj = obj,
                        origin = origin,
                        scale = scale,
                        opacity = if (offer?.obj?.id == obj.id && state.mutableWillBeDeleted.value) .5f else 1f,
                        from = world,
                        dragController = state.dragController,
                        modifier = Modifier.landmark(Landmark.Item(obj.id)),
                    )
                }

                LocalGuide.current?.step?.dropArea?.let { DropArea(it, origin, scale) }

                offer?.let {
                    val isNew = it.from !is World
                    WorldSprite(
                        obj = it.placedObj(),
                        origin = origin,
                        scale = scale,
                        from = Unit,
                        opacity = 0.5f,
                        modifier = Modifier.landmark(Landmark.Item(it.obj.id).takeIf { isNew }),
                    )
                }
            }
        }
    }
}
