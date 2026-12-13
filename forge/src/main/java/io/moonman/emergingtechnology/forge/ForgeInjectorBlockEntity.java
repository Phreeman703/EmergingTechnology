package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

// Forge-side injector: the common block entity plus the classic Forge
// capability override. Energy is exposed through the consumer view
// (insert only); fluids use the fill/drain tank policy (water in tank 0,
// nutrient out of tank 1).
public final class ForgeInjectorBlockEntity extends InjectorBlockEntity {
    private final LazyOptional<IItemHandler> itemCap =
        LazyOptional.of(() -> ForgeAdapters.automationItemHandler(inventory()));
    private final LazyOptional<IEnergyStorage> energyCap =
        LazyOptional.of(() -> ForgeAdapters.energyStorage(energyCapabilityView()));
    private final LazyOptional<IFluidHandler> fluidCap =
        LazyOptional.of(() -> ForgeAdapters.tankHandler(fluidTanks(), externalFillTankIndex(), externalDrainTankIndex()));

    public ForgeInjectorBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return itemCap.cast();
        }
        if (cap == ForgeCapabilities.ENERGY) {
            return energyCap.cast();
        }
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            return fluidCap.cast();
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
