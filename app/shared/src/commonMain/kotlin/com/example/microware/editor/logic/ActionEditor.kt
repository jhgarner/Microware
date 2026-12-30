package com.example.microware.editor.logic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.editor.logic.circuit.ActionCasing
import com.example.microware.editor.logic.circuit.Flow
import com.example.microware.editor.logic.circuit.chip
import com.example.microware.editor.logic.circuit.pins
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Selector
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.guide.Landmark
import com.example.microware.guide.landmark
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.components.IntegerSliderControl
import com.example.microware.ui.components.IntegerSliderDimension
import com.example.microware.ui.icons.drawAction
import com.example.microware.ui.icons.drawArrowIcon
import com.example.microware.ui.icons.drawDirectionIcon
import com.example.microware.ui.icons.drawLoseIcon
import com.example.microware.ui.icons.drawMoveIcon
import com.example.microware.ui.icons.drawMoveToIcon
import com.example.microware.ui.icons.drawMoveWithinIcon
import com.example.microware.ui.icons.drawTrashIcon
import com.example.microware.ui.icons.drawWinIcon

private const val MaxActionSpeed = 3000
private const val NewActionSpeed = 50

enum class ActionChoice { Move, MoveTo, MoveWithin, Win, Lose }

/** An action of this kind that is yet to be told what to move, if anything. */
internal fun ActionChoice.newAction(): Action = when (this) {
    ActionChoice.Move -> Action.Move(TagFilter.Empty, Direction.E, NewActionSpeed)
    ActionChoice.MoveTo -> Action.MoveTo(TagFilter.Empty, TagFilter.Empty, NewActionSpeed)
    ActionChoice.MoveWithin -> Action.MoveWithin(TagFilter.Empty, TagFilter.Empty, NewActionSpeed)
    ActionChoice.Win -> Action.Win
    ActionChoice.Lose -> Action.Lose
}

/** The chip that carries out [action] whenever a signal reaches it. */
@Composable
internal fun ActionChip(
    action: Action,
    trigger: Trigger,
    usedTags: Set<LogicTag>,
    onChange: (Action) -> Unit,
    onDelete: () -> Unit,
) = Column(Modifier.fillMaxWidth().chip(ActionCasing, Flow.Down).padding(4.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(40.dp).padding(4.dp)) { drawAction(action) }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionTargets(action, trigger, usedTags, onChange)
        }
        IconButton("Delete action", Modifier.size(48.dp), onClick = onDelete) { _ -> drawTrashIcon() }
    }
    ActionSpeed(action, onChange)
}

@Composable
private fun ActionTargets(
    action: Action,
    trigger: Trigger,
    usedTags: Set<LogicTag>,
    onChange: (Action) -> Unit,
) = when (action) {
    is Action.Move -> {
        SelectorPicker(action.mover, trigger, usedTags, Modifier.landmark(Landmark.MoverTags)) {
            onChange(Action.Move(it, action.target, action.speed))
        }
        IconButton(
            "Change direction",
            modifier = Modifier.size(48.dp).landmark(Landmark.DirectionButton),
            onClick = { onChange(Action.Move(action.mover, action.target.clockwise(), action.speed)) },
        ) { time -> drawDirectionIcon(action.target, time) }
    }

    is Action.MoveTo -> MoverAndTargetPickers(action.mover, action.target, trigger, usedTags) { mover, target ->
        onChange(Action.MoveTo(mover, target, action.speed))
    }

    is Action.MoveWithin -> MoverAndTargetPickers(action.mover, action.target, trigger, usedTags) { mover, target ->
        onChange(Action.MoveWithin(mover, target, action.speed))
    }

    Action.Win, Action.Lose -> Unit
}

private fun Direction.clockwise(): Direction = when (this) {
    Direction.N -> Direction.E
    Direction.E -> Direction.S
    Direction.S -> Direction.W
    Direction.W -> Direction.N
}

@Composable
private fun MoverAndTargetPickers(
    mover: Selector,
    target: Selector,
    trigger: Trigger,
    usedTags: Set<LogicTag>,
    onChange: (mover: Selector, target: Selector) -> Unit,
) {
    SelectorPicker(mover, trigger, usedTags, Modifier.landmark(Landmark.MoverTags)) { onChange(it, target) }
    Canvas(Modifier.size(18.dp)) { drawArrowIcon() }
    SelectorPicker(target, trigger, usedTags, Modifier.landmark(Landmark.DestinationTags)) { onChange(mover, it) }
}

@Composable
private fun ActionSpeed(action: Action, onChange: (Action) -> Unit) = when (action) {
    is Action.Move -> SpeedControl(action.speed, minSpeed = 0) {
        it?.let { speed -> onChange(Action.Move(action.mover, action.target, speed)) }
    }

    is Action.MoveTo -> SpeedControl(action.speed, allowInfinity = true) {
        onChange(Action.MoveTo(action.mover, action.target, it))
    }

    is Action.MoveWithin -> SpeedControl(action.speed, allowInfinity = true) {
        onChange(Action.MoveWithin(action.mover, action.target, it))
    }

    Action.Win, Action.Lose -> Unit
}

@Composable
private fun SpeedControl(
    speed: Int?,
    allowInfinity: Boolean = false,
    minSpeed: Int = 1,
    onChange: (Int?) -> Unit,
) {
    IntegerSliderControl(
        dimension = IntegerSliderDimension.Speed,
        value = speed,
        maxValue = MaxActionSpeed,
        onValueChange = onChange,
        modifier = Modifier.padding(horizontal = 8.dp).landmark(Landmark.SpeedSlider),
        activeColor = Palette.Black,
        allowInfinity = allowInfinity,
        minValue = minSpeed,
    )
}

@Composable
internal fun ActionButton(choice: ActionChoice, onClick: () -> Unit) {
    IconButton(
        "Add ${choice.name} action",
        modifier = Modifier.size(48.dp).pins(Flow.Down).landmark(Landmark.AddAction(choice)),
        onClick = onClick,
    ) { time ->
        when (choice) {
            ActionChoice.Move -> drawMoveIcon(Direction.E, time)
            ActionChoice.MoveTo -> drawMoveToIcon(time)
            ActionChoice.MoveWithin -> drawMoveWithinIcon(time)
            ActionChoice.Win -> drawWinIcon(time)
            ActionChoice.Lose -> drawLoseIcon()
        }
    }
}
