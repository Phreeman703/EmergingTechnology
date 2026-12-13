package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.machines.aquaponic.AquaponicBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponicport.AquaponicPortBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

// Forge-side Aquaponic Port: a passive access point into the controller
// (1:1 with the stable AquaponicPortTile.getCapability forwarding) — the
// caps expose the CONTROLLER's tanks/energy/slots while the port is linked
// to a valid multiblock.
public final class ForgeAquaponicPortBlockEntity extends AquaponicPortBlockEntity {

    public ForgeAquaponicPortBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.AQUAPONIC_PORT_BLOCK_ENTITY_TYPE, pos, state);
    }

    // The controller reference is set by the multiblock scan (AquaponicHelper);
    // before the first scan the linked controller is null and the caps stay
    // empty, exactly like the stable port.
    private AquaponicBlockEntity linkedController() {
        AquaponicBlockEntity controller =
            controllerForCaps();
        return controller != null && controller.getIsMultiblock() ? controller : null;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        AquaponicBlockEntity controller = linkedController();
        if (controller == null) {
            return super.getCapability(cap, side);
        }
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return LazyOptional.of(() -> ForgeAdapters.automationItemHandler(controller.inventory())).cast();
        }
        if (cap == ForgeCapabilities.ENERGY) {
            return LazyOptional.of(() -> ForgeAdapters.energyStorage(controller.energyCapabilityView())).cast();
        }
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            return LazyOptional.of(() -> ForgeAdapters.tankHandler(controller.fluidTanks(),
                controller.externalFillTankIndex(), controller.externalDrainTankIndex())).cast();
        }
        return super.getCapability(cap, side);
    }
}
