package net.casual.championships.common.items.minigame

import eu.pb4.polymer.core.api.item.VanillaModeledPolymerItem
import net.casual.arcade.events.GlobalEventHandler
import net.casual.championships.common.event.PlayerConsumeHeadEvent
import net.casual.championships.common.util.CasualComponents
import net.fabricmc.fabric.api.networking.v1.context.PacketContext
import net.minecraft.ChatFormatting
import net.minecraft.core.HolderLookup
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.*
import net.minecraft.world.item.component.ResolvableProfile
import net.minecraft.world.item.component.SwingAnimation
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import java.util.function.Consumer

abstract class HeadItem(properties: Properties): BlockItem(Blocks.PLAYER_HEAD, properties), VanillaModeledPolymerItem {
    abstract fun addEffects(player: ServerPlayer)

    open fun getResolvableProfile(stack: ItemStack): ResolvableProfile? {
        return stack.get(DataComponents.PROFILE)
    }

    override fun use(level: Level, player: Player, usedHand: InteractionHand): InteractionResult {
        if (player is ServerPlayer) {
            this.addEffects(player)
            player.swing(usedHand, SwingAnimation.DEFAULT, true)
            val stack = player.getItemInHand(usedHand)
            player.cooldowns.addCooldown(stack, 20)
            stack.consume(1, player)
            GlobalEventHandler.Server.broadcast(PlayerConsumeHeadEvent(player))
            return InteractionResult.CONSUME.heldItemTransformedTo(stack)
        }
        return super.use(level, player, usedHand)
    }

    override fun useOn(context: UseOnContext): InteractionResult {
        val player = context.player
        if (player is ServerPlayer) {
            this.addEffects(player)
            player.swing(context.hand, SwingAnimation.DEFAULT, true)
            player.cooldowns.addCooldown(context.itemInHand, 20)
            if (!player.abilities.instabuild) {
                context.itemInHand.shrink(1)
            }
            GlobalEventHandler.Server.broadcast(PlayerConsumeHeadEvent(player))
            return InteractionResult.CONSUME
        }
        return super.useOn(context)
    }

    @Deprecated("Deprecated in Java")
    override fun appendHoverText(
        stack: ItemStack,
        context: TooltipContext,
        display: TooltipDisplay,
        consumer: Consumer<Component>,
        flag: TooltipFlag
    ) {
        @Suppress("DEPRECATION")
        super.appendHoverText(stack, context, display, consumer, flag)
        consumer.accept(CasualComponents.HEAD_TOOLTIP.withStyle(ChatFormatting.GRAY))
    }

    override fun getPolymerItem(itemStack: ItemStack, context: PacketContext): Item {
        return Items.PLAYER_HEAD
    }



    override fun getPolymerItemStack(
        stack: ItemStack,
        tooltip: TooltipFlag,
        context: PacketContext,
        lookup: HolderLookup.Provider
    ): ItemStack {
        val out = super.getPolymerItemStack(stack, tooltip, context, lookup)
        val profile = this.getResolvableProfile(stack)
        if (profile != null) {
            out.set(DataComponents.PROFILE, profile)
        }
        return out
    }
}

