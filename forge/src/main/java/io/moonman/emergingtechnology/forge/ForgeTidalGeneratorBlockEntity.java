package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.machines.generators.TidalGeneratorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

// Forge-side tidal generator (extract-only generator view).
public final class ForgeTidalGeneratorBlockEntity extends TidalGeneratorBlockEntity {
    private final LazyOptional<IEnergyStorage> energyCap =
        LazyOptional.of(() -> ForgeAdapters.energyStorage(energyCapabilityView()));

    public ForgeTidalGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContentAccess.tidalType(), pos, state, MachineContentAccess.tidalCapacity());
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
