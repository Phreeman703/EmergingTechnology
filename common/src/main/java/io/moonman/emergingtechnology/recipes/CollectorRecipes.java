package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentItems;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

// What the Waste Collector can fish out of the ocean. Ported from the stable
// CollectorRecipes 1:1 (third-party mod junk dropped there already).
public final class CollectorRecipes {

    private static final List<MachineRecipe> RECIPES = new ArrayList<>();

    private static boolean built = false;

    public static void ensureBuilt() {
        if (built) {
            return;
        }
        built = true;

        RECIPES.add(new MachineRecipe(new ItemStack(ContentItems.PAPER_WASTE), ItemStack.EMPTY));
        RECIPES.add(new MachineRecipe(new ItemStack(ContentItems.PLASTIC_WASTE), ItemStack.EMPTY));
        RECIPES.add(new MachineRecipe(new ItemStack(ContentItems.ALGAE), ItemStack.EMPTY));
    }

    public static List<MachineRecipe> getRecipes() {
        if (MachineConfig.collectorDisabled()) {
            return List.of();
        }
        ensureBuilt();
        return MachineRecipes.copyRecipes(RECIPES);
    }

    // A disabled collector recovers nothing from the water.
    public static ItemStack getRandomRecoveredItemStack() {
        return getRandomRecoveredItemStack(RandomSource.create());
    }

    public static ItemStack getRandomRecoveredItemStack(RandomSource random) {
        if (MachineConfig.collectorDisabled()) {
            return ItemStack.EMPTY;
        }
        ensureBuilt();
        return RECIPES.get(random.nextInt(RECIPES.size())).getOutput().copy();
    }

    private CollectorRecipes() {
    }
}
