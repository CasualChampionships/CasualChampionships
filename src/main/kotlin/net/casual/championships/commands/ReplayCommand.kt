package net.casual.championships.commands

import com.mojang.brigadier.builder.LiteralArgumentBuilder
import net.casual.arcade.commands.utils.requiresPermission
import net.casual.arcade.replay.command.BasicReplayCommand
import net.casual.arcade.replay.io.ReplayFormat
import net.casual.arcade.replay.recorder.player.ReplayPlayerRecorder
import net.casual.arcade.replay.recorder.player.ReplayPlayerRecorders
import net.casual.arcade.replay.recorder.settings.SimpleRecorderSettings
import net.casual.championships.common.util.CasualUtils
import net.minecraft.commands.CommandBuildContext
import net.minecraft.commands.CommandSourceStack
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.permissions.PermissionLevel
import java.nio.file.Path

object ReplayCommand: BasicReplayCommand(CasualUtils.resolve("replays").resolve("custom")) {
    override fun create(buildContext: CommandBuildContext): LiteralArgumentBuilder<CommandSourceStack> {
        return super.create(buildContext).requiresPermission(PermissionLevel.GAMEMASTERS)
    }

    override fun createPlayerRecorder(player: ServerPlayer, path: Path, format: ReplayFormat): ReplayPlayerRecorder {
        return ReplayPlayerRecorders.create(player, path, format, SimpleRecorderSettings.DEFAULT.copy(recordVoiceChat = true))
    }
}