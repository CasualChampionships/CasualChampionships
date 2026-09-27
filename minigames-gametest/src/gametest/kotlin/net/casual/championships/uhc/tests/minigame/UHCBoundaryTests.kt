package net.casual.championships.uhc.tests.minigame

import net.casual.arcade.boundary.shape.BoundaryShape.Status
import net.casual.arcade.gametest.TestContext
import net.casual.arcade.gametest.minigame.awaitPhase
import net.casual.arcade.gametest.utils.boundary.boundary
import net.casual.arcade.utils.MathUtils.closeTo
import net.casual.arcade.utils.TimeUtils.Seconds
import net.casual.arcade.utils.TimeUtils.Ticks
import net.casual.arcade.utils.coroutine.delay
import net.casual.championships.uhc.boundary.UHCBoundaryPhase
import net.casual.championships.uhc.minigame.phase.UHCPhase
import net.casual.championships.uhc.tests.UHCTestSuite
import net.casual.championships.uhc.tests.minigame.utils.BORDER_TIME
import net.casual.championships.uhc.tests.minigame.utils.awaitBoundarySize
import net.casual.championships.uhc.tests.minigame.utils.borderDelay
import net.casual.championships.uhc.tests.minigame.utils.boundaryCooldownFor
import net.casual.championships.uhc.tests.minigame.utils.boundaryDurationFor
import net.casual.championships.uhc.tests.minigame.utils.boundaryEndSizeFor
import net.casual.championships.uhc.tests.minigame.utils.gracePeriod
import net.casual.championships.uhc.tests.minigame.utils.uhc
import net.fabricmc.fabric.api.gametest.v1.GameTest
import net.minecraft.world.phys.Vec3
import kotlin.math.abs

@Suppress("FunctionName", "Unused")
object UHCBoundaryTests: UHCTestSuite() {
    @GameTest(maxTicks = 200)
    fun `boundaries start at correctly`(context: TestContext) = context.test {
        val uhc = uhc().borderDelay(10.Seconds).start()
        awaitPhase(uhc, UHCPhase.Grace)

        val overworld = boundary(uhc.overworld)
        val nether = boundary(uhc.nether)
        val end = boundary(uhc.end)
        assertEquals(Vec3(6128.0, 1024.0, 6128.0), overworld.getSize(), "Overworld boundary started at the wrong size")
        assertEquals(Vec3(0.0, 63.0, 0.0), overworld.getCenter(), "Overworld boundary started at the wrong center")
        assertEquals(Vec3(766.0, 1024.0, 766.0), nether.getSize(), "Nether boundary started at the wrong size")
        assertEquals(Vec3(0.0, 63.0, 0.0), nether.getCenter(), "Nether boundary started at the wrong center")
        assertEquals(Vec3(6128.0, 1024.0, 6128.0), end.getSize(), "End boundary started at the wrong size")
    }

    @GameTest(maxTicks = 200)
    fun `boundary waits for start delay`(context: TestContext) = context.test {
        val uhc = uhc().borderDelay(40.Ticks).start()
        awaitPhase(uhc, UHCPhase.Grace)
        val boundary = boundary(uhc.overworld)

        assertNever(40.Ticks, "Boundary moved before its start delay") {
            boundary.getStatus() != Status.Stationary
        }
        assertEventually(10.Ticks, "Boundary did not move after its start delay") {
            boundary.getStatus() == Status.Shrinking
        }
    }

    @GameTest(maxTicks = 400)
    fun `boundary shrinks gradually`(context: TestContext) = context.test {
        val uhc = uhc().start()
        awaitPhase(uhc, UHCPhase.Grace)
        val boundary = boundary(uhc.overworld)
        assertEventually(10.Ticks, "Boundary did not start moving") { boundary.getStatus() == Status.Shrinking }

        delay(uhc.boundaryDurationFor(UHCBoundaryPhase.First) * 0.5)

        val size = boundary.getSize().x
        assertTrue(abs(size - 4596.0) < 64.0, "Boundary was not halfway through the first phase, was $size")
    }

    @GameTest(maxTicks = 400)
    fun `first phase takes its duration`(context: TestContext) = context.test {
        val uhc = uhc().start()
        awaitPhase(uhc, UHCPhase.Grace)
        val boundary = boundary(uhc.overworld)
        assertEventually(10.Ticks, "Boundary did not start moving") { boundary.getStatus() == Status.Shrinking }

        val duration = uhc.boundaryDurationFor(UHCBoundaryPhase.First)
        val end = uhc.boundaryEndSizeFor(uhc.overworld, UHCBoundaryPhase.First)
        assertAt(duration, "Boundary finished early", "Boundary did not finished", tolerance = 1.Ticks) {
            boundary.getSize().closeTo(end)
        }
    }

    @GameTest(maxTicks = 400)
    fun `boundary pauses between phases`(context: TestContext) = context.test {
        val uhc = uhc().start()
        awaitPhase(uhc, UHCPhase.Grace)
        val boundary = boundary(uhc.overworld)
        val first = UHCBoundaryPhase.First
        awaitBoundarySize(uhc.overworld, uhc.boundaryEndSizeFor(uhc.overworld, first), uhc.boundaryDurationFor(first) + 20.Ticks)

        val cooldown = uhc.boundaryCooldownFor(first)
        assertAt(cooldown, "Boundary resumed early", "Boundary did not resume", tolerance = 1.Ticks) {
            boundary.getStatus() == Status.Shrinking
        }
        assertEquals(UHCBoundaryPhase.Second, uhc.boundary.phase, "Boundary did not resume into the second phase")
    }

    @GameTest(maxTicks = 400)
    fun `boundary survives grace ending`(context: TestContext) = context.test {
        val uhc = uhc().gracePeriod(40.Ticks).start()
        awaitPhase(uhc, UHCPhase.Grace)
        val boundary = boundary(uhc.overworld)
        assertEventually(10.Ticks, "Boundary did not start moving") { boundary.getStatus() == Status.Shrinking }

        awaitPhase(uhc, UHCPhase.Gameplay)
        val size = boundary.getSize().x
        delay(20.Ticks)

        assertTrue(boundary(uhc.overworld) === boundary, "Boundary was replaced when grace ended")
        assertEquals(Status.Shrinking, boundary.getStatus(), "Boundary stopped moving when grace ended")
        assertTrue(boundary.getSize().x < size, "Boundary did not keep shrinking after grace ended")
    }

    @GameTest(maxTicks = 700)
    fun `boundary phases advance in order`(context: TestContext) = context.test {
        val uhc = uhc().start()
        awaitPhase(uhc, UHCPhase.Grace)

        val phases = ArrayList<UHCBoundaryPhase>()
        assertEventually(BORDER_TIME + 2.Seconds, "Boundary never reached its final phase") {
            val phase = uhc.boundary.phase
            if (phases.lastOrNull() != phase) {
                phases.add(phase)
            }
            phase == UHCBoundaryPhase.Sixth
        }
        assertEquals(UHCBoundaryPhase.entries, phases, "Boundary phases did not advance in order")
    }

    @GameTest(maxTicks = 700)
    fun `boundary alternates moving and pausing`(context: TestContext) = context.test {
        val uhc = uhc().borderDelay(20.Ticks).start()
        awaitPhase(uhc, UHCPhase.Grace)
        val boundary = boundary(uhc.overworld)
        val end = uhc.boundaryEndSizeFor(uhc.overworld, UHCBoundaryPhase.Sixth)

        val statuses = ArrayList<Status>()
        assertEventually(BORDER_TIME + 2.Seconds, "Boundary never finished moving") {
            val status = boundary.getStatus()
            if (statuses.lastOrNull() != status) {
                statuses.add(status)
            }
            uhc.boundary.phase == UHCBoundaryPhase.Sixth && boundary.getSize().closeTo(end)
        }

        val expected = listOf(Status.Stationary) + List(6) { listOf(Status.Shrinking, Status.Stationary) }.flatten()
        assertEquals(expected, statuses, "Boundary did not alternate between moving and pausing")
    }

    @GameTest(maxTicks = 700)
    fun `boundary ends at final sizes`(context: TestContext) = context.test {
        val uhc = uhc().start()
        awaitPhase(uhc, UHCPhase.Grace)

        awaitBoundarySize(uhc.overworld, Vec3(20.0, 60.0, 20.0), BORDER_TIME + 2.Seconds)
        assertEquals(Vec3(12.75, 1024.0, 12.75), boundary(uhc.nether).getSize(), "Nether boundary did not stop after the fourth phase")
        assertEquals(Vec3(510.0, 1024.0, 510.0), boundary(uhc.end).getSize(), "End boundary did not stop after the third phase")

        val overworld = boundary(uhc.overworld)
        assertNever(1.Seconds, "Overworld boundary kept moving after its final phase") {
            overworld.getStatus() != Status.Stationary
        }
    }
}
