package io.moonman.emergingtechnology.machines.battery;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

// Battery block. Ported from the 1.12.2 original, including the six
// INPUT_* side properties: each face texture switches between
// batteryportinput / batteryportoutput according to the tile's side
// configuration (the tile syncs the state after every GUI change).
public class BatteryBlock extends MachineBlock {

    public static final BooleanProperty INPUT_UP = BooleanProperty.create("input_up");
    public static final BooleanProperty INPUT_DOWN = BooleanProperty.create("input_down");
    public static final BooleanProperty INPUT_NORTH = BooleanProperty.create("input_north");
    public static final BooleanProperty INPUT_SOUTH = BooleanProperty.create("input_south");
    public static final BooleanProperty INPUT_EAST = BooleanProperty.create("input_east");
    public static final BooleanProperty INPUT_WEST = BooleanProperty.create("input_west");

    @SuppressWarnings("this-escape") // vanilla block idiom: registerDefaultState only stores the default-state field; nothing overrides it in this hierarchy
    public BatteryBlock(Properties properties) {
        super(properties);
        // BooleanProperty enumerates TRUE first — any() alone would default
        // every side to INPUT. All sides start as OUTPUT (the
        // BatteryConfiguration default), matching the 1.12 setDefaultState.
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(INPUT_UP, false)
            .setValue(INPUT_DOWN, false)
            .setValue(INPUT_NORTH, false)
            .setValue(INPUT_SOUTH, false)
            .setValue(INPUT_EAST, false)
            .setValue(INPUT_WEST, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(INPUT_UP, INPUT_DOWN, INPUT_NORTH, INPUT_SOUTH, INPUT_EAST, INPUT_WEST);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.BATTERY_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
