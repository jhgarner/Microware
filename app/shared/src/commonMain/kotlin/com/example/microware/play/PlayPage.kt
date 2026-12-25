package com.example.microware.play

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.microware.community.Banner
import com.example.microware.community.defaultBanner
import com.example.microware.game.model.Game
import com.example.microware.game.model.fromModel
import com.example.microware.game.sprite.Sprite.Companion.load
import com.example.microware.getCommunityMetadata
import com.example.microware.getExperienceGames
import com.example.microware.getExperienceMetadatas
import com.example.microware.platform.SystemBackHandler
import com.example.microware.util.Loadable
import com.example.microware.util.attempt
import com.example.microware.util.map
import com.example.microware.util.produceLoadable
import kotlinx.coroutines.launch

private data class ExperienceRun(val experience: PlayExperienceMetadata, val session: PlaySession)

@Composable
fun PlayPage(onBack: () -> Unit, onSaveGame: (Game) -> Unit) {
    val experiences = produceLoadable {
        getCommunityMetadata().flatMap { community ->
            attempt {
                getExperienceMetadatas(community.id).filter { it.playable }.map { metadata ->
                    PlayExperienceMetadata(
                        id = metadata.id,
                        banner = runCatching { Banner(metadata.banner.load()) }.getOrElse { defaultBanner() },
                    )
                }
            }.orEmpty()
        }
    }

    PlayPage(experiences, onBack, onSaveGame) { metadata ->
        attempt { getExperienceGames(metadata.id).map { it.fromModel() } }.orEmpty()
    }
}

@Composable
fun PlayPage(
    experiences: List<Experience>,
    onBack: () -> Unit,
    onSaveGame: (Game) -> Unit,
) {
    val metadata = experiences.mapIndexed { index, experience ->
        PlayExperienceMetadata(
            id = index.toLong(),
            banner = experience.banner,
            gameCount = experience.games.size,
        )
    }
    PlayPage(Loadable.Loaded(metadata), onBack, onSaveGame) { selection ->
        experiences[selection.id.toInt()].games
    }
}

@Composable
internal fun PlayPage(
    experiences: Loadable<List<PlayExperienceMetadata>>,
    onBack: () -> Unit,
    onSaveGame: (Game) -> Unit,
    loadGames: suspend (PlayExperienceMetadata) -> List<Game>,
) {
    var run by remember { mutableStateOf<ExperienceRun?>(null) }
    var loadingExperience by remember { mutableStateOf<Long?>(null) }
    var emptyExperiences by remember(experiences) { mutableStateOf(emptySet<Long>()) }
    val scope = rememberCoroutineScope()
    val currentRun = run
    if (currentRun == null) {
        SystemBackHandler(onBack = onBack)
        PickExperience(
            experiences = experiences.map { loaded ->
                loaded.map { metadata ->
                    if (metadata.id in emptyExperiences) metadata.copy(gameCount = 0) else metadata
                }
            },
            onBack = onBack,
            loading = loadingExperience != null,
        ) { selection ->
            loadingExperience = selection.id
            scope.launch {
                val games = loadGames(selection)
                loadingExperience = null
                if (games.isEmpty()) {
                    emptyExperiences = emptyExperiences + selection.id
                } else {
                    run = ExperienceRun(selection, PlaySession(games))
                }
            }
        }
    } else {
        val runScope = rememberCoroutineScope()
        PlayScreen(
            session = currentRun.session,
            onExit = { run = null },
            onSaveGame = onSaveGame,
            onReplay = {
                runScope.launch {
                    val games = loadGames(currentRun.experience)
                    if (games.isNotEmpty()) {
                        run = currentRun.copy(session = PlaySession(games))
                    }
                }
            },
        )
    }
}
