package io.moonman.emergingtechnology.content;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.injector.NutrientConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class AdapterProbeBlockEntity extends BlockEntity implements NutrientConsumer {
    public static final int ENERGY_CAPACITY = 1_000_000;
    public static final int ENERGY_MAX_TRANSFER = 100_000;
    public static final int TANK_CAPACITY_MB = 4_000;

    private final MachineItemStackHandler items = new MachineItemStackHandler(2);
    private final MachineEnergyStorage energy = new MachineEnergyStorage(ENERGY_CAPACITY, ENERGY_MAX_TRANSFER, ENERGY_MAX_TRANSFER);
    private final MachineFluidTank tank = new MachineFluidTank(TANK_CAPACITY_MB);

    public AdapterProbeBlockEntity(BlockPos pos, BlockState state) {
        super(AdapterProbeContent.ADAPTER_PROBE_BLOCK_ENTITY_TYPE, pos, state);
        // Slot 1 is the output slot: extraction only, insertion rejected.
        items.setExtractOnly(1);
    }

    public void postConstruct() {
        items.setOnChange(this::setChanged);
        energy.setOnChange(stored -> setChanged());
        tank.setOnChange(storedMb -> setChanged());
    }

    public MachineItemStackHandler getItems() {
        return items;
    }

    public MachineEnergyStorage getEnergy() {
        return energy;
    }

    public MachineFluidTank getTank() {
        return tank;
    }

    // NutrientConsumer: stands in for a foreign fluid consumer in the machine
    // tests (the grow beds arrive with their own machines). The tank accepts
    // any fluid, so pushed nutrient lands in it like in a real bed.
    @Override
    public int fillNutrient(int amountMb) {
        return tank.fill(ModFluidIds.NUTRIENT, amountMb, false);
    }

    // Standard block entity lifecycle: the world save/load path calls these,
    // so the real persistence route is exercised by the gametests.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        // Slot-indexed entries; empty slots are skipped — air stacks would
        // fail value serialization (count range + item checks).
        ValueOutput.ValueOutputList savedItems = output.childrenList(NbtKeys.KEY_ITEMS);
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            ValueOutput entry = savedItems.addChild();
            entry.putInt(NbtKeys.KEY_SLOT, i);
            entry.store(NbtKeys.KEY_STACK, ItemStack.CODEC, stack);
        }
        output.putInt(NbtKeys.KEY_ENERGY, energy.getStored());
        output.putString(NbtKeys.KEY_FLUID_ID, tank.getFluidId() == null ? "" : tank.getFluidId().toString());
        output.putInt(NbtKeys.KEY_FLUID_AMOUNT, tank.getStoredMb());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int i = 0; i < items.getSlots(); i++) {
            items.setItem(i, ItemStack.EMPTY);
        }
        for (ValueInput entry : input.childrenListOrEmpty(NbtKeys.KEY_ITEMS)) {
            int slot = entry.getIntOr(NbtKeys.KEY_SLOT, -1);
            if (slot < 0 || slot >= items.getSlots()) {
                continue;
            }
            ItemStack stack = entry.read(NbtKeys.KEY_STACK, ItemStack.CODEC).orElse(ItemStack.EMPTY);
            if (!stack.isEmpty()) {
                items.setItem(slot, stack);
            }
        }
        energy.setStored(input.getIntOr(NbtKeys.KEY_ENERGY, 0));
        String fluidId = input.getStringOr(NbtKeys.KEY_FLUID_ID, "");
        int fluidAmount = input.getIntOr(NbtKeys.KEY_FLUID_AMOUNT, 0);
        if (!tank.isEmpty()) {
            tank.drain(tank.getStoredMb(), false);
        }
        if (!fluidId.isEmpty() && fluidAmount > 0) {
            tank.fill(Identifier.parse(fluidId), fluidAmount, false);
        }
    }
}
