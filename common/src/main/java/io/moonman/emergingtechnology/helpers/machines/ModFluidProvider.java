package io.moonman.emergingtechnology.helpers.machines;

import io.moonman.emergingtechnology.fluid.ModFluidIds;

import java.util.List;

import net.minecraft.resources.Identifier;

import org.jspecify.annotations.Nullable;

/**
 * The fluid registry for the Hydroponic Grow Bed: water, lava and the mod's
 * nutrient fluid. Ported from the 1.12.2 original (base fluids only;
 * recognition goes through the modern fluid registry paths).
 */
public final class ModFluidProvider {

    public static final int WATER_ID = 1;
    public static final int LAVA_ID = 2;
    public static final int NUTRIENT_ID = 3;

    public static final int BASE_FLUID_COUNT = 3;

    private static @Nullable List<ModFluid> ALL_FLUIDS = null;

    public static List<ModFluid> getAllFluids() {
        if (ALL_FLUIDS == null) {
            build();
        }
        return ALL_FLUIDS;
    }

    private static void build() {
        String[] waterPlants = new String[] {};
        String[] lavaPlants = new String[] { "minecraft:nether_wart" };

        ALL_FLUIDS = List.of(
            new ModFluid(WATER_ID, ModFluidIds.WATER_PATH, 0, waterPlants, 0),
            new ModFluid(LAVA_ID, ModFluidIds.LAVA_PATH, 0, lavaPlants, 5),
            new ModFluid(NUTRIENT_ID, ModFluidIds.NUTRIENT_PATH, 5, waterPlants, 15));
    }

    /**
     * Compares a fluid id against a registry name, tolerating the modern
     * _flowing/_source suffixes (1.12 fluids had flat names).
     */
    private static boolean matchesFluid(Identifier fluidId, String name) {
        String path = fluidId.getPath();
        return path.equalsIgnoreCase(name)
            || path.equalsIgnoreCase(name + "_flowing")
            || path.equalsIgnoreCase(name + "_source");
    }

    public static boolean fluidExists(Identifier fluidId) {
        return getFluidByFluidId(fluidId) != null;
    }

    public static @Nullable ModFluid getFluidById(int id) {
        for (ModFluid fluid : getAllFluids()) {
            if (id == fluid.id) {
                return fluid;
            }
        }
        return null;
    }

    public static @Nullable ModFluid getFluidByFluidId(@Nullable Identifier fluidId) {
        if (fluidId == null) {
            return null;
        }

        for (ModFluid candidate : getAllFluids()) {
            if (matchesFluid(fluidId, candidate.name)) {
                return candidate;
            }
        }

        return null;
    }

    public static int getGrowthProbabilityForFluid(Identifier fluidId) {
        ModFluid fluid = getFluidByFluidId(fluidId);
        return fluid == null ? 0 : fluid.growthModifier;
    }

    public static int getSpecificPlantGrowthBoostFromFluidId(Identifier fluidId, String plantName) {
        ModFluid fluid = getFluidByFluidId(fluidId);

        if (fluid == null || fluid.allPlants) {
            return 0;
        }

        // Accept both "wheat" and "minecraft:wheat" — the 1.12 data entries are
        // namespaced while some callers pass bare registry paths.
        for (String plant : fluid.plants) {
            String plantPath = plant.contains(":") ? plant.substring(plant.indexOf(':') + 1) : plant;
            String callerPath = plantName.contains(":") ? plantName.substring(plantName.indexOf(':') + 1) : plantName;
            if (callerPath.equalsIgnoreCase(plantPath)) {
                return fluid.boostModifier;
            }
        }

        return 0;
    }

    private ModFluidProvider() {
    }
}
