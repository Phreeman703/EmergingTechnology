package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.machines.generators.PiezoelectricBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

// Forge-side piezoelectric generator (extract-only generator view).
public final class ForgePiezoelectricBlockEntity extends PiezoelectricBlockEntity {
    private final LazyOptional<IEnergyStorage> energyCap =
        LazyOptional.of(() -> ForgeAdapters.energyStorage(energyCapabilityView()));

    public ForgePiezoelectricBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContentAccess.piezoelectricType(), pos, state, MachineContentAccess.piezoelectricCapacity());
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
