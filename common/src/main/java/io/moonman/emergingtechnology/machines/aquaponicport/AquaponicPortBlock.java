package io.moonman.emergingtechnology.machines.aquaponicport;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Aquaponic Port block (sits in the multiblock base).
 * Ported from the 1.12.2 original: NO GUI by design (the 1.12 port had no
 * container either — it is a passive access point into the controller).
 */
public class AquaponicPortBlock extends MachineBlock {

    public AquaponicPortBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.AQUAPONIC_PORT_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
