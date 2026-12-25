package com.example.microware.server

import com.example.microware.core.Model.Experience
import com.example.microware.core.Model.ExperienceMetadata
import com.example.microware.core.Model.PublishableExperience
import com.example.microware.core.Model.SaveExperienceMetadata
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.andWhere
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update

internal object ExperienceDao {
    fun experiences(caller: Caller, communityId: Long): List<Experience> {
        val user = Users.requester(caller)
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

        val gamesById = GameDao.loadGames(gameIds)

        return experienceRows
            .groupBy { it[Tables.Experience.id].value }
            .map { (experienceId, rows) ->
                val firstRow = rows.first()
                Experience(
                    id = experienceId,
                    banner = bannersById.getValue(firstRow[Tables.Experience.banner].value),
                    games = rows
                        .mapNotNull { row -> row.getOrNull(Tables.Game.id) }
                        .distinct()
                        .mapNotNull { gamesById[it.value] },
                )
            }
    }

    fun getExperienceMetadatas(caller: Caller, communityId: Long): List<ExperienceMetadata> {
        val user = Users.requester(caller)
        require(CommunityDao.isCommunityMember(user, communityId))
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
            .map { it.toExperienceMetadata() }
    }

    fun saveExperienceMetadata(
        caller: Caller,
        metadata: SaveExperienceMetadata,
    ): EntityID<Long> {
        val user = Users.requester(caller)
        val communityId = EntityID(metadata.communityId, Tables.Community)
        require(CommunityDao.isCommunityOwner(user, metadata.communityId))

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
        val communities = CommunityDao.getCommunityMetadata(caller)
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
            .mapValues { (_, experiences) -> experiences.map { it.toExperienceMetadata() } }
        return communities
            .map {
                PublishableExperience(
                    it,
                    experiencesByCommunityId[it.id] ?: listOf(),
                )
            }
            .filter { it.experiences.isNotEmpty() }
    }
}

private fun ResultRow.toExperienceMetadata() = ExperienceMetadata(
    id = this[Tables.Experience.id].value,
    banner = toSprite(),
    playable = this[Tables.Experience.playable],
    publishable = this[Tables.Experience.publishable],
)
