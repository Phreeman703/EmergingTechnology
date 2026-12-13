package io.moonman.emergingtechnology.helpers;

import io.moonman.emergingtechnology.machines.hydroponic.HydroponicBlockEntity;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;

/**
 * Plant adapter: the shared "can a plant survive above the grow bed" hook.
 * The mixin-based survival override (VegetationBlock / SugarCaneBlock /
 * CactusBlock canSurvive, required=1 mixin config) asks this hook; each
 * platform installs the bed supplier during registration. 1:1 with the
 * stable Forge port's HydroponicBlock.canSustainPlant (= HAS_WATER): the bed
 * sustains the plant only while it holds water.
 */
public final class PlantAdapterHooks {

    private static Supplier<Block> hydroponicBed = () -> null;

    private PlantAdapterHooks() {
    }

    // Called by the platform registration once the machine content is created;
    // before that the hook refuses everything (no class-init side effects).
    public static void installBed(Supplier<Block> bed) {
        hydroponicBed = bed;
    }

    // The mixin survival check: true only directly above a WATERED grow bed.
    public static boolean isWateredBed(LevelReader level, BlockPos below) {
        Block bed = hydroponicBed.get();
        if (bed == null || level.getBlockState(below).getBlock() != bed) {
            return false;
        }
        return level.getBlockEntity(below) instanceof HydroponicBlockEntity tile && tile.getWater() > 0;
    }
}
