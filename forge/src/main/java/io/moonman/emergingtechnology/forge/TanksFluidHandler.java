package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.fluid.MachineFluidTank;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.material.Fluid;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

// Forge IFluidHandler over machine tanks with an external fill/drain policy:
// filling goes to the fill tank, extraction from the drain tank. Ported from
// the stable InputOutputFluidStorageHandler behaviour.
public final class TanksFluidHandler implements IFluidHandler {
    private final MachineFluidTank[] tanks;
    private final int fillIndex;
    private final int drainIndex;

    public TanksFluidHandler(MachineFluidTank[] tanks, int fillIndex, int drainIndex) {
        this.tanks = tanks;
        this.fillIndex = fillIndex;
        this.drainIndex = drainIndex;
    }

    @Override
    public int getTanks() {
        return tanks.length;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        MachineFluidTank storage = tanks[tank];
        if (storage.isEmpty() || storage.getFluidId() == null) {
            return FluidStack.EMPTY;
        }
        return new FluidStack(fluid(storage.getFluidId()), storage.getStoredMb());
    }

    @Override
    public int getTankCapacity(int tank) {
        return tanks[tank].getCapacityMb();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        if (stack.isEmpty() || tank < 0 || tank >= tanks.length) {
            return false;
        }
        if (fillIndex == MachineFluidTank.SMART_FILL) {
            // beta.108 review fix: in SMART_FILL mode the fluid is valid when
            // ANY tank's filter accepts it (fill() routes to the first
            // accepting tank) — parity with the NeoForge/Fabric adapters.
            // Algae Bioreactor uses this mode (water + CO2 tanks), and an
            // external mod may validate through isFluidValid BEFORE calling
            // fill().
            Identifier fluidId = id(stack.getFluid());
            for (MachineFluidTank candidate : tanks) {
                if (candidate.acceptsFluid(fluidId)) {
                    return true;
                }
            }
            return false;
        }
        return tank == fillIndex && tanks[tank].acceptsFluid(id(stack.getFluid()));
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || resource.getFluid() == null) {
            return 0;
        }
        if (fillIndex == MachineFluidTank.SMART_FILL) {
            // Smart fill: route to the FIRST tank whose filter accepts the
            // fluid (machines with dedicated water/CO2 tanks). Preference to
            // tanks already holding the same fluid keeps partial tanks alive.
            Identifier fluidId = id(resource.getFluid());
            MachineFluidTank target = null;
            for (MachineFluidTank tank : tanks) {
                if (!tank.acceptsFluid(fluidId)) {
                    continue;
                }
                if (fluidId.equals(tank.getFluidId())) {
                    target = tank;
                    break;
                }
                if (target == null) {
                    target = tank;
                }
            }
            if (target == null) {
                return 0;
            }
            return target.fill(fluidId, resource.getAmount(), action.simulate());
        }
        if (fillIndex < 0) {
            return 0;
        }
        MachineFluidTank tank = tanks[fillIndex];
        if (!tank.acceptsFluid(id(resource.getFluid()))) {
            return 0;
        }
        return tank.fill(id(resource.getFluid()), resource.getAmount(), action.simulate());
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        // The request must match the stored fluid: draining "water" must never
        // hand out the nutrient (and vice versa).
        if (resource.isEmpty() || drainIndex < 0 || tanks[drainIndex].isEmpty()
            || tanks[drainIndex].getFluidId() == null) {
            return FluidStack.EMPTY;
        }
        if (!resource.getFluid().equals(fluid(tanks[drainIndex].getFluidId()))) {
            return FluidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (drainIndex < 0 || maxDrain <= 0 || tanks[drainIndex].isEmpty() || tanks[drainIndex].getFluidId() == null) {
            return FluidStack.EMPTY;
        }
        Fluid fluid = fluid(tanks[drainIndex].getFluidId());
        int taken = tanks[drainIndex].drain(maxDrain, action.simulate());
        if (taken <= 0) {
            return FluidStack.EMPTY;
        }
        return new FluidStack(fluid, taken);
    }

    private static Fluid fluid(Identifier fluidId) {
        return BuiltInRegistries.FLUID.getValueOrThrow(
            ResourceKey.create(Registries.FLUID, fluidId));
    }

    private static Identifier id(Fluid fluid) {
        return BuiltInRegistries.FLUID.getKey(fluid);
    }
}
