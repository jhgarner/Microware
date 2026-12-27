package com.example.microware.mission

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.microware.Palette
import com.example.microware.game.model.Action
import com.example.microware.game.model.Game
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Obj
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.game.model.World
import com.example.microware.game.model.WorldHeight
import com.example.microware.game.model.WorldWidth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.collections.immutable.persistentListOf

private const val GroundHeight = 48
private const val VinesHeight = WorldHeight - GroundHeight

/** Dangling vines with gaps in between, since a tiger that can't be seen can't be found. */
private val Vines = Obj(
    offset = Offset.Zero,
    sprite = sketch(WorldWidth, VinesHeight, ::paintVines),
)

private fun paintVines(x: Float, y: Float): Palette {
    val sway = 3f * sin(y * 2 * PI.toFloat() / 52f)
    val strand = (x + sway + WorldWidth).mod(16f) - 8f
    val leaf = (y + VinesHeight).mod(14f) - 7f
    return when {
        abs(strand) < 1.5f -> Palette.Forest
        hypot(strand - 3.5f, leaf * 1.2f) < 4f -> Palette.Green
        hypot(strand + 3.5f, (abs(leaf) - 7f) * 1.2f) < 4f -> Palette.Forest
        else -> Palette.Clear
    }
}

/**
 * Hides the tiger that waits to be revealed. It stays clear of the vines, as the hidden tiger could
 * otherwise end up behind it.
 */
private val Ground = Obj(
    offset = Offset(0f, VinesHeight.toFloat()),
    sprite = sketch(WorldWidth, GroundHeight) { x, y ->
        val fromTop = y + GroundHeight / 2f
        when {
            fromTop < 5f + 2f * abs(x.mod(8f) - 4f) / 4f -> Palette.Forest
            else -> Palette.Rust
        }
    },
)

private val TagVines = TagPlan(Vines, LogicTag(26))

private val Tiger = ObjectPlan(
    tag = LogicTag(8),
    sketch = sketch(paint = ::paintTiger),
    area = Rect(left = 20f, top = 24f, right = 108f, bottom = 184f),
)

private fun paintTiger(x: Float, y: Float): Palette {
    val isEar = hypot(abs(x) - 6.5f, y + 6.5f) < 3f
    val isStripe = (abs(x) > 5f && y.mod(4f) < 1.5f) || (abs(x) < 1f && y < -4f)
    return when {
        hypot(x, y - 1f) > 9f -> if (isEar) Palette.Orange else Palette.Clear
        hypot(abs(x) - 3.5f, y + 1f) < 1.5f -> Palette.Black
        abs(x) < 2f && y in 2f..4f -> Palette.Black
        hypot(x, y - 5f) < 4f -> Palette.OffWhite
        isStripe -> Palette.Black
        else -> Palette.Orange
    }
}

/** Has to end up entirely within the ground. */
private val FrontTiger = CopyPlan(
    original = Tiger,
    tag = LogicTag(24),
    area = Rect(
        left = 14f,
        top = VinesHeight + 11f,
        right = WorldWidth - 14f,
        bottom = WorldHeight - 11f,
    ),
)

private val Hide = RulePlan(
    trigger = Trigger.Start,
    actions = listOf(Action.MoveWithin(TagFilter(Tiger.tag), TagFilter(TagVines.tag), speed = null)),
    speeds = Instant..Instant,
)

private val Reveal = RulePlan(
    trigger = Trigger.Release(TagFilter(Tiger.tag)),
    actions = listOf(
        Action.MoveTo(TagFilter(FrontTiger.tag), TagFilter(Tiger.tag), speed = null),
        Action.Win,
    ),
    speeds = Instant..Instant,
)

private val Vine = sketch(width = 16, height = 32) { x, y -> paintVines(x + 8f, y) }

/** Peeks out between two vines, larger than in the game so that its face is easy to make out. */
private val FindTiger = missionBanner(
    backdrop { _, _ -> Palette.Tan },
    Vines.sprite.at(64, 16),
    sketch(width = 32, height = 32) { x, y -> paintTiger(x / 1.5f, y / 1.5f) }.at(64, 16),
    Vine.at(48, 16),
    Vine.at(82, 16),
    *pressAt(77, 19, radius = 6f),
)

/**
 * Tapping the tiger hiding behind some vines brings it out in front, which teaches layers, random
 * places and making copies with the library. There are really two tigers: the one in front waits
 * behind the ground until it can cover the one that was found.
 */
val HideMission = Mission(
    id = "hide",
    banner = FindTiger,
    start = Game(world = World(persistentListOf(Vines, Ground)), logics = persistentListOf()),
    parts = listOf(
        TagVines,
        Tiger,
        FrontTiger,
        LayerPlan(Tiger.tag, front = Vines),
        LayerPlan(FrontTiger.tag, front = Ground, back = Vines),
        Hide,
        Reveal,
    ),
)
