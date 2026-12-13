package io.moonman.emergingtechnology.machines.diffuser;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.machines.DiffuserHelper;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * CO2 Diffuser: consumes CO2 gas (and energy) to force growth ticks on crops
 * in four horizontal rays; nozzle upgrades change range/probability.
 * Ported from the 1.12.2 original. Not a processor: the boost fires directly
 * in the cycle (no progress bar), exactly like the original doBoosting flow.
 */
public class DiffuserBlockEntity extends MachineBlockEntity {

    private final MachineEnergyStorage energy =
        new MachineEnergyStorage(
            MachineContent.DIFFUSER_ENERGY_CAPACITY, MachineContent.DIFFUSER_ENERGY_CAPACITY, MachineContent.DIFFUSER_ENERGY_CAPACITY);
    private final MachineItemStackHandler items = new MachineItemStackHandler(1);
    private final MachineFluidTank gasTank = new MachineFluidTank(MachineContent.DIFFUSER_GAS_CAPACITY);

    // Batch 4 — Diffuser: the nozzle slot is a single-item cell (stable
    // getSlotLimit 1), placed at the stable ONE_SLOT position (17,35).
    public DiffuserBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.DIFFUSER_BLOCK_ENTITY_TYPE, pos, state);
        this.items.setSlotLimit(0, 1);
        this.items.setValidator(0, DiffuserHelper::isItemStackValid);
        this.gasTank.setAllowedFluids(Set.of(ModFluidIds.CARBON_DIOXIDE));
    }

    @Override
    public void postConstruct() {
        this.items.setOnChange(this::setChanged);
        this.energy.setOnChange(v -> setChanged());
        this.gasTank.setOnChange(v -> setChanged());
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
    public MachineFluidTank[] fluidTanks() {
        return new MachineFluidTank[] {gasTank};
    }

    @Override
    public int externalFillTankIndex() {
        return 0;
    }

    @Override
    public int externalDrainTankIndex() {
        return -1;
    }

    // Single nozzle slot: input only cell at the stable ONE_SLOT position.
    @Override
    public int[][] slotLayout() {
        return new int[][] {{0, 17, 35}};
    }

    @Override
    public void cycle() {
        cycle(RandomSource.create());
    }

    public void cycle(RandomSource random) {
        if (level == null) {
            return;
        }

        int nozzleId = getNozzle();

        // No nozzle installed
        if (nozzleId == DiffuserHelper.NOZZLE_NONE) {
            return;
        }

        // Insufficient energy
        if (energy.getStored() < MachineConfig.diffuserEnergyBaseUsage()) {
            return;
        }

        int boostedPlants = DiffuserHelper.boostSurroundingPlants(level, getBlockPos(), gasTank, nozzleId, random);

        if (boostedPlants > 0) {
            energy.extract(MachineConfig.diffuserEnergyBaseUsage(), false);
        }
    }

    public int getGas() {
        return gasTank.getStoredMb();
    }

    public int getNozzle() {
        return DiffuserHelper.getNozzleIdForItemStack(getInputStack());
    }

    private ItemStack getInputStack() {
        return items.getStackInSlot(0);
    }

    // Menu fields: the nutrient pair carries the gas (generic screen bar).
    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> energy.getStored();
            case FIELD_MAX_ENERGY -> energy.getCapacity();
            case FIELD_NUTRIENT -> getGas();
            case FIELD_MAX_NUTRIENT -> gasTank.getCapacityMb();
            default -> super.getField(field);
        };
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        MachineBlockEntity.saveInventoryItems(output, items);
        output.putInt(NbtKeys.KEY_GUI_ENERGY, energy.getStored());
        output.store(NbtKeys.KEY_GAS_HANDLER, CompoundTag.CODEC, (CompoundTag) gasTank.save());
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
        var energyTag = input.read(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC);
        if (energyTag.isPresent()) {
            energy.setStored(energyTag.get().getIntOr(NbtKeys.KEY_ENERGY, 0));
        }
        input.read(NbtKeys.KEY_GAS_HANDLER, CompoundTag.CODEC).ifPresent(tag -> gasTank.load(tag));
    }

    // The energy network walk (generator/battery pushes) calls this on the
    // neighbouring MachineBlockEntity directly; without it the diffuser
    // accepted 0 from in-mod pushes while the platform caps kept working.
    @Override
    public int receiveNetworkedEnergy(int amount) {
        return energy.receive(amount, false);
    }

}
