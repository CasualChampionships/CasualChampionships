package net.casual.championships.sync.results

import net.casual.arcade.minigame.stats.StatTracker
import net.casual.database.MinigamePlayer
import net.casual.database.stats.PlayerStats
import org.jetbrains.exposed.v1.dao.IntEntityClass

fun interface ResultsSyncer {
    fun sync(player: MinigamePlayer, stats: StatTracker)

    companion object {
        fun <T: PlayerStats> of(entity: IntEntityClass<T>, modifier: T.(StatTracker) -> Unit): ResultsSyncer {
            return ResultsSyncer { player, stats ->
                val existing = entity.findById(player.id.value)
                if (existing != null) {
                    existing.modifier(stats)
                } else {
                    entity.new(player.id.value) { modifier(stats) }
                }
            }
        }
    }
}
