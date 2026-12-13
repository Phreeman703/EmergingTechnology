package io.moonman.emergingtechnology.machines.bioreactor;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.machines.ProcessorMachineBlockEntity;
import io.moonman.emergingtechnology.recipes.BioreactorRecipes;
import io.moonman.emergingtechnology.recipes.MachineRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// Tissue Bioreactor: syringe -> sample with water and energy (1:1 stable).
public class BioreactorBlockEntity extends ProcessorMachineBlockEntity {

    private final MachineFluidTank water = new MachineFluidTank(MachineContent.BIOREACTOR_FLUID_CAPACITY);

    public BioreactorBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.BIOREACTOR_BLOCK_ENTITY_TYPE, pos, state, MachineContent.BIOREACTOR_ENERGY_CAPACITY);
        items.setValidator(0, BioreactorRecipes::isValidInput);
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
        return BioreactorRecipes.isValidInput(stack);
    }

    @Override
    protected int baseEnergyUsage() {
        return MachineConfig.bioreactorEnergyUsage();
    }

    @Override
    protected int baseTimeTaken() {
        return MachineConfig.bioreactorBaseTimeTaken();
    }

    @Override
    protected MachineRecipe recipeFor(ItemStack input) {
        return BioreactorRecipes.find(input);
    }

    @Override
    protected boolean consumeExtraResources() {
        int fluidUse = getPacket().calculateFluidUse(MachineConfig.bioreactorWaterUsage());
        if (water.getStoredMb() < fluidUse) {
            return false;
        }
        water.drain(fluidUse, false);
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
        return 0;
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

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag fluidTag = new CompoundTag();
        if (!water.isEmpty() && water.getFluidId() != null) {
            fluidTag.putString(NbtKeys.KEY_FLUID_NAME, water.getFluidId().toString());
            fluidTag.putInt(NbtKeys.KEY_AMOUNT, water.getStoredMb());
        }
        output.store(NbtKeys.KEY_FLUID_HANDLER, CompoundTag.CODEC, fluidTag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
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
    }
}
