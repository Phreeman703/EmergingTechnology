package io.moonman.emergingtechnology.machines.harvester;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Harvester block. Ported from the 1.12.2 original.
 * The {@code working} blockstate drives the client-side swinging arm renderer
 * (the arm BER itself is the batch 6 polish pass — the frame swap already
 * reads this blockstate).
 */
public class HarvesterBlock extends MachineBlock {

    public static final BooleanProperty WORKING = BooleanProperty.create("working");

    @SuppressWarnings("this-escape") // vanilla block idiom: registerDefaultState only stores the default-state field; nothing overrides it in this hierarchy
    public HarvesterBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(WORKING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WORKING);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.HARVESTER_BLOCK_ENTITY_FACTORY, pos, state);
    }

    // Client ticker: eases the arm yaw toward the facing and the swing in/out
    // (the arm BER interpolates the prev/current values between ticks).
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,
        BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return (lvl, pos, st, be) -> {
                if (be instanceof HarvesterBlockEntity harvester) {
                    HarvesterBlockEntity.clientTick(lvl, pos, st, harvester);
                }
            };
        }
        return super.getTicker(level, state, type);
    }
}
