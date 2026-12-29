package com.example.microware.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.microware.LocalUser
import com.example.microware.Palette
import com.example.microware.User
import com.example.microware.community.Communities
import com.example.microware.editor.GameEditor
import com.example.microware.game.events.GamesEvent.Companion.forGame
import com.example.microware.game.model.Game
import com.example.microware.games.GamesPage
import com.example.microware.games.store.SavedGames
import com.example.microware.games.store.GameStore
import com.example.microware.mission.CompletedMissions
import com.example.microware.mission.MissionsPage
import com.example.microware.play.PlayPage
import com.example.microware.ui.components.Overlay
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import com.example.microware.ui.layout.LocalToolbarSide
import com.example.microware.ui.layout.ToolbarSide
import com.example.microware.util.Id

@Composable
fun App() {
    MaterialTheme {
        BoxWithConstraints(
            modifier = Modifier
                .background(Palette.OffWhite.color)
                .fillMaxSize(),
        ) {
            val gameStoreScope = rememberCoroutineScope()
            val gameStore = remember {
                GameStore(
                    savedGames = SavedGames,
                    scope = gameStoreScope,
                )
            }
            val publisher = remember { GamePublisher(gameStore, gameStoreScope) }
            val gameState by gameStore.state.collectAsState()
            val isNewcomer = gameState.games.isEmpty() && CompletedMissions.isEmpty()
            fun saveCopy(game: Game) =
                gameStore.dispatch { games -> games.adding(game.copy(dbId = null).newId()) }
            var selectedGameId by remember { mutableStateOf<Id?>(null) }

            CompositionLocalProvider(
                LocalInsets provides Insets.new(),
                LocalToolbarSide provides ToolbarSide.of(maxWidth, maxHeight),
                LocalUser provides remember { User.loadOrCreate() },
            ) {
                var navigation by remember { mutableStateOf<HomeNavigation?>(null) }
                when (navigation) {
                    null -> Home(suggestMissions = isNewcomer) { navigation = it }
                    HomeNavigation.Editor -> {
                        val gameId = selectedGameId
                        val game = gameId?.let { id ->
                            gameState.games.firstOrNull { it.id == id }
                        }
                        val gameIndex = gameId?.let { id ->
                            gameState.games.indexOfFirst { it.id == id }
                        }
                        if (game == null || gameIndex == null) {
                            GamesPage(
                                games = gameState.games,
                                selectGame = { selectedGameId = it },
                                handler = gameStore::dispatch,
                                onBack = { navigation = null },
                            )
                        } else {
                            GameEditor(
                                game = game,
                                handler = { event -> gameStore.dispatch(event.forGame(gameIndex)) },
                                onBack = { selectedGameId = null },
                                publish = { PublishGame(it, publisher) },
                            )
                        }
                    }

                    HomeNavigation.Play -> PlayPage(
                        onBack = { navigation = null },
                        onSaveGame = ::saveCopy,
                    )

                    HomeNavigation.Missions -> MissionsPage(
                        suggestFirst = isNewcomer,
                        onBack = { navigation = null },
                        onSaveGame = ::saveCopy,
                    )

                    HomeNavigation.Community -> Communities(onBack = { navigation = null })
                }
            }
            Overlay()
        }
    }
}
