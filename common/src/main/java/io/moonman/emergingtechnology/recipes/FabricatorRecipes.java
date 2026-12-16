package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentBlocks;
import io.moonman.emergingtechnology.content.ContentItems;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.ItemStack;

// The 12 programmable Fabricator programs: filament cost -> printed polymer
// items. Ported from the stable FabricatorRecipes 1:1 (program 0 = the first
// recipe; selection is a 0-based index). The list is built lazily — batch 1
// block/item instances exist only after the registration suppliers.
public final class FabricatorRecipes {

    private static final List<FabricatorRecipe> RECIPES = new ArrayList<>();

    // Disabled machines print nothing: no program is reachable while the
    // fabricator is disabled.
    public static List<FabricatorRecipe> getRecipes() {
        build();
        if (MachineConfig.fabricatorDisabled()) {
            return List.of();
        }
        return RECIPES.stream()
            .map(recipe -> new FabricatorRecipe(recipe.id, recipe.getOutput().copy(), recipe.getInput().copy()))
            .toList();
    }

    public static FabricatorRecipe getRecipeByIndex(int index) {
        if (MachineConfig.fabricatorDisabled() || index < 0 || index >= RECIPES.size()) {
            return null;
        }
        return RECIPES.get(index);
    }

    public static int getRecipeCount() {
        return MachineConfig.fabricatorDisabled() ? 0 : RECIPES.size();
    }

    public static void build() {
        if (!RECIPES.isEmpty()) {
            return;
        }

        RECIPES.add(new FabricatorRecipe(1, new ItemStack(ContentBlocks.PLASTIC_BLOCK), filament(1)));
        RECIPES.add(new FabricatorRecipe(2, new ItemStack(ContentItems.PLASTIC_ROD, 4), filament(1)));
        RECIPES.add(new FabricatorRecipe(3, new ItemStack(ContentItems.PLASTIC_SHEET, 2), filament(1)));
        RECIPES.add(new FabricatorRecipe(4, new ItemStack(ContentBlocks.MACHINE_CASE), filament(2)));
        RECIPES.add(new FabricatorRecipe(5, new ItemStack(ContentBlocks.FRAME), filament(1)));
        RECIPES.add(new FabricatorRecipe(6, new ItemStack(ContentBlocks.CLEAR_PLASTIC_BLOCK), filament(1)));
        RECIPES.add(new FabricatorRecipe(7, new ItemStack(ContentBlocks.LADDER, 2), filament(1)));
        RECIPES.add(new FabricatorRecipe(8, new ItemStack(ContentItems.PLASTIC_TISSUE_SCAFFOLD, 2), filament(1)));
        RECIPES.add(new FabricatorRecipe(9, new ItemStack(ContentItems.EMPTY_SYRINGE, 3), filament(2)));
        RECIPES.add(new FabricatorRecipe(10, new ItemStack(ContentItems.TURBINE, 3), filament(2)));
        RECIPES.add(new FabricatorRecipe(11, new ItemStack(ContentItems.NOZZLE_COMPONENT, 1), filament(1)));
        RECIPES.add(new FabricatorRecipe(12, new ItemStack(ContentItems.PLASTIC_BOTTLE, 1), filament(1)));
    }

    private static ItemStack filament(int amount) {
        return new ItemStack(ContentItems.FILAMENT, amount);
    }

    private FabricatorRecipes() {
    }
}
