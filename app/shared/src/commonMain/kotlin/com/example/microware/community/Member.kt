package com.example.microware.community

import com.example.microware.User
import com.example.microware.core.Model
import com.example.microware.util.Id
import com.example.microware.util.Identifiable
import kotlin.uuid.Uuid

internal data class Member(
    val user: User,
    val owner: Boolean,
    override val id: Id = Identifiable.nextId(),
) : Identifiable<Member> {
    override val self: Member get() = this
    override fun newId(id: Id) = copy(id = id)
}

internal fun Model.Member.toMember() = Member(User(Uuid.parseHex(uuid)), owner)
