package io.moonman.emergingtechnology.machines.generators.blocks;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;
import io.moonman.emergingtechnology.machines.generators.PiezoelectricBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Piezoelectric generator block: produces energy when stepped on.
// Ported from the stable PiezoelectricBlock.
public class PiezoelectricBlock extends MachineBlock {

    public PiezoelectricBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.PIEZOELECTRIC_BLOCK_ENTITY_FACTORY, pos, state);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide() && entity instanceof LivingEntity) {
            if (level.getBlockEntity(pos) instanceof PiezoelectricBlockEntity tile) {
                tile.walkedOn();
            }
        }
        super.stepOn(level, pos, state, entity);
    }
}
