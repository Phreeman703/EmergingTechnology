package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.machines.fabricator.FabricatorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;

// Forge-side Fabricator (batch 4): the common block entity plus the classic
// Forge capability overrides (items through the automation view; energy
// through the consumer view; no fluid tanks).
public final class ForgeFabricatorBlockEntity extends FabricatorBlockEntity {
    private final LazyOptional<IItemHandler> itemCap =
        LazyOptional.of(() -> ForgeAdapters.automationItemHandler(inventory()));
    private final LazyOptional<IEnergyStorage> energyCap =
        LazyOptional.of(() -> ForgeAdapters.energyStorage(energyCapabilityView()));

    public ForgeFabricatorBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return itemCap.cast();
        }
        if (cap == ForgeCapabilities.ENERGY) {
            return energyCapabilityView() == null ? LazyOptional.empty() : energyCap.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemCap.invalidate();
        energyCap.invalidate();
    }
}
