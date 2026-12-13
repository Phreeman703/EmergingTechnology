package io.moonman.emergingtechnology.helpers.machines.classes;

import net.minecraft.world.item.ItemStack;

/**
 * Used by the Aquaponic Helper to handle fish breeding.
 * Ported from the 1.12.2 original.
 */
public class FishPair {

    public final ItemStack itemStack;
    public int quantity = 0;

    public FishPair(ItemStack stack) {
        this.itemStack = stack.copy();
        this.quantity = stack.getCount();
    }

    public boolean canAdd(ItemStack itemStack) {
        return ItemStack.isSameItemSameComponents(this.itemStack, itemStack);
    }

    public void add(int quantity) {
        this.quantity += quantity;
    }
}
