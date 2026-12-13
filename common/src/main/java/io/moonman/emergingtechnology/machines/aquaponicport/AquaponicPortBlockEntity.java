package io.moonman.emergingtechnology.machines.aquaponicport;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.ForeignFluidPusher;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponic.AquaponicBlockEntity;
import io.moonman.emergingtechnology.machines.injector.NutrientConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Aquaponic Port: sits in the multiblock base, exposes the controller's
 * capabilities to automation and pushes nutrient fluid to adjacent consumers.
 * Ported from the 1.12.2 original (OpenComputers dropped).
 */
public class AquaponicPortBlockEntity extends MachineBlockEntity {

    private AquaponicBlockEntity controller;

    public AquaponicPortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // Platform factory signature (BlockPos, BlockState); the shared type is
    // assigned by the platform registration before any block entity exists.
    public AquaponicPortBlockEntity(BlockPos pos, BlockState state) {
        this(MachineContent.AQUAPONIC_PORT_BLOCK_ENTITY_TYPE, pos, state);
    }

    @Override
    public void cycle() {
        pushToFluidConsumers();
    }

    private void pushToFluidConsumers() {

        if (!isControllerValid())
            return;

        for (Direction facing : Direction.values()) {

            if (controller.getNutrientFluid() < MachineConfig.aquaponicFluidTransferRate()) {
                return;
            }

            var neighbour = level.getBlockEntity(getBlockPos().relative(facing));

            if (neighbour == null) {
                continue;
            }

            if (neighbour instanceof AquaponicPortBlockEntity) {
                continue;
            }

            int amount = Math.min(MachineConfig.aquaponicFluidTransferRate(), controller.getNutrientFluid());

            // In-mod nutrient consumers (injector chaining, the adapter
            // probe): direct machine-to-machine fill.
            if (neighbour instanceof NutrientConsumer consumer) {
                int filled = consumer.fillNutrient(amount);
                controller.getNutrientFluidHandler().drain(filled, false);
                continue;
            }

            // Every other neighbour with a fluid handler — grow beds (their
            // water tank accepts nutrient), external pipes, foreign tanks —
            // through the platform capability hook, like the stable fill of
            // any adjacent IFluidHandler.
            int filled = ForeignFluidPusher.push(level, getBlockPos().relative(facing), facing.getOpposite(), amount);
            if (filled > 0) {
                controller.getNutrientFluidHandler().drain(filled, false);
            }
        }
    }

    public void setController(AquaponicBlockEntity controller) {
        this.controller = controller;
    }

    // Platform subclass hook for the capability forwarding (Forge/NeoForge
    // port caps expose the controller's views while the multiblock is valid).
    public AquaponicBlockEntity controllerForCaps() {
        return this.controller;
    }

    private boolean isControllerValid() {
        return this.controller != null && !this.controller.isRemoved() && this.controller.getIsMultiblock();
    }

    // --- Machine-to-machine forwarding (common-side direct paths). External
    // automation goes through the platform caps (controllerForCaps above), but
    // in-mod machines (Water Filler, the energy network walk) talk to a
    // neighbouring MachineBlockEntity DIRECTLY through these methods — without
    // the overrides a filler next to the port found no tanks and the energy
    // walk accepted 0, while the stable port forwards both through its
    // capability. inventory() deliberately stays null: forwarding it would
    // make the base preRemoveSideEffects drop the controller's items when the
    // port breaks (the beta.84 dup), and no in-mod machine pushes items.

    private AquaponicBlockEntity linkedController() {
        return isControllerValid() ? this.controller : null;
    }

    @Override
    public MachineFluidTank[] fluidTanks() {
        AquaponicBlockEntity linked = linkedController();
        return linked != null ? linked.fluidTanks() : new MachineFluidTank[0];
    }

    @Override
    public int externalFillTankIndex() {
        AquaponicBlockEntity linked = linkedController();
        return linked != null ? linked.externalFillTankIndex() : -1;
    }

    @Override
    public int externalDrainTankIndex() {
        AquaponicBlockEntity linked = linkedController();
        return linked != null ? linked.externalDrainTankIndex() : -1;
    }

    @Override
    public boolean isEnergyGenerator() {
        AquaponicBlockEntity linked = linkedController();
        return linked != null && linked.isEnergyGenerator();
    }

    @Override
    public int receiveNetworkedEnergy(int amount) {
        AquaponicBlockEntity linked = linkedController();
        return linked != null ? linked.receiveNetworkedEnergy(amount) : 0;
    }

    @Override
    public MachineEnergyStorage energyStorage() {
        AquaponicBlockEntity linked = linkedController();
        return linked != null ? linked.energyStorage() : null;
    }

    @Override
    public EnergyView energyCapabilityView() {
        AquaponicBlockEntity linked = linkedController();
        return linked != null ? linked.energyCapabilityView() : null;
    }

    @Override
    public EnergyView energyCapabilityView(
        Direction side) {
        AquaponicBlockEntity linked = linkedController();
        return linked != null ? linked.energyCapabilityView(side) : null;
    }
}
