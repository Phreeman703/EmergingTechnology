package io.moonman.emergingtechnology.recipes;

import net.minecraft.world.item.ItemStack;

// A simple machine recipe: one input item → one output item.
// Ported from the stable MachineRecipe (ore dictionary support dropped).
public class MachineRecipe {
    private final ItemStack output;
    private final ItemStack input;

    public MachineRecipe(ItemStack output, ItemStack input) {
        this.output = output;
        this.input = input;
    }

    public ItemStack getInput() {
        return input;
    }

    public ItemStack getOutput() {
        return output;
    }

    public boolean matchesInput(ItemStack stack) {
        return !stack.isEmpty() && input.is(stack.getItem());
    }
}
