package net.casual.championships.uhc.tests.minigame

import com.mojang.serialization.JsonOps
import net.casual.arcade.gametest.TestContext
import net.casual.arcade.gametest.minigame.awaitPhase
import net.casual.arcade.gametest.utils.team
import net.casual.arcade.minigame.stats.ArcadeStats
import net.casual.arcade.utils.JsonUtils
import net.casual.arcade.utils.TimeUtils.Seconds
import net.casual.arcade.utils.TimeUtils.Ticks
import net.casual.arcade.utils.coroutine.delay
import net.casual.championships.common.minigame.component.MinigameResultsComponent
import net.casual.championships.common.minigame.component.TimeTrackerComponent
import net.casual.championships.common.minigame.results.MinigameResults
import net.casual.championships.common.util.CasualStats
import net.casual.championships.uhc.minigame.phase.UHCPhase
import net.casual.championships.uhc.tests.UHCTestSuite
import net.casual.championships.uhc.tests.minigame.utils.gracePeriod
import net.casual.championships.uhc.tests.minigame.utils.uhc
import net.fabricmc.fabric.api.gametest.v1.GameTest

@Suppress("FunctionName", "Unused")
object UHCStatsTests: UHCTestSuite() {
    @GameTest(maxTicks = 400)
    fun `final stats are recorded`(context: TestContext) = context.test {
        val winner = player().spawn()
        val loser = player().spawn()
        team(winner)
        team(loser)

        val uhc = uhc().gracePeriod(20.Ticks).create()
        uhc.players.add(winner)
        uhc.players.add(loser)
        uhc.start()
        awaitPhase(uhc, UHCPhase.Gameplay, 10.Seconds)
        delay(5.Ticks)

        val level = loser.level()
        assertTrue(
            loser.hurtServer(level, level.damageSources().playerAttack(winner), 5.0F),
            "Player could not be damaged during gameplay"
        )
        loser.kill(level)
        awaitPhase(uhc, UHCPhase.GameOver, 1.Seconds)
        delay(2.Ticks)

        val winnerStats = uhc.stats.getOrCreateTracker(winner.uuid)
        val loserStats = uhc.stats.getOrCreateTracker(loser.uuid)
        assertEquals(1, winnerStats.getStatValueOrDefault(ArcadeStats.KILLS), "Kill was not recorded")
        assertEquals(0, winnerStats.getStatValueOrDefault(ArcadeStats.DEATHS), "Winner had a death recorded")
        assertEquals(1, loserStats.getStatValueOrDefault(ArcadeStats.DEATHS), "Death was not recorded")
        assertTrue(winnerStats.getStatValueOrDefault(ArcadeStats.DAMAGE_DEALT) > 0, "Damage dealt was not recorded")
        assertTrue(loserStats.getStatValueOrDefault(ArcadeStats.DAMAGE_TAKEN) > 0, "Damage taken was not recorded")
        assertTrue(winnerStats.getStatValueOrDefault(CasualStats.WON), "Win was not recorded")
        assertFalse(loserStats.getStatValueOrDefault(CasualStats.WON), "Loser had a win recorded")

        val results = MinigameResultsComponent(uhc, TimeTrackerComponent()).collect()
        val encoded = JsonUtils.encodeWith(results, MinigameResults.CODEC).getOrThrow()
        (val uuid, val players) = MinigameResults.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow()
        assertEquals(uhc.uuid, uuid, "Minigame uuid was not saved")
        assertEquals(2, players.size, "Not all players were saved")
        (val stats, val advancements) = players.first { it.profile.id == winner.uuid }
        assertEquals(results.players.first { it.profile.id == winner.uuid }.advancements, advancements, "Advancements were not saved")
        assertTrue(stats.getStatValueOrDefault(CasualStats.WON), "Win was not saved")
        assertEquals(1, stats.getStatValueOrDefault(ArcadeStats.KILLS), "Kill was not saved")
        assertEquals(
            winnerStats.getStatValueOrDefault(ArcadeStats.DAMAGE_DEALT),
            stats.getStatValueOrDefault(ArcadeStats.DAMAGE_DEALT),
            "Damage dealt was not saved"
        )
    }
}
