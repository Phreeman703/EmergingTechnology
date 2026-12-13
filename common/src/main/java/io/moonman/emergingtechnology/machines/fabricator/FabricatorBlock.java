package io.moonman.emergingtechnology.machines.fabricator;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Fabricator block. Ported from the stable FabricatorBlock.
public class FabricatorBlock extends MachineBlock {

    public FabricatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.FABRICATOR_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
