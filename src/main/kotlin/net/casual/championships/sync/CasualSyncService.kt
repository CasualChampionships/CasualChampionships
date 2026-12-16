package net.casual.championships.sync

import net.casual.championships.common.minigame.results.MinigameResults
import net.casual.championships.sync.data.SyncableParticipants
import net.casual.championships.sync.data.SyncableTeam

interface CasualSyncService {
    val location: String?

    suspend fun getParticipants(): SyncableParticipants

    suspend fun getTeams(): List<SyncableTeam>

    suspend fun syncResults(event: String, results: MinigameResults)

    suspend fun close()
}
