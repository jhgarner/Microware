package com.example.microware.server

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inSubQuery
import org.jetbrains.exposed.v1.jdbc.Query
import org.jetbrains.exposed.v1.jdbc.andWhere
import org.jetbrains.exposed.v1.jdbc.select
import kotlin.uuid.Uuid

/** Who a request claims to come from, the secret proving it, and whether it asks to act as an admin. */
data class Caller(val uuid: Uuid, val secret: String, val adminMode: Boolean = false)

/** A user whose request has been checked. In admin mode they own every community and game. */
class Requester(val id: EntityID<Long>, private val adminMode: Boolean) {
    fun owns(owner: EntityID<Long>): Boolean = adminMode || owner == id

    fun isInAnyCommunity(): Boolean = !joinedCommunities().empty()

    fun isMemberOf(community: Column<EntityID<Long>>): Op<Boolean> =
        community.isAmong(joinedCommunities())

    fun ownsCommunity(community: Column<EntityID<Long>>): Op<Boolean> =
        community.isAmong(joinedCommunities().andWhere { Tables.CommunityUserJoin.owner eq true })

    private fun Column<EntityID<Long>>.isAmong(communities: Query): Op<Boolean> =
        if (adminMode) Op.TRUE else this inSubQuery communities

    private fun joinedCommunities(): Query = Tables.CommunityUserJoin
        .select(Tables.CommunityUserJoin.community)
        .where { Tables.CommunityUserJoin.user eq id }
}
