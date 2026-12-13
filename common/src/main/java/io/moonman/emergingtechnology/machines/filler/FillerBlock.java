package io.moonman.emergingtechnology.machines.filler;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

// Water Filler block (batch 5 machine pulled forward as the testing tool):
// no GUI (like the 1.12 original), the machine rim collision shape and the
// standard machine placement.
public class FillerBlock extends MachineBlock {

    public FillerBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.FILLER_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
