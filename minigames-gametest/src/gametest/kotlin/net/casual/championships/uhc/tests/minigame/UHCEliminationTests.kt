package net.casual.championships.uhc.tests.minigame

import net.casual.arcade.gametest.TestContext
import net.casual.arcade.gametest.minigame.awaitPhase
import net.casual.arcade.gametest.utils.team
import net.casual.arcade.utils.TimeUtils.Seconds
import net.casual.arcade.utils.TimeUtils.Ticks
import net.casual.arcade.utils.coroutine.delay
import net.casual.championships.common.util.CasualTags
import net.casual.championships.uhc.minigame.phase.UHCPhase
import net.casual.championships.uhc.tests.UHCTestSuite
import net.casual.championships.uhc.tests.minigame.utils.uhc
import net.fabricmc.fabric.api.gametest.v1.GameTest

@Suppress("FunctionName", "Unused")
object UHCEliminationTests: UHCTestSuite() {
    @GameTest(maxTicks = 400)
    fun `teamless player spectates`(context: TestContext) = context.test {
        val player = player().spawn()
        val uhc = uhc().create()
        uhc.players.add(player)
        uhc.start()

        awaitPhase(uhc, UHCPhase.Grace)
        assertTrue(uhc.players.isSpectating(player), "Player without a team was made to play")
    }

    @GameTest(maxTicks = 400)
    fun `late joiner spectates`(context: TestContext) = context.test {
        val player = player().spawn()
        team(player)
        val uhc = uhc().start()
        awaitPhase(uhc, UHCPhase.Grace)

        uhc.players.add(player)

        assertTrue(uhc.players.isSpectating(player), "Player joining after initialization was made to play")
    }

    @GameTest(maxTicks = 400)
    fun `dead player spectates`(context: TestContext) = context.test {
        val first = player().spawn()
        val second = player().spawn()
        val third = player().spawn()
        val eliminated = team(first)
        team(second)
        team(third)

        val uhc = uhc().create()
        uhc.players.add(first)
        uhc.players.add(second)
        uhc.players.add(third)
        uhc.start()
        awaitPhase(uhc, UHCPhase.Grace, 10.Seconds)
        assertTrue(uhc.players.isPlaying(first), "Player with a team was not made to play")

        delay(2.Ticks)
        first.kill(first.level())

        assertTrue(uhc.players.isSpectating(first), "Dead player was not made to spectate")
        assertTrue(uhc.teams.isTeamEliminated(eliminated), "Team with no players left was not eliminated")
        assertEquals(UHCPhase.Grace, uhc.phaseOrNull, "Game ended while multiple teams were still playing")
    }

    @GameTest(maxTicks = 400)
    fun `last team standing wins`(context: TestContext) = context.test {
        val winner = player().spawn()
        val loser = player().spawn()
        team(winner)
        team(loser)

        val uhc = uhc().create()
        uhc.players.add(winner)
        uhc.players.add(loser)
        uhc.start()
        awaitPhase(uhc, UHCPhase.Grace, 10.Seconds)

        delay(2.Ticks)
        loser.kill(loser.level())

        awaitPhase(uhc, UHCPhase.GameOver, 1.Seconds)
        assertEventually(1.Seconds, "Winning player was not tagged as a winner") {
            uhc.tags.has(winner, CasualTags.WON)
        }
        assertFalse(uhc.tags.has(loser, CasualTags.WON), "Losing player was tagged as a winner")
    }

    @GameTest(maxTicks = 900)
    fun `game completes after win`(context: TestContext) = context.test {
        val winner = player().spawn()
        val loser = player().spawn()
        team(winner)
        team(loser)

        val uhc = uhc().create()
        uhc.players.add(winner)
        uhc.players.add(loser)
        uhc.start()
        awaitPhase(uhc, UHCPhase.Grace, 10.Seconds)

        delay(2.Ticks)
        loser.kill(loser.level())
        awaitPhase(uhc, UHCPhase.GameOver, 1.Seconds)

        assertEventually(25.Seconds, "Game did not complete after a team won") { uhc.completed }
    }
}
