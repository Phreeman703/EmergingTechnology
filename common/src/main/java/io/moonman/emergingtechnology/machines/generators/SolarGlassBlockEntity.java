package io.moonman.emergingtechnology.machines.generators;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

// Passive solar glass: generates energy while sunlight reaches its face.
// Ported from the stable SolarGlassTile. (The stable port defines the
// pushEnergyDown config but never reads it — generation flows through the
// common network like every other generator.)
public class SolarGlassBlockEntity extends GeneratorBlockEntity {

    public SolarGlassBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity) {
        super(type, pos, state, capacity);
    }

    @Override
    public void generate() {
        if (level == null) {
            return;
        }
        if (canReceiveSunlight()) {
            int generated = MachineConfig.solarGlassEnergyGenerated();
            if (level.isThundering() || level.isRaining()) {
                generated = Math.round(generated / 2f);
            }
            this.energy.receive(generated, false);
        }
    }

    private boolean canReceiveSunlight() {
        Direction facing = getBlockState().getValue(MachineBlock.FACING);
        BlockPos first = getBlockPos().relative(facing);
        BlockPos second = getBlockPos().relative(facing, 2);
        return (level.canSeeSky(first) || level.canSeeSky(second)) && level.isBrightOutside();
    }
}
