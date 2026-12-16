package net.casual.championships.sync

import com.mojang.authlib.GameProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import net.casual.championships.common.minigame.results.MinigameResults
import net.casual.championships.common.minigame.results.PlayerResults
import net.casual.championships.common.util.CasualUtils
import net.casual.championships.config.DatabaseLogin
import net.casual.championships.sync.data.SyncableParticipants
import net.casual.championships.sync.data.SyncableTeam
import net.casual.championships.sync.results.ResultsSyncers
import net.casual.database.*
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import org.jetbrains.exposed.v1.core.Transaction
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import java.util.*
import net.casual.database.Minigame as DatabaseMinigame

class CasualDatabaseSyncService(
    override val location: String,
    private val database: CasualDatabase
): CasualSyncService {
    private val job = SupervisorJob()
    private val scope = CoroutineScope(this.job + Dispatchers.IO)

    override suspend fun getParticipants(): SyncableParticipants = transaction {
        val profiles = buildSet {
            for (player in database.getDiscordPlayers()) {
                if (player.team != null) {
                    add(GameProfile(player.id.value, player.name))
                }
            }
        }
        SyncableParticipants.Strict(profiles)
    }

    override suspend fun getTeams(): List<SyncableTeam> = transaction {
        val teams = this.database.getDiscordTeams()
        buildList {
            for (team in teams) {
                val prefix = Component.literal("[${team.prefix}] ")
                val syncable = SyncableTeam(team.name, prefix, team.color, team.players.map { it.name })
                add(syncable)
            }
        }
    }

    override suspend fun syncResults(event: String, results: MinigameResults) = transaction {
        CasualUtils.logger.info("Synchronizing ${results.type} results for ${results.uuid}")

        val syncer = requireNotNull(ResultsSyncers.get(results.type)) {
            "No results syncer registered for ${results.type}"
        }
        val databaseEvent = getOrCreateEvent(event)
        val databaseMinigame = this.getOrCreateMinigame(databaseEvent, results)
        for ((profile, team, stats, advancements) in results.players) {
            val player = this.getOrCreateMinigamePlayer(databaseEvent, profile.id, team, databaseMinigame)
            this.syncPlayerAdvancements(results.type, player, advancements)
            syncer.sync(player, stats)
        }
    }

    override suspend fun close() {
        this.job.complete()
        this.job.join()
        this.database.close()
    }

    private suspend fun <T> transaction(statement: (Transaction) -> T): T {
        return this.scope.async { database.transaction(statement) }.await()
    }

    private fun syncPlayerAdvancements(
        type: Identifier,
        minigamePlayer: MinigamePlayer,
        advancements: List<PlayerResults.Advancement>
    ) {
        for (awarded in advancements) {
            val minigameAdvancement = this.getOrCreateAdvancement(type, awarded)
            val existing = MinigameAdvancementAward.find {
                (MinigameAdvancementAwards.player eq minigamePlayer.id) and
                    (MinigameAdvancementAwards.advancement eq minigameAdvancement.id)
            }
            if (existing.empty()) {
                MinigameAdvancementAward.new {
                    advancement = minigameAdvancement
                    player = minigamePlayer
                }
            }
        }
    }

    private fun getOrCreateAdvancement(type: Identifier, awarded: PlayerResults.Advancement): MinigameAdvancement {
        val minigameAdvancement = MinigameAdvancement.find {
            (MinigameAdvancements.advancementId eq awarded.id.toString()) and
                (MinigameAdvancements.minigameType eq type.toString())
        }.singleOrNull()
        if (minigameAdvancement != null) {
            return minigameAdvancement
        }
        return MinigameAdvancement.new {
            advancementId = awarded.id.toString()
            minigameType = type.toString()
            displayItem = awarded.item.toString()
            title = awarded.title
        }
    }

    private fun getOrCreateMinigamePlayer(
        databaseEvent: Event,
        playerUUID: UUID,
        playerTeam: PlayerResults.Team,
        databaseMinigame: DatabaseMinigame
    ): MinigamePlayer {
        val eventPlayer = this.getOrCreateEventPlayer(databaseEvent, playerUUID, playerTeam)
        val minigamePlayer = MinigamePlayer.find {
            (MinigamePlayers.player eq eventPlayer.id) and (MinigamePlayers.minigame eq databaseMinigame.id)
        }.singleOrNull()
        if (minigamePlayer != null) {
            return minigamePlayer
        }
        return MinigamePlayer.new {
            player = eventPlayer
            minigame = databaseMinigame
        }
    }

    private fun getOrCreateMinigame(databaseEvent: Event, results: MinigameResults): DatabaseMinigame {
        val databaseMinigame = DatabaseMinigame.findById(results.uuid)
        if (databaseMinigame != null) {
            return databaseMinigame
        }
        return DatabaseMinigame.new(results.uuid) {
            type = results.type.toString()
            startTime = results.start
            endTime = results.end
            event = databaseEvent
        }
    }

    private fun getOrCreateEventPlayer(
        databaseEvent: Event,
        playerUUID: UUID,
        playerTeam: PlayerResults.Team
    ): EventPlayer {
        val eventTeam = this.getOrCreateEventTeam(databaseEvent, playerTeam)
        val player = EventPlayer.find {
            (EventPlayers.uuid eq playerUUID) and (EventPlayers.team eq eventTeam.id)
        }.singleOrNull()
        if (player != null) {
            return player
        }
        return EventPlayer.new {
            uuid = playerUUID
            team = eventTeam
        }
    }

    private fun getOrCreateEventTeam(databaseEvent: Event, playerTeam: PlayerResults.Team): EventTeam {
        val team = EventTeam.find {
            (EventTeams.name eq playerTeam.name) and (EventTeams.event eq databaseEvent.id)
        }.singleOrNull()
        if (team != null) {
            return team
        }
        return EventTeam.new {
            name = playerTeam.name
            event = databaseEvent
            color = playerTeam.color ?: 0xFFFFFF
        }
    }

    companion object {
        suspend fun create(
            location: String,
            login: DatabaseLogin,
            event: String
        ): CasualDatabaseSyncService = withContext(Dispatchers.IO) {
            val database = CasualDatabase("${login.url}/$location", login.username, login.password)
            try {
                database.transaction { getOrCreateEvent(event) }
                CasualDatabaseSyncService(location, database)
            } catch (exception: Exception) {
                database.close()
                throw exception
            }
        }

        private fun getOrCreateEvent(name: String): Event {
            val event = Event.find { Events.name eq name }.singleOrNull()
            return event ?: Event.new { this.name = name }
        }
    }
}
