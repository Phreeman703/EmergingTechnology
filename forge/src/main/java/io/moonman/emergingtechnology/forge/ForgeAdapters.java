package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.IItemHandler;

// Wraps the common handlers into the Forge capability interfaces.
public final class ForgeAdapters {
    public static IItemHandler itemHandler(MachineItemStackHandler handler) {
        return new ItemHandlerAdapter(handler, false);
    }

    // Automation view: inserts follow the slot rules, extraction only from the
    // extract-only output slots (stable AutomationItemStackHandler).
    public static IItemHandler automationItemHandler(MachineItemStackHandler handler) {
        return new ItemHandlerAdapter(handler, true);
    }

    public static IEnergyStorage energyStorage(EnergyView view) {
        return new EnergyAdapter(view);
    }

    public static IFluidHandler fluidHandler(MachineFluidTank tank) {
        return new FluidAdapter(tank);
    }

    // Machine tanks with an external fill/drain policy (fill tank + drain
    // tank), ported from the stable InputOutputFluidStorageHandler behaviour.
    public static IFluidHandler tankHandler(MachineFluidTank[] tanks, int fillIndex, int drainIndex) {
        return new TanksFluidHandler(tanks, fillIndex, drainIndex);
    }

    record ItemHandlerAdapter(MachineItemStackHandler handler, boolean automation) implements IItemHandler {
        @Override
        public int getSlots() {
            return handler().getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return handler().getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return handler().insert(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return automation()
                ? handler().extractForAutomation(slot, amount, simulate)
                : handler().extract(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return handler().getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return handler().isItemValid(slot, stack);
        }
    }

    record EnergyAdapter(EnergyView view) implements IEnergyStorage {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return view().receive(maxReceive, simulate);
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return view().extract(maxExtract, simulate);
        }

        @Override
        public int getEnergyStored() {
            return view().getStored();
        }

        @Override
        public int getMaxEnergyStored() {
            return view().getCapacity();
        }

        @Override
        public boolean canExtract() {
            return view().canExtract();
        }

        @Override
        public boolean canReceive() {
            return view().canReceive();
        }
    }

    record FluidAdapter(MachineFluidTank tank) implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tankSlot) {
            if (tankSlot != 0 || tank().isEmpty()) {
                return FluidStack.EMPTY;
            }
            return new FluidStack(fluid(), tank().getStoredMb());
        }

        @Override
        public int getTankCapacity(int tankSlot) {
            return tank().getCapacityMb();
        }

        @Override
        public boolean isFluidValid(int tankSlot, FluidStack stack) {
            return tank().acceptsFluid(identifier(stack.getFluid()));
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return tank().fill(identifier(resource.getFluid()), resource.getAmount(), action.simulate());
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (!tank().isEmpty() && !resource.getFluid().equals(fluid())) {
                return FluidStack.EMPTY;
            }
            return drain(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0 || tank().isEmpty() || tank().getFluidId() == null) {
                return FluidStack.EMPTY;
            }
            // Capture the fluid before the common tank changes: a full drain
            // clears the stored fluid id, and the result must still report it.
            Fluid fluid = fluid();
            int taken = tank().drain(maxDrain, action.simulate());
            if (taken <= 0) {
                return FluidStack.EMPTY;
            }
            return new FluidStack(fluid, taken);
        }

        private Fluid fluid() {
            return BuiltInRegistries.FLUID.getValueOrThrow(
                ResourceKey.create(Registries.FLUID, tank().getFluidId()));
        }

        private static Identifier identifier(Fluid fluid) {
            return BuiltInRegistries.FLUID.getKey(fluid);
        }
    }

    private ForgeAdapters() {
    }
}
