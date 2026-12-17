package com.example.microware.community

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import com.example.microware.ui.components.Grid
import com.example.microware.ui.components.Handle
import com.example.microware.ui.components.HandleSize
import com.example.microware.ui.components.HiddenToolbar
import com.example.microware.ui.components.Toolbar
import com.example.microware.ui.components.rememberToolbarState
import com.example.microware.ui.components.toolbarClearance
import com.example.microware.ui.components.LoadingContent
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.dragObserver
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
        getCommunityMetadata().map { it.toCommunityDraft() }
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
                    modifier = Modifier
                        .dragObserver(dragController)
                        .insetPadding()
                        .padding(toolbarClearance(HandleSize)),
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
                }

                Toolbar(
                    state = rememberToolbarState(dragController),
                    editor = Handle(
                        onTap = { panel += listOf(CommunityPanel.Join) },
                        onDrop = { panel += listOf(CommunityPanel.Edit(it.item)) },
                    ),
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
                HiddenToolbar()
            }

            is CommunityPanel.Edit -> {
                CommunityEditor(
                    draft = currentPanel.draft,
                    tab = currentPanel.tab,
                    onTabChange = { replaceTop(currentPanel.copy(tab = it)) },
                    onChange = { replaceTop(currentPanel.copy(draft = it)) },
                    onSave = { draft ->
                        val serverId = draft.serverId ?: createCommunity()
                        replaceTop(currentPanel.copy(draft = draft.copy(serverId = serverId)))
                        val status = updateCommunity(draft.toModel(serverId))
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
                if (currentPanel.tab !in tabsWithToolbars) HiddenToolbar()
            }

            is CommunityPanel.Experience -> {
                ExperiencePage(
                    draft = currentPanel.draft,
                    owned = currentPanel.owned,
                    onChange = { replaceTop(currentPanel.copy(draft = it)) },
                    onSaved = { panel = panel.dropLast(1) },
                )
                HiddenToolbar()
            }

            is CommunityPanel.Profile -> {
                MemberPage(currentPanel.communityId, currentPanel.member, currentPanel.owned)
                HiddenToolbar()
            }
        }
    }
}

private val tabsWithToolbars = setOf(CommunityTab.Experiences, CommunityTab.Members)
