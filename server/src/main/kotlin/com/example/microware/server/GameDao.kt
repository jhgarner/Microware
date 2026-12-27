package com.example.microware.server

import com.example.microware.core.Model.Experience
import com.example.microware.core.Model.Game
import com.example.microware.core.Model.Library
import com.example.microware.core.Model.Logic
import com.example.microware.core.Model.Obj
import com.example.microware.core.Model.Offset
import com.example.microware.core.Model.World
import com.example.microware.game.model.Action
import com.example.microware.game.model.Parameter
import com.example.microware.game.model.Trigger
import kotlin.uuid.Uuid
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.inSubQuery
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder
import org.jetbrains.exposed.v1.jdbc.andWhere
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update

internal object GameDao {
    fun experienceGames(caller: Caller, experienceId: Long): List<Game> {
        val user = Users.requester(caller)
        val owned = user.ownsCommunity(Tables.Experience.community)
        val experience = Tables.Experience
            .select(Tables.Experience.playable, owned)
            .where { (Tables.Experience.id eq experienceId) and user.isMemberOf(Tables.Experience.community) }
            .first()
        require(experience[Tables.Experience.playable] || experience[owned])
        val gameIds = Tables.ExperienceGameJoin
            .select(Tables.ExperienceGameJoin.game)
            .where { Tables.ExperienceGameJoin.experience eq experienceId }
            .map { it[Tables.ExperienceGameJoin.game] }
        val gamesById = loadGames(gameIds)
        return gameIds.mapNotNull { gamesById[it.value] }
    }

    fun publishGame(caller: Caller, experienceId: Long, game: Game): EntityID<Long> {
        val user = Users.requester(caller)
        val isUserMember = !Tables.Experience
            .select(Tables.Experience.id)
            .where { user.isMemberOf(Tables.Experience.community) }
            .andWhere { Tables.Experience.id eq experienceId }
            .andWhere { Tables.Experience.publishable eq true }
            .empty()
        require(isUserMember)
        val gameId = writeGame(user, game)
        Tables.ExperienceGameJoin.insertIgnore {
            it[experience] = experienceId
            it[this.game] = gameId
        }
        val gameCount = Tables.ExperienceGameJoin
            .selectAll()
            .where { Tables.ExperienceGameJoin.experience eq experienceId }
            .count()
        require(gameCount <= Experience.MaxGames) { "The experience is full" }
        return gameId
    }

    fun publishedAt(caller: Caller, gameId: Long): List<EntityID<Long>> {
        val user = Users.requester(caller)
        val owner = Tables.Game
            .select(Tables.Game.owner)
            .where(Tables.Game.id eq gameId)
            .firstOrNull()?.get(Tables.Game.owner)
        if (owner == null || !user.owns(owner)) return listOf()
        return Tables.ExperienceGameJoin
            .select(Tables.ExperienceGameJoin.experience)
            .where(Tables.ExperienceGameJoin.game eq gameId)
            .map { it[Tables.ExperienceGameJoin.experience] }
    }

    fun unpublishGame(caller: Caller, experienceId: Long, gameId: Long) {
        val user = Users.requester(caller)
        val gameOwner = Tables.Game
            .select(Tables.Game.owner)
            .where(Tables.Game.id eq gameId)
            .first()[Tables.Game.owner]
        val communityId = Tables.Experience
            .select(Tables.Experience.community)
            .where(Tables.Experience.id eq experienceId)
            .first()[Tables.Experience.community]
        require(user.owns(gameOwner) || CommunityDao.isCommunityOwner(user, communityId.value))
        Tables.ExperienceGameJoin.deleteWhere { (game eq gameId) and (experience eq experienceId) }
    }

    /**
     * The games a member published to any experience of a community. Experiences that can't be
     * played only show their games to the community's owner and to the member who made them.
     */
    fun memberGames(caller: Caller, communityId: Long, memberUuid: Uuid): List<Game> {
        val requester = Users.requester(caller)
        require(CommunityDao.isCommunityMember(requester, communityId))
        val member = Users.id(memberUuid)
        val seesEverything = CommunityDao.isCommunityOwner(requester, communityId) || requester.owns(member)
        val gameIds = (Tables.ExperienceGameJoin innerJoin Tables.Experience innerJoin Tables.Game)
            .select(Tables.Game.id)
            .withDistinct()
            .where { (Tables.Experience.community eq communityId) and (Tables.Game.owner eq member) }
            .apply { if (!seesEverything) andWhere { Tables.Experience.playable eq true } }
            .orderBy(Tables.Game.id to SortOrder.ASC)
            .map { it[Tables.Game.id] }
        val gamesById = loadGames(gameIds)
        return gameIds.mapNotNull { gamesById[it.value] }
    }

    /** Takes a game out of every experience of a community. */
    fun removeCommunityGame(caller: Caller, communityId: Long, gameId: Long) {
        val requester = Users.requester(caller)
        val gameOwner = Tables.Game
            .select(Tables.Game.owner)
            .where(Tables.Game.id eq gameId)
            .first()[Tables.Game.owner]
        require(requester.owns(gameOwner) || CommunityDao.isCommunityOwner(requester, communityId))
        val experiences = Tables.Experience
            .select(Tables.Experience.id)
            .where { Tables.Experience.community eq communityId }
        Tables.ExperienceGameJoin.deleteWhere { (game eq gameId) and (experience inSubQuery experiences) }
    }

    fun loadGames(gameIds: List<EntityID<Long>>): Map<Long, Game> {
        val objectsByContents = if (gameIds.isEmpty()) {
            emptyMap()
        } else {
            (Tables.Obj innerJoin Tables.Sprite)
                .selectAll()
                .where { Tables.Obj.game inList gameIds }
                .orderBy(Tables.Obj.game to SortOrder.ASC, Tables.Obj.index to SortOrder.ASC)
                .groupBy(
                    { row -> Contents(row[Tables.Obj.game].value, row[Tables.Obj.shelved]) },
                    { row ->
                        Obj(
                            offset = Offset(row[Tables.Obj.xOffset], row[Tables.Obj.yOffset]),
                            sprite = row.toSprite(),
                            tags = row[Tables.Obj.tags].toSet(),
                        )
                    },
                )
        }

        val triggers = if (gameIds.isEmpty()) {
            emptyList()
        } else {
            Tables.Trigger
                .selectAll()
                .where { Tables.Trigger.game inList gameIds }
                .orderBy(
                    Tables.Trigger.game to SortOrder.ASC,
                    Tables.Trigger.index to SortOrder.ASC,
                )
                .map { row ->
                    StoredTrigger(
                        id = row[Tables.Trigger.id],
                        contents = Contents(row[Tables.Trigger.game].value, row[Tables.Trigger.shelved]),
                        trigger = row.toTrigger(),
                    )
                }
        }
        val actionsByTrigger = if (triggers.isEmpty()) {
            emptyMap()
        } else {
            Tables.Action
                .selectAll()
                .where { Tables.Action.trigger inList triggers.map { it.id } }
                .orderBy(
                    Tables.Action.trigger to SortOrder.ASC,
                    Tables.Action.index to SortOrder.ASC,
                )
                .map { row -> row[Tables.Action.trigger] to row.toAction() }
                .groupBy({ it.first }, { it.second })
        }
        val logicsByContents = triggers
            .groupBy { it.contents }
            .mapValues { (_, gameTriggers) ->
                gameTriggers.map { trigger ->
                    Logic(trigger.trigger, actionsByTrigger[trigger.id].orEmpty())
                }
            }

        val gameRows = (Tables.Game leftJoin Tables.Sprite)
            .selectAll()
            .where { Tables.Game.id inList gameIds }
            .associateBy { row -> row[Tables.Game.id] }

        return gameIds.associate { gameId ->
            val row = gameRows.getValue(gameId)
            val game = Contents(gameId.value, shelved = false)
            val library = Contents(gameId.value, shelved = true)
            gameId.value to Game(
                id = gameId.value,
                world = World(objectsByContents[game].orEmpty()),
                logics = logicsByContents[game].orEmpty(),
                library = Library(
                    objects = objectsByContents[library].orEmpty(),
                    logics = logicsByContents[library].orEmpty(),
                ),
                settings = row.toSettings(),
                banner = row[Tables.Game.banner]?.let { row.toSprite() },
            )
        }
    }

    private fun writeGame(user: Requester, game: Game): EntityID<Long> {
        val gameId = game.id
        if (gameId != null) {
            val dbGame = Tables.Game.select(Tables.Game.owner, Tables.Game.banner)
                .where(Tables.Game.id.eq(gameId))
                .firstOrNull()
            if (dbGame != null && user.owns(dbGame[Tables.Game.owner])) {
                val oldSprites = Tables.Obj
                    .select(Tables.Obj.sprite)
                    .where { Tables.Obj.game eq gameId }
                    .map { it[Tables.Obj.sprite] } + listOfNotNull(dbGame[Tables.Game.banner])
                Tables.Obj.deleteWhere { this.game eq gameId }
                Tables.Trigger.deleteWhere { this.game eq gameId }
                Tables.Game.update({ Tables.Game.id eq gameId }) { it.setOwnColumns(game) }
                val gameEntityId = EntityID(gameId, Tables.Game)
                writeContents(gameEntityId, game)
                Sprites.release(oldSprites)
                return gameEntityId
            }
        }
        return createGame(user.id, game)
    }

    private fun createGame(userId: EntityID<Long>, game: Game): EntityID<Long> {
        val gameId = Tables.Game.insertAndGetId {
            it[owner] = userId
            it.setOwnColumns(game)
        }
        writeContents(gameId, game)
        return gameId
    }

    private fun UpdateBuilder<*>.setOwnColumns(game: Game) {
        this[Tables.Game.deciseconds] = game.settings.deciseconds
        this[Tables.Game.timeoutResult] = game.settings.timeoutResult
        this[Tables.Game.banner] = game.banner?.let(Sprites::intern)
    }

    private fun writeContents(gameId: EntityID<Long>, game: Game) {
        game.world.objects.forEachIndexed { i, obj -> writeObj(gameId, i, obj, shelved = false) }
        game.logics.forEachIndexed { i, logic -> writeLogic(gameId, i, logic, shelved = false) }
        game.library.objects.forEachIndexed { i, obj -> writeObj(gameId, i, obj, shelved = true) }
        game.library.logics.forEachIndexed { i, logic -> writeLogic(gameId, i, logic, shelved = true) }
    }

    private fun writeObj(gameId: EntityID<Long>, i: Int, obj: Obj, shelved: Boolean) = Tables.Obj.insert {
        it[game] = gameId
        it[index] = i
        it[this.shelved] = shelved
        it[sprite] = Sprites.intern(obj.sprite)
        it[xOffset] = obj.offset.x
        it[yOffset] = obj.offset.y
        it[tags] = obj.tags.toList()
    }

    private fun writeLogic(gameId: EntityID<Long>, i: Int, logic: Logic, shelved: Boolean) {
        val triggerId = Tables.Trigger.insertAndGetId {
            it[game] = gameId
            it[index] = i
            it[this.shelved] = shelved
            it[variant] = when (val trigger = logic.trigger) {
                Trigger.Start -> 0
                is Trigger.Release -> {
                    it[tapTargetTags] = trigger.target.toColumn()
                    1
                }

                is Trigger.Press -> {
                    it[tapTargetTags] = trigger.target.toColumn()
                    3
                }

                is Trigger.Contact -> {
                    it[collisionFirstTargetTags] = trigger.firstTarget.toColumn()
                    it[collisionSecondTargetTags] = trigger.secondTarget.toColumn()
                    it[collisionFirstTargetCount] = trigger.firstTargetCount
                    when (trigger) {
                        is Trigger.Collision -> 2
                        is Trigger.Separation -> 4
                    }
                }
            }
        }
        logic.actions.forEachIndexed { actionIndex, action ->
            Tables.Action.insert {
                it[trigger] = triggerId
                it[index] = actionIndex
                it[variant] = when (action) {
                    Action.Win -> 0
                    Action.Lose -> 1
                    is Action.Move -> {
                        it[moveMoverTags] = action.mover.toColumn()
                        it[moveMoverParameter] = action.mover as? Parameter
                        it[moveTarget] = action.target.ordinal
                        it[moveSpeed] = action.speed
                        2
                    }

                    is Action.MoveTo -> {
                        it[moveToMoverTags] = action.mover.toColumn()
                        it[moveToMoverParameter] = action.mover as? Parameter
                        it[moveToTargetTags] = action.target.toColumn()
                        it[moveToTargetParameter] = action.target as? Parameter
                        it[moveToSpeed] = action.speed
                        3
                    }

                    is Action.MoveWithin -> {
                        it[moveWithinMoverTags] = action.mover.toColumn()
                        it[moveWithinMoverParameter] = action.mover as? Parameter
                        it[moveWithinTargetTags] = action.target.toColumn()
                        it[moveWithinTargetParameter] = action.target as? Parameter
                        it[moveWithinSpeed] = action.speed
                        4
                    }
                }
            }
        }
    }
}

/** Either a game's own objects and logic or those on its library's shelf. */
private data class Contents(val gameId: Long, val shelved: Boolean)

private data class StoredTrigger(
    val id: EntityID<Long>,
    val contents: Contents,
    val trigger: Trigger,
)
