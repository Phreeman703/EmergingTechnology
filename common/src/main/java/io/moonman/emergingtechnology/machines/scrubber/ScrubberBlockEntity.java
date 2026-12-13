package io.moonman.emergingtechnology.machines.scrubber;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.machines.OptimiserPacket;
import io.moonman.emergingtechnology.helpers.machines.ScrubberHelper;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.IOptimisable;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.machines.algaebioreactor.AlgaeBioreactorBlockEntity;
import io.moonman.emergingtechnology.machines.diffuser.DiffuserBlockEntity;
import io.moonman.emergingtechnology.recipes.ScrubberRecipes;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * CO2 Scrubber: pulls carbon dioxide out of the air using water and energy.
 * Bonus gas for nearby pollution (lit furnaces, running biomass generators)
 * and for feeding it Biochar. Pushes gas to adjacent Diffusers and Algae
 * Bioreactors. Ported from the 1.12.2 original (the turbine blockstate
 * drives the fan visuals without dedicated packets).
 */
public class ScrubberBlockEntity extends MachineBlockEntity implements IOptimisable {

    private final OptimiserPacket packet = new OptimiserPacket();

    private final MachineFluidTank water = new MachineFluidTank(MachineContent.SCRUBBER_FLUID_CAPACITY);
    private final MachineFluidTank gas = new MachineFluidTank(MachineContent.SCRUBBER_GAS_CAPACITY);
    private final MachineEnergyStorage energy = new MachineEnergyStorage(
        MachineContent.SCRUBBER_ENERGY_CAPACITY, MachineContent.SCRUBBER_ENERGY_CAPACITY, MachineContent.SCRUBBER_ENERGY_CAPACITY);
    private final MachineItemStackHandler items = new MachineItemStackHandler(2);

    private boolean working;
    private int progress = 0;

    public ScrubberBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        // Stable isItemValid: slot 0 takes the Biochar boost; slot 1 never
        // accepts (the machine's output is the gas tank, not an item slot).
        this.items.setValidator(0, ScrubberRecipes::isBoostInput);
        this.items.setExtractOnly(1);
        // beta.108 review policy: water input tanks are gated to the water tag.
        this.water.setWaterTag();
        this.gas.setAllowedFluids(Set.of(ModFluidIds.CARBON_DIOXIDE));
    }

    @Override
    public void postConstruct() {
        this.items.setOnChange(this::setChanged);
        this.energy.setOnChange(stored -> setChanged());
        this.water.setOnChange(storedMb -> setChanged());
        this.gas.setOnChange(storedMb -> setChanged());
    }

    // Platform factory signature (BlockPos, BlockState); the shared type is
    // assigned by the platform registration before any block entity exists.
    public ScrubberBlockEntity(BlockPos pos, BlockState state) {
        this(MachineContent.SCRUBBER_BLOCK_ENTITY_TYPE, pos, state);
    }

    @Override
    public OptimiserPacket getPacket() {
        return this.packet;
    }

    @Override
    public void cycle() {
        this.working = false;
        doProcessing();
        pushToGasConsumers();
        this.syncTurbineState();
        getPacket().reset();
    }

    public void doProcessing() {

        // Gas full
        if (getGas() >= MachineContent.SCRUBBER_GAS_CAPACITY) {
            return;
        }

        // Not enough water (1.12: the Optimiser packet divides water/energy usage)
        if (getWater() < getPacket().calculateFluidUse(MachineConfig.scrubberWaterBaseUsage())) {
            return;
        }

        // Not enough energy
        if (getEnergy() < getPacket().calculateEnergyUse(MachineConfig.scrubberEnergyBaseUsage())) {
            return;
        }

        this.working = true;

        energy.extract(getPacket().calculateEnergyUse(MachineConfig.scrubberEnergyBaseUsage()), false);

        water.drain(getPacket().calculateFluidUse(MachineConfig.scrubberWaterBaseUsage()), false);

        // Not enough operations performed (1:1 with the other IOptimisable
        // machines: the Optimiser packet divides the cycle time)
        if (getProgress() < getPacket().calculateProgress(MachineConfig.scrubberBaseTimeTaken())) {
            setProgress(getProgress() + 1);
            setChanged();
            return;
        }

        int gasGenerated = ScrubberHelper.getGasGenerated(level, getBlockPos());

        if (!getInputStack().isEmpty()) {

            // Biochar boosts the output and is consumed
            if (ScrubberRecipes.isBoostInput(getInputStack())) {
                items.extract(0, 1, false);
                gasGenerated += MachineConfig.biocharBoostAmount();
            }
        }

        gas.fill(ModFluidIds.CARBON_DIOXIDE, gasGenerated, false);

        setProgress(0);
    }

    public void pushToGasConsumers() {
        for (Direction facing : Direction.values()) {

            BlockPos neighbourPos = getBlockPos().relative(facing);
            var tileEntity = level.getBlockEntity(neighbourPos);
            int filled = 0;

            if (tileEntity == null) {
                continue;
            }

            if (gas.isEmpty()) {
                return;
            }

            // Diffuser keeps its gas tank at index 0, the algae bioreactor at
            // index 1 (water/nutrient first).
            if (tileEntity instanceof DiffuserBlockEntity diffuserTile) {
                filled = diffuserTile.fluidTanks()[0].fill(gas.getFluidId(), gas.getStoredMb(), false);
            }

            if (tileEntity instanceof AlgaeBioreactorBlockEntity bioreactorTile) {
                filled = bioreactorTile.fluidTanks()[1].fill(gas.getFluidId(), gas.getStoredMb(), false);
            }

            if (filled > 0) {
                gas.drain(filled, false);
            }
        }
    }

    /**
     * Mirrors the working flag into the blockstate so the client renderer can
     * spin the fan without dedicated packets (replaces the 1.12
     * ScrubberAnimationPacket).
     */
    private void syncTurbineState() {
        if (level == null || level.isClientSide()) {
            return;
        }

        int turbine = this.working ? 1 : 0;
        BlockState state = level.getBlockState(getBlockPos());

        if (state.hasProperty(ScrubberBlock.TURBINE) && state.getValue(ScrubberBlock.TURBINE) != turbine) {
            level.setBlock(getBlockPos(), state.setValue(ScrubberBlock.TURBINE, turbine), Block.UPDATE_CLIENTS);
        }
    }

    public ItemStack getInputStack() {
        return items.getStackInSlot(0);
    }

    public int getWater() {
        return water.getStoredMb();
    }

    public int getGas() {
        return gas.getStoredMb();
    }

    public int getEnergy() {
        return energy.getStored();
    }

    public int getProgress() {
        return progress;
    }

    protected void setProgress(int quantity) {
        this.progress = quantity;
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

    @Override
    public MachineFluidTank[] fluidTanks() {
        return new MachineFluidTank[] {water, gas};
    }

    // Water fills tank 0, the produced CO2 drains from tank 1 (1:1 with the
    // stable InputOutputFluidStorageHandler).
    @Override
    public int externalFillTankIndex() {
        return 0;
    }

    @Override
    public int externalDrainTankIndex() {
        return 1;
    }

    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> getEnergy();
            case FIELD_MAX_ENERGY -> energy.getCapacity();
            case FIELD_PROGRESS -> getProgress();
            // The max travels through the sync field like MAXENERGY —
            // without it maxProgress is 0 and the generic progress arrow
            // never draws. The value is the Optimiser-boosted cycle time, so
            // the arrow length matches the real cycle.
            case FIELD_MAX_PROGRESS -> getPacket().calculateProgress(MachineConfig.scrubberBaseTimeTaken());
            case FIELD_NUTRIENT -> getGas();
            case FIELD_MAX_NUTRIENT -> gas.getCapacityMb();
            case FIELD_FLUID -> getWater();
            case FIELD_MAX_FLUID -> water.getCapacityMb();
            default -> 0;
        };
    }

    // Stable save shape: Inventory + InputTank (water) + OutputTank (gas) +
    // EnergyHandler + GuiProgress.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        MachineBlockEntity.saveInventoryItems(output, items);
        CompoundTag waterTag = new CompoundTag();
        if (!water.isEmpty() && water.getFluidId() != null) {
            waterTag.putString(NbtKeys.KEY_FLUID_NAME, water.getFluidId().toString());
            waterTag.putInt(NbtKeys.KEY_AMOUNT, water.getStoredMb());
        }
        output.store(NbtKeys.KEY_INPUT_TANK, CompoundTag.CODEC, waterTag);
        CompoundTag gasTag = new CompoundTag();
        if (!gas.isEmpty() && gas.getFluidId() != null) {
            gasTag.putString(NbtKeys.KEY_FLUID_NAME, gas.getFluidId().toString());
            gasTag.putInt(NbtKeys.KEY_AMOUNT, gas.getStoredMb());
        }
        output.store(NbtKeys.KEY_OUTPUT_TANK, CompoundTag.CODEC, gasTag);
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
        input.read(NbtKeys.KEY_OUTPUT_TANK, CompoundTag.CODEC).ifPresent(tag -> loadTank(gas, tag));
        var energyTag = input.read(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC);
        if (energyTag.isPresent()) {
            energy.setStored(energyTag.get().getIntOr(NbtKeys.KEY_ENERGY, 0));
        }
        setProgress(input.getIntOr(NbtKeys.KEY_GUI_PROGRESS, 0));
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
