package io.moonman.emergingtechnology.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class AdapterProbeBlock extends BaseEntityBlock {
    public AdapterProbeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        AdapterProbeBlockEntity blockEntity = AdapterProbeHooks.BLOCK_ENTITY_FACTORY.apply(pos, state);
        blockEntity.postConstruct();
        return blockEntity;
    }
}
