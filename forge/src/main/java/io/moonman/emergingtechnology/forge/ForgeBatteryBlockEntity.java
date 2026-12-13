package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.machines.battery.BatteryBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

// Forge-side battery: the energy capability is side-aware — input sides
// expose the consumer view (accept only), output sides the generator view
// (provide only), exactly like the stable BatteryTile.getCapability.
public final class ForgeBatteryBlockEntity extends BatteryBlockEntity {

    public ForgeBatteryBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContentAccess.batteryType(), pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ENERGY) {
            return LazyOptional.of(() -> ForgeAdapters.energyStorage(energyCapabilityView(side))).cast();
        }
        return super.getCapability(cap, side);
    }
}
