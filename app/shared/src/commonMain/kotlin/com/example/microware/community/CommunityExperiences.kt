package com.example.microware.community

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.game.sprite.drawFitted
import com.example.microware.getExperienceMetadatas
import com.example.microware.ui.components.Grid
import com.example.microware.ui.components.Handle
import com.example.microware.ui.components.HandleSize
import com.example.microware.ui.components.LoadingContent
import com.example.microware.ui.components.Toolbar
import com.example.microware.ui.components.rememberToolbarState
import com.example.microware.ui.components.toolbarClearance
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.dragObserver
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
        getExperienceMetadatas(communityId).map { it.toDraft(communityId) }
    }

    BoxWithConstraints(Modifier.fillMaxSize().dragObserver(dragController)) {
        Column(Modifier.fillMaxSize().insetPadding().padding(toolbarClearance(HandleSize))) {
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
        }

        Toolbar(
            state = rememberToolbarState(dragController),
            editor = Handle(
                onTap = { onOpen(newExperienceDraft(communityId)) }.takeIf { owned },
                onDrop = { onOpen(it.item) },
                views = !owned,
            ),
        )
    }
}
