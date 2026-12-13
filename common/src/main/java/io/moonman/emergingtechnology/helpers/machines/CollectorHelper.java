package io.moonman.emergingtechnology.helpers.machines;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.recipes.CollectorRecipes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

// Waste Collector helpers: biome guard, floating-in-water check and the
// recovered-item table. Ported from the stable CollectorHelper 1:1 — the
// 1.12 exact BEACH/OCEAN keys became the vanilla biome tags (#is_ocean
// covers every ocean variant, #is_beach beach + snowy_beach).
public class CollectorHelper {

    private static final TagKey<Biome> OCEAN_BIOME_TAG =
        TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace("is_ocean"));
    private static final TagKey<Biome> BEACH_BIOME_TAG =
        TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace("is_beach"));

    public static boolean isInValidBiome(Level level, BlockPos pos) {
        if (MachineConfig.collectorBiomeRequirementDisabled()) {
            return true;
        }

        return level.getBiome(pos).is(OCEAN_BIOME_TAG)
            || level.getBiome(pos).is(BEACH_BIOME_TAG);
    }

    public static boolean isFloatingInWater(Level level, BlockPos pos) {
        BlockState aboveBlock = level.getBlockState(pos.above());

        // If underwater, is invalid (1.12: the block above must not be water)
        if (aboveBlock.getFluidState().is(Fluids.WATER)) {
            return false;
        }

        BlockPos startPos = pos.offset(-2, 0, -2);

        int waterBlockCount = 0;

        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                if (isValidNeighbour(level.getBlockState(startPos.offset(x, 0, z)))) {
                    waterBlockCount++;
                    if (waterBlockCount >= MachineConfig.collectorMinimumWaterBlocks()) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public static ItemStack getRandomRecoveredItemStack() {
        return CollectorRecipes.getRandomRecoveredItemStack();
    }

    public static ItemStack getRandomRecoveredItemStack(RandomSource random) {
        return CollectorRecipes.getRandomRecoveredItemStack(random);
    }

    private static boolean isValidNeighbour(BlockState state) {
        // 1.12: block == Blocks.WATER — any water block (source or flowing),
        // and no other fluid.
        return state.getFluidState().is(Fluids.WATER);
    }

    private CollectorHelper() {
    }
}
