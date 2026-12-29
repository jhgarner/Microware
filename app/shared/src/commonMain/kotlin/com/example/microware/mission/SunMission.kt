package com.example.microware.mission

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.microware.Palette
import com.example.microware.editor.sprite.Cell
import com.example.microware.editor.sprite.goal.DrawingGoal
import com.example.microware.editor.sprite.goal.DrawingStep
import com.example.microware.game.model.Action
import com.example.microware.game.model.Game
import com.example.microware.game.model.Logic
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Obj
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.game.model.World
import com.example.microware.game.model.WorldHeight
import com.example.microware.game.model.WorldWidth
import kotlin.math.abs
import kotlin.math.hypot
import kotlinx.collections.immutable.persistentListOf

private const val SunSize = 48

/** The outline of the sun's top left quarter, which is all that has to be drawn by hand. */
private val SunQuarter = sketch(SunSize, SunSize) { x, y ->
    val fromCenter = hypot(x, y)
    val isRay = fromCenter > 18f && (minOf(abs(x), abs(y)) < 2f || (abs(x - y) < 2f && fromCenter < 24f))
    if (x < 0f && y < 0f && (isRay || fromCenter in 14f..15f)) Palette.Orange else Palette.Clear
}

private val Sun = DrawingPlan(
    goal = DrawingGoal(
        traced = SunQuarter,
        steps = listOf(
            DrawingStep.Mirror.Across,
            DrawingStep.Mirror.Down,
            DrawingStep.Fill(Cell(SunSize / 2, SunSize / 2), Palette.Yellow),
        ),
    ),
    tag = LogicTag(8),
    area = Rect(center = Offset(64f, 96f), radius = 28f),
)

private class Cloud(private val x: Float, private val y: Float) {
    private val puffs = listOf(Offset(-11f, 2f) to 6f, Offset(-2f, -2f) to 9f, Offset(9f, 1f) to 7f)

    fun covers(x: Float, y: Float) =
        y - this.y < 5f && puffs.any { (at, radius) -> hypot(x - this.x - at.x, y - this.y - at.y) < radius }
}

private val Clouds = listOf(Cloud(-38f, -96f), Cloud(36f, -80f), Cloud(-30f, 34f), Cloud(34f, 62f), Cloud(-24f, 100f))

private val Sky = Obj(
    offset = Offset.Zero,
    sprite = sketch(WorldWidth, WorldHeight) { x, y ->
        if (Clouds.any { it.covers(x, y) }) Palette.OffWhite else Palette.Cyan
    },
)

private val WinOnTap = Logic(
    trigger = Trigger.Release(TagFilter(Sun.tag)),
    actions = listOf(Action.Win),
)

/** The sun is smaller than in the game, as its rays would not fit otherwise. */
private val TapSun = missionBanner(
    backdrop { x, y ->
        if (Cloud(-40f, 4f).covers(x, y) || Cloud(42f, -3f).covers(x, y)) Palette.OffWhite else Palette.Cyan
    },
    sketch(width = 32, height = 32) { x, y ->
        val fromCenter = hypot(x, y)
        when {
            fromCenter < 9f -> Palette.Yellow
            fromCenter < 10f -> Palette.Orange
            fromCenter > 12f && (minOf(abs(x), abs(y)) < 1f || abs(abs(x) - abs(y)) < 1f) -> Palette.Orange
            else -> Palette.Clear
        }
    }.at(64, 16),
    *pressAt(64, 16, radius = 13f),
)

/**
 * Tapping the sun wins, so all there is to do is draw it. This teaches the sprite editor: making room
 * with the resize tool, zooming, drawing one quarter, mirroring that twice by copying it, and filling
 * in the rest with the bucket. Then it only has to be tagged and moved into place.
 */
val SunMission = Mission(
    id = "sun",
    banner = TapSun,
    start = Game(world = World(persistentListOf(Sky)), logics = persistentListOf(WinOnTap)),
    parts = listOf(Sun),
)
