package com.example.microware.community

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.microware.game.sprite.Sprite
import com.example.microware.getExperienceGames
import com.example.microware.saveExperienceMetadata
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.components.IconCheckbox
import com.example.microware.ui.icons.drawPlayIcon
import com.example.microware.ui.icons.drawPublishIcon
import com.example.microware.ui.icons.drawSaveIcon
import com.example.microware.ui.icons.drawWorldIcon
import com.example.microware.unpublishGame
import com.example.microware.util.insetPadding
import kotlinx.coroutines.launch

private sealed interface ExperienceTab {
    data object Settings : ExperienceTab
    data class Games(val experienceId: Long) : ExperienceTab
}

/**
 * Everyone in the community can look at an experience, and at its games while it can be played.
 * Only the community's owner can change it, see the games of one that can't be played, and
 * take games out of it.
 */
@Composable
internal fun ExperiencePage(
    draft: ExperienceDraft,
    owned: Boolean,
    onChange: (ExperienceDraft) -> Unit,
    onSaved: () -> Unit,
) {
    var tab by remember(draft.id) { mutableStateOf<ExperienceTab>(ExperienceTab.Settings) }
    val gamesTab = draft.serverId
        ?.takeIf { owned || draft.playable }
        ?.let(ExperienceTab::Games)
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().insetPadding()) {
        Row(Modifier.fillMaxWidth().height(72.dp)) {
            IconButton(
                description = "Experience settings",
                modifier = Modifier.size(64.dp),
                selected = tab == ExperienceTab.Settings,
                onClick = { tab = ExperienceTab.Settings },
            ) { drawFitted(draft.banner.sprite) }
            if (gamesTab != null) {
                IconButton(
                    description = "Experience games",
                    modifier = Modifier.size(64.dp),
                    selected = tab == gamesTab,
                    onClick = { tab = gamesTab },
                ) { drawWorldIcon() }
            }
            Spacer(Modifier.weight(1f))
            if (owned) {
                IconButton(
                    description = "Save experience",
                    modifier = Modifier.size(64.dp),
                    onClick = {
                        scope.launch {
                            draft.save()
                            onSaved()
                        }
                    },
                ) { drawSaveIcon(it) }
            }
        }

        when (val tab = tab) {
            ExperienceTab.Settings -> ExperienceSettings(draft, editable = owned, onChange)
            is ExperienceTab.Games -> PublishedGames(
                key = tab.experienceId,
                load = { getExperienceGames(tab.experienceId) },
                remove = if (owned) { gameId -> unpublishGame(tab.experienceId, gameId) } else null,
            )
        }
    }
}

@Composable
private fun ExperienceSettings(
    draft: ExperienceDraft,
    editable: Boolean,
    onChange: (ExperienceDraft) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(64.dp)) {
            IconCheckbox(
                description = "Allow publishing into experience",
                checked = draft.publishable,
                onCheckedChange = { publishable: Boolean ->
                    onChange(draft.copy(publishable = publishable))
                }.takeIf { editable },
                modifier = Modifier.size(width = 104.dp, height = 64.dp),
            ) { drawPublishIcon() }
            IconCheckbox(
                description = "Allow playing experience",
                checked = draft.playable,
                onCheckedChange = { playable: Boolean ->
                    onChange(draft.copy(playable = playable))
                }.takeIf { editable },
                modifier = Modifier.size(width = 104.dp, height = 64.dp),
            ) { drawPlayIcon() }
        }
        ArtworkCanvas(
            sprite = draft.banner.sprite,
            editorKey = draft.id,
            onEdit = { banner: Sprite -> onChange(draft.copy(banner = Banner(banner))) }.takeIf { editable },
            modifier = Modifier.weight(1f),
        )
    }
}

private suspend fun ExperienceDraft.save() {
    saveExperienceMetadata(
        id = serverId,
        communityId = communityId,
        banner = banner,
        playable = playable,
        publishable = publishable,
    )
}
