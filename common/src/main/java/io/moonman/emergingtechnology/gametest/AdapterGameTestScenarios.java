package io.moonman.emergingtechnology.gametest;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.config.MultiloaderConfigSchema;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.machines.HydroponicHelper;
import io.moonman.emergingtechnology.helpers.machines.IdealGrowthBoosts;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.battery.BatteryBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;

// Loader-independent assertions shared by the forge/neoforge/fabric adapter
// tests. Platform test classes locate the platform-specific wrappers first,
// then delegate the state assertions here.
public final class AdapterGameTestScenarios {
    private static final String CUSTOM_NAME = "injector";

    public static void verifyBlock(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 0, 0);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof InjectorBlockEntity blockEntity)) {
            helper.fail("Injector must provide its real block entity");
            return;
        }
        if (blockEntity.inventory().getSlots() != 2
            || blockEntity.energyStorage().getCapacity() != MachineContent.INJECTOR_ENERGY_CAPACITY
            || blockEntity.fluidTanks().length != 2) {
            helper.fail("Injector item, energy and fluid handlers are not wired");
            return;
        }
        helper.succeed();
    }

    public static void verifyItemHandlerSimCommitAbort(GameTestHelper helper, MachineItemStackHandler items) {
        // Output slot rejects insertion (anti-dup rule).
        if (items.insert(1, new ItemStack(Items.DIAMOND, 4), false).getCount() != 4) {
            helper.fail("Output slot must reject insertion");
            return;
        }
        // Commit into the input slot.
        if (!items.insert(0, new ItemStack(MachineContent.FERTILIZER_ITEM, 10), false).isEmpty()
            || items.getStackInSlot(0).getCount() != 10) {
            helper.fail("Input slot must accept 10 items on commit");
            return;
        }
        // Simulate does not change state: the whole stack fits, so the
        // remainder is empty.
        ItemStack simulated = items.insert(0, new ItemStack(MachineContent.FERTILIZER_ITEM, 5), true);
        if (!simulated.isEmpty() || items.getStackInSlot(0).getCount() != 10) {
            helper.fail("Simulated insert must not change the stored stack");
            return;
        }
        // Extract applies once.
        if (items.extract(0, 4, false).getCount() != 4 || items.getStackInSlot(0).getCount() != 6) {
            helper.fail("Extract must remove exactly the requested amount");
            return;
        }
        // Internal machine write: the machine records its own product through
        // the internal path even though the slot rejects insertion.
        if (!items.insertInternal(1, new ItemStack(Items.DIAMOND, 4), false).isEmpty()
            || items.getStackInSlot(1).getCount() != 4) {
            helper.fail("Internal output write must be allowed for the machine");
            return;
        }
        if (items.insert(1, new ItemStack(Items.GOLD_INGOT, 2), false).isEmpty()) {
            helper.fail("Output slot must still reject insertion after an internal write");
            return;
        }
        helper.succeed();
    }

    public static void verifyEnergySimCommitAbort(GameTestHelper helper, MachineEnergyStorage energy) {
        // Simulate does not change state.
        if (energy.receive(100_000, true) != 100_000 || energy.getStored() != 0) {
            helper.fail("Simulated receive must not change the stored energy");
            return;
        }
        if (energy.receive(100_000, false) != 100_000 || energy.getStored() != 100_000) {
            helper.fail("Receive must store exactly the accepted amount");
            return;
        }
        MachineEnergyStorage limited = new MachineEnergyStorage(1_000_000, 100_000, 100_000);
        if (limited.receive(1_000_000, true) != 100_000) {
            helper.fail("Receive must clamp to maxReceive before the larger capacity");
            return;
        }
        energy.setStored(0);
        if (energy.receive(100_000, false) != 100_000
            || energy.extract(40_000, false) != 40_000 || energy.getStored() != 60_000) {
            helper.fail("Extract must remove exactly the requested amount");
            return;
        }
        helper.succeed();
    }

    public static void verifyFluidSimCommitAbort(GameTestHelper helper, MachineFluidTank tank) {
        var nutrient = BuiltInRegistries.FLUID.getOptional(ModFluidIds.NUTRIENT).orElseThrow();
        var carbonDioxide = BuiltInRegistries.FLUID.getOptional(ModFluidIds.CARBON_DIOXIDE).orElseThrow();
        if (!BuiltInRegistries.FLUID.wrapAsHolder(Fluids.WATER).is(ModFluidIds.WATER_TAG)) {
            helper.fail("The ET water tag must include the vanilla water tag");
            return;
        }
        var emptyBucketItem = BuiltInRegistries.ITEM.getResourceKey(Items.AIR).orElseThrow();
        if (!emptyBucketItem.equals(nutrient.getBucket()) || !emptyBucketItem.equals(carbonDioxide.getBucket())) {
            helper.fail("A fluid without a bucket item must return the air item key, not null");
            return;
        }
        if (tank.fill(ModFluidIds.WATER, 1500, true) != 1500 || !tank.isEmpty()) {
            helper.fail("Simulated fill must not change the tank");
            return;
        }
        if (tank.fill(ModFluidIds.WATER, 1500, false) != 1500 || tank.getStoredMb() != 1500) {
            helper.fail("Fill must store exactly the accepted amount");
            return;
        }
        // A different fluid must not mix into the stored one.
        if (tank.fill(ModFluidIds.LAVA, 500, false) != 0) {
            helper.fail("A different fluid must not enter a filled tank");
            return;
        }
        if (tank.drain(500, false) != 500 || tank.getStoredMb() != 1000) {
            helper.fail("Drain must remove exactly the requested amount");
            return;
        }
        helper.succeed();
    }

    public static void verifyMenuData(GameTestHelper helper, MachineMenu menu) {
        if (menu.syncedEnergy() != 100_000) {
            helper.fail("Menu container data must reassemble the hi/lo split");
            return;
        }
        helper.succeed();
    }

    // Client-side menu instance: no block entity, the energy arrives through
    // the vanilla setData sync (hi/lo halves).
    public static void verifyMenuClientSync(GameTestHelper helper, MenuType<?> type) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        MachineMenu menu = new MachineMenu(type, 1, player.getInventory());
        int expected = 123_456;
        menu.setData(MachineMenu.DATA_ENERGY_LO, expected & 0xFFFF);
        menu.setData(MachineMenu.DATA_ENERGY_HI, (expected >>> 16) & 0xFFFF);
        if (menu.syncedEnergy() != expected) {
            helper.fail("Client menu must reassemble hi/lo container data (" + menu.syncedEnergy() + ")");
            return;
        }
        helper.succeed();
    }

    public static void verifyItemComponentRoundTrip(GameTestHelper helper, MachineItemStackHandler items) {
        ItemStack named = new ItemStack(MachineContent.FERTILIZER_ITEM);
        named.set(DataComponents.CUSTOM_NAME, Component.literal(CUSTOM_NAME));
        if (!items.insert(0, named, false).isEmpty()) {
            helper.fail("Named item insert must fit");
            return;
        }
        if (!Component.literal(CUSTOM_NAME).equals(
            items.getStackInSlot(0).get(DataComponents.CUSTOM_NAME))) {
            helper.fail("Stored item must keep its components");
            return;
        }
        ItemStack out = items.extract(0, 1, false);
        if (!Component.literal(CUSTOM_NAME).equals(out.get(DataComponents.CUSTOM_NAME))) {
            helper.fail("Item components must survive insert/extract");
            return;
        }
        helper.succeed();
    }

    public static void verifySaveLoad(GameTestHelper helper, InjectorBlockEntity blockEntity) {
        if (!blockEntity.inventory().insert(0, new ItemStack(MachineContent.FERTILIZER_ITEM, 12), false).isEmpty()) {
            helper.fail("Item insert must fit for the save/load check");
            return;
        }
        // Use a non-default stored value within the real Injector capacity.
        blockEntity.energyStorage().setStored(9_000);
        blockEntity.fluidTanks()[0].fill(ModFluidIds.WATER, 2000, false);

        CompoundTag saved = blockEntity.saveWithFullMetadata(helper.getLevel().registryAccess());
        InjectorBlockEntity restored = new InjectorBlockEntity(blockEntity.getBlockPos(), blockEntity.getBlockState());
        restored.postConstruct();
        restored.loadWithComponents(TagValueInput.create(
            ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));

        if (restored.inventory().getStackInSlot(0).getCount() != 12) {
            helper.fail("Saved items must round-trip without loss");
            return;
        }
        if (restored.energyStorage().getStored() != 9_000) {
            helper.fail("Saved energy must round-trip without loss");
            return;
        }
        if (restored.getWater() != 2000) {
            helper.fail("Saved fluid must round-trip without loss");
            return;
        }
        CompoundTag restoredSave = restored.saveWithFullMetadata(helper.getLevel().registryAccess());
        if (!saved.equals(restoredSave)) {
            helper.fail("Injector save/load must preserve the complete real NBT shape");
            return;
        }

        BatteryBlockEntity battery = new BatteryBlockEntity(MachineContent.BATTERY_BLOCK_ENTITY_TYPE,
            blockEntity.getBlockPos(), MachineContent.BATTERY_BLOCK.defaultBlockState());
        battery.energyStorage().setStored(100_000);
        CompoundTag batterySaved = battery.saveWithFullMetadata(helper.getLevel().registryAccess());
        BatteryBlockEntity restoredBattery = new BatteryBlockEntity(MachineContent.BATTERY_BLOCK_ENTITY_TYPE,
            blockEntity.getBlockPos(), MachineContent.BATTERY_BLOCK.defaultBlockState());
        restoredBattery.loadWithComponents(TagValueInput.create(
            ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), batterySaved));
        if (restoredBattery.energyStorage().getStored() != 100_000) {
            helper.fail("Battery energy above 32767 must survive the real NBT round-trip");
            return;
        }
        helper.succeed();
    }

    public static void verifySurvivalRecipes(GameTestHelper helper) {
        Set<String> missing = new HashSet<>(List.of(
            "algaebarcooked", "algaebarraw", "algaebioreactor", "aquaponic", "aquaponicbase",
            "aquaponicblock", "aquaponicglass", "aquaponicport", "battery", "biocharblock",
            "biomass_from_algae", "biomass_from_shreddedplant", "biomass_from_shreddedstarch",
            "biomassgenerator", "bioreactor", "bluebulb", "circuit", "circuitadvanced", "circuitbasic",
            "circuitsuperior", "collector", "cooker", "diffuser", "drink", "drinkpowder", "emptysyringe",
            "fabricator", "filament", "filler", "frame", "greenbulb", "harvester", "hydroponic", CUSTOM_NAME,
            "ladder", "light", "machinecase-iron", "machinecase-quartz", "machinecase-stick", "nozzlelong",
            "nozzleprecise", "nozzlesmart", "optimiser", "paper", "piezoelectric", "plasticrod", "plasticsheet",
            "processor", "purplebulb", "redbulb", "scaffolder", "scrubber", "shreddedplantblock",
            "shreddedplasticblock", "shreddedstarchblock", "shredder", "solar", "solarglass", "speaker",
            "syntheticchickencooked", "syntheticcowcooked", "syntheticpigcooked", "tidalgenerator", "torch",
            "turbine", "wind"));
        if (helper.getLevel() instanceof ServerLevel serverLevel) {
            for (var holder : serverLevel.recipeAccess().getRecipes()) {
                if (holder.id().identifier().getNamespace().equals(MachineContent.MOD_ID)) {
                    missing.remove(holder.id().identifier().getPath());
                }
            }
        }
        if (!missing.isEmpty()) {
            helper.fail("Missing loaded survival recipes: " + missing);
            return;
        }
        helper.succeed();
    }

    private record RangeExpectation(String section, String key, int min, int max) {
    }

    public static void verifyConfigRanges(GameTestHelper helper) {
        List<RangeExpectation> expectations = List.of(
            new RangeExpectation(AdapterConfigSchema.SECTION_AQUAPONIC, "aquaponicEnergyBaseUsage", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_AQUAPONIC, "aquaponicWaterBaseUsage", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_AQUAPONIC, "aquaponicFluidGenerated", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_AQUAPONIC, "aquaponicFluidTransferRate", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_AQUAPONIC,
                AdapterConfigSchema.PARAM_AQUAPONIC_FISH_BREED_PROBABILITY, 0, 1_000_000),
            new RangeExpectation(AdapterConfigSchema.SECTION_DIFFUSER, "diffuserEnergyBaseUsage", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_DIFFUSER, "diffuserGasBaseUsage", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_DIFFUSER, "diffuserBaseRange", 1, 10),
            new RangeExpectation(AdapterConfigSchema.SECTION_DIFFUSER,
                AdapterConfigSchema.PARAM_DIFFUSER_BASE_BOOST_PROBABILITY, 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_FILLER, "fillerFluidTransferRate", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_GROWBED, "growBedsEnergyUsePerCycle", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_GROWBED, "growBedWaterUsePerCycle", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_GROWBED, "growBedWaterTransferRate", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_GROWBED, "dirtDestroyProbability", 0, 999),
            new RangeExpectation(AdapterConfigSchema.SECTION_GROWBED, "sandDestroyProbability", 0, 999),
            new RangeExpectation(AdapterConfigSchema.SECTION_GROWBED, "gravelDestroyProbability", 0, 999),
            new RangeExpectation(AdapterConfigSchema.SECTION_GROWBED, "clayDestroyProbability", 0, 999),
            new RangeExpectation(AdapterConfigSchema.SECTION_GROWBED, "biocharDestroyProbability", 0, 999),
            new RangeExpectation(AdapterConfigSchema.SECTION_INJECTOR, "energyBaseUsage", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_INJECTOR, "waterBaseUsage", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_INJECTOR, "fluidGenerated", 1,
                MachineContent.INJECTOR_FLUID_CAPACITY),
            new RangeExpectation(AdapterConfigSchema.SECTION_INJECTOR, "baseTimeTaken", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_INJECTOR, "fluidTransferRate", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_SCRUBBER, "scrubberEnergyBaseUsage", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_SCRUBBER, "scrubberWaterBaseUsage", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_SCRUBBER, "scrubberGasGenerated", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_SCRUBBER, "scrubberBaseTimeTaken", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_SCRUBBER, "biocharBoostAmount", 1, Integer.MAX_VALUE),
            new RangeExpectation(AdapterConfigSchema.SECTION_NOZZLES, "longRangeMultiplier", 1, 10),
            new RangeExpectation(AdapterConfigSchema.SECTION_NOZZLES, "longBoostMultiplier", 1, 10),
            new RangeExpectation(AdapterConfigSchema.SECTION_NOZZLES, "preciseRangeMultiplier", 1, 10),
            new RangeExpectation(AdapterConfigSchema.SECTION_NOZZLES, "preciseBoostMultiplier", 1, 10),
            new RangeExpectation(AdapterConfigSchema.SECTION_NOZZLES, "smartRangeMultiplier", 1, 10),
            new RangeExpectation(AdapterConfigSchema.SECTION_NOZZLES, "smartBoostMultiplier", 1, 10),
            new RangeExpectation(AdapterConfigSchema.SECTION_ELECTRICS, "tidalMinimumWaterBlocks", 0, 24));

        for (RangeExpectation expectation : expectations) {
            String id = expectation.section() + "." + expectation.key();
            MultiloaderConfigSchema.IntEntry entry = AdapterConfigSchema.SCHEMA.ints().get(id);
            if (entry == null) {
                helper.fail("Missing config range entry: " + id);
                return;
            }
            if (entry.min() != expectation.min() || entry.max() != expectation.max()) {
                helper.fail("Config range mismatch for " + id + ": expected " + expectation.min() + ".."
                    + expectation.max() + ", got " + entry.min() + ".." + entry.max());
                return;
            }
        }
        helper.succeed();
    }

    public static void verifyIdealGrowthBoostConfig(GameTestHelper helper) {
        String[] groups = {
            "dirt", "sand", "gravel", "clay", "biochar", "red_bulb", "green_bulb", "blue_bulb", "uv_bulb"
        };
        String[] crops = {
            "wheat", "carrots", "potatoes", "beetroot", "sugarcane", "cactus", "melon", "pumpkin", "netherWart"
        };
        String[] plantPaths = {
            "wheat", "carrots", "potatoes", "beetroots", "sugar_cane", "cactus",
            "melon_stem", "pumpkin_stem", "nether_wart"
        };
        int[][] defaults = {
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

        int boostEntries = 0;
        for (MultiloaderConfigSchema.IntEntry entry : AdapterConfigSchema.SCHEMA.ints().values()) {
            if (entry.section().startsWith(AdapterConfigSchema.SECTION_BOOSTS + ".")) {
                boostEntries++;
            }
        }
        if (boostEntries != 81) {
            helper.fail("The schema must contain exactly 81 ideal growth boost entries, got " + boostEntries);
            return;
        }

        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        MachineConfig.Access previous = MachineConfig.access();
        MachineConfig.setAccess(() -> snapshot);
        try {
            for (int group = 0; group < groups.length; group++) {
                for (int crop = 0; crop < crops.length; crop++) {
                    String section = AdapterConfigSchema.idealBoostSection(groups[group]);
                    String key = AdapterConfigSchema.idealBoostKey(crops[crop]);
                    MultiloaderConfigSchema.IntEntry entry = AdapterConfigSchema.SCHEMA.ints().get(section + "." + key);
                    if (entry == null) {
                        helper.fail("Missing ideal growth boost entry: " + section + "." + key);
                        return;
                    }
                    if (entry.defaultValue() != defaults[group][crop] || entry.min() != 0
                        || entry.max() != Integer.MAX_VALUE) {
                        helper.fail("Ideal growth boost schema mismatch for " + section + "." + key
                            + ": default=" + entry.defaultValue() + ", range=" + entry.min() + ".." + entry.max());
                        return;
                    }
                    int actualDefault = configuredIdealBoost(group, plantPaths[crop]);
                    if (actualDefault != defaults[group][crop]) {
                        helper.fail("Ideal growth boost default mismatch for " + section + "." + key
                            + ": expected " + defaults[group][crop] + ", got " + actualDefault);
                        return;
                    }

                    int override = 100 + group * crops.length + crop;
                    snapshot.setInt(section, key, override);
                    int actualOverride = configuredIdealBoost(group, plantPaths[crop]);
                    if (actualOverride != override) {
                        helper.fail("Ideal growth boost override mismatch for " + section + "." + key
                            + ": expected " + override + ", got " + actualOverride);
                        return;
                    }
                    if (group == 3 && IdealGrowthBoosts.forMedium(5, plantPaths[crop]) != override) {
                        helper.fail("Clay ball must share the configured clay boost for " + key);
                        return;
                    }
                }
            }
            if (IdealGrowthBoosts.forMedium(6, "dirt") != 0 || IdealGrowthBoosts.forBulb(5, "wheat") != 0) {
                helper.fail("Unknown crops and glowstone must not receive a configured crop boost");
                return;
            }
            helper.succeed();
        } finally {
            MachineConfig.setAccess(previous);
        }
    }

    private static int configuredIdealBoost(int group, String plantPath) {
        return switch (group) {
            case 0 -> HydroponicHelper.getSpecificPlantGrowthBoostForId(1, plantPath);
            case 1 -> HydroponicHelper.getSpecificPlantGrowthBoostForId(2, plantPath);
            case 2 -> HydroponicHelper.getSpecificPlantGrowthBoostForId(3, plantPath);
            case 3 -> HydroponicHelper.getSpecificPlantGrowthBoostForId(4, plantPath);
            case 4 -> HydroponicHelper.getSpecificPlantGrowthBoostForId(6, plantPath);
            case 5 -> IdealGrowthBoosts.forBulb(1, plantPath);
            case 6 -> IdealGrowthBoosts.forBulb(2, plantPath);
            case 7 -> IdealGrowthBoosts.forBulb(3, plantPath);
            case 8 -> IdealGrowthBoosts.forBulb(4, plantPath);
            default -> throw new IllegalArgumentException("Unknown ideal growth boost group: " + group);
        };
    }

    private AdapterGameTestScenarios() {
    }

}
