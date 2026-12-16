package net.casual.championships.sync

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import net.casual.arcade.events.ListenerRegistry
import net.casual.arcade.events.common.ServerSideEvent
import net.casual.arcade.events.server.ServerStopEvent
import net.casual.arcade.events.utils.register
import net.casual.arcade.utils.coroutine.launch
import net.casual.championships.CasualChampionships
import net.casual.championships.common.minigame.results.MinigameResults
import net.casual.championships.common.util.CasualUtils
import net.minecraft.server.MinecraftServer
import java.nio.file.Path
import kotlin.io.path.deleteIfExists
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class CasualSyncManager(
    private val championships: CasualChampionships,
    path: Path
) {
    private val pending = PendingResults(path)
    private val mutex = Mutex()

    var service: CasualSyncService = CasualNoopSyncService
        private set

    fun submit(server: MinecraftServer, results: MinigameResults) {
        val location = this.getDatabaseLocation() ?: return
        try {
            this.pending.add(location, this.championships.minigames.event, results)
        } catch (exception: Exception) {
            CasualUtils.logger.error("Failed to save results for ${results.uuid}", exception)
        }
        server.launch { syncPendingResults() }
    }

    internal fun registerEvents(registry: ListenerRegistry<ServerSideEvent>) {
        registry.register<ServerStopEvent>(phase = ServerStopEvent.PHASE_POST) { this.close() }
    }

    internal fun load(server: MinecraftServer) {
        server.launch {
            reloadService()
            championships.minigames.createTeams()
        }
        server.launch {
            while (true) {
                syncPendingResults()
                delay(1.minutes)
            }
        }
    }

    internal fun reload(server: MinecraftServer) {
        server.launch {
            reloadService()
            syncPendingResults()
            championships.minigames.reloadParticipants()
        }
    }

    private fun close() {
        runBlocking {
            withTimeoutOrNull(10.seconds) { service.close() }
        }
    }

    private suspend fun reloadService() = this.mutex.withLock {
        this.replaceService()
    }

    private suspend fun syncPendingResults() = this.mutex.withLock wl@ {
        val location = this.getDatabaseLocation() ?: return@wl
        val paths = this.pending.paths(location)
        if (paths.isEmpty()) {
            return@wl
        }
        if (this.service.location != location) {
            this.replaceService()
        }
        if (this.service.location != location) {
            CasualUtils.logger.warn("Database $location is unavailable, ${paths.size} results are waiting to be synced")
            return@wl
        }
        for (path in paths) {
            try {
                val (event, results) = this.pending.read(path) ?: continue
                this.service.syncResults(event, results)
                path.deleteIfExists()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                CasualUtils.logger.error("Failed to sync results $path, they will be retried", exception)
            }
        }
    }

    private suspend fun replaceService() {
        val next = try {
            this.createService()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            CasualUtils.logger.error("Failed to load database sync, keeping the previous sync service", exception)
            return
        }
        val previous = this.service
        this.service = next
        previous.close()
    }

    private suspend fun createService(): CasualSyncService {
        val location = this.getDatabaseLocation()
        if (location == null) {
            CasualUtils.logger.info("No sync service provided, defaulting to noop")
            return CasualNoopSyncService
        }
        return CasualDatabaseSyncService.create(location, this.championships.config.database, this.championships.minigames.event)
    }

    private fun getDatabaseLocation(): String? {
        (val name, val url) = this.championships.config.database
        if (url.isNotEmpty()) {
            return if (this.championships.config.dev) "${name}_debug" else name
        }
        return null
    }
}
