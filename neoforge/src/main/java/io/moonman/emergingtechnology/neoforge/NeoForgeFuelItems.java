package io.moonman.emergingtechnology.neoforge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

// Furnace fuel items (stable burn times): biomass 1600, shredded plant 800.
// The factory functions are swapped into MachineHooks during mod construction.
public final class NeoForgeFuelItems {
    public static Item biomass(Item.Properties properties) {
        return cookingFuel(properties, 1600);
    }

    public static Item shreddedPlant(Item.Properties properties) {
        return cookingFuel(properties, 800);
    }

    private static Item cookingFuel(Item.Properties properties, int burnTime) {
        return new Item(properties.component(DataComponents.COOKING_FUEL,
            new CookingFuel(new ResolvableInt.Constant(burnTime), new ResolvableFloat.Constant(1.0F))));
    }

    private NeoForgeFuelItems() {
    }
}
