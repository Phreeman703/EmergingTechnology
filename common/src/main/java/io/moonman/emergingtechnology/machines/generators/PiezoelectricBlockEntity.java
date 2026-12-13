package io.moonman.emergingtechnology.machines.generators;

import io.moonman.emergingtechnology.config.MachineConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

// Piezoelectric generator: generates energy when an entity walks over it,
// with a config cooldown between steps. Ported from the stable
// PiezoelectricTile (the cooldown decreases and the network push happen
// every tick, like the stable tick() override).
public class PiezoelectricBlockEntity extends GeneratorBlockEntity {

    private int cooldown = 0;

    public PiezoelectricBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity) {
        super(type, pos, state, capacity);
    }

    @Override
    public void generate() {
        if (this.cooldown > 0) {
            this.cooldown--;
        }
    }

    public void walkedOn() {
        if (this.cooldown == 0) {
            this.energy.receive(
                MachineConfig.piezoelectricEnergyGenerated(), false);
            this.cooldown = MachineConfig.piezoelectricStepCooldown();
        }
    }

    public int getCooldown() {
        return this.cooldown;
    }
}
