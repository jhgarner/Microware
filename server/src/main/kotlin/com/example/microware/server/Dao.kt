package com.example.microware.server

import com.example.microware.community.DurableId
import com.example.microware.core.Model.CommunityMetadata
import com.example.microware.core.Model.Experience
import com.example.microware.core.Model.ExperienceMetadata
import com.example.microware.core.Model.Game
import com.example.microware.core.Model.Library
import com.example.microware.core.Model.Logic
import com.example.microware.core.Model.Member
import com.example.microware.core.Model.Obj
import com.example.microware.core.Model.Offset
import com.example.microware.core.Model.PublishableExperience
import com.example.microware.core.Model.SaveExperienceMetadata
import com.example.microware.core.Model.Sprite
import com.example.microware.core.Model.World
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Parameter
import com.example.microware.game.model.Selector
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import org.jetbrains.exposed.v1.core.Alias
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.inSubQuery
import org.jetbrains.exposed.v1.jdbc.andWhere
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.security.MessageDigest
import kotlin.uuid.Uuid

object Dao {
    fun isAdmin(caller: Caller): Boolean = isAdmin(authenticate(caller))

    private fun isAdmin(user: EntityID<Long>): Boolean =
        !Tables.Admin.selectAll().where { Tables.Admin.user eq user }.empty()

    private fun requester(caller: Caller): Requester {
        val user = authenticate(caller)
        require(!caller.adminMode || isAdmin(user)) { "Only admins may use admin mode" }
        return Requester(user, caller.adminMode)
    }

    /** The caller's user, which their secret creates if it is new or claims if it predates secrets. */
    private fun authenticate(caller: Caller): EntityID<Long> {
        val secretHash = caller.secret.secretHash()
        val user = Tables.User
            .select(Tables.User.id, Tables.User.secretHash)
            .where { isUser(caller.uuid) }
            .firstOrNull()
            ?: return createUser(caller.uuid, secretHash)

        val userId = user[Tables.User.id]
        when (val storedHash = user[Tables.User.secretHash]) {
            null -> Tables.User.update({ Tables.User.id eq userId }) { it[this.secretHash] = secretHash }
            else -> require(MessageDigest.isEqual(storedHash, secretHash)) { "Wrong secret" }
        }
        return userId
    }

    fun createUser(uuid: Uuid, secretHash: ByteArray? = null): EntityID<Long> = uuid.toLongs { upperBits, lowerBits ->
        Tables.User.insertAndGetId {
            it[upper] = upperBits
            it[lower] = lowerBits
            it[this.secretHash] = secretHash
        }
    }

    fun createCommunity(caller: Caller): EntityID<Long> {
        val userId = requester(caller).id
        val avatarSprite = Sprite(32, 32, ByteArray(640))
        val bannerSprite = Sprite(128, 32, ByteArray(2560))
        val communityId = Tables.Community.insertAndGetId {
            it[durableId] = DurableId().bits
            it[avatar] = Sprites.intern(avatarSprite)
            it[banner] = Sprites.intern(bannerSprite)
        }
        Tables.CommunityUserJoin.insert {
            it[user] = userId
            it[community] = communityId
            it[owner] = true
        }
        return communityId
    }

    fun updateCommunityAvatar(caller: Caller, communityId: Long, newAvatar: Sprite) {
        val user = requester(caller)
        val oldAvatar = Tables.Community.select(Tables.Community.avatar)
            .where((Tables.Community.id eq communityId) and user.ownsCommunity(Tables.Community.id))
            .first()[Tables.Community.avatar]
        Tables.Community.update(where = { (Tables.Community.id eq communityId) }) {
            it[avatar] = Sprites.intern(newAvatar)
        }
        Sprites.release(listOf(oldAvatar))
    }

    fun updateCommunityBanner(caller: Caller, communityId: Long, newBanner: Sprite) {
        val user = requester(caller)
        val oldBanner = Tables.Community.select(Tables.Community.banner)
            .where((Tables.Community.id eq communityId) and user.ownsCommunity(Tables.Community.id))
            .first()[Tables.Community.banner]
        Tables.Community.update(where = { (Tables.Community.id eq communityId) }) {
            it[banner] = Sprites.intern(newBanner)
        }
        Sprites.release(listOf(oldBanner))
    }

    fun updateDurableId(caller: Caller, communityId: Long, newDurableId: Long) {
        val user = requester(caller)
        Tables.Community.update(where = { (Tables.Community.id eq communityId) and user.ownsCommunity(Tables.Community.id) }) {
            it[durableId] = newDurableId
        }
    }

    fun getBanners(caller: Caller): List<Sprite> {
        val user = requester(caller)
        val bannerTable = Tables.Sprite.alias("banners")
        return Tables.Community
            .join(
                otherTable = bannerTable,
                joinType = JoinType.INNER,
                onColumn = Tables.Community.banner,
                otherColumn = bannerTable[Tables.Sprite.id],
            )
            .select(
                bannerTable[Tables.Sprite.width],
                bannerTable[Tables.Sprite.height],
                bannerTable[Tables.Sprite.pixels],
            )
            .where(user.isMemberOf(Tables.Community.id))
            .map { it.toSprite(bannerTable) }
            .toList()
    }

    fun getCommunityMetadata(caller: Caller): List<CommunityMetadata> {
        val user = requester(caller)
        val bannerTable = Tables.Sprite.alias("banners")
        val avatarTable = Tables.Sprite.alias("avatars")
        val owned = user.ownsCommunity(Tables.Community.id)
        return Tables.Community
            .join(
                otherTable = bannerTable,
                joinType = JoinType.INNER,
                onColumn = Tables.Community.banner,
                otherColumn = bannerTable[Tables.Sprite.id],
            )
            .join(
                otherTable = avatarTable,
                joinType = JoinType.INNER,
                onColumn = Tables.Community.avatar,
                otherColumn = avatarTable[Tables.Sprite.id],
            )
            .select(
                Tables.Community.id,
                Tables.Community.durableId,
                owned,
                avatarTable[Tables.Sprite.width],
                avatarTable[Tables.Sprite.height],
                avatarTable[Tables.Sprite.pixels],
                bannerTable[Tables.Sprite.width],
                bannerTable[Tables.Sprite.height],
                bannerTable[Tables.Sprite.pixels],
            )
            .where(user.isMemberOf(Tables.Community.id))
            .map {
                CommunityMetadata(
                    id = it[Tables.Community.id].value,
                    code = it[Tables.Community.durableId],
                    icon = it.toSprite(avatarTable),
                    banner = it.toSprite(bannerTable),
                    owned = it[owned],
                )
            }
    }

    fun joinCommunity(caller: Caller, communityDurableId: Long): EntityID<Long> {
        val userId = requester(caller).id
        val communityId = Tables.Community.select(Tables.Community.id)
            .where(Tables.Community.durableId eq communityDurableId)
            .first()[Tables.Community.id]
        Tables.CommunityUserJoin.insertIgnore {
            it[user] = userId
            it[community] = communityId
        }
        return communityId
    }

    fun experiences(caller: Caller, communityId: Long): List<Experience> {
        val user = requester(caller)
        val experienceRows =
            (Tables.Experience leftJoin Tables.ExperienceGameJoin)
                .join(
                    otherTable = Tables.Game,
                    joinType = JoinType.LEFT,
                    onColumn = Tables.ExperienceGameJoin.game,
                    otherColumn = Tables.Game.id,
                )
                .selectAll()
                .where { user.isMemberOf(Tables.Experience.community) }
                .andWhere { Tables.Experience.community eq communityId }
                .andWhere { Tables.Experience.playable eq true }
                .orderBy(
                    Tables.Experience.index to SortOrder.ASC,
                )
                .toList()

        if (experienceRows.isEmpty()) return emptyList()

        val gameIds = experienceRows
            .mapNotNull { it.getOrNull(Tables.Game.id) }
            .distinct()
        val bannerIds = experienceRows
            .map { it[Tables.Experience.banner] }
            .distinct()

        val bannersById = Tables.Sprite
            .selectAll()
            .where { Tables.Sprite.id inList bannerIds }
            .associate { row -> row[Tables.Sprite.id].value to row.toSprite() }

        val gamesById = loadGames(gameIds)

        return experienceRows
            .groupBy { it[Tables.Experience.id].value }
            .map { (experienceId, rows) ->
                val firstRow = rows.first()
                Experience(
                    id = experienceId,
                    banner = bannersById[firstRow[Tables.Experience.banner].value]
                        ?: Sprite(10, 10, ByteArray(100)),
                    games = rows
                        .mapNotNull { row -> row.getOrNull(Tables.Game.id) }
                        .distinct()
                        .mapNotNull { gamesById[it.value] },
                )
            }
    }

    fun experienceGames(caller: Caller, experienceId: Long): List<Game> {
        val user = requester(caller)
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

    private fun loadGames(gameIds: List<EntityID<Long>>): Map<Long, Game> {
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

        return gameIds.associate { gameId ->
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
            )
        }
    }

    fun getSprite(spriteId: EntityID<Long>): Sprite = Tables.Sprite
        .selectAll()
        .where { Tables.Sprite.id eq spriteId }
        .map { it.toSprite() }
        .firstOrNull()
        ?: Sprite(10, 10, ByteArray(100))

    fun publishGame(caller: Caller, experienceId: Long, game: Game): EntityID<Long> {
        val user = requester(caller)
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
        val user = requester(caller)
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

    fun getExperienceMetadatas(caller: Caller, communityId: Long): List<ExperienceMetadata> {
        val user = requester(caller)
        val isUserMember = !Tables.Community
            .select(Tables.Community.id)
            .where { user.isMemberOf(Tables.Community.id) }
            .andWhere { Tables.Community.id eq communityId }
            .empty()
        require(isUserMember)
        return Tables.Experience
            .join(
                onColumn = Tables.Experience.banner,
                otherTable = Tables.Sprite,
                otherColumn = Tables.Sprite.id,
                joinType = JoinType.INNER,
            )
            .select(
                Tables.Experience.id,
                Tables.Experience.community,
                Tables.Sprite.pixels,
                Tables.Sprite.width,
                Tables.Sprite.height,
                Tables.Experience.playable,
                Tables.Experience.publishable,
            )
            .where(Tables.Experience.community eq communityId)
            .orderBy(Tables.Experience.index to SortOrder.ASC)
            .map {
                ExperienceMetadata(
                    id = it[Tables.Experience.id].value,
                    banner = it.toSprite(),
                    playable = it[Tables.Experience.playable],
                    publishable = it[Tables.Experience.publishable],
                )
            }
    }

    fun saveExperienceMetadata(
        caller: Caller,
        metadata: SaveExperienceMetadata,
    ): EntityID<Long> {
        val user = requester(caller)
        val communityId = EntityID(metadata.communityId, Tables.Community)
        require(isCommunityOwner(user, metadata.communityId))

        val newBanner = Sprites.intern(metadata.banner)
        val experienceId = metadata.id?.let { id ->
            val oldBanner = Tables.Experience
                .select(Tables.Experience.banner)
                .where { (Tables.Experience.id eq id) and (Tables.Experience.community eq communityId) }
                .first()[Tables.Experience.banner]
            Tables.Experience.update(
                where = { (Tables.Experience.id eq id) and (Tables.Experience.community eq communityId) },
            ) {
                it[banner] = newBanner
                it[playable] = metadata.playable
                it[publishable] = metadata.publishable
            }
            Sprites.release(listOf(oldBanner))
            EntityID(id, Tables.Experience)
        } ?: run {
            val nextIndex = Tables.Experience
                .select(Tables.Experience.index)
                .where { Tables.Experience.community eq communityId }
                .orderBy(Tables.Experience.index to SortOrder.DESC)
                .firstOrNull()
                ?.get(Tables.Experience.index)
                ?.plus(1)
                ?: 0
            Tables.Experience.insertAndGetId {
                it[community] = communityId
                it[index] = nextIndex
                it[banner] = newBanner
                it[playable] = metadata.playable
                it[publishable] = metadata.publishable
            }
        }
        return experienceId
    }

    fun publishableExperiences(caller: Caller): List<PublishableExperience> {
        val communities = getCommunityMetadata(caller)
        val experiencesByCommunityId = (Tables.Community innerJoin Tables.Experience)
            .join(
                onColumn = Tables.Experience.banner,
                otherTable = Tables.Sprite,
                otherColumn = Tables.Sprite.id,
                joinType = JoinType.INNER,
            )
            .select(
                Tables.Experience.id,
                Tables.Experience.community,
                Tables.Sprite.pixels,
                Tables.Sprite.width,
                Tables.Sprite.height,
                Tables.Experience.playable,
                Tables.Experience.publishable,
            )
            .where(Tables.Community.id inList communities.map { it.id })
            .andWhere { Tables.Experience.publishable eq true }
            .groupBy { it[Tables.Experience.community].value }
            .mapValues { entries ->
                entries.value.map {
                    ExperienceMetadata(
                        id = it[Tables.Experience.id].value,
                        banner = it.toSprite(),
                        playable = it[Tables.Experience.playable],
                        publishable = it[Tables.Experience.publishable],
                    )
                }
            }
        return communities
            .map {
                PublishableExperience(
                    it,
                    experiencesByCommunityId[it.id] ?: listOf(),
                )
            }
            .filter { it.experiences.isNotEmpty() }
    }

    fun unpublishGame(caller: Caller, experienceId: Long, gameId: Long) {
        val user = requester(caller)
        val gameOwner = Tables.Game
            .select(Tables.Game.owner)
            .where(Tables.Game.id eq gameId)
            .first()[Tables.Game.owner]
        val communityId = Tables.Experience
            .select(Tables.Experience.community)
            .where(Tables.Experience.id eq experienceId)
            .first()[Tables.Experience.community]
        require(user.owns(gameOwner) || isCommunityOwner(user, communityId.value))
        Tables.ExperienceGameJoin.deleteWhere { (game eq gameId) and (experience eq experienceId) }
    }

    private fun writeGame(user: Requester, game: Game): EntityID<Long> {
        val gameId = game.id
        if (gameId != null) {
            val dbGame = Tables.Game.select(Tables.Game.owner)
                .where(Tables.Game.id.eq(gameId))
                .firstOrNull()
            if (dbGame != null && user.owns(dbGame[Tables.Game.owner])) {
                val oldSprites = Tables.Obj
                    .select(Tables.Obj.sprite)
                    .where { Tables.Obj.game eq gameId }
                    .map { it[Tables.Obj.sprite] }
                Tables.Obj.deleteWhere { this.game eq gameId }
                Tables.Trigger.deleteWhere { this.game eq gameId }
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
        }
        writeContents(gameId, game)
        return gameId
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

    fun communityMembers(caller: Caller, communityId: Long): List<Member> {
        val requester = requester(caller)
        require(isCommunityMember(requester, communityId))
        return (Tables.CommunityUserJoin innerJoin Tables.User)
            .select(Tables.User.upper, Tables.User.lower, Tables.CommunityUserJoin.owner)
            .where { Tables.CommunityUserJoin.community eq communityId }
            .orderBy(Tables.User.id to SortOrder.ASC)
            .map { Member(it.toUuid().toHexString(), owner = it[Tables.CommunityUserJoin.owner]) }
    }

    /** Owners may make any member an owner, but may only stop others from being one. */
    fun setOwner(caller: Caller, communityId: Long, memberUuid: Uuid, owner: Boolean) {
        val requester = requester(caller)
        require(isCommunityOwner(requester, communityId))
        val member = userId(memberUuid)
        require(owner || member != requester.id) { "Owners can't stop owning a community themselves" }
        val updated = Tables.CommunityUserJoin.update(
            where = { (Tables.CommunityUserJoin.community eq communityId) and (Tables.CommunityUserJoin.user eq member) },
        ) {
            it[this.owner] = owner
        }
        require(updated == 1) { "Only members can own a community" }
    }

    /**
     * The games a member published to any experience of a community. Experiences that can't be
     * played only show their games to the community's owner and to the member who made them.
     */
    fun memberGames(caller: Caller, communityId: Long, memberUuid: Uuid): List<Game> {
        val requester = requester(caller)
        require(isCommunityMember(requester, communityId))
        val member = userId(memberUuid)
        val seesEverything = isCommunityOwner(requester, communityId) || requester.owns(member)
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
        val requester = requester(caller)
        val gameOwner = Tables.Game
            .select(Tables.Game.owner)
            .where(Tables.Game.id eq gameId)
            .first()[Tables.Game.owner]
        require(requester.owns(gameOwner) || isCommunityOwner(requester, communityId))
        val experiences = Tables.Experience
            .select(Tables.Experience.id)
            .where { Tables.Experience.community eq communityId }
        Tables.ExperienceGameJoin.deleteWhere { (game eq gameId) and (experience inSubQuery experiences) }
    }

    /** Only owners may remove members, and never another owner. */
    fun removeMember(caller: Caller, communityId: Long, memberUuid: Uuid) {
        val requester = requester(caller)
        require(isCommunityOwner(requester, communityId))
        val member = userId(memberUuid)
        val removed = Tables.CommunityUserJoin.deleteWhere {
            (community eq communityId) and (user eq member) and (owner eq false)
        }
        require(removed == 1) { "Owners can't be removed" }
    }

    private fun userId(uuid: Uuid): EntityID<Long> = Tables.User
        .select(Tables.User.id)
        .where { isUser(uuid) }
        .first()[Tables.User.id]

    private fun isCommunityMember(user: Requester, communityId: Long): Boolean =
        communityWhere(communityId, user.isMemberOf(Tables.Community.id))

    private fun isCommunityOwner(user: Requester, communityId: Long): Boolean =
        communityWhere(communityId, user.ownsCommunity(Tables.Community.id))

    private fun communityWhere(communityId: Long, condition: Op<Boolean>): Boolean = !Tables.Community
        .select(Tables.Community.id)
        .where { (Tables.Community.id eq communityId) and condition }
        .empty()

    private fun isUser(uuid: Uuid): Op<Boolean> = uuid.toLongs { upper, lower ->
        (Tables.User.upper eq upper) and (Tables.User.lower eq lower)
    }
}

/** Either a game's own objects and logic or those on its library's shelf. */
private data class Contents(val gameId: Long, val shelved: Boolean)

private data class StoredTrigger(
    val id: EntityID<Long>,
    val contents: Contents,
    val trigger: Trigger,
)

private fun ResultRow.toSprite(table: Alias<Tables.Sprite>) = Sprite(
    width = this[table[Tables.Sprite.width]],
    height = this[table[Tables.Sprite.height]],
    pixels = this[table[Tables.Sprite.pixels]],
)

private fun String.secretHash(): ByteArray = MessageDigest.getInstance("SHA-256").digest(encodeToByteArray())

private fun ResultRow.toUuid() = Uuid.fromLongs(this[Tables.User.upper], this[Tables.User.lower])

private fun ResultRow.toSprite() = Sprite(
    width = this[Tables.Sprite.width],
    height = this[Tables.Sprite.height],
    pixels = this[Tables.Sprite.pixels],
)

private fun TagFilter.toColumn(): List<Int> = tags.map(LogicTag::tag)

private fun List<Int>.toTagFilter() = TagFilter(map(::LogicTag).toSet())

private fun Selector.toColumn(): List<Int> = (this as? TagFilter)?.toColumn().orEmpty()

private fun ResultRow.selector(parameter: Column<Parameter?>, tags: Column<List<Int>>): Selector =
    this[parameter] ?: this[tags].toTagFilter()

private fun ResultRow.toTrigger(): Trigger = when (this[Tables.Trigger.variant]) {
    0 -> Trigger.Start
    1 -> Trigger.Release(this[Tables.Trigger.tapTargetTags].toTagFilter())
    2 -> Trigger.Collision(
        firstTarget = this[Tables.Trigger.collisionFirstTargetTags].toTagFilter(),
        secondTarget = this[Tables.Trigger.collisionSecondTargetTags].toTagFilter(),
        firstTargetCount = this[Tables.Trigger.collisionFirstTargetCount],
    )
    3 -> Trigger.Press(this[Tables.Trigger.tapTargetTags].toTagFilter())
    4 -> Trigger.Separation(
        firstTarget = this[Tables.Trigger.collisionFirstTargetTags].toTagFilter(),
        secondTarget = this[Tables.Trigger.collisionSecondTargetTags].toTagFilter(),
        firstTargetCount = this[Tables.Trigger.collisionFirstTargetCount],
    )

    else -> error("Unknown trigger variant")
}

private fun ResultRow.toAction(): Action = when (this[Tables.Action.variant]) {
    0 -> Action.Win
    1 -> Action.Lose
    2 -> Action.Move(
        mover = selector(Tables.Action.moveMoverParameter, Tables.Action.moveMoverTags),
        target = Direction.entries[this[Tables.Action.moveTarget]!!],
        speed = this[Tables.Action.moveSpeed]!!,
    )

    3 -> Action.MoveTo(
        mover = selector(Tables.Action.moveToMoverParameter, Tables.Action.moveToMoverTags),
        target = selector(Tables.Action.moveToTargetParameter, Tables.Action.moveToTargetTags),
        speed = this[Tables.Action.moveToSpeed],
    )

    4 -> Action.MoveWithin(
        mover = selector(Tables.Action.moveWithinMoverParameter, Tables.Action.moveWithinMoverTags),
        target = selector(Tables.Action.moveWithinTargetParameter, Tables.Action.moveWithinTargetTags),
        speed = this[Tables.Action.moveWithinSpeed],
    )

    else -> error("Unknown action variant")
}
