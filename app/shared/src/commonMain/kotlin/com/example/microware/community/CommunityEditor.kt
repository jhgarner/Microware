package com.example.microware.community

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.microware.LocalUser
import com.example.microware.core.AvatarHeight
import com.example.microware.core.AvatarWidth
import com.example.microware.core.BannerHeight
import com.example.microware.core.BannerWidth
import com.example.microware.core.Model
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.Sprite.Companion.load
import com.example.microware.game.sprite.drawFitted
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.icons.drawPlayIcon
import com.example.microware.ui.icons.drawQrCode
import com.example.microware.ui.icons.drawUserIcon
import com.example.microware.ui.layout.StackScope
import com.example.microware.ui.layout.TowardToolbar
import com.example.microware.ui.layout.insets
import com.example.microware.util.Id
import com.example.microware.util.Identifiable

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

internal fun CommunityDraft.toModel(serverId: Long) = Model.CommunityMetadata(
    serverId,
    code.bits,
    avatar.sprite.toModel(),
    banner.sprite.toModel(),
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
    onBack: () -> Unit,
) {
    WithCommunityHeader(
        onBack = onBack,
        header = { CommunityTabs(draft, tab, onTabChange) },
    ) {
        when (tab) {
            CommunityTab.Share -> CommunityCode(draft.code)

            is CommunityTab.Artwork -> ArtworkCanvas(
                sprite = draft.sprite(tab.style),
                editorKey = draft.id,
                editing = ArtworkEditing(
                    edit = { edited -> onChange(draft.withArtwork(tab.style, edited)) },
                    save = { onSave(draft) },
                ).takeIf { draft.owned },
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

@Composable
private fun StackScope.CommunityTabs(
    draft: CommunityDraft,
    tab: CommunityTab,
    onTabChange: (CommunityTab) -> Unit,
) {
    CommunityTabButton(
        description = "Community code",
        selected = tab == CommunityTab.Share,
        onClick = { onTabChange(CommunityTab.Share) },
    ) { drawQrCode() }
    CommunityTabButton(
        description = "Community experiences",
        selected = tab == CommunityTab.Experiences,
        onClick = { onTabChange(CommunityTab.Experiences) },
    ) { drawPlayIcon() }
    if (draft.serverId != null) {
        val currentUser = LocalUser.current
        CommunityTabButton(
            description = "Community members",
            selected = tab == CommunityTab.Members,
            onClick = { onTabChange(CommunityTab.Members) },
        ) { drawUserIcon(currentUser) }
    }
    for (artwork in CommunityArtwork.entries) {
        CommunityTabButton(
            description = "Community ${artwork.name.lowercase()}",
            selected = tab == CommunityTab.Artwork(artwork),
            onClick = { onTabChange(CommunityTab.Artwork(artwork)) },
        ) { drawFitted(draft.sprite(artwork)) }
    }
}

/** A tab that shrinks when there isn't room for every tab beside the page. */
@Composable
private fun StackScope.CommunityTabButton(
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: DrawScope.() -> Unit,
) {
    IconButton(
        description = description,
        modifier = Modifier.weight(1f, fill = false).size(64.dp),
        selected = selected,
        onClick = onClick,
    ) { icon() }
}

/** The community's code as a QR code, with the emoji that spell it out beside it. */
@Composable
private fun CommunityCode(code: DurableId) {
    TowardToolbar(Modifier.fillMaxSize().padding(insets.asPadding())) {
        DurableIdQrCode(
            durableId = code,
            modifier = Modifier.aspectRatio(1f).padding(12.dp),
        )
        SelectionContainer {
            BasicText(
                durableIdToEmojis(code),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(),
                modifier = Modifier.padding(24.dp),
            )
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
