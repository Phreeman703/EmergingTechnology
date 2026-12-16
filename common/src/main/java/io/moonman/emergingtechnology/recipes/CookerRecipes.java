package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentItems;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;

// Cooker recipes: synthetic meats + algae bar, plus a mirror of every vanilla
// smelting recipe whose input is edible (the solar cooker is a food cooker).
// Ported from the stable CookerRecipes 1:1 — the vanilla RecipeManager mirror
// needs a Level, so the table builds on the machine's first cycle.
public final class CookerRecipes {
    private static final List<MachineRecipe> RECIPES = new ArrayList<>();

    // Disabled machines process nothing: every query sees an empty table.
    private static boolean disabled() {
        return MachineConfig.cookerDisabled();
    }

    public static List<MachineRecipe> getSyntheticRecipes() {
        if (disabled()) {
            return List.of();
        }
        return MachineRecipes.copyRecipes(List.of(
            new MachineRecipe(new ItemStack(ContentItems.SYNTHETIC_COW_COOKED), new ItemStack(ContentItems.SYNTHETIC_COW_RAW)),
            new MachineRecipe(new ItemStack(ContentItems.SYNTHETIC_PIG_COOKED), new ItemStack(ContentItems.SYNTHETIC_PIG_RAW)),
            new MachineRecipe(new ItemStack(ContentItems.SYNTHETIC_CHICKEN_COOKED), new ItemStack(ContentItems.SYNTHETIC_CHICKEN_RAW)),
            new MachineRecipe(new ItemStack(ContentItems.ALGAE_BAR_COOKED), new ItemStack(ContentItems.ALGAE_BAR_RAW))));
    }

    public static boolean canCookItemStack(ItemStack stack) {
        return !disabled() && MachineRecipes.isValidInput(stack, RECIPES);
    }

    public static MachineRecipe find(ItemStack stack) {
        if (disabled()) {
            return null;
        }
        return MachineRecipes.find(stack, RECIPES);
    }

    public static ItemStack getOutputByItemStack(ItemStack stack) {
        if (disabled()) {
            return ItemStack.EMPTY;
        }
        return MachineRecipes.getOutputByItemStack(stack, RECIPES);
    }

    // Builds the recipe table on first use: the synthetic foods, plus a mirror
    // of every vanilla smelting recipe whose INPUT is edible (1.12 filtered by
    // EnumAction.EAT — ItemStack#isEdible is the modern equivalent).
    public static void ensureBuilt(Level level) {
        if (!RECIPES.isEmpty() || level == null) {
            return;
        }

        // Synthetic foods
        RECIPES.add(new MachineRecipe(new ItemStack(ContentItems.SYNTHETIC_COW_COOKED), new ItemStack(ContentItems.SYNTHETIC_COW_RAW)));
        RECIPES.add(new MachineRecipe(new ItemStack(ContentItems.SYNTHETIC_PIG_COOKED), new ItemStack(ContentItems.SYNTHETIC_PIG_RAW)));
        RECIPES.add(new MachineRecipe(new ItemStack(ContentItems.SYNTHETIC_CHICKEN_COOKED), new ItemStack(ContentItems.SYNTHETIC_CHICKEN_RAW)));
        RECIPES.add(new MachineRecipe(new ItemStack(ContentItems.ALGAE_BAR_COOKED), new ItemStack(ContentItems.ALGAE_BAR_RAW)));

        // Vanilla furnace mirror: every smelting recipe whose input is edible,
        // expanded per concrete input item so matching works per item.
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        for (var holder : serverLevel.recipeAccess().getRecipes()) {
            if (!(holder.value() instanceof SmeltingRecipe smelting)) {
                continue;
            }

            smelting.input().items()
                .map(Holder::value)
                .forEach(item -> {
                    ItemStack input = new ItemStack(item);
                    if (input.isEmpty() || !input.has(DataComponents.CONSUMABLE)) {
                        return; // the cooker is a food cooker — edible inputs only (1:1 with 1.12)
                    }
                    ItemStack result = smelting.assemble(new SingleRecipeInput(input));
                    if (!result.isEmpty()) {
                        RECIPES.add(new MachineRecipe(result.copy(), input.copy()));
                    }
                });
        }
    }

    private CookerRecipes() {
    }
}
