package com.example.microware.community

import kotlin.test.Test
import kotlin.test.assertEquals

class CommunityDraftTest {
    @Test
    fun savingKeepsTheCodeThatWasShared() {
        val draft = newCommunityDraft()

        assertEquals(draft.code, draft.toModel(serverId = 1).toCommunityDraft().code)
    }
}
