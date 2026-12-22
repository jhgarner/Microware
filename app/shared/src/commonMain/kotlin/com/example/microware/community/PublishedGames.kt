package com.example.microware.community

import androidx.compose.foundation.layout.padding
import com.example.microware.games.keepInGamesLibrary
import com.example.microware.library.libraryHandle
import com.example.microware.ui.components.Toolbar
import com.example.microware.ui.components.rememberToolbarState
import com.example.microware.ui.components.toolbarClearance
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.core.Model
import com.example.microware.game.model.Game
import com.example.microware.game.model.fromModel
import com.example.microware.games.GamePreview
import com.example.microware.games.GamesLibrary
import com.example.microware.ui.components.Grid
import com.example.microware.ui.components.HandleSize
import com.example.microware.ui.components.LoadingContent
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.dragObserver
import com.example.microware.ui.layout.StackScope
import com.example.microware.util.Id
import com.example.microware.util.attempt
import com.example.microware.util.insetPadding
import com.example.microware.util.produceLoadable
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.launch

/**
 * A page of games published to a community under [header], which anyone can drag into their
 * library. When [remove] is given, they can also be dragged to the trash to take them out of the
 * community. The page fills the screen so its handles sit against the screen's edges.
 */
@Composable
internal fun PublishedGames(
    key: Any,
    load: suspend () -> List<Model.Game>,
    remove: (suspend (gameId: Long) -> HttpStatusCode)?,
    onBack: () -> Unit,
    header: @Composable StackScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val dragController = remember { DragController<Game>() }
    var removed by remember { mutableStateOf(setOf<Id>()) }
    var wouldRemove by remember { mutableStateOf(false) }
    val ghostAlpha by animateFloatAsState(
        if (wouldRemove) .5f else 1f,
        tween(durationMillis = 180),
    )
    val games = produceLoadable(key) {
        load().map { it.fromModel() }
    }

    BoxWithConstraints(Modifier.fillMaxSize().dragObserver(dragController)) {
        val toolbar = rememberToolbarState(dragController)
        WithCommunityHeader(onBack, header) {
            LoadingContent(
                games,
                Modifier
                    .fillMaxSize()
                    .insetPadding()
                    .then(if (remove != null) Modifier.padding(toolbarClearance(HandleSize)) else Modifier),
            ) { loaded ->
                Grid(
                    items = loaded.filterNot { it.id in removed },
                    itemSize = DpSize(128.dp, 256.dp),
                    dragSource = dragController,
                    dragTarget = dragController,
                    onMove = { _, _ -> },
                    showsGhost = true,
                    ghostAlpha = ghostAlpha,
                    preview = { GamePreview(it) },
                )
            }
        }

        Toolbar(
            state = toolbar,
            trash = remove?.let {
                removeHandle(
                    wouldRemove = { wouldRemove = it },
                    onRemove = { game ->
                        removed += game.id
                        scope.launch {
                            val status = game.dbId?.let { attempt { remove(it) } }
                            if (status != HttpStatusCode.OK) removed -= game.id
                        }
                    },
                )
            },
            library = libraryHandle(toolbar, GamesLibrary, source = null, keep = ::keepInGamesLibrary),
        )
    }
}
