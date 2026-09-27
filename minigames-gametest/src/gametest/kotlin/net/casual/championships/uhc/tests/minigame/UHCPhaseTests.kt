package net.casual.championships.uhc.tests.minigame

import net.casual.arcade.gametest.TestContext
import net.casual.arcade.gametest.minigame.awaitPhase
import net.casual.arcade.utils.TimeUtils.Ticks
import net.casual.championships.uhc.minigame.phase.UHCPhase
import net.casual.championships.uhc.tests.UHCTestSuite
import net.casual.championships.uhc.tests.minigame.utils.gracePeriod
import net.casual.championships.uhc.tests.minigame.utils.uhc
import net.fabricmc.fabric.api.gametest.v1.GameTest

@Suppress("FunctionName", "Unused")
object UHCPhaseTests: UHCTestSuite() {
    @GameTest(maxTicks = 200)
    fun `starts in grace`(context: TestContext) = context.test {
        val uhc = uhc().start()

        awaitPhase(uhc, UHCPhase.Grace)
        assertFalse(uhc.settings.canPvp.get(), "PvP was enabled during grace")
    }

    @GameTest(maxTicks = 200)
    fun `grace lasts grace period`(context: TestContext) = context.test {
        val uhc = uhc().gracePeriod(60.Ticks).start()
        awaitPhase(uhc, UHCPhase.Grace)

        assertNever(50.Ticks, "Grace ended before its grace period") {
            uhc.phaseOrNull != UHCPhase.Grace
        }
        awaitPhase(uhc, UHCPhase.Gameplay, 20.Ticks)
    }

    @GameTest(maxTicks = 200)
    fun `pvp enabled after grace`(context: TestContext) = context.test {
        val uhc = uhc().gracePeriod(20.Ticks).start()

        awaitPhase(uhc, UHCPhase.Gameplay)
        assertEventually(5.Ticks, "PvP was not enabled once grace ended") { uhc.settings.canPvp.get() }
    }

    @GameTest(maxTicks = 200)
    fun `gameplay does not end by itself`(context: TestContext) = context.test {
        val uhc = uhc().gracePeriod(20.Ticks).start()
        awaitPhase(uhc, UHCPhase.Gameplay)

        assertNever(60.Ticks, "Gameplay ended without a winner") {
            uhc.phaseOrNull != UHCPhase.Gameplay
        }
    }
}
