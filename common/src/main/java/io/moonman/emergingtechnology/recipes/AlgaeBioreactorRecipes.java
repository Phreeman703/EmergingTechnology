package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentItems;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.jspecify.annotations.Nullable;

/**
 * Algae Bioreactor recipes: algae or slimeballs grow into more algae using
 * water (or nutrient fluid) and CO2 gas. Slimeball equivalents: the vanilla
 * slimeball AND the mod's synthetic slime (1.12 matched both via the
 * ore-dict "slimeball" — restored as explicit recipes in beta.76).
 */
public final class AlgaeBioreactorRecipes {

    private static @Nullable List<MachineRecipe> RECIPES = null;

    private static List<MachineRecipe> recipes() {
        // Disabled machines process nothing: queries see an empty table.
        if (MachineConfig.algaeBioreactorDisabled()) {
            return List.of();
        }
        if (RECIPES == null) {
            build();
        }
        return RECIPES;
    }

    public static List<MachineRecipe> getRecipes() {
        return MachineRecipes.copyRecipes(recipes());
    }

    public static ItemStack getOutputByItemStack(ItemStack itemStack) {
        MachineRecipe recipe = MachineRecipes.find(itemStack, recipes());
        return recipe == null ? ItemStack.EMPTY : recipe.getOutput().copy();
    }

    public static MachineRecipe find(ItemStack itemStack) {
        return MachineRecipes.find(itemStack, recipes());
    }

    public static boolean isValidInput(ItemStack itemStack) {
        return !itemStack.isEmpty() && MachineRecipes.find(itemStack, recipes()) != null;
    }

    private static void build() {
        RECIPES = List.of(
            // 1 algae -> 2 algae
            new MachineRecipe(new ItemStack(ContentItems.ALGAE, 2), new ItemStack(ContentItems.ALGAE, 1)),
            // 1 vanilla slimeball -> 4 algae
            new MachineRecipe(new ItemStack(ContentItems.ALGAE, 4), new ItemStack(Items.SLIME_BALL, 1)),
            // 1 synthetic slime -> 4 algae (the 1.12 ore-dict twin of the vanilla ball)
            new MachineRecipe(new ItemStack(ContentItems.ALGAE, 4), new ItemStack(ContentItems.SYNTHETIC_SLIME, 1)));
    }

    private AlgaeBioreactorRecipes() {
    }
}
