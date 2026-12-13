package io.moonman.emergingtechnology.machines.biomass;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.EnergyNetwork;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.recipes.BiomassRecipes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// Biomass Generator: burns a biomass item (config ticks each), produces the
// configured energy per tick and outputs biochar, then pushes energy into the
// generator network. Ported from the stable Forge BiomassGeneratorTile.
public class BiomassGeneratorBlockEntity extends MachineBlockEntity {
    private final MachineItemStackHandler items = new MachineItemStackHandler(2);
    private final MachineEnergyStorage energy = new MachineEnergyStorage(
        MachineContent.BIOMASS_ENERGY_CAPACITY,
        MachineContent.BIOMASS_ENERGY_CAPACITY,
        MachineContent.BIOMASS_ENERGY_CAPACITY);
    private int progress;

    // The Scrubber's pollution scan reads the running state (1:1 with the
    // stable BiomassGeneratorTile.getProgress used by ScrubberHelper).
    public int getProgress() {
        return progress;
    }
    private String usedInputStackId = "";

    public BiomassGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.BIOMASS_BLOCK_ENTITY_TYPE, pos, state);
        items.setValidator(0, BiomassRecipes::isValidInput);
        items.setExtractOnly(1);
        // Chunk-dirty flags on every storage mutation: a quit right after an
        // extraction must not leave the old state on disk.
    }

    @Override
    public void postConstruct() {
        items.setOnChange(this::setChanged);
        energy.setOnChange(stored -> setChanged());
    }

    @Override
    public MachineItemStackHandler inventory() {
        return items;
    }

    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> energy.getStored();
            case FIELD_MAX_ENERGY -> energy.getCapacity();
            case FIELD_PROGRESS -> progress;
            case FIELD_MAX_PROGRESS -> MachineConfig.biomassTimeTaken();
            default -> 0;
        };
    }

    @Override
    public MachineEnergyStorage energyStorage() {
        return energy;
    }

    @Override
    public EnergyView energyCapabilityView() {
        // External automation may only extract from a generator.
        return energy.generatorView();
    }

    @Override
    public boolean isEnergyGenerator() {
        return true;
    }

    @Override
    public int receiveNetworkedEnergy(int amount) {
        return energy.receive(amount, false);
    }

    @Override
    public void cycle() {
        doGeneration();
        EnergyNetwork.pushEnergy(level, getBlockPos(), energy);
    }

    private void doGeneration() {
        ItemStack inputStack = getInputStack();

        // Nothing in the input slot: reset the remembered cycle input.
        if (inputStack.isEmpty()) {
            progress = 0;
            usedInputStackId = "";
            return;
        }

        // Start of a cycle: consume one biomass item and remember what it was.
        if (progress == 0 && usedInputStackId.isEmpty()) {
            if (!BiomassRecipes.isValidInput(inputStack)) {
                return;
            }
            usedInputStackId = BuiltInRegistries.ITEM.getKey(inputStack.getItem()).toString();
            items.extract(0, 1, false);
        }

        ItemStack outputStack = getOutputStack();
        ItemStack plannedStack = BiomassRecipes.getPlannedStackById(usedInputStackId);

        if (plannedStack.isEmpty()) {
            return;
        }

        // Output stack is full
        if (outputStack.getCount() == 64) {
            return;
        }

        // Output stack incompatible/non-empty
        if (!outputStack.isEmpty() && !ItemStack.isSameItemSameComponents(outputStack, plannedStack)) {
            return;
        }

        energy.receive(MachineConfig.biomassEnergyGenerated(), false);

        // Not enough operations performed
        if (progress < MachineConfig.biomassTimeTaken()) {
            progress++;
            setChanged();
            return;
        }

        items.insertInternal(1, plannedStack, false);

        progress = 0;
        usedInputStackId = "";
    }

    public ItemStack getInputStack() {
        return items.getStackInSlot(0);
    }

    public ItemStack getOutputStack() {
        return items.getStackInSlot(1);
    }

    // Stable save format, 1:1 with GeneratorTileBase + BiomassGeneratorTile:
    // GuiEnergy and EnergyHandler (from the generator base), then GuiProgress,
    // UsedInputId (when present) and the vanilla ContainerHelper inventory
    // shape under Inventory — worlds from the stable port keep loading.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(NbtKeys.KEY_GUI_ENERGY, energy.getStored());
        CompoundTag energyTag = new CompoundTag();
        energyTag.putInt(NbtKeys.KEY_ENERGY, energy.getStored());
        energyTag.putInt(NbtKeys.KEY_CAPACITY, energy.getCapacity());
        energyTag.putInt(NbtKeys.KEY_MAX_RECEIVE, energy.getMaxReceive());
        energyTag.putInt(NbtKeys.KEY_MAX_EXTRACT, energy.getMaxExtract());
        output.store(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC, energyTag);
        output.putInt(NbtKeys.KEY_GUI_PROGRESS, progress);
        if (!usedInputStackId.isEmpty()) {
            output.putString(NbtKeys.KEY_USED_INPUT_ID, usedInputStackId);
        }
        MachineBlockEntity.saveInventoryItems(output, items);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        var energyTag = input.read(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC);
        if (energyTag.isPresent()) {
            energy.setStored(energyTag.get().getIntOr(NbtKeys.KEY_ENERGY, 0));
        } else {
            // GuiEnergy without the handler compound (partial legacy saves).
            energy.setStored(input.getIntOr(NbtKeys.KEY_GUI_ENERGY, 0));
        }
        progress = input.getIntOr(NbtKeys.KEY_GUI_PROGRESS, 0);
        usedInputStackId = input.getStringOr(NbtKeys.KEY_USED_INPUT_ID, "");
        MachineBlockEntity.loadInventoryItems(input, items);
    }
}
