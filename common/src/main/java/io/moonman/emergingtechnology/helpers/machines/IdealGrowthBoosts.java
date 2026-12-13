package io.moonman.emergingtechnology.helpers.machines;

import io.moonman.emergingtechnology.config.MachineConfig;

/**
 * Configurable crop-specific growth boosts for media and grow light bulbs.
 * Plant registry paths are matched against the values returned by PlantHelper.
 */
public final class IdealGrowthBoosts {
    private static final String PLANT_WHEAT = "wheat";
    private static final String PLANT_CARROTS = "carrots";
    private static final String PLANT_SUGAR_CANE = "sugar_cane";
    private static final String PLANT_POTATOES = "potatoes";
    private static final String PLANT_BEETROOTS = "beetroots";
    private static final String PLANT_CACTUS = "cactus";
    private static final String PLANT_MELON = "melon_stem";
    private static final String PLANT_PUMPKIN = "pumpkin_stem";
    private static final String PLANT_NETHER_WART = "nether_wart";

    private IdealGrowthBoosts() {
    }

    /**
     * Boost a specific grow light bulb gives to a specific crop.
     *
     * @param bulbId    bulb id (1 red, 2 green, 3 blue, 4 purple/UV,
     *                  5 vanilla glowstone)
     * @param plantPath plant block registry path (see PlantHelper)
     */
    public static int forBulb(int bulbId, String plantPath) {
        return switch (bulbId) {
            case 1 -> forGroup("red_bulb", plantPath);
            case 2 -> forGroup("green_bulb", plantPath);
            case 3 -> forGroup("blue_bulb", plantPath);
            case 4 -> forGroup("uv_bulb", plantPath);
            default -> 0;
        };
    }

    /**
     * Boost a specific growth medium gives to a specific crop.
     *
     * @param mediumId  growth medium id (1 dirt, 2 sand, 3 gravel, 4 clay,
     *                  5 clay ball, 6 biochar block)
     * @param plantPath plant block registry path (see PlantHelper)
     */
    public static int forMedium(int mediumId, String plantPath) {
        return switch (mediumId) {
            case 1 -> forGroup("dirt", plantPath);
            case 2 -> forGroup("sand", plantPath);
            case 3 -> forGroup("gravel", plantPath);
            case 4, 5 -> forGroup("clay", plantPath);
            case 6 -> forGroup("biochar", plantPath);
            default -> 0;
        };
    }

    private static int forGroup(String group, String plantPath) {
        return switch (plantPath) {
            case PLANT_WHEAT -> MachineConfig.idealGrowthBoost(group, "wheat");
            case PLANT_CARROTS -> MachineConfig.idealGrowthBoost(group, "carrots");
            case PLANT_POTATOES -> MachineConfig.idealGrowthBoost(group, "potatoes");
            case PLANT_BEETROOTS -> MachineConfig.idealGrowthBoost(group, "beetroot");
            case PLANT_SUGAR_CANE -> MachineConfig.idealGrowthBoost(group, "sugarcane");
            case PLANT_CACTUS -> MachineConfig.idealGrowthBoost(group, "cactus");
            case PLANT_MELON -> MachineConfig.idealGrowthBoost(group, "melon");
            case PLANT_PUMPKIN -> MachineConfig.idealGrowthBoost(group, "pumpkin");
            case PLANT_NETHER_WART -> MachineConfig.idealGrowthBoost(group, "netherWart");
            default -> 0;
        };
    }
}
