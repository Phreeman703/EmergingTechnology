package io.moonman.emergingtechnology.machines.optimiser;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Algorithmic Optimiser block. Ported from the stable OptimiserBlock.
public class OptimiserBlock extends MachineBlock {

    public OptimiserBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.OPTIMISER_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
