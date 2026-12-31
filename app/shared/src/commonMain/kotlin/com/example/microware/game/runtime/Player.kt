package com.example.microware.game.runtime

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
import com.example.microware.game.model.Game
import com.example.microware.game.model.GameResult
import com.example.microware.game.model.GameSettings
import com.example.microware.game.model.Logic
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Parameter
import com.example.microware.game.model.Selector
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import kotlin.random.Random

class Player(
    logics: List<Logic>,
    val objects: List<ObjectState> = emptyList(),
    private val settings: GameSettings = GameSettings(),
    var timeMs: Long = 0L,
    var winState: WinState = WinState.Playing,
    private val random: Random = Random.Default,
    private val onActivated: (Activation) -> Unit = {},
) {
    val durationMillis: Long = settings.deciseconds * 100L
    private val logics = logics.mapNotNull { it.playable() }
    private val taggedObjects = objects.filter { it.tags.isNotEmpty() }
    private var pointerLocation: Offset? = null
    private var touchedObjects: Set<ObjectState> = emptySet()
    private var overlaps: Set<Overlap> = emptySet()
    private var fractionalElapsedMs = 0.0

    constructor(
        game: Game,
        random: Random = Random.Default,
        onActivated: (Activation) -> Unit = {},
    ) : this(
        logics = game.logics,
        objects = game.world.objects.map { obj ->
            ObjectState(
                bitmap = obj.sprite.bitmap,
                offset = obj.offset,
                tags = obj.tags,
            )
        },
        settings = game.settings,
        random = random,
        onActivated = onActivated,
    )

    init {
        logics.filter { it.trigger is Trigger.Start }.forEach { runActions(it, emptyMap()) }
    }

    /** The result the game is heading for, which counts once time runs out. */
    val ending: GameResult
        get() = when (winState) {
            WinState.Won -> GameResult.Won
            WinState.Playing -> settings.timeoutResult
            WinState.Lost -> GameResult.Lost
        }

    val result: GameResult?
        get() = ending.takeIf { timeMs >= durationMillis }

    fun step(delta: Long) {
        if (delta <= 0L || timeMs >= durationMillis) return

        val elapsed = delta.coerceAtMost(durationMillis - timeMs)
        var remaining = elapsed
        while (remaining > 0L) {
            val substep = remaining.coerceAtMost(MaxSimulationStepMillis)
            move(substep)
            resolveCollisions()
            resolvePointerContacts()
            timeMs += substep
            remaining -= substep
        }
    }

    fun advance(delta: Long, speed: Float = 1f) {
        val scaledDelta = delta * speed.toDouble() + fractionalElapsedMs
        val wholeMilliseconds = scaledDelta.toLong()
        fractionalElapsedMs = scaledDelta - wholeMilliseconds
        step(wholeMilliseconds)
    }

    fun press(location: Offset) = movePointer(location)

    fun release() = movePointer(null)

    fun movePointer(location: Offset?) {
        if (timeMs >= durationMillis) return
        pointerLocation = location
        resolvePointerContacts()
    }

    /** Touches stop mattering once the game is won or lost, so that letting go cannot disturb the ending. */
    private fun resolvePointerContacts() {
        val location = pointerLocation
        val touching = if (location == null) emptySet() else taggedObjects
            .filter { it.rect().contains(location) }
            .toSet()
        val entered = touching - touchedObjects
        val exited = touchedObjects - touching
        touchedObjects = touching
        if (winState != WinState.Playing) return

        for (logic in logics) {
            val tapped = when (val trigger = logic.trigger) {
                is Trigger.Press -> entered.filter { it.matches(trigger.target) }
                is Trigger.Release -> exited.filter { it.matches(trigger.target) }
                else -> emptyList()
            }
            if (tapped.isNotEmpty()) runActions(logic, mapOf(Parameter.Tapped to tapped))
        }
    }

    private fun move(delta: Long) {
        val seconds = delta / 1000f
        for (objectState in taggedObjects) {
            val destination = objectState.destination
            if (destination == null) {
                objectState.offset += objectState.velocity * seconds
                continue
            }

            val distance = (destination - objectState.offset).getDistance()
            if (distance <= objectState.velocity.getDistance() * seconds) {
                objectState.offset = destination
                objectState.velocity = Offset.Zero
                objectState.destination = null
            } else {
                objectState.offset += objectState.velocity * seconds
            }
        }
    }

    /** The objects that set a trigger off are exactly the ones its [arguments] stand for. */
    private fun runActions(logic: Logic, arguments: Arguments) {
        val effects = logic.actions.flatMap { runAction(it, arguments) }
        onActivated(Activation(logic.id, sources = arguments.values.flatten().toSet(), effects))
    }

    private fun runAction(action: Action, arguments: Arguments): List<Effect> =
        when (action) {
            Action.Win -> {
                settle(WinState.Won)
                emptyList()
            }

            Action.Lose -> {
                settle(WinState.Lost)
                emptyList()
            }

            is Action.Move -> selected(action.mover, arguments).map { mover ->
                mover.velocity = dirVec(action.target) * action.speed.toFloat()
                mover.destination = null
                Effect(mover)
            }

            is Action.MoveTo -> forEachMoverAndTarget(action.mover, action.target, arguments) { mover, target ->
                moveTo(mover, target.offset, action.speed)
            }

            is Action.MoveWithin -> forEachMoverAndTarget(action.mover, action.target, arguments) { mover, target ->
                moveWithin(mover, target.rect(), action.speed)
            }
        }

    /** The first win or loss stands for the rest of the game. */
    private fun settle(outcome: WinState) {
        if (winState == WinState.Playing) winState = outcome
    }

    private fun matching(filter: TagFilter): List<ObjectState> =
        taggedObjects.filter { it.matches(filter) }

    private fun selected(selector: Selector, arguments: Arguments): List<ObjectState> = when (selector) {
        is TagFilter -> matching(selector)
        is Parameter -> arguments[selector].orEmpty()
    }

    private fun forEachMoverAndTarget(
        mover: Selector,
        target: Selector,
        arguments: Arguments,
        move: (mover: ObjectState, target: ObjectState) -> Unit,
    ): List<Effect> {
        val targets = selected(target, arguments)
        if (targets.isEmpty()) return emptyList()
        return selected(mover, arguments).map { selectedMover ->
            val selectedTarget = targets.random(random)
            move(selectedMover, selectedTarget)
            Effect(selectedMover, selectedTarget)
        }
    }

    private fun moveWithin(mover: ObjectState, bounds: Rect, speed: Int?) {
        val availableWidth = bounds.width - mover.bitmap.width
        val availableHeight = bounds.height - mover.bitmap.height
        if (availableWidth < 0f || availableHeight < 0f) return

        val destination = Offset(
            x = bounds.left + random.nextFloat() * availableWidth,
            y = bounds.top + random.nextFloat() * availableHeight,
        )
        moveTo(mover, destination, speed)
    }

    private fun moveTo(mover: ObjectState, destination: Offset, speed: Int?) {
        val difference = destination - mover.offset
        val distance = difference.getDistance()

        if (speed == null) {
            mover.offset = destination
            mover.velocity = Offset.Zero
            mover.destination = null
        } else if (distance == 0f) {
            mover.velocity = Offset.Zero
            mover.destination = null
        } else {
            mover.velocity = difference / distance * speed.toFloat()
            mover.destination = destination
        }
    }

    private fun resolveCollisions() {
        val currentOverlaps = buildSet {
            for (firstIndex in taggedObjects.indices) {
                val first = taggedObjects[firstIndex]
                for (secondIndex in firstIndex + 1 until taggedObjects.size) {
                    val second = taggedObjects[secondIndex]
                    if (first.rect().overlaps(second.rect())) add(Overlap(first, second))
                }
            }
        }
        val previousOverlaps = overlaps
        overlaps = currentOverlaps

        for (logic in logics) {
            val trigger = logic.trigger as? Trigger.Contact ?: continue
            val wereInContact = previousOverlaps.contacts(trigger)
            val areInContact = currentOverlaps.contacts(trigger)
            val triggered = when (trigger) {
                is Trigger.Collision -> areInContact - wereInContact.keys
                is Trigger.Separation -> wereInContact - areInContact.keys
            }
            for ((target, touching) in triggered) runActions(logic, contactArguments(target, touching))
        }
    }

    /** The second target objects in contact, each with the first target objects touching it. */
    private fun Set<Overlap>.contacts(trigger: Trigger.Contact): Map<ObjectState, List<ObjectState>> =
        matching(trigger.secondTarget)
            .associateWith { target ->
                mapNotNull { it.partnerOf(target) }.filter { it.matches(trigger.firstTarget) }
            }
            .filterValues { it.size >= trigger.firstTargetCount }

    private fun contactArguments(target: ObjectState, touching: List<ObjectState>): Arguments {
        val all = touching + target
        return mapOf(
            Parameter.SecondTarget to listOf(target),
            Parameter.FirstTargets to touching,
            Parameter.RandomFirstTarget to listOf(touching.random(random)),
            Parameter.AllTargets to all,
            Parameter.RandomTarget to listOf(all.random(random)),
        )
    }

    companion object {
        private const val MaxSimulationStepMillis = 4L
    }
}

/** The objects each [Parameter] stands for while a trigger's actions run. */
private typealias Arguments = Map<Parameter, List<ObjectState>>

private data class Overlap(val first: ObjectState, val second: ObjectState) {
    fun partnerOf(target: ObjectState): ObjectState? = when (target) {
        first -> second
        second -> first
        else -> null
    }
}

private fun dirVec(direction: Direction): Offset = when (direction) {
    Direction.N -> Offset(0f, -1f)
    Direction.E -> Offset(1f, 0f)
    Direction.S -> Offset(0f, 1f)
    Direction.W -> Offset(-1f, 0f)
}

class ObjectState(
    val bitmap: ImageBitmap,
    var offset: Offset,
    val tags: Set<LogicTag> = emptySet(),
    var velocity: Offset = Offset.Zero,
    var destination: Offset? = null,
) {
    fun rect(): Rect = Rect(offset, Size(bitmap.width.toFloat(), bitmap.height.toFloat()))

    fun matches(filter: TagFilter): Boolean = filter.matches(tags)
}

enum class WinState { Won, Playing, Lost }
