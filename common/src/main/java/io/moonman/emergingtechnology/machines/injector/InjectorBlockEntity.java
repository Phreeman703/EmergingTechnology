package io.moonman.emergingtechnology.machines.injector;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.ForeignFluidPusher;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.machines.OptimiserPacket;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.IOptimisable;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.recipes.InjectorRecipes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// Nutrient Injector: converts fertilizer into nutrient fluid (and a dirt
// byproduct), pushing the nutrient to adjacent consumers through the
// NutrientConsumer contract or the platform fluid capability. Boostable by a
// nearby Optimiser: the packet divides the water usage, energy usage and
// cycle time (stable InjectorTile implements IOptimisableTile 1:1).
public class InjectorBlockEntity extends MachineBlockEntity implements NutrientConsumer, IOptimisable {

    // 1.12 InjectorTileEntity: optimiser packets arrive from adjacent Optimisers
    private final OptimiserPacket packet = new OptimiserPacket();

    private final MachineItemStackHandler items = new MachineItemStackHandler(2);
    private final MachineFluidTank water = new MachineFluidTank(MachineContent.INJECTOR_FLUID_CAPACITY);
    private final MachineFluidTank nutrient = new MachineFluidTank(MachineContent.INJECTOR_FLUID_CAPACITY);
    private final MachineEnergyStorage energy = new MachineEnergyStorage(
        MachineContent.INJECTOR_ENERGY_CAPACITY,
        MachineContent.INJECTOR_ENERGY_CAPACITY,
        MachineContent.INJECTOR_ENERGY_CAPACITY);
    private int progress;

    public InjectorBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.INJECTOR_BLOCK_ENTITY_TYPE, pos, state);
        items.setValidator(0, InjectorRecipes::isValidInput);
        items.setExtractOnly(1);
        // Chunk-dirty flags on every storage mutation: a quit right after an
        // extraction must not leave the old state on disk.
        // beta.108 review fix: the water tank accepts any water-tagged fluid
        // (stable FluidStorageHandler FluidTags.WATER gate), not lava/gas.
        water.setWaterTag();
    }

    @Override
    public void postConstruct() {
        items.setOnChange(this::setChanged);
        energy.setOnChange(stored -> setChanged());
        water.setOnChange(storedMb -> setChanged());
        nutrient.setOnChange(storedMb -> setChanged());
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
            case FIELD_FLUID -> water.getStoredMb();
            case FIELD_MAX_FLUID -> water.getCapacityMb();
            case FIELD_NUTRIENT -> nutrient.getStoredMb();
            case FIELD_MAX_NUTRIENT -> nutrient.getCapacityMb();
            case FIELD_PROGRESS -> progress;
            // The boosted cycle time, not the base config: the arrow and
            // its tooltip must match the real Optimiser-driven cycle.
            case FIELD_MAX_PROGRESS -> getPacket().calculateProgress(MachineConfig.injectorBaseTimeTaken());
            default -> 0;
        };
    }

    @Override
    public void cycle() {
        doProcessing();
        pushNutrient();
        getPacket().reset();
    }

    // beta.108 review fix: the Optimiser boost applies to the injector too
    // (water usage, energy usage and cycle time are divided by the packet).
    @Override
    public OptimiserPacket getPacket() {
        return packet;
    }

    private void doProcessing() {
        ItemStack inputStack = getInputStack();

        // Nothing in the input stack
        if (inputStack.isEmpty()) {
            return;
        }

        // Not a valid recipe input
        if (!InjectorRecipes.isValidInput(inputStack)) {
            return;
        }

        ItemStack plannedStack = InjectorRecipes.getOutputByItemStack(inputStack);

        // No output for this stack
        if (plannedStack.isEmpty()) {
            return;
        }

        ItemStack outputStack = getOutputStack();

        // Output stack is full
        if (outputStack.getCount() == 64) {
            return;
        }

        // Output stack incompatible/non-empty
        if (!outputStack.isEmpty() && !ItemStack.isSameItemSameComponents(outputStack, plannedStack)) {
            return;
        }

        // Not enough room in the output stack
        if (!outputStack.isEmpty() && outputStack.getCount() + plannedStack.getCount() > outputStack.getMaxStackSize()) {
            return;
        }

        // Nutrient tank full
        if (getNutrientFluid() >= MachineContent.INJECTOR_FLUID_CAPACITY) {
            return;
        }

        // Not enough water (1.12: the Optimiser packet divides usages/time)
        int fluidUse = getPacket().calculateFluidUse(MachineConfig.injectorWaterBaseUsage());
        if (getWater() < fluidUse) {
            return;
        }

        // Not enough energy
        int energyUse = getPacket().calculateEnergyUse(MachineConfig.injectorEnergyBaseUsage());
        if (getEnergy() < energyUse) {
            return;
        }

        energy.extract(energyUse, false);

        // Not enough operations performed
        if (progress < getPacket().calculateProgress(MachineConfig.injectorBaseTimeTaken())) {
            progress++;
            setChanged();
            return;
        }

        water.drain(fluidUse, false);
        nutrient.fill(ModFluidIds.NUTRIENT, MachineConfig.injectorFluidGenerated(), false);

        items.insertInternal(1, plannedStack.copy(), false);
        items.extract(0, 1, false);

        progress = 0;
    }

    // Pushes the generated nutrient into adjacent consumers (grow beds and
    // other nutrient tanks). 1.12: transfer per operation is config-limited.
    // ET consumers take the NutrientConsumer fast path; foreign tiles are
    // filled through the shared platform fluid capability hook, like the
    // stable port's capability lookup.
    private void pushNutrient() {
        for (Direction facing : Direction.values()) {

            if (getNutrientFluid() < MachineConfig.injectorFluidTransferRate()) {
                return;
            }

            var neighbour = level.getBlockEntity(getBlockPos().relative(facing));
            int amount = Math.min(MachineConfig.injectorFluidTransferRate(), getNutrientFluid());

            // ET consumer machines: direct machine-to-machine fill.
            if (neighbour instanceof NutrientConsumer consumer) {
                int filled = consumer.fillNutrient(amount);
                nutrient.drain(filled, false);
                continue;
            }

            // Foreign tiles: through the platform capability lookup.
            int filled = ForeignFluidPusher.push(level, getBlockPos().relative(facing), facing.getOpposite(), amount);
            if (filled > 0) {
                nutrient.drain(filled, false);
            }
        }
    }

    @Override
    public MachineEnergyStorage energyStorage() {
        return energy;
    }

    // Receives energy pushed through the generator network (the injector is
    // an energy consumer).
    @Override
    public int receiveNetworkedEnergy(int amount) {
        return energy.receive(amount, false);
    }

    @Override
    public EnergyView energyCapabilityView() {
        // External automation may only insert into a consumer.
        return energy.consumerView();
    }

    @Override
    public MachineFluidTank[] fluidTanks() {
        return new MachineFluidTank[] {water, nutrient};
    }

    @Override
    public int externalFillTankIndex() {
        return 0; // water input tank
    }

    @Override
    public int externalDrainTankIndex() {
        return 1; // nutrient output tank
    }

    // Receives nutrient pushed by an adjacent injector (injector chaining).
    @Override
    public int fillNutrient(int amountMb) {
        if (amountMb <= 0 || !nutrient.isEmpty() && !nutrient.acceptsFluid(ModFluidIds.NUTRIENT)) {
            return 0;
        }
        return nutrient.fill(ModFluidIds.NUTRIENT, amountMb, false);
    }

    public ItemStack getInputStack() {
        return items.getStackInSlot(0);
    }

    public ItemStack getOutputStack() {
        return items.getStackInSlot(1);
    }

    public int getWater() {
        return water.getStoredMb();
    }

    public int getNutrientFluid() {
        return nutrient.getStoredMb();
    }

    public int getEnergy() {
        return energy.getStored();
    }
    // Stable save format: Inventory (vanilla ContainerHelper shape),
    // InputTank/OutputTank ({FluidName, Amount}), EnergyHandler
    // ({Energy, Capacity, MaxReceive, MaxExtract}) and GuiProgress — worlds
    // from the stable port keep loading.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        MachineBlockEntity.saveInventoryItems(output, items);
        CompoundTag waterTag = new CompoundTag();
        writeTank(water, waterTag);
        output.store(NbtKeys.KEY_INPUT_TANK, CompoundTag.CODEC, waterTag);
        CompoundTag nutrientTag = new CompoundTag();
        writeTank(nutrient, nutrientTag);
        output.store(NbtKeys.KEY_OUTPUT_TANK, CompoundTag.CODEC, nutrientTag);
        CompoundTag energyTag = new CompoundTag();
        energyTag.putInt(NbtKeys.KEY_ENERGY, energy.getStored());
        energyTag.putInt(NbtKeys.KEY_CAPACITY, energy.getCapacity());
        energyTag.putInt(NbtKeys.KEY_MAX_RECEIVE, energy.getMaxReceive());
        energyTag.putInt(NbtKeys.KEY_MAX_EXTRACT, energy.getMaxExtract());
        output.store(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC, energyTag);
        output.putInt(NbtKeys.KEY_GUI_PROGRESS, progress);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        MachineBlockEntity.loadInventoryItems(input, items);
        input.read(NbtKeys.KEY_INPUT_TANK, CompoundTag.CODEC).ifPresent(tag -> loadTank(water, tag));
        input.read(NbtKeys.KEY_OUTPUT_TANK, CompoundTag.CODEC).ifPresent(tag -> loadTank(nutrient, tag));
        var energyTag = input.read(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC);
        if (energyTag.isPresent()) {
            energy.setStored(energyTag.get().getIntOr(NbtKeys.KEY_ENERGY, 0));
        }
        progress = input.getIntOr(NbtKeys.KEY_GUI_PROGRESS, 0);
    }

    // Stable FluidTank NBT shape: {"FluidName": "<registry name>", "Amount": n};
    // an empty tank serializes to an empty compound.
    private static void writeTank(MachineFluidTank tank, CompoundTag tag) {
        if (!tank.isEmpty() && tank.getFluidId() != null) {
            tag.putString(NbtKeys.KEY_FLUID_NAME, tank.getFluidId().toString());
            tag.putInt(NbtKeys.KEY_AMOUNT, tank.getStoredMb());
        }
    }

    private static void loadTank(MachineFluidTank tank, CompoundTag tag) {
        String fluidName = tag.getStringOr(NbtKeys.KEY_FLUID_NAME, "");
        int amount = tag.getIntOr(NbtKeys.KEY_AMOUNT, 0);
        if (!tank.isEmpty()) {
            tank.drain(tank.getStoredMb(), false);
        }
        if (!fluidName.isEmpty() && amount > 0) {
            tank.fill(Identifier.parse(fluidName), Math.min(amount, tank.getCapacityMb()), false);
        }
    }
}
