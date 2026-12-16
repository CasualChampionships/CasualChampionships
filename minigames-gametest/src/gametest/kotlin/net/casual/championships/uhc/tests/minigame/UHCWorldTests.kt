package net.casual.championships.uhc.tests.minigame

import net.casual.arcade.gametest.TestContext
import net.casual.arcade.utils.registries.isOf
import net.casual.championships.uhc.tests.UHCTestSuite
import net.casual.championships.uhc.tests.minigame.utils.uhc
import net.fabricmc.fabric.api.gametest.v1.GameTest
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.levelgen.RandomState
import net.minecraft.world.level.levelgen.structure.BuiltinStructures
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement

@Suppress("FunctionName", "Unused")
object UHCWorldTests: UHCTestSuite() {
    private const val ROLLS = 20_000

    @GameTest(maxTicks = 200)
    fun `leaves drop extra apples in uhc`(context: TestContext) = context.test {
        val uhc = uhc().start()

        for (leaves in listOf(Blocks.OAK_LEAVES, Blocks.DARK_OAK_LEAVES)) {
            val apples = countDrops(uhc.overworld, leaves, Items.APPLE)
            assertTrue(apples in 220..380, "Expected ~300 apples from $leaves, got $apples")
            assertEquals(0, countDrops(uhc.overworld, leaves, leaves.asItem()), "Leaves dropped themselves")
            assertEquals(0, countDrops(uhc.overworld, leaves, Items.APPLE, ItemStack(Items.SHEARS)), "Sheared leaves dropped apples")
        }
        assertEquals(0, countDrops(uhc.overworld, Blocks.BIRCH_LEAVES, Items.APPLE), "Birch leaves dropped apples")
    }

    @GameTest
    fun `leaves are vanilla outside uhc`(context: TestContext) = context.test {
        val apples = countDrops(context.level, Blocks.OAK_LEAVES, Items.APPLE)
        assertTrue(apples in 50..160, "Expected ~100 apples, got $apples")
    }

    private fun countDrops(level: ServerLevel, block: Block, item: Item, tool: ItemStack = ItemStack.EMPTY): Int {
        var count = 0
        repeat(ROLLS) {
            count += Block.getDrops(block.defaultBlockState(), level, BlockPos.ZERO, null, null, tool)
                .filter { it.isOf(item) }
                .sumOf { it.count }
        }
        return count
    }

    private fun strongholdDistance(level: ServerLevel, generator: ChunkGenerator): Int {
        val access = level.registryAccess()
        val random = RandomState.createForGenerator(access.lookupOrThrow(Registries.NOISE), 1L, generator, level)
        val state = generator.createState(access.lookupOrThrow(Registries.STRUCTURE_SET), random, 1L)
        val stronghold = access.lookupOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.STRONGHOLD)
        val placement = state.getPlacementsForStructure(stronghold).single() as ConcentricRingsStructurePlacement
        check(state.getRingPositionsFor(placement)!!.size == placement.count())
        return placement.distance()
    }
}
