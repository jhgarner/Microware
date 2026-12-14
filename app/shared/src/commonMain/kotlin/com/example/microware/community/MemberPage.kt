package com.example.microware.community

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.microware.LocalUser
import com.example.microware.Palette
import com.example.microware.User
import com.example.microware.getMemberGames
import com.example.microware.platform.plainTextClipEntry
import com.example.microware.removeCommunityGame
import com.example.microware.setCommunityOwner
import com.example.microware.ui.components.IconCheckbox
import com.example.microware.ui.icons.drawCrownIcon
import com.example.microware.ui.icons.drawUserIcon
import com.example.microware.util.insetPadding
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.launch

/**
 * A member's icon, whether they own the community, and the games they published to it. The
 * community's owners and the member themself can take those games out of the community.
 */
@Composable
internal fun MemberPage(communityId: Long, member: Member, ownedCommunity: Boolean) {
    val canRemoveGames = ownedCommunity || member.user == LocalUser.current

    Column(Modifier.fillMaxSize().insetPadding()) {
        Row(Modifier.fillMaxWidth().height(72.dp)) {
            CopyableUserIcon(member.user, Modifier.size(64.dp))
            OwnerCheckbox(communityId, member, editable = ownedCommunity)
        }
        PublishedGames(
            key = member.user,
            load = { getMemberGames(communityId, member.user) },
            remove = if (canRemoveGames) { gameId -> removeCommunityGame(communityId, gameId) } else null,
        )
    }
}

/**
 * Owners can make any member an owner, and stop any other member from being one. Nobody can stop
 * owning a community themself, so the box locks once the current user is ticked.
 */
@Composable
private fun OwnerCheckbox(communityId: Long, member: Member, editable: Boolean) {
    val scope = rememberCoroutineScope()
    var owner by remember(member) { mutableStateOf(member.owner) }
    val locked = owner && member.user == LocalUser.current

    fun changeOwner(checked: Boolean) {
        owner = checked
        scope.launch {
            if (setCommunityOwner(communityId, member.user, checked) != HttpStatusCode.OK) owner = !checked
        }
    }

    IconCheckbox(
        description = "Community owner",
        checked = owner,
        onCheckedChange = if (editable && !locked) ::changeOwner else null,
        modifier = Modifier.size(width = 104.dp, height = 64.dp),
    ) { drawCrownIcon() }
}

/** Long pressing copies the user's uuid, and the icon hops to show it was copied. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CopyableUserIcon(user: User, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboard.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }

    Canvas(
        modifier
            .padding(4.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .background(Palette.OffWhite.color)
            .border(2.dp, Palette.Black.color)
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch { clipboard.setClipEntry(plainTextClipEntry(user.uuid.toHexString())) }
                    scope.launch {
                        scale.snapTo(1.2f)
                        scale.animateTo(1f, spring(dampingRatio = .3f))
                    }
                },
            )
            .semantics { contentDescription = "Member" }
            .padding(8.dp),
    ) {
        drawUserIcon(user)
    }
}
