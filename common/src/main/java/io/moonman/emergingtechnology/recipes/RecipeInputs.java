package io.moonman.emergingtechnology.recipes;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public final class RecipeInputs {
    public static List<ItemStack> resolveDisplay(Ingredient ingredient, ContextMap context) {
        List<ItemStack> displayed = ingredient.display().resolveForStacks(context);
        if (!displayed.isEmpty() || ingredient.isEmpty()) {
            return displayed;
        }
        // Some custom ingredients have no display contents, and tag displays
        // require registries in the context. Preserve those inputs by testing
        // concrete registry items instead of dropping the recipe.
        return resolveAccepted(ingredient);
    }

    public static List<ItemStack> resolveAccepted(Ingredient ingredient) {
        if (ingredient.isEmpty()) {
            return List.of();
        }
        List<ItemStack> resolved = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack candidate = new ItemStack(item);
            if (ingredient.test(candidate)) {
                resolved.add(candidate);
            }
        }
        return resolved;
    }

    private RecipeInputs() {
    }
}
