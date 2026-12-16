package net.casual.championships.uhc.worldgen

import com.mojang.serialization.MapCodec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.casual.arcade.utils.registries.isOf
import net.casual.arcade.utils.serialization.codec.CodecProvider
import net.casual.championships.common.util.casual
import net.minecraft.core.Holder
import net.minecraft.core.HolderLookup
import net.minecraft.resources.Identifier
import net.minecraft.world.level.biome.BiomeSource
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings
import net.minecraft.world.level.levelgen.RandomState
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets
import net.minecraft.world.level.levelgen.structure.StructureSet
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement

class UHCChunkGenerator(
    biomes: BiomeSource,
    settings: Holder<NoiseGeneratorSettings>
): NoiseBasedChunkGenerator(biomes, settings) {
    override fun codec(): MapCodec<out ChunkGenerator> {
        return codec
    }

    override fun createState(
        structureSets: HolderLookup<StructureSet>,
        randomState: RandomState,
        seed: Long
    ): ChunkGeneratorStructureState {
        val state = super.createState(structureSets, randomState, seed)
        val modified = state.possibleStructureSets().map { set ->
            if (set.isOf(BuiltinStructureSets.STRONGHOLDS)) this.moveStrongholdsCloser(set) else set
        }
        return ChunkGeneratorStructureState(
            randomState, this.biomeSource, seed, state.dimensionOrigin, seed, modified
        )
    }

    private fun moveStrongholdsCloser(strongholds: Holder<StructureSet>): Holder<StructureSet> {
        val set = strongholds.value()
        val placement = set.placement() as? ConcentricRingsStructurePlacement ?: return strongholds
        val closer = ConcentricRingsStructurePlacement(
            CLOSER_STRONGHOLD_DISTANCE, placement.spread(), placement.count(), placement.preferredBiomes()
        )
        return Holder.direct(StructureSet(set.structures(), closer))
    }

    companion object: CodecProvider<UHCChunkGenerator> {
        private const val CLOSER_STRONGHOLD_DISTANCE = 10

        override val id: Identifier = casual("uhc")

        override val codec: MapCodec<out UHCChunkGenerator> = RecordCodecBuilder.mapCodec { instance ->
            instance.group(
                BiomeSource.CODEC.fieldOf("biome_source").forGetter(UHCChunkGenerator::getBiomeSource),
                NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(UHCChunkGenerator::generatorSettings)
            ).apply(instance, ::UHCChunkGenerator)
        }
    }
}
