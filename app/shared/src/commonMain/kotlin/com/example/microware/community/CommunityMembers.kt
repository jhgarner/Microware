package com.example.microware.community

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.LocalUser
import com.example.microware.User
import com.example.microware.getCommunityMembers
import com.example.microware.removeMember
import com.example.microware.ui.components.ButtonHandle
import com.example.microware.ui.components.DrawerButtonState
import com.example.microware.ui.components.Grid
import com.example.microware.ui.components.HandlePresentation
import com.example.microware.ui.components.HandleSize
import com.example.microware.ui.components.HandleType
import com.example.microware.ui.components.LoadingContent
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.dragObserver
import com.example.microware.ui.gestures.dropTarget
import com.example.microware.ui.icons.drawUserIcon
import com.example.microware.util.attempt
import com.example.microware.util.insetPadding
import com.example.microware.util.produceLoadable
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.launch

/**
 * Everyone in a community, starting with the current user. Anyone can open a member's page, and
 * owners can remove anyone who is not an owner.
 */
@Composable
internal fun CommunityMembers(
    communityId: Long,
    owned: Boolean,
    onOpen: (Member) -> Unit,
) {
    val currentUser = LocalUser.current
    val scope = rememberCoroutineScope()
    val dragController = remember { DragController<Member>() }
    var removed by remember { mutableStateOf(setOf<User>()) }
    var wouldRemove by remember { mutableStateOf(false) }
    val ghostAlpha by animateFloatAsState(
        if (wouldRemove) .5f else 1f,
        tween(durationMillis = 180),
    )
    val members = produceLoadable(communityId) {
        getCommunityMembers(communityId)
            .map { it.toMember() }
            .sortedByDescending { it.user == currentUser }
    }

    BoxWithConstraints(Modifier.fillMaxSize().dragObserver(dragController)) {
        Column(Modifier.fillMaxSize().insetPadding()) {
            LoadingContent(members, Modifier.weight(1f)) { loaded ->
                Grid(
                    items = loaded.filterNot { it.user in removed },
                    itemSize = DpSize(64.dp, 64.dp),
                    dragSource = dragController,
                    dragTarget = dragController,
                    onMove = { _, _ -> },
                    showsGhost = true,
                    ghostAlpha = ghostAlpha,
                    preview = { member ->
                        Canvas(
                            Modifier
                                .semantics { contentDescription = "Member" }
                                .padding(8.dp),
                        ) {
                            drawUserIcon(member.user)
                        }
                    },
                )
            }
            Spacer(Modifier.height(HandleSize))
        }

        OpenMemberHandle(dragController, onOpen)
        if (owned) {
            RemoveHandle(
                dragController = dragController,
                removable = { !it.owner },
                wouldRemove = { wouldRemove = it },
                onRemove = { member ->
                    removed += member.user
                    scope.launch {
                        val status = attempt { removeMember(communityId, member.user) }
                        if (status != HttpStatusCode.OK) removed -= member.user
                    }
                },
            )
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.OpenMemberHandle(
    dragController: DragController<Member>,
    onOpen: (Member) -> Unit,
) {
    var isHovered by remember { mutableStateOf(false) }

    ButtonHandle(
        type = HandleType.Edit,
        highlight = isHovered,
        state = DrawerButtonState.Dragging.takeIf { dragController.offer != null },
        modifier = Modifier.dropTarget(
            dragController = dragController,
            onGiven = { onOpen(it.item) },
            onEnter = { isHovered = true },
            onExit = { isHovered = false },
            onEnd = { isHovered = false },
        ),
        presentation = HandlePresentation.FloatingAction,
    )
}
