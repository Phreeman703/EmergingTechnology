package io.moonman.emergingtechnology.helpers.machines;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MachineConfig;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Provides useful methods for the Hydroponic Grow Bed.
 * Ported from the 1.12.2 original, including the per-crop ideal growth boost
 * tables (medium type x crop type and bulb x crop type — see
 * {@link IdealGrowthBoosts}); the "specific plant" boosts for base media and
 * bulbs work 1:1 with the original.
 */
public class HydroponicHelper {

    // A disabled bed accepts no new medium; a medium already placed keeps
    // boosting (the placed-machine semantics of the original).
    public static boolean isItemStackValid(ItemStack itemStack) {
        return !MachineConfig.growBedDisabled() && ModMediumProvider.mediumExists(itemStack);
    }

    public static boolean isFluidValid(Identifier fluidId) {
        return ModFluidProvider.fluidExists(fluidId);
    }

    public static int getGrowthMediaIdFromStack(ItemStack itemStack) {
        return ModMediumProvider.getMediumIdFromItemStack(itemStack);
    }

    public static int getGrowthProbabilityForMedium(ItemStack medium) {
        return ModMediumProvider.getGrowthProbabilityForMediumById(getGrowthMediaIdFromStack(medium));
    }

    public static int getDestroyProbabilityForMedium(ItemStack medium) {
        return ModMediumProvider.getDestroyProbabilityForMediumById(getGrowthMediaIdFromStack(medium));
    }

    public static int getFluidUseForMedium(int id) {
        return ModMediumProvider.getFluidUsageForMediumById(id);
    }

    public static int getGrowthProbabilityForFluid(Identifier fluidId) {
        return ModFluidProvider.getGrowthProbabilityForFluid(fluidId);
    }

    public static int getSpecificPlantGrowthBoostForFluidId(Identifier fluidId, String plantName) {

        // Nether wart planted over lava gets a big boost (name format-agnostic:
        // compare the registry path with and without the namespace)
        ModFluid fluid = ModFluidProvider.getFluidByFluidId(fluidId);

        if (fluid != null && fluid.id == ModFluidProvider.LAVA_ID
            && plantName.toLowerCase().endsWith("nether_wart")) {
            return MachineConfig.current().getInt(AdapterConfigSchema.SECTION_GROWBED, "lavaGrowthBoost");
        }

        return ModFluidProvider.getSpecificPlantGrowthBoostFromFluidId(fluidId, plantName);
    }

    // Ideal growth boost tables (medium x crop) - 1:1 defaults of the 1.12
    // IdealGrowthBoost* configs, see IdealGrowthBoosts.
    public static int getSpecificPlantGrowthBoostForId(int id, String plantName) {
        return ModMediumProvider.getSpecificPlantGrowthBoostForId(id, plantName);
    }

    private HydroponicHelper() {
    }
}
