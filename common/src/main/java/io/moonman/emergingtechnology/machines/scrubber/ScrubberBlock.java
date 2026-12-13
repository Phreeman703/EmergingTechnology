package io.moonman.emergingtechnology.machines.scrubber;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * CO2 Scrubber block. Ported from the 1.12.2 original.
 * The {@code turbine} blockstate (0 off, 1 spinning) drives the client-side
 * fan renderer while the scrubber is processing.
 */
public class ScrubberBlock extends MachineBlock {

    public static final IntegerProperty TURBINE = IntegerProperty.create("turbine", 0, 1);

    @SuppressWarnings("this-escape") // vanilla block idiom: registerDefaultState only stores the default-state field; nothing overrides it in this hierarchy
    public ScrubberBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(TURBINE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TURBINE);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.SCRUBBER_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
