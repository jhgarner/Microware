package com.example.microware.community

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toIntSize
import com.example.microware.createCommunity
import com.example.microware.getCommunityMetadata
import com.example.microware.joinCommunity
import com.example.microware.platform.SystemBackHandler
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
import com.example.microware.updateCommunity
import com.example.microware.util.insetPadding
import com.example.microware.util.produceLoadable
import io.ktor.http.HttpStatusCode

private sealed interface CommunityPanel {
    data object Join : CommunityPanel
    data class Edit(val draft: CommunityDraft, val tab: CommunityTab = CommunityTab.Share) : CommunityPanel
    data class Experience(val draft: ExperienceDraft, val owned: Boolean) : CommunityPanel
    data class Profile(val communityId: Long, val member: Member, val owned: Boolean) : CommunityPanel
}

@Composable
fun Communities() {
    var refresh by remember { mutableStateOf(0) }
    var panel by remember { mutableStateOf(listOf<CommunityPanel>()) }
    val communities = produceLoadable(refresh) {
        runCatching { getCommunityMetadata() }.getOrElse { listOf() }
            .map { it.toCommunityDraft() }
    }
    SystemBackHandler(enabled = panel.isNotEmpty()) { panel = panel.dropLast(1) }
    fun replaceTop(updated: CommunityPanel) {
        panel = panel.dropLast(1) + updated
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        when (val currentPanel = panel.lastOrNull()) {
            null -> {
                val dragController = remember { DragController<CommunityDraft>() }
                Column(
                    modifier = Modifier.dragObserver(dragController).insetPadding(),
                ) {
                    LoadingContent(communities, Modifier.weight(1f)) { loaded ->
                        Grid(
                            items = loaded,
                            itemSize = DpSize(100.dp, 100.dp),
                            dragSource = dragController,
                            dragTarget = dragController,
                            onMove = { _, _ -> },
                            showsGhost = true,
                            preview = { community ->
                                Canvas(
                                    Modifier
                                        .semantics { contentDescription = "Community" }
                                        .padding(8.dp),
                                ) {
                                    drawImage(
                                        image = community.avatar.sprite.bitmap,
                                        dstSize = size.toIntSize(),
                                        filterQuality = FilterQuality.None,
                                    )
                                }
                            },
                        )
                    }
                    Spacer(Modifier.height(HandleSize))
                }

                val isDragging = dragController.offer != null
                var isHovered by remember { mutableStateOf(false) }
                ButtonHandle(
                    type = if (isDragging) HandleType.Edit else HandleType.Create,
                    highlight = isHovered,
                    state = if (isDragging) {
                        DrawerButtonState.Dragging
                    } else {
                        DrawerButtonState.Waiting {
                            panel += listOf(CommunityPanel.Join)
                        }
                    },
                    modifier = Modifier.dropTarget(
                        dragController = dragController,
                        onGiven = { panel += listOf(CommunityPanel.Edit(it.item)) },
                        onEnter = { isHovered = true },
                        onExit = { isHovered = false },
                        onEnd = { isHovered = false },
                    ),
                    presentation = HandlePresentation.FloatingAction,
                )
            }

            CommunityPanel.Join -> {
                JoinCommunity(
                    onJoin = { id ->
                        val joined = joinCommunity(id) == HttpStatusCode.OK
                        refresh++
                        if (joined) panel = listOf()
                        joined
                    },
                    onCreate = { panel += listOf(CommunityPanel.Edit(newCommunityDraft())) },
                )
                ButtonHandle(HandleType.Create)
            }

            is CommunityPanel.Edit -> {
                CommunityEditor(
                    draft = currentPanel.draft,
                    tab = currentPanel.tab,
                    onTabChange = { replaceTop(currentPanel.copy(tab = it)) },
                    onChange = { replaceTop(currentPanel.copy(draft = it)) },
                    onSave = { draft ->
                        val serverId = draft.serverId ?: createCommunity()
                        val status =
                            updateCommunity(serverId, DurableId(), draft.avatar, draft.banner)
                        if (status == HttpStatusCode.OK) panel = listOf()
                        refresh++
                    },
                    onOpenExperience = {
                        panel += listOf(CommunityPanel.Experience(it, currentPanel.draft.owned))
                    },
                    onOpenMember = { communityId, member ->
                        panel += listOf(CommunityPanel.Profile(communityId, member, currentPanel.draft.owned))
                    },
                )
                if (currentPanel.tab !in tabsWithFloatingHandles) ButtonHandle(HandleType.Edit)
            }

            is CommunityPanel.Experience -> {
                ExperiencePage(
                    draft = currentPanel.draft,
                    owned = currentPanel.owned,
                    onChange = { replaceTop(currentPanel.copy(draft = it)) },
                    onSaved = { panel = panel.dropLast(1) },
                )
                ButtonHandle(HandleType.Edit)
            }

            is CommunityPanel.Profile -> {
                MemberPage(currentPanel.communityId, currentPanel.member, currentPanel.owned)
                ButtonHandle(HandleType.Edit)
            }
        }
    }
}

private val tabsWithFloatingHandles = setOf(CommunityTab.Experiences, CommunityTab.Members)
