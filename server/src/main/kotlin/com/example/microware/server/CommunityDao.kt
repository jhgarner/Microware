package com.example.microware.server

import com.example.microware.community.DurableId
import com.example.microware.core.Model.CommunityMetadata
import com.example.microware.core.Model.Member
import com.example.microware.core.Model.Sprite
import kotlin.uuid.Uuid
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.update

internal object CommunityDao {
    /** Only admins and those already in a community may create one. */
    fun createCommunity(caller: Caller): EntityID<Long> {
        val requester = Users.requester(caller)
        require(requester.isInAnyCommunity() || Users.isAdmin(caller)) { "Join a community before creating one" }
        val avatarSprite = Sprite(32, 32, ByteArray(640))
        val bannerSprite = Sprite(128, 32, ByteArray(2560))
        val communityId = Tables.Community.insertAndGetId {
            it[durableId] = DurableId().bits
            it[avatar] = Sprites.intern(avatarSprite)
            it[banner] = Sprites.intern(bannerSprite)
        }
        Tables.CommunityUserJoin.insert {
            it[user] = requester.id
            it[community] = communityId
            it[owner] = true
        }
        return communityId
    }

    fun updateCommunityAvatar(caller: Caller, communityId: Long, newAvatar: Sprite) =
        updateArtwork(caller, communityId, Tables.Community.avatar, newAvatar)

    fun updateCommunityBanner(caller: Caller, communityId: Long, newBanner: Sprite) =
        updateArtwork(caller, communityId, Tables.Community.banner, newBanner)

    private fun updateArtwork(caller: Caller, communityId: Long, artwork: Column<EntityID<Long>>, sprite: Sprite) {
        val user = Users.requester(caller)
        val replaced = Tables.Community.select(artwork)
            .where((Tables.Community.id eq communityId) and user.ownsCommunity(Tables.Community.id))
            .first()[artwork]
        Tables.Community.update(where = { Tables.Community.id eq communityId }) {
            it[artwork] = Sprites.intern(sprite)
        }
        Sprites.release(listOf(replaced))
    }

    fun updateDurableId(caller: Caller, communityId: Long, newDurableId: Long) {
        val user = Users.requester(caller)
        Tables.Community.update(where = { (Tables.Community.id eq communityId) and user.ownsCommunity(Tables.Community.id) }) {
            it[durableId] = newDurableId
        }
    }

    fun getBanners(caller: Caller): List<Sprite> {
        val user = Users.requester(caller)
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
        val user = Users.requester(caller)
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
        val userId = Users.requester(caller).id
        val communityId = Tables.Community.select(Tables.Community.id)
            .where(Tables.Community.durableId eq communityDurableId)
            .first()[Tables.Community.id]
        Tables.CommunityUserJoin.insertIgnore {
            it[user] = userId
            it[community] = communityId
        }
        return communityId
    }

    fun communityMembers(caller: Caller, communityId: Long): List<Member> {
        val requester = Users.requester(caller)
        require(isCommunityMember(requester, communityId))
        return (Tables.CommunityUserJoin innerJoin Tables.User)
            .select(Tables.User.upper, Tables.User.lower, Tables.CommunityUserJoin.owner)
            .where { Tables.CommunityUserJoin.community eq communityId }
            .orderBy(Tables.User.id to SortOrder.ASC)
            .map { Member(it.toUuid().toHexString(), owner = it[Tables.CommunityUserJoin.owner]) }
    }

    /** Owners may make any member an owner, but may only stop others from being one. */
    fun setOwner(caller: Caller, communityId: Long, memberUuid: Uuid, owner: Boolean) {
        val requester = Users.requester(caller)
        require(isCommunityOwner(requester, communityId))
        val member = Users.id(memberUuid)
        require(owner || member != requester.id) { "Owners can't stop owning a community themselves" }
        val updated = Tables.CommunityUserJoin.update(
            where = { (Tables.CommunityUserJoin.community eq communityId) and (Tables.CommunityUserJoin.user eq member) },
        ) {
            it[this.owner] = owner
        }
        require(updated == 1) { "Only members can own a community" }
    }

    /** Only owners may remove members, and never another owner. */
    fun removeMember(caller: Caller, communityId: Long, memberUuid: Uuid) {
        val requester = Users.requester(caller)
        require(isCommunityOwner(requester, communityId))
        val member = Users.id(memberUuid)
        val removed = Tables.CommunityUserJoin.deleteWhere {
            (community eq communityId) and (user eq member) and (owner eq false)
        }
        require(removed == 1) { "Owners can't be removed" }
    }

    fun isCommunityMember(user: Requester, communityId: Long): Boolean =
        communityWhere(communityId, user.isMemberOf(Tables.Community.id))

    fun isCommunityOwner(user: Requester, communityId: Long): Boolean =
        communityWhere(communityId, user.ownsCommunity(Tables.Community.id))

    private fun communityWhere(communityId: Long, condition: Op<Boolean>): Boolean = !Tables.Community
        .select(Tables.Community.id)
        .where { (Tables.Community.id eq communityId) and condition }
        .empty()
}

private fun ResultRow.toUuid() = Uuid.fromLongs(this[Tables.User.upper], this[Tables.User.lower])
