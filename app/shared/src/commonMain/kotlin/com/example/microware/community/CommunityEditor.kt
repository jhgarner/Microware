package com.example.microware.community

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.microware.LocalUser
import com.example.microware.core.AvatarHeight
import com.example.microware.core.AvatarWidth
import com.example.microware.core.BannerHeight
import com.example.microware.core.BannerWidth
import com.example.microware.core.Model
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.Sprite.Companion.load
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.icons.drawQrCode
import com.example.microware.ui.icons.drawPlayIcon
import com.example.microware.ui.icons.drawSaveIcon
import com.example.microware.ui.icons.drawUserIcon
import com.example.microware.util.Id
import com.example.microware.util.Identifiable
import com.example.microware.util.insetPadding
import kotlinx.coroutines.launch

internal data class CommunityDraft(
    val serverId: Long?,
    val code: DurableId,
    val avatar: Avatar,
    val banner: Banner,
    val owned: Boolean,
    override val id: Id,
) : Identifiable<CommunityDraft> {
    override val self: CommunityDraft get() = this

    override fun newId(id: Id) = copy(id = id)
}

internal fun Model.CommunityMetadata.toCommunityDraft() = CommunityDraft(
    serverId = id,
    code = DurableId(code),
    avatar = Avatar(icon.load()),
    banner = Banner(banner.load()),
    owned = owned,
    id = Identifiable.nextId(),
)

internal fun newCommunityDraft() = CommunityDraft(
    serverId = null,
    code = DurableId(),
    avatar = Avatar(Sprite.empty(AvatarWidth, AvatarHeight)),
    banner = Banner(Sprite.empty(BannerWidth, BannerHeight)),
    owned = true,
    id = Identifiable.nextId(),
)

internal sealed interface CommunityTab {
    data object Share : CommunityTab
    data object Experiences : CommunityTab
    data object Members : CommunityTab
    data class Artwork(val style: CommunityArtwork) : CommunityTab
}

internal enum class CommunityArtwork { Avatar, Banner }

@Composable
internal fun CommunityEditor(
    draft: CommunityDraft,
    tab: CommunityTab,
    onTabChange: (CommunityTab) -> Unit,
    onChange: (CommunityDraft) -> Unit,
    onSave: suspend (CommunityDraft) -> Unit,
    onOpenExperience: (ExperienceDraft) -> Unit,
    onOpenMember: (communityId: Long, Member) -> Unit,
) {
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().insetPadding().height(72.dp),
        ) {
            IconButton(
                modifier = Modifier.size(64.dp),
                selected = tab == CommunityTab.Share,
                onClick = { onTabChange(CommunityTab.Share) },
            ) { drawQrCode() }
            IconButton(
                description = "Community experiences",
                modifier = Modifier.size(64.dp),
                selected = tab == CommunityTab.Experiences,
                onClick = { onTabChange(CommunityTab.Experiences) },
            ) { drawPlayIcon() }
            if (draft.serverId != null) {
                val currentUser = LocalUser.current
                IconButton(
                    description = "Community members",
                    modifier = Modifier.size(64.dp),
                    selected = tab == CommunityTab.Members,
                    onClick = { onTabChange(CommunityTab.Members) },
                ) { drawUserIcon(currentUser) }
            }
            for (artwork in CommunityArtwork.entries) {
                ArtworkButton(
                    description = "Community ${artwork.name.lowercase()}",
                    sprite = draft.sprite(artwork),
                    selected = tab == CommunityTab.Artwork(artwork),
                    onClick = { onTabChange(CommunityTab.Artwork(artwork)) },
                )
            }

            if (draft.owned) {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                    IconButton(
                        description = "Save community",
                        modifier = Modifier.size(64.dp),
                        onClick = { scope.launch { onSave(draft) } },
                    ) {
                        drawSaveIcon(it)
                    }
                }
            }
        }

        when (tab) {
            CommunityTab.Share -> Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DurableIdQrCode(
                    durableId = draft.code,
                    modifier = Modifier.aspectRatio(1f).fillMaxWidth().padding(12.dp),
                )
                SelectionContainer {
                    BasicText(
                        durableIdToEmojis(draft.code),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(),
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }

            is CommunityTab.Artwork -> ArtworkCanvas(
                sprite = draft.sprite(tab.style),
                editorKey = draft.id,
                onEdit = { edited: Sprite -> onChange(draft.withArtwork(tab.style, edited)) }
                    .takeIf { draft.owned },
                modifier = Modifier.weight(1f),
            )

            CommunityTab.Experiences -> draft.serverId?.let { communityId ->
                CommunityExperiences(communityId, draft.owned, onOpenExperience)
            }

            CommunityTab.Members -> draft.serverId?.let { communityId ->
                CommunityMembers(communityId, draft.owned) { onOpenMember(communityId, it) }
            }
        }
    }
}

private fun CommunityDraft.sprite(artwork: CommunityArtwork) = when (artwork) {
    CommunityArtwork.Avatar -> avatar.sprite
    CommunityArtwork.Banner -> banner.sprite
}

private fun CommunityDraft.withArtwork(artwork: CommunityArtwork, sprite: Sprite) = when (artwork) {
    CommunityArtwork.Avatar -> copy(avatar = Avatar(sprite))
    CommunityArtwork.Banner -> copy(banner = Banner(sprite))
}

@Composable
private fun ArtworkButton(
    description: String,
    sprite: Sprite,
    selected: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        description = description,
        modifier = Modifier.size(64.dp),
        selected = selected,
        onClick = onClick,
    ) {
        drawFitted(sprite)
    }
}
