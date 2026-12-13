package io.moonman.emergingtechnology.config;

import io.moonman.emergingtechnology.worldgen.PollutedKind;

// Machine-side access to the loaded multiloader config values. Platform
// adapters bind their live snapshot at init; until then the schema defaults
// are served, so common code can read config values at any point.
public final class MachineConfig {

    public interface Access {
        MultiloaderConfigSchema.MultiloaderConfig current();
    }

    private static volatile Access access = () ->
        new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);

    public static void setAccess(Access bound) {
        access = bound;
    }

    // Currently bound access; tests save it before rebinding a scenario
    // snapshot and restore it afterwards.
    public static Access access() {
        return access;
    }

    public static MultiloaderConfigSchema.MultiloaderConfig current() {
        return access.current();
    }

    public static boolean biomassDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_BIOMASS, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int biomassEnergyGenerated() {
        return current().getInt(AdapterConfigSchema.SECTION_BIOMASS, "energyGenerated");
    }

    public static int biomassTimeTaken() {
        return current().getInt(AdapterConfigSchema.SECTION_BIOMASS, "timeTaken");
    }

    public static boolean injectorDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_INJECTOR, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int injectorEnergyBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_INJECTOR, "energyBaseUsage");
    }

    public static int injectorWaterBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_INJECTOR, "waterBaseUsage");
    }

    public static int injectorFluidGenerated() {
        return current().getInt(AdapterConfigSchema.SECTION_INJECTOR, "fluidGenerated");
    }

    public static int injectorBaseTimeTaken() {
        return current().getInt(AdapterConfigSchema.SECTION_INJECTOR, "baseTimeTaken");
    }

    public static int injectorFluidTransferRate() {
        return current().getInt(AdapterConfigSchema.SECTION_INJECTOR, "fluidTransferRate");
    }

    // Synthetic food: read at eat time, so config edits apply live.
    public static int syntheticChickenHunger() {
        return current().getInt(AdapterConfigSchema.SECTION_SYNTHETIC_FOOD, "chickenHunger");
    }

    public static double syntheticChickenSaturation() {
        return current().getDouble(AdapterConfigSchema.SECTION_SYNTHETIC_FOOD, "chickenHungerSaturation");
    }

    public static int syntheticPorkchopHunger() {
        return current().getInt(AdapterConfigSchema.SECTION_SYNTHETIC_FOOD, "porkchopHunger");
    }

    public static double syntheticPorkchopSaturation() {
        return current().getDouble(AdapterConfigSchema.SECTION_SYNTHETIC_FOOD, "porkchopHungerSaturation");
    }

    public static int syntheticBeefHunger() {
        return current().getInt(AdapterConfigSchema.SECTION_SYNTHETIC_FOOD, "beefHunger");
    }

    public static double syntheticBeefSaturation() {
        return current().getDouble(AdapterConfigSchema.SECTION_SYNTHETIC_FOOD, "beefHungerSaturation");
    }

    public static int syntheticAlgaeHunger() {
        return current().getInt(AdapterConfigSchema.SECTION_SYNTHETIC_FOOD, "algaeHunger");
    }

    public static double syntheticAlgaeSaturation() {
        return current().getDouble(AdapterConfigSchema.SECTION_SYNTHETIC_FOOD, "algaeHungerSaturation");
    }

    public static int syntheticDrinkHunger() {
        return current().getInt(AdapterConfigSchema.SECTION_SYNTHETIC_FOOD, "drinkHunger");
    }

    public static double syntheticDrinkSaturation() {
        return current().getDouble(AdapterConfigSchema.SECTION_SYNTHETIC_FOOD, "drinkHungerSaturation");
    }

    // Electrics — batch 2 generators (stable ElectricsConfig, read at tick time).
    public static boolean solarDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_ELECTRICS, "solarDisabled");
    }

    public static int solarEnergyGenerated() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "solarEnergyGenerated");
    }

    public static boolean solarGlassDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_ELECTRICS, "solarglassDisabled");
    }

    public static int solarGlassEnergyGenerated() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "solarglassEnergyGenerated");
    }

    public static boolean windDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_ELECTRICS, "windDisabled");
    }

    public static int windEnergyGenerated() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "windEnergyGenerated");
    }

    public static int windMinimumAirBlocks() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "windMinimumAirBlocks");
    }

    public static int windMaxOptimalHeight() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "windMaxOptimalHeight");
    }

    public static int windMinOptimalHeight() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "windMinOptimalHeight");
    }

    public static boolean tidalDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_ELECTRICS, "tidalDisabled");
    }

    public static int tidalEnergyGenerated() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "tidalEnergyGenerated");
    }

    public static int tidalMinimumWaterBlocks() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "tidalMinimumWaterBlocks");
    }

    public static int tidalMaxOptimalDepth() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "tidalMaxOptimalDepth");
    }

    public static int tidalMinOptimalDepth() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "tidalMinOptimalDepth");
    }

    public static boolean piezoelectricDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_ELECTRICS, "piezoelectricDisabled");
    }

    public static int piezoelectricEnergyGenerated() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "piezoelectricEnergyGenerated");
    }

    public static int piezoelectricStepCooldown() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "piezoelectricStepCooldown");
    }

    public static boolean batteryDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_ELECTRICS, "batteryDisabled");
    }

    // Batch 3 — Algorithmic Optimiser (read at tick time).
    public static boolean optimiserDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_ELECTRICS, "optimiserDisabled");
    }

    public static int optimiserEnergyUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "optimiserEnergyUsage");
    }

    public static int optimiserWaterUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "optimiserWaterUsage");
    }

    public static int optimiserRange() {
        return current().getInt(AdapterConfigSchema.SECTION_ELECTRICS, "optimiserRange");
    }

    // Batch 3 — Shredder.
    public static boolean shredderDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_SHREDDER, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int shredderEnergyBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_SHREDDER, "shredderEnergyBaseUsage");
    }

    public static int shredderBaseTimeTaken() {
        return current().getInt(AdapterConfigSchema.SECTION_SHREDDER, "shredderBaseTimeTaken");
    }

    // Batch 3 — Processor.
    public static boolean processorDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_PROCESSOR, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int processorEnergyBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_PROCESSOR, "processorEnergyBaseUsage");
    }

    public static int processorWaterBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_PROCESSOR, "processorWaterBaseUsage");
    }

    public static int processorBaseTimeTaken() {
        return current().getInt(AdapterConfigSchema.SECTION_PROCESSOR, "processorBaseTimeTaken");
    }

    // Batch 3 — Solar Cooker.
    public static boolean cookerDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_COOKER, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int cookerBaseHeatLoss() {
        return current().getInt(AdapterConfigSchema.SECTION_COOKER, "cookerBaseHeatLoss");
    }

    public static int cookerBaseHeatGain() {
        return current().getInt(AdapterConfigSchema.SECTION_COOKER, "cookerBaseHeatGain");
    }

    public static int cookerBaseTimeTaken() {
        return current().getInt(AdapterConfigSchema.SECTION_COOKER, "cookerBaseTimeTaken");
    }

    public static int cookerRequiredCookingHeat() {
        return current().getInt(AdapterConfigSchema.SECTION_COOKER, "cookerRequiredCookingHeat");
    }

    // Batch 3 — Waste Collector.
    public static boolean collectorDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_COLLECTOR, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int collectorPlasticRecoveryProbability() {
        return current().getInt(AdapterConfigSchema.SECTION_COLLECTOR, "plasticRecoveryProbability");
    }

    public static int collectorMinimumWaterBlocks() {
        return current().getInt(AdapterConfigSchema.SECTION_COLLECTOR, "minimumWaterBlocks");
    }

    public static boolean collectorBiomeRequirementDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_COLLECTOR, "biomeRequirementDisabled");
    }

    // Batch 4 — Fabricator.
    public static boolean fabricatorDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_FABRICATOR, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int fabricatorEnergyBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_FABRICATOR, "fabricatorEnergyBaseUsage");
    }

    public static int fabricatorBaseTimeTaken() {
        return current().getInt(AdapterConfigSchema.SECTION_FABRICATOR, "fabricatorBaseTimeTaken");
    }

    // Batch 4 — Tissue Bioreactor.
    public static boolean bioreactorDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_BIOREACTOR, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int bioreactorEnergyUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_BIOREACTOR, "bioreactorEnergyUsage");
    }

    public static int bioreactorWaterUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_BIOREACTOR, "bioreactorWaterUsage");
    }

    public static int bioreactorBaseTimeTaken() {
        return current().getInt(AdapterConfigSchema.SECTION_BIOREACTOR, "bioreactorBaseTimeTaken");
    }

    // Batch 4b — Algae Bioreactor (stable MachinesConfig 1:1)
    public static boolean algaeBioreactorDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_ALGAE_BIOREACTOR, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int algaeBioreactorEnergyUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_ALGAE_BIOREACTOR, "bioreactorEnergyUsage");
    }

    public static int algaeBioreactorWaterUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_ALGAE_BIOREACTOR, "bioreactorWaterUsage");
    }

    public static int algaeBioreactorGasUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_ALGAE_BIOREACTOR, "bioreactorGasUsage");
    }

    public static int algaeBioreactorBaseTimeTaken() {
        return current().getInt(AdapterConfigSchema.SECTION_ALGAE_BIOREACTOR, "bioreactorBaseTimeTaken");
    }

    public static int algaeGrowthRedBulbModifier() {
        return current().getInt(AdapterConfigSchema.SECTION_ALGAE_BIOREACTOR, "growthRedBulbModifier");
    }

    public static int algaeGrowthGreenBulbModifier() {
        return current().getInt(AdapterConfigSchema.SECTION_ALGAE_BIOREACTOR, "growthGreenBulbModifier");
    }

    public static int algaeGrowthBlueBulbModifier() {
        return current().getInt(AdapterConfigSchema.SECTION_ALGAE_BIOREACTOR, "growthBlueBulbModifier");
    }

    public static int algaeGrowthPurpleBulbModifier() {
        return current().getInt(AdapterConfigSchema.SECTION_ALGAE_BIOREACTOR, "growthPurpleBulbModifier");
    }

    // Batch 4b — Hydroponic Grow Light (stable HydroponicsConfig 1:1)
    public static boolean growlightDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_GROWLIGHT, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int growlightLightBlockRange() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWLIGHT, "lightBlockRange");
    }

    public static int growlightLightBlockRangeDropoff() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWLIGHT, "lightBlockRangeDropoff");
    }

    public static int growlightEnergyBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWLIGHT, "lightEnergyBaseUsage");
    }

    public static int growlightGrowthRedBulbModifier() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWLIGHT, "growthRedBulbModifier");
    }

    public static int growlightGrowthGreenBulbModifier() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWLIGHT, "growthGreenBulbModifier");
    }

    public static int growlightGrowthBlueBulbModifier() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWLIGHT, "growthBlueBulbModifier");
    }

    public static int growlightGrowthPurpleBulbModifier() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWLIGHT, "growthPurpleBulbModifier");
    }

    public static int growlightEnergyRedBulbModifier() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWLIGHT, "energyRedBulbModifier");
    }

    public static int growlightEnergyGreenBulbModifier() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWLIGHT, "energyGreenBulbModifier");
    }

    public static int growlightEnergyBlueBulbModifier() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWLIGHT, "energyBlueBulbModifier");
    }

    public static int growlightEnergyPurpleBulbModifier() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWLIGHT, "energyPurpleBulbModifier");
    }

    // Batch 4b — CO2 Diffuser + nozzles (stable HydroponicsConfig 1:1)
    public static boolean diffuserDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_DIFFUSER, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int diffuserEnergyBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_DIFFUSER, "diffuserEnergyBaseUsage");
    }

    public static int diffuserGasBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_DIFFUSER, "diffuserGasBaseUsage");
    }

    public static int diffuserBaseRange() {
        return current().getInt(AdapterConfigSchema.SECTION_DIFFUSER, "diffuserBaseRange");
    }

    public static int diffuserBaseBoostProbability() {
        return current().getInt(AdapterConfigSchema.SECTION_DIFFUSER, "diffuserBaseBoostProbability");
    }

    // beta.108 — Water Filler (stable HydroponicsConfig.FILLER 1:1)
    public static boolean fillerDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_FILLER, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int fillerFluidTransferRate() {
        return current().getInt(AdapterConfigSchema.SECTION_FILLER, "fillerFluidTransferRate");
    }

    // beta.109 — Hydroponic Grow Bed (stable HydroponicsConfig.GROWBED 1:1)
    public static boolean growBedDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_GROWBED, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static boolean growBedsRequireEnergy() {
        return current().getBool(AdapterConfigSchema.SECTION_GROWBED, "growBedsRequireEnergy");
    }

    public static int growBedsEnergyUsePerCycle() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWBED, "growBedsEnergyUsePerCycle");
    }

    public static int growBedWaterUsePerCycle() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWBED, "growBedWaterUsePerCycle");
    }

    public static int growBedWaterTransferRate() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWBED, "growBedWaterTransferRate");
    }

    public static boolean growBedDestroyMedia() {
        return current().getBool(AdapterConfigSchema.SECTION_GROWBED, "growBedDestroyMedia");
    }

    public static int lavaGrowthBoost() {
        return current().getInt(AdapterConfigSchema.SECTION_GROWBED, "lavaGrowthBoost");
    }

    // beta.110 — Tissue Scaffolder (stable MachinesConfig.SCAFFOLDER 1:1)
    public static boolean scaffolderDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_SCAFFOLDER, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int scaffolderEnergyUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_SCAFFOLDER, "scaffolderEnergyUsage");
    }

    public static int scaffolderBaseTimeTaken() {
        return current().getInt(AdapterConfigSchema.SECTION_SCAFFOLDER, "scaffolderBaseTimeTaken");
    }

    // beta.110 — Smart Speaker (stable ElectricsConfig.SPEAKER 1:1; the
    // speaker disabled flag was dropped with the unified disabled policy —
    // the silent block has nothing for it to disable)
    public static int speakerListenRadius() {
        return current().getInt(AdapterConfigSchema.SECTION_SPEAKER, "listenRadius");
    }

    // beta.111 — CO2 Scrubber (stable HydroponicsConfig.SCRUBBER 1:1)
    public static boolean scrubberDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_SCRUBBER, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int scrubberEnergyBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_SCRUBBER, "scrubberEnergyBaseUsage");
    }

    public static int scrubberWaterBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_SCRUBBER, "scrubberWaterBaseUsage");
    }

    public static int scrubberGasGenerated() {
        return current().getInt(AdapterConfigSchema.SECTION_SCRUBBER, "scrubberGasGenerated");
    }

    public static int scrubberBaseTimeTaken() {
        return current().getInt(AdapterConfigSchema.SECTION_SCRUBBER, "scrubberBaseTimeTaken");
    }

    public static int biocharBoostAmount() {
        return current().getInt(AdapterConfigSchema.SECTION_SCRUBBER, "biocharBoostAmount");
    }

    // beta.112 — Harvester (stable HydroponicsConfig.HARVESTER 1:1)
    public static boolean harvesterDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_HARVESTER, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int harvesterEnergyBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_HARVESTER, "harvesterEnergyBaseUsage");
    }

    public static int harvesterEnergyTransferRate() {
        return current().getInt(AdapterConfigSchema.SECTION_HARVESTER, "harvesterEnergyTransferRate");
    }

    // beta.113 — Aquaponic Controller (stable HydroponicsConfig.AQUAPONIC 1:1)
    public static boolean aquaponicDisabled() {
        return current().getBool(AdapterConfigSchema.SECTION_AQUAPONIC, AdapterConfigSchema.PARAM_DISABLED);
    }

    public static int aquaponicEnergyBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_AQUAPONIC, "aquaponicEnergyBaseUsage");
    }

    public static int aquaponicWaterBaseUsage() {
        return current().getInt(AdapterConfigSchema.SECTION_AQUAPONIC, "aquaponicWaterBaseUsage");
    }

    public static int aquaponicFluidGenerated() {
        return current().getInt(AdapterConfigSchema.SECTION_AQUAPONIC, "aquaponicFluidGenerated");
    }

    public static int aquaponicFluidTransferRate() {
        return current().getInt(AdapterConfigSchema.SECTION_AQUAPONIC, "aquaponicFluidTransferRate");
    }

    public static int aquaponicFishBreedProbability() {
        return current().getInt(AdapterConfigSchema.SECTION_AQUAPONIC, "aquaponicFishBreedProbability");
    }

    public static int nozzleLongRangeMultiplier() {
        return current().getInt(AdapterConfigSchema.SECTION_NOZZLES, "longRangeMultiplier");
    }

    public static int nozzleLongBoostMultiplier() {
        return current().getInt(AdapterConfigSchema.SECTION_NOZZLES, "longBoostMultiplier");
    }

    public static int nozzlePreciseRangeMultiplier() {
        return current().getInt(AdapterConfigSchema.SECTION_NOZZLES, "preciseRangeMultiplier");
    }

    public static int nozzlePreciseBoostMultiplier() {
        return current().getInt(AdapterConfigSchema.SECTION_NOZZLES, "preciseBoostMultiplier");
    }

    public static int nozzleSmartRangeMultiplier() {
        return current().getInt(AdapterConfigSchema.SECTION_NOZZLES, "smartRangeMultiplier");
    }

    public static int nozzleSmartBoostMultiplier() {
        return current().getInt(AdapterConfigSchema.SECTION_NOZZLES, "smartBoostMultiplier");
    }

    public static int idealGrowthBoost(String group, String crop) {
        return current().getInt(
            AdapterConfigSchema.idealBoostSection(group), AdapterConfigSchema.idealBoostKey(crop));
    }

    // Worldgen: every value is read at feature placement time (the vein
    // feature consults these per generated chunk), not at registration.
    public static boolean worldgenGenerateOverworld() {
        return current().getBool(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_GENERATE_OVERWORLD);
    }

    public static boolean worldgenGenerate(PollutedKind kind) {
        return current().getBool(AdapterConfigSchema.SECTION_WORLDGEN, kind.generateKey());
    }

    public static boolean worldgenBiomeRestriction(PollutedKind kind) {
        return current().getBool(AdapterConfigSchema.SECTION_WORLDGEN, kind.biomeRestrictionKey());
    }

    public static int worldgenMinVeinSize(PollutedKind kind) {
        return current().getInt(AdapterConfigSchema.SECTION_WORLDGEN, kind.minVeinSizeKey());
    }

    public static int worldgenMaxVeinSize(PollutedKind kind) {
        return current().getInt(AdapterConfigSchema.SECTION_WORLDGEN, kind.maxVeinSizeKey());
    }

    public static int worldgenChances(PollutedKind kind) {
        return current().getInt(AdapterConfigSchema.SECTION_WORLDGEN, kind.chancesKey());
    }

    // Inclusive minimum; the maximum is exclusive (the original rolled
    // min + random.nextInt(max - min)).
    public static int worldgenMinY(PollutedKind kind) {
        return current().getInt(AdapterConfigSchema.SECTION_WORLDGEN, kind.minYKey());
    }

    public static int worldgenMaxY(PollutedKind kind) {
        return current().getInt(AdapterConfigSchema.SECTION_WORLDGEN, kind.maxYKey());
    }

    private MachineConfig() {
    }
}
