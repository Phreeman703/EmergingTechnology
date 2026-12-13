package io.moonman.emergingtechnology.machines.optimiser;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.helpers.machines.OptimiserHelper;
import io.moonman.emergingtechnology.helpers.machines.OptimiserPacket;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// The Algorithmic Optimiser: consumes energy + water and boosts surrounding
// IOptimisable machines with performance packets (circuit = cores). The GUI
// assigns cores to the four boost types via the 1.12 button protocol
// (0/1 fluid -/+, 2/3 energy, 4/5 gas, 6/7 progress; max 5 per boost).
// Ported from the stable OptimiserTile 1:1.
public class OptimiserBlockEntity extends MachineBlockEntity {

    // Boost assignment per type: 0 fluid, 1 energy, 2 gas, 3 progress.
    private final int[] boostValues = new int[4];
    private final OptimiserPacket packet = new OptimiserPacket();
    private final MachineFluidTank water = new MachineFluidTank(MachineContent.OPTIMISER_FLUID_CAPACITY);
    private final MachineEnergyStorage energy = new MachineEnergyStorage(
        MachineContent.OPTIMISER_ENERGY_CAPACITY,
        MachineContent.OPTIMISER_ENERGY_CAPACITY,
        MachineContent.OPTIMISER_ENERGY_CAPACITY);
    private final MachineItemStackHandler items = new MachineItemStackHandler(1);
    private int[] targetCounts = new int[OptimiserHelper.TARGET_TYPE_COUNT];
    private long targetCountsTick = Long.MIN_VALUE;

    public OptimiserBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.OPTIMISER_BLOCK_ENTITY_TYPE, pos, state);
        items.setSlotLimit(0, 1);
        items.setValidator(0, stack -> OptimiserHelper.getCoresFromItemStack(stack) > 0);
        water.setWaterTag();
    }

    @Override
    public void postConstruct() {
        items.setOnChange(this::markDirtyClient);
        water.setOnChange(storedMb -> markDirtyClient());
        energy.setOnChange(stored -> markDirtyClient());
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
        return new MachineFluidTank[] {water};
    }

    @Override
    public int externalFillTankIndex() {
        return 0; // water input tank
    }

    @Override
    public int[][] slotLayout() {
        return new int[][] {{0, 17, 35}};
    }

    @Override
    public void cycle() {
        if (level == null) {
            return;
        }

        if (!enoughResources()) {
            return;
        }

        energy.extract(MachineConfig.optimiserEnergyUsage(), false);
        water.drain(MachineConfig.optimiserWaterUsage(), false);

        buildPacket();
        OptimiserHelper.pushPacketsToAdjacentMachines(level, getBlockPos(), packet);
    }

    private void buildPacket() {
        packet.reset();
        // The GUI assigns cores to individual boost types
        packet.fluidModifier = boostValues[0];
        packet.energyModifier = boostValues[1];
        packet.gasModifier = boostValues[2];
        packet.progressModifier = boostValues[3];
    }

    private boolean enoughResources() {
        return energy.getStored() >= MachineConfig.optimiserEnergyUsage()
            && water.getStoredMb() >= MachineConfig.optimiserWaterUsage();
    }

    // 1.12 GuiOptimiser button protocol: even id removes a core, odd adds one
    // (0/1 fluid, 2/3 energy, 4/5 gas, 6/7 progress; max 5 per boost).
    @Override
    public boolean clickMenuButton(int buttonId) {
        int type = buttonId / 2;
        if (type < 0 || type > 3) {
            return false;
        }
        boolean add = (buttonId % 2) == 1;

        int cores = getCores();
        int used = boostValues[0] + boostValues[1] + boostValues[2] + boostValues[3];
        int value = boostValues[type];

        if (add) {
            if (used >= cores || value >= 5) {
                return false;
            }
            boostValues[type] = value + 1;
        } else {
            if (value <= 0) {
                return false;
            }
            boostValues[type] = value - 1;
        }

        setChanged();
        return true;
    }

    public ItemStack getInputStack() {
        return items.getStackInSlot(0);
    }

    public int getWater() {
        return water.getStoredMb();
    }

    public int getEnergy() {
        return energy.getStored();
    }

    public int getCores() {
        return OptimiserHelper.getCoresFromItemStack(items.getStackInSlot(0));
    }

    private int[] targetCounts() {
        if (level != null && targetCountsTick != level.getGameTime()) {
            targetCounts = OptimiserHelper.countTargets(level, getBlockPos());
            targetCountsTick = level.getGameTime();
        }
        return targetCounts;
    }

    private int targetCount(int type) {
        return targetCounts()[type];
    }

    private int totalTargetCount() {
        int total = 0;
        for (int count : targetCounts()) {
            total += count;
        }
        return total;
    }

    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> getEnergy();
            case FIELD_MAX_ENERGY -> energy.getCapacity();
            case FIELD_FLUID -> getWater();
            case FIELD_MAX_FLUID -> water.getCapacityMb();
            case FIELD_OPT_FLUID -> boostValues[0];
            case FIELD_OPT_ENERGY -> boostValues[1];
            case FIELD_OPT_GAS -> boostValues[2];
            case FIELD_OPT_PROGRESS -> boostValues[3];
            case FIELD_OPT_CORES -> getCores();
            case FIELD_OPT_TARGET_TOTAL -> totalTargetCount();
            case FIELD_OPT_TARGET_ALGAE_BIOREACTOR -> targetCount(OptimiserHelper.TARGET_ALGAE_BIOREACTOR);
            case FIELD_OPT_TARGET_AQUAPONIC -> targetCount(OptimiserHelper.TARGET_AQUAPONIC);
            case FIELD_OPT_TARGET_BIOREACTOR -> targetCount(OptimiserHelper.TARGET_BIOREACTOR);
            case FIELD_OPT_TARGET_FABRICATOR -> targetCount(OptimiserHelper.TARGET_FABRICATOR);
            case FIELD_OPT_TARGET_INJECTOR -> targetCount(OptimiserHelper.TARGET_INJECTOR);
            case FIELD_OPT_TARGET_PROCESSOR -> targetCount(OptimiserHelper.TARGET_PROCESSOR);
            case FIELD_OPT_TARGET_SCAFFOLDER -> targetCount(OptimiserHelper.TARGET_SCAFFOLDER);
            case FIELD_OPT_TARGET_SCRUBBER -> targetCount(OptimiserHelper.TARGET_SCRUBBER);
            case FIELD_OPT_TARGET_SHREDDER -> targetCount(OptimiserHelper.TARGET_SHREDDER);
            default -> 0;
        };
    }

    // Stable save shape: Boost0..3 + Inventory + FluidHandler + EnergyHandler.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int i = 0; i < boostValues.length; i++) {
            output.putInt(NbtKeys.KEY_BOOST + i, boostValues[i]);
        }
        MachineBlockEntity.saveInventoryItems(output, items);
        CompoundTag fluidTag = new CompoundTag();
        if (!water.isEmpty() && water.getFluidId() != null) {
            fluidTag.putString(NbtKeys.KEY_FLUID_NAME, water.getFluidId().toString());
            fluidTag.putInt(NbtKeys.KEY_AMOUNT, water.getStoredMb());
        }
        output.store(NbtKeys.KEY_FLUID_HANDLER, CompoundTag.CODEC, fluidTag);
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
        for (int i = 0; i < boostValues.length; i++) {
            boostValues[i] = input.getIntOr(NbtKeys.KEY_BOOST + i, 0);
        }
        MachineBlockEntity.loadInventoryItems(input, items);
        input.read(NbtKeys.KEY_FLUID_HANDLER, CompoundTag.CODEC).ifPresent(tag -> {
            String fluidName = tag.getStringOr(NbtKeys.KEY_FLUID_NAME, "");
            int amount = tag.getIntOr(NbtKeys.KEY_AMOUNT, 0);
            if (!water.isEmpty()) {
                water.drain(water.getStoredMb(), false);
            }
            if (!fluidName.isEmpty() && amount > 0) {
                water.fill(Identifier.parse(fluidName), Math.min(amount, water.getCapacityMb()), false);
            }
        });
        var energyTag = input.read(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC);
        if (energyTag.isPresent()) {
            energy.setStored(energyTag.get().getIntOr(NbtKeys.KEY_ENERGY, 0));
        }
    }
}
