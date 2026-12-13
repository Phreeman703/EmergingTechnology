package io.moonman.emergingtechnology.helpers.machines;

/**
 * A fluid the Hydroponic Grow Bed recognises: water, lava and the mod's
 * nutrient fluid. Ported from the 1.12.2 original (allPlants =
 * plants.length == 0; base fluids carry their crop lists 1:1 — lava boosts
 * nether wart, nutrient boosts everything).
 */
public class ModFluid {

    public int id;
    public String name;
    public int growthModifier;
    public boolean allPlants;
    public String[] plants;
    public int boostModifier;

    public ModFluid(int id, String name, int growthModifier, String[] plants, int boostModifier) {
        this.id = id;
        this.name = name;
        this.growthModifier = growthModifier;
        this.allPlants = plants.length == 0;
        this.plants = plants;
        this.boostModifier = boostModifier;
    }
}
