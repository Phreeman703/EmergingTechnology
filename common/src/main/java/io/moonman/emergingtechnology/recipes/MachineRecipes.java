package io.moonman.emergingtechnology.recipes;

import java.util.List;

import net.minecraft.world.item.ItemStack;

// Matching helpers shared by the machine recipe tables.
public final class MachineRecipes {
    public static MachineRecipe find(ItemStack stack, List<MachineRecipe> recipes) {
        for (MachineRecipe recipe : recipes) {
            if (recipe.matchesInput(stack)) {
                return recipe;
            }
        }
        return null;
    }

    public static ItemStack getOutputByItemStack(ItemStack stack, List<MachineRecipe> recipes) {
        for (MachineRecipe recipe : recipes) {
            if (recipe.matchesInput(stack)) {
                return recipe.getOutput().copy();
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean isValidInput(ItemStack stack, List<MachineRecipe> recipes) {
        return find(stack, recipes) != null;
    }

    public static List<MachineRecipe> copyRecipes(List<MachineRecipe> recipes) {
        return recipes.stream()
            .map(recipe -> new MachineRecipe(recipe.getOutput().copy(), recipe.getInput().copy()))
            .toList();
    }

    // First-match-wins registration (the common replacement of the stable
    // RecipeBuilder.register): an input already covered by an earlier recipe
    // keeps its original mapping.
    public static void register(List<MachineRecipe> recipes, ItemStack output, List<ItemStack> inputs) {
        for (ItemStack input : inputs) {
            register(recipes, output, input);
        }
    }

    public static void register(List<MachineRecipe> recipes, ItemStack output, ItemStack input) {
        if (find(input, recipes) == null) {
            recipes.add(new MachineRecipe(output, input));
        }
    }

    private MachineRecipes() {
    }
}
