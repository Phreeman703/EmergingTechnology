package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentItems;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Tissue Scaffolder: plastic tissue scaffold + tissue sample -> the tissue's
 * synthetic product. Ported from the 1.12.2 original; the 7 base tissue
 * recipes are static (the samples never wear out — only the scaffold is
 * consumed, 1:1 with the stable ScaffolderTile flow).
 */
public final class ScaffolderRecipes {

    private static final List<MachineRecipe> RECIPES = List.of(
        new MachineRecipe(new ItemStack(ContentItems.SYNTHETIC_COW_RAW), new ItemStack(ContentItems.SAMPLE_COW)),
        new MachineRecipe(new ItemStack(ContentItems.SYNTHETIC_CHICKEN_RAW), new ItemStack(ContentItems.SAMPLE_CHICKEN)),
        new MachineRecipe(new ItemStack(ContentItems.SYNTHETIC_PIG_RAW), new ItemStack(ContentItems.SAMPLE_PIG)),
        new MachineRecipe(new ItemStack(ContentItems.SYNTHETIC_LEATHER), new ItemStack(ContentItems.SAMPLE_HORSE)),
        new MachineRecipe(new ItemStack(ContentItems.SYNTHETIC_SILK), new ItemStack(ContentItems.SAMPLE_SPIDER)),
        new MachineRecipe(new ItemStack(ContentItems.SYNTHETIC_SLIME), new ItemStack(ContentItems.SAMPLE_SLIME)),
        new MachineRecipe(new ItemStack(Items.ROTTEN_FLESH), new ItemStack(ContentItems.SAMPLE_ZOMBIE)));

    public static List<MachineRecipe> recipes() {
        return MachineRecipes.copyRecipes(disabled() ? List.of() : RECIPES);
    }

    // Disabled machines process nothing: every query sees an empty table.
    private static boolean disabled() {
        return MachineConfig.scaffolderDisabled();
    }

    public static ItemStack getOutputByItemStack(ItemStack itemStack) {
        if (disabled()) {
            return ItemStack.EMPTY;
        }
        return MachineRecipes.getOutputByItemStack(itemStack, RECIPES);
    }

    public static MachineRecipe find(ItemStack itemStack) {
        if (disabled()) {
            return null;
        }
        return MachineRecipes.find(itemStack, RECIPES);
    }

    public static boolean isValidInput(ItemStack itemStack) {
        return !disabled() && MachineRecipes.isValidInput(itemStack, RECIPES);
    }

    public static boolean isItemStackValidScaffold(ItemStack itemStack) {
        return !disabled() && !itemStack.isEmpty() && itemStack.is(ContentItems.PLASTIC_TISSUE_SCAFFOLD);
    }

    private ScaffolderRecipes() {
    }
}
