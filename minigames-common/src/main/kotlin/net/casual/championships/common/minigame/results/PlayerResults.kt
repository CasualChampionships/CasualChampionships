package net.casual.championships.common.minigame.results

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.casual.arcade.minigame.stats.StatTracker
import net.minecraft.core.RegistryAccess
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.Identifier
import net.minecraft.server.players.NameAndId
import net.minecraft.util.ProblemReporter
import net.minecraft.world.level.storage.TagValueInput
import net.minecraft.world.level.storage.TagValueOutput
import java.util.*
import kotlin.jvm.optionals.getOrNull

data class PlayerResults(
    val profile: NameAndId,
    val team: Team,
    val stats: StatTracker,
    val advancements: List<Advancement>
) {
    data class Team(val name: String, val color: Int?) {
        companion object {
            val CODEC: Codec<Team> = RecordCodecBuilder.create { instance ->
                instance.group(
                    Codec.STRING.fieldOf("name").forGetter(Team::name),
                    Codec.INT.optionalFieldOf("color").forGetter { Optional.ofNullable(it.color) }
                ).apply(instance) { name, color -> Team(name, color.getOrNull()) }
            }
        }
    }

    data class Advancement(val id: Identifier, val title: String, val item: Identifier) {
        companion object {
            val CODEC: Codec<Advancement> = RecordCodecBuilder.create { instance ->
                instance.group(
                    Identifier.CODEC.fieldOf("id").forGetter(Advancement::id),
                    Codec.STRING.fieldOf("title").forGetter(Advancement::title),
                    Identifier.CODEC.fieldOf("item").forGetter(Advancement::item)
                ).apply(instance, ::Advancement)
            }
        }
    }

    companion object {
        private val STATS_CODEC: Codec<StatTracker> = CompoundTag.CODEC.xmap(::decodeStats, ::encodeStats)

        val CODEC: Codec<PlayerResults> = RecordCodecBuilder.create { instance ->
            instance.group(
                NameAndId.CODEC.fieldOf("profile").forGetter(PlayerResults::profile),
                Team.CODEC.fieldOf("team").forGetter(PlayerResults::team),
                STATS_CODEC.fieldOf("stats").forGetter(PlayerResults::stats),
                Advancement.CODEC.listOf().fieldOf("advancements").forGetter(PlayerResults::advancements)
            ).apply(instance, ::PlayerResults)
        }

        private fun encodeStats(stats: StatTracker): CompoundTag {
            val output = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING)
            stats.serialize(output.childrenList("stats"))
            return output.buildResult()
        }

        private fun decodeStats(tag: CompoundTag): StatTracker {
            val input = TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, tag)
            return StatTracker().also { it.deserialize(input.childrenListOrEmpty("stats")) }
        }
    }
}
