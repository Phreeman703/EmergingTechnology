package io.moonman.emergingtechnology.machines.generators.blocks;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

// Tidal generator block. The `turbine` blockstate mirrors the tile's turbine
// speed (0 off, 1 slow, 2 fast) for the client blade renderer.
// Ported from the stable TidalGeneratorBlock.
public class TidalGeneratorBlock extends MachineBlock {

    public static final IntegerProperty TURBINE = IntegerProperty.create("turbine", 0, 2);

    @SuppressWarnings("this-escape") // vanilla block idiom: registerDefaultState only stores the default-state field; nothing overrides it in this hierarchy
    public TidalGeneratorBlock(Properties properties) {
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
        return MachineHooks.create(MachineHooks.TIDAL_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
