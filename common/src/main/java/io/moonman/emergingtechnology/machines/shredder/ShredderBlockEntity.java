package io.moonman.emergingtechnology.machines.shredder;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.machines.ProcessorMachineBlockEntity;
import io.moonman.emergingtechnology.recipes.MachineRecipe;
import io.moonman.emergingtechnology.recipes.ShredderRecipes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

// Shreds plants/plastic/paper/starch into shredded materials. Ported from the
// stable ShredderTile (ProcessorTileBase flow, ShredderRecipes).
public class ShredderBlockEntity extends ProcessorMachineBlockEntity {

    public ShredderBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.SHREDDER_BLOCK_ENTITY_TYPE, pos, state, MachineContent.SHREDDER_ENERGY_CAPACITY);
        items.setValidator(0, ShredderRecipes::isValidInput);
        items.setExtractOnly(1);
    }

    @Override
    protected boolean isValidInput(ItemStack stack) {
        return ShredderRecipes.isValidInput(stack);
    }

    @Override
    protected int baseEnergyUsage() {
        return MachineConfig.shredderEnergyBaseUsage();
    }

    @Override
    protected int baseTimeTaken() {
        return MachineConfig.shredderBaseTimeTaken();
    }

    @Override
    protected MachineRecipe recipeFor(ItemStack input) {
        return ShredderRecipes.find(input);
    }
}
