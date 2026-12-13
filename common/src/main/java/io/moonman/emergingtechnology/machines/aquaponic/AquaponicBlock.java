package io.moonman.emergingtechnology.machines.aquaponic;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Aquaponic Controller block (multiblock front face).
 * Ported from the 1.12.2 original.
 */
public class AquaponicBlock extends MachineBlock {

    public AquaponicBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.AQUAPONIC_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
