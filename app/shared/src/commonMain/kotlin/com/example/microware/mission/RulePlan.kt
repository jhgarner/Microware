package com.example.microware.mission

import com.example.microware.editor.GameEditorPage
import com.example.microware.editor.logic.ActionChoice
import com.example.microware.game.model.Action
import com.example.microware.game.model.Game
import com.example.microware.game.model.Logic
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Selector
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.guide.Cue
import com.example.microware.guide.Landmark
import com.example.microware.guide.Step

/**
 * A logic to make: [trigger] running [actions]. Given a range of [speeds], the player picks any of
 * them, so the game has to work at them all. Otherwise the speed is left as it starts out.
 * Its selectors must be tags, and only one of its actions can move something. The rules of a mission
 * are told apart by their triggers, so no two can share the same one.
 */
internal class RulePlan(
    private val trigger: Trigger,
    private val actions: List<Action>,
    private val speeds: IntRange? = null,
) : MissionPart {
    override val adjustable = setOfNotNull(Landmark.SpeedSlider.takeIf { speeds != null })

    override fun addTo(game: Game) = game.copy(logics = game.logics.adding(Logic(trigger, actions)))

    override fun nextStep(made: Game, game: Game): Step? {
        val logic = made.logics.filter { trigger.continues(it.trigger) }.maxByOrNull { it.trigger.tagCount }
            ?: return chooseTrigger()
        return logic.chooseTag(logic.trigger.tagPickers, trigger.tagPickers)
            ?: actions.firstNotNullOfOrNull { logic.nextStep(it) }
    }

    private fun Logic.nextStep(action: Action): Step? {
        val current = actions.find { it.choice == action.choice }
            ?: return edit(Cue.Tap(Landmark.AddAction(action.choice)))
        chooseTag(current.tagPickers, action.tagPickers)?.let { return it }

        return when {
            current.direction != action.direction -> edit(Cue.Tap(Landmark.DirectionButton))
            speeds != null && current.speed !in speeds -> edit(
                Cue.Slide(Landmark.SpeedSlider, Landmark.SliderGoal),
                Cue.Tap(Landmark.ZoomIn),
                Cue.Tap(Landmark.ZoomOut),
            ).copy(sliderGoal = speeds)

            else -> null
        }
    }

    /** Begins a new logic, once any other editor has been closed. */
    private fun chooseTrigger() = Step(
        listOf(
            Cue.Tap(Landmark.NewTrigger(trigger::class)),
            Cue.Tap(Landmark.CloseEditor),
            GoToLogic,
            Cue.Tap(Landmark.OpenEditor),
        ),
    )
}

/** The speed of teleporting, at the very end of the slider. */
internal const val Instant = Int.MAX_VALUE

private val GoToLogic = Cue.Tap(Landmark.EditorTab(GameEditorPage.Logic))

/** Follows [cues] in this logic's editor, which is opened by dropping the logic on the handle. */
private fun Logic.edit(vararg cues: Cue) =
    Step(listOf(GoToLogic, *cues, Cue.Drag(Landmark.Item(id), Landmark.OpenEditor)))

/** The tags chosen in each picker. */
private typealias TagPickers = Map<Landmark, Set<LogicTag>>

/** Picks the first tag that is [planned] but not among the [current] ones, or null if there is none. */
private fun Logic.chooseTag(current: TagPickers, planned: TagPickers): Step? =
    planned.firstNotNullOfOrNull { (picker, tags) ->
        (tags - current.getValue(picker)).firstOrNull()?.let { tag ->
            edit(Cue.Tap(Landmark.TagOption(tag)), Cue.Tap(picker))
        }
    }

/** Whether [started] could still become this trigger by choosing more tags. */
private fun Trigger.continues(started: Trigger): Boolean =
    started::class == this::class &&
            tagPickers.all { (picker, tags) -> tags.containsAll(started.tagPickers.getValue(picker)) }

private val Trigger.tagCount: Int get() = tagPickers.values.sumOf { it.size }

private val Trigger.tagPickers: TagPickers
    get() = when (this) {
        Trigger.Start -> emptyMap()
        is Trigger.Press -> mapOf(Landmark.TriggerTags to target.tags)
        is Trigger.Release -> mapOf(Landmark.TriggerTags to target.tags)
        is Trigger.Contact -> mapOf(
            Landmark.TriggerTags to firstTarget.tags,
            Landmark.SecondTriggerTags to secondTarget.tags,
        )
    }

private val Action.tagPickers: TagPickers
    get() = when (this) {
        is Action.Move -> mapOf(Landmark.MoverTags to mover.tags)
        is Action.MoveTo -> mapOf(Landmark.MoverTags to mover.tags, Landmark.DestinationTags to target.tags)
        is Action.MoveWithin -> mapOf(Landmark.MoverTags to mover.tags, Landmark.DestinationTags to target.tags)
        Action.Win, Action.Lose -> emptyMap()
    }

private val Selector.tags: Set<LogicTag> get() = (this as TagFilter).tags

private val Action.choice: ActionChoice
    get() = when (this) {
        is Action.Move -> ActionChoice.Move
        is Action.MoveTo -> ActionChoice.MoveTo
        is Action.MoveWithin -> ActionChoice.MoveWithin
        Action.Win -> ActionChoice.Win
        Action.Lose -> ActionChoice.Lose
    }

private val Action.direction get() = (this as? Action.Move)?.target

/** How fast this moves, where anything without a speed is [Instant]. */
private val Action.speed: Int
    get() = when (this) {
        is Action.Move -> speed
        is Action.MoveTo -> speed
        is Action.MoveWithin -> speed
        Action.Win, Action.Lose -> null
    } ?: Instant
