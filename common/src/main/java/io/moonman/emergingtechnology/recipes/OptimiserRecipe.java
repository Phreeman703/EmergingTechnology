package io.moonman.emergingtechnology.recipes;

import net.minecraft.world.item.ItemStack;

// Maps a circuit item to its core count for the Optimiser. Ported from the
// stable OptimiserRecipe 1:1.
public class OptimiserRecipe {

    private final ItemStack input;
    private final int cores;

    public OptimiserRecipe(ItemStack input, int cores) {
        this.input = input;
        this.cores = cores;
    }

    public ItemStack getInput() {
        return this.input;
    }

    public int getCores() {
        return this.cores;
    }

    public boolean matchesInput(ItemStack stack) {
        return !stack.isEmpty() && this.input.is(stack.getItem());
    }
}
