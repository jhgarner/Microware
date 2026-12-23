package com.example.microware.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.example.microware.guide.Landmark
import com.example.microware.guide.landmark
import com.example.microware.ui.gestures.DragSource
import com.example.microware.ui.gestures.DragTarget
import com.example.microware.ui.gestures.Offer
import com.example.microware.ui.gestures.dragSource
import com.example.microware.ui.gestures.dropTarget
import com.example.microware.ui.gestures.followPointer
import com.example.microware.ui.layout.AlongToolbar
import com.example.microware.ui.layout.WithControls
import com.example.microware.ui.layout.besideControls
import com.example.microware.util.Id
import com.example.microware.util.Identifiable
import com.example.microware.util.runMaybe

private val GridNavigationHeight = 56.dp

private data class GridDragSource(
    val sourceId: Any,
    val index: Int,
)

private data class GridDropTarget(val sourceId: Any)

internal fun Offer<*>.originatesFromGrid(sourceId: Any): Boolean =
    (from as? GridDragSource)?.sourceId == sourceId

@Composable
fun <T : Identifiable<T>> Grid(
    items: List<T>,
    itemSize: DpSize,
    dragSource: DragSource<T>,
    dragTarget: DragTarget<T>,
    onMove: (Id, Int) -> Unit,
    sourceId: Any = Unit,
    onDrop: (Offer<T>, Int) -> Unit = { _, _ -> },
    showsGhost: Boolean = false,
    ghostAlpha: Float = 1f,
    preview: @Composable (T) -> Unit,
) {
    val gridDropTarget = remember(sourceId) { GridDropTarget(sourceId) }
    val cellBounds = remember { mutableStateMapOf<Int, Rect>() }
    val cellOffsets = remember { mutableStateMapOf<Int, Offset>() }
    var gridBounds by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var currentPage by remember(sourceId) { mutableIntStateOf(0) }
    var previousButtonBounds by remember { mutableStateOf<Rect?>(null) }
    var nextButtonBounds by remember { mutableStateOf<Rect?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val room = DpSize(maxWidth, maxHeight).besideControls(GridNavigationHeight)
        val cellSize = itemSize.shrunkToFit(DpSize(room.width - 16.dp, room.height - 16.dp))
        val columns = ((room.width + 8.dp) / (cellSize.width + 24.dp))
            .toInt()
            .coerceAtLeast(1)
        val rows = (room.height / (cellSize.height + 16.dp))
            .toInt()
            .coerceAtLeast(1)
        val pageCapacity = columns * rows
        val pageCount = ((items.size + pageCapacity - 1) / pageCapacity).coerceAtLeast(1)
        val page = currentPage.coerceIn(0, pageCount - 1)
        val pageStart = page * pageCapacity
        val visibleItems = items.drop(pageStart).take(pageCapacity)
        val cells = (0 until pageCapacity).mapNotNull { cellBounds[it] }
        val canGoToPreviousPage = page > 0
        val canGoToNextPage = page < pageCount - 1
        val offer = dragTarget.offer
        val offerPointer = offer?.pointer
        val isOverPreviousButton = offerPointer != null &&
                previousButtonBounds?.contains(offerPointer) == true
        val isOverNextButton = offerPointer != null &&
                nextButtonBounds?.contains(offerPointer) == true
        val hoveredDirection = when {
            isOverPreviousButton && canGoToPreviousPage -> GridPageDirection.Previous
            isOverNextButton && canGoToNextPage -> GridPageDirection.Next
            else -> null
        }
        val isOverNavigation = isOverPreviousButton || isOverNextButton
        val navigationProgress = remember(sourceId) { Animatable(0f) }
        val isHoveringGrid = dragTarget.hoveredDropTarget?.to == gridDropTarget && !isOverNavigation
        val gap = offer
            ?.takeIf { isHoveringGrid && !it.originatesFromGrid(sourceId) }
            ?.let { nearestGridSlot(cells.take(visibleItems.size + 1), it.pointer) }
        val slots = visibleItems.withIndex()
            .toMutableList<IndexedValue<T>?>()
            .apply { gap?.let { add(it, null) } }
            .take(pageCapacity)
        val reorderingCell = offer
            ?.takeIf { isHoveringGrid && it.originatesFromGrid(sourceId) }
            ?.let { dragged -> slots.indexOfFirst { it?.value?.id == dragged.item.id } }
            ?.takeIf { it >= 0 }
        val dropCell = gap ?: reorderingCell

        LaunchedEffect(pageCount) {
            currentPage = page
        }

        LaunchedEffect(hoveredDirection, offer?.item?.id, pageCount) {
            navigationProgress.snapTo(0f)
            val direction = hoveredDirection ?: return@LaunchedEffect

            while (true) {
                navigationProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1_000),
                )
                val nextPage = currentPage + direction.pageDelta
                if (nextPage !in 0 until pageCount) break

                currentPage = nextPage
                navigationProgress.snapTo(0f)
            }

            navigationProgress.snapTo(0f)
        }

        LaunchedEffect(
            offer?.item?.id,
            offer?.pointer,
            offer?.from,
            dragTarget.hoveredDropTarget?.to,
            items,
            cells,
            pageStart,
            isOverNavigation,
            gridDropTarget,
        ) {
            val draggedItem = offer?.item ?: return@LaunchedEffect
            val from = offer.from as? GridDragSource ?: return@LaunchedEffect
            if (from.sourceId != sourceId || isOverNavigation) return@LaunchedEffect

            val targetIndex = if (isHoveringGrid) {
                nearestGridSlot(cells.take(visibleItems.size), offer.pointer)?.let(pageStart::plus)
                    ?: return@LaunchedEffect
            } else {
                from.index
            }
            onMove(draggedItem.id, targetIndex)
        }

        WithControls(
            modifier = Modifier.fillMaxSize(),
            main = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .dropTarget(
                            dragController = dragTarget,
                            to = gridDropTarget,
                            onGiven = { newOffer ->
                                if (!newOffer.originatesFromGrid(sourceId)) {
                                    onDrop(newOffer, pageStart + (gap ?: visibleItems.size))
                                }
                            },
                        )
                        .onGloballyPositioned { gridBounds = it },
                ) {
                    val occupiedCells = slots.withIndex().mapNotNull { (cell, slot) -> slot?.let { cell to it.value } }
                    for ((cell, item) in occupiedCells) {
                        key(item.id) {
                            cellOffsets[cell]?.let { offset ->
                                val animatedOffset = animateIntOffsetAsState(
                                    offset.round(),
                                    animationSpec = tween(durationMillis = 180),
                                )
                                GridItem(
                                    item = item,
                                    offer = offer,
                                    sourceId = sourceId,
                                    modifier = Modifier.size(cellSize)
                                        .offset { animatedOffset.value },
                                    preview = preview,
                                )
                            }
                        }
                    }

                    Column {
                        List(pageCapacity) { cell -> cell to slots.getOrNull(cell) }
                            .chunked(columns)
                            .forEach { row ->
                                Row(
                                    modifier = Modifier.height(cellSize.height + 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    row.forEach { (cell, slot) ->
                                        Box(
                                            modifier = Modifier.padding(8.dp)
                                                .size(cellSize)
                                                .onGloballyPositioned { layout ->
                                                    cellBounds[cell] = layout.boundsInWindow()
                                                    gridBounds?.let { root ->
                                                        cellOffsets[cell] = root.windowToLocal(layout.positionInWindow())
                                                    }
                                                }
                                                .then(if (cell == dropCell) Modifier.dropCellOutline() else Modifier)
                                                .runMaybe(slot) { (index, item) ->
                                                    this.dragSource(dragSource, GridDragSource(sourceId, pageStart + index), item)
                                                        .suggestDrag()
                                                        .landmark(Landmark.Item(item.id))
                                                },
                                        )
                                    }
                                }
                            }
                    }

                    EmptyDesert(visible = items.isEmpty())

                    if (offer != null && showsGhost) {
                        val leftBehind = visibleItems.none { it.id == offer.item.id }
                        GridCell(
                            Modifier.followPointer(offer)
                                .size(cellSize)
                                .alpha(ghostAlpha)
                                .landmark(Landmark.Item(offer.item.id).takeIf { leftBehind }),
                        ) {
                            preview(offer.item)
                        }
                    }
                }
            },
        ) {
            AlongToolbar(Modifier.fillBreadth()) {
                GridNavigationButton(
                    direction = GridPageDirection.Previous,
                    enabled = canGoToPreviousPage,
                    progress = if (hoveredDirection == GridPageDirection.Previous) {
                        navigationProgress.value
                    } else {
                        0f
                    },
                    onClick = { currentPage = page - 1 },
                    modifier = Modifier.weight(1f)
                        .breadth(GridNavigationHeight)
                        .onGloballyPositioned { previousButtonBounds = it.boundsInWindow() }
                        .landmark(Landmark.PageButton(GridPageDirection.Previous).takeIf { canGoToPreviousPage }),
                )
                GridNavigationButton(
                    direction = GridPageDirection.Next,
                    enabled = canGoToNextPage,
                    progress = if (hoveredDirection == GridPageDirection.Next) {
                        navigationProgress.value
                    } else {
                        0f
                    },
                    onClick = { currentPage = page + 1 },
                    modifier = Modifier.weight(1f)
                        .breadth(GridNavigationHeight)
                        .onGloballyPositioned { nextButtonBounds = it.boundsInWindow() }
                        .landmark(Landmark.PageButton(GridPageDirection.Next).takeIf { canGoToNextPage }),
                )
            }
        }
    }
}

@Composable
private fun <T : Identifiable<T>> GridItem(
    item: T,
    offer: Offer<T>?,
    sourceId: Any,
    modifier: Modifier,
    preview: @Composable (T) -> Unit,
) {
    val isDraggedItem = offer?.let {
        it.item.id == item.id && it.originatesFromGrid(sourceId)
    } == true
    GridCell(modifier.alpha(if (isDraggedItem) 0f else 1f)) { preview(item) }
}

/** This size, scaled down to fit within [room] if it doesn't already. */
private fun DpSize.shrunkToFit(room: DpSize): DpSize =
    this * minOf(1f, room.width / width, room.height / height)

private fun nearestGridSlot(
    slotBounds: List<Rect>,
    pointer: Offset,
): Int? = slotBounds.indices.minByOrNull { index ->
    val center = slotBounds[index].center
    val dx = center.x - pointer.x
    val dy = center.y - pointer.y
    dx * dx + dy * dy
}
