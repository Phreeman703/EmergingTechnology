package io.moonman.emergingtechnology.machines.bioreactor;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Tissue Bioreactor block. Ported from the stable BioreactorBlock.
public class BioreactorBlock extends MachineBlock {

    public BioreactorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.BIOREACTOR_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
