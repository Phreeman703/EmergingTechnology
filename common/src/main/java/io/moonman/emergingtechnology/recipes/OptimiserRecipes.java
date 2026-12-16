package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentItems;

import java.util.List;

import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

// Circuit → cores mapping for the Optimiser (basic 4, advanced 8,
// superior 16). Ported from the stable OptimiserRecipes 1:1. The recipe
// list is built lazily: the circuit instances exist only after the
// platform registration suppliers ran ContentItems.create().
public class OptimiserRecipes {

    private static @Nullable List<OptimiserRecipe> recipes = null;

    private static List<OptimiserRecipe> recipes() {
        // Disabled machines process nothing: queries see an empty table.
        if (MachineConfig.optimiserDisabled()) {
            return List.of();
        }
        if (recipes == null) {
            recipes = List.of(
                new OptimiserRecipe(new ItemStack(ContentItems.CIRCUIT_BASIC), 4),
                new OptimiserRecipe(new ItemStack(ContentItems.CIRCUIT_ADVANCED), 8),
                new OptimiserRecipe(new ItemStack(ContentItems.CIRCUIT_SUPERIOR), 16));
        }
        return recipes;
    }

    public static List<OptimiserRecipe> getRecipes() {
        return recipes().stream()
            .map(recipe -> new OptimiserRecipe(recipe.getInput().copy(), recipe.getCores()))
            .toList();
    }

    public static OptimiserRecipe find(ItemStack stack) {
        for (OptimiserRecipe recipe : recipes()) {
            if (recipe.matchesInput(stack)) {
                return recipe;
            }
        }
        return null;
    }

    public static boolean isValidInput(ItemStack stack) {
        return find(stack) != null;
    }

    private OptimiserRecipes() {
    }
}
