package net.casual.championships.common.minigame.component

import net.casual.arcade.minigame.component.MinigameComponent
import net.casual.arcade.minigame.component.MinigameComponentType
import net.casual.arcade.minigame.events.MinigameCloseEvent
import net.casual.arcade.minigame.events.MinigameCompleteEvent
import net.casual.arcade.minigame.events.MinigameStartEvent
import net.casual.arcade.minigame.scope.MinigameScope
import net.casual.championships.common.util.casual
import kotlin.time.Clock
import kotlin.time.Instant

class TimeTrackerComponent: MinigameComponent {
    private var start: Instant = Clock.System.now()
    private var end: Instant? = null

    override fun initialize(scope: MinigameScope) {
        scope.register<MinigameStartEvent> { this.markStart() }
        scope.register<MinigameCompleteEvent> { this.markEnd() }
        scope.register<MinigameCloseEvent> { this.markEnd() }
    }

    fun getStart(): Instant {
        return this.start
    }

    fun getEnd(): Instant {
        return this.end ?: Clock.System.now()
    }

    override fun type(): MinigameComponentType<*> {
        return TYPE
    }

    private fun markStart() {
        this.start = Clock.System.now()
        this.end = null
    }

    private fun markEnd() {
        this.end = Clock.System.now()
    }

    companion object {
        val TYPE = MinigameComponentType<TimeTrackerComponent>(casual("time_tracker"))
    }
}
