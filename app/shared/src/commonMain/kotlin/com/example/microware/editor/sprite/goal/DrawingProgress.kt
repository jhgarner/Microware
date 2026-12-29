package com.example.microware.editor.sprite.goal

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.microware.Palette
import com.example.microware.editor.sprite.Cell
import com.example.microware.editor.sprite.SpriteEditorTool
import com.example.microware.editor.sprite.SpriteGeometry
import com.example.microware.editor.sprite.selection.FloatingSelection
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.SpriteBounds

/** The sprite editor as it is right now, with every [past] sprite that can still be undone to. */
internal data class DrawingState(
    val sprite: Sprite,
    val past: List<Sprite>,
    val tool: SpriteEditorTool,
    val color: Palette,
    val selection: FloatingSelection?,
    val bounds: SpriteBounds,
    val geometry: SpriteGeometry,
    val comfortableCellSize: Float,
    val smallestCellSize: Float,
    val handleRoom: Float,
)

/** The [target] to draw next, and the [move] that gets closer to it. */
internal data class DrawingAdvice(val target: Sprite?, val move: DrawingMove?)

/** How far a drawing has come towards its [goal], and what to do next. */
internal class DrawingProgress(private val goal: DrawingGoal, private val now: DrawingState) {
    val advice: DrawingAdvice get() = DrawingAdvice(target, move)

    private val sprite get() = now.sprite

    private val isRightSize = sprite.width == goal.picture.width && sprite.height == goal.picture.height

    /** The last stage that was reached, even if something else has been drawn over it since. */
    private val reached: Int = goal.stages.indexOf(sprite).takeIf { it >= 0 }
        ?: now.past.maxOfOrNull(goal.stages::indexOf)
        ?: -1

    /** What the sprite should look like next, once it has the right size for it. */
    private val target: Sprite? = goal.stages.getOrNull(reached + 1).takeIf { isRightSize }

    private val move: DrawingMove? = when {
        !isRightSize -> resize()
        target == null -> null
        reached < 0 -> trace(target)
        else -> when (val step = goal.steps[reached]) {
            is DrawingStep.Mirror -> mirror(step, base = goal.stages[reached], target)
            is DrawingStep.Fill -> pour(step, base = goal.stages[reached])
        }
    }

    private fun resize(): DrawingMove = using(SpriteEditorTool.Resize) {
        val size = SpriteBounds.original(goal.picture)
        val bounds = now.bounds
        val stretch = when {
            bounds == size -> return@using DrawingMove.ConfirmSize
            bounds.topLeft != size.topLeft -> DrawingMove.Stretch(bounds.topLeft, size.topLeft, size)
            else -> DrawingMove.Stretch(bounds.bottomRight, size.bottomRight, size)
        }
        if (stretch.isVisible(margin = now.handleRoom)) stretch else DrawingMove.ZoomOut
    }

    /** Corrects wrong pixels first, and then follows the longest straight line that is missing. */
    private fun trace(target: Sprite): DrawingMove = using(SpriteEditorTool.Pen) {
        val (missing, wrong) = sprite.cells()
            .filter { sprite[it] != target[it] }
            .partition { sprite[it] == Palette.Clear }
        val visible = wrong.ifEmpty { missing }.filter { it.center.isVisible() }
        if (visible.isEmpty()) return@using DrawingMove.ZoomOut

        val line = visible.longestLine(target)
        val color = target[line.first]
        val cellSize = now.geometry.cellSize
        when {
            sprite.isFullyTransparent() && cellSize < now.comfortableCellSize ->
                DrawingMove.ZoomIn(visible.bounds())

            // Zooming in on everything that is left could push all of it past the edges.
            cellSize < now.smallestCellSize -> DrawingMove.ZoomIn(listOf(line.first, line.last).bounds())
            color != now.color -> DrawingMove.PickColor(color)
            else -> line
        }
    }

    private fun mirror(step: DrawingStep.Mirror, base: Sprite, target: Sprite): DrawingMove {
        val selection = now.selection
        val isUntouched = sprite == base
        return when {
            selection == null -> if (isUntouched) select(base) else DrawingMove.Undo
            selection.isCopied && selection.reference == base -> selection.reach(target, step)
            !isUntouched -> DrawingMove.Undo
            !selection.isCopied && selection.reference.isFullyTransparent() -> DrawingMove.Copy
            else -> DrawingMove.Deselect
        }
    }

    private fun select(base: Sprite): DrawingMove = using(SpriteEditorTool.Select) {
        DrawingMove.Select(base.cells().filter { base[it] != Palette.Clear }.bounds()).orZoomOut()
    }

    /** Carries the copy over to where it belongs, and flips it there. */
    private fun FloatingSelection.reach(target: Sprite, step: DrawingStep.Mirror): DrawingMove {
        val flipped = step.flip(this)
        val destination = destinationIn(target) ?: flipped.destinationIn(target)
        return when (destination) {
            null -> if (sprite == reference) DrawingMove.Deselect else DrawingMove.Undo
            position -> DrawingMove.Flip(step)
            else -> DrawingMove.Carry(bounds, destination).orZoomOut()
        }
    }

    private fun pour(step: DrawingStep.Fill, base: Sprite): DrawingMove = when {
        sprite != base -> DrawingMove.Undo
        else -> using(SpriteEditorTool.Bucket) {
            when {
                now.color != step.color -> DrawingMove.PickColor(step.color)
                step.cell.center.isVisible() -> DrawingMove.Pour(step.cell)
                else -> DrawingMove.ZoomOut
            }
        }
    }

    /** What to do [next] with this tool, once it has been picked up. */
    private fun using(tool: SpriteEditorTool, next: () -> DrawingMove): DrawingMove =
        if (now.tool == tool) next() else DrawingMove.UseTool(tool)

    private fun DrawingMove.Drag.orZoomOut() = if (isVisible()) this else DrawingMove.ZoomOut

    private fun DrawingMove.Drag.isVisible(margin: Float = 0f) = from.isVisible(margin) && to.isVisible(margin)

    private fun Offset.isVisible(margin: Float = 0f): Boolean {
        val viewport = Rect(Offset.Zero, now.geometry.viewport).deflate(margin)
        return viewport.contains(now.geometry.position(this))
    }
}

/** Where this has to go to turn the sprite into the [target], or null if that takes more than moving it. */
private fun FloatingSelection.destinationIn(target: Sprite): Cell? {
    val added = reference.cells().filter { reference[it] != target[it] }.bounds()
    val content = pixels.cells().filter { pixels[it.row, it.col] != Palette.Clear }.ifEmpty { return null }.bounds()
    return Cell(row = added.top - content.top, col = added.left - content.left)
        .takeIf { copy(position = it).composite() == target }
}

/** The longest straight line through these cells that has a single color in the [target]. */
private fun List<Cell>.longestLine(target: Sprite): DrawingMove.Trace {
    val cells = toSet()
    fun line(start: Cell, direction: Cell) = generateSequence(start) { it + direction }
        .takeWhile { it in cells && target[it] == target[start] }
        .last()

    return flatMap { start -> LineDirections.map { DrawingMove.Trace(start, line(start, it)) } }
        .maxBy { (it.to - it.from).getDistanceSquared() }
}

private val LineDirections = listOf(Cell(0, 1), Cell(1, 0), Cell(1, 1), Cell(1, -1))

private operator fun Cell.plus(other: Cell) = Cell(row + other.row, col + other.col)

private operator fun Sprite.get(cell: Cell): Palette = this[cell.row, cell.col]

private val SpriteBounds.topLeft get() = Offset(left.toFloat(), top.toFloat())
private val SpriteBounds.bottomRight get() = Offset(right.toFloat(), bottom.toFloat())
