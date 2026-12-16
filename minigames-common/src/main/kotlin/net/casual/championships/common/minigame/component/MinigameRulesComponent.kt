package net.casual.championships.common.minigame.component

import net.casual.arcade.minigame.component.MinigameComponent
import net.casual.arcade.minigame.component.MinigameComponentType
import net.casual.championships.common.minigame.rules.MinigameRules
import net.casual.championships.common.util.casual

class MinigameRulesComponent(val rules: MinigameRules): MinigameComponent {
    override fun type(): MinigameComponentType<*> {
        return TYPE
    }

    companion object {
        val TYPE = MinigameComponentType<MinigameRulesComponent>(casual("rules"))
    }
}
