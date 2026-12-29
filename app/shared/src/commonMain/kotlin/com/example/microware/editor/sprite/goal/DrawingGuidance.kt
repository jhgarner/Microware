package com.example.microware.editor.sprite.goal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toSize
import com.example.microware.Palette
import com.example.microware.editor.sprite.SpriteEditHistory
import com.example.microware.editor.sprite.SpriteEditorTool
import com.example.microware.editor.sprite.SpriteGeometry
import com.example.microware.editor.sprite.selection.FloatingSelection
import com.example.microware.editor.sprite.spriteGeometry
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.SpriteBounds
import com.example.microware.guide.Landmark
import com.example.microware.guide.LocalGuide
import com.example.microware.guide.landmark
import com.example.microware.util.toPx

/** How large cells should be to begin drawing in them with a finger. */
private val ComfortableCellSize = 12.dp

/** How small they can get after that, such as from zooming out to look for what is missing. */
private val SmallestCellSize = 7.dp

/** Room on every side of a pinch for both fingers to stay on the canvas. */
private val PinchRoom = 64.dp

/** Room to grab the handle of a corner. */
private val HandleRoom = 12.dp

private val StrokeEndSize = 32.dp

/** Follows the drawing towards the goal that the guide has for it, if there is one. */
@Composable
internal fun rememberDrawingAdvice(
    sprite: Sprite,
    history: SpriteEditHistory,
    tool: () -> SpriteEditorTool,
    color: () -> Palette,
    selectionState: State<FloatingSelection?>,
    boundsState: State<SpriteBounds>,
    panState: State<Offset>,
    zoomState: State<Float>,
    viewportSizeState: State<IntSize>,
): State<DrawingAdvice?> {
    val goal = LocalGuide.current?.step?.drawing
    val comfortableCellSize = ComfortableCellSize.toPx()
    val smallestCellSize = SmallestCellSize.toPx()
    val handleRoom = HandleRoom.toPx()
    return remember(goal, sprite, history) {
        derivedStateOf {
            val viewport = viewportSizeState.value.toSize()
            if (goal == null || viewport == Size.Zero) return@derivedStateOf null
            DrawingProgress(
                goal,
                DrawingState(
                    sprite = sprite,
                    past = history.past,
                    tool = tool(),
                    color = color(),
                    selection = selectionState.value,
                    bounds = boundsState.value,
                    geometry = spriteGeometry(viewport, sprite, panState.value, zoomState.value),
                    comfortableCellSize = comfortableCellSize,
                    smallestCellSize = smallestCellSize,
                    handleRoom = handleRoom,
                ),
            ).advice
        }
    }
}

/** Tells the guide where on the canvas to make this [move], if it is one to make there. */
@Composable
internal fun DrawingMoveLandmarks(move: DrawingMove, sprite: Sprite, pan: Offset, zoom: Float) =
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewport = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val geometry = spriteGeometry(viewport, sprite, pan, zoom)
        when (move) {
            is DrawingMove.Drag -> {
                Spot(geometry.position(move.from), Landmark.DrawingMove)
                Spot(geometry.position(move.to), Landmark.StrokeEnd)
            }

            is DrawingMove.Pour -> Spot(geometry.position(move.cell.center), Landmark.DrawingMove)
            is DrawingMove.ZoomIn -> Area(
                geometry.visiblePart(move.area).keptInside(viewport, room = PinchRoom.toPx()),
                Landmark.PinchArea(out = false),
            )

            DrawingMove.ZoomOut -> Area(Rect(Offset.Zero, viewport), Landmark.PinchArea(out = true))
            else -> Unit
        }
    }

private fun SpriteGeometry.visiblePart(area: SpriteBounds) =
    Rect(position(area.left, area.top), position(area.right, area.bottom)).intersect(Rect(Offset.Zero, viewport))

/** Moved just far enough for there to be [room] between its center and the edges of the [viewport]. */
private fun Rect.keptInside(viewport: Size, room: Float): Rect {
    fun inside(center: Float, length: Float) = center.coerceIn(minOf(room, length / 2), maxOf(length - room, length / 2))
    val kept = Offset(inside(center.x, viewport.width), inside(center.y, viewport.height))
    return translate(kept - center)
}

@Composable
private fun Spot(center: Offset, landmark: Landmark) =
    Area(Rect(center, radius = StrokeEndSize.toPx() / 2), landmark)

@Composable
private fun Area(rect: Rect, landmark: Landmark) = Box(
    Modifier
        .absoluteOffset { rect.topLeft.round() }
        .size(with(LocalDensity.current) { rect.size.toDpSize() })
        .landmark(landmark),
)
