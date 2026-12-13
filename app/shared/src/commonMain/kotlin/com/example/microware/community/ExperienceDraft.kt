package com.example.microware.community

import com.example.microware.core.BannerHeight
import com.example.microware.core.BannerWidth
import com.example.microware.core.Model
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.Sprite.Companion.load
import com.example.microware.util.Id
import com.example.microware.util.Identifiable

internal data class ExperienceDraft(
    val serverId: Long?,
    val communityId: Long,
    val banner: Banner,
    override val id: Id,
    val playable: Boolean = true,
    val publishable: Boolean = true,
) : Identifiable<ExperienceDraft> {
    override val self: ExperienceDraft get() = this
    override fun newId(id: Id) = copy(id = id)
}

internal fun Model.ExperienceMetadata.toDraft(communityId: Long) = ExperienceDraft(
    serverId = id,
    communityId = communityId,
    banner = Banner(banner.load()),
    id = Identifiable.nextId(),
    playable = playable,
    publishable = publishable,
)

internal fun newExperienceDraft(communityId: Long) = ExperienceDraft(
    serverId = null,
    communityId = communityId,
    banner = Banner(Sprite.empty(BannerWidth, BannerHeight)),
    id = Identifiable.nextId(),
)
