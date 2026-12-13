package io.moonman.emergingtechnology.machines.algaebioreactor;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.machines.AlgaeBioreactorHelper;
import io.moonman.emergingtechnology.machines.ProcessorMachineBlockEntity;
import io.moonman.emergingtechnology.recipes.AlgaeBioreactorRecipes;
import io.moonman.emergingtechnology.recipes.MachineRecipe;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Algae Bioreactor: grows algae from water (or nutrient fluid) and CO2 gas
 * with energy; a powered Grow Light above speeds it up. Ported from the
 * 1.12.2 original (OpenComputers dropped). Two dedicated tanks: the water
 * tank accepts water/nutrient, the gas tank only CO2.
 */
public class AlgaeBioreactorBlockEntity extends ProcessorMachineBlockEntity {

    private final MachineFluidTank fluidTank = new MachineFluidTank(MachineContent.ALGAEBIOREACTOR_FLUID_CAPACITY);
    private final MachineFluidTank gasTank = new MachineFluidTank(MachineContent.ALGAEBIOREACTOR_GAS_CAPACITY);

    public AlgaeBioreactorBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.ALGAEBIOREACTOR_BLOCK_ENTITY_TYPE, pos, state, MachineContent.ALGAEBIOREACTOR_ENERGY_CAPACITY);
        this.items.setExtractOnly(1);
        this.fluidTank.setAllowedFluids(Set.of(
            ModFluidIds.WATER,
            ModFluidIds.NUTRIENT));
        this.gasTank.setAllowedFluids(Set.of(
            ModFluidIds.CARBON_DIOXIDE));
    }

    @Override
    public void postConstruct() {
        super.postConstruct();
        this.fluidTank.setOnChange(v -> setChanged());
        this.gasTank.setOnChange(v -> setChanged());
    }

    @Override
    protected boolean isValidInput(ItemStack stack) {
        return AlgaeBioreactorRecipes.isValidInput(stack);
    }

    @Override
    protected int baseEnergyUsage() {
        return MachineConfig.algaeBioreactorEnergyUsage();
    }

    @Override
    protected int baseTimeTaken() {
        return AlgaeBioreactorHelper.getTimeTaken(
            AlgaeBioreactorHelper.getLightBoost(level, getBlockPos()));
    }

    @Override
    protected MachineRecipe recipeFor(ItemStack input) {
        return AlgaeBioreactorRecipes.find(input);
    }

    // Water/nutrient AND CO2 drain together with the energy per tick.
    @Override
    protected boolean consumeExtraResources() {
        int fluidUse = getPacket().calculateFluidUse(MachineConfig.algaeBioreactorWaterUsage());
        int gasUse = getPacket().calculateGasUse(MachineConfig.algaeBioreactorGasUsage());
        if (fluidTank.getStoredMb() < fluidUse || gasTank.getStoredMb() < gasUse) {
            return false;
        }
        fluidTank.drain(fluidUse, false);
        gasTank.drain(gasUse, false);
        return true;
    }

    @Override
    public MachineFluidTank[] fluidTanks() {
        return new MachineFluidTank[] {fluidTank, gasTank};
    }

    // Smart fill: the platform adapters route by the tank fluid filters.
    @Override
    public int externalFillTankIndex() {
        return MachineFluidTank.SMART_FILL;
    }

    @Override
    public int externalDrainTankIndex() {
        return -1;
    }

    public int getWater() {
        return fluidTank.getStoredMb();
    }

    public int getGas() {
        return gasTank.getStoredMb();
    }

    // Menu fields: fluid pair = water, nutrient pair = CO2 gas (the generic
    // screen draws both bars); LIGHTBOOST is unused by the generic GUI but
    // kept for parity with the stable field set.
    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_FLUID -> getWater();
            case FIELD_MAX_FLUID -> fluidTank.getCapacityMb();
            case FIELD_NUTRIENT -> getGas();
            case FIELD_MAX_NUTRIENT -> gasTank.getCapacityMb();
            default -> super.getField(field);
        };
    }

    // Stable save shape: FluidHandler + GasHandler compound tags.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store(NbtKeys.KEY_FLUID_HANDLER, CompoundTag.CODEC, (CompoundTag) fluidTank.save());
        output.store(NbtKeys.KEY_GAS_HANDLER, CompoundTag.CODEC, (CompoundTag) gasTank.save());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.read(NbtKeys.KEY_FLUID_HANDLER, CompoundTag.CODEC).ifPresent(tag -> fluidTank.load(tag));
        input.read(NbtKeys.KEY_GAS_HANDLER, CompoundTag.CODEC).ifPresent(tag -> gasTank.load(tag));
    }
}
