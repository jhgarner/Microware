package com.example.microware.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toIntSize
import com.example.microware.ui.components.EmptyDesert
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.components.LoadingContent
import com.example.microware.ui.icons.drawBackIcon
import com.example.microware.ui.layout.WithHeader
import com.example.microware.ui.layout.insets
import com.example.microware.util.Loadable

@Composable
fun PickExperience(
    experiences: Loadable<List<PlayExperienceMetadata>>,
    onBack: () -> Unit,
    loading: Boolean,
    pick: (PlayExperienceMetadata) -> Unit,
) {
    WithHeader(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        header = {
            IconButton(description = "Back from play", modifier = Modifier.size(52.dp), onClick = onBack) {
                drawBackIcon()
            }
        },
    ) {
        LoadingContent(experiences, Modifier.fillMaxSize().padding(insets.asPadding())) { loaded ->
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 280.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                itemsIndexed(loaded, key = { _, experience -> experience.id }) { index, experience ->
                    ExperienceButton(experience, index, enabled = !loading && experience.gameCount != 0) {
                        pick(experience)
                    }
                }
            }
            EmptyDesert(visible = loaded.isEmpty())
        }
    }
}

@Composable
private fun ExperienceButton(
    experience: PlayExperienceMetadata,
    index: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        description = "Play experience",
        modifier = Modifier.fillMaxWidth().height(112.dp).semantics {
            stateDescription = experience.gameCount?.let {
                "Experience ${index + 1}, $it games"
            } ?: "Experience ${index + 1}"
        },
        aspectRatio = 4f,
        enabled = enabled,
        onClick = onClick,
    ) {
        drawImage(
            experience.banner.sprite.bitmap,
            dstSize = size.toIntSize(),
            filterQuality = FilterQuality.None,
            alpha = if (experience.gameCount == 0) .35f else 1f,
        )
    }
}
