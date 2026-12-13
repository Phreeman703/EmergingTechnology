package io.moonman.emergingtechnology.machines;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.helpers.machines.OptimiserPacket;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.recipes.MachineRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jspecify.annotations.Nullable;

// Base for the energy-consuming processing machines with a 2-slot inventory
// (input + extract-only output) and an Optimiser boost packet: Shredder and
// Processor. Ported from the stable ProcessorTileBase; the flow is kept 1:1:
// checks -> resource drain -> progress++ -> complete (output insert, input
// consume, progress reset).
public abstract class ProcessorMachineBlockEntity extends MachineBlockEntity implements IOptimisable {

    protected final MachineEnergyStorage energy;
    protected final MachineItemStackHandler items;
    private final OptimiserPacket packet = new OptimiserPacket();
    protected int progress;

    protected ProcessorMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity) {
        super(type, pos, state);
        this.energy = new MachineEnergyStorage(capacity, capacity, capacity);
        this.items = new MachineItemStackHandler(2);
    }

    @Override
    public void postConstruct() {
        this.energy.setOnChange(stored -> setChanged());
        this.items.setOnChange(this::setChanged);
    }

    protected void setProgress(int value) {
        this.progress = value;
    }

    // Slot rules (stable isItemValid): slot 1 is the extract-only output;
    // slot 0 accepts only the machine's recipe inputs.
    protected abstract boolean isValidInput(ItemStack stack);

    protected abstract int baseEnergyUsage();

    protected abstract int baseTimeTaken();

    // Processor override: extra per-tick resource (water) gate/drain.
    protected boolean consumeExtraResources() {
        return true;
    }

    protected abstract @Nullable MachineRecipe recipeFor(ItemStack input);

    @Override
    public MachineItemStackHandler inventory() {
        return items;
    }

    @Override
    public MachineEnergyStorage energyStorage() {
        return energy;
    }

    @Override
    public EnergyView energyCapabilityView() {
        return energy.consumerView();
    }

    @Override
    public int receiveNetworkedEnergy(int amount) {
        return energy.receive(amount, false);
    }

    @Override
    public OptimiserPacket getPacket() {
        return packet;
    }

    @Override
    public void cycle() {
        doProcessing();
        packet.reset();
    }

    protected void doProcessing() {
        ItemStack input = getInputStack();
        if (input.isEmpty()) {
            progress = 0;
            return;
        }
        MachineRecipe recipe = recipeFor(input);
        if (recipe == null) {
            progress = 0;
            return;
        }
        ItemStack planned = recipe.getOutput();
        ItemStack output = getOutputStack();
        if (!output.isEmpty() && !ItemStack.isSameItemSameComponents(output, planned)) {
            return;
        }
        if (!output.isEmpty() && output.getCount() + planned.getCount() > output.getMaxStackSize()) {
            return;
        }
        int energyUse = packet.calculateEnergyUse(baseEnergyUsage());
        if (energy.getStored() < energyUse) {
            return;
        }
        if (!consumeExtraResources()) {
            return;
        }
        energy.extract(energyUse, false);
        if (progress < packet.calculateProgress(baseTimeTaken())) {
            progress++;
            setChanged();
            return;
        }
        items.insertInternal(1, planned.copy(), false);
        items.extract(0, Math.max(1, recipe.getInput().getCount()), false);
        progress = 0;
    }

    public ItemStack getInputStack() {
        return items.getStackInSlot(0);
    }

    public ItemStack getOutputStack() {
        return items.getStackInSlot(1);
    }

    public int getEnergy() {
        return energy.getStored();
    }

    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> energy.getStored();
            case FIELD_MAX_ENERGY -> energy.getCapacity();
            case FIELD_PROGRESS -> progress;
            case FIELD_MAX_PROGRESS -> maxProgress();
            default -> 0;
        };
    }

    protected int maxProgress() {
        return packet.calculateProgress(baseTimeTaken());
    }

    public int getProgress() {
        return progress;
    }

    // Stable save shape: Inventory (vanilla ContainerHelper), GuiEnergy,
    // GuiProgress, EnergyHandler {Energy, Capacity, MaxReceive, MaxExtract}.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        MachineBlockEntity.saveInventoryItems(output, items);
        output.putInt(NbtKeys.KEY_GUI_ENERGY, energy.getStored());
        output.putInt(NbtKeys.KEY_GUI_PROGRESS, progress);
        CompoundTag energyTag = new CompoundTag();
        energyTag.putInt(NbtKeys.KEY_ENERGY, energy.getStored());
        energyTag.putInt(NbtKeys.KEY_CAPACITY, energy.getCapacity());
        energyTag.putInt(NbtKeys.KEY_MAX_RECEIVE, energy.getMaxReceive());
        energyTag.putInt(NbtKeys.KEY_MAX_EXTRACT, energy.getMaxExtract());
        output.store(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC, energyTag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        MachineBlockEntity.loadInventoryItems(input, items);
        progress = input.getIntOr(NbtKeys.KEY_GUI_PROGRESS, 0);
        var energyTag = input.read(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC);
        if (energyTag.isPresent()) {
            energy.setStored(energyTag.get().getIntOr(NbtKeys.KEY_ENERGY, 0));
        }
    }
}
