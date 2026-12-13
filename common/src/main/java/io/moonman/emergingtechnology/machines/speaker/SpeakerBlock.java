package io.moonman.emergingtechnology.machines.speaker;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Smart Speaker block. Ported from the 1.12.2 original.
 */
public class SpeakerBlock extends MachineBlock {

    public SpeakerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.SPEAKER_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
