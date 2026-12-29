package com.example.microware.editor.sprite

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.editor.sprite.goal.DrawingGoal
import com.example.microware.editor.sprite.goal.DrawingMove
import com.example.microware.editor.sprite.goal.DrawingMoveLandmarks
import com.example.microware.editor.sprite.goal.MistakesCanvas
import com.example.microware.editor.sprite.goal.rememberDrawingAdvice
import com.example.microware.editor.sprite.selection.FloatingSelection
import com.example.microware.editor.sprite.selection.SelectionCanvas
import com.example.microware.editor.sprite.selection.SelectionOptions
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.SpriteBounds
import com.example.microware.game.sprite.scaled
import com.example.microware.game.sprite.tiled
import com.example.microware.game.sprite.transparent
import com.example.microware.guide.Landmark
import com.example.microware.guide.landmark
import com.example.microware.ui.gestures.racing
import com.example.microware.ui.gestures.sequence
import com.example.microware.ui.layout.AlongToolbar
import com.example.microware.ui.layout.WithControls
import com.example.microware.ui.layout.endRoom
import com.example.microware.ui.layout.insets
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min

private const val BackgroundTileSize = 128f

data class Cell(val row: Int, val col: Int)

private fun cellsBetween(start: Cell, end: Cell): List<Cell> {
    val cells = mutableListOf<Cell>()
    var row = start.row
    var col = start.col
    val rowStep = if (row < end.row) 1 else -1
    val colStep = if (col < end.col) 1 else -1
    val rowDistance = -abs(end.row - row)
    val colDistance = abs(end.col - col)
    var error = colDistance + rowDistance

    while (true) {
        cells += Cell(row, col)
        if (row == end.row && col == end.col) {
            break
        }

        val doubledError = 2 * error
        if (doubledError >= rowDistance) {
            error += rowDistance
            col += colStep
        }
        if (doubledError <= colDistance) {
            error += colDistance
            row += rowStep
        }
    }
    return cells
}

/**
 * Edits [sprite] with the chosen [tools]. [resize] is asked to put a resized sprite at a new offset,
 * and answers with the offset it ended up at. An [onionSkin] shows faintly behind the sprite, to
 * draw against. A guide can lead to a [DrawingGoal], which then shows instead.
 */
@Composable
fun EditableCanvas(
    sprite: Sprite,
    commit: (Sprite) -> Unit,
    resize: (sprite: Sprite, offset: Offset) -> Offset,
    modifier: Modifier = Modifier,
    editorKey: Any = Unit,
    spriteOffset: Offset = Offset.Zero,
    onionSkin: Sprite? = null,
    tools: List<SpriteEditorTool> = SpriteEditorTool.entries,
    trailingControls: @Composable () -> Unit = {},
    positionEditor: @Composable () -> Unit,
) {
    var selectedTool by remember(editorKey) { mutableStateOf(tools.first()) }
    var selectedColor by remember(editorKey) { mutableStateOf(Palette.Navy) }
    var brush by remember(editorKey) { mutableStateOf(PixelBrush()) }
    val boundsState = remember(editorKey) { mutableStateOf(SpriteBounds.original(sprite)) }
    val panState = remember(editorKey) { mutableStateOf(Offset.Zero) }
    val zoomState = remember(editorKey) { mutableStateOf(1f) }
    val viewportSizeState = remember(editorKey) { mutableStateOf(IntSize.Zero) }
    val draft = remember(editorKey) { MutableSpriteDraft(sprite) }
    val history = remember(editorKey) { SpriteEditHistory(sprite) }
    val selectionState = remember(editorKey) { mutableStateOf<FloatingSelection?>(null) }
    LaunchedEffect(editorKey, sprite) {
        history.synchronize(sprite)
        draft.synchronize(sprite)
        if (selectionState.value?.composite() != sprite) selectionState.value = null
    }
    val advice by rememberDrawingAdvice(
        sprite = sprite,
        history = history,
        tool = { selectedTool },
        color = { selectedColor },
        selectionState = selectionState,
        boundsState = boundsState,
        panState = panState,
        zoomState = zoomState,
        viewportSizeState = viewportSizeState,
    )
    val move = advice?.move
    val recordAndCommit = { edited: Sprite ->
        if (history.record(edited)) commit(edited)
    }

    fun show(changed: Sprite) {
        draft.synchronize(changed)
        boundsState.value = SpriteBounds.original(changed)
    }

    /** Returns how far the sprite really moved, which is less than [shift] at the world's edges. */
    fun applyResize(resized: Sprite, bounds: SpriteBounds, shift: Offset): Offset {
        rebaseViewportForResize(
            sprite = draft.toSprite(),
            bounds = bounds,
            viewportSize = viewportSizeState.value,
            panState = panState,
            zoomState = zoomState,
        )
        val newOffset = resize(resized, spriteOffset + shift)
        show(resized)
        return newOffset - spriteOffset
    }

    fun applyChange(change: SpriteEditChange) {
        if (change.resize != null) {
            applyResize(change.sprite, change.resize.bounds, change.resize.shift)
        } else {
            commit(change.sprite)
            show(change.sprite)
        }
    }

    WithControls(
        modifier = modifier.fillMaxSize().padding(insets.asPadding()),
        main = {
            if (selectedTool == SpriteEditorTool.Position) {
                positionEditor()
            } else {
                Content(
                    selectedTool = selectedTool,
                    selectedColor = selectedColor,
                    brush = brush,
                    sprite = sprite,
                    onionSkin = onionSkin,
                    target = advice?.target,
                    move = move,
                    draft = draft,
                    boundsState = boundsState,
                    panState = panState,
                    zoomState = zoomState,
                    viewportSizeState = viewportSizeState,
                    selectionState = selectionState,
                    commit = recordAndCommit,
                )
            }
        },
    ) {
        when (selectedTool) {
            SpriteEditorTool.Pen, SpriteEditorTool.Bucket -> AlongToolbar(Modifier.fillBreadth().landmark(Landmark.DrawingOptions)) {
                val screenEdges = insets.endRoom()
                if (selectedTool == SpriteEditorTool.Pen) {
                    BrushOptions(brush) { brush = it }
                }
                SpriteColorPicker(
                    selectedColor = selectedColor,
                    onSelectColor = { selectedColor = it },
                    modifier = Modifier.weight(1f),
                    bleed = when (selectedTool) {
                        SpriteEditorTool.Pen -> screenEdges.copy(start = 0.dp)
                        else -> screenEdges
                    },
                    suggestedColor = (move as? DrawingMove.PickColor)?.color,
                )
            }

            SpriteEditorTool.Select -> SelectionOptions(
                selection = selectionState.value,
                onDeselect = { selectionState.value = null },
                onChange = { changed ->
                    selectionState.value = changed
                    recordAndCommit(changed.composite())
                },
                suggestedMove = move,
            )

            SpriteEditorTool.Resize -> ResizeOptions(
                canReset = boundsState.value != SpriteBounds.original(sprite),
                onReset = { boundsState.value = SpriteBounds.original(sprite) },
                onConfirm = {
                    val bounds = boundsState.value
                    val resized = MutableSpriteDraft(history.current).resize(bounds).toSprite()
                    val shift = applyResize(
                        resized,
                        bounds,
                        shift = Offset(bounds.left.toFloat(), bounds.top.toFloat()),
                    )
                    history.record(resized, SpriteResizeChange(bounds, shift))
                },
                confirmModifier = Modifier.landmark(Landmark.DrawingMove.takeIf { move == DrawingMove.ConfirmSize }),
            )

            SpriteEditorTool.Position -> Unit
        }
        SpriteToolPicker(
            selectedTool = selectedTool,
            onSelectTool = {
                selectedTool = it
                selectionState.value = null
            },
            tools = tools,
            suggestedTool = (move as? DrawingMove.UseTool)?.tool,
        )
        AlongToolbar(Modifier.fillBreadth()) {
            Box(Modifier.landmark(Landmark.DrawingHistory)) {
                SpriteHistoryControls(
                    canUndo = history.canUndo,
                    canRedo = history.canRedo,
                    onUndo = { applyChange(history.undo()) },
                    onRedo = { applyChange(history.redo()) },
                    undoModifier = Modifier.landmark(Landmark.DrawingMove.takeIf { move == DrawingMove.Undo }),
                )
            }
            Spacer(Modifier.weight(1f))
            trailingControls()
        }
    }
}

@Composable
private fun Content(
    selectedTool: SpriteEditorTool,
    selectedColor: Palette,
    brush: PixelBrush,
    sprite: Sprite,
    onionSkin: Sprite?,
    target: Sprite?,
    move: DrawingMove?,
    draft: MutableSpriteDraft,
    boundsState: MutableState<SpriteBounds>,
    panState: MutableState<Offset>,
    zoomState: MutableState<Float>,
    viewportSizeState: MutableState<IntSize>,
    selectionState: MutableState<FloatingSelection?>,
    commit: (Sprite) -> Unit,
) {
    val isBlank = sprite.isFullyTransparent()
    val landmark = when (selectedTool) {
        SpriteEditorTool.Select -> Landmark.SelectionCanvas(isBlank)
        SpriteEditorTool.Resize -> Landmark.ResizeCanvas
        else -> Landmark.DrawingCanvas(isBlank)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .landmark(landmark)
            .onSizeChanged { viewportSizeState.value = it },
    ) {
        BackgroundCanvas(
            pan = panState.value,
            zoom = zoomState.value,
            sprite = sprite,
            cropToSprite = selectedTool != SpriteEditorTool.Resize,
        )
        (target ?: onionSkin)?.let {
            OnionSkinCanvas(onionSkin = it, sprite = sprite, pan = panState.value, zoom = zoomState.value)
        }
        when (selectedTool) {
            SpriteEditorTool.Pen, SpriteEditorTool.Bucket -> {
                SpriteCanvas(
                    selectedTool = selectedTool,
                    selectedColor = selectedColor,
                    brush = brush,
                    draft = draft,
                    commit = commit,
                    panState = panState,
                    zoomState = zoomState,
                )
                target?.let { MistakesCanvas(draft, it, pan = panState.value, zoom = zoomState.value) }
            }

            SpriteEditorTool.Select -> SelectionCanvas(
                sprite = sprite,
                selectionState = selectionState,
                panState = panState,
                zoomState = zoomState,
                destination = (move as? DrawingMove.Carry)?.destination,
                commit = commit,
            )

            SpriteEditorTool.Resize -> SpriteResizeCanvas(
                sprite,
                boundsState,
                panState,
                zoomState,
                goal = (move as? DrawingMove.Stretch)?.goal,
            )

            SpriteEditorTool.Position -> Unit
        }
        move?.let { DrawingMoveLandmarks(it, sprite, pan = panState.value, zoom = zoomState.value) }
    }
}

private fun rebaseViewportForResize(
    sprite: Sprite,
    bounds: SpriteBounds,
    viewportSize: IntSize,
    panState: MutableState<Offset>,
    zoomState: MutableState<Float>,
) {
    if (viewportSize == IntSize.Zero) return

    val viewport = Size(viewportSize.width.toFloat(), viewportSize.height.toFloat())
    val oldFittedSize = fittedSpriteSize(viewport, sprite)
    val oldOrigin = Offset(
        (viewport.width - oldFittedSize.width) / 2f,
        (viewport.height - oldFittedSize.height) / 2f,
    ) + panState.value
    val cellSize = oldFittedSize.width / sprite.width * zoomState.value
    val committedOrigin = oldOrigin + Offset(
        bounds.left * cellSize,
        bounds.top * cellSize,
    )

    val newFittedSize = fittedSize(
        containerSize = viewport,
        width = bounds.width,
        height = bounds.height,
    )
    val newBaseCellSize = newFittedSize.width / bounds.width
    zoomState.value = cellSize / newBaseCellSize
    panState.value = committedOrigin - Offset(
        (viewport.width - newFittedSize.width) / 2f,
        (viewport.height - newFittedSize.height) / 2f,
    )
}

internal fun fittedSpriteSize(containerSize: Size, sprite: Sprite): Size {
    return fittedSize(containerSize, sprite.width, sprite.height)
}

internal fun fittedSize(containerSize: Size, width: Int, height: Int): Size {
    val pixelSize = min(
        containerSize.width / width,
        containerSize.height / height,
    )
    return Size(width * pixelSize, height * pixelSize)
}

@Composable
private fun BackgroundCanvas(
    pan: Offset,
    zoom: Float,
    sprite: Sprite,
    cropToSprite: Boolean,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tileScroll")
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = BackgroundTileSize,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "tileScrollOffset",
    )
    val backgroundBrush = remember {
        tiled(scaled(transparent, BackgroundTileSize.toInt(), BackgroundTileSize.toInt()))
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        if (!cropToSprite) {
            translate(-offset, offset) {
                drawRect(
                    brush = backgroundBrush,
                    topLeft = Offset(-BackgroundTileSize, -BackgroundTileSize),
                    size = Size(
                        size.width + BackgroundTileSize * 2f,
                        size.height + BackgroundTileSize * 2f,
                    ),
                )
            }
            return@Canvas
        }

        val spriteSize = fittedSpriteSize(size, sprite)
        val canvasOrigin = Offset(
            (size.width - spriteSize.width) / 2f,
            (size.height - spriteSize.height) / 2f,
        ) + pan
        val left = floor(canvasOrigin.x)
        val top = floor(canvasOrigin.y)
        val right = floor(canvasOrigin.x + spriteSize.width * zoom)
        val bottom = floor(canvasOrigin.y + spriteSize.height * zoom)

        clipRect(left = left, top = top, right = right, bottom = bottom) {
            // Draw in the grid's unscaled coordinate space, then use the grid's
            // exact screen transform. The animation is the only relative motion.
            translate(canvasOrigin.x, canvasOrigin.y) {
                scale(zoom, pivot = Offset.Zero) {
                    translate(-offset, offset) {
                        drawRect(
                            brush = backgroundBrush,
                            // The rect moves by at most one tile, so one tile of
                            // local-space overscan keeps it covered by the clip.
                            topLeft = Offset(
                                -BackgroundTileSize,
                                -BackgroundTileSize,
                            ),
                            size = Size(
                                spriteSize.width + BackgroundTileSize * 2f,
                                spriteSize.height + BackgroundTileSize * 2f,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpriteCanvas(
    selectedTool: SpriteEditorTool,
    selectedColor: Palette,
    brush: PixelBrush,
    draft: MutableSpriteDraft,
    commit: (Sprite) -> Unit,
    panState: MutableState<Offset>,
    zoomState: MutableState<Float>,
) {
    var pan by panState
    var zoom by zoomState
    val commit = rememberUpdatedState(commit)
    val imagePaint = remember {
        Paint().apply { filterQuality = FilterQuality.None }
    }
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(selectedColor, selectedTool, brush) {
                fun paintCells(cells: List<Cell>, visited: MutableSet<Cell> = mutableSetOf()) {
                    val edits = cells.flatMap { brush.cellsAt(it) }.mapNotNull { cell ->
                        if (draft.inBounds(cell.row, cell.col) && visited.add(cell)) {
                            Sprite.Edits.Write(cell.row, cell.col, selectedColor)
                        } else {
                            null
                        }
                    }
                    if (edits.isNotEmpty()) {
                        draft.apply(Sprite.Edits.WriteMany(edits))
                    }
                }

                fun cellAt(position: Offset): Cell {
                    val frame = draft.frame
                    val spriteSize = fittedSize(
                        Size(size.width.toFloat(), size.height.toFloat()),
                        frame.width,
                        frame.height,
                    )
                    val offsetInitial = Offset(
                        (size.width - spriteSize.width) / 2f,
                        (size.height - spriteSize.height) / 2f,
                    )
                    val cellSize = spriteSize.width / frame.width * zoomState.value
                    return Cell(
                        row = floor((position.y - panState.value.y - offsetInitial.y) / cellSize).toInt(),
                        col = floor((position.x - panState.value.x - offsetInitial.x) / cellSize).toInt(),
                    )
                }

                racing {
                    if (selectedTool == SpriteEditorTool.Pen) sequence {
                        val cell = cellAt(expectTap().position)
                        paintCells(listOf(cell))
                        commit.value(draft.toSprite())
                    }
                    if (selectedTool == SpriteEditorTool.Bucket) sequence {
                        val cell = cellAt(expectTap().position)
                        if (draft.fill(cell.row, cell.col, selectedColor)) {
                            commit.value(draft.toSprite())
                        }
                    }
                    if (selectedTool == SpriteEditorTool.Pen) sequence {
                        val visited = mutableSetOf<Cell>()
                        var previousCell: Cell? = null
                        followStroke(expectDown()) { change ->
                            change.consume()
                            val currentCell = cellAt(change.position)
                            paintCells(cellsBetween(previousCell ?: currentCell, currentCell), visited)
                            previousCell = currentCell
                        }
                        commit.value(draft.toSprite())
                    }
                    sequence {
                        val viewport = Size(size.width.toFloat(), size.height.toFloat())
                        val frame = draft.frame
                        val spriteOrigin = spriteGeometry(viewport, frame.width, frame.height).origin
                        followPinchZoom(panState, zoomState, spriteOrigin)
                    }
                }
            },
    ) {
        // Use exact (non-floored) cell size for math, then snap edges to pixels.
        // This avoids banding/gaps from flooring the cell size and from
        // fractional pan offsets. Each cell's edges are computed as
        // floor(col * exactCellSize + pan) so adjacent cells share an edge.
        val frame = draft.frame
        val spriteSize = fittedSize(size, frame.width, frame.height)
        val offsetInitial = Offset(
            (size.width - spriteSize.width) / 2f,
            (size.height - spriteSize.height) / 2f,
        )
        val exactCellSize = spriteSize.width / frame.width * zoom

        val left = floor(offsetInitial.x + pan.x)
        val top = floor(offsetInitial.y + pan.y)
        val right = floor(offsetInitial.x + pan.x + frame.width * exactCellSize)
        val bottom = floor(offsetInitial.y + pan.y + frame.height * exactCellSize)
        drawIntoCanvas { canvas ->
            canvas.drawImageRect(
                image = frame.bitmap,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(frame.width, frame.height),
                dstOffset = IntOffset(
                    left.toInt(),
                    top.toInt(),
                ),
                dstSize = IntSize(
                    (right - left).toInt().coerceAtLeast(1),
                    (bottom - top).toInt().coerceAtLeast(1),
                ),
                paint = imagePaint,
            )
        }
    }
}
