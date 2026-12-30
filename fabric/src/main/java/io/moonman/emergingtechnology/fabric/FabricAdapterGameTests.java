package io.moonman.emergingtechnology.fabric;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.gametest.AdapterGameTestScenarios;
import io.moonman.emergingtechnology.machines.battery.BatteryBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.loader.api.FabricLoader;

import team.reborn.energy.api.EnergyStorage;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

// Fabric adapter tests over the transfer API and TR Energy. Transactions are
// real: an operation inside an open transaction is applied optimistically and
// rolled back on abort, and only tx.commit() persists it; a null context is a
// direct committed call. The gametest functions go straight into the vanilla
// test function registry and the datapack test instances reference them,
// mirroring forge and neoforge.
public final class FabricAdapterGameTests {
    private static final String DIFFUSER_RANGE = "diffuserBaseRange";

    private FabricAdapterGameTests() {
    }

    private static InjectorBlockEntity blockEntityAt(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof InjectorBlockEntity blockEntity)) {
            helper.fail("Adapter test block entity missing");
            return null;
        }
        return blockEntity;
    }

    private static void resetBlockEntity(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
    }

    public static void testAdapterBlock(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        InjectorBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        AdapterGameTestScenarios.verifyBlock(helper);
    }

    public static void testAdapterItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        InjectorBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        AdapterGameTestScenarios.verifyItemHandlerSimCommitAbort(helper, blockEntity.inventory());
        // The main scenario leaves the input slot occupied; reset before the
        // AutomationItemStorage checks so they start from an empty machine.
        resetBlockEntity(helper, pos);
        blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        var items = ItemStorage.SIDED.find(
            helper.getLevel(), helper.absolutePos(pos), Direction.UP);
        if (items == null) {
            helper.fail("Item storage missing");
            return;
        }
        long inserted;
        // AutomationItemStorage is managed by the fabric transaction machinery,
        // so this insert must run inside a committed transaction.
        try (Transaction tx =
                 Transaction.openOuter()) {
            inserted = items.insert(ItemVariant.of(
                new ItemStack(MachineContent.FERTILIZER_ITEM, 20)), 20, tx);
            tx.commit();
        }
        if (inserted != 20 || blockEntity.inventory().getStackInSlot(0).getCount() != 20) {
            helper.fail("Fabric item adapter insert failed");
            return;
        }
        // Abort: a closed-but-uncommitted transaction must roll back.
        try (Transaction txAbort =
                 Transaction.openOuter()) {
            items.insert(ItemVariant.of(
                new ItemStack(MachineContent.FERTILIZER_ITEM, 4)), 4, txAbort);
        }
        if (blockEntity.inventory().getStackInSlot(0).getCount() != 20) {
            helper.fail("Fabric item adapter abort must roll back");
            return;
        }
        try (Transaction txLarge = Transaction.openOuter()) {
            inserted = items.insert(ItemVariant.of(MachineContent.FERTILIZER_ITEM),
                (long) Integer.MAX_VALUE + 1, txLarge);
            txLarge.commit();
        }
        if (inserted != 44 || blockEntity.inventory().getStackInSlot(0).getCount() != 64) {
            helper.fail("Fabric item adapter must report the accepted probe part: accepted=" + inserted
                + ", stored=" + blockEntity.inventory().getStackInSlot(0).getCount());
            return;
        }
        resetBlockEntity(helper, pos);
        blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        items = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP);
        if (items == null) {
            helper.fail("Item storage missing after reset");
            return;
        }
        try (Transaction txLarge = Transaction.openOuter()) {
            inserted = items.insert(ItemVariant.of(MachineContent.FERTILIZER_ITEM), Long.MAX_VALUE, txLarge);
            txLarge.commit();
        }
        if (inserted != 64 || blockEntity.inventory().getStackInSlot(0).getCount() != 64) {
            helper.fail("Fabric item adapter must accept Long.MAX_VALUE without overflow: accepted=" + inserted
                + ", stored=" + blockEntity.inventory().getStackInSlot(0).getCount());
            return;
        }
        resetBlockEntity(helper, pos);
        blockEntity = blockEntityAt(helper, pos);
        items = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP);
        if (blockEntity == null || items == null) {
            helper.fail("Item storage missing before nested transactions");
            return;
        }
        try (Transaction outer = Transaction.openOuter()) {
            items.insert(ItemVariant.of(MachineContent.FERTILIZER_ITEM), 10, outer);
            try (Transaction middle = outer.openNested()) {
                items.insert(ItemVariant.of(MachineContent.FERTILIZER_ITEM), 10, middle);
                try (Transaction inner = middle.openNested()) {
                    items.insert(ItemVariant.of(MachineContent.FERTILIZER_ITEM), 10, inner);
                }
            }
            outer.commit();
        }
        if (blockEntity.inventory().getStackInSlot(0).getCount() != 10) {
            helper.fail("Fabric item three-level rollback mismatch: stored="
                + blockEntity.inventory().getStackInSlot(0).getCount());
            return;
        }
        long directInserted = items.insert(ItemVariant.of(MachineContent.FERTILIZER_ITEM), 5, null);
        if (directInserted != 5 || blockEntity.inventory().getStackInSlot(0).getCount() != 15) {
            helper.fail("Fabric item direct insert failed: accepted=" + directInserted
                + ", stored=" + blockEntity.inventory().getStackInSlot(0).getCount());
            return;
        }
        blockEntity.inventory().insertInternal(1, new ItemStack(MachineContent.FERTILIZER_ITEM, 8), false);
        long directExtracted = items.extract(ItemVariant.of(MachineContent.FERTILIZER_ITEM), 3, null);
        if (directExtracted != 3 || blockEntity.inventory().getStackInSlot(1).getCount() != 5) {
            helper.fail("Fabric item direct extract failed: extracted=" + directExtracted
                + ", output=" + blockEntity.inventory().getStackInSlot(1).getCount());
            return;
        }
        helper.succeed();
    }

    public static void testAdapterEnergy(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.BATTERY_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BatteryBlockEntity blockEntity)) {
            helper.fail("Battery block entity missing");
            return;
        }
        AdapterGameTestScenarios.verifyEnergySimCommitAbort(helper, blockEntity.energyStorage());
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, MachineContent.BATTERY_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BatteryBlockEntity resetEntity)) {
            helper.fail("Battery block entity missing after reset");
            return;
        }
        blockEntity = resetEntity;
        EnergyStorage energy = EnergyStorage.SIDED.find(
            helper.getLevel(), helper.absolutePos(pos), Direction.NORTH);
        if (energy == null) {
            helper.fail("Energy storage missing");
            return;
        }
        try (Transaction txSim = Transaction.openOuter()) {
            if (energy.insert(50_000, txSim) != 50_000) {
                helper.fail("Fabric energy adapter simulate failed");
                return;
            }
        }
        if (blockEntity.energyStorage().getStored() != 0) {
            helper.fail("Fabric energy adapter abort must roll back the simulated insert");
            return;
        }
        try (Transaction txCommit = Transaction.openOuter()) {
            if (energy.insert(50_000, txCommit) != 50_000) {
                helper.fail("Fabric energy adapter transaction insert failed");
                return;
            }
            txCommit.commit();
        }
        if (blockEntity.energyStorage().getStored() != 50_000) {
            helper.fail("Fabric energy adapter commit must persist the change");
            return;
        }
        try (Transaction txAbort = Transaction.openOuter()) {
            energy.insert(20_000, txAbort);
        }
        if (blockEntity.energyStorage().getStored() != 50_000) {
            helper.fail("Fabric energy adapter abort must roll back");
            return;
        }
        try (Transaction outer = Transaction.openOuter()) {
            energy.insert(10_000, outer);
            try (Transaction inner = Transaction.openNested(outer)) {
                energy.insert(10_000, inner);
                inner.commit();
            }
        }
        if (blockEntity.energyStorage().getStored() != 50_000) {
            helper.fail("Fabric energy adapter nested abort must roll back to the outer snapshot");
            return;
        }
        try (Transaction outer = Transaction.openOuter()) {
            energy.insert(10_000, outer);
            try (Transaction inner = Transaction.openNested(outer)) {
                energy.insert(10_000, inner);
                inner.commit();
            }
            outer.commit();
        }
        if (blockEntity.energyStorage().getStored() != 70_000) {
            helper.fail("Fabric energy adapter nested commit must keep the whole change");
            return;
        }
        if (energy.insert(30_000, null) != 30_000 || blockEntity.energyStorage().getStored() != 100_000) {
            helper.fail("Fabric energy adapter direct insert failed");
            return;
        }
        blockEntity.energyStorage().setStored(0);
        try (Transaction outer = Transaction.openOuter()) {
            energy.insert(100, outer);
            try (Transaction middle = outer.openNested()) {
                energy.insert(100, middle);
                try (Transaction inner = middle.openNested()) {
                    energy.insert(100, inner);
                }
                if (blockEntity.energyStorage().getStored() != 200) {
                    helper.fail("Fabric energy inner abort mismatch: stored="
                        + blockEntity.energyStorage().getStored());
                    return;
                }
            }
            if (blockEntity.energyStorage().getStored() != 100) {
                helper.fail("Fabric energy middle abort mismatch: stored="
                    + blockEntity.energyStorage().getStored());
                return;
            }
            outer.commit();
        }
        if (blockEntity.energyStorage().getStored() != 100) {
            helper.fail("Fabric energy three-level commit mismatch: stored="
                + blockEntity.energyStorage().getStored());
            return;
        }
        helper.succeed();
    }

    public static void testAdapterFluid(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        InjectorBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        AdapterGameTestScenarios.verifyFluidSimCommitAbort(helper, blockEntity.fluidTanks()[1]);
        resetBlockEntity(helper, pos);
        blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        var tank = FluidStorage.SIDED.find(
            helper.getLevel(), helper.absolutePos(pos), Direction.UP);
        if (tank == null) {
            helper.fail("Fluid storage missing");
            return;
        }
        FluidVariant water = FluidVariant.of(Fluids.WATER);
        FluidVariant nutrient = FluidVariant.of(FabricPlatform.NUTRIENT_SOURCE);
        long dropletsPerMb = FabricAdapters.DROPLETS_PER_MB;
        long filled = tank.insert(water, 1000 * dropletsPerMb, null);
        if (filled != 1000 * dropletsPerMb || blockEntity.getWater() != 1000) {
            helper.fail("Fabric injector water input failed");
            return;
        }
        long versionBeforeDirectChange = tank.getVersion();
        blockEntity.fillNutrient(1000);
        if (tank.getVersion() <= versionBeforeDirectChange) {
            helper.fail("Fabric fluid version must change after a direct machine tank mutation: before="
                + versionBeforeDirectChange + ", after=" + tank.getVersion());
            return;
        }
        long drained = tank.extract(nutrient, 400 * dropletsPerMb, null);
        if (drained != 400 * dropletsPerMb || blockEntity.getNutrientFluid() != 600
            || blockEntity.getWater() != 1000) {
            helper.fail("Fabric injector nutrient output must use the output tank");
            return;
        }
        try (Transaction txCommit = Transaction.openOuter()) {
            if (tank.insert(water, 300 * dropletsPerMb, txCommit) != 300 * dropletsPerMb) {
                helper.fail("Fabric injector transaction water input failed");
                return;
            }
            txCommit.commit();
        }
        if (blockEntity.getWater() != 1300) {
            helper.fail("Fabric injector commit must persist the water input");
            return;
        }
        try (Transaction txAbort = Transaction.openOuter()) {
            tank.extract(nutrient, 300 * dropletsPerMb, txAbort);
        }
        if (blockEntity.getNutrientFluid() != 600) {
            helper.fail("Fabric injector abort must restore the nutrient output");
            return;
        }
        try (Transaction outer = Transaction.openOuter()) {
            tank.insert(water, 100 * dropletsPerMb, outer);
            try (Transaction middle = outer.openNested()) {
                tank.insert(water, 100 * dropletsPerMb, middle);
                try (Transaction inner = middle.openNested()) {
                    tank.insert(water, 100 * dropletsPerMb, inner);
                }
                if (blockEntity.getWater() != 1500) {
                    helper.fail("Fabric fluid inner abort mismatch: water=" + blockEntity.getWater());
                    return;
                }
            }
            if (blockEntity.getWater() != 1400) {
                helper.fail("Fabric fluid middle abort mismatch: water=" + blockEntity.getWater());
                return;
            }
            outer.commit();
        }
        if (blockEntity.getWater() != 1400) {
            helper.fail("Fabric fluid three-level commit mismatch: water=" + blockEntity.getWater());
            return;
        }
        helper.succeed();
    }

    public static void testAdapterSaveLoad(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        InjectorBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        AdapterGameTestScenarios.verifySaveLoad(helper, blockEntity);
    }

    public static void testAdapterMenu(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.BATTERY_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BatteryBlockEntity blockEntity)) {
            helper.fail("Battery block entity missing");
            return;
        }
        blockEntity.energyStorage().setStored(100_000);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        MachineMenu menu = new MachineMenu(
            FabricPlatform.batteryMenuType(), 1, player.getInventory(), blockEntity);
        AdapterGameTestScenarios.verifyMenuData(helper, menu);
        AdapterGameTestScenarios.verifyMenuClientSync(helper, FabricPlatform.batteryMenuType());
    }

    // Parser/clamp/defaults via the explicit synchronous reload —
    // deterministic and independent of the file watcher.
    public static void testAdapterConfigRanges(GameTestHelper helper) {
        AdapterGameTestScenarios.verifyConfigRanges(helper);
    }

    public static void testAdapterIdealGrowthBoosts(GameTestHelper helper) {
        AdapterGameTestScenarios.verifyIdealGrowthBoostConfig(helper);
    }

    public static void testAdapterSurvivalRecipes(GameTestHelper helper) {
        AdapterGameTestScenarios.verifySurvivalRecipes(helper);
    }

    public static void testAdapterConfig(GameTestHelper helper) {
        Path path = FabricLoader.getInstance()
            .getConfigDir().resolve("emergingtechnology-adapter.json");
        writeConfig(path, 7, false);
        FabricConfigAdapter.reload(path);
        if (FabricConfigAdapter.currentValues().getInt(AdapterConfigSchema.SECTION_DIFFUSER, DIFFUSER_RANGE) != 7
            || FabricConfigAdapter.currentValues().getBool(AdapterConfigSchema.SECTION_DIFFUSER,
                AdapterConfigSchema.PARAM_DISABLED)) {
            helper.fail("Config reload must apply real Diffuser values");
            return;
        }
        writeConfig(path, 5_000_000, true);
        FabricConfigAdapter.reload(path);
        if (FabricConfigAdapter.currentValues().getInt(AdapterConfigSchema.SECTION_DIFFUSER, DIFFUSER_RANGE) != 10
            || !FabricConfigAdapter.currentValues().getBool(AdapterConfigSchema.SECTION_DIFFUSER,
                AdapterConfigSchema.PARAM_DISABLED)) {
            helper.fail("Config reload must clamp Diffuser range and preserve its disabled flag");
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (Exception error) {
            helper.fail("Config defaults restore failed: " + error);
            return;
        }
        FabricConfigAdapter.reload(path);
        if (FabricConfigAdapter.currentValues().getInt(AdapterConfigSchema.SECTION_DIFFUSER, DIFFUSER_RANGE) != 4
            || FabricConfigAdapter.currentValues().getBool(AdapterConfigSchema.SECTION_DIFFUSER,
                AdapterConfigSchema.PARAM_DISABLED)) {
            helper.fail("Config defaults must restore real Diffuser values after reload");
            return;
        }
        helper.succeed();
    }

    // WatchService check: the ONLY success path is the watcher applying the
    // new value (succeedWhen retries until it fires). The watcher works in
    // real time, so the test instance carries an increased maxTicks.
    public static void testAdapterConfigReload(GameTestHelper helper) {
        Path path = FabricLoader.getInstance()
            .getConfigDir().resolve("emergingtechnology-adapter.json");
        writeConfig(path, 7, false);
        helper.succeedWhen(() -> {
            if (FabricConfigAdapter.currentValues().getInt(AdapterConfigSchema.SECTION_DIFFUSER, DIFFUSER_RANGE) != 7
                || FabricConfigAdapter.currentValues().getBool(AdapterConfigSchema.SECTION_DIFFUSER,
                    AdapterConfigSchema.PARAM_DISABLED)) {
                helper.fail("Config watcher must reload real Diffuser values");
            }
        });
    }

    // Writes the full config file with every section the gametests rely on:
    // the machine reload test writes the same shape concurrently, so partial
    // files would erase the other test's values (both tests run in parallel).
    private static void writeConfig(Path path, int diffuserRange, boolean disabled) {
        try {
            JsonObject root = new JsonObject();
            JsonObject diffuser = new JsonObject();
            diffuser.addProperty(DIFFUSER_RANGE, diffuserRange);
            diffuser.addProperty(AdapterConfigSchema.PARAM_DISABLED, disabled);
            root.add(AdapterConfigSchema.SECTION_DIFFUSER, diffuser);
            JsonObject biomass = new JsonObject();
            // Every config writer keeps the machine reload value, so the
            // parallel reload tests never erase each other's keys.
            biomass.addProperty("energyGenerated", 777);
            root.add(AdapterConfigSchema.SECTION_BIOMASS, biomass);
            Files.createDirectories(path.getParent());
            Files.writeString(path, new GsonBuilder().create().toJson(root));
        } catch (Exception error) {
            throw new RuntimeException("Config write failed: " + error, error);
        }
    }

    // Registers the adapter scenarios as vanilla test functions; the datapack
    // test instances call them by name.
    public static void registerTestFunctions() {
        Identifier base = Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "gametests");
        register(base.withPath(base.getPath() + "/test_adapter_block"), FabricAdapterGameTests::testAdapterBlock);
        register(base.withPath(base.getPath() + "/test_adapter_items"), FabricAdapterGameTests::testAdapterItems);
        register(base.withPath(base.getPath() + "/test_adapter_energy"), FabricAdapterGameTests::testAdapterEnergy);
        register(base.withPath(base.getPath() + "/test_adapter_fluid"), FabricAdapterGameTests::testAdapterFluid);
        register(base.withPath(base.getPath() + "/test_adapter_save_load"), FabricAdapterGameTests::testAdapterSaveLoad);
        register(base.withPath(base.getPath() + "/test_adapter_menu"), FabricAdapterGameTests::testAdapterMenu);
        register(base.withPath(base.getPath() + "/test_adapter_config"), FabricAdapterGameTests::testAdapterConfig);
        register(base.withPath(base.getPath() + "/test_adapter_config_ranges"), FabricAdapterGameTests::testAdapterConfigRanges);
        register(base.withPath(base.getPath() + "/test_adapter_ideal_growth_boosts"), FabricAdapterGameTests::testAdapterIdealGrowthBoosts);
        register(base.withPath(base.getPath() + "/test_adapter_survival_recipes"), FabricAdapterGameTests::testAdapterSurvivalRecipes);
        register(base.withPath(base.getPath() + "/test_adapter_config_reload"), FabricAdapterGameTests::testAdapterConfigReload);
    }

    private static void register(Identifier id, Consumer<GameTestHelper> test) {
        Registry.register(BuiltInRegistries.TEST_FUNCTION, id, test);
    }
}
