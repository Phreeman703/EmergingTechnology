package io.moonman.emergingtechnology.machines.processor;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.machines.ProcessorMachineBlockEntity;
import io.moonman.emergingtechnology.recipes.MachineRecipe;
import io.moonman.emergingtechnology.recipes.ProcessorRecipes;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// The Processor: energy + water compress shredded materials into blocks,
// pulp and fertilizer. Ported from the stable ProcessorTile (water tank
// instead of the base's energy-only flow).
public class ProcessorBlockEntity extends ProcessorMachineBlockEntity {

    private final MachineFluidTank water = new MachineFluidTank(MachineContent.PROCESSOR_FLUID_CAPACITY);

    public ProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.PROCESSOR_BLOCK_ENTITY_TYPE, pos, state, MachineContent.PROCESSOR_ENERGY_CAPACITY);
        items.setValidator(0, ProcessorRecipes::isValidInput);
        items.setExtractOnly(1);
        water.setWaterTag();
    }

    @Override
    public void postConstruct() {
        super.postConstruct();
        water.setOnChange(storedMb -> setChanged());
    }

    @Override
    protected boolean isValidInput(ItemStack stack) {
        return ProcessorRecipes.isValidInput(stack);
    }

    @Override
    protected int baseEnergyUsage() {
        return MachineConfig.processorEnergyBaseUsage();
    }

    @Override
    protected int baseTimeTaken() {
        return MachineConfig.processorBaseTimeTaken();
    }

    @Override
    protected MachineRecipe recipeFor(ItemStack input) {
        return ProcessorRecipes.find(input);
    }

    // Extra per-tick resource: water is gated and drained with the energy
    // (the stable ProcessorTile drains both before the progress tick).
    @Override
    protected boolean consumeExtraResources() {
        int waterUse = getPacket().calculateFluidUse(MachineConfig.processorWaterBaseUsage());
        if (water.getStoredMb() < waterUse) {
            return false;
        }
        water.drain(waterUse, false);
        return true;
    }

    public int getWater() {
        return water.getStoredMb();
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
    public int getField(int field) {
        if (field == FIELD_FLUID) {
            return water.getStoredMb();
        }
        if (field == FIELD_MAX_FLUID) {
            return water.getCapacityMb();
        }
        return super.getField(field);
    }

    // Stable save shape (ProcessorTile.saveAdditional): InputTank renamed —
    // the stable key is "FluidHandler" ({FluidName, Amount}) on top of the
    // processor base shape.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store(NbtKeys.KEY_FLUID_HANDLER, CompoundTag.CODEC, tankTag(water));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.read(NbtKeys.KEY_FLUID_HANDLER, CompoundTag.CODEC).ifPresent(tag -> loadTank(water, tag));
    }

    private static CompoundTag tankTag(MachineFluidTank tank) {
        CompoundTag tankTag = new CompoundTag();
        if (!tank.isEmpty() && tank.getFluidId() != null) {
            tankTag.putString(NbtKeys.KEY_FLUID_NAME, tank.getFluidId().toString());
            tankTag.putInt(NbtKeys.KEY_AMOUNT, tank.getStoredMb());
        }
        return tankTag;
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
