package net.casual.championships.sync

import net.casual.arcade.minigame.Minigame
import net.casual.championships.common.minigame.component.TimeTrackerComponent
import net.casual.championships.duel.minigame.DuelMinigame
import net.casual.championships.sync.data.SyncableMinigame
import net.casual.championships.sync.data.SyncableParticipants
import net.casual.championships.sync.data.SyncablePlayer
import net.casual.championships.sync.data.SyncableTeam
import net.casual.championships.uhc.minigame.UHCMinigame

suspend fun CasualSyncService.syncMinigame(minigame: Minigame, tracker: TimeTrackerComponent): Boolean {
    val syncer = when (minigame) {
        is UHCMinigame -> this::syncUHC
        is DuelMinigame -> this::syncDuel
        else -> throw IllegalArgumentException("Cannot sync minigame type ${minigame.id}")
    }

    val scoreboard = minigame.server.scoreboard
    val players = minigame.players.allProfiles.mapNotNull(fun(profile): SyncablePlayer? {
        val team = scoreboard.getPlayersTeam(profile.name) ?: return null
        val stats = minigame.stats.getOrCreateTracker(profile.id)
        val advancements = minigame.advancements.getFor(profile.id).mapNotNull(minigame.advancements::get)
        return SyncablePlayer(profile, SyncableTeam.from(team), stats, advancements)
    })
    val syncable = SyncableMinigame(minigame.uuid, minigame.id, tracker.getStart(), tracker.getEnd(), players)
    return syncer.invoke(syncable)
}

interface CasualSyncService: AutoCloseable {
    suspend fun getParticipants(): SyncableParticipants

    suspend fun getTeams(): List<SyncableTeam>

    suspend fun syncUHC(minigame: SyncableMinigame): Boolean

    suspend fun syncDuel(minigame: SyncableMinigame): Boolean
}