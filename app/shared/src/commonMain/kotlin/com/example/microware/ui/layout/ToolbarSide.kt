package com.example.microware.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerScope
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
}

private class RowStack(private val row: RowScope) : StackScope {
    override fun Modifier.weight(weight: Float, fill: Boolean) = with(row) { weight(weight, fill) }
    override fun Modifier.fillBreadth() = fillMaxHeight()
}

/**
 * [main] with its [controls] on the toolbar's side of it: beneath it on a tall screen, taking only
 * the height they need, or beside it on a wide one, taking half the width.
 */
@Composable
fun WithControls(
    modifier: Modifier = Modifier,
    main: @Composable BoxScope.() -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
) = when (LocalToolbarSide.current) {
    ToolbarSide.Bottom -> Column(modifier) {
        Box(Modifier.fillMaxWidth().weight(1f), content = main)
        controls()
    }

    ToolbarSide.Right -> Row(modifier) {
        Box(Modifier.fillMaxHeight().weight(1f), content = main)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center, content = controls)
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
