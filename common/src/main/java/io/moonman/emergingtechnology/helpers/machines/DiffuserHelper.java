package io.moonman.emergingtechnology.helpers.machines;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentItems;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.helpers.PlantHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * CO2 Diffuser helpers: boosts crop growth in four horizontal rays, consuming
 * gas per successful roll. Ported from the 1.12.2 original (the nozzle
 * component base item is not accepted here — only the three typed nozzles,
 * since the base component carries no boost/range id).
 */
public final class DiffuserHelper {

    public static final int NOZZLE_NONE = 0;
    public static final int NOZZLE_PRECISE = 1;
    public static final int NOZZLE_LONG = 2;
    public static final int NOZZLE_SMART = 3;

    // A disabled diffuser accepts no new nozzle; an installed nozzle keeps
    // boosting (the placed-machine semantics of the original).
    public static boolean isItemStackValid(ItemStack itemStack) {
        return !MachineConfig.diffuserDisabled() && getNozzleIdForItemStack(itemStack) != NOZZLE_NONE;
    }

    public static int getNozzleIdForItemStack(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return NOZZLE_NONE;
        }
        if (itemStack.is(ContentItems.NOZZLE_PRECISE)) {
            return NOZZLE_PRECISE;
        }
        if (itemStack.is(ContentItems.NOZZLE_LONG)) {
            return NOZZLE_LONG;
        }
        if (itemStack.is(ContentItems.NOZZLE_SMART)) {
            return NOZZLE_SMART;
        }
        return NOZZLE_NONE;
    }

    public static int getNozzleBoostModifierById(int id) {
        return switch (id) {
            case NOZZLE_PRECISE -> MachineConfig.nozzlePreciseBoostMultiplier();
            case NOZZLE_LONG -> MachineConfig.nozzleLongBoostMultiplier();
            case NOZZLE_SMART -> MachineConfig.nozzleSmartBoostMultiplier();
            default -> 0;
        };
    }

    public static int getNozzleRangeModifierById(int id) {
        return switch (id) {
            case NOZZLE_PRECISE -> MachineConfig.nozzlePreciseRangeMultiplier();
            case NOZZLE_LONG -> MachineConfig.nozzleLongRangeMultiplier();
            case NOZZLE_SMART -> MachineConfig.nozzleSmartRangeMultiplier();
            default -> 0;
        };
    }

    public static int boostSurroundingPlants(Level level, BlockPos pos, MachineFluidTank gasTank, int nozzleId) {
        return boostSurroundingPlants(level, pos, gasTank, nozzleId, RandomSource.create());
    }

    public static int boostSurroundingPlants(Level level, BlockPos pos, MachineFluidTank gasTank, int nozzleId,
        RandomSource random) {
        return doBoost(level, pos, gasTank,
            MachineConfig.diffuserBaseBoostProbability() * getNozzleBoostModifierById(nozzleId),
            MachineConfig.diffuserBaseRange() * getNozzleRangeModifierById(nozzleId), random);
    }

    private static int doBoost(Level level, BlockPos pos, MachineFluidTank gasTank, int probability, int range,
        RandomSource random) {
        int plantsBoosted = 0;

        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int i = 1; i < range + 1; i++) {

                // Not enough gas
                if (gasTank.getStoredMb() < MachineConfig.diffuserGasBaseUsage()) {
                    break;
                }

                BlockPos position = pos.relative(facing, i);
                BlockState blockState = level.getBlockState(position);

                if (PlantHelper.isPlantBlock(blockState)) {

                    boolean success = growBlock(level, blockState, position, gasTank, probability, random);

                    if (success) {
                        plantsBoosted += 1;
                    }

                } else if (!blockState.canOcclude()) {
                    continue;
                } else {
                    break;
                }
            }
        }

        return plantsBoosted;
    }

    private static boolean growBlock(Level level, BlockState blockState, BlockPos position,
        MachineFluidTank gasTank, int probability, RandomSource random) {
        boolean isValidPlant = false;
        if (!PlantHelper.isCropAtPositionReadyForHarvest(level, position)) {
            isValidPlant = true;
            if (rollForGrow(probability, random)) {
                PlantHelper.forceGrowthTick(level, blockState, position, random);
                gasTank.drain(MachineConfig.diffuserGasBaseUsage(), false);
            }
        }

        return isValidPlant;
    }

    private static boolean rollForGrow(int probability, RandomSource random) {
        return random.nextInt(101) < probability;
    }

    private DiffuserHelper() {
    }
}
