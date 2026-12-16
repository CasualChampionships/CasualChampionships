package net.casual.championships.common.minigame.component

import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import de.maxhenkel.voicechat.api.Group
import net.casual.arcade.commands.CommandTree
import net.casual.arcade.commands.utils.*
import net.casual.arcade.events.server.player.PlayerTeamJoinEvent
import net.casual.arcade.events.server.player.PlayerTeamLeaveEvent
import net.casual.arcade.minigame.Minigame
import net.casual.arcade.minigame.component.MinigameComponent
import net.casual.arcade.minigame.component.MinigameComponentType
import net.casual.arcade.minigame.events.MinigameRemovePlayerEvent
import net.casual.arcade.minigame.events.MinigameSetPlayingEvent
import net.casual.arcade.minigame.events.MinigameSetSpectatingEvent
import net.casual.arcade.minigame.scope.MinigameScope
import net.casual.arcade.minigame.utils.MinigameUtils.requiresAdminOrPermission
import net.casual.championships.common.compat.CasualVoicePlugin
import net.casual.championships.common.compat.CasualVoicePlugin.PlayerVoicechatConnectedEvent
import net.casual.championships.common.util.casual
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.arguments.EntityArgument
import net.minecraft.commands.arguments.StringArgument
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.scores.Team
import java.util.*

class VoiceChatComponent(
    private val minigame: Minigame
): MinigameComponent {
    private val groups = HashMap<Team, Group>()

    override fun initialize(scope: MinigameScope) {
        if (CasualVoicePlugin.api == null) {
            return
        }

        scope.register<MinigameSetSpectatingEvent> { (val player) ->
            this.addToAppropriateGroup(player)
        }
        scope.register<MinigameSetPlayingEvent> { (val player) ->
            this.addToAppropriateGroup(player)
        }
        scope.register<PlayerVoicechatConnectedEvent> { (val player) ->
            this.addToAppropriateGroup(player)
        }
        scope.register<PlayerTeamJoinEvent>(phase = PlayerTeamJoinEvent.PHASE_POST) { (val player) ->
            this.addToAppropriateGroup(player)
        }
        scope.register<PlayerTeamLeaveEvent> { (val player) ->
            player.setVoicechatGroup(null)
        }
        scope.register<MinigameRemovePlayerEvent> { (val player) ->
            player.setVoicechatGroup(null)
        }

        this.minigame.commands.register(this.createCommandTree())
    }

    override fun close() {
        val api = CasualVoicePlugin.api ?: return

        this.minigame.players.forEach { it.setVoicechatGroup(null) }
        this.groups.values.forEach { api.removeGroup(it.id) }
        this.groups.clear()
    }

    override fun type(): MinigameComponentType<*> {
        return TYPE
    }

    fun createCommandTree(): LiteralArgumentBuilder<CommandSourceStack> {
        return CommandTree.buildLiteral("voicechat") {
            requiresAdminOrPermission()
            literal("join") {
                argument("group", StringArgument.word()) {
                    suggests { _ -> groups.values.map { it.name } }
                    argument("player", EntityArgument.player()) {
                        executes { joinVoiceGroup(it) }
                    }
                    executes { joinVoiceGroup(it, it.source.playerOrException) }
                }
            }
        }
    }

    private fun addToAppropriateGroup(player: ServerPlayer) {
        val team = when {
            this.minigame.players.isSpectating(player) -> this.minigame.teams.getSpectatorTeam()
            else -> player.team ?: return
        }
        player.setVoicechatGroup(this.getVoiceGroupOfTeam(team))
    }

    private fun getVoiceGroupOfTeam(team: Team): Group? {
        val existing = this.groups[team]
        if (existing != null) {
            return existing
        }
        val type = when {
            this.minigame.teams.isSpectatorTeam(team) || this.minigame.teams.isAdminTeam(team) -> Group.Type.NORMAL
            else -> Group.Type.ISOLATED
        }
        val group = this.createGroup(type, team.name) ?: return null
        this.groups[team] = group
        return group
    }

    private fun createGroup(type: Group.Type, name: String): Group? {
        val api = CasualVoicePlugin.api ?: return null
        return api.groupBuilder()
            .setName(name)
            .setType(type)
            .setPersistent(true)
            .setHidden(true)
            .setPassword(UUID.randomUUID().toString())
            .build()
    }

    private fun ServerPlayer.setVoicechatGroup(group: Group?) {
        CasualVoicePlugin.api?.getConnectionOf(this.uuid)?.group = group
    }

    private fun joinVoiceGroup(
        context: CommandContext<CommandSourceStack>,
        player: ServerPlayer = EntityArgument.getPlayer(context, "player"),
    ): Int {
        val groupName = StringArgument.getString(context, "group")
        val group = this.groups.values.firstOrNull { it.name == groupName }
            ?: return context.source.fail("Could not find a group named ${groupName}!")

        player.setVoicechatGroup(group)
        return context.source.success("Successfully added ${player.scoreboardName} to $groupName")
    }

    companion object {
        val TYPE = MinigameComponentType<VoiceChatComponent>(casual("voice_chat"))
    }
}
