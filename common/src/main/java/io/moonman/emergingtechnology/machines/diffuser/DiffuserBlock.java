package io.moonman.emergingtechnology.machines.diffuser;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

// CO2 Diffuser block. Ported from the stable DiffuserBlock.
public class DiffuserBlock extends MachineBlock {

    public DiffuserBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.DIFFUSER_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
