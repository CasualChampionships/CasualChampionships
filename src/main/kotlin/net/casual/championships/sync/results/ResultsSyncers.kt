package net.casual.championships.sync.results

import net.casual.championships.duel.minigame.DuelMinigame
import net.casual.championships.uhc.minigame.UHCMinigame
import net.minecraft.resources.Identifier

object ResultsSyncers {
    private val syncers = mapOf(
        UHCMinigame.ID to UHCResultsSyncer,
        DuelMinigame.ID to DuelResultsSyncer
    )

    fun get(type: Identifier): ResultsSyncer? {
        return this.syncers[type]
    }
}
