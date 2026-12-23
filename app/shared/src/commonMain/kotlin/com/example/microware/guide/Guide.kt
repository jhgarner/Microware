package com.example.microware.guide

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import com.example.microware.game.sprite.Sprite

/** A gesture to make next. */
sealed interface Cue {
    /** Where the gesture has to begin. */
    val start: Landmark
    val landmarks: Set<Landmark> get() = setOf(start)

    data class Tap(override val start: Landmark) : Cue

    /** Draws something like the [sketch], with any of the [tools]. */
    data class Scribble(
        override val start: Landmark,
        val sketch: Sprite,
        val tools: Set<Landmark>,
    ) : Cue

    data class Slide(override val start: Landmark) : Cue
    data class Drag(override val start: Landmark, val end: Landmark) : Cue {
        override val landmarks = setOf(start, end)
    }

    /** Anything goes, without a hint. */
    data class Play(override val start: Landmark) : Cue
}

/**
 * One thing to get done. The first cue in the [route] whose landmarks are all on screen is the one
 * to follow, so someone who strays, such as by going back, is led on from wherever they end up.
 *
 * Anything [free] can be used whenever it is on screen. A [sketch] shows what to draw, and a
 * [dropArea] shows where in the world to put it.
 */
data class Step(
    val route: List<Cue>,
    val free: Set<Landmark> = emptySet(),
    val sketch: Sprite? = null,
    val dropArea: Rect? = null,
)

internal data class Place(val surface: GuideSurfaceState, val bounds: Rect, val owner: Any)

/**
 * Leads the way through the editor. While a guide is provided as [LocalGuide], each [GuideSurface]
 * lights up only what [nextStep] needs and refuses every other touch.
 */
@Stable
class Guide(nextStep: () -> Step) {
    private val places = mutableStateMapOf<Landmark, Place>()

    val step: Step by derivedStateOf(nextStep)

    val cue: Cue? by derivedStateOf {
        step.route.firstOrNull { cue -> cue.landmarks.all(places::containsKey) }
    }

    private val scribble get() = cue as? Cue.Scribble

    val sketch: Sprite? get() = scribble?.sketch ?: step.sketch

    private val usable: Set<Landmark>
        get() = step.free + scribble?.tools.orEmpty() + Landmark.Exit + setOfNotNull(cue?.start)

    internal fun locate(landmark: Landmark, place: Place) {
        places[landmark] = place
    }

    internal fun forget(landmark: Landmark, owner: Any) {
        if (places[landmark]?.owner === owner) places -= landmark
    }

    internal fun placeOf(landmark: Landmark): Place? = places[landmark]

    internal fun boundsOf(landmark: Landmark, surface: GuideSurfaceState): Rect? =
        placeOf(landmark)?.takeIf { it.surface === surface }?.bounds

    internal fun usableIn(surface: GuideSurfaceState): List<Rect> =
        usable.mapNotNull { boundsOf(it, surface) }

    internal fun litIn(surface: GuideSurfaceState): List<Rect> =
        (usable + cue?.landmarks.orEmpty()).mapNotNull { boundsOf(it, surface) }
}

val LocalGuide = staticCompositionLocalOf<Guide?> { null }
