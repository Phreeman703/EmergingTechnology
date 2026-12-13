package io.moonman.emergingtechnology.recipes;

import net.minecraft.world.item.ItemStack;

// A programmable Fabricator recipe: indexed, prints output for a filament
// cost. Ported from the stable FabricatorRecipe 1:1.
public class FabricatorRecipe {

    private final ItemStack output;
    private final ItemStack input;

    public final int id;
    public final int cost;

    public FabricatorRecipe(int id, ItemStack output, ItemStack input) {
        this.output = output;
        this.input = input;
        this.id = id;
        this.cost = input.getCount();
    }

    public ItemStack getInput() {
        return this.input;
    }

    public ItemStack getOutput() {
        return this.output;
    }
}
