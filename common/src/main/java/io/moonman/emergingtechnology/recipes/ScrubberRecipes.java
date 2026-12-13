package io.moonman.emergingtechnology.recipes;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.ModFluidIds;

import java.util.List;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * The Scrubber accepts Biochar as a boost item (consumed for extra gas) and
 * recognises CO2 gases by registry path. Ported from the 1.12.2 original.
 */
public final class ScrubberRecipes {

    private static final List<String> GAS_NAMES = List.of(ModFluidIds.CARBON_DIOXIDE_PATH, "carbon_dioxide", "co2");

    // A disabled scrubber keeps scrubbing air (it has no item input), but
    // accepts no new boost items.
    public static boolean isBoostInput(ItemStack itemStack) {
        return !MachineConfig.scrubberDisabled() && !itemStack.isEmpty() && itemStack.is(MachineContent.BIOCHAR_ITEM);
    }

    public static boolean isValidGas(Identifier fluidId) {
        if (fluidId == null) {
            return false;
        }

        String path = fluidId.getPath();

        for (String gas : GAS_NAMES) {
            if (gas.equalsIgnoreCase(path)) {
                return true;
            }
        }

        return false;
    }

    private ScrubberRecipes() {
    }
}
