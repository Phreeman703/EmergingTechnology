package io.moonman.emergingtechnology.content;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class AdapterProbeBlock extends BaseEntityBlock {
    public static final MapCodec<AdapterProbeBlock> CODEC = simpleCodec(AdapterProbeBlock::new);

    public AdapterProbeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        AdapterProbeBlockEntity blockEntity = AdapterProbeHooks.BLOCK_ENTITY_FACTORY.apply(pos, state);
        blockEntity.postConstruct();
        return blockEntity;
    }
}
