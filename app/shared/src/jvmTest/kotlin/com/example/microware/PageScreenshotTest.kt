package com.example.microware

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.community.Banner
import com.example.microware.community.CommunityArtwork
import com.example.microware.community.CommunityEditor
import com.example.microware.community.CommunityTab
import com.example.microware.community.DurableId
import com.example.microware.community.ExperiencePage
import com.example.microware.community.JoinCommunity
import com.example.microware.community.PublishedGames
import com.example.microware.community.WithCommunityHeader
import com.example.microware.community.newCommunityDraft
import com.example.microware.community.newExperienceDraft
import com.example.microware.core.BannerHeight
import com.example.microware.core.BannerWidth
import com.example.microware.core.Model
import com.example.microware.game.model.Action
import com.example.microware.game.model.Game
import com.example.microware.game.model.Logic
import com.example.microware.game.model.Obj
import com.example.microware.game.model.Trigger
import com.example.microware.game.model.World
import com.example.microware.game.sprite.Sprite
import com.example.microware.play.Experience
import com.example.microware.play.PlayPage
import com.example.microware.play.PlayScreen
import com.example.microware.play.PlaySession
import com.example.microware.ui.components.DrawerLayer
import com.example.microware.ui.components.LocalDrawerLayer
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import com.example.microware.ui.layout.LocalToolbarSide
import com.example.microware.ui.layout.ToolbarSide
import io.ktor.http.HttpStatusCode
import io.github.takahirom.roborazzi.captureRoboImage
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.random.Random
import kotlin.uuid.Uuid

/** Screenshots of the play and community pages in each screen shape. */
@RunWith(Parameterized::class)
class PageScreenshotTest(private val screen: Screen) {
    @get:Rule
    val composeRule = createComposeRule()

    /** Sideways, the camera cutout insets the left and the system's buttons the right. */
    enum class Screen(val size: DpSize, val insets: WindowInsets) {
        Portrait(DpSize(360.dp, 800.dp), WindowInsets(0.dp, 24.dp, 0.dp, 48.dp)),
        Landscape(DpSize(800.dp, 360.dp), WindowInsets(48.dp, 24.dp, 48.dp, 0.dp)),
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun screens() = Screen.entries
    }

    /** Seeded so that the user's icon and the community's code look the same in every run. */
    private val random = Random(1)
    private val user = User(Uuid.fromLongs(random.nextLong(), random.nextLong()))
    private val code = DurableId(random.nextLong())

    private fun show(content: @Composable BoxWithConstraintsScope.() -> Unit) =
        composeRule.setContent {
            CompositionLocalProvider(
                LocalInsets provides Insets(screen.insets, LocalDensity.current),
                LocalDrawerLayer provides DrawerLayer(),
                LocalToolbarSide provides ToolbarSide.of(screen.size.width, screen.size.height),
                LocalUser provides user,
            ) {
                BoxWithConstraints(
                    Modifier.size(screen.size).background(Palette.OffWhite.color),
                    content = content,
                )
            }
        }

    private fun shot(name: String) {
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/pages/${name}_${screen.name.lowercase()}.png")
    }

    private val game = Game(
        world = World(persistentListOf(Obj(20, 20), Obj(60, 140))),
        logics = persistentListOf(Logic(Trigger.Start, listOf(Action.Win))),
    )

    private val banner = Banner(
        Sprite.pattern(BannerWidth, BannerHeight) { index ->
            if ((index % BannerWidth / 8 + index / BannerWidth / 8) % 2 == 0) Palette.Cyan else Palette.Navy
        },
    )

    @Test
    fun pickExperience() {
        val experiences = List(3) { Experience(dbId = it.toLong(), banner = banner, games = listOf(game)) }
        show { PlayPage(experiences, onBack = {}, onSaveGame = {}) }
        shot("play_pick")
    }

    @Test
    fun playScreen() {
        val session = PlaySession(listOf(game))
        composeRule.mainClock.autoAdvance = false
        show { PlayScreen(session, onExit = {}, onReplay = {}, onSaveGame = {}) }
        composeRule.mainClock.advanceTimeBy(100)
        shot("play_ready")
        composeRule.runOnIdle { session.advance(2_000) }
        composeRule.mainClock.advanceTimeBy(100)
        shot("play_game")
        composeRule.runOnIdle { session.pause() }
        composeRule.mainClock.advanceTimeBy(100)
        shot("play_paused")
        composeRule.runOnIdle { session.resume() }
        composeRule.mainClock.advanceTimeBy(3_300)
        shot("play_won")
    }

    @Test
    fun gameBanner() {
        val session = PlaySession(listOf(game.copy(banner = banner)))
        composeRule.mainClock.autoAdvance = false
        show { PlayScreen(session, onExit = {}, onReplay = {}, onSaveGame = {}) }
        composeRule.mainClock.advanceTimeBy(300)
        shot("play_banner")
    }

    @Test
    fun joinCommunity() {
        show {
            WithCommunityHeader(onBack = {}) {
                JoinCommunity(onJoin = { false }, onCreate = {})
            }
        }
        shot("community_join")
    }

    private fun showCommunityEditor(tab: CommunityTab) = show {
        CommunityEditor(
            draft = newCommunityDraft().copy(serverId = 1, code = code),
            tab = tab,
            onTabChange = {},
            onChange = {},
            onSave = {},
            onOpenExperience = {},
            onOpenMember = { _, _ -> },
            onBack = {},
        )
    }

    @Test
    fun communityShare() {
        showCommunityEditor(CommunityTab.Share)
        shot("community_share")
    }

    @Test
    fun communityArtwork() {
        showCommunityEditor(CommunityTab.Artwork(CommunityArtwork.Banner))
        shot("community_artwork")
    }

    @Test
    fun experienceSettings() {
        show {
            ExperiencePage(
                draft = newExperienceDraft(communityId = 1).copy(serverId = 2),
                owned = true,
                onChange = {},
                onSaved = {},
                onBack = {},
            )
        }
        shot("experience_settings")
    }

    @Test
    fun publishedGames() {
        show {
            PublishedGames(
                key = Unit,
                load = { List(4) { Model.Game(it.toLong(), Model.World(emptyList()), emptyList()) } },
                remove = { HttpStatusCode.OK },
                onBack = {},
                header = {},
            )
        }
        shot("published_games")
    }
}
