package io.moonman.emergingtechnology.content.blocks;

import io.moonman.emergingtechnology.content.ContentBlocks;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

// Translucent plastic wall that hides its faces against itself and the
// aquaponic glass so stacked panels read as one sheet.
// Ported from the stable Forge ClearPlasticBlock.
public class ETClearPlasticBlock extends Block {

    public ETClearPlasticBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState otherState, Direction direction) {
        Block other = otherState.getBlock();
        return other == this
            || other == ContentBlocks.AQUAPONIC_GLASS
            || super.skipRendering(state, otherState, direction);
    }
}
