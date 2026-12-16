package net.casual.championships.common.minigame.component

import net.casual.arcade.minigame.Minigame
import net.casual.arcade.minigame.component.MinigameComponent
import net.casual.arcade.minigame.component.MinigameComponentFactory
import net.casual.arcade.minigame.component.MinigameComponentType
import net.casual.arcade.minigame.component.SerializableMinigameComponent
import net.casual.arcade.minigame.events.MinigameCloseEvent
import net.casual.arcade.minigame.events.MinigameCompleteEvent
import net.casual.arcade.minigame.events.MinigameStartEvent
import net.casual.arcade.minigame.scope.MinigameScope
import net.casual.championships.common.util.casual
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import kotlin.time.Clock
import kotlin.time.Instant

class TimeTrackerComponent: SerializableMinigameComponent {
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

    override fun serialize(output: ValueOutput) {
        output.putLong("start", this.start.toEpochMilliseconds())
    }

    override fun deserialize(input: ValueInput, version: Int) {
        input.getLong("start").ifPresent { this.start = Instant.fromEpochMilliseconds(it) }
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

    companion object: MinigameComponentFactory {
        val TYPE = MinigameComponentType<TimeTrackerComponent>(casual("time_tracker"))

        override fun create(minigame: Minigame): MinigameComponent {
            return TimeTrackerComponent()
        }
    }
}
