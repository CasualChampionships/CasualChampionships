package net.casual.championships.common.minigame.component

import net.casual.arcade.minigame.Minigame
import net.casual.arcade.minigame.component.MinigameComponent
import net.casual.arcade.minigame.component.MinigameComponentType
import net.casual.arcade.utils.scoreboard.getHexColor
import net.casual.championships.common.minigame.results.MinigameResults
import net.casual.championships.common.minigame.results.PlayerResults
import net.casual.championships.common.util.casual
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.server.players.NameAndId
import kotlin.jvm.optionals.getOrNull

class MinigameResultsComponent(
    private val minigame: Minigame,
    private val time: TimeTrackerComponent
): MinigameComponent {
    fun collect(): MinigameResults {
        val players = this.minigame.players.allProfiles.mapNotNull(this::collectFor)
        return MinigameResults(this.minigame.uuid, this.minigame.id, this.time.getStart(), this.time.getEnd(), players)
    }

    override fun type(): MinigameComponentType<*> {
        return TYPE
    }

    private fun collectFor(profile: NameAndId): PlayerResults? {
        val team = this.minigame.server.scoreboard.getPlayersTeam(profile.name) ?: return null
        if (this.minigame.teams.isAdminTeam(team) || this.minigame.teams.isSpectatorTeam(team)) {
            return null
        }
        val stats = this.minigame.stats.getOrCreateTracker(profile.id)
        val advancements = this.minigame.advancements.getFor(profile.id).mapNotNull(this::collectAdvancement)
        return PlayerResults(profile, PlayerResults.Team(team.name, team.getHexColor()), stats, advancements)
    }

    private fun collectAdvancement(id: Identifier): PlayerResults.Advancement? {
        val display = this.minigame.advancements.get(id)?.value?.display?.getOrNull() ?: return null
        val item = BuiltInRegistries.ITEM.getKey(display.icon.item.value())
        return PlayerResults.Advancement(id, display.title.string, item)
    }

    companion object {
        val TYPE = MinigameComponentType<MinigameResultsComponent>(casual("results"))
    }
}
