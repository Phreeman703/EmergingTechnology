package io.moonman.emergingtechnology.machines.injector;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Nutrient Injector block. Ported from the stable Forge InjectorBlock.
public class InjectorBlock extends MachineBlock {

    public InjectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.INJECTOR_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
