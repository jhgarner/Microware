package com.example.microware.editor

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.editor.logic.LogicEditToolbar
import com.example.microware.editor.logic.LogicEditorContent
import com.example.microware.editor.logic.LogicLook
import com.example.microware.editor.logic.rememberLogicEditorState
import com.example.microware.editor.logic.debug.DebugChips
import com.example.microware.editor.logic.debug.DebugStage
import com.example.microware.editor.logic.debug.DebugToolbar
import com.example.microware.editor.logic.debug.DebugWires
import com.example.microware.editor.logic.debug.LogicDebugger
import com.example.microware.editor.settings.GameSettingsEditor
import com.example.microware.editor.world.ObjectLook
import com.example.microware.editor.world.ObjectOrderEditor
import com.example.microware.editor.world.OnionSkinSlot
import com.example.microware.editor.world.WorldEditToolbar
import com.example.microware.editor.world.WorldEditorContent
import com.example.microware.editor.world.rememberWorldEditorState
import com.example.microware.game.events.GameEvents
import com.example.microware.game.events.LibraryEvent
import com.example.microware.game.model.Game
import com.example.microware.game.model.GameResult
import com.example.microware.game.model.Logic
import com.example.microware.guide.Landmark
import com.example.microware.guide.LocalGuide
import com.example.microware.guide.landmark
import com.example.microware.library.GlobalLogics
import com.example.microware.library.GlobalObjects
import com.example.microware.library.Library
import com.example.microware.library.LocalShelf
import com.example.microware.platform.SystemBackHandler
import com.example.microware.play.GameLoop
import com.example.microware.ui.components.BackButton
import com.example.microware.ui.components.DrawerSlideMillis
import com.example.microware.ui.components.HiddenToolbar
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.components.rememberToolbarState
import com.example.microware.ui.gestures.dragObserver
import com.example.microware.ui.icons.drawLogicIcon
import com.example.microware.ui.icons.drawObjectOrderIcon
import com.example.microware.ui.icons.drawPlayIcon
import com.example.microware.ui.icons.drawPublishIcon
import com.example.microware.ui.icons.drawSettingsIcon
import com.example.microware.ui.icons.drawWorldIcon
import com.example.microware.ui.layout.AlongToolbar
import com.example.microware.ui.layout.LocalToolbarSide
import com.example.microware.ui.layout.PagerAlongToolbar
import com.example.microware.ui.layout.StackScope
import com.example.microware.ui.layout.WithHeader
import com.example.microware.ui.layout.insets
import com.example.microware.ui.layout.slideOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

enum class GameEditorPage { World, Objects, Logic, Settings, Play, Publish }

@Composable
fun BoxWithConstraintsScope.GameEditor(
    game: Game,
    handler: (GameEvents) -> Unit,
    onBack: () -> Unit = {},
    publish: (@Composable (Game) -> Unit)?,
    onPlayed: (GameResult) -> Unit = {},
) {
    var page by remember { mutableStateOf(GameEditorPage.World) }
    var playSession by remember { mutableStateOf(0) }
    val worldEditorState = rememberWorldEditorState()
    val worldToolbar = rememberToolbarState(worldEditorState.dragController)
    val logicEditorState = rememberLogicEditorState()
    val debugger = remember { LogicDebugger() }
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = GameEditorPage.World.ordinal) {
        GameEditorPage.entries.size
    }

    LaunchedEffect(page) {
        pagerState.animateScrollToPage(
            page = page.ordinal,
            animationSpec = tween(durationMillis = 300),
        )
    }

    val toolbarPage = GameEditorPage.entries[pagerState.targetPage]

    fun openPage(selectedPage: GameEditorPage) {
        if (selectedPage == GameEditorPage.Play) playSession++
        page = selectedPage
    }

    fun debug(logic: Logic, from: Offset) {
        debugger.debug(logic.id, from)
        scope.launch {
            delay(DrawerSlideMillis.milliseconds)
            openPage(GameEditorPage.Play)
        }
    }
    SystemBackHandler(onBack = onBack)
    val activeDragController = when (toolbarPage) {
        GameEditorPage.World,
        GameEditorPage.Objects,
            -> worldEditorState.dragController

        GameEditorPage.Logic -> logicEditorState.dragController
        GameEditorPage.Play -> debugger.drag
        GameEditorPage.Settings, GameEditorPage.Publish -> null
    }
    Box(
        modifier = activeDragController?.let { Modifier.dragObserver(it) } ?: Modifier,
    ) {
        WithHeader(
            modifier = Modifier.fillMaxSize(),
            headerModifier = Modifier.background(Palette.OffWhite.color),
            header = {
                EditorTabs(
                    page = page,
                    canPublish = publish != null,
                    onBack = onBack,
                    onPageChange = ::openPage,
                )
            },
        ) {
            BoxWithConstraints {
                DebugStage(debugger, Modifier.matchParentSize().padding(insets.asPadding()))
                PagerAlongToolbar(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = false,
                ) { pageIndex ->
                    when (GameEditorPage.entries[pageIndex]) {
                        GameEditorPage.World -> WorldEditorContent(
                            world = game.world,
                            handler = handler,
                            state = worldEditorState,
                        )

                        GameEditorPage.Objects -> ObjectOrderEditor(
                            world = game.world,
                            handler = handler,
                            state = worldEditorState,
                        )

                        GameEditorPage.Logic -> LogicEditorContent(
                            logics = game.logics,
                            handler = handler,
                            state = logicEditorState,
                        )

                        GameEditorPage.Settings -> GameSettingsEditor(game, handler)

                        GameEditorPage.Play -> key(playSession) {
                            GameLoop(
                                game = game,
                                active = page == GameEditorPage.Play,
                                modifier = Modifier.landmark(Landmark.RunningGame).padding(insets.asPadding()),
                                onPlayed = onPlayed,
                                onActivated = debugger::light,
                            ) { player -> DebugWires(debugger, game.logics, player) }
                        }

                        GameEditorPage.Publish -> publish?.invoke(game)
                    }
                }
            }
        }
        when (toolbarPage) {
            GameEditorPage.World, GameEditorPage.Objects -> this@GameEditor.WorldEditToolbar(
                toolbar = worldToolbar,
                willBeDeleted = worldEditorState.mutableWillBeDeleted,
                onionSkin = worldEditorState.onionSkin,
                world = game.world,
                library = Library(
                    global = GlobalObjects,
                    look = ObjectLook,
                    local = LocalShelf(game.library.objects) { objects ->
                        handler(LibraryEvent { it.copy(objects = objects) })
                    },
                ),
                handler = handler,
                dragSource = when (toolbarPage) {
                    GameEditorPage.World -> worldEditorState.dragController
                    GameEditorPage.Objects -> null
                },
            )

            GameEditorPage.Logic -> this@GameEditor.LogicEditToolbar(
                dragController = logicEditorState.dragController,
                logics = game.logics,
                willBeDeleted = logicEditorState.willBeDeleted,
                usedTags = game.world.usedTags,
                library = Library(
                    global = GlobalLogics,
                    look = LogicLook,
                    local = LocalShelf(game.library.logics) { logics ->
                        handler(LibraryEvent { it.copy(logics = logics) })
                    },
                ),
                handler = handler,
                onDebug = ::debug.takeIf { LocalGuide.current == null },
            )

            GameEditorPage.Play -> this@GameEditor.DebugToolbar(debugger)

            GameEditorPage.Settings, GameEditorPage.Publish ->
                this@GameEditor.HiddenToolbar()
        }
        this@GameEditor.OnionSkinSlot(
            toolbar = worldToolbar,
            world = game.world,
            onionSkin = worldEditorState.onionSkin,
            available = LocalGuide.current == null &&
                    (toolbarPage == GameEditorPage.World || toolbarPage == GameEditorPage.Objects),
        )
        val side = LocalToolbarSide.current
        DebugChips(
            debugger = debugger,
            logics = game.logics,
            slide = { pagerState.slideOf(GameEditorPage.Play.ordinal, side) },
        )
    }
}

/** The back button and a tab for each page. */
@Composable
private fun StackScope.EditorTabs(
    page: GameEditorPage,
    canPublish: Boolean,
    onBack: () -> Unit,
    onPageChange: (GameEditorPage) -> Unit,
) {
    fun Modifier.tabLandmark(tab: GameEditorPage) = landmark(Landmark.EditorTab(tab).takeIf { tab != page })

    Box(Modifier.landmark(Landmark.Exit)) { BackButton("Back from game editor", onBack) }
    AlongToolbar(
        modifier = Modifier.weight(1f),
        arrangement = Arrangement.Center,
    ) {
        EditorTabButton(
            description = "Edit world",
            selected = page == GameEditorPage.World,
            modifier = Modifier.tabLandmark(GameEditorPage.World),
            onClick = { onPageChange(GameEditorPage.World) },
        ) { _ -> drawWorldIcon() }
        EditorTabButton(
            description = "Order objects",
            selected = page == GameEditorPage.Objects,
            modifier = Modifier.tabLandmark(GameEditorPage.Objects),
            onClick = { onPageChange(GameEditorPage.Objects) },
        ) { _ -> drawObjectOrderIcon() }
        EditorTabButton(
            description = "Edit logic",
            selected = page == GameEditorPage.Logic,
            modifier = Modifier.tabLandmark(GameEditorPage.Logic),
            onClick = { onPageChange(GameEditorPage.Logic) },
        ) { _ -> drawLogicIcon() }
        EditorTabButton(
            description = "Game settings",
            selected = page == GameEditorPage.Settings,
            modifier = Modifier.tabLandmark(GameEditorPage.Settings),
            onClick = { onPageChange(GameEditorPage.Settings) },
        ) { drawSettingsIcon(it) }
        EditorTabButton(
            description = "Play game",
            selected = page == GameEditorPage.Play,
            modifier = Modifier.tabLandmark(GameEditorPage.Play),
            onClick = { onPageChange(GameEditorPage.Play) },
        ) { _ -> drawPlayIcon() }
        EditorTabButton(
            description = "Publish Game",
            selected = page == GameEditorPage.Publish,
            modifier = Modifier.tabLandmark(GameEditorPage.Publish),
            enabled = canPublish,
            onClick = { onPageChange(GameEditorPage.Publish) },
        ) { drawPublishIcon(it) }
    }
}

@Composable
private fun StackScope.EditorTabButton(
    description: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
    icon: DrawScope.(Float) -> Unit,
) {
    IconButton(
        description = description,
        selected = selected,
        enabled = enabled,
        padding = 0.dp,
        modifier = modifier.weight(1f, fill = false).size(52.dp),
        onClick = onClick,
        icon = icon,
    )
}
