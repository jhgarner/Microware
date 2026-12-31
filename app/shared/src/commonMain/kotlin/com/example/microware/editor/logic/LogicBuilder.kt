package com.example.microware.editor.logic

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.example.microware.editor.logic.circuit.Flow
import com.example.microware.editor.logic.circuit.Wire
import com.example.microware.editor.logic.debug.DebugButton
import com.example.microware.editor.logic.circuit.chipFootprint
import com.example.microware.game.events.LogicEvent
import com.example.microware.game.model.Action
import com.example.microware.game.model.Logic
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Parameter
import com.example.microware.game.model.Selector
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.game.model.parameters
import com.example.microware.guide.Landmark
import com.example.microware.guide.LocalGuide
import com.example.microware.ui.layout.insets

private val CompactButtonSize = 48.dp
private val LargeButtonSpacing = 8.dp
private val TriggerChipFrame = DpSize(width = 12.dp, height = 52.dp)

/**
 * Edits [logic]. While there is none yet, choosing a trigger is all there is to do, which hands
 * the trigger to [create]. If it can be debugged, [onDebug] gets where in the window the button
 * for that was.
 */
@Composable
internal fun LogicBuilder(
    logic: Logic?,
    usedTags: Set<LogicTag>,
    create: (Trigger) -> Unit,
    update: (LogicEvent) -> Unit,
    onDebug: ((Offset) -> Unit)? = null,
) = BoxWithConstraints(
    modifier = Modifier
        .fillMaxSize()
        .padding(start = 12.dp, top = 8.dp, end = 12.dp),
) {
    val compactness by animateFloatAsState(if (logic == null) 0f else 1f, tween(durationMillis = 300))
    val largeButtonSize = minOf(
        (maxWidth - TriggerChipFrame.width - LargeButtonSpacing * (TriggerChoiceCount - 1)) / TriggerChoiceCount,
        maxHeight - TriggerChipFrame.height,
    )

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TriggerChip(
            trigger = logic?.trigger,
            usedTags = usedTags,
            buttonSize = lerp(largeButtonSize, CompactButtonSize, compactness),
            buttonSpacing = lerp(LargeButtonSpacing, 0.dp, compactness),
            onChange = { trigger ->
                if (logic == null) create(trigger) else update { it.triggeredBy(trigger) }
            },
        )
        AnimatedVisibility(
            visible = logic != null,
            enter = fadeIn(tween(durationMillis = 180)),
            exit = ExitTransition.None,
        ) {
            if (logic != null) ActionChips(logic, usedTags) { actions -> update { it.copy(actions = actions) } }
        }
    }
    if (logic != null && onDebug != null) DebugButton(Modifier.align(Alignment.TopEnd), onDebug)
}

/** Everything that happens when [logic] is triggered, wired one after another. */
@Composable
private fun ActionChips(
    logic: Logic,
    usedTags: Set<LogicTag>,
    onChange: (List<Action>) -> Unit,
) = LazyColumn(
    state = rememberGuidedListState(logic.actions.size),
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = insets.bottomDp() + 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    itemsIndexed(logic.actions) { index, action ->
        Wire()
        ActionChip(
            action = action,
            trigger = logic.trigger,
            usedTags = usedTags,
            onChange = { changed ->
                onChange(logic.actions.mapIndexed { i, current -> if (i == index) changed else current })
            },
            onDelete = { onChange(logic.actions.filterIndexed { i, _ -> i != index }) },
        )
    }
    item {
        Wire()
        Row(Modifier.chipFootprint(Flow.Down).padding(6.dp)) {
            for (choice in ActionChoice.entries) {
                ActionButton(choice) { onChange(logic.actions + choice.newAction()) }
            }
        }
    }
}

/** Scrolls to the buttons after the last action whenever a guide leads there, and back up afterwards. */
@Composable
private fun rememberGuidedListState(actionCount: Int): LazyListState {
    val state = rememberLazyListState()
    val guide = LocalGuide.current ?: return state
    val isAdding = ActionChoice.entries.any { guide.step.leadsTo(Landmark.AddAction(it)) }
    LaunchedEffect(isAdding, actionCount) { state.animateScrollToItem(if (isAdding) actionCount else 0) }
    return state
}

/** This logic with a different [trigger], clearing any parameters that it does not offer. */
private fun Logic.triggeredBy(trigger: Trigger): Logic =
    copy(trigger = trigger, actions = actions.map { it.keepingParametersOf(trigger) })

/** Parameters that [trigger] does not offer are cleared. */
private fun Action.keepingParametersOf(trigger: Trigger): Action {
    fun Selector.kept() = if (this is Parameter && this !in trigger.parameters) TagFilter.Empty else this

    return when (this) {
        is Action.Move -> Action.Move(mover.kept(), target, speed)
        is Action.MoveTo -> Action.MoveTo(mover.kept(), target.kept(), speed)
        is Action.MoveWithin -> Action.MoveWithin(mover.kept(), target.kept(), speed)
        Action.Win, Action.Lose -> this
    }
}
