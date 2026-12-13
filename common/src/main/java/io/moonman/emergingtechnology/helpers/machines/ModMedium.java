package io.moonman.emergingtechnology.helpers.machines;

/**
 * A growth medium for the Hydroponic Grow Bed (dirt, sand, gravel, clay,
 * clay ball, biochar). Ported from the 1.12.2 original (allPlants =
 * plants.length == 0, kept 1:1: base media have empty lists, so their
 * specific boosts are always 0).
 */
public class ModMedium {

    public int id;
    public String name;
    public int waterUsage;
    public int growthModifier;
    public int destroyChance;

    public int boostModifier;
    public boolean allPlants;
    public String[] plants;

    public ModMedium(int id, String name, int waterUsage, int growthModifier, String[] plants, int boostModifier, int destroyChance) {
        this.id = id;
        this.name = name;
        this.waterUsage = waterUsage;
        this.growthModifier = growthModifier;
        this.destroyChance = destroyChance;

        this.boostModifier = boostModifier;
        this.allPlants = plants.length == 0;
        this.plants = plants;
    }
}
