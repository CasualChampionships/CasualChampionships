package net.casual.championships.sync

import net.casual.championships.common.minigame.results.MinigameResults
import net.casual.championships.sync.data.SyncableParticipants
import net.casual.championships.sync.data.SyncableTeam

object CasualNoopSyncService: CasualSyncService {
    override val location: String? = null

    override suspend fun getParticipants(): SyncableParticipants {
        return SyncableParticipants.EMPTY
    }

    override suspend fun getTeams(): List<SyncableTeam> {
        return listOf()
    }

    override suspend fun syncResults(event: String, results: MinigameResults) {

    }

    override suspend fun close() {

    }
}
