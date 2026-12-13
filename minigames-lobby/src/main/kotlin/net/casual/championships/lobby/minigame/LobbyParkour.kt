package net.casual.championships.lobby.minigame

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap
import net.casual.arcade.events.server.ServerTickEvent
import net.casual.arcade.guis.inventory.VirtualInventory
import net.casual.arcade.guis.utils.removeCustomInventory
import net.casual.arcade.guis.utils.setCustomInventory
import net.casual.arcade.minigame.events.MinigameRemovePlayerEvent
import net.casual.arcade.utils.ItemUtils.hideTooltip
import net.casual.arcade.utils.ItemUtils.named
import net.casual.arcade.utils.component.bold
import net.casual.arcade.utils.component.red
import net.casual.arcade.utils.entity.teleportTo
import net.casual.arcade.utils.math.location.Location
import net.casual.arcade.utils.player.grantAdvancement
import net.casual.arcade.utils.player.sendSound
import net.casual.arcade.utils.player.sendTitle
import net.casual.championships.lobby.advancement.LobbyAdvancements
import net.casual.championships.lobby.minigame.modules.LobbyParkourData
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.item.Items
import java.util.*

class LobbyParkour(
    private val lobby: LobbyMinigame
) {
    private val parkourers = Object2IntOpenHashMap<UUID>()

    fun initialize() {
        this.lobby.effects.setInvisiblePredicate(this::checkInvisibility, true)

        val data = this.lobby.modules.get(LobbyParkourData.type) ?: return
        this.lobby.events.register<ServerTickEvent> { this.tick(data) }
        this.lobby.events.register<MinigameRemovePlayerEvent> { [_, player] ->
            if (this.parkourers.containsKey(player.uuid)) {
                this.parkourers.removeInt(player.uuid)
                player.removeCustomInventory()
            }
        }
    }

    private fun tick(data: LobbyParkourData) {
        for (player in this.lobby.players) {
            val isParkouring = data.isWithinParkourArea(player.position())
            val wasParkouring = this.parkourers.containsKey(player.uuid)
            if (!isParkouring) {
                if (wasParkouring) {
                    this.parkourers.removeInt(player.uuid)
                    player.removeCustomInventory()
                }
                continue
            }
            if (!wasParkouring) {
                player.setCustomInventory(ParkourHotbarInventory(player, data.exit))
            }

            val currentCheckpointIndex = this.parkourers.getInt(player.uuid)
            val updatedCheckpointIndex = data.getIntersectingCheckpoint(player.position(), currentCheckpointIndex)
            val (spawn, collision, title) = data.checkpoints[updatedCheckpointIndex]
            if (currentCheckpointIndex != updatedCheckpointIndex || !wasParkouring) {
                this.parkourers.put(player.uuid, updatedCheckpointIndex)
                player.sendTitle(title)
                player.sendSound(SoundEvents.ARROW_HIT_PLAYER)
                if (updatedCheckpointIndex == data.checkpoints.lastIndex) {
                    player.grantAdvancement(LobbyAdvancements.PARKOUR_MASTER)
                }
            }

            val yTeleportThreshold = collision.minY - 15
            if (player.y < yTeleportThreshold) {
                player.teleportTo(spawn)
            }
        }
    }

    private fun checkInvisibility(observee: ServerPlayer, observer: ServerPlayer): Boolean {
        if (observee == observer) {
            return false
        }
        if (!this.parkourers.containsKey(observee.uuid) || !this.parkourers.containsKey(observer.uuid)) {
            return false
        }
        return observer.closerThan(observee, 5.0)
    }

    private class ParkourHotbarInventory(
        player: ServerPlayer,
        private val exit: Location
    ): VirtualInventory(player) {
        init {
            val barrier = Items.BARRIER.named(Component.translatable("lobby.parkour.exit").bold().red()).hideTooltip()
            this.setSlot(8, barrier) { _ ->
                this.player.teleportTo(this.exit)
                true
            }
        }
    }
}