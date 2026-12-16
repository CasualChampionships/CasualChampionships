package net.casual.championships.sync.results

import net.casual.arcade.minigame.stats.ArcadeStats
import net.casual.arcade.utils.TimeUtils.Ticks
import net.casual.championships.common.util.CasualStats
import net.casual.championships.uhc.utils.UHCStats
import net.casual.database.stats.UHCPlayerStats

object UHCResultsSyncer: ResultsSyncer by ResultsSyncer.of(UHCPlayerStats, { stats ->
    won = stats.getStatValueOrDefault(CasualStats.WON)
    died = stats.getStatValueOrDefault(ArcadeStats.DEATHS) > 0
    kills = stats.getStatValueOrDefault(ArcadeStats.KILLS)
    damageTaken = stats.getStatValueOrDefault(ArcadeStats.DAMAGE_TAKEN)
    damageDealt = stats.getStatValueOrDefault(ArcadeStats.DAMAGE_DEALT)
    damageHealed = stats.getStatValueOrDefault(ArcadeStats.DAMAGE_HEALED)
    headsConsumed = stats.getStatValueOrDefault(UHCStats.HEADS_CONSUMED)
    aliveTime = stats.getStatValueOrDefault(CasualStats.ALIVE_TIME).Ticks.duration
    crouchTime = stats.getStatValueOrDefault(CasualStats.CROUCH_TIME).Ticks.duration
    jumps = stats.getStatValueOrDefault(CasualStats.JUMPS)
    relogs = stats.getStatValueOrDefault(ArcadeStats.RELOGS)
    blocksMined = stats.getStatValueOrDefault(CasualStats.BLOCKS_MINED)
    blocksPlaced = stats.getStatValueOrDefault(CasualStats.BLOCKS_PLACED)
})
