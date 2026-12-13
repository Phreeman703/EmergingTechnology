package io.moonman.emergingtechnology.machines.generators.blocks;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Solar glass machine block. Ported from the stable SolarGlassBlock.
public class SolarGlassBlock extends MachineBlock {

    public SolarGlassBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.SOLAR_GLASS_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
