package io.moonman.emergingtechnology.machines.cooker;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Solar cooker block. Ported from the stable CookerBlock.
public class CookerBlock extends MachineBlock {

    public CookerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.COOKER_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
