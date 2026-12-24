package com.example.microware.editor.logic

import com.example.microware.guide.Landmark
import com.example.microware.guide.LocalGuide
import com.example.microware.guide.landmark
import com.example.microware.ui.components.toolbarClearance
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.game.events.LogicEvent
import com.example.microware.game.events.LogicsEvent
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
import com.example.microware.game.model.Logic
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Parameter
import com.example.microware.game.model.Selector
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.game.model.parameters
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.components.IconPopupButton
import com.example.microware.ui.components.IntegerSliderControl
import com.example.microware.ui.components.IntegerSliderDimension
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.icons.drawAction
import com.example.microware.ui.icons.drawArrowIcon
import com.example.microware.ui.icons.drawCollisionIcon
import com.example.microware.ui.icons.drawDirectionIcon
import com.example.microware.ui.icons.drawDownArrowIcon
import com.example.microware.ui.icons.drawDownIcon
import com.example.microware.ui.icons.drawLogicTags
import com.example.microware.ui.icons.drawLoseIcon
import com.example.microware.ui.icons.drawMoveIcon
import com.example.microware.ui.icons.drawMoveToIcon
import com.example.microware.ui.icons.drawMoveWithinIcon
import com.example.microware.ui.icons.drawNumberIcon
import com.example.microware.ui.icons.drawSeparationIcon
import com.example.microware.ui.icons.drawStartIcon
import com.example.microware.ui.icons.drawTapIcon
import com.example.microware.ui.icons.drawTrashIcon
import com.example.microware.ui.icons.drawWinIcon
import com.example.microware.ui.layout.insets
import com.example.microware.util.Id
import kotlin.reflect.KClass
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

enum class ActionChoice { Move, MoveTo, MoveWithin, Win, Lose }
private enum class TriggerLayout { Large, Small }

private const val MaxActionSpeed = 3000
private const val MaxCollisionCount = 100

internal class LogicEditorState {
    val dragController = DragController<Logic>()
    val willBeDeleted = mutableStateOf(false)
}

@Composable
internal fun rememberLogicEditorState(): LogicEditorState = remember { LogicEditorState() }

@Composable
internal fun LogicEditorContent(
    logics: List<Logic>,
    handler: (LogicsEvent) -> Unit,
    state: LogicEditorState,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    val dragController = state.dragController

    fun applyLogicsChange(updatedLogics: List<Logic>) {
        handler { updatedLogics.toPersistentList() }
    }

    fun handleLogicDrop(logic: Logic, targetIndex: Int) {
        val updatedLogics = logics.toMutableList().apply {
            add(targetIndex, logic.newId())
        }
        applyLogicsChange(updatedLogics)
    }

    fun handleLogicMove(id: Id, targetIndex: Int) {
        val sourceIndex = logics.indexOfFirst { it.id == id }
        if (sourceIndex == targetIndex) return

        val updatedLogics = logics.toMutableList().apply {
            val logic = removeAt(sourceIndex)
            add(targetIndex, logic)
        }
        applyLogicsChange(updatedLogics)
    }

    Column(
        modifier
            .padding(insets.asPadding())
            .padding(toolbarClearance()),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(
                    start = 8.dp,
                    end = 8.dp,
                ),
        ) {
            LogicTable(
                items = logics,
                dragController = dragController,
                sourceId = LogicListDragSource,
                onMove = ::handleLogicMove,
                onDrop = { offer, targetIndex -> handleLogicDrop(offer.item, targetIndex) },
                showsGhost = true,
            )
        }
    }
}

sealed interface LogicBuildHandler {
    data class New(val new: (Trigger) -> Unit) : LogicBuildHandler
    data class Update(val logic: Logic, val update: (LogicEvent) -> Unit) : LogicBuildHandler
}

@Composable
internal fun LogicBuilder(
    usedTags: Set<LogicTag>,
    handler: LogicBuildHandler,
) {
    val updater = handler as? LogicBuildHandler.Update
    val initialLogic = updater?.logic
    var trigger by remember(initialLogic) { mutableStateOf(initialLogic?.trigger) }
    var actions by remember(initialLogic) { mutableStateOf(initialLogic?.actions.orEmpty()) }
    var triggerLayout by remember(initialLogic) {
        mutableStateOf(if (initialLogic == null) TriggerLayout.Large else TriggerLayout.Small)
    }
    var detailsVisible by remember(initialLogic) { mutableStateOf(initialLogic != null) }

    fun updateTrigger(trigger: Trigger) {
        when (handler) {
            is LogicBuildHandler.New -> handler.new(trigger)
            is LogicBuildHandler.Update -> handler.update { logic ->
                logic.copy(
                    trigger = trigger,
                    actions = logic.actions.map { it.keepingParametersOf(trigger) },
                )
            }
        }
    }

    fun updateActions(actions: List<Action>) {
        when (handler) {
            is LogicBuildHandler.New -> throw RuntimeException("Something went really wrong with the ui")
            is LogicBuildHandler.Update -> handler.update { logic -> logic.copy(actions = actions) }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 8.dp,
                end = 8.dp,
                bottom = insets.bottomDp() + 8.dp,
            ),
    ) {
        val largeTriggerSpacing = 8.dp
        val compactButtonSize = 48.dp
        val compactRowHeight = compactButtonSize
        val largeButtonSize = minOf(
            (maxWidth - largeTriggerSpacing * 4) / 5,
            maxHeight,
        )
        val initialTriggerAreaHeight = if (detailsVisible) compactRowHeight else largeButtonSize
        val triggerAreaHeight = remember(maxWidth, maxHeight, initialLogic) {
            Animatable(initialTriggerAreaHeight.value)
        }
        val triggerButtonWidth = remember(maxWidth, maxHeight, initialLogic) {
            Animatable((if (detailsVisible) compactButtonSize else largeButtonSize).value)
        }
        val triggerButtonHeight = remember(maxWidth, maxHeight, initialLogic) {
            Animatable((if (detailsVisible) compactButtonSize else largeButtonSize).value)
        }
        val triggerButtonSpacing = remember(maxWidth, maxHeight, initialLogic) {
            Animatable(if (detailsVisible) 0f else largeTriggerSpacing.value)
        }

        LaunchedEffect(trigger, maxWidth, maxHeight) {
            if (trigger == null || detailsVisible) return@LaunchedEffect

            coroutineScope {
                launch {
                    triggerAreaHeight.animateTo(
                        targetValue = compactRowHeight.value,
                        animationSpec = tween(durationMillis = 300),
                    )
                }
                launch {
                    triggerButtonWidth.animateTo(
                        targetValue = compactButtonSize.value,
                        animationSpec = tween(durationMillis = 300),
                    )
                }
                launch {
                    triggerButtonHeight.animateTo(
                        targetValue = compactButtonSize.value,
                        animationSpec = tween(durationMillis = 300),
                    )
                }
                launch {
                    triggerButtonSpacing.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 300),
                    )
                }
            }

            triggerLayout = TriggerLayout.Small
            detailsVisible = true
        }

        Column(Modifier.fillMaxSize()) {
            TriggerButtons(
                trigger = trigger,
                modifier = Modifier.fillMaxWidth().height(triggerAreaHeight.value.dp),
                layout = triggerLayout,
                buttonWidth = triggerButtonWidth.value.dp,
                buttonHeight = triggerButtonHeight.value.dp,
                buttonSpacing = triggerButtonSpacing.value.dp,
                onStartSelected = { updateTrigger(Trigger.Start) },
                onPressSelected = { updateTrigger(Trigger.Press(TagFilter.Empty)) },
                onReleaseSelected = { updateTrigger(Trigger.Release(TagFilter.Empty)) },
                onCollisionSelected = {
                    updateTrigger(Trigger.Collision(TagFilter.Empty, TagFilter.Empty))
                },
                onSeparationSelected = {
                    updateTrigger(Trigger.Separation(TagFilter.Empty, TagFilter.Empty))
                },
            )

            AnimatedVisibility(
                visible = detailsVisible,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                enter = fadeIn(animationSpec = tween(durationMillis = 180)),
            ) {
                Column(Modifier.fillMaxSize()) {
                    val selectedTrigger = trigger ?: return@Column
                    TriggerParameters(
                        selectedTrigger,
                        usedTags,
                    ) { updateTrigger(it) }
                    Canvas(Modifier.fillMaxWidth().height(24.dp)) { drawDownArrowIcon() }

                    LazyColumn(
                        state = rememberGuidedListState(actions.size),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(actions) { index, action ->
                            EditableActionCard(
                                action = action,
                                trigger = selectedTrigger,
                                usedTags = usedTags,
                                onChange = { changed ->
                                    updateActions(
                                        actions.mapIndexed { candidateIndex, current ->
                                            if (candidateIndex == index) changed else current
                                        },
                                    )
                                },
                                onDelete = {
                                    updateActions(
                                        actions.filterIndexed { candidateIndex, _ ->
                                            candidateIndex != index
                                        },
                                    )
                                },
                            )
                        }
                        item {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                ActionButton(ActionChoice.Move) {
                                    updateActions(
                                        actions + Action.Move(
                                            TagFilter.Empty,
                                            Direction.E,
                                            50,
                                        ),
                                    )
                                }
                                ActionButton(ActionChoice.MoveTo) {
                                    updateActions(
                                        actions + Action.MoveTo(
                                            TagFilter.Empty,
                                            TagFilter.Empty,
                                            50,
                                        ),
                                    )
                                }
                                ActionButton(ActionChoice.MoveWithin) {
                                    updateActions(
                                        actions + Action.MoveWithin(
                                            TagFilter.Empty,
                                            TagFilter.Empty,
                                            50,
                                        ),
                                    )
                                }
                                ActionButton(ActionChoice.Win) {
                                    updateActions(actions + Action.Win)
                                }
                                ActionButton(ActionChoice.Lose) {
                                    updateActions(actions + Action.Lose)
                                }
                            }
                        }
                    }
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

@Composable
private fun TriggerButtons(
    trigger: Trigger?,
    modifier: Modifier,
    layout: TriggerLayout,
    buttonWidth: Dp,
    buttonHeight: Dp,
    buttonSpacing: Dp,
    onStartSelected: () -> Unit,
    onPressSelected: () -> Unit,
    onReleaseSelected: () -> Unit,
    onCollisionSelected: () -> Unit,
    onSeparationSelected: () -> Unit,
) {
    val buttonModifier = if (layout == TriggerLayout.Large) {
        Modifier.size(buttonWidth, buttonHeight)
    } else {
        Modifier.size(48.dp)
    }

    fun Modifier.newTriggerLandmark(kind: KClass<out Trigger>) =
        landmark(Landmark.NewTrigger(kind).takeIf { trigger == null })

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(
            buttonSpacing,
            Alignment.CenterHorizontally,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TriggerButton(
            description = "Game start trigger",
            selected = trigger is Trigger.Start,
            modifier = buttonModifier.newTriggerLandmark(Trigger.Start::class),
            onClick = onStartSelected,
            icon = { drawStartIcon(it) },
        )
        TriggerButton(
            description = "Press trigger",
            selected = trigger is Trigger.Press,
            modifier = buttonModifier.newTriggerLandmark(Trigger.Press::class),
            onClick = onPressSelected,
            icon = { drawDownIcon(it) },
        )
        TriggerButton(
            description = "Release trigger",
            selected = trigger is Trigger.Release,
            modifier = buttonModifier.newTriggerLandmark(Trigger.Release::class),
            onClick = onReleaseSelected,
            icon = { drawTapIcon(it) },
        )
        TriggerButton(
            description = "Collision trigger",
            selected = trigger is Trigger.Collision,
            modifier = buttonModifier.newTriggerLandmark(Trigger.Collision::class),
            onClick = onCollisionSelected,
            icon = { drawCollisionIcon(it) },
        )
        TriggerButton(
            description = "Separation trigger",
            selected = trigger is Trigger.Separation,
            modifier = buttonModifier.newTriggerLandmark(Trigger.Separation::class),
            onClick = onSeparationSelected,
            icon = { drawSeparationIcon(it) },
        )
    }
}

@Composable
private fun TriggerButton(
    description: String,
    selected: Boolean,
    modifier: Modifier = Modifier.size(48.dp),
    onClick: () -> Unit,
    icon: DrawScope.(Float) -> Unit,
) {
    IconButton(
        description = description,
        modifier = modifier,
        selected = selected,
        onClick = onClick,
        icon = icon,
    )
}

@Composable
private fun TriggerParameters(
    trigger: Trigger,
    usedTags: Set<LogicTag>,
    onChange: (Trigger) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (trigger) {
            Trigger.Start -> Unit
            is Trigger.Press -> TagFilterPicker(trigger.target, usedTags, Modifier.landmark(Landmark.TriggerTags)) {
                onChange(Trigger.Press(it))
            }

            is Trigger.Release -> TagFilterPicker(trigger.target, usedTags, Modifier.landmark(Landmark.TriggerTags)) {
                onChange(Trigger.Release(it))
            }

            is Trigger.Collision -> ContactParameters(
                trigger = trigger,
                usedTags = usedTags,
                icon = { drawCollisionIcon() },
                createTrigger = Trigger::Collision,
                onChange = onChange,
            )

            is Trigger.Separation -> ContactParameters(
                trigger = trigger,
                usedTags = usedTags,
                icon = { drawSeparationIcon() },
                createTrigger = Trigger::Separation,
                onChange = onChange,
            )
        }
    }
}

@Composable
private fun ContactParameters(
    trigger: Trigger.Contact,
    usedTags: Set<LogicTag>,
    icon: DrawScope.() -> Unit,
    createTrigger: (TagFilter, TagFilter, Int) -> Trigger,
    onChange: (Trigger) -> Unit,
) {
    fun change(
        firstTarget: TagFilter = trigger.firstTarget,
        secondTarget: TagFilter = trigger.secondTarget,
        count: Int = trigger.firstTargetCount,
    ) = onChange(createTrigger(firstTarget, secondTarget, count))

    ContactCountPicker(trigger.firstTargetCount, trigger.firstTarget) { change(count = it) }
    TagFilterPicker(trigger.firstTarget, usedTags, Modifier.landmark(Landmark.TriggerTags)) {
        change(firstTarget = it)
    }
    Canvas(Modifier.size(28.dp), onDraw = icon)
    TagFilterPicker(trigger.secondTarget, usedTags, Modifier.landmark(Landmark.SecondTriggerTags)) {
        change(secondTarget = it)
    }
}

@Composable
private fun ContactCountPicker(
    count: Int,
    counted: TagFilter,
    onChange: (Int) -> Unit,
) {
    val textMeasurer = rememberTextMeasurer()
    IconPopupButton(
        description = "Colliding objects needed: $count",
        modifier = Modifier.size(48.dp),
        icon = { drawNumberIcon(count, textMeasurer) },
    ) {
        IntegerSliderControl(
            label = "Colliding objects needed",
            value = count,
            maxValue = MaxCollisionCount,
            onValueChange = { onChange(it!!) },
            modifier = Modifier.width(280.dp).padding(8.dp),
            activeColor = Palette.Black,
        ) { drawLogicTags(counted.tags) }
    }
}

@Composable
private fun EditableActionCard(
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
private fun ActionButton(choice: ActionChoice, onClick: () -> Unit) {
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

@Preview(widthDp = 360)
@Composable
fun CollisionTriggerParametersPreview() {
    var trigger: Trigger by remember {
        mutableStateOf(
            Trigger.Collision(
                firstTarget = TagFilter(LogicTag(0), LogicTag(5)),
                secondTarget = TagFilter(LogicTag(9)),
                firstTargetCount = 2,
            ),
        )
    }
    Box(Modifier.background(Palette.OffWhite.color)) {
        TriggerParameters(trigger, usedTags = emptySet()) { trigger = it }
    }
}
