package io.moonman.emergingtechnology.forge;

import javax.annotation.Nullable;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

// Furnace fuel items (stable getBurnTime values): biomass 1600, shredded
// plant 800. The factory functions are swapped into MachineHooks during mod
// construction so the shared common items become these subclasses on Forge.
public final class ForgeFuelItems {
    public static Item biomass(Item.Properties properties) {
        return new Item(properties) {
            @Override
            public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
                return 1600;
            }
        };
    }

    public static Item shreddedPlant(Item.Properties properties) {
        return new Item(properties) {
            @Override
            public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
                return 800;
            }
        };
    }

    private ForgeFuelItems() {
    }
}
