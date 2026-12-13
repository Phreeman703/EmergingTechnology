package io.moonman.emergingtechnology.helpers.machines;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.machines.biomass.BiomassGeneratorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Provides useful methods for the Scrubber: gas output scales with pollution
 * sources (lit furnaces, running biomass generators) in a 5x5x5 cube.
 * Ported from the 1.12.2 original.
 */
public class ScrubberHelper {

    public static int getGasGenerated(Level level, BlockPos pos) {
        int bonus = getSurroundingPollutionSourcesBonus(level, pos);
        return MachineConfig.scrubberGasGenerated() + bonus;
    }

    private static int getSurroundingPollutionSourcesBonus(Level level, BlockPos pos) {
        BlockPos startPos = pos.offset(-2, -2, -2);

        int pollutionBonus = 0;

        for (int y = 0; y < 5; y++) {
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    pollutionBonus += getPollutionBonusForBlockState(level, startPos.offset(x, y, z));
                }
            }
        }

        return pollutionBonus;
    }

    private static int getPollutionBonusForBlockState(Level level, BlockPos pos) {
        int pollutionBonus = 0;

        BlockState blockState = level.getBlockState(pos);
        var tileEntity = level.getBlockEntity(pos);

        // A lit furnace pollutes
        if (blockState.is(Blocks.FURNACE)
            && blockState.hasProperty(BlockStateProperties.LIT)
            && blockState.getValue(BlockStateProperties.LIT)) {
            pollutionBonus = 100;
        }

        if (tileEntity instanceof BiomassGeneratorBlockEntity generator) {
            if (generator.getProgress() > 0) {
                pollutionBonus = 50;
            }
        }

        return pollutionBonus;
    }

    private ScrubberHelper() {
    }
}
