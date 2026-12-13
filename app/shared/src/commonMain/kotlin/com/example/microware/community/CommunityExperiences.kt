package com.example.microware.community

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.getExperienceMetadatas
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
import com.example.microware.util.insetPadding
import com.example.microware.util.produceLoadable

@Composable
internal fun CommunityExperiences(
    communityId: Long,
    owned: Boolean,
    onOpen: (ExperienceDraft) -> Unit,
) {
    val dragController = remember { DragController<ExperienceDraft>() }
    val experiences = produceLoadable(communityId) {
        runCatching { getExperienceMetadatas(communityId).map { it.toDraft(communityId) } }
            .getOrElse { listOf() }
    }

    BoxWithConstraints(Modifier.fillMaxSize().dragObserver(dragController)) {
        Column(Modifier.fillMaxSize().insetPadding()) {
            LoadingContent(experiences, Modifier.weight(1f)) { loaded ->
                Grid(
                    items = loaded,
                    itemSize = DpSize(120.dp, 64.dp),
                    dragSource = dragController,
                    dragTarget = dragController,
                    onMove = { _, _ -> },
                    showsGhost = true,
                    preview = { experience ->
                        Canvas(
                            Modifier
                                .semantics { contentDescription = "Experience" }
                                .padding(8.dp),
                        ) {
                            drawFitted(experience.banner.sprite)
                        }
                    },
                )
            }
            Spacer(Modifier.height(HandleSize))
        }

        ExperienceHandle(
            dragController = dragController,
            onCreate = { onOpen(newExperienceDraft(communityId)) }.takeIf { owned },
            onOpen = onOpen,
        )
    }
}

@Composable
private fun BoxWithConstraintsScope.ExperienceHandle(
    dragController: DragController<ExperienceDraft>,
    onCreate: (() -> Unit)?,
    onOpen: (ExperienceDraft) -> Unit,
) {
    val isDragging = dragController.offer != null
    var isHovered by remember { mutableStateOf(false) }

    ButtonHandle(
        type = if (isDragging) HandleType.Edit else HandleType.Create,
        highlight = isHovered,
        state = when {
            isDragging -> DrawerButtonState.Dragging
            onCreate != null -> DrawerButtonState.Waiting(onCreate)
            else -> null
        },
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
