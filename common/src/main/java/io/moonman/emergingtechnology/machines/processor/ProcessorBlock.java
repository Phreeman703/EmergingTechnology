package io.moonman.emergingtechnology.machines.processor;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Processor block. Ported from the stable ProcessorBlock.
public class ProcessorBlock extends MachineBlock {

    public ProcessorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.PROCESSOR_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
