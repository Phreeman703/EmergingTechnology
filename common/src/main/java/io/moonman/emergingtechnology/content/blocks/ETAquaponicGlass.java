package io.moonman.emergingtechnology.content.blocks;

import io.moonman.emergingtechnology.content.ContentBlocks;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

// Glass wall of the aquaponics tank; hides its faces against itself and the
// clear plastic wall.
// Ported from the stable Forge AquaponicGlass.
public class ETAquaponicGlass extends Block {

    public ETAquaponicGlass(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState otherState, Direction direction) {
        Block other = otherState.getBlock();
        return other == this
            || other == ContentBlocks.CLEAR_PLASTIC_BLOCK
            || super.skipRendering(state, otherState, direction);
    }
}
