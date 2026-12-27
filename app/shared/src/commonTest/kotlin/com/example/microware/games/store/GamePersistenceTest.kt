package com.example.microware.games.store

import com.example.microware.community.blankBanner
import com.example.microware.community.defaultBanner
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
import com.example.microware.game.model.Game
import com.example.microware.game.model.GameLibrary
import com.example.microware.game.model.GameResult
import com.example.microware.game.model.GameSettings
import com.example.microware.game.model.Logic
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Obj
import com.example.microware.game.model.Parameter
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.game.model.World
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.SpriteCodec
import com.example.microware.platform.StoredList
import kotlin.test.assertContains
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class GamePersistenceTest {
    @Test
    fun legacyTapDecodesAsReleaseAndNewTriggersPersistByType() {
        val legacyGame = StoredGame(
            dbId = null,
            world = GameStoredWorld(),
            logics = listOf(
                GameStoredLogic(GameStoredTrigger(type = "tap", firstTag = 7), actions = emptyList()),
            ),
        )

        val legacyTrigger = legacyGame.toGame().logics.single().trigger
        assertEquals(Trigger.Release(TagFilter(LogicTag(7))), legacyTrigger)

        val game = Game(
            world = World(),
            logics = persistentListOf(
                Logic(Trigger.Release(TagFilter(LogicTag(7)))),
                Logic(Trigger.Press(TagFilter(LogicTag(8)))),
            ),
        )
        val stored = game.toStoredGame()
        val storedTriggers = stored.logics.map { it.trigger }

        assertEquals(
            listOf(
                GameStoredTrigger(type = "release", firstTags = setOf(7)),
                GameStoredTrigger(type = "press", firstTags = setOf(8)),
            ),
            storedTriggers,
        )
        assertEquals(
            listOf(Trigger.Release(TagFilter(LogicTag(7))), Trigger.Press(TagFilter(LogicTag(8)))),
            stored.toGame().logics.map { it.trigger },
        )
    }

    @Test
    fun gamesKeepTheirSettings() {
        val settings = GameSettings(deciseconds = 45, timeoutResult = GameResult.Won)

        assertEquals(settings, savedAndLoaded(Game(World(), persistentListOf(), settings = settings)).settings)
    }

    @Test
    fun gamesKeepTheirBanner() {
        for (banner in listOf(defaultBanner(), blankBanner())) {
            assertEquals(banner, savedAndLoaded(Game(World(), persistentListOf(), banner = banner)).banner)
        }
    }

    @Test
    fun gamesSavedBeforeSettingsAreLostAfterThreeSeconds() {
        val saved = """{"games":[{"dbId":null,"world":{}}]}"""

        val settings = gamesStore(saved).load().single().settings

        assertEquals(GameSettings(deciseconds = 30, timeoutResult = GameResult.Lost), settings)
    }

    @Test
    fun gamesSavedWithOneTagPerObjectLoadAsSingleTagSets() {
        val saved = """
            {"version":1,"games":[{"dbId":null,
              "world":{"objects":[
                {"offsetX":0.0,"offsetY":0.0,"sprite":$storedSprite,"tag":4},
                {"offsetX":0.0,"offsetY":0.0,"sprite":$storedSprite,"tag":null}]},
              "logics":[{"trigger":{"type":"collision","firstTag":4,"secondTag":5},
                "actions":[{"type":"moveTo","moverTag":4,"targetTag":5,"speed":3}]}]}]}
        """

        val game = gamesStore(saved).load().single()

        assertEquals(
            listOf(setOf(LogicTag(4)), emptySet()),
            game.world.objects.map { it.tags },
        )
        val logic = game.logics.single()
        assertEquals(
            Trigger.Collision(TagFilter(LogicTag(4)), TagFilter(LogicTag(5))),
            logic.trigger,
        )
        val action = logic.actions.single() as Action.MoveTo
        assertEquals(TagFilter(LogicTag(4)), action.mover)
        assertEquals(TagFilter(LogicTag(5)), action.target)
    }

    @Test
    fun objectsAndFiltersKeepEveryTagWhenSaved() {
        val obj = Obj(4, 4).toggleTag(LogicTag(1)).toggleTag(LogicTag(2))
        val both = TagFilter(LogicTag(1), LogicTag(2))
        val game = savedAndLoaded(
            Game(
                world = World().addObject(obj),
                logics = persistentListOf(
                    Logic(Trigger.Press(both), listOf(Action.Move(both, Direction.N, speed = 1))),
                ),
            ),
        )

        assertEquals(
            setOf(LogicTag(1), LogicTag(2)),
            game.world.objects.single().tags,
        )
        assertEquals(Trigger.Press(both), game.logics.single().trigger)
        assertEquals(both, (game.logics.single().actions.single() as Action.Move).mover)
    }

    @Test
    fun gamesKeepTheirLibraryWhenSaved() {
        val library = GameLibrary(
            objects = persistentListOf(Obj(2, 2).toggleTag(LogicTag(3))),
            logics = persistentListOf(Logic(Trigger.Start, listOf(Action.Win))),
        )

        val saved = savedAndLoaded(Game(World(), persistentListOf(), library)).library

        assertEquals(listOf(setOf(LogicTag(3))), saved.objects.map { it.tags })
        assertEquals(library.logics.map { it.trigger to it.actions }, saved.logics.map { it.trigger to it.actions })
    }

    @Test
    fun gamesSavedBeforeLibrariesLoadWithAnEmptyLibrary() {
        val saved = """{"version":1,"games":[{"dbId":null,"world":{"objects":[]},"logics":[]}]}"""

        val game = gamesStore(saved).load().single()

        assertEquals(GameLibrary(), game.library)
    }

    @Test
    fun separationAndItsObjectCountSurviveSaving() {
        val trigger = Trigger.Separation(
            TagFilter(LogicTag(1)),
            TagFilter(LogicTag(2)),
            firstTargetCount = 3,
        )
        val stored = Json.encodeToString(Logic(trigger, emptyList()).toStoredLogic())

        assertEquals(trigger, Json.decodeFromString<GameStoredLogic>(stored).toLogic().trigger)
    }

    @Test
    fun actionParametersSurviveSaving() {
        val logic = Logic(
            Trigger.Press(TagFilter(LogicTag(1))),
            listOf(Action.MoveTo(Parameter.Tapped, TagFilter(LogicTag(2)), speed = null)),
        )
        val stored = Json.encodeToString(logic.toStoredLogic())

        val action = Json.decodeFromString<GameStoredLogic>(stored).toLogic().actions.single() as Action.MoveTo

        assertEquals(Parameter.Tapped, action.mover)
        assertEquals(TagFilter(LogicTag(2)), action.target)
    }

    @Test
    fun emptyFiltersSurviveSaving() {
        val logic = Logic(
            Trigger.Collision(TagFilter.Empty, TagFilter(LogicTag(1))),
            listOf(Action.MoveTo(TagFilter.Empty, Parameter.SecondTarget, speed = null)),
        )
        val stored = Json.encodeToString(logic.toStoredLogic())

        val loaded = Json.decodeFromString<GameStoredLogic>(stored).toLogic()

        assertEquals(logic.trigger, loaded.trigger)
        assertEquals(TagFilter.Empty, (loaded.actions.single() as Action.MoveTo).mover)
    }

    @Test
    fun identicalGamesStayApart() {
        val games = gamesStore("""{"games":[$readable,$readable]}""").load()

        assertEquals(2, games.map { it.id }.distinct().size)
    }

    private val storedSprite = Json.encodeToString(SpriteCodec.encode(Sprite.empty(1, 1)))

    private val storage = mutableMapOf<String, String>()

    private fun gamesStore(saved: String? = null): StoredList<Game, StoredGame> {
        if (saved != null) storage["games"] = saved
        return StoredList(
            key = "games",
            field = "games",
            serializer = StoredGame.serializer(),
            toItem = StoredGame::toGame,
            toRecord = Game::toStoredGame,
            read = storage::get,
            write = storage::set,
        )
    }

    private fun savedAndLoaded(game: Game): Game {
        gamesStore().save(listOf(game))
        return gamesStore().load().single()
    }

    private val readable = """{"dbId":1,"world":{"objects":[]}}"""
    private val fromTheFuture =
        """{"dbId":2,"world":{"objects":[]},"logics":[{"trigger":{"type":"shake"},"actions":[]}]}"""

    @Test
    fun unreadableGamesDoNotHideTheOthersAndSurviveSaving() {
        val store = gamesStore("""{"games":[$fromTheFuture,$readable]}""")

        val games = store.load()
        store.save(games + Game(World(), persistentListOf(), dbId = 3))

        assertEquals(listOf<Long?>(1), games.map { it.dbId })
        assertEquals(listOf<Long?>(1, 3), gamesStore().load().map { it.dbId })
        assertContains(storage.getValue("games"), fromTheFuture)
    }

    @Test
    fun brokenSavesAreSetAsideBeforeBeingReplaced() {
        val store = gamesStore("not json")

        store.save(store.load())

        assertContains(storage.values, "not json")
    }

    @Test
    fun savesWithoutAnyGamesAreEmpty() = assertEquals(listOf(), gamesStore("{}").load())
}
