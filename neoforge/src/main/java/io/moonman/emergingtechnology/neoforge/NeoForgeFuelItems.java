package io.moonman.emergingtechnology.neoforge;

import javax.annotation.Nullable;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.FuelValues;

// Furnace fuel items (stable getBurnTime values): biomass 1600, shredded
// plant 800. The factory functions are swapped into MachineHooks during mod
// construction so the shared common items become these subclasses on NeoForge.
public final class NeoForgeFuelItems {
    public static Item biomass(Item.Properties properties) {
        return new Item(properties) {
            @Override
            public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType, @Nullable FuelValues fuelValues) {
                return 1600;
            }
        };
    }

    public static Item shreddedPlant(Item.Properties properties) {
        return new Item(properties) {
            @Override
            public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType, @Nullable FuelValues fuelValues) {
                return 800;
            }
        };
    }

    private NeoForgeFuelItems() {
    }
}
