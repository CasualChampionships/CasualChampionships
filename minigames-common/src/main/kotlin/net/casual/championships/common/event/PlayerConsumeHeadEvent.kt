package net.casual.championships.common.event

import net.casual.arcade.events.server.player.PlayerEvent
import net.minecraft.server.level.ServerPlayer

data class PlayerConsumeHeadEvent(
    override val player: ServerPlayer
): PlayerEvent
