package io.moonman.emergingtechnology.machines.shredder;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Shredder block. Ported from the stable ShredderBlock.
public class ShredderBlock extends MachineBlock {

    public ShredderBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.SHREDDER_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
