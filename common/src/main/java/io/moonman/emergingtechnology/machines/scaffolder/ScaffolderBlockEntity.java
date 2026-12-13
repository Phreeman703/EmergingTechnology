package io.moonman.emergingtechnology.machines.scaffolder;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.helpers.machines.OptimiserPacket;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.IOptimisable;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.recipes.ScaffolderRecipes;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Tissue Scaffolder: combines a Plastic Tissue Scaffold with a tissue sample
 * to grow the tissue's synthetic product. The sample never wears out — only
 * the scaffold is consumed (1:1 with the stable ScaffolderTile flow).
 * Ported from the 1.12.2 original (OpenComputers dropped).
 */
public class ScaffolderBlockEntity extends MachineBlockEntity implements IOptimisable {

    private final MachineEnergyStorage energy;
    private final MachineItemStackHandler items;
    private final OptimiserPacket packet = new OptimiserPacket();
    private int progress;

    public ScaffolderBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.energy = new MachineEnergyStorage(MachineContent.SCAFFOLDER_ENERGY_CAPACITY,
            MachineContent.SCAFFOLDER_ENERGY_CAPACITY, MachineContent.SCAFFOLDER_ENERGY_CAPACITY);
        this.items = new MachineItemStackHandler(3);
        // Stable isItemValid: slot 0 accepts the scaffold, slot 2 the tissue
        // sample (limit 1); slot 1 is the extract-only output.
        this.items.setValidator(0, ScaffolderRecipes::isItemStackValidScaffold);
        this.items.setValidator(2, ScaffolderRecipes::isValidInput);
        this.items.setSlotLimit(2, 1);
        this.items.setExtractOnly(1);
    }

    @Override
    public void postConstruct() {
        this.energy.setOnChange(stored -> setChanged());
        this.items.setOnChange(this::setChanged);
    }

    // Platform factory signature (BlockPos, BlockState); the shared type is
    // assigned by the platform registration before any block entity exists.
    public ScaffolderBlockEntity(BlockPos pos, BlockState state) {
        this(MachineContent.SCAFFOLDER_BLOCK_ENTITY_TYPE, pos, state);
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

    public void doProcessing() {

        ItemStack scaffoldStack = getScaffoldStack();
        ItemStack sampleStack = getSampleStack();

        // Nothing in input stacks
        if (scaffoldStack.isEmpty() || sampleStack.isEmpty()) {
            setProgress(0);
            return;
        }

        // Can't scaffold this item
        if (!ScaffolderRecipes.isItemStackValidScaffold(scaffoldStack)
            || !ScaffolderRecipes.isValidInput(sampleStack)) {
            setProgress(0);
            return;
        }

        ItemStack outputStack = getOutputStack();
        ItemStack plannedStack = ScaffolderRecipes.getOutputByItemStack(sampleStack);

        if (plannedStack.isEmpty()) {
            return;
        }

        // Output stack is full
        if (!outputStack.isEmpty() && outputStack.getCount() == outputStack.getMaxStackSize()) {
            return;
        }

        // Output stack incompatible/non-empty
        if (!ItemStack.isSameItemSameComponents(outputStack, plannedStack) && !outputStack.isEmpty()) {
            return;
        }

        // Not enough energy
        if (getEnergy() < packet.calculateEnergyUse(MachineConfig.scaffolderEnergyUsage())) {
            return;
        }

        energy.extract(packet.calculateEnergyUse(MachineConfig.scaffolderEnergyUsage()), false);

        // Not enough operations performed
        if (progress < packet.calculateProgress(MachineConfig.scaffolderBaseTimeTaken())) {
            setProgress(progress + 1);
            setChanged();
            return;
        }

        items.insertInternal(1, plannedStack.copy(), false);
        items.extract(0, 1, false);

        setProgress(0);
    }

    protected void setProgress(int value) {
        this.progress = value;
    }

    public ItemStack getScaffoldStack() {
        return items.getStackInSlot(0);
    }

    public ItemStack getSampleStack() {
        return items.getStackInSlot(2);
    }

    public ItemStack getOutputStack() {
        return items.getStackInSlot(1);
    }

    public int getMaxProgress() {
        return packet.calculateProgress(MachineConfig.scaffolderBaseTimeTaken());
    }

    // Stable ScaffolderContainer layout: scaffold in (17,35), output (80,35),
    // tissue sample in (80,72).
    @Override
    public int[][] slotLayout() {
        return new int[][] {{0, 17, 35}, {1, 80, 35}, {2, 80, 72}};
    }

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

    public int getEnergy() {
        return energy.getStored();
    }

    public int getProgress() {
        return progress;
    }

    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> getEnergy();
            case FIELD_MAX_ENERGY -> energy.getCapacity();
            case FIELD_PROGRESS -> progress;
            case FIELD_MAX_PROGRESS -> getMaxProgress();
            default -> 0;
        };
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

    // MARKER_BODY
}
