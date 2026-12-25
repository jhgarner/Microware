package com.example.microware.community

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.microware.game.sprite.drawFitted
import com.example.microware.getExperienceGames
import com.example.microware.saveExperienceMetadata
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.components.IconCheckbox
import com.example.microware.ui.icons.drawPlayIcon
import com.example.microware.ui.icons.drawPublishIcon
import com.example.microware.ui.icons.drawWorldIcon
import com.example.microware.ui.layout.LocalInsets
import com.example.microware.ui.layout.StackScope
import com.example.microware.ui.layout.insets
import com.example.microware.unpublishGame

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
    onBack: () -> Unit,
) {
    var tab by remember(draft.id) { mutableStateOf<ExperienceTab>(ExperienceTab.Settings) }
    val gamesTab = draft.serverId
        ?.takeIf { owned || draft.playable }
        ?.let(ExperienceTab::Games)
    val header: @Composable StackScope.() -> Unit = {
        ExperienceTabs(draft, tab, gamesTab, onTabChange = { tab = it })
    }

    when (val tab = tab) {
        ExperienceTab.Settings -> WithCommunityHeader(onBack, header) {
            ExperienceSettings(draft, editable = owned, onChange, onSaved)
        }

        is ExperienceTab.Games -> PublishedGames(
            key = tab.experienceId,
            load = { getExperienceGames(tab.experienceId) },
            remove = if (owned) { gameId -> unpublishGame(tab.experienceId, gameId) } else null,
            onBack = onBack,
            header = header,
        )
    }
}

@Composable
private fun ExperienceTabs(
    draft: ExperienceDraft,
    tab: ExperienceTab,
    gamesTab: ExperienceTab.Games?,
    onTabChange: (ExperienceTab) -> Unit,
) {
    IconButton(
        description = "Experience settings",
        modifier = Modifier.size(64.dp),
        selected = tab == ExperienceTab.Settings,
        onClick = { onTabChange(ExperienceTab.Settings) },
    ) { drawFitted(draft.banner.sprite) }
    if (gamesTab != null) {
        IconButton(
            description = "Experience games",
            modifier = Modifier.size(64.dp),
            selected = tab == gamesTab,
            onClick = { onTabChange(gamesTab) },
        ) { drawWorldIcon() }
    }
}

@Composable
private fun ExperienceSettings(
    draft: ExperienceDraft,
    editable: Boolean,
    onChange: (ExperienceDraft) -> Unit,
    onSaved: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(top = insets.topDp())) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp)) {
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
        CompositionLocalProvider(LocalInsets provides insets.except(WindowInsetsSides.Top)) {
            ArtworkCanvas(
                sprite = draft.banner.sprite,
                editorKey = draft.id,
                editing = ArtworkEditing(
                    edit = { banner -> onChange(draft.copy(banner = Banner(banner))) },
                    save = {
                        draft.save()
                        onSaved()
                    },
                ).takeIf { editable },
                modifier = Modifier.weight(1f),
            )
        }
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
