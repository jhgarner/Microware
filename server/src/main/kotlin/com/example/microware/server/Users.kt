package com.example.microware.server

import java.security.MessageDigest
import kotlin.uuid.Uuid
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update

/** Checks who requests come from. */
internal object Users {
    fun isAdmin(caller: Caller): Boolean = isAdmin(authenticate(caller))

    private fun isAdmin(user: EntityID<Long>): Boolean =
        !Tables.Admin.selectAll().where { Tables.Admin.user eq user }.empty()

    fun requester(caller: Caller): Requester {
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

    fun id(uuid: Uuid): EntityID<Long> = Tables.User
        .select(Tables.User.id)
        .where { isUser(uuid) }
        .first()[Tables.User.id]

    private fun isUser(uuid: Uuid): Op<Boolean> = uuid.toLongs { upper, lower ->
        (Tables.User.upper eq upper) and (Tables.User.lower eq lower)
    }
}

private fun String.secretHash(): ByteArray = MessageDigest.getInstance("SHA-256").digest(encodeToByteArray())
