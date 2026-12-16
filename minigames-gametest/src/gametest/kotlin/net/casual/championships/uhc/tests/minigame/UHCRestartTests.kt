package net.casual.championships.uhc.tests.minigame

import net.casual.arcade.boundary.shape.BoundaryShape.Status
import net.casual.arcade.gametest.TestContext
import net.casual.arcade.gametest.minigame.awaitPhase
import net.casual.arcade.gametest.minigame.reload
import net.casual.arcade.gametest.utils.boundary.boundary
import net.casual.arcade.utils.MathUtils.closeTo
import net.casual.arcade.utils.TimeUtils.Seconds
import net.casual.arcade.utils.TimeUtils.Ticks
import net.casual.arcade.utils.coroutine.delay
import net.casual.championships.common.minigame.component.TimeTrackerComponent
import net.casual.championships.uhc.boundary.UHCBoundaryPhase
import net.casual.championships.uhc.minigame.UHCMinigame
import net.casual.championships.uhc.minigame.phase.UHCPhase
import net.casual.championships.uhc.tests.UHCTestSuite
import net.casual.championships.uhc.tests.minigame.utils.BORDER_TIME
import net.casual.championships.uhc.tests.minigame.utils.awaitBoundaryPhase
import net.casual.championships.uhc.tests.minigame.utils.awaitBoundarySize
import net.casual.championships.uhc.tests.minigame.utils.boundaryCooldownFor
import net.casual.championships.uhc.tests.minigame.utils.boundaryDurationFor
import net.casual.championships.uhc.tests.minigame.utils.boundaryEndSizeFor
import net.casual.championships.uhc.tests.minigame.utils.gracePeriod
import net.casual.championships.uhc.tests.minigame.utils.uhc
import net.fabricmc.fabric.api.gametest.v1.GameTest
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3

@Suppress("FunctionName", "Unused")
object UHCRestartTests: UHCTestSuite() {
    @GameTest(maxTicks = 300)
    fun `restart keeps phase`(context: TestContext) = context.test {
        val uhc = uhc().gracePeriod(20.Ticks).start()
        awaitPhase(uhc, UHCPhase.Gameplay)
        assertEventually(5.Ticks, "PvP was not enabled once grace ended") { uhc.settings.canPvp.get() }

        val restored = reload(uhc)

        assertEquals(UHCPhase.Gameplay, restored.phaseOrNull, "Restored UHC was not in gameplay")
        assertTrue(restored.settings.canPvp.get(), "Restored UHC did not keep PvP enabled")
        assertNever(1.Seconds, "Restored UHC left gameplay") {
            restored.phaseOrNull != UHCPhase.Gameplay
        }
    }

    @GameTest(maxTicks = 300)
    fun `restart keeps start time`(context: TestContext) = context.test {
        val uhc = uhc().create()
        uhc.components.add(TimeTrackerComponent())
        delay(5.Ticks)
        uhc.start()
        awaitPhase(uhc, UHCPhase.Grace)
        val start = uhc.components.require(TimeTrackerComponent.TYPE).getStart()
        delay(20.Ticks)

        val restored = reload(uhc)

        val tracker = restored.components.get(TimeTrackerComponent.TYPE)
        assertEquals(start.toEpochMilliseconds(), tracker?.getStart()?.toEpochMilliseconds(), "Restored UHC had a different start time")
    }

    @GameTest(maxTicks = 300)
    fun `restart resumes grace`(context: TestContext) = context.test {
        val uhc = uhc().gracePeriod(100.Ticks).start()
        awaitPhase(uhc, UHCPhase.Grace)
        delay(60.Ticks)

        val restored = reload(uhc)

        assertEquals(UHCPhase.Grace, restored.phaseOrNull, "Restored UHC was not in grace")
        assertFalse(restored.settings.canPvp.get(), "Restored UHC enabled PvP during grace")
        awaitPhase(restored, UHCPhase.Gameplay, 60.Ticks)
    }

    @GameTest(maxTicks = 300)
    fun `restart keeps boundary`(context: TestContext) = context.test {
        val uhc = uhc().start()

        fun boundarySizes(minigame: UHCMinigame): Map<ResourceKey<Level>, Vec3> {
            return minigame.levels.associate { level -> level.dimension() to this.boundary(level).getSize() }
        }

        awaitPhase(uhc, UHCPhase.Grace)
        delay(40.Ticks)
        val sizes = boundarySizes(uhc)
        val phase = uhc.boundary.phase
        val untilPause = uhc.boundary.getTimeUntilPause()

        val restored = reload(uhc)

        val restoredSizes = boundarySizes(restored)
        assertEquals(sizes.keys, restoredSizes.keys, "Restored UHC did not restore every level")
        for ((dimension, size) in restoredSizes) {
            val expected = sizes.getValue(dimension)
            assertTrue(size.closeTo(expected), "Boundary in $dimension was $size after restarting, expected $expected")
        }
        assertEquals(phase, restored.boundary.phase, "Restored boundary was in a different phase")
        assertEquals(untilPause, restored.boundary.getTimeUntilPause(), "Restored boundary timer was reset")
        assertEquals(Status.Shrinking, boundary(restored.overworld).getStatus(), "Restored boundary was not moving")
    }

    @GameTest(maxTicks = 400)
    fun `restart continues boundary`(context: TestContext) = context.test {
        val uhc = uhc().start()
        awaitPhase(uhc, UHCPhase.Grace)
        delay(100.Ticks)

        val restored = reload(uhc)

        val first = UHCBoundaryPhase.First
        val remaining = restored.boundaryDurationFor(first) - 100.Ticks
        awaitBoundarySize(restored.overworld, restored.boundaryEndSizeFor(restored.overworld, first), remaining + 10.Ticks)
        awaitBoundaryPhase(restored, UHCBoundaryPhase.Second, restored.boundaryCooldownFor(first) + 10.Ticks)
        assertEventually(5.Ticks, "Restored boundary did not start the second phase") {
            boundary(restored.overworld).getStatus() == Status.Shrinking
        }
    }

    @GameTest(maxTicks = 400)
    fun `restart during pause`(context: TestContext) = context.test {
        val uhc = uhc().start()
        awaitPhase(uhc, UHCPhase.Grace)
        val first = UHCBoundaryPhase.First
        awaitBoundarySize(uhc.overworld, uhc.boundaryEndSizeFor(uhc.overworld, first), uhc.boundaryDurationFor(first) + 20.Ticks)
        delay(10.Ticks)

        val restored = reload(uhc)

        val boundary = boundary(restored.overworld)
        assertEquals(Status.Stationary, boundary.getStatus(), "Restored boundary moved during its pause")
        assertEquals(first, restored.boundary.phase, "Restored boundary skipped its pause")
        val remaining = restored.boundaryCooldownFor(first) - 10.Ticks
        awaitBoundaryPhase(restored, UHCBoundaryPhase.Second, remaining + 10.Ticks)
        assertEventually(5.Ticks, "Restored boundary did not resume after its pause") {
            boundary.getStatus() == Status.Shrinking
        }
    }

    @GameTest(maxTicks = 700)
    fun `restart during endgame countdown`(context: TestContext) = context.test {
        val uhc = uhc().start()
        awaitPhase(uhc, UHCPhase.Grace)
        val fifth = UHCBoundaryPhase.Fifth
        val end = uhc.boundaryEndSizeFor(uhc.overworld, fifth)
        val boundary = boundary(uhc.overworld)
        assertEventually(BORDER_TIME, "Boundary never finished the fifth phase") {
            uhc.boundary.phase == fifth && boundary.getSize().closeTo(end)
        }
        assertFalse(uhc.settings.glowing, "Endgame started before the fifth pause ended")

        val restored = reload(uhc)

        awaitBoundaryPhase(restored, UHCBoundaryPhase.Sixth, restored.boundaryCooldownFor(fifth) + 10.Ticks)
        assertTrue(restored.settings.glowing, "Restored UHC skipped the endgame")
        awaitBoundarySize(
            restored.overworld,
            restored.boundaryEndSizeFor(restored.overworld, UHCBoundaryPhase.Sixth),
            restored.boundaryDurationFor(UHCBoundaryPhase.Sixth) + 10.Ticks
        )
    }

    @GameTest(maxTicks = 400)
    fun `restart twice`(context: TestContext) = context.test {
        val uhc = uhc().start()
        awaitPhase(uhc, UHCPhase.Grace)
        delay(40.Ticks)

        val once = reload(uhc)
        delay(40.Ticks)
        val twice = reload(once)

        val first = UHCBoundaryPhase.First
        val remaining = twice.boundaryDurationFor(first) - 80.Ticks
        awaitBoundarySize(twice.overworld, twice.boundaryEndSizeFor(twice.overworld, first), remaining + 10.Ticks)
    }
}
