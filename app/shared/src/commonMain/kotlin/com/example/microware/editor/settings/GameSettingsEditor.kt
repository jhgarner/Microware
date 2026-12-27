package com.example.microware.editor.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.community.ArtworkEditor
import com.example.microware.community.Banner
import com.example.microware.game.events.GameEvents
import com.example.microware.game.events.SettingsEvent
import com.example.microware.game.model.Game
import com.example.microware.game.model.GameResult
import com.example.microware.game.model.GameSettings
import com.example.microware.game.model.World
import com.example.microware.ui.components.IntegerSliderControl
import com.example.microware.ui.components.SlidingIconSwitch
import com.example.microware.ui.icons.drawClockIcon
import com.example.microware.ui.icons.drawLoseIcon
import com.example.microware.ui.icons.drawWinIcon
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import com.example.microware.ui.layout.insets
import kotlinx.collections.immutable.persistentListOf

/** The settings of the game as a whole, above the banner that introduces it. */
@Composable
internal fun GameSettingsEditor(game: Game, handler: (GameEvents) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .padding(insets.except(WindowInsetsSides.Bottom).asPadding())
                .padding(start = 12.dp, top = 8.dp, end = 12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            DurationSlider(game.settings.deciseconds, Modifier.weight(1f)) { deciseconds ->
                handler(SettingsEvent { it.copy(deciseconds = deciseconds) })
            }
            TimeoutSwitch(game.settings.timeoutResult) { result ->
                handler(SettingsEvent { it.copy(timeoutResult = result) })
            }
        }
        CompositionLocalProvider(LocalInsets provides insets.except(WindowInsetsSides.Top)) {
            ArtworkEditor(
                sprite = game.banner.sprite,
                editorKey = game.id,
                onEdit = { sprite -> handler(GameEvents { it.copy(banner = Banner(sprite)) }) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DurationSlider(
    deciseconds: Int,
    modifier: Modifier = Modifier,
    onChange: (Int) -> Unit,
) = IntegerSliderControl(
    label = "Game time",
    value = deciseconds,
    minValue = GameSettings.MinDeciseconds,
    maxValue = GameSettings.MaxDeciseconds,
    onValueChange = { onChange(it!!) },
    modifier = modifier,
) { drawClockIcon() }

@Composable
private fun TimeoutSwitch(result: GameResult, onChange: (GameResult) -> Unit) = SlidingIconSwitch(
    checked = result == GameResult.Won,
    onCheckedChange = { onChange(if (it) GameResult.Won else GameResult.Lost) },
    description = "Result when time runs out",
    stateDescription = result.name,
    firstIcon = { drawLoseIcon() },
    secondIcon = { drawWinIcon() },
)

@Preview(widthDp = 360, heightDp = 560)
@Composable
fun GameSettingsEditorPreview() {
    var game by remember { mutableStateOf(Game(World(), persistentListOf())) }
    CompositionLocalProvider(LocalInsets provides Insets.new()) {
        Box(Modifier.background(Palette.OffWhite.color)) {
            GameSettingsEditor(game) { game = it.modifyGame(game) }
        }
    }
}
