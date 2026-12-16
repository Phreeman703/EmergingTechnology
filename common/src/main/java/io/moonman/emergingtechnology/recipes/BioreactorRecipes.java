package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentItems;

import java.util.List;

import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

// Tissue Bioreactor recipes: each tissue's syringe turns into its sample
// (7 tissues). Ported from the stable BioreactorRecipes 1:1.
public final class BioreactorRecipes {
    private static @Nullable List<MachineRecipe> recipes = null;

    private static List<MachineRecipe> recipes() {
        // Disabled machines process nothing: queries see an empty table.
        if (MachineConfig.bioreactorDisabled()) {
            return List.of();
        }
        if (recipes == null) {
            recipes = List.of(
                pair(new ItemStack(ContentItems.SYRINGE_COW), new ItemStack(ContentItems.SAMPLE_COW)),
                pair(new ItemStack(ContentItems.SYRINGE_CHICKEN), new ItemStack(ContentItems.SAMPLE_CHICKEN)),
                pair(new ItemStack(ContentItems.SYRINGE_PIG), new ItemStack(ContentItems.SAMPLE_PIG)),
                pair(new ItemStack(ContentItems.SYRINGE_HORSE), new ItemStack(ContentItems.SAMPLE_HORSE)),
                pair(new ItemStack(ContentItems.SYRINGE_SPIDER), new ItemStack(ContentItems.SAMPLE_SPIDER)),
                pair(new ItemStack(ContentItems.SYRINGE_SLIME), new ItemStack(ContentItems.SAMPLE_SLIME)),
                pair(new ItemStack(ContentItems.SYRINGE_ZOMBIE), new ItemStack(ContentItems.SAMPLE_ZOMBIE)));
        }
        return recipes;
    }

    private static MachineRecipe pair(ItemStack syringe, ItemStack sample) {
        return new MachineRecipe(sample, syringe);
    }

    public static List<MachineRecipe> getRecipes() {
        return MachineRecipes.copyRecipes(recipes());
    }

    public static ItemStack getOutputByItemStack(ItemStack stack) {
        return MachineRecipes.getOutputByItemStack(stack, recipes());
    }

    public static MachineRecipe find(ItemStack stack) {
        return MachineRecipes.find(stack, recipes());
    }

    public static boolean isValidInput(ItemStack stack) {
        return MachineRecipes.isValidInput(stack, recipes());
    }

    private BioreactorRecipes() {
    }
}
