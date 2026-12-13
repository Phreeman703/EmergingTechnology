package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.machines.generators.SolarBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

// Forge-side solar generator: the common block entity plus the classic Forge
// energy capability override (extract-only generator view).
public final class ForgeSolarBlockEntity extends SolarBlockEntity {
    private final LazyOptional<IEnergyStorage> energyCap =
        LazyOptional.of(() -> ForgeAdapters.energyStorage(energyCapabilityView()));

    public ForgeSolarBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContentAccess.solarType(), pos, state, MachineContentAccess.solarCapacity());
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ENERGY) {
            return energyCap.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCap.invalidate();
    }
}
