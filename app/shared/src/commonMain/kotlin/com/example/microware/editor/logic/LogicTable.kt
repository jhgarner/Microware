package com.example.microware.editor.logic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.editor.logic.circuit.ActionCasing
import com.example.microware.editor.logic.circuit.Flow
import com.example.microware.editor.logic.circuit.SideAntenna
import com.example.microware.editor.logic.circuit.TriggerCasing
import com.example.microware.editor.logic.circuit.chip
import com.example.microware.editor.logic.circuit.chipFootprint
import com.example.microware.editor.logic.circuit.circuitBoard
import com.example.microware.editor.logic.circuit.wiredTogether
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
import com.example.microware.game.model.Logic
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Parameter
import com.example.microware.game.model.Selector
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.ui.components.Grid
import com.example.microware.ui.components.ItemLook
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.Offer
import com.example.microware.ui.icons.LogicTagRow
import com.example.microware.ui.icons.drawAction
import com.example.microware.ui.icons.drawNumberIcon
import com.example.microware.ui.icons.drawParameter
import com.example.microware.ui.icons.drawTrigger
import com.example.microware.util.Id

internal object LogicListDragSource
internal object LogicTrashDragSource

private val LogicCardHeight = 60.dp
private val SmallChipHeight = 46.dp
private val LoneTagSize = 24.dp
private val GroupedTagSize = 14.dp

internal val LogicLook = ItemLook<Logic>(
    size = { maxWidth -> DpSize(width = maxWidth - 16.dp, height = LogicCardHeight) },
    preview = { LogicCard(it, Modifier.fillMaxSize()) },
)

@Composable
internal fun BoxWithConstraintsScope.LogicTable(
    items: List<Logic>,
    dragController: DragController<Logic>,
    sourceId: Any,
    onMove: (Id, Int) -> Unit = { _, _ -> },
    onDrop: (Offer<Logic>, Int) -> Unit = { _, _ -> },
    showsGhost: Boolean = false,
) {
    Grid(
        items = items,
        itemSize = LogicLook.size(maxWidth),
        dragSource = dragController,
        dragTarget = dragController,
        sourceId = sourceId,
        onMove = onMove,
        onDrop = onDrop,
        showsGhost = showsGhost,
        preview = LogicLook.preview,
    )
}

/** [logic] as a small circuit board, wired from its trigger to one action after another. */
@Composable
internal fun LogicCard(
    logic: Logic,
    modifier: Modifier = Modifier.height(LogicCardHeight),
) {
    Row(
        modifier = modifier
            .circuitBoard()
            .semantics { contentDescription = "Drag logic item" }
            .wrapContentWidth(Alignment.Start, unbounded = true)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SideAntenna()
        WiredChips(logic)
    }
}

@Composable
private fun WiredChips(logic: Logic) = Row(
    modifier = Modifier.wiredTogether(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    SmallTriggerChip(logic.trigger)
    logic.actions.forEach { action ->
        SmallChip(ActionCasing) {
            Canvas(Modifier.size(28.dp).padding(1.dp)) { drawAction(action) }
            ActionSelectors(action, logic.trigger)
        }
    }
    if (logic.actions.isEmpty()) Box(Modifier.size(SmallChipHeight).chipFootprint(Flow.Across))
}

@Composable
internal fun SmallTriggerChip(trigger: Trigger) = SmallChip(TriggerCasing) {
    Canvas(Modifier.size(28.dp).padding(1.dp)) { drawTrigger(trigger) }
    TriggerTargets(trigger)
}

@Composable
private fun SmallChip(casing: Palette, content: @Composable RowScope.() -> Unit) = Row(
    modifier = Modifier.height(SmallChipHeight).chip(casing, Flow.Across).padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    content = content,
)

@Composable
private fun ActionSelectors(action: Action, trigger: Trigger) = when (action) {
    is Action.Move -> LoneSelector(action.mover, trigger)
    is Action.MoveTo -> MoverAndTarget(action.mover, action.target, trigger)
    is Action.MoveWithin -> MoverAndTarget(action.mover, action.target, trigger)
    Action.Win, Action.Lose -> Unit
}

@Composable
private fun TriggerTargets(trigger: Trigger) = when (trigger) {
    Trigger.Start -> Unit
    is Trigger.Press -> LoneTags(trigger.target)
    is Trigger.Release -> LoneTags(trigger.target)
    is Trigger.Contact -> Column(horizontalAlignment = Alignment.End) {
        Row {
            if (trigger.firstTargetCount > 1) TargetCount(trigger.firstTargetCount)
            Tags(trigger.firstTarget, GroupedTagSize)
        }
        Tags(trigger.secondTarget, GroupedTagSize)
    }
}

@Composable
private fun TargetCount(count: Int) {
    val textMeasurer = rememberTextMeasurer()
    Canvas(Modifier.size(GroupedTagSize)) { drawNumberIcon(count, textMeasurer) }
}

@Composable
private fun MoverAndTarget(mover: Selector, target: Selector, trigger: Trigger) {
    Column {
        GroupedSelector(mover, trigger)
        GroupedSelector(target, trigger)
    }
}

@Composable
private fun LoneSelector(selector: Selector, trigger: Trigger) = when (selector) {
    is TagFilter -> LoneTags(selector)
    is Parameter -> ParameterIcon(selector, trigger, LoneTagSize)
}

@Composable
private fun GroupedSelector(selector: Selector, trigger: Trigger) = when (selector) {
    is TagFilter -> Tags(selector, GroupedTagSize)
    is Parameter -> ParameterIcon(selector, trigger, GroupedTagSize)
}

@Composable
private fun LoneTags(filter: TagFilter) =
    Tags(filter, if (filter.tags.size > 1) GroupedTagSize else LoneTagSize)

@Composable
private fun Tags(filter: TagFilter, tagSize: Dp) =
    if (filter.isEmpty) EmptyLogicTags(Modifier.size(tagSize)) else LogicTagRow(filter.tags, tagSize)

@Composable
private fun ParameterIcon(parameter: Parameter, trigger: Trigger, size: Dp) =
    Canvas(Modifier.size(size)) { drawParameter(parameter, trigger) }

@Preview
@Composable
fun PreviewCard() {
    LogicCard(
        logic = Logic(
            trigger = Trigger.Start,
            actions = listOf(
                Action.MoveTo(
                    mover = TagFilter(LogicTag(2)),
                    target = TagFilter(LogicTag(2)),
                    speed = null,
                ),
                Action.Move(
                    mover = TagFilter(LogicTag(2)),
                    target = Direction.N,
                    speed = 20,
                ),
            ),
        ),
    )
}

@Preview
@Composable
fun PreviewMultiTagCard() {
    val tags = listOf(3, 20, 37, 54, 11).map(::LogicTag)
    LogicCard(
        logic = Logic(
            trigger = Trigger.Press(TagFilter(tags.take(3).toSet())),
            actions = listOf(
                Action.MoveTo(
                    mover = TagFilter(tags.take(2).toSet()),
                    target = TagFilter(tags.toSet()),
                    speed = null,
                ),
                Action.Move(
                    mover = TagFilter(tags.take(4).toSet()),
                    target = Direction.N,
                    speed = 20,
                ),
            ),
        ),
    )
}

@Preview
@Composable
fun PreviewParameterCard() {
    LogicCard(
        logic = Logic(
            trigger = Trigger.Collision(
                firstTarget = TagFilter(LogicTag(2)),
                secondTarget = TagFilter(LogicTag(9)),
                firstTargetCount = 2,
            ),
            actions = listOf(
                Action.MoveTo(
                    mover = Parameter.RandomFirstTarget,
                    target = TagFilter(LogicTag(2)),
                    speed = null,
                ),
                Action.Move(
                    mover = Parameter.SecondTarget,
                    target = Direction.N,
                    speed = 20,
                ),
            ),
        ),
    )
}

@Preview
@Composable
fun PreviewEmptyTagsCard() {
    LogicCard(
        logic = Logic(
            trigger = Trigger.Collision(TagFilter.Empty, TagFilter(LogicTag(9))),
            actions = listOf(
                Action.MoveTo(mover = TagFilter.Empty, target = TagFilter.Empty, speed = null),
                Action.Move(mover = TagFilter.Empty, target = Direction.N, speed = 20),
            ),
        ),
    )
}
