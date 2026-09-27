package net.casual.championships.uhc.tests.minigame.utils

import net.casual.arcade.gametest.TestContext
import net.casual.arcade.gametest.minigame.TestMinigameBuilder
import net.casual.arcade.gametest.minigame.minigame
import net.casual.arcade.gametest.utils.boundary.boundary
import net.casual.arcade.minigame.template.level.VanillaLikeLevelsTemplate
import net.casual.arcade.utils.MathUtils.closeTo
import net.casual.arcade.utils.TimeUtils.Seconds
import net.casual.arcade.utils.TimeUtils.Ticks
import net.casual.arcade.utils.time.MinecraftTimeDuration
import net.casual.championships.uhc.boundary.UHCBoundaryPhase
import net.casual.championships.uhc.minigame.UHCMinigame
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.phys.Vec3

val BORDER_TIME: MinecraftTimeDuration = (UHCBoundaryPhase.TOTAL_TIME.ticks / 300).Ticks

fun TestContext.uhc(): TestMinigameBuilder<UHCMinigame> {
    return this.minigame { server, uuid -> UHCMinigame(server, uuid, setOf(), VanillaLikeLevelsTemplate()) }.configure { uhc ->
        uhc.settings.replay = false
        uhc.settings.gracePeriod = 5.Seconds
        uhc.settings.borderStartDelay = 0.Ticks
        uhc.settings.borderTime = BORDER_TIME
    }
}

fun TestMinigameBuilder<UHCMinigame>.gracePeriod(duration: MinecraftTimeDuration): TestMinigameBuilder<UHCMinigame> {
    return this.configure { it.settings.gracePeriod = duration }
}

fun TestMinigameBuilder<UHCMinigame>.borderDelay(delay: MinecraftTimeDuration): TestMinigameBuilder<UHCMinigame> {
    return this.configure { it.settings.borderStartDelay = delay }
}

fun UHCMinigame.boundaryEndSizeFor(level: ServerLevel, phase: UHCBoundaryPhase): Vec3 {
    return this.boundary.getSizeAndCenter(level, phase.getEnd(level)).size
}

fun UHCMinigame.boundaryDurationFor(phase: UHCBoundaryPhase): MinecraftTimeDuration {
    return phase.getDuration(this.settings.borderTime)
}

fun UHCMinigame.boundaryCooldownFor(phase: UHCBoundaryPhase): MinecraftTimeDuration {
    return phase.getCooldown(this.settings.borderTime)
}

suspend fun TestContext.awaitBoundaryPhase(
    uhc: UHCMinigame,
    phase: UHCBoundaryPhase,
    timeout: MinecraftTimeDuration = BORDER_TIME
) {
    this.assertEventually(timeout, "Boundary never reached ${phase.name}, was ${uhc.boundary.phase.name}") {
        uhc.boundary.phase == phase
    }
}

suspend fun TestContext.awaitBoundarySize(
    level: ServerLevel,
    size: Vec3,
    timeout: MinecraftTimeDuration
) {
    val boundary = this.boundary(level)
    this.assertEventually(timeout, "${level.dimension().identifier()} boundary never reached $size, was ${boundary.getSize()}") {
        boundary.getSize().closeTo(size)
    }
}
