package com.example.microware.server

import com.example.microware.core.Model
import com.example.microware.core.Model.SaveExperienceMetadata
import com.example.microware.core.Model.Sprite
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
import com.example.microware.game.model.GameResult
import com.example.microware.game.model.GameSettings
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Parameter
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update

class DaoTest {
    @Test
    fun fullExperienceStillLoadsAndOnlyAcceptsUpdates() {
        connectToDatabase()
        val user = caller()
        val (communityId, experienceId) = transaction {
            SchemaUtils.create(*gameTables)
            val communityId = createCommunityAsAdmin(user).value
            communityId to ExperienceDao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
        }
        val gameIds = transaction {
            List(Model.Experience.MaxGames) { GameDao.publishGame(user, experienceId, emptyGame()).value }
        }

        assertFailsWith<IllegalArgumentException> {
            transaction { GameDao.publishGame(user, experienceId, emptyGame()) }
        }
        transaction {
            val update = Model.Game(gameIds.first(), Model.World(emptyList()), emptyList())
            assertEquals(gameIds.first(), GameDao.publishGame(user, experienceId, update).value)
            assertEquals(gameIds.toSet(), ExperienceDao.experiences(user, communityId).single().games.map { it.id }.toSet())
        }
    }

    @Test
    fun experienceFlagsArePersistedAndControlPlayAndPublishing() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(
                Tables.Sprite,
                Tables.User,
                Tables.Community,
                Tables.CommunityUserJoin,
                Tables.Experience,
                Tables.ExperienceGameJoin,
                Tables.Game,
                Tables.Trigger,
                Tables.Action,
                Tables.Obj,
            )

            val user = caller()
            val communityId = createCommunityAsAdmin(user).value
            val defaultFlags = ExperienceDao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
            val unavailableForPlay = ExperienceDao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(
                    null,
                    communityId,
                    banner(),
                    playable = false,
                    publishable = true,
                ),
            ).value
            val unavailableForPublish = ExperienceDao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(
                    null,
                    communityId,
                    banner(),
                    playable = true,
                    publishable = false,
                ),
            ).value

            val metadata = ExperienceDao.getExperienceMetadatas(user, communityId).associateBy { it.id }
            assertTrue(metadata.getValue(defaultFlags).playable)
            assertTrue(metadata.getValue(defaultFlags).publishable)
            assertFalse(metadata.getValue(unavailableForPlay).playable)
            assertTrue(metadata.getValue(unavailableForPlay).publishable)
            assertTrue(metadata.getValue(unavailableForPublish).playable)
            assertFalse(metadata.getValue(unavailableForPublish).publishable)

            assertEquals(
                listOf(defaultFlags, unavailableForPublish),
                ExperienceDao.experiences(user, communityId).map { it.id },
            )
            assertEquals(
                setOf(defaultFlags, unavailableForPlay),
                ExperienceDao.publishableExperiences(user).flatMap { it.experiences }.map { it.id }.toSet(),
            )
            assertFailsWith<IllegalArgumentException> {
                GameDao.publishGame(user, unavailableForPublish, emptyGame())
            }

            val gameId = GameDao.publishGame(user, unavailableForPlay, emptyGame()).value
            ExperienceDao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(
                    unavailableForPlay,
                    communityId,
                    banner(),
                    playable = false,
                    publishable = false,
                ),
            )
            GameDao.unpublishGame(user, unavailableForPlay, gameId)
            assertTrue(GameDao.publishedAt(user, gameId).isEmpty())
            assertEquals(setOf(defaultFlags), ExperienceDao.publishableExperiences(user)
                .flatMap { it.experiences }
                .map { it.id }
                .toSet())
        }
    }

    @Test
    fun onlyCommunityOwnersManageExperiences() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(
                Tables.Sprite,
                Tables.User,
                Tables.Community,
                Tables.CommunityUserJoin,
                Tables.Experience,
                Tables.ExperienceGameJoin,
                Tables.Game,
                Tables.Trigger,
                Tables.Action,
                Tables.Obj,
            )

            val owner = caller()
            val member = caller()
            val communityId = createCommunityAsAdmin(owner).value
            CommunityDao.joinCommunity(member, CommunityDao.getCommunityMetadata(owner).single().code)
            assertTrue(CommunityDao.getCommunityMetadata(owner).single().owned)
            assertFalse(CommunityDao.getCommunityMetadata(member).single().owned)

            assertFailsWith<IllegalArgumentException> {
                ExperienceDao.saveExperienceMetadata(member, SaveExperienceMetadata(null, communityId, banner()))
            }
            val hidden = ExperienceDao.saveExperienceMetadata(
                owner,
                SaveExperienceMetadata(null, communityId, banner(), playable = false),
            ).value
            val gameId = GameDao.publishGame(member, hidden, emptyGame()).value

            assertEquals(listOf(gameId), GameDao.experienceGames(owner, hidden).map { it.id })
            assertFailsWith<IllegalArgumentException> { GameDao.experienceGames(member, hidden) }

            ExperienceDao.saveExperienceMetadata(owner, SaveExperienceMetadata(hidden, communityId, banner()))
            assertEquals(listOf(gameId), GameDao.experienceGames(member, hidden).map { it.id })

            GameDao.unpublishGame(owner, hidden, gameId)
            assertTrue(GameDao.experienceGames(member, hidden).isEmpty())
        }
    }

    @Test
    fun adminsInAdminModeOwnEveryCommunityAndGame() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(Tables.Admin, *gameTables)

            val owner = caller()
            val admin = caller()
            val adminMode = admin.copy(adminMode = true)
            Tables.Admin.insert { it[user] = Users.createUser(admin.uuid) }
            val communityId = createCommunityAsAdmin(owner).value
            val hidden = ExperienceDao.saveExperienceMetadata(
                owner,
                SaveExperienceMetadata(null, communityId, banner(), playable = false),
            ).value
            val gameId = GameDao.publishGame(owner, hidden, emptyGame()).value

            assertTrue(Users.isAdmin(admin))
            assertTrue(CommunityDao.getCommunityMetadata(admin).isEmpty())
            assertFailsWith<NoSuchElementException> { GameDao.experienceGames(admin, hidden) }

            assertTrue(CommunityDao.getCommunityMetadata(adminMode).single().owned)
            assertEquals(listOf(gameId), GameDao.experienceGames(adminMode, hidden).map { it.id })
            assertEquals(listOf(hidden), GameDao.publishedAt(adminMode, gameId).map { it.value })
            val edited = Model.Game(gameId, Model.World(emptyList()), emptyList())
            assertEquals(gameId, GameDao.publishGame(adminMode, hidden, edited).value)
            ExperienceDao.saveExperienceMetadata(adminMode, SaveExperienceMetadata(hidden, communityId, banner()))
            assertEquals(listOf(hidden), ExperienceDao.experiences(owner, communityId).map { it.id })

            GameDao.unpublishGame(adminMode, hidden, gameId)
            assertTrue(GameDao.experienceGames(owner, hidden).isEmpty())
        }
    }

    @Test
    fun membersSeeEachOtherAndTheirPublishedGames() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)
            val owner = caller()
            val member = caller()
            val communityId = createCommunityAsAdmin(owner).value
            val code = Tables.Community.select(Tables.Community.durableId).first()[Tables.Community.durableId]
            CommunityDao.joinCommunity(member, code)
            val playable = ExperienceDao.saveExperienceMetadata(owner, SaveExperienceMetadata(null, communityId, banner())).value
            val hidden = ExperienceDao.saveExperienceMetadata(
                owner,
                SaveExperienceMetadata(null, communityId, banner(), playable = false),
            ).value
            val shown = GameDao.publishGame(member, playable, emptyGame()).value
            val unplayable = GameDao.publishGame(member, hidden, emptyGame()).value

            val members = CommunityDao.communityMembers(member, communityId).associate { it.uuid to it.owner }
            assertEquals(mapOf(owner.uuid.toHexString() to true, member.uuid.toHexString() to false), members)
            assertEquals(listOf(shown, unplayable), GameDao.memberGames(owner, communityId, member.uuid).map { it.id })
            assertEquals(listOf(shown, unplayable), GameDao.memberGames(member, communityId, member.uuid).map { it.id })

            val onlooker = caller()
            CommunityDao.joinCommunity(onlooker, code)
            assertEquals(listOf(shown), GameDao.memberGames(onlooker, communityId, member.uuid).map { it.id })
            assertFailsWith<IllegalArgumentException> { GameDao.removeCommunityGame(onlooker, communityId, shown) }

            GameDao.removeCommunityGame(member, communityId, shown)
            GameDao.removeCommunityGame(owner, communityId, unplayable)
            assertEquals(emptyList(), GameDao.memberGames(owner, communityId, member.uuid))

            assertFailsWith<IllegalArgumentException> { CommunityDao.removeMember(member, communityId, onlooker.uuid) }
            assertFailsWith<IllegalArgumentException> { CommunityDao.removeMember(owner, communityId, owner.uuid) }
            CommunityDao.removeMember(owner, communityId, onlooker.uuid)
            assertEquals(
                setOf(owner.uuid.toHexString(), member.uuid.toHexString()),
                CommunityDao.communityMembers(owner, communityId).map { it.uuid }.toSet(),
            )
        }
    }

    @Test
    fun ownersShareOwnershipButNeverGiveUpTheirOwn() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(Tables.Admin, *gameTables)
            val founder = caller()
            val member = caller()
            val admin = caller(adminMode = true)
            Tables.Admin.insert { it[user] = Users.createUser(admin.uuid) }
            val communityId = createCommunityAsAdmin(founder).value
            val code = CommunityDao.getCommunityMetadata(founder).single().code
            CommunityDao.joinCommunity(member, code)
            CommunityDao.joinCommunity(admin, code)
            fun owners() = CommunityDao.communityMembers(founder, communityId).filter { it.owner }.map { it.uuid }.toSet()

            assertFailsWith<IllegalArgumentException> { CommunityDao.setOwner(member, communityId, member.uuid, owner = true) }
            CommunityDao.setOwner(founder, communityId, member.uuid, owner = true)
            assertTrue(CommunityDao.getCommunityMetadata(member).single().owned)
            assertFailsWith<IllegalArgumentException> { CommunityDao.removeMember(member, communityId, founder.uuid) }

            assertFailsWith<IllegalArgumentException> { CommunityDao.setOwner(member, communityId, member.uuid, owner = false) }
            CommunityDao.setOwner(member, communityId, founder.uuid, owner = false)
            assertEquals(setOf(member.uuid.toHexString()), owners())

            CommunityDao.setOwner(admin, communityId, admin.uuid, owner = true)
            assertFailsWith<IllegalArgumentException> { CommunityDao.setOwner(admin, communityId, admin.uuid, owner = false) }
            assertEquals(setOf(member.uuid.toHexString(), admin.uuid.toHexString()), owners())

            CommunityDao.removeMember(member, communityId, founder.uuid)
            assertFailsWith<IllegalArgumentException> { CommunityDao.setOwner(member, communityId, founder.uuid, owner = true) }
        }
    }

    @Test
    fun communityOwnersBecomeOwningMembersDuringMigration() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(Tables.Sprite, Tables.User, LegacyCommunity, LegacyCommunityUserJoin)
            val (owner, member) = List(2) { Uuid.random() }
            val ownerId = Users.createUser(owner)
            val communityId = LegacyCommunity.insertAndGetId {
                it[avatar] = Sprites.intern(avatar()).value
                it[banner] = Sprites.intern(banner()).value
                it[durableId] = 1
                it[this.owner] = ownerId
            }
            for (userId in listOf(ownerId, Users.createUser(member))) {
                LegacyCommunityUserJoin.insert {
                    it[community] = communityId.value
                    it[user] = userId.value
                }
            }

            migrateCommunityOwners()
            migrateCommunityOwners()

            val members = CommunityDao.communityMembers(caller(member), communityId.value).associate { it.uuid to it.owner }
            assertEquals(mapOf(owner.toHexString() to true, member.toHexString() to false), members)
            CommunityDao.createCommunity(caller(member))
        }
    }

    @Test
    fun onlyAdminsAndMembersOfACommunityMayCreateOne() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(Tables.Admin, *gameTables)
            val admin = caller()
            val user = caller()
            Tables.Admin.insert { it[this.user] = Users.createUser(admin.uuid) }

            CommunityDao.createCommunity(admin)
            assertFailsWith<IllegalArgumentException> { CommunityDao.createCommunity(user) }

            CommunityDao.joinCommunity(user, CommunityDao.getCommunityMetadata(admin).single().code)
            CommunityDao.createCommunity(user)
            assertEquals(2, CommunityDao.getCommunityMetadata(user).size)
        }
    }

    @Test
    fun onlyAdminsMayUseAdminMode() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(Tables.Admin, *gameTables)

            val pretender = caller(adminMode = true)

            assertFalse(Users.isAdmin(pretender))
            assertFailsWith<IllegalArgumentException> { CommunityDao.getCommunityMetadata(pretender) }
        }
    }

    @Test
    fun onlyTheFirstSecretMayActAsAUser() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)

            val user = caller()
            val impostor = user.copy(secret = "guess")
            createCommunityAsAdmin(user)

            assertFailsWith<IllegalArgumentException> { CommunityDao.getCommunityMetadata(impostor) }
            assertEquals(1, CommunityDao.getCommunityMetadata(user).size)
        }
    }

    @Test
    fun usersFromBeforeSecretsAreClaimedByTheirFirstSecret() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)

            val uuid = Uuid.random()
            Users.createUser(uuid)
            val user = caller(uuid)
            createCommunityAsAdmin(user)

            assertFailsWith<IllegalArgumentException> { CommunityDao.getCommunityMetadata(user.copy(secret = "late")) }
            assertEquals(1, CommunityDao.getCommunityMetadata(user).size)
        }
    }

    @Test
    fun existingExperienceRowsGainEnabledFlagsDuringMigration() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(Tables.Sprite, Tables.User, Tables.Community, Tables.CommunityUserJoin)

            val user = caller()
            val communityId = createCommunityAsAdmin(user).value
            val bannerId = Tables.Community
                .select(Tables.Community.banner)
                .where { Tables.Community.id eq communityId }
                .first()[Tables.Community.banner]

            SchemaUtils.create(LegacyExperience)
            LegacyExperience.insert {
                it[community] = communityId
                it[banner] = bannerId.value
                it[index] = 0
            }

            migrateExperienceFlags()
            migrateExperienceFlags()
            val migrated = Tables.Experience.select(Tables.Experience.playable, Tables.Experience.publishable).first()
            assertTrue(migrated[Tables.Experience.playable])
            assertTrue(migrated[Tables.Experience.publishable])

            Tables.Experience.update {
                it[playable] = false
                it[publishable] = false
            }
            migrateExperienceFlags()
            val afterRestart = Tables.Experience.select(Tables.Experience.playable, Tables.Experience.publishable).first()
            assertFalse(afterRestart[Tables.Experience.playable])
            assertFalse(afterRestart[Tables.Experience.publishable])
        }
    }

    @Test
    fun gamesKeepEveryTagOfTheirObjectsAndFilters() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)
            val user = caller()
            val communityId = createCommunityAsAdmin(user).value
            val experienceId = ExperienceDao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
            val both = TagFilter(LogicTag(1), LogicTag(2))
            val game = Model.Game(
                id = null,
                world = Model.World(
                    listOf(
                        Model.Obj(Model.Offset(0f, 0f), sprite(), tags = setOf(1, 2)),
                        Model.Obj(Model.Offset(4f, 0f), sprite()),
                    ),
                ),
                logics = listOf(
                    Model.Logic(
                        Trigger.Separation(both, TagFilter(LogicTag(3)), firstTargetCount = 4),
                        listOf(Action.MoveTo(both, Parameter.SecondTarget, speed = null)),
                    ),
                ),
            )

            GameDao.publishGame(user, experienceId, game)

            val stored = ExperienceDao.experiences(user, communityId).single().games.single()
            assertEquals(listOf(setOf(1, 2), emptySet()), stored.world.objects.map { it.tags })
            assertEquals(game.logics.single().trigger, stored.logics.single().trigger)
            val action = stored.logics.single().actions.single() as Action.MoveTo
            assertEquals(both, action.mover)
            assertEquals(Parameter.SecondTarget, action.target)
        }
    }

    @Test
    fun gamesKeepTheirLibraryApartFromTheGame() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)
            val user = caller()
            val communityId = createCommunityAsAdmin(user).value
            val experienceId = ExperienceDao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
            val game = Model.Game(
                id = null,
                world = Model.World(listOf(Model.Obj(Model.Offset(0f, 0f), sprite(), setOf(1)))),
                logics = listOf(Model.Logic(Trigger.Start, listOf(Action.Win))),
                library = Model.Library(
                    objects = listOf(
                        Model.Obj(Model.Offset(1f, 0f), sprite(), setOf(2)),
                        Model.Obj(Model.Offset(2f, 0f), sprite(), setOf(3)),
                    ),
                    logics = listOf(Model.Logic(Trigger.Press(tagFilter(2)), listOf(Action.Lose))),
                ),
            )

            val gameId = GameDao.publishGame(user, experienceId, game).value
            val stored = ExperienceDao.experiences(user, communityId).single().games.single()

            assertEquals(listOf(setOf(1)), stored.world.objects.map { it.tags })
            assertEquals(listOf(Action.Win), stored.logics.single().actions)
            assertEquals(listOf(setOf(2), setOf(3)), stored.library.objects.map { it.tags })
            assertEquals(Trigger.Press(tagFilter(2)), stored.library.logics.single().trigger)
            assertEquals(listOf(Action.Lose), stored.library.logics.single().actions)

            GameDao.publishGame(
                user,
                experienceId,
                Model.Game(gameId, stored.world, stored.logics),
            )
            val republished = ExperienceDao.experiences(user, communityId).single().games.single()
            assertEquals(emptyList(), republished.library.objects)
            assertEquals(emptyList(), republished.library.logics)
        }
    }

    @Test
    fun gamesKeepTheirLatestSettings() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)
            val user = caller()
            val communityId = createCommunityAsAdmin(user).value
            val experienceId = ExperienceDao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
            fun publish(id: Long?, settings: GameSettings) = GameDao.publishGame(
                user,
                experienceId,
                Model.Game(id, Model.World(emptyList()), emptyList(), settings = settings),
            ).value
            fun storedSettings() = GameDao.experienceGames(user, experienceId).map { it.settings }
            val first = GameSettings(deciseconds = 45, timeoutResult = GameResult.Won)
            val second = GameSettings(deciseconds = 10)

            val gameId = publish(id = null, first)
            publish(id = null, second)
            assertEquals(listOf(first, second), storedSettings())

            publish(gameId, second)
            assertEquals(listOf(second, second), storedSettings())
        }
    }

    @Test
    fun gamesKeepOnlyTheirLatestBanner() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)
            val user = caller()
            val communityId = createCommunityAsAdmin(user).value
            val experienceId = ExperienceDao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
            fun publish(id: Long?, banner: Sprite?) = GameDao.publishGame(
                user,
                experienceId,
                Model.Game(id, Model.World(emptyList()), emptyList(), banner = banner),
            ).value
            fun storedBanner() = GameDao.experienceGames(user, experienceId).single().banner?.pixels?.toList()
            val first = Sprite(128, 32, ByteArray(2560) { 1 })
            val second = Sprite(128, 32, ByteArray(2560) { 4 })

            val gameId = publish(id = null, first)
            assertEquals(first.pixels.toList(), storedBanner())

            publish(gameId, second)
            assertEquals(second.pixels.toList(), storedBanner())
            assertFalse(first.isStored())

            publish(gameId, banner = null)
            assertEquals(null, storedBanner())
            assertFalse(second.isStored())
        }
    }

    @Test
    fun gamesFromBeforeSettingsAreLostAfterThreeSeconds() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables.filterNot { it == Tables.Game }.toTypedArray(), LegacyGame)
            caller().let(Users::requester)
            val gameId = LegacyGame.insertAndGetId {
                it[owner] = Tables.User.select(Tables.User.id).first()[Tables.User.id].value
            }

            migrateAddedColumns()
            migrateAddedColumns()

            val migrated = GameDao.loadGames(listOf(EntityID(gameId.value, Tables.Game))).values.single()
            assertEquals(GameSettings(deciseconds = 30, timeoutResult = GameResult.Lost), migrated.settings)
            assertEquals(null, migrated.banner)
        }
    }

    @Test
    fun gamesKeepTheirEmptyFilters() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)
            val user = caller()
            val communityId = createCommunityAsAdmin(user).value
            val experienceId = ExperienceDao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
            val game = Model.Game(
                id = null,
                world = Model.World(emptyList()),
                logics = listOf(
                    Model.Logic(
                        Trigger.Collision(TagFilter.Empty, tagFilter(1)),
                        listOf(
                            Action.MoveTo(TagFilter.Empty, TagFilter.Empty, speed = null),
                            Action.Move(TagFilter.Empty, Direction.N, speed = 3),
                        ),
                    ),
                ),
            )

            GameDao.publishGame(user, experienceId, game)

            val stored = ExperienceDao.experiences(user, communityId).single().games.single().logics.single()
            assertEquals(game.logics.single().trigger, stored.trigger)
            val moveTo = stored.actions[0] as Action.MoveTo
            assertEquals(TagFilter.Empty, moveTo.mover)
            assertEquals(TagFilter.Empty, moveTo.target)
            assertEquals(TagFilter.Empty, (stored.actions[1] as Action.Move).mover)
        }
    }

    @Test
    fun singleTagRowsBecomeOneTagSetsDuringMigration() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(
                Tables.Sprite,
                Tables.User,
                Tables.Community,
                Tables.CommunityUserJoin,
                Tables.Experience,
                Tables.ExperienceGameJoin,
                Tables.Game,
                LegacyObj,
                LegacyTrigger,
                LegacyAction,
            )
            val user = caller()
            val communityId = createCommunityAsAdmin(user).value
            val experienceId = ExperienceDao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
            val gameId = GameDao.publishGame(user, experienceId, emptyGame()).value
            val spriteId = Tables.Sprite.select(Tables.Sprite.id).first()[Tables.Sprite.id].value
            listOf(5, null).forEachIndexed { objectIndex, legacyTag ->
                LegacyObj.insert {
                    it[game] = gameId
                    it[index] = objectIndex
                    it[sprite] = spriteId
                    it[xOffset] = 0f
                    it[yOffset] = 0f
                    it[tag] = legacyTag
                }
            }
            val collisionId = LegacyTrigger.insertAndGetId {
                it[game] = gameId
                it[index] = 0
                it[variant] = 2
                it[collisionFirstTarget] = 5
                it[collisionSecondTarget] = 6
            }
            LegacyTrigger.insert {
                it[game] = gameId
                it[index] = 1
                it[variant] = 3
                it[tapTarget] = 7
            }
            LegacyAction.insert {
                it[trigger] = collisionId.value
                it[index] = 0
                it[variant] = 2
                it[moveMover] = 5
                it[moveTarget] = 1
                it[moveSpeed] = 9
            }
            LegacyAction.insert {
                it[trigger] = collisionId.value
                it[index] = 1
                it[variant] = 3
                it[moveToMover] = 5
                it[moveToTarget] = 6
            }
            LegacyAction.insert {
                it[trigger] = collisionId.value
                it[index] = 2
                it[variant] = 4
                it[moveWithinMover] = 6
                it[moveWithinTarget] = 5
            }

            migrateTagSets()
            migrateTagSets()
            migrateAddedColumns()
            migrateAddedColumns()

            val migrated = ExperienceDao.experiences(user, communityId).single().games.single()
            assertEquals(listOf(setOf(5), emptySet()), migrated.world.objects.map { it.tags })
            val (collision, press) = migrated.logics
            assertEquals(Trigger.Collision(tagFilter(5), tagFilter(6)), collision.trigger)
            assertEquals(Trigger.Press(tagFilter(7)), press.trigger)
            val (move, moveTo, moveWithin) = collision.actions
            assertEquals(tagFilter(5), (move as Action.Move).mover)
            assertEquals(tagFilter(5), (moveTo as Action.MoveTo).mover)
            assertEquals(tagFilter(6), moveTo.target)
            assertEquals(tagFilter(6), (moveWithin as Action.MoveWithin).mover)
            assertEquals(tagFilter(5), moveWithin.target)

            GameDao.publishGame(
                user,
                experienceId,
                Model.Game(
                    gameId,
                    Model.World(listOf(Model.Obj(Model.Offset(0f, 0f), sprite(), setOf(1, 2)))),
                    emptyList(),
                ),
            )
            migrateTagSets()
            val republished = ExperienceDao.experiences(user, communityId).single().games.single()
            assertEquals(listOf(setOf(1, 2)), republished.world.objects.map { it.tags })
        }
    }

    @Test
    fun identicalSpritesAreStoredOnceAcrossUsersAndGames() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)
            val (alice, bob) = List(2) { caller() }
            val aliceCommunity = createCommunityAsAdmin(alice).value
            createCommunityAsAdmin(bob)
            val experienceId = ExperienceDao.saveExperienceMetadata(
                alice,
                SaveExperienceMetadata(null, aliceCommunity, banner()),
            ).value
            val game = Model.Game(
                id = null,
                world = Model.World(List(3) { Model.Obj(Model.Offset(it.toFloat(), 0f), sprite()) }),
                logics = emptyList(),
                library = Model.Library(objects = listOf(Model.Obj(Model.Offset(0f, 0f), otherSprite()))),
            )

            GameDao.publishGame(alice, experienceId, game)
            GameDao.publishGame(alice, experienceId, game)

            val defaultAvatarAndBannerSharedByBothCommunities = 2L
            val experienceBannerAndTwoObjectSprites = 3L
            assertEquals(
                defaultAvatarAndBannerSharedByBothCommunities + experienceBannerAndTwoObjectSprites,
                Tables.Sprite.selectAll().count(),
            )
            val stored = ExperienceDao.experiences(alice, communityId = aliceCommunity).single().games.first()
            assertEquals(List(3) { sprite().pixels.toList() }, stored.world.objects.map { it.sprite.pixels.toList() })
            assertEquals(otherSprite().pixels.toList(), stored.library.objects.single().sprite.pixels.toList())
        }
    }

    @Test
    fun spritesAreReleasedOnceNothingUsesThem() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)
            val user = caller()
            val communityId = createCommunityAsAdmin(user).value
            val experienceId = ExperienceDao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
            fun gameOf(sprite: Sprite, id: Long? = null) =
                Model.Game(id, Model.World(listOf(Model.Obj(Model.Offset(0f, 0f), sprite))), emptyList())
            val firstGame = GameDao.publishGame(user, experienceId, gameOf(sprite())).value
            val secondGame = GameDao.publishGame(user, experienceId, gameOf(sprite())).value

            GameDao.publishGame(user, experienceId, gameOf(otherSprite(), id = firstGame))
            assertTrue(sprite().isStored())

            GameDao.publishGame(user, experienceId, gameOf(otherSprite(), id = secondGame))
            assertFalse(sprite().isStored())
            assertTrue(otherSprite().isStored())

            val newBanner = Sprite(128, 32, ByteArray(2560) { 1 })
            ExperienceDao.saveExperienceMetadata(user, SaveExperienceMetadata(experienceId, communityId, newBanner))
            assertFalse(banner().isStored())
            assertTrue(newBanner.isStored())
        }
    }

    @Test
    fun copiesOfASpriteMergeDuringMigration() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(LegacySprite)
            SchemaUtils.create(*gameTables.filterNot { it == Tables.Sprite }.toTypedArray())
            val avatar = legacySprite(avatar())
            val banner = legacySprite(banner())
            val experienceBanner = legacySprite(banner())
            val objSprite = legacySprite(avatar())
            legacySprite(sprite())
            val user = Uuid.random()
            val userId = Users.createUser(user)
            val communityId = Tables.Community.insertAndGetId {
                it[this.avatar] = avatar.value
                it[this.banner] = banner.value
                it[durableId] = 1
            }
            Tables.CommunityUserJoin.insert {
                it[this.user] = userId
                it[community] = communityId
            }
            Tables.Experience.insert {
                it[community] = communityId
                it[this.banner] = experienceBanner.value
                it[index] = 0
            }
            Tables.Obj.insert {
                it[game] = Tables.Game.insertAndGetId { it[owner] = userId }
                it[index] = 0
                it[sprite] = objSprite.value
                it[xOffset] = 0f
                it[yOffset] = 0f
            }

            migrateSharedSprites()
            migrateSharedSprites()

            assertEquals(setOf(avatar.value, banner.value), Tables.Sprite.selectAll().map { it[Tables.Sprite.id].value }.toSet())
            assertEquals(banner.value, Tables.Experience.selectAll().single()[Tables.Experience.banner].value)
            assertEquals(avatar.value, Tables.Obj.selectAll().single()[Tables.Obj.sprite].value)
            assertEquals(banner.value, Sprites.intern(banner()).value)
            assertEquals(
                avatar().pixels.toList(),
                CommunityDao.getCommunityMetadata(caller(user)).single().icon.pixels.toList(),
            )
        }
    }

    @Test
    fun anInterruptedSpriteMigrationFinishesWhenRunAgain() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(LegacySprite)
            SchemaUtils.create(*gameTables.filterNot { it == Tables.Sprite }.toTypedArray())
            val original = legacySprite(banner())
            val copy = legacySprite(banner())
            val userId = Users.createUser(Uuid.random())
            val communityId = Tables.Community.insertAndGetId {
                it[avatar] = legacySprite(avatar()).value
                it[banner] = original.value
                it[durableId] = 1
            }
            Tables.Experience.insert {
                it[community] = communityId
                it[banner] = copy.value
                it[index] = 0
            }
            exec("ALTER TABLE SPRITE ADD COLUMN ${identity(Tables.Sprite.hash)} ${Tables.Sprite.hash.columnType.sqlType()}")
            Tables.Sprite.update({ Tables.Sprite.id eq original }) { it[hash] = banner().contentHash() }

            migrateSharedSprites()

            assertEquals(2, Tables.Sprite.selectAll().count())
            assertEquals(original, Tables.Experience.selectAll().single()[Tables.Experience.banner])
            assertEquals(original, Sprites.intern(banner()))
        }
    }

    @Test
    fun newDatabasesSkipTheSpriteMigration() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)
            val spriteId = Sprites.intern(sprite())

            migrateSharedSprites()

            assertEquals(spriteId, Sprites.intern(sprite()))
        }
    }

    @Test
    fun malformedSpritesAreRefused() {
        connectToDatabase()
        val malformed = mapOf(
            "has a color that isn't in the palette" to Sprite(1, 1, byteArrayOf(31)),
            "has too few pixels" to Sprite(8, 8, ByteArray(1)),
            "is empty" to Sprite(0, 0, ByteArray(0)),
        )
        transaction {
            SchemaUtils.create(*gameTables)
            for ((problem, sprite) in malformed) {
                assertFailsWith<IllegalArgumentException>("a sprite that $problem") { Sprites.intern(sprite) }
            }
            assertTrue(Tables.Sprite.selectAll().empty())
        }
    }

    private fun legacySprite(sprite: Sprite) = LegacySprite.insertAndGetId {
        it[width] = sprite.width
        it[height] = sprite.height
        it[pixels] = sprite.pixels
    }

    private val gameTables = arrayOf(
        Tables.Sprite,
        Tables.User,
        Tables.Community,
        Tables.CommunityUserJoin,
        Tables.Experience,
        Tables.ExperienceGameJoin,
        Tables.Game,
        Tables.Trigger,
        Tables.Action,
        Tables.Obj,
    )

    private fun tagFilter(tag: Int) = TagFilter(LogicTag(tag))

    private fun sprite() = Sprite(1, 1, ByteArray(1))

    private fun otherSprite() = Sprite(1, 1, ByteArray(1) { 2 })

    private fun Sprite.isStored() = !Tables.Sprite.selectAll().where { Tables.Sprite.hash eq contentHash() }.empty()

    private fun connectToDatabase() {
        Database.connect(
            "jdbc:h2:mem:server-${Uuid.random()};DB_CLOSE_DELAY=-1;MODE=MYSQL",
            driver = "org.h2.Driver",
        )
    }

    private fun banner() = Sprite(128, 32, ByteArray(2560) { 2 })

    private fun avatar() = Sprite(32, 32, ByteArray(640) { 1 })

    private fun emptyGame() = Model.Game(null, Model.World(emptyList()), emptyList())

    private object LegacySprite : LongIdTable("Sprite") {
        val width = integer("width")
        val height = integer("height")
        val pixels = binary("pixels", 128 * 256)
    }

    private object LegacyCommunity : LongIdTable("Community") {
        val banner = long("banner")
        val avatar = long("avatar")
        val durableId = long("durableId")
        val owner = reference("owner", Tables.User, onDelete = ReferenceOption.CASCADE).index()
    }

    private object LegacyCommunityUserJoin : Table("CommunityUserJoin") {
        val community = long("community")
        val user = long("user")
    }

    private object LegacyExperience : LongIdTable("Experience") {
        val banner = long("banner")
        val community = long("community")
        val index = integer("index")
    }

    private object LegacyGame : LongIdTable("Game") {
        val owner = long("owner")
    }

    private object LegacyObj : LongIdTable("Obj") {
        val game = long("game")
        val index = integer("index")
        val sprite = long("sprite")
        val xOffset = float("xOffset")
        val yOffset = float("yOffset")
        val tag = integer("tag").nullable()
    }

    private object LegacyTrigger : LongIdTable("Trigger") {
        val game = long("game")
        val index = integer("index")
        val variant = integer("variant")
        val tapTarget = integer("tapTarget").nullable()
        val collisionFirstTarget = integer("collisionFirstTarget").nullable()
        val collisionSecondTarget = integer("collisionSecondTarget").nullable()
    }

    private object LegacyAction : Table("Action") {
        val trigger = long("trigger")
        val index = integer("index")
        val variant = integer("variant")
        val moveMover = integer("moveMover").nullable()
        val moveTarget = integer("moveTarget").nullable()
        val moveSpeed = integer("moveSpeed").nullable()
        val moveToMover = integer("moveToMover").nullable()
        val moveToTarget = integer("moveToTarget").nullable()
        val moveToSpeed = integer("moveToSpeed").nullable()
        val moveWithinMover = integer("moveWithinMover").nullable()
        val moveWithinTarget = integer("moveWithinTarget").nullable()
        val moveWithinSpeed = integer("moveWithinSpeed").nullable()
    }
}

private fun caller(uuid: Uuid = Uuid.random(), adminMode: Boolean = false) =
    Caller(uuid, secret = "secret of $uuid", adminMode)

/** Creates a community for a [caller] who may not be in one yet, by making them an admin. */
private fun createCommunityAsAdmin(caller: Caller): EntityID<Long> {
    SchemaUtils.create(Tables.Admin)
    Tables.Admin.insertIgnore { it[user] = Users.requester(caller).id }
    return CommunityDao.createCommunity(caller)
}
