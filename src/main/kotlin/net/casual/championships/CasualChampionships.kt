package net.casual.championships

import net.casual.arcade.commands.utils.register
import net.casual.arcade.events.GlobalEventHandler
import net.casual.arcade.events.server.ServerRegisterCommandEvent
import net.casual.arcade.events.server.ServerStartEvent
import net.casual.arcade.events.utils.register
import net.casual.arcade.utils.server.setMessageOfTheDay
import net.casual.championships.commands.*
import net.casual.championships.common.util.CasualUtils
import net.casual.championships.config.CasualConfig
import net.casual.championships.minigame.CasualMinigameManager
import net.casual.championships.minigame.duel.DuelArenas
import net.casual.championships.minigame.duel.DuelKits
import net.casual.championships.resources.CasualPacks
import net.casual.championships.sync.CasualSyncManager
import net.casual.championships.util.CasualComponentUtils
import net.fabricmc.api.DedicatedServerModInitializer
import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.loader.api.ModContainer
import net.minecraft.server.MinecraftServer

object CasualChampionships: DedicatedServerModInitializer {
    private const val MOD_ID = "casual-championships"

    private val container: ModContainer = FabricLoader.getInstance().getModContainer(MOD_ID).get()

    var config = CasualConfig.read()
        private set

    val packs = CasualPacks(this)

    val minigames = CasualMinigameManager(this, CasualUtils.resolve("event"))

    val sync = CasualSyncManager(this, CasualUtils.resolve("results"))

    override fun onInitializeServer() {
        CasualUtils.logger.info("Starting CasualChampionships... Version: ${container.metadata.version}")

        DuelArenas.registerEvents()
        DuelKits.registerEvents()

        this.minigames.registerEvents(GlobalEventHandler.Server)
        this.sync.registerEvents(GlobalEventHandler.Server)
        GlobalEventHandler.Server.register<ServerStartEvent>(priority = 10_000, listener = ::onServerStart)
        GlobalEventHandler.Server.register<ServerRegisterCommandEvent>(::onServerRegisterCommand)
    }

    fun reload(server: MinecraftServer): Boolean {
        this.config = CasualConfig.readOrNull() ?: return false

        DuelArenas.reload(server)
        DuelKits.reload(server)
        this.minigames.reload(server)
        this.sync.reload(server)
        return true
    }

    private fun onServerStart(event: ServerStartEvent) {
        val (server) = event
        this.minigames.load(server)
        this.sync.load(server)

        server.setMessageOfTheDay(CasualComponentUtils.getMessageOfTheDay())
    }

    private fun onServerRegisterCommand(event: ServerRegisterCommandEvent) {
        event.register(CasualCommand, ViewCommand, ReplayCommand, RenameCommand)
    }
}
