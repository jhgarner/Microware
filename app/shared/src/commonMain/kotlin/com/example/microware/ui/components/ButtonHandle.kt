package com.example.microware.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.zIndex
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.example.microware.Palette
import com.example.microware.editor.world.CreateTarget
import com.example.microware.library.LibraryTarget
import com.example.microware.ui.icons.ChevronDirection
import com.example.microware.ui.icons.ChevronIcon
import com.example.microware.ui.icons.drawEyeIcon
import com.example.microware.util.toPx

internal const val HandleMorphDurationMillis = 180

/** How far a resting handle tucks into its edge, in pixels. */
private const val RestingTuck = 16f

@Immutable
enum class HandleType(
    val foreground: Palette,
    val highlight: Palette,
    val slot: HandleSlot,
    val content: @Composable (Color) -> Unit,
) {
    Trash(
        foreground = Palette.Maroon,
        highlight = Palette.Red,
        slot = HandleSlot.Start,
        content = ::TrashControls,
    ),
    Create(
        foreground = Palette.Navy,
        highlight = Palette.Cyan,
        slot = HandleSlot.Middle,
        content = { CreateTarget(it, false) },
    ),
    Edit(
        foreground = Palette.Navy,
        highlight = Palette.Cyan,
        slot = HandleSlot.Middle,
        content = { CreateTarget(it, true) },
    ),
    View(
        foreground = Palette.Navy,
        highlight = Palette.Cyan,
        slot = HandleSlot.Middle,
        content = ::ViewTarget,
    ),
    Library(
        foreground = Palette.Forest,
        highlight = Palette.Green,
        slot = HandleSlot.End,
        content = ::LibraryTarget,
    ),
}

sealed interface HandleState {
    /** Out of sight beyond its edge. */
    data object Gone : HandleState

    /** Tucked partly into its edge, waiting to be tapped. */
    data class Resting(val onTap: () -> Unit) : HandleState

    /** All the way out, ready to be given whatever is being dragged. */
    data object Receiving : HandleState

    /**
     * Pulled across the screen by its open drawer, or past the far side when the drawer
     * [covered] it. Tapping it closes the drawer.
     */
    data class Open(val onClose: () -> Unit, val covered: Boolean = false) : HandleState
}

/**
 * A handle on the toolbar. A [floating] handle is a button of its own, while any other is
 * attached to its edge, where its drawer comes from.
 */
@Composable
fun BoxWithConstraintsScope.ButtonHandle(
    type: HandleType,
    state: HandleState = HandleState.Gone,
    highlight: Boolean = false,
    floating: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val frame = toolbarFrame()
    val slot = type.slot
    val edge = frame.edgeOf(slot)
    val out = frame.receivingRect(slot, floating, HandleSize.toPx())
    val target = frame.toScreen(
        when (state) {
            HandleState.Gone -> frame.hiddenAtEdge(slot, out)
            is HandleState.Resting -> frame.tuckedIntoEdge(slot, out, RestingTuck)
            HandleState.Receiving -> out
            is HandleState.Open if state.covered -> frame.pastFarSide(slot, out)
            is HandleState.Open -> frame.acrossScreen(slot, out)
        },
    )

    val hidden = frame.toScreen(frame.hiddenAtEdge(slot, out))

    val layer = LocalDrawerLayer.current
    var origin by remember { mutableStateOf<Offset?>(null) }
    LaunchedEffect(target, origin) {
        origin?.let { layer.move(slot, from = hidden.translate(it), target = target.translate(it)) }
    }
    val morphProgress = layer.morphProgression.getOrPut(slot) { Animatable(0f) }
    LaunchedEffect(floating) {
        morphProgress.animateTo(
            if (floating) 0f else 1f,
            tween(durationMillis = HandleMorphDurationMillis),
        )
    }

    Box(
        modifier = Modifier
            .zIndex(DrawerHandleZIndex)
            .align(AbsoluteAlignment.TopLeft)
            .onPlaced { origin = layer.originOf(it) }
            .placedWithin(layer, slot),
    ) {
        layer.rectOf(slot)?.let { rect ->
            HandleBody(type, state, highlight, edge, rect.size, morphProgress.value, modifier)
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun HandleBody(
    type: HandleType,
    state: HandleState,
    highlight: Boolean,
    edge: ScreenEdge,
    size: Size,
    morphProgress: Float,
    modifier: Modifier,
) {
    val sizeDp = with(LocalDensity.current) { size.toDpSize() }
    val cornerRadius = 8.dp.toPx()
    val morph = remember(edge, size, cornerRadius) {
        Morph(
            start = handlePolygon(size, cornerRadius, openEdge = null),
            end = handlePolygon(size, cornerRadius, openEdge = edge),
        )
    }
    val shape = MorphHandleShape(morph, morphProgress)
    val onClick = when (state) {
        is HandleState.Resting -> state.onTap
        is HandleState.Open -> state.onClose
        HandleState.Gone, HandleState.Receiving -> null
    }
    val foreground = if (highlight) type.highlight else type.foreground

    Box(
        modifier = Modifier
            .size(sizeDp)
            .then(modifier)
            .shadow(OverlayShadowElevation, shape)
            .background(Palette.OffWhite.color, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        HandleBorder(
            openEdge = edge,
            color = foreground.color,
            morphProgress = morphProgress,
        )
        Box(modifier = Modifier.size(HandleSize).align(edge.iconAlignment())) {
            val icon = if (state is HandleState.Open) HandleIcon.Close else HandleIcon.Of(type)
            updateTransition(icon, label = "handle icon").Crossfade(
                animationSpec = tween(durationMillis = 180),
                contentKey = HandleIcon::fadeKey,
            ) { shown ->
                when (shown) {
                    HandleIcon.Close -> ChevronIcon(direction = edge.chevronDirection(), color = foreground.color)
                    is HandleIcon.Of -> shown.type.content(foreground.color)
                }
            }
        }
    }
}

private sealed interface HandleIcon {
    data object Close : HandleIcon
    data class Of(val type: HandleType) : HandleIcon

    /** Icons fade into each other unless they share a key, as the plus and pencil do to morph instead. */
    val fadeKey: Any
        get() = when (this) {
            Close -> Close
            is Of -> if (type == HandleType.Edit) HandleType.Create else type
        }
}

@Composable
private fun ViewTarget(foreground: Color) {
    Canvas(Modifier.fillMaxSize().padding(12.dp)) { drawEyeIcon(openness = 1f, outline = foreground) }
}

/**
 * Places the handle in [slot] where [layer] has it, wherever the box holding this handle sits in
 * the layer. Reading the box's position while placing keeps the handle in step with it.
 */
private fun Modifier.placedWithin(layer: DrawerLayer, slot: HandleSlot) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) {
        val origin = coordinates?.let(layer::originOf) ?: Offset.Zero
        layer.rectOf(slot)?.let { placeable.place((it.topLeft - origin).round()) }
    }
}

/** Where a handle in [slot] sits when it is all the way out. */
private fun ToolbarFrame.receivingRect(slot: HandleSlot, floating: Boolean, handleSize: Float): Rect {
    val center = width / 2
    return when (slot) {
        HandleSlot.Start -> Rect(0f, height - bottom - handleSize, handleSize + left, height - bottom)
        HandleSlot.Middle if floating ->
            Rect(center - handleSize / 2, height - bottom - handleSize, center + handleSize / 2, height - bottom)

        HandleSlot.Middle ->
            Rect(center - handleSize / 2, height - bottom - handleSize, center + handleSize / 2, height)

        HandleSlot.End -> Rect(width - right - handleSize, height - bottom - handleSize, width, height - bottom)
    }
}

/** The edge a handle is attached to is open, so the handle looks like it grows out of the screen. */
private fun handlePolygon(size: Size, cornerRadius: Float, openEdge: ScreenEdge?) = RoundedPolygon(
    vertices = floatArrayOf(
        0f, 0f,
        size.width, 0f,
        size.width, size.height,
        0f, size.height,
    ),
    perVertexRounding = listOf(
        setOf(ScreenEdge.Left, ScreenEdge.Top),
        setOf(ScreenEdge.Top, ScreenEdge.Right),
        setOf(ScreenEdge.Right, ScreenEdge.Bottom),
        setOf(ScreenEdge.Bottom, ScreenEdge.Left),
    ).map { cornerEdges -> CornerRounding(if (openEdge in cornerEdges) 0f else cornerRadius) },
)

private class MorphHandleShape(
    private val morph: Morph,
    private val progress: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val cubics = morph.asCubics(progress)
        val first = cubics.first()
        val path = Path().apply {
            moveTo(first.anchor0X, first.anchor0Y)
            cubics.forEach { cubic ->
                cubicTo(
                    cubic.control0X,
                    cubic.control0Y,
                    cubic.control1X,
                    cubic.control1Y,
                    cubic.anchor1X,
                    cubic.anchor1Y,
                )
            }
            close()
        }
        return Outline.Generic(path)
    }
}

/** The icon sits at the end of the handle away from its edge, clear of the screen's insets. */
private fun ScreenEdge.iconAlignment(): Alignment = when (this) {
    ScreenEdge.Left -> AbsoluteAlignment.CenterRight
    ScreenEdge.Top -> Alignment.BottomCenter
    ScreenEdge.Right -> AbsoluteAlignment.CenterLeft
    ScreenEdge.Bottom -> Alignment.TopCenter
}

private fun ScreenEdge.chevronDirection() = when (this) {
    ScreenEdge.Left -> ChevronDirection.Left
    ScreenEdge.Top -> ChevronDirection.Up
    ScreenEdge.Right -> ChevronDirection.Right
    ScreenEdge.Bottom -> ChevronDirection.Down
}

@Composable
private fun HandleBorder(
    openEdge: ScreenEdge,
    color: Color,
    morphProgress: Float,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 2.dp.toPx()
        val inset = strokeWidth / 2f
        val radius = 8.dp.toPx().coerceAtMost(size.minDimension / 2f)

        drawRoundRect(
            color = color.copy(alpha = color.alpha * (1f - morphProgress)),
            topLeft = Offset(inset, inset),
            size = Size(size.width - strokeWidth, size.height - strokeWidth),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(strokeWidth),
        )
        drawPath(
            path = outlineWithout(openEdge, Rect(inset, inset, size.width - inset, size.height - inset), radius),
            color = color.copy(alpha = color.alpha * morphProgress),
            style = Stroke(strokeWidth),
        )
    }
}

/** The outline of [rect] with rounded corners, leaving out its side along [openEdge]. */
private fun outlineWithout(openEdge: ScreenEdge, rect: Rect, radius: Float): Path {
    val clockwiseCorners = listOf(rect.topLeft, rect.topRight, rect.bottomRight, rect.bottomLeft)
    val clockwiseSides = listOf(ScreenEdge.Top, ScreenEdge.Right, ScreenEdge.Bottom, ScreenEdge.Left)
    val open = clockwiseSides.indexOf(openEdge)
    fun corner(i: Int) = clockwiseCorners[i.mod(4)]
    fun Offset.towards(other: Offset) = this + (other - this) / (other - this).getDistance() * radius

    return Path().apply {
        corner(open + 1).let { moveTo(it.x, it.y) }
        for (i in open + 2..open + 3) {
            val start = corner(i).towards(corner(i - 1))
            val end = corner(i).towards(corner(i + 1))
            lineTo(start.x, start.y)
            quadraticTo(corner(i).x, corner(i).y, end.x, end.y)
        }
        corner(open).let { lineTo(it.x, it.y) }
    }
}
