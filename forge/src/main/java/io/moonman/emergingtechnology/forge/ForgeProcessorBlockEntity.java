package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.machines.processor.ProcessorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

// Forge-side Processor: the common block entity plus the classic Forge
// capability override (items through the automation view; energy through
// the consumer view; fluids through the fill/drain tank policy).
public final class ForgeProcessorBlockEntity extends ProcessorBlockEntity {
    private final LazyOptional<IItemHandler> itemCap =
        LazyOptional.of(() -> ForgeAdapters.automationItemHandler(inventory()));
    private final LazyOptional<IEnergyStorage> energyCap =
        LazyOptional.of(() -> ForgeAdapters.energyStorage(energyCapabilityView()));
    private final LazyOptional<IFluidHandler> fluidCap =
        LazyOptional.of(() -> ForgeAdapters.tankHandler(fluidTanks(), externalFillTankIndex(), externalDrainTankIndex()));

    public ForgeProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return itemCap.cast();
        }
        if (cap == ForgeCapabilities.ENERGY) {
            // Machines without an energy buffer (cooker/collector) expose NO
            // energy capability: a null-view adapter would NPE foreign mods.
            return energyCapabilityView() == null ? LazyOptional.empty() : energyCap.cast();
        }
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            // Machines without tanks expose NO fluid capability.
            return fluidTanks().length == 0 ? LazyOptional.empty() : fluidCap.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemCap.invalidate();
        energyCap.invalidate();
        fluidCap.invalidate();
    }
}
