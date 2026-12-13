package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.machines.aquaponic.AquaponicBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

// Forge-side Aquaponic Controller: the common block entity plus the classic
// Forge capability overrides (fish slots through the automation view; energy
// through the consumer view; water fills tank 0, the produced nutrient drains
// from tank 1).
public final class ForgeAquaponicBlockEntity extends AquaponicBlockEntity {
    private final LazyOptional<IItemHandler> itemCap =
        LazyOptional.of(() -> ForgeAdapters.automationItemHandler(inventory()));
    private final LazyOptional<IEnergyStorage> energyCap =
        LazyOptional.of(() -> ForgeAdapters.energyStorage(energyCapabilityView()));
    private final LazyOptional<IFluidHandler> fluidCap =
        LazyOptional.of(() -> ForgeAdapters.tankHandler(fluidTanks(), externalFillTankIndex(), externalDrainTankIndex()));

    public ForgeAquaponicBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.AQUAPONIC_BLOCK_ENTITY_TYPE, pos, state);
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
