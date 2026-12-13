package io.moonman.emergingtechnology.helpers.machines;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.machines.light.LightBlock;
import io.moonman.emergingtechnology.machines.light.LightBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Algae Bioreactor helpers: a powered Grow Light mounted directly above
 * speeds the algae up (colour-dependent modifier). Ported from the 1.12.2
 * original.
 */
public final class AlgaeBioreactorHelper {

    public static int getLightBoost(Level level, BlockPos pos) {
        if (level == null || pos == null) {
            return 0;
        }

        BlockPos abovePos = pos.above();
        BlockState aboveState = level.getBlockState(abovePos);

        if (aboveState.getBlock() instanceof LightBlock) {
            boolean isLightPowered = aboveState.getValue(LightBlock.POWERED);

            if (!isLightPowered) {
                return 0;
            }

            if (level.getBlockEntity(abovePos) instanceof LightBlockEntity light) {
                return getBoostFromBulbId(light.getBulbTypeId());
            }
        }

        return 0;
    }

    private static int getBoostFromBulbId(int id) {
        return switch (LightHelper.getBulbTypeEnumFromId(id)) {
            case BLUE -> MachineConfig.algaeGrowthBlueBulbModifier();
            case GREEN -> MachineConfig.algaeGrowthGreenBulbModifier();
            case RED -> MachineConfig.algaeGrowthRedBulbModifier();
            case UV -> MachineConfig.algaeGrowthPurpleBulbModifier();
            default -> 0;
        };
    }

    public static int getTimeTaken(int boost) {
        if (boost <= 0) {
            boost = 1;
        }
        return MachineConfig.algaeBioreactorBaseTimeTaken() / boost;
    }

    private AlgaeBioreactorHelper() {
    }
}
