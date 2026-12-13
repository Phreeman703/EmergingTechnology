package io.moonman.emergingtechnology.machines.aquaponic;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.ForeignFluidPusher;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.machines.AquaponicHelper;
import io.moonman.emergingtechnology.helpers.machines.AquaponicHelper.LayerDiagnostic;
import io.moonman.emergingtechnology.helpers.machines.AquaponicHelper.StructureDiagnostic;
import io.moonman.emergingtechnology.helpers.machines.OptimiserPacket;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.IOptimisable;
import io.moonman.emergingtechnology.machines.MachineBlock;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponicport.AquaponicPortBlockEntity;
import io.moonman.emergingtechnology.machines.injector.NutrientConsumer;
import io.moonman.emergingtechnology.recipes.AquaponicRecipes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Aquaponic Controller: the multiblock controller. Fish inside produce
 * nutrient fluid from water and energy; ports push the nutrient to consumers.
 * Ported from the 1.12.2 original (OpenComputers dropped).
 */
public class AquaponicBlockEntity extends MachineBlockEntity implements IOptimisable {

    private final OptimiserPacket packet = new OptimiserPacket();

    private final MachineFluidTank water = new MachineFluidTank(MachineContent.AQUAPONIC_FLUID_CAPACITY);
    private final MachineFluidTank nutrient = new MachineFluidTank(MachineContent.AQUAPONIC_FLUID_CAPACITY);
    private final MachineEnergyStorage energy = new MachineEnergyStorage(
        MachineContent.AQUAPONIC_ENERGY_CAPACITY, MachineContent.AQUAPONIC_ENERGY_CAPACITY, MachineContent.AQUAPONIC_ENERGY_CAPACITY);
    private final MachineItemStackHandler items = new MachineItemStackHandler(12);

    private boolean isMultiblock = false;
    private boolean fishOut = true;
    private int progress = 0;
    private StructureDiagnostic structureDiagnostic = StructureDiagnostic.EMPTY;

    public AquaponicBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        for (int slot = 0; slot < this.items.getSlots(); slot++) {
            this.items.setValidator(slot, stack -> AquaponicRecipes.isValidInput(stack));
        }
        // Slots 9-11 are the surplus-fish pool: breeding writes there through
        // insertInternal, while players and automation only take from them.
        this.items.setExtractOnly(9);
        this.items.setExtractOnly(10);
        this.items.setExtractOnly(11);
    }

    @Override
    public void postConstruct() {
        this.items.setOnChange(() -> setChanged());
        this.energy.setOnChange(stored -> setChanged());
        this.water.setOnChange(storedMb -> setChanged());
        this.nutrient.setOnChange(storedMb -> setChanged());
    }

    // Platform factory signature (BlockPos, BlockState); the shared type is
    // assigned by the platform registration before any block entity exists.
    public AquaponicBlockEntity(BlockPos pos, BlockState state) {
        this(MachineContent.AQUAPONIC_BLOCK_ENTITY_TYPE, pos, state);
    }

    @Override
    public OptimiserPacket getPacket() {
        return this.packet;
    }

    @Override
    public void cycle() {
        checkMultiblock();
        doFluidGeneration();
        pushToFluidConsumers();
        doFishBreeding();
        getPacket().reset();
    }

    private void doFishBreeding() {

        if (!enoughResources())
            return;

        AquaponicHelper.tryBreedFish(items, fishOut);
    }

    private void doFluidGeneration() {

        if (!enoughResources())
            return;

        energy.extract(getEnergyUse(), false);

        water.drain(getWaterUse(), false);
        nutrient.fill(ModFluidIds.NUTRIENT, getFluidGenerated(), false);
    }

    private boolean enoughResources() {
        // Output fluid full
        if (getNutrientFluid() >= MachineContent.AQUAPONIC_FLUID_CAPACITY) {
            return false;
        }

        // Not enough water
        if (getWater() < getWaterUse()) {
            return false;
        }

        // Not enough energy
        if (getEnergy() < getEnergyUse()) {
            return false;
        }

        return true;
    }

    private void checkMultiblock() {
        boolean validMultiblock = AquaponicHelper.isValidMultiblockStructure(level, getBlockPos(), getFacing());

        if (validMultiblock) {
            AquaponicHelper.setPortControllerBlocks(this, level, getBlockPos(), getFacing());
            if (water.getStoredMb() > 0) {
                AquaponicHelper.fillMultiblockStructure(level, getBlockPos(), getFacing());
            }
        }

        setMultiblock(validMultiblock);
    }

    private void pushToFluidConsumers() {
        for (Direction facing : Direction.values()) {

            if (getNutrientFluid() < MachineConfig.aquaponicFluidTransferRate()) {
                return;
            }

            var neighbour = level.getBlockEntity(getBlockPos().relative(facing));

            if (neighbour == null) {
                continue;
            }

            if (neighbour instanceof AquaponicPortBlockEntity) {
                continue;
            }

            int amount = Math.min(MachineConfig.aquaponicFluidTransferRate(), getNutrientFluid());

            // In-mod nutrient consumers (injector chaining, the adapter
            // probe): direct machine-to-machine fill.
            if (neighbour instanceof NutrientConsumer consumer) {
                int filled = consumer.fillNutrient(amount);
                nutrient.drain(filled, false);
                continue;
            }

            // Every other neighbour with a fluid handler — grow beds (their
            // water tank accepts nutrient), external pipes, foreign tanks —
            // through the platform capability hook, like the stable fill of
            // any adjacent IFluidHandler.
            int filled = ForeignFluidPusher.push(level, getBlockPos().relative(facing), facing.getOpposite(), amount);
            if (filled > 0) {
                nutrient.drain(filled, false);
            }
        }
    }

    private int getFluidGenerated() {
        return AquaponicHelper.getFluidGeneratedFromFish(items);
    }

    private Direction getFacing() {
        return level.getBlockState(getBlockPos())
            .getValue(MachineBlock.FACING);
    }

    private int getEnergyUse() {
        // 1.12: the Optimiser packet divides water/energy usage (calculateEnergyUse)
        return packet.calculateEnergyUse(MachineConfig.aquaponicEnergyBaseUsage());
    }

    private int getWaterUse() {
        return packet.calculateFluidUse(MachineConfig.aquaponicWaterBaseUsage());
    }

    public MachineFluidTank getNutrientFluidHandler() {
        return this.nutrient;
    }

    public MachineFluidTank getWaterFluidHandler() {
        return this.water;
    }

    public MachineItemStackHandler getItemHandler() {
        return this.items;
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

    public int getProgress() {
        return progress;
    }

    public boolean getIsMultiblock() {
        return isMultiblock;
    }

    public boolean getFishOut() {
        return fishOut;
    }

    public void setFishOut(boolean value) {
        this.fishOut = value;
    }

    private void setMultiblock(boolean value) {
        this.isMultiblock = value;
    }

    /** Refresh the data shown by the structure indicator in the controller GUI. */
    public void updateStructureDiagnostic() {
        this.structureDiagnostic = AquaponicHelper.scanStructureDiagnostic(level, getBlockPos(), getFacing());
        setMultiblock(this.structureDiagnostic.isValid());
    }

    private int packedFirstError(LayerDiagnostic layer) {
        BlockPos first = layer.firstError();
        if (first == null) {
            return 0xFFFF;
        }
        int x = first.getX() - getBlockPos().getX();
        int y = first.getY() - getBlockPos().getY();
        int z = first.getZ() - getBlockPos().getZ();
        return ((x + 4) & 0xF) | ((y & 0x7) << 4) | (((z + 4) & 0xF) << 7);
    }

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
        CompoundTag nutrientTag = new CompoundTag();
        if (!nutrient.isEmpty() && nutrient.getFluidId() != null) {
            nutrientTag.putString(NbtKeys.KEY_FLUID_NAME, nutrient.getFluidId().toString());
            nutrientTag.putInt(NbtKeys.KEY_AMOUNT, nutrient.getStoredMb());
        }
        output.store(NbtKeys.KEY_OUTPUT_TANK, CompoundTag.CODEC, nutrientTag);
        CompoundTag energyTag = new CompoundTag();
        energyTag.putInt(NbtKeys.KEY_ENERGY, energy.getStored());
        energyTag.putInt(NbtKeys.KEY_CAPACITY, energy.getCapacity());
        energyTag.putInt(NbtKeys.KEY_MAX_RECEIVE, energy.getMaxReceive());
        energyTag.putInt(NbtKeys.KEY_MAX_EXTRACT, energy.getMaxExtract());
        output.store(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC, energyTag);
        output.putBoolean(NbtKeys.KEY_GUI_MULTIBLOCK, isMultiblock);
        output.putBoolean(NbtKeys.KEY_GUI_FISH_OUT, fishOut);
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
        setMultiblock(input.getBooleanOr(NbtKeys.KEY_GUI_MULTIBLOCK, false));
        setFishOut(input.getBooleanOr(NbtKeys.KEY_GUI_FISH_OUT, true));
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
        return new MachineFluidTank[] {water, nutrient};
    }

    // Water fills tank 0, the produced nutrient drains from tank 1 (1:1 with
    // the stable InputOutputFluidStorageHandler).
    @Override
    public int externalFillTankIndex() {
        return 0;
    }

    @Override
    public int externalDrainTankIndex() {
        return 1;
    }

    // The stable GUI IN/OUT buttons (1.12 GuiAquaponic protocol): button 0
    // switches breeding INTO the tank, button 1 back to the surplus pool.
    @Override
    public boolean clickMenuButton(int buttonId) {
        if (buttonId == 0) {
            setFishOut(false);
            setChanged();
            return true;
        }
        if (buttonId == 1) {
            setFishOut(true);
            setChanged();
            return true;
        }
        return false;
    }

    // Stable AquaponicContainer layout: the 3x3 aquarium grid starts at
    // (13,26) with a 24px pitch; the three surplus-fish cells sit at
    // (98..146, 67).
    @Override
    public int[][] slotLayout() {
        int[][] slots = new int[12][3];
        int counter = 0;
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                slots[counter] = new int[] {counter, 13 + (24 * x), 26 + (24 * y)};
                counter++;
            }
        }
        for (int x = 0; x < 3; x++) {
            slots[counter] = new int[] {counter, 98 + (24 * x), 67};
            counter++;
        }
        return slots;
    }

    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> getEnergy();
            case FIELD_MAX_ENERGY -> energy.getCapacity();
            case FIELD_FLUID -> getWater();
            case FIELD_MAX_FLUID -> water.getCapacityMb();
            case FIELD_NUTRIENT -> getNutrientFluid();
            case FIELD_MAX_NUTRIENT -> nutrient.getCapacityMb();
            case FIELD_PROGRESS -> getProgress();
            case FIELD_MULTIBLOCK -> getIsMultiblock() ? 1 : 0;
            case FIELD_FISHOUTPUT -> getFishOut() ? 1 : 0;
            case FIELD_STRUCTURE_CONTROLLER_X -> getBlockPos().getX();
            case FIELD_STRUCTURE_CONTROLLER_Y -> getBlockPos().getY();
            case FIELD_STRUCTURE_CONTROLLER_Z -> getBlockPos().getZ();
            case FIELD_STRUCTURE_BASE_ERRORS -> structureDiagnostic.base().errors();
            case FIELD_STRUCTURE_FRAME_ERRORS -> structureDiagnostic.frame().errors();
            case FIELD_STRUCTURE_CONTENTS_ERRORS -> structureDiagnostic.contents().errors();
            case FIELD_STRUCTURE_BASE_FIRST -> packedFirstError(structureDiagnostic.base());
            case FIELD_STRUCTURE_FRAME_FIRST -> packedFirstError(structureDiagnostic.frame());
            case FIELD_STRUCTURE_CONTENTS_FIRST -> packedFirstError(structureDiagnostic.contents());
            default -> 0;
        };
    }

    // Stable preRemoveSideEffects: when a valid multiblock is broken, the
    // ports lose their controller reference (1:1 AquaponicTile).
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !level.isClientSide() && getIsMultiblock()) {
            AquaponicHelper.setPortControllerBlocks(null, level, pos, state
                .getValue(MachineBlock.FACING));
        }
        super.preRemoveSideEffects(pos, state);
    }

    // The energy network walk (generator/battery/port pushes) calls this on
    // the neighbouring MachineBlockEntity directly; without it the controller
    // accepted 0 from in-mod pushes while the platform caps kept working.
    @Override
    public int receiveNetworkedEnergy(int amount) {
        return energy.receive(amount, false);
    }

}
