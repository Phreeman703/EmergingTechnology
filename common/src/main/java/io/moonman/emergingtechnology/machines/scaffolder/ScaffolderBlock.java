package io.moonman.emergingtechnology.machines.scaffolder;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tissue Scaffolder block. Ported from the 1.12.2 original.
 */
public class ScaffolderBlock extends MachineBlock {

    public ScaffolderBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.SCAFFOLDER_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
