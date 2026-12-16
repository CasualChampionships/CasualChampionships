package net.casual.championships.sync.data

import net.minecraft.network.chat.Component

data class SyncableTeam(
    val name: String,
    val prefix: Component,
    val color: Int?,
    val members: List<String>
)
