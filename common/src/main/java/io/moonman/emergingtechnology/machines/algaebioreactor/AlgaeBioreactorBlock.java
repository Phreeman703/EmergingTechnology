package io.moonman.emergingtechnology.machines.algaebioreactor;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

// Algae Bioreactor block. Ported from the stable AlgaeBioreactorBlock.
public class AlgaeBioreactorBlock extends MachineBlock {

    public AlgaeBioreactorBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.ALGAE_BIOREACTOR_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
