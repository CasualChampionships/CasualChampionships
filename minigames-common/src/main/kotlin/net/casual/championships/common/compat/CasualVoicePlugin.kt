package net.casual.championships.common.compat

import de.maxhenkel.voicechat.api.VoicechatApi
import de.maxhenkel.voicechat.api.VoicechatConnection
import de.maxhenkel.voicechat.api.VoicechatPlugin
import de.maxhenkel.voicechat.api.VoicechatServerApi
import de.maxhenkel.voicechat.api.events.EventRegistration
import de.maxhenkel.voicechat.api.events.PlayerConnectedEvent
import net.casual.arcade.events.GlobalEventHandler
import net.casual.arcade.events.server.player.PlayerEvent
import net.casual.championships.common.CasualCommon
import net.minecraft.server.level.ServerPlayer

object CasualVoicePlugin: VoicechatPlugin {
    var api: VoicechatServerApi? = null
        private set

    override fun getPluginId(): String {
        return CasualCommon.MOD_ID
    }

    override fun initialize(api: VoicechatApi) {
        this.api = api as VoicechatServerApi
    }

    override fun registerEvents(registration: EventRegistration) {
        registration.registerEvent(PlayerConnectedEvent::class.java, this::onPlayerConnectedEvent)
    }

    private fun onPlayerConnectedEvent(event: PlayerConnectedEvent) {
        val player = event.connection.player.player as? ServerPlayer ?: return
        GlobalEventHandler.Server.broadcast(PlayerVoicechatConnectedEvent(player, event.connection))
    }

    data class PlayerVoicechatConnectedEvent(
        override val player: ServerPlayer,
        val connection: VoicechatConnection
    ): PlayerEvent
}
