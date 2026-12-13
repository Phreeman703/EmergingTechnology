package io.moonman.emergingtechnology.machines.biomass;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Biomass Generator block. Ported from the stable Forge BiomassGeneratorBlock.
public class BiomassGeneratorBlock extends MachineBlock {

    public BiomassGeneratorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.BIOMASS_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
