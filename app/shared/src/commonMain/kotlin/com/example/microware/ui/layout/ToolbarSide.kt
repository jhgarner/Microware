package com.example.microware.ui.layout

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerScope
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import kotlin.math.abs

/**
 * The side of the screen the toolbar runs along: the bottom of a tall screen, or the right of a
 * wide one. Headers sit on the [opposite] side, so content lies between them and the toolbar.
 */
enum class ToolbarSide(val own: WindowInsetsSides, val opposite: WindowInsetsSides) {
    Bottom(own = WindowInsetsSides.Bottom, opposite = WindowInsetsSides.Top),
    Right(own = WindowInsetsSides.Right, opposite = WindowInsetsSides.Left);

    companion object {
        fun of(width: Dp, height: Dp) = if (width > height) Right else Bottom
    }
}

val LocalToolbarSide = compositionLocalOf { ToolbarSide.Bottom }

/** The scope of a stack that turns with the toolbar, offering what Row and Column have in common. */
interface StackScope {
    fun Modifier.weight(weight: Float, fill: Boolean = true): Modifier

    /** Fills the stack's breadth: its width when stacking down, or its height when stacking across. */
    fun Modifier.fillBreadth(): Modifier

    /** Sizes across the stack: the width when stacking down, or the height when stacking across. */
    fun Modifier.breadth(size: Dp): Modifier
}

/** Stacks [content] toward the toolbar: down to one at the bottom, or across to one at the right. */
@Composable
fun TowardToolbar(
    modifier: Modifier = Modifier,
    arrangement: Arrangement.HorizontalOrVertical = Arrangement.spacedBy(0.dp),
    content: @Composable StackScope.() -> Unit,
) = when (LocalToolbarSide.current) {
    ToolbarSide.Bottom -> DownStack(modifier, arrangement, content)
    ToolbarSide.Right -> AcrossStack(modifier, arrangement, content)
}

/** Stacks [content] in the direction the toolbar runs: across for one at the bottom, or down for one at the right. */
@Composable
fun AlongToolbar(
    modifier: Modifier = Modifier,
    arrangement: Arrangement.HorizontalOrVertical = Arrangement.spacedBy(0.dp),
    content: @Composable StackScope.() -> Unit,
) = when (LocalToolbarSide.current) {
    ToolbarSide.Bottom -> AcrossStack(modifier, arrangement, content)
    ToolbarSide.Right -> DownStack(modifier, arrangement, content)
}

@Composable
private fun DownStack(
    modifier: Modifier,
    arrangement: Arrangement.HorizontalOrVertical,
    content: @Composable StackScope.() -> Unit,
) = Column(modifier, arrangement, Alignment.CenterHorizontally) { ColumnStack(this).content() }

@Composable
private fun AcrossStack(
    modifier: Modifier,
    arrangement: Arrangement.HorizontalOrVertical,
    content: @Composable StackScope.() -> Unit,
) = Row(modifier, arrangement, Alignment.CenterVertically) { RowStack(this).content() }

private class ColumnStack(private val column: ColumnScope) : StackScope {
    override fun Modifier.weight(weight: Float, fill: Boolean) = with(column) { weight(weight, fill) }
    override fun Modifier.fillBreadth() = fillMaxWidth()
    override fun Modifier.breadth(size: Dp) = width(size)
}

private class RowStack(private val row: RowScope) : StackScope {
    override fun Modifier.weight(weight: Float, fill: Boolean) = with(row) { weight(weight, fill) }
    override fun Modifier.fillBreadth() = fillMaxHeight()
    override fun Modifier.breadth(size: Dp) = height(size)
}

/**
 * [main] with its [controls] on the toolbar's side of it, taking only the room they need. The
 * controls are bars stacked toward the toolbar, so each bar should run [AlongToolbar]: rows
 * beneath [main] on a tall screen, or columns beside it on a wide one.
 */
@Composable
fun WithControls(
    modifier: Modifier = Modifier,
    main: @Composable BoxScope.() -> Unit,
    controls: @Composable StackScope.() -> Unit,
) = TowardToolbar(modifier) {
    Box(Modifier.weight(1f).fillBreadth(), content = main)
    TowardToolbar(content = controls)
}

/** The room [WithControls] leaves its main content in this size, once controls [thickness] deep are beside it. */
@Composable
fun DpSize.besideControls(thickness: Dp): DpSize = when (LocalToolbarSide.current) {
    ToolbarSide.Bottom -> copy(height = height - thickness)
    ToolbarSide.Right -> copy(width = width - thickness)
}

/** Room at the two ends of something running [AlongToolbar]. */
data class EndRoom(val start: Dp = 0.dp, val end: Dp = 0.dp)

/** The screen's insets at the ends of the toolbar. */
@Composable
fun Insets.endRoom(): EndRoom = when (LocalToolbarSide.current) {
    ToolbarSide.Bottom -> EndRoom(leftDp(), rightDp())
    ToolbarSide.Right -> EndRoom(topDp(), bottomDp())
}

@Composable
fun Modifier.paddingAlongToolbar(room: EndRoom): Modifier = when (LocalToolbarSide.current) {
    ToolbarSide.Bottom -> padding(start = room.start, end = room.end)
    ToolbarSide.Right -> padding(top = room.start, bottom = room.end)
}

/** Stretches past both ends into the [room] there, without taking up any more space in the layout. */
@Composable
fun Modifier.bleedAlongToolbar(room: EndRoom): Modifier {
    val side = LocalToolbarSide.current
    return layout { measurable, constraints ->
        val start = room.start.roundToPx()
        val bleed = start + room.end.roundToPx()
        when (side) {
            ToolbarSide.Bottom -> {
                val placeable = measurable.measure(constraints.offset(horizontal = bleed))
                layout(placeable.width - bleed, placeable.height) { placeable.place(-start, 0) }
            }

            ToolbarSide.Right -> {
                val placeable = measurable.measure(constraints.offset(vertical = bleed))
                layout(placeable.width, placeable.height - bleed) { placeable.place(0, -start) }
            }
        }
    }
}

/** The room there is [AlongToolbar]. */
val BoxWithConstraintsScope.lengthAlongToolbar: Dp
    @Composable get() = when (LocalToolbarSide.current) {
        ToolbarSide.Bottom -> maxWidth
        ToolbarSide.Right -> maxHeight
    }

/** Scrolls content laid out [AlongToolbar] the way it runs. */
@Composable
fun Modifier.scrollAlongToolbar(state: ScrollState): Modifier = when (LocalToolbarSide.current) {
    ToolbarSide.Bottom -> horizontalScroll(state)
    ToolbarSide.Right -> verticalScroll(state)
}

/**
 * [body] with its [header] on the side across from the toolbar: above it on a tall screen, or to
 * its left on a wide one. The header runs along the toolbar and keeps clear of the screen's edges,
 * so the body's insets leave out the side the header covers.
 */
@Composable
fun WithHeader(
    modifier: Modifier = Modifier,
    headerModifier: Modifier = Modifier,
    header: @Composable StackScope.() -> Unit,
    body: @Composable BoxScope.() -> Unit,
) {
    val side = LocalToolbarSide.current
    TowardToolbar(modifier) {
        AlongToolbar(
            modifier = headerModifier.fillBreadth().padding(insets.except(side.own).asPadding()),
            content = header,
        )
        CompositionLocalProvider(LocalInsets provides insets.except(side.opposite)) {
            Box(Modifier.weight(1f).fillBreadth(), content = body)
        }
    }
}

/** How far [page] of a [PagerAlongToolbar] has slid from the middle, or null while it is out of sight. */
fun PagerState.slideOf(page: Int, side: ToolbarSide): Offset? {
    val pagesAway = getOffsetDistanceInPages(page)
    if (abs(pagesAway) >= 1f) return null
    val distance = pagesAway * layoutInfo.pageSize
    return when (side) {
        ToolbarSide.Bottom -> Offset(distance, 0f)
        ToolbarSide.Right -> Offset(0f, distance)
    }
}

/** Pages that slide the way the toolbar runs, so they follow tabs laid out [AlongToolbar]. */
@Composable
fun PagerAlongToolbar(
    state: PagerState,
    modifier: Modifier = Modifier,
    userScrollEnabled: Boolean = true,
    pageContent: @Composable PagerScope.(page: Int) -> Unit,
) = when (LocalToolbarSide.current) {
    ToolbarSide.Bottom -> HorizontalPager(
        state = state,
        modifier = modifier,
        userScrollEnabled = userScrollEnabled,
        pageContent = pageContent,
    )

    ToolbarSide.Right -> VerticalPager(
        state = state,
        modifier = modifier,
        userScrollEnabled = userScrollEnabled,
        pageContent = pageContent,
    )
}
