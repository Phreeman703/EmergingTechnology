package io.moonman.emergingtechnology.machines.collector;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

// Waste collector block, including the HAS_ITEMS blockstate ("hasitems"):
// the world model switches between collector_empty and collector (full) when
// the first/last recovered item appears. BooleanProperty enumerates TRUE
// first, so any() alone would default a fresh collector to hasitems=true —
// the default state pins false explicitly.
public class CollectorBlock extends MachineBlock {

    public static final BooleanProperty HAS_ITEMS = BooleanProperty.create("hasitems");

    @SuppressWarnings("this-escape") // vanilla block idiom: registerDefaultState only stores the default-state field; nothing overrides it in this hierarchy
    public CollectorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(HAS_ITEMS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HAS_ITEMS);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.COLLECTOR_BLOCK_ENTITY_FACTORY, pos, state);
    }

    // Flips the world model without recreating the block entity.
    public static void setState(boolean hasItems, Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getValue(HAS_ITEMS) != hasItems) {
            level.setBlock(pos, state.setValue(HAS_ITEMS, hasItems), 3);
        }
    }
}
