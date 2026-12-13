package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Aquaponic fish inputs. The fluid output is produced from the number of fish,
 * so these recipes are used for input matching rather than item output lookup.
 */
public final class AquaponicRecipes {

    private static final List<MachineRecipe> RECIPES = List.of(
        fishRecipe(new ItemStack(Items.COD)),
        fishRecipe(new ItemStack(Items.SALMON)),
        fishRecipe(new ItemStack(Items.TROPICAL_FISH)),
        fishRecipe(new ItemStack(Items.PUFFERFISH))
    );

    private static MachineRecipe fishRecipe(ItemStack fish) {
        return new MachineRecipe(fish.copy(), fish);
    }

    public static List<MachineRecipe> recipes() {
        return RECIPES;
    }

    // A disabled controller accepts no new fish; fish already inside keep
    // producing nutrient (the placed-machine semantics of the original).
    public static boolean isValidInput(ItemStack itemStack) {
        return !MachineConfig.aquaponicDisabled() && isFish(itemStack);
    }

    public static boolean isFish(ItemStack itemStack) {
        return MachineRecipes.isValidInput(itemStack, RECIPES);
    }

    private AquaponicRecipes() {
    }
}
