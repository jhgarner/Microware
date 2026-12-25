package com.example.microware.editor.logic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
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

@Composable
internal fun EditableActionCard(
    action: Action,
    trigger: Trigger,
    usedTags: Set<LogicTag>,
    onChange: (Action) -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .border(1.dp, Color.LightGray, shape = RoundedCornerShape(8.dp))
            .padding(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(36.dp).padding(4.dp)) { drawAction(action) }
            Box(Modifier.weight(1f))
            IconButton(
                "Delete action",
                modifier = Modifier.size(48.dp),
                onClick = onDelete,
            ) { _ -> drawTrashIcon() }
        }

        when (action) {
            is Action.Move -> Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        6.dp,
                        Alignment.CenterHorizontally,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SelectorPicker(action.mover, trigger, usedTags, Modifier.landmark(Landmark.MoverTags)) {
                        onChange(Action.Move(it, action.target, action.speed))
                    }
                    IconButton(
                        "Change direction",
                        modifier = Modifier.size(48.dp).landmark(Landmark.DirectionButton),
                        onClick = {
                            val directions =
                                listOf(Direction.N, Direction.E, Direction.S, Direction.W)
                            val nextDirection =
                                directions[(directions.indexOf(action.target) + 1) % directions.size]
                            onChange(Action.Move(action.mover, nextDirection, action.speed))
                        },
                    ) { time -> drawDirectionIcon(action.target, time) }
                }
                SpeedControl(action.speed, minSpeed = 0) {
                    it?.let { speed ->
                        onChange(Action.Move(action.mover, action.target, speed))
                    }
                }
            }

            is Action.MoveTo -> TargetedMovementEditor(
                mover = action.mover,
                target = action.target,
                speed = action.speed,
                trigger = trigger,
                usedTags = usedTags,
                createAction = Action::MoveTo,
                onChange = onChange,
            )

            is Action.MoveWithin -> TargetedMovementEditor(
                mover = action.mover,
                target = action.target,
                speed = action.speed,
                trigger = trigger,
                usedTags = usedTags,
                createAction = Action::MoveWithin,
                onChange = onChange,
            )

            Action.Win, Action.Lose -> Unit
        }
    }
}

@Composable
private fun TargetedMovementEditor(
    mover: Selector,
    target: Selector,
    speed: Int?,
    trigger: Trigger,
    usedTags: Set<LogicTag>,
    createAction: (Selector, Selector, Int?) -> Action,
    onChange: (Action) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(
                6.dp,
                Alignment.CenterHorizontally,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectorPicker(mover, trigger, usedTags, Modifier.landmark(Landmark.MoverTags)) {
                onChange(createAction(it, target, speed))
            }
            Canvas(Modifier.size(18.dp)) { drawArrowIcon() }
            SelectorPicker(target, trigger, usedTags, Modifier.landmark(Landmark.DestinationTags)) {
                onChange(createAction(mover, it, speed))
            }
        }
        SpeedControl(speed, allowInfinity = true) {
            onChange(createAction(mover, target, it))
        }
    }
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
        modifier = Modifier.size(48.dp).landmark(Landmark.AddAction(choice)),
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
