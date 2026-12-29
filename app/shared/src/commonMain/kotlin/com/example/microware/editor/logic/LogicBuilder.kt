package com.example.microware.editor.logic

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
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
import com.example.microware.guide.landmark
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.icons.drawCollisionIcon
import com.example.microware.ui.icons.drawDownArrowIcon
import com.example.microware.ui.icons.drawPressIcon
import com.example.microware.ui.icons.drawReleaseIcon
import com.example.microware.ui.icons.drawSeparationIcon
import com.example.microware.ui.icons.drawStartIcon
import com.example.microware.ui.layout.insets

private val CompactButtonSize = 48.dp
private val LargeButtonSpacing = 8.dp

/**
 * Edits [logic]. While there is none yet, choosing a trigger is all there is to do, which hands
 * the trigger to [create].
 */
@Composable
internal fun LogicBuilder(
    logic: Logic?,
    usedTags: Set<LogicTag>,
    create: (Trigger) -> Unit,
    update: (LogicEvent) -> Unit,
) = BoxWithConstraints(
    modifier = Modifier
        .fillMaxSize()
        .padding(
            start = 8.dp,
            end = 8.dp,
            bottom = insets.bottomDp() + 8.dp,
        ),
) {
    val compactness by animateFloatAsState(if (logic == null) 0f else 1f, tween(durationMillis = 300))
    val largeButtonSize = minOf(
        (maxWidth - LargeButtonSpacing * (TriggerChoices.size - 1)) / TriggerChoices.size,
        maxHeight,
    )

    Column(Modifier.fillMaxSize()) {
        TriggerButtons(
            trigger = logic?.trigger,
            buttonSize = lerp(largeButtonSize, CompactButtonSize, compactness),
            spacing = lerp(LargeButtonSpacing, 0.dp, compactness),
            onSelect = { trigger ->
                if (logic == null) create(trigger) else update { it.triggeredBy(trigger) }
            },
        )
        AnimatedVisibility(
            visible = logic != null,
            enter = fadeIn(tween(durationMillis = 180)),
            exit = ExitTransition.None,
        ) {
            if (logic != null) LogicDetails(logic, usedTags, update)
        }
    }
}

/** What sets off [logic], and below it everything that happens then. */
@Composable
private fun LogicDetails(
    logic: Logic,
    usedTags: Set<LogicTag>,
    update: (LogicEvent) -> Unit,
) = Column(Modifier.fillMaxSize()) {
    fun updateActions(actions: List<Action>) = update { it.copy(actions = actions) }

    TriggerParameters(logic.trigger, usedTags) { trigger -> update { it.triggeredBy(trigger) } }
    Canvas(Modifier.fillMaxWidth().height(24.dp)) { drawDownArrowIcon() }
    LazyColumn(
        state = rememberGuidedListState(logic.actions.size),
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(logic.actions) { index, action ->
            EditableActionCard(
                action = action,
                trigger = logic.trigger,
                usedTags = usedTags,
                onChange = { changed ->
                    updateActions(logic.actions.mapIndexed { i, current -> if (i == index) changed else current })
                },
                onDelete = { updateActions(logic.actions.filterIndexed { i, _ -> i != index }) },
            )
        }
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                for (choice in ActionChoice.entries) {
                    ActionButton(choice) { updateActions(logic.actions + choice.newAction()) }
                }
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

/** A kind of trigger to choose, starting out [blank]. */
private class TriggerChoice(
    val description: String,
    val blank: Trigger,
    val icon: DrawScope.(Float) -> Unit,
)

private val TriggerChoices = listOf(
    TriggerChoice("Game start trigger", Trigger.Start) { drawStartIcon(it) },
    TriggerChoice("Press trigger", Trigger.Press(TagFilter.Empty)) { drawPressIcon(it) },
    TriggerChoice("Release trigger", Trigger.Release(TagFilter.Empty)) { drawReleaseIcon(it) },
    TriggerChoice("Collision trigger", Trigger.Collision(TagFilter.Empty, TagFilter.Empty)) { drawCollisionIcon(it) },
    TriggerChoice("Separation trigger", Trigger.Separation(TagFilter.Empty, TagFilter.Empty)) {
        drawSeparationIcon(it)
    },
)

@Composable
private fun TriggerButtons(
    trigger: Trigger?,
    buttonSize: Dp,
    spacing: Dp,
    onSelect: (Trigger) -> Unit,
) = Row(
    modifier = Modifier.fillMaxWidth().height(buttonSize),
    horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
) {
    for (choice in TriggerChoices) {
        val kind = choice.blank::class
        IconButton(
            description = choice.description,
            modifier = Modifier.size(buttonSize).landmark(Landmark.NewTrigger(kind).takeIf { trigger == null }),
            selected = kind.isInstance(trigger),
            onClick = { onSelect(choice.blank) },
            icon = choice.icon,
        )
    }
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
