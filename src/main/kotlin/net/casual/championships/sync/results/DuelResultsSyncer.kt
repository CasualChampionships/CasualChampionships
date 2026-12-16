package net.casual.championships.sync.results

import net.casual.arcade.minigame.stats.ArcadeStats
import net.casual.championships.common.util.CasualStats
import net.casual.database.stats.DuelPlayerStats

object DuelResultsSyncer: ResultsSyncer by ResultsSyncer.of(DuelPlayerStats, { stats ->
    won = stats.getStatValueOrDefault(CasualStats.WON)
    kills = stats.getStatValueOrDefault(ArcadeStats.KILLS)
    damageTaken = stats.getStatValueOrDefault(ArcadeStats.DAMAGE_TAKEN)
    damageDealt = stats.getStatValueOrDefault(ArcadeStats.DAMAGE_DEALT)
    damageHealed = stats.getStatValueOrDefault(ArcadeStats.DAMAGE_HEALED)
})