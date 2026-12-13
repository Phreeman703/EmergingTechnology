package io.moonman.emergingtechnology.machines.generators;

import io.moonman.emergingtechnology.config.MachineConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

// Solar generator: produces energy while it can see the sky during daytime.
// Half output while raining/thundering. Ported from the stable SolarTile.
// canSeeSky checks the CELL ABOVE the panel — on 26.2 the panel's own cell is
// closed by the heightmap.
public class SolarBlockEntity extends GeneratorBlockEntity {

    public SolarBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity) {
        super(type, pos, state, capacity);
    }

    @Override
    public void generate() {
        if (level == null) {
            return;
        }
        if (level.canSeeSky(getBlockPos().above()) && level.isBrightOutside()) {
            int generated = MachineConfig.solarEnergyGenerated();
            if (level.isThundering() || level.isRaining()) {
                generated = Math.round(generated / 2f);
            }
            this.energy.receive(generated, false);
        }
    }
}
