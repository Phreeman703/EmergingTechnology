package io.moonman.emergingtechnology.config;


// Adapter-layer config schema. Kept in a separate class with no references to
// the content classes: touching the content classes during the mod constructor
// phase would eagerly create block instances after the Forge registry freeze.
public final class AdapterConfigSchema {
    // Section names of the config schema; the platform config adapters and
    // the runtime accessors read values through the same names.
    public static final String SECTION_GROWBED = "growbed";
    public static final String SECTION_ELECTRICS = "electrics";
    public static final String SECTION_GROWLIGHT = "growlight";
    public static final String SECTION_BOOSTS = "boosts";
    public static final String SECTION_SYNTHETIC_FOOD = "syntheticfood";
    public static final String SECTION_ALGAE_BIOREACTOR = "algaebioreactor";
    public static final String SECTION_SCRUBBER = "scrubber";
    public static final String SECTION_NOZZLES = "nozzles";
    public static final String SECTION_INJECTOR = "injector";
    public static final String SECTION_AQUAPONIC = "aquaponic";
    public static final String SECTION_DIFFUSER = "diffuser";
    public static final String SECTION_COOKER = "cooker";
    public static final String SECTION_PROCESSOR = "processor";
    public static final String SECTION_HARVESTER = "harvester";
    public static final String SECTION_COLLECTOR = "collector";
    public static final String SECTION_BIOREACTOR = "bioreactor";
    public static final String SECTION_SHREDDER = "shredder";
    public static final String SECTION_SCAFFOLDER = "scaffolder";
    public static final String SECTION_FABRICATOR = "fabricator";
    public static final String SECTION_BIOMASS = "biomass";
    public static final String SECTION_SPEAKER = "speaker";
    public static final String SECTION_FILLER = "filler";
    public static final String SECTION_ADAPTER = "adapter";
    public static final String SECTION_WORLDGEN = "worldgen";
    public static final String PARAM_DISABLED = "disabled";
    public static final String PARAM_TEST_VALUE = "testValue";
    public static final String PARAM_ENABLED = "enabled";
    public static final String PARAM_GENERATE_OVERWORLD = "generateOverworld";
    public static final String PARAM_GENERATE_SAND = "generateSand";
    public static final String PARAM_GENERATE_DIRT = "generateDirt";
    public static final String PARAM_GENERATE_GRAVEL = "generateGravel";
    public static final String PARAM_SAND_BIOME_RESTRICTION = "sandBiomeRestriction";
    public static final String PARAM_SAND_MIN_VEIN_SIZE = "sandMinVeinSize";
    public static final String PARAM_SAND_MAX_VEIN_SIZE = "sandMaxVeinSize";
    public static final String PARAM_SAND_CHANCES_TO_SPAWN = "sandChancesToSpawn";
    public static final String PARAM_SAND_MIN_Y = "sandMinY";
    public static final String PARAM_SAND_MAX_Y = "sandMaxY";
    public static final String PARAM_DIRT_BIOME_RESTRICTION = "dirtBiomeRestriction";
    public static final String PARAM_DIRT_MIN_VEIN_SIZE = "dirtMinVeinSize";
    public static final String PARAM_DIRT_MAX_VEIN_SIZE = "dirtMaxVeinSize";
    public static final String PARAM_DIRT_CHANCES_TO_SPAWN = "dirtChancesToSpawn";
    public static final String PARAM_DIRT_MIN_Y = "dirtMinY";
    public static final String PARAM_DIRT_MAX_Y = "dirtMaxY";
    public static final String PARAM_GRAVEL_BIOME_RESTRICTION = "gravelBiomeRestriction";
    public static final String PARAM_GRAVEL_MIN_VEIN_SIZE = "gravelMinVeinSize";
    public static final String PARAM_GRAVEL_MAX_VEIN_SIZE = "gravelMaxVeinSize";
    public static final String PARAM_GRAVEL_CHANCES_TO_SPAWN = "gravelChancesToSpawn";
    public static final String PARAM_GRAVEL_MIN_Y = "gravelMinY";
    public static final String PARAM_GRAVEL_MAX_Y = "gravelMaxY";
    public static final String PARAM_AQUAPONIC_FISH_BREED_PROBABILITY = "aquaponicFishBreedProbability";
    public static final String PARAM_DIFFUSER_BASE_BOOST_PROBABILITY = "diffuserBaseBoostProbability";

    private static final String[] BOOST_GROUPS = {
        "dirt", "sand", "gravel", "clay", "biochar", "red_bulb", "green_bulb", "blue_bulb", "uv_bulb"
    };
    private static final String[] BOOST_CROPS = {
        "wheat", "carrots", "potatoes", "beetroot", "sugarcane", "cactus", "melon", "pumpkin", "netherWart"
    };
    private static final int[][] BOOST_DEFAULTS = {
        {5, 5, 5, 0, 0, 0, 0, 0, 0},
        {0, 0, 0, 0, 10, 10, 0, 0, 0},
        {0, 10, 10, 10, 0, 0, 0, 0, 0},
        {10, 0, 0, 0, 0, 10, 0, 0, 0},
        {5, 5, 5, 5, 5, 5, 5, 5, 5},
        {0, 5, 0, 0, 0, 0, 0, 0, 0},
        {0, 0, 0, 0, 5, 0, 0, 0, 0},
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {5, 0, 0, 0, 0, 0, 0, 0, 0}
    };

    public static String idealBoostSection(String group) {
        return SECTION_BOOSTS + "." + group;
    }

    public static String idealBoostKey(String crop) {
        return crop + "AddedProbability";
    }

    public static final MultiloaderConfigSchema SCHEMA = new MultiloaderConfigSchema()
        .addInt(SECTION_ADAPTER, PARAM_TEST_VALUE, 1, 0, 1_000_000)
        .addBool(SECTION_ADAPTER, PARAM_ENABLED, true)
        // Biomass Generator
        .addBool(SECTION_BIOMASS, PARAM_DISABLED, false)
        .addInt(SECTION_BIOMASS, "energyGenerated", 250, 0, Integer.MAX_VALUE)
        .addInt(SECTION_BIOMASS, "timeTaken", 25, 0, Integer.MAX_VALUE)
        // Synthetic Food (read at eat time — values are config-dynamic)
        .addInt(SECTION_SYNTHETIC_FOOD, "chickenHunger", 6, 0, Integer.MAX_VALUE)
        .addDouble(SECTION_SYNTHETIC_FOOD, "chickenHungerSaturation", 1.66, 0, Double.MAX_VALUE)
        .addInt(SECTION_SYNTHETIC_FOOD, "porkchopHunger", 7, 0, Integer.MAX_VALUE)
        .addDouble(SECTION_SYNTHETIC_FOOD, "porkchopHungerSaturation", 1.82, 0, Double.MAX_VALUE)
        .addInt(SECTION_SYNTHETIC_FOOD, "beefHunger", 7, 0, Integer.MAX_VALUE)
        .addDouble(SECTION_SYNTHETIC_FOOD, "beefHungerSaturation", 1.82, 0, Double.MAX_VALUE)
        .addInt(SECTION_SYNTHETIC_FOOD, "algaeHunger", 5, 0, Integer.MAX_VALUE)
        .addDouble(SECTION_SYNTHETIC_FOOD, "algaeHungerSaturation", 1.28, 0, Double.MAX_VALUE)
        .addInt(SECTION_SYNTHETIC_FOOD, "drinkHunger", 7, 0, Integer.MAX_VALUE)
        .addDouble(SECTION_SYNTHETIC_FOOD, "drinkHungerSaturation", 1.82, 0, Double.MAX_VALUE)
        // Nutrient Injector
        .addBool(SECTION_INJECTOR, PARAM_DISABLED, false)
        .addInt(SECTION_INJECTOR, "energyBaseUsage", 40, 1, Integer.MAX_VALUE)
        .addInt(SECTION_INJECTOR, "waterBaseUsage", 60, 1, Integer.MAX_VALUE)
        .addInt(SECTION_INJECTOR, "fluidGenerated", 60, 1, Integer.MAX_VALUE)
        .addInt(SECTION_INJECTOR, "baseTimeTaken", 10, 1, Integer.MAX_VALUE)
        .addInt(SECTION_INJECTOR, "fluidTransferRate", 600, 1, Integer.MAX_VALUE)
        // Electrics — original generator defaults and bounds
        .addBool(SECTION_ELECTRICS, "solarDisabled", false)
        .addInt(SECTION_ELECTRICS, "solarEnergyGenerated", 50, 0, Integer.MAX_VALUE)
        .addBool(SECTION_ELECTRICS, "solarglassDisabled", false)
        .addInt(SECTION_ELECTRICS, "solarglassEnergyGenerated", 25, 0, Integer.MAX_VALUE)
        .addBool(SECTION_ELECTRICS, "windDisabled", false)
        .addInt(SECTION_ELECTRICS, "windEnergyGenerated", 35, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ELECTRICS, "windMinimumAirBlocks", 10, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ELECTRICS, "windMaxOptimalHeight", 150, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ELECTRICS, "windMinOptimalHeight", 75, 0, Integer.MAX_VALUE)
        .addBool(SECTION_ELECTRICS, "tidalDisabled", false)
        .addInt(SECTION_ELECTRICS, "tidalEnergyGenerated", 55, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ELECTRICS, "tidalMinimumWaterBlocks", 15, 0, 24)
        .addInt(SECTION_ELECTRICS, "tidalMaxOptimalDepth", 55, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ELECTRICS, "tidalMinOptimalDepth", 45, 0, Integer.MAX_VALUE)
        .addBool(SECTION_ELECTRICS, "piezoelectricDisabled", false)
        .addInt(SECTION_ELECTRICS, "piezoelectricEnergyGenerated", 1, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ELECTRICS, "piezoelectricStepCooldown", 10, 0, Integer.MAX_VALUE)
        .addBool(SECTION_ELECTRICS, "batteryDisabled", false)
        // Batch 3 — Algorithmic Optimiser (stable ElectricsConfig 1:1)
        .addBool(SECTION_ELECTRICS, "optimiserDisabled", false)
        .addInt(SECTION_ELECTRICS, "optimiserEnergyUsage", 25, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ELECTRICS, "optimiserWaterUsage", 15, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ELECTRICS, "optimiserRange", 15, 0, Integer.MAX_VALUE)
        // Batch 3 — Shredder
        .addBool(SECTION_SHREDDER, PARAM_DISABLED, false)
        .addInt(SECTION_SHREDDER, "shredderEnergyBaseUsage", 15, 0, Integer.MAX_VALUE)
        .addInt(SECTION_SHREDDER, "shredderBaseTimeTaken", 10, 0, Integer.MAX_VALUE)
        // Batch 3 — Processor
        .addBool(SECTION_PROCESSOR, PARAM_DISABLED, false)
        .addInt(SECTION_PROCESSOR, "processorEnergyBaseUsage", 15, 0, Integer.MAX_VALUE)
        .addInt(SECTION_PROCESSOR, "processorWaterBaseUsage", 15, 0, Integer.MAX_VALUE)
        .addInt(SECTION_PROCESSOR, "processorBaseTimeTaken", 20, 0, Integer.MAX_VALUE)
        // Batch 3 — Solar Cooker
        .addBool(SECTION_COOKER, PARAM_DISABLED, false)
        .addInt(SECTION_COOKER, "cookerBaseHeatLoss", 1, 0, Integer.MAX_VALUE)
        .addInt(SECTION_COOKER, "cookerBaseHeatGain", 3, 0, Integer.MAX_VALUE)
        .addInt(SECTION_COOKER, "cookerBaseTimeTaken", 75, 0, Integer.MAX_VALUE)
        .addInt(SECTION_COOKER, "cookerRequiredCookingHeat", 473, 0, Integer.MAX_VALUE)
        // Batch 4 — Fabricator (stable MachinesConfig 1:1)
        .addBool(SECTION_FABRICATOR, PARAM_DISABLED, false)
        .addInt(SECTION_FABRICATOR, "fabricatorEnergyBaseUsage", 25, 0, Integer.MAX_VALUE)
        .addInt(SECTION_FABRICATOR, "fabricatorBaseTimeTaken", 50, 0, Integer.MAX_VALUE)
        // Batch 4 — Tissue Bioreactor (stable MachinesConfig 1:1)
        .addBool(SECTION_BIOREACTOR, PARAM_DISABLED, false)
        .addInt(SECTION_BIOREACTOR, "bioreactorEnergyUsage", 35, 0, Integer.MAX_VALUE)
        .addInt(SECTION_BIOREACTOR, "bioreactorWaterUsage", 25, 0, Integer.MAX_VALUE)
        .addInt(SECTION_BIOREACTOR, "bioreactorBaseTimeTaken", 200, 0, Integer.MAX_VALUE)
        // Batch 4b — Algae Bioreactor (stable MachinesConfig 1:1)
        .addBool(SECTION_ALGAE_BIOREACTOR, PARAM_DISABLED, false)
        .addInt(SECTION_ALGAE_BIOREACTOR, "bioreactorEnergyUsage", 250, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ALGAE_BIOREACTOR, "bioreactorWaterUsage", 50, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ALGAE_BIOREACTOR, "bioreactorGasUsage", 10, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ALGAE_BIOREACTOR, "bioreactorBaseTimeTaken", 400, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ALGAE_BIOREACTOR, "growthRedBulbModifier", 2, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ALGAE_BIOREACTOR, "growthGreenBulbModifier", 4, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ALGAE_BIOREACTOR, "growthBlueBulbModifier", 8, 0, Integer.MAX_VALUE)
        .addInt(SECTION_ALGAE_BIOREACTOR, "growthPurpleBulbModifier", 16, 0, Integer.MAX_VALUE)
        // Batch 4b — Hydroponic Grow Light (stable HydroponicsConfig 1:1)
        .addBool(SECTION_GROWLIGHT, PARAM_DISABLED, false)
        .addInt(SECTION_GROWLIGHT, "lightBlockRange", 2, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWLIGHT, "lightBlockRangeDropoff", 0, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWLIGHT, "lightEnergyBaseUsage", 10, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWLIGHT, "growthRedBulbModifier", 1, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWLIGHT, "growthGreenBulbModifier", 2, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWLIGHT, "growthBlueBulbModifier", 4, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWLIGHT, "growthPurpleBulbModifier", 8, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWLIGHT, "energyRedBulbModifier", 2, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWLIGHT, "energyGreenBulbModifier", 3, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWLIGHT, "energyBlueBulbModifier", 4, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWLIGHT, "energyPurpleBulbModifier", 5, 0, Integer.MAX_VALUE)
        // CO2 Diffuser — original defaults and bounds
        .addBool(SECTION_DIFFUSER, PARAM_DISABLED, false)
        .addInt(SECTION_DIFFUSER, "diffuserEnergyBaseUsage", 100, 1, Integer.MAX_VALUE)
        .addInt(SECTION_DIFFUSER, "diffuserGasBaseUsage", 10, 1, Integer.MAX_VALUE)
        .addInt(SECTION_DIFFUSER, "diffuserBaseRange", 4, 1, 10)
        .addInt(SECTION_DIFFUSER, PARAM_DIFFUSER_BASE_BOOST_PROBABILITY, 5, 1, Integer.MAX_VALUE)
        // Water Filler — original transfer-rate bounds
        .addBool(SECTION_FILLER, PARAM_DISABLED, false)
        .addInt(SECTION_FILLER, "fillerFluidTransferRate", 250, 1, Integer.MAX_VALUE)
        // Hydroponic Grow Bed — original defaults and bounds
        .addBool(SECTION_GROWBED, PARAM_DISABLED, false)
        .addBool(SECTION_GROWBED, "growBedsRequireEnergy", false)
        .addInt(SECTION_GROWBED, "growBedsEnergyUsePerCycle", 10, 1, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "growBedWaterUsePerCycle", 10, 1, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "growBedWaterTransferRate", 100, 1, Integer.MAX_VALUE)
        .addBool(SECTION_GROWBED, "growBedDestroyMedia", false)
        .addInt(SECTION_GROWBED, "lavaGrowthBoost", 50, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "dirtGrowthModifier", 1, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "dirtFluidUsage", 5, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "dirtDestroyProbability", 2, 0, 999)
        .addInt(SECTION_GROWBED, "sandGrowthModifier", 4, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "sandFluidUsage", 10, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "sandDestroyProbability", 2, 0, 999)
        .addInt(SECTION_GROWBED, "gravelGrowthModifier", 2, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "gravelFluidUsage", 5, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "gravelDestroyProbability", 4, 0, 999)
        .addInt(SECTION_GROWBED, "clayGrowthModifier", 8, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "clayFluidUsage", 5, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "clayDestroyProbability", 1, 0, 999)
        .addInt(SECTION_GROWBED, "biocharGrowthModifier", 5, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "biocharFluidUsage", 1, 0, Integer.MAX_VALUE)
        .addInt(SECTION_GROWBED, "biocharDestroyProbability", 8, 0, 999)
        // beta.110 — Tissue Scaffolder (stable MachinesConfig.SCAFFOLDER 1:1)
        .addBool(SECTION_SCAFFOLDER, PARAM_DISABLED, false)
        .addInt(SECTION_SCAFFOLDER, "scaffolderEnergyUsage", 250, 0, Integer.MAX_VALUE)
        .addInt(SECTION_SCAFFOLDER, "scaffolderBaseTimeTaken", 200, 0, Integer.MAX_VALUE)
        // beta.110 — Smart Speaker (stable ElectricsConfig.SPEAKER 1:1; the
        // chat hooks themselves arrive with the plant-adapter pass). The
        // speaker flag was dropped with the unified disabled policy: the
        // silent block has nothing for it to disable; listenRadius stays
        // reserved for the future chat hooks.
        .addInt(SECTION_SPEAKER, "listenRadius", 15, 0, Integer.MAX_VALUE)
        // CO2 Scrubber — original defaults and bounds
        .addBool(SECTION_SCRUBBER, PARAM_DISABLED, false)
        .addInt(SECTION_SCRUBBER, "scrubberEnergyBaseUsage", 75, 1, Integer.MAX_VALUE)
        .addInt(SECTION_SCRUBBER, "scrubberWaterBaseUsage", 75, 1, Integer.MAX_VALUE)
        .addInt(SECTION_SCRUBBER, "scrubberGasGenerated", 50, 1, Integer.MAX_VALUE)
        .addInt(SECTION_SCRUBBER, "scrubberBaseTimeTaken", 100, 1, Integer.MAX_VALUE)
        .addInt(SECTION_SCRUBBER, "biocharBoostAmount", 100, 1, Integer.MAX_VALUE)
        // beta.112 — Harvester (stable HydroponicsConfig.HARVESTER 1:1)
        .addBool(SECTION_HARVESTER, PARAM_DISABLED, false)
        .addInt(SECTION_HARVESTER, "harvesterEnergyBaseUsage", 45, 0, Integer.MAX_VALUE)
        .addInt(SECTION_HARVESTER, "harvesterEnergyTransferRate", 450, 0, Integer.MAX_VALUE)
        // Aquaponic Controller — original defaults and bounds
        .addBool(SECTION_AQUAPONIC, PARAM_DISABLED, false)
        .addInt(SECTION_AQUAPONIC, "aquaponicEnergyBaseUsage", 40, 1, Integer.MAX_VALUE)
        .addInt(SECTION_AQUAPONIC, "aquaponicWaterBaseUsage", 60, 1, Integer.MAX_VALUE)
        .addInt(SECTION_AQUAPONIC, "aquaponicFluidGenerated", 60, 1, Integer.MAX_VALUE)
        .addInt(SECTION_AQUAPONIC, "aquaponicFluidTransferRate", 600, 1, Integer.MAX_VALUE)
        .addInt(SECTION_AQUAPONIC, PARAM_AQUAPONIC_FISH_BREED_PROBABILITY, 50, 0, 1_000_000)
        // Diffuser nozzles — original multiplier bounds
        .addInt(SECTION_NOZZLES, "longRangeMultiplier", 2, 1, 10)
        .addInt(SECTION_NOZZLES, "longBoostMultiplier", 1, 1, 10)
        .addInt(SECTION_NOZZLES, "preciseRangeMultiplier", 1, 1, 10)
        .addInt(SECTION_NOZZLES, "preciseBoostMultiplier", 2, 1, 10)
        .addInt(SECTION_NOZZLES, "smartRangeMultiplier", 2, 1, 10)
        .addInt(SECTION_NOZZLES, "smartBoostMultiplier", 2, 1, 10)
        // Batch 3 — Waste Collector
        .addBool(SECTION_COLLECTOR, PARAM_DISABLED, false)
        .addInt(SECTION_COLLECTOR, "plasticRecoveryProbability", 1, 0, Integer.MAX_VALUE)
        .addInt(SECTION_COLLECTOR, "minimumWaterBlocks", 15, 0, Integer.MAX_VALUE)
        .addBool(SECTION_COLLECTOR, "biomeRequirementDisabled", false)
        // Worldgen (original worldgen module): every value is read at
        // feature placement time, not at registration.
        .addBool(SECTION_WORLDGEN, PARAM_GENERATE_OVERWORLD, true)
        .addBool(SECTION_WORLDGEN, PARAM_GENERATE_SAND, true)
        .addBool(SECTION_WORLDGEN, PARAM_GENERATE_DIRT, true)
        .addBool(SECTION_WORLDGEN, PARAM_GENERATE_GRAVEL, true)
        .addBool(SECTION_WORLDGEN, PARAM_SAND_BIOME_RESTRICTION, true)
        .addInt(SECTION_WORLDGEN, PARAM_SAND_MIN_VEIN_SIZE, 4, 0, Integer.MAX_VALUE)
        .addInt(SECTION_WORLDGEN, PARAM_SAND_MAX_VEIN_SIZE, 8, 0, Integer.MAX_VALUE)
        .addInt(SECTION_WORLDGEN, PARAM_SAND_CHANCES_TO_SPAWN, 9, 0, Integer.MAX_VALUE)
        .addInt(SECTION_WORLDGEN, PARAM_SAND_MIN_Y, 60, 0, Integer.MAX_VALUE)
        .addInt(SECTION_WORLDGEN, PARAM_SAND_MAX_Y, 100, 0, Integer.MAX_VALUE)
        .addBool(SECTION_WORLDGEN, PARAM_DIRT_BIOME_RESTRICTION, true)
        .addInt(SECTION_WORLDGEN, PARAM_DIRT_MIN_VEIN_SIZE, 3, 0, Integer.MAX_VALUE)
        .addInt(SECTION_WORLDGEN, PARAM_DIRT_MAX_VEIN_SIZE, 5, 0, Integer.MAX_VALUE)
        .addInt(SECTION_WORLDGEN, PARAM_DIRT_CHANCES_TO_SPAWN, 9, 0, Integer.MAX_VALUE)
        .addInt(SECTION_WORLDGEN, PARAM_DIRT_MIN_Y, 60, 0, Integer.MAX_VALUE)
        .addInt(SECTION_WORLDGEN, PARAM_DIRT_MAX_Y, 100, 0, Integer.MAX_VALUE)
        .addBool(SECTION_WORLDGEN, PARAM_GRAVEL_BIOME_RESTRICTION, true)
        .addInt(SECTION_WORLDGEN, PARAM_GRAVEL_MIN_VEIN_SIZE, 5, 0, Integer.MAX_VALUE)
        .addInt(SECTION_WORLDGEN, PARAM_GRAVEL_MAX_VEIN_SIZE, 10, 0, Integer.MAX_VALUE)
        .addInt(SECTION_WORLDGEN, PARAM_GRAVEL_CHANCES_TO_SPAWN, 9, 0, Integer.MAX_VALUE)
        .addInt(SECTION_WORLDGEN, PARAM_GRAVEL_MIN_Y, 25, 0, Integer.MAX_VALUE)
        .addInt(SECTION_WORLDGEN, PARAM_GRAVEL_MAX_Y, 60, 0, Integer.MAX_VALUE);

    static {
        for (int group = 0; group < BOOST_GROUPS.length; group++) {
            for (int crop = 0; crop < BOOST_CROPS.length; crop++) {
                SCHEMA.addInt(idealBoostSection(BOOST_GROUPS[group]), idealBoostKey(BOOST_CROPS[crop]),
                    BOOST_DEFAULTS[group][crop], 0, Integer.MAX_VALUE);
            }
        }
    }

    private AdapterConfigSchema() {
    }
}
