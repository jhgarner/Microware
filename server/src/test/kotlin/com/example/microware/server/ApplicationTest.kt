package com.example.microware.server

import com.example.microware.APP_VERSION
import com.example.microware.core.Headers
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class ApplicationTest {
    @Test
    fun versionEndpoint() = testApplication {
        application { module() }

        val response = client.request("/version") { method = HttpMethod.Query }
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(APP_VERSION, response.bodyAsText())
    }

    @Test
    fun versionEndpointConfirmsAdmins() = testApplication {
        application { module() }
        Database.connect("jdbc:h2:mem:server-${Uuid.random()};DB_CLOSE_DELAY=-1;MODE=MYSQL", driver = "org.h2.Driver")
        val (admin, user) = List(2) { Uuid.random() }
        transaction {
            SchemaUtils.create(Tables.User, Tables.Admin)
            Tables.Admin.insert { it[this.user] = Users.createUser(admin) }
        }

        suspend fun versionCheck(uuid: Uuid) = client.request("/version") {
            method = HttpMethod.Query
            header(Headers.USER, uuid.toHexString())
            header(Headers.SECRET, "secret")
        }

        assertEquals("true", versionCheck(admin).headers[Headers.ADMIN])
        assertNull(versionCheck(user).headers[Headers.ADMIN])
        assertEquals(APP_VERSION, versionCheck(admin).bodyAsText())
    }
}
