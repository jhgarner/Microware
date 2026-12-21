package com.example.microware.server

import com.example.microware.core.Model
import com.example.microware.core.Model.SaveExperienceMetadata
import com.example.microware.core.Model.Sprite
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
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
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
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
            val communityId = Dao.createCommunity(user).value
            communityId to Dao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
        }
        val gameIds = transaction {
            List(Model.Experience.MaxGames) { Dao.publishGame(user, experienceId, emptyGame()).value }
        }

        assertFailsWith<IllegalArgumentException> {
            transaction { Dao.publishGame(user, experienceId, emptyGame()) }
        }
        transaction {
            val update = Model.Game(gameIds.first(), Model.World(emptyList()), emptyList())
            assertEquals(gameIds.first(), Dao.publishGame(user, experienceId, update).value)
            assertEquals(gameIds.toSet(), Dao.experiences(user, communityId).single().games.map { it.id }.toSet())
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
            val communityId = Dao.createCommunity(user).value
            val defaultFlags = Dao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
            val unavailableForPlay = Dao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(
                    null,
                    communityId,
                    banner(),
                    playable = false,
                    publishable = true,
                ),
            ).value
            val unavailableForPublish = Dao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(
                    null,
                    communityId,
                    banner(),
                    playable = true,
                    publishable = false,
                ),
            ).value

            val metadata = Dao.getExperienceMetadatas(user, communityId).associateBy { it.id }
            assertTrue(metadata.getValue(defaultFlags).playable)
            assertTrue(metadata.getValue(defaultFlags).publishable)
            assertFalse(metadata.getValue(unavailableForPlay).playable)
            assertTrue(metadata.getValue(unavailableForPlay).publishable)
            assertTrue(metadata.getValue(unavailableForPublish).playable)
            assertFalse(metadata.getValue(unavailableForPublish).publishable)

            assertEquals(
                listOf(defaultFlags, unavailableForPublish),
                Dao.experiences(user, communityId).map { it.id },
            )
            assertEquals(
                setOf(defaultFlags, unavailableForPlay),
                Dao.publishableExperiences(user).flatMap { it.experiences }.map { it.id }.toSet(),
            )
            assertFailsWith<IllegalArgumentException> {
                Dao.publishGame(user, unavailableForPublish, emptyGame())
            }

            val gameId = Dao.publishGame(user, unavailableForPlay, emptyGame()).value
            Dao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(
                    unavailableForPlay,
                    communityId,
                    banner(),
                    playable = false,
                    publishable = false,
                ),
            )
            Dao.unpublishGame(user, unavailableForPlay, gameId)
            assertTrue(Dao.publishedAt(user, gameId).isEmpty())
            assertEquals(setOf(defaultFlags), Dao.publishableExperiences(user)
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
            val communityId = Dao.createCommunity(owner).value
            Dao.joinCommunity(member, Dao.getCommunityMetadata(owner).single().code)
            assertTrue(Dao.getCommunityMetadata(owner).single().owned)
            assertFalse(Dao.getCommunityMetadata(member).single().owned)

            assertFailsWith<IllegalArgumentException> {
                Dao.saveExperienceMetadata(member, SaveExperienceMetadata(null, communityId, banner()))
            }
            val hidden = Dao.saveExperienceMetadata(
                owner,
                SaveExperienceMetadata(null, communityId, banner(), playable = false),
            ).value
            val gameId = Dao.publishGame(member, hidden, emptyGame()).value

            assertEquals(listOf(gameId), Dao.experienceGames(owner, hidden).map { it.id })
            assertFailsWith<IllegalArgumentException> { Dao.experienceGames(member, hidden) }

            Dao.saveExperienceMetadata(owner, SaveExperienceMetadata(hidden, communityId, banner()))
            assertEquals(listOf(gameId), Dao.experienceGames(member, hidden).map { it.id })

            Dao.unpublishGame(owner, hidden, gameId)
            assertTrue(Dao.experienceGames(member, hidden).isEmpty())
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
            Tables.Admin.insert { it[user] = Dao.createUser(admin.uuid) }
            val communityId = Dao.createCommunity(owner).value
            val hidden = Dao.saveExperienceMetadata(
                owner,
                SaveExperienceMetadata(null, communityId, banner(), playable = false),
            ).value
            val gameId = Dao.publishGame(owner, hidden, emptyGame()).value

            assertTrue(Dao.isAdmin(admin))
            assertTrue(Dao.getCommunityMetadata(admin).isEmpty())
            assertFailsWith<NoSuchElementException> { Dao.experienceGames(admin, hidden) }

            assertTrue(Dao.getCommunityMetadata(adminMode).single().owned)
            assertEquals(listOf(gameId), Dao.experienceGames(adminMode, hidden).map { it.id })
            assertEquals(listOf(hidden), Dao.publishedAt(adminMode, gameId).map { it.value })
            val edited = Model.Game(gameId, Model.World(emptyList()), emptyList())
            assertEquals(gameId, Dao.publishGame(adminMode, hidden, edited).value)
            Dao.saveExperienceMetadata(adminMode, SaveExperienceMetadata(hidden, communityId, banner()))
            assertEquals(listOf(hidden), Dao.experiences(owner, communityId).map { it.id })

            Dao.unpublishGame(adminMode, hidden, gameId)
            assertTrue(Dao.experienceGames(owner, hidden).isEmpty())
        }
    }

    @Test
    fun membersSeeEachOtherAndTheirPublishedGames() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)
            val owner = caller()
            val member = caller()
            val communityId = Dao.createCommunity(owner).value
            val code = Tables.Community.select(Tables.Community.durableId).first()[Tables.Community.durableId]
            Dao.joinCommunity(member, code)
            val playable = Dao.saveExperienceMetadata(owner, SaveExperienceMetadata(null, communityId, banner())).value
            val hidden = Dao.saveExperienceMetadata(
                owner,
                SaveExperienceMetadata(null, communityId, banner(), playable = false),
            ).value
            val shown = Dao.publishGame(member, playable, emptyGame()).value
            val unplayable = Dao.publishGame(member, hidden, emptyGame()).value

            val members = Dao.communityMembers(member, communityId).associate { it.uuid to it.owner }
            assertEquals(mapOf(owner.uuid.toHexString() to true, member.uuid.toHexString() to false), members)
            assertEquals(listOf(shown, unplayable), Dao.memberGames(owner, communityId, member.uuid).map { it.id })
            assertEquals(listOf(shown, unplayable), Dao.memberGames(member, communityId, member.uuid).map { it.id })

            val onlooker = caller()
            Dao.joinCommunity(onlooker, code)
            assertEquals(listOf(shown), Dao.memberGames(onlooker, communityId, member.uuid).map { it.id })
            assertFailsWith<IllegalArgumentException> { Dao.removeCommunityGame(onlooker, communityId, shown) }

            Dao.removeCommunityGame(member, communityId, shown)
            Dao.removeCommunityGame(owner, communityId, unplayable)
            assertEquals(emptyList(), Dao.memberGames(owner, communityId, member.uuid))

            assertFailsWith<IllegalArgumentException> { Dao.removeMember(member, communityId, onlooker.uuid) }
            assertFailsWith<IllegalArgumentException> { Dao.removeMember(owner, communityId, owner.uuid) }
            Dao.removeMember(owner, communityId, onlooker.uuid)
            assertEquals(
                setOf(owner.uuid.toHexString(), member.uuid.toHexString()),
                Dao.communityMembers(owner, communityId).map { it.uuid }.toSet(),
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
            Tables.Admin.insert { it[user] = Dao.createUser(admin.uuid) }
            val communityId = Dao.createCommunity(founder).value
            val code = Dao.getCommunityMetadata(founder).single().code
            Dao.joinCommunity(member, code)
            Dao.joinCommunity(admin, code)
            fun owners() = Dao.communityMembers(founder, communityId).filter { it.owner }.map { it.uuid }.toSet()

            assertFailsWith<IllegalArgumentException> { Dao.setOwner(member, communityId, member.uuid, owner = true) }
            Dao.setOwner(founder, communityId, member.uuid, owner = true)
            assertTrue(Dao.getCommunityMetadata(member).single().owned)
            assertFailsWith<IllegalArgumentException> { Dao.removeMember(member, communityId, founder.uuid) }

            assertFailsWith<IllegalArgumentException> { Dao.setOwner(member, communityId, member.uuid, owner = false) }
            Dao.setOwner(member, communityId, founder.uuid, owner = false)
            assertEquals(setOf(member.uuid.toHexString()), owners())

            Dao.setOwner(admin, communityId, admin.uuid, owner = true)
            assertFailsWith<IllegalArgumentException> { Dao.setOwner(admin, communityId, admin.uuid, owner = false) }
            assertEquals(setOf(member.uuid.toHexString(), admin.uuid.toHexString()), owners())

            Dao.removeMember(member, communityId, founder.uuid)
            assertFailsWith<IllegalArgumentException> { Dao.setOwner(member, communityId, founder.uuid, owner = true) }
        }
    }

    @Test
    fun communityOwnersBecomeOwningMembersDuringMigration() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(Tables.Sprite, Tables.User, LegacyCommunity, LegacyCommunityUserJoin)
            val (owner, member) = List(2) { Uuid.random() }
            val ownerId = Dao.createUser(owner)
            val communityId = LegacyCommunity.insertAndGetId {
                it[avatar] = Sprites.intern(avatar()).value
                it[banner] = Sprites.intern(banner()).value
                it[durableId] = 1
                it[this.owner] = ownerId
            }
            for (userId in listOf(ownerId, Dao.createUser(member))) {
                LegacyCommunityUserJoin.insert {
                    it[community] = communityId.value
                    it[user] = userId.value
                }
            }

            migrateCommunityOwners()
            migrateCommunityOwners()

            val members = Dao.communityMembers(caller(member), communityId.value).associate { it.uuid to it.owner }
            assertEquals(mapOf(owner.toHexString() to true, member.toHexString() to false), members)
            Dao.createCommunity(caller(member))
        }
    }

    @Test
    fun onlyAdminsMayUseAdminMode() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(Tables.Admin, *gameTables)

            val pretender = caller(adminMode = true)

            assertFalse(Dao.isAdmin(pretender))
            assertFailsWith<IllegalArgumentException> { Dao.getCommunityMetadata(pretender) }
        }
    }

    @Test
    fun onlyTheFirstSecretMayActAsAUser() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)

            val user = caller()
            val impostor = user.copy(secret = "guess")
            Dao.createCommunity(user)

            assertFailsWith<IllegalArgumentException> { Dao.getCommunityMetadata(impostor) }
            assertEquals(1, Dao.getCommunityMetadata(user).size)
        }
    }

    @Test
    fun usersFromBeforeSecretsAreClaimedByTheirFirstSecret() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)

            val uuid = Uuid.random()
            Dao.createUser(uuid)
            val user = caller(uuid)
            Dao.createCommunity(user)

            assertFailsWith<IllegalArgumentException> { Dao.getCommunityMetadata(user.copy(secret = "late")) }
            assertEquals(1, Dao.getCommunityMetadata(user).size)
        }
    }

    @Test
    fun existingExperienceRowsGainEnabledFlagsDuringMigration() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(Tables.Sprite, Tables.User, Tables.Community, Tables.CommunityUserJoin)

            val user = caller()
            val communityId = Dao.createCommunity(user).value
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
            val communityId = Dao.createCommunity(user).value
            val experienceId = Dao.saveExperienceMetadata(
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

            Dao.publishGame(user, experienceId, game)

            val stored = Dao.experiences(user, communityId).single().games.single()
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
            val communityId = Dao.createCommunity(user).value
            val experienceId = Dao.saveExperienceMetadata(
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

            val gameId = Dao.publishGame(user, experienceId, game).value
            val stored = Dao.experiences(user, communityId).single().games.single()

            assertEquals(listOf(setOf(1)), stored.world.objects.map { it.tags })
            assertEquals(listOf(Action.Win), stored.logics.single().actions)
            assertEquals(listOf(setOf(2), setOf(3)), stored.library.objects.map { it.tags })
            assertEquals(Trigger.Press(tagFilter(2)), stored.library.logics.single().trigger)
            assertEquals(listOf(Action.Lose), stored.library.logics.single().actions)

            Dao.publishGame(
                user,
                experienceId,
                Model.Game(gameId, stored.world, stored.logics),
            )
            val republished = Dao.experiences(user, communityId).single().games.single()
            assertEquals(emptyList(), republished.library.objects)
            assertEquals(emptyList(), republished.library.logics)
        }
    }

    @Test
    fun gamesKeepTheirEmptyFilters() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)
            val user = caller()
            val communityId = Dao.createCommunity(user).value
            val experienceId = Dao.saveExperienceMetadata(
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

            Dao.publishGame(user, experienceId, game)

            val stored = Dao.experiences(user, communityId).single().games.single().logics.single()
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
            val communityId = Dao.createCommunity(user).value
            val experienceId = Dao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
            val gameId = Dao.publishGame(user, experienceId, emptyGame()).value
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

            val migrated = Dao.experiences(user, communityId).single().games.single()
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

            Dao.publishGame(
                user,
                experienceId,
                Model.Game(
                    gameId,
                    Model.World(listOf(Model.Obj(Model.Offset(0f, 0f), sprite(), setOf(1, 2)))),
                    emptyList(),
                ),
            )
            migrateTagSets()
            val republished = Dao.experiences(user, communityId).single().games.single()
            assertEquals(listOf(setOf(1, 2)), republished.world.objects.map { it.tags })
        }
    }

    @Test
    fun identicalSpritesAreStoredOnceAcrossUsersAndGames() {
        connectToDatabase()
        transaction {
            SchemaUtils.create(*gameTables)
            val (alice, bob) = List(2) { caller() }
            val aliceCommunity = Dao.createCommunity(alice).value
            Dao.createCommunity(bob)
            val experienceId = Dao.saveExperienceMetadata(
                alice,
                SaveExperienceMetadata(null, aliceCommunity, banner()),
            ).value
            val game = Model.Game(
                id = null,
                world = Model.World(List(3) { Model.Obj(Model.Offset(it.toFloat(), 0f), sprite()) }),
                logics = emptyList(),
                library = Model.Library(objects = listOf(Model.Obj(Model.Offset(0f, 0f), otherSprite()))),
            )

            Dao.publishGame(alice, experienceId, game)
            Dao.publishGame(alice, experienceId, game)

            val defaultAvatarAndBannerSharedByBothCommunities = 2L
            val experienceBannerAndTwoObjectSprites = 3L
            assertEquals(
                defaultAvatarAndBannerSharedByBothCommunities + experienceBannerAndTwoObjectSprites,
                Tables.Sprite.selectAll().count(),
            )
            val stored = Dao.experiences(alice, communityId = aliceCommunity).single().games.first()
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
            val communityId = Dao.createCommunity(user).value
            val experienceId = Dao.saveExperienceMetadata(
                user,
                SaveExperienceMetadata(null, communityId, banner()),
            ).value
            fun gameOf(sprite: Sprite, id: Long? = null) =
                Model.Game(id, Model.World(listOf(Model.Obj(Model.Offset(0f, 0f), sprite))), emptyList())
            val firstGame = Dao.publishGame(user, experienceId, gameOf(sprite())).value
            val secondGame = Dao.publishGame(user, experienceId, gameOf(sprite())).value

            Dao.publishGame(user, experienceId, gameOf(otherSprite(), id = firstGame))
            assertTrue(sprite().isStored())

            Dao.publishGame(user, experienceId, gameOf(otherSprite(), id = secondGame))
            assertFalse(sprite().isStored())
            assertTrue(otherSprite().isStored())

            val newBanner = Sprite(128, 32, ByteArray(128 * 32) { 1 })
            Dao.saveExperienceMetadata(user, SaveExperienceMetadata(experienceId, communityId, newBanner))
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
            val userId = Dao.createUser(user)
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
                Dao.getCommunityMetadata(caller(user)).single().icon.pixels.toList(),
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
            val userId = Dao.createUser(Uuid.random())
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

    private fun banner() = Sprite(128, 32, ByteArray(128 * 32))

    private fun avatar() = Sprite(32, 32, ByteArray(640) { 3 })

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
