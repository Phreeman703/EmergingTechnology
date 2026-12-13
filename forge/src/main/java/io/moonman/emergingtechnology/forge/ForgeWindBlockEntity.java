package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.machines.generators.WindBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

// Forge-side wind generator (extract-only generator view).
public final class ForgeWindBlockEntity extends WindBlockEntity {
    private final LazyOptional<IEnergyStorage> energyCap =
        LazyOptional.of(() -> ForgeAdapters.energyStorage(energyCapabilityView()));

    public ForgeWindBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContentAccess.windType(), pos, state, MachineContentAccess.windCapacity());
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
