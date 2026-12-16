package net.casual.championships.common.minigame.results

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.UUIDUtil
import net.minecraft.resources.Identifier
import net.minecraft.util.ExtraCodecs
import java.util.*
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant

data class MinigameResults(
    val uuid: UUID,
    val type: Identifier,
    val start: Instant,
    val end: Instant,
    val players: List<PlayerResults>
) {
    companion object {
        private val INSTANT_CODEC: Codec<Instant> = ExtraCodecs.INSTANT_ISO8601.xmap(
            { it.toKotlinInstant() },
            { it.toJavaInstant() }
        )

        val CODEC: Codec<MinigameResults> = RecordCodecBuilder.create { instance ->
            instance.group(
                UUIDUtil.STRING_CODEC.fieldOf("uuid").forGetter(MinigameResults::uuid),
                Identifier.CODEC.fieldOf("type").forGetter(MinigameResults::type),
                INSTANT_CODEC.fieldOf("start").forGetter(MinigameResults::start),
                INSTANT_CODEC.fieldOf("end").forGetter(MinigameResults::end),
                PlayerResults.CODEC.listOf().fieldOf("players").forGetter(MinigameResults::players)
            ).apply(instance, ::MinigameResults)
        }
    }
}
