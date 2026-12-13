package io.moonman.emergingtechnology.fabric;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.content.AdapterProbeBlockEntity;
import io.moonman.emergingtechnology.content.AdapterProbeContent;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.gametest.AdapterGameTestScenarios;
import io.moonman.emergingtechnology.menu.AdapterProbeMenu;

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
import net.minecraft.world.item.Items;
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

    private FabricAdapterGameTests() {
    }

    private static AdapterProbeBlockEntity blockEntityAt(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof AdapterProbeBlockEntity blockEntity)) {
            helper.fail("Adapter test block entity missing");
            return null;
        }
        return blockEntity;
    }

    private static void resetBlockEntity(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, AdapterProbeContent.ADAPTER_PROBE_BLOCK);
    }

    public static void testAdapterBlock(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, AdapterProbeContent.ADAPTER_PROBE_BLOCK);
        AdapterProbeBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        AdapterGameTestScenarios.verifyBlock(helper);
    }

    public static void testAdapterItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, AdapterProbeContent.ADAPTER_PROBE_BLOCK);
        AdapterProbeBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        AdapterGameTestScenarios.verifyItemHandlerSimCommitAbort(helper, blockEntity.getItems());
        // The main scenario leaves the input slot occupied; reset before the
        // ContainerStorage checks so they start from an empty machine.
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
        // ContainerStorage is managed by the fabric transaction machinery,
        // so this insert must run inside a committed transaction.
        try (Transaction tx =
                 Transaction.openOuter()) {
            inserted = items.insert(ItemVariant.of(
                new ItemStack(Items.GOLD_INGOT, 20)), 20, tx);
            tx.commit();
        }
        if (inserted != 20 || blockEntity.getItems().getStackInSlot(0).getCount() != 20) {
            helper.fail("Fabric item adapter insert failed");
            return;
        }
        // Abort: a closed-but-uncommitted transaction must roll back.
        try (Transaction txAbort =
                 Transaction.openOuter()) {
            items.insert(ItemVariant.of(
                new ItemStack(Items.DIAMOND, 4)), 4, txAbort);
        }
        if (blockEntity.getItems().getStackInSlot(0).getCount() != 20) {
            helper.fail("Fabric item adapter abort must roll back");
            return;
        }
        helper.succeed();
    }

    public static void testAdapterEnergy(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, AdapterProbeContent.ADAPTER_PROBE_BLOCK);
        AdapterProbeBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        AdapterGameTestScenarios.verifyEnergySimCommitAbort(helper, blockEntity.getEnergy());
        resetBlockEntity(helper, pos);
        blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        EnergyStorage energy = EnergyStorage.SIDED.find(
            helper.getLevel(), helper.absolutePos(pos), Direction.UP);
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
        if (blockEntity.getEnergy().getStored() != 0) {
            helper.fail("Fabric energy adapter abort must roll back the simulated insert");
            return;
        }
        // Commit: a committed transaction must persist the change.
        try (Transaction txCommit = Transaction.openOuter()) {
            if (energy.insert(50_000, txCommit) != 50_000) {
                helper.fail("Fabric energy adapter transaction insert failed");
                return;
            }
            txCommit.commit();
        }
        if (blockEntity.getEnergy().getStored() != 50_000) {
            helper.fail("Fabric energy adapter commit must persist the change");
            return;
        }
        // Abort: a closed-but-uncommitted transaction must roll back.
        try (Transaction txAbort = Transaction.openOuter()) {
            energy.insert(20_000, txAbort);
        }
        if (blockEntity.getEnergy().getStored() != 50_000) {
            helper.fail("Fabric energy adapter abort must roll back");
            return;
        }
        // Nested transactions: an inner commit must not survive the outer
        // abort, and the outer commit must keep the whole change.
        try (Transaction outer = Transaction.openOuter()) {
            energy.insert(10_000, outer);
            try (Transaction inner = Transaction.openNested(outer)) {
                energy.insert(10_000, inner);
                inner.commit();
            }
        }
        if (blockEntity.getEnergy().getStored() != 50_000) {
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
        if (blockEntity.getEnergy().getStored() != 70_000) {
            helper.fail("Fabric energy adapter nested commit must keep the whole change");
            return;
        }
        // Direct (null context) call applies immediately.
        if (energy.insert(50_000, null) != 50_000 || blockEntity.getEnergy().getStored() != 120_000) {
            helper.fail("Fabric energy adapter direct insert failed");
            return;
        }
        helper.succeed();
    }

    public static void testAdapterFluid(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, AdapterProbeContent.ADAPTER_PROBE_BLOCK);
        AdapterProbeBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        AdapterGameTestScenarios.verifyFluidSimCommitAbort(helper, blockEntity.getTank());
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
        long dropletsPerMb = FabricAdapters.DROPLETS_PER_MB;
        long filled = tank.insert(water, 1000 * dropletsPerMb, null);
        if (filled != 1000 * dropletsPerMb || blockEntity.getTank().getStoredMb() != 1000) {
            helper.fail("Fabric fluid adapter fill failed");
            return;
        }
        long drained = tank.extract(water, 400 * dropletsPerMb, null);
        if (drained != 400 * dropletsPerMb || blockEntity.getTank().getStoredMb() != 600) {
            helper.fail("Fabric fluid adapter drain failed");
            return;
        }
        // Transaction commit must persist, abort must roll back.
        try (Transaction txCommit = Transaction.openOuter()) {
            if (tank.insert(water, 300 * dropletsPerMb, txCommit) != 300 * dropletsPerMb) {
                helper.fail("Fabric fluid adapter transaction fill failed");
                return;
            }
            txCommit.commit();
        }
        if (blockEntity.getTank().getStoredMb() != 900) {
            helper.fail("Fabric fluid adapter commit must persist the change");
            return;
        }
        try (Transaction txAbort = Transaction.openOuter()) {
            tank.extract(water, 300 * dropletsPerMb, txAbort);
        }
        if (blockEntity.getTank().getStoredMb() != 900) {
            helper.fail("Fabric fluid adapter abort must roll back");
            return;
        }
        helper.succeed();
    }

    public static void testAdapterSaveLoad(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, AdapterProbeContent.ADAPTER_PROBE_BLOCK);
        AdapterProbeBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        AdapterGameTestScenarios.verifySaveLoad(helper, blockEntity);
    }

    public static void testAdapterMenu(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, AdapterProbeContent.ADAPTER_PROBE_BLOCK);
        AdapterProbeBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        blockEntity.getEnergy().receive(100_000, false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AdapterProbeMenu menu = new AdapterProbeMenu(
            FabricPlatform.adapterProbeMenuType(), 1, player.getInventory(), blockEntity);
        AdapterGameTestScenarios.verifyMenuData(helper, menu);
        AdapterGameTestScenarios.verifyMenuClientSync(helper, FabricPlatform.adapterProbeMenuType());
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
        // Parser: a written value is picked up by an explicit reload.
        writeConfig(path, 7, false);
        FabricConfigAdapter.reload(path);
        if (FabricConfigAdapter.currentValues().getInt(AdapterConfigSchema.SECTION_ADAPTER, AdapterConfigSchema.PARAM_TEST_VALUE) != 7
            || FabricConfigAdapter.currentValues().getBool(AdapterConfigSchema.SECTION_ADAPTER, AdapterConfigSchema.PARAM_ENABLED)) {
            helper.fail("Config reload must pick up a written value");
            return;
        }
        // Out-of-range values must clamp to the schema range.
        writeConfig(path, 5_000_000, true);
        FabricConfigAdapter.reload(path);
        if (FabricConfigAdapter.currentValues().getInt(AdapterConfigSchema.SECTION_ADAPTER, AdapterConfigSchema.PARAM_TEST_VALUE) != 1_000_000) {
            helper.fail("Config reload must clamp to the schema range");
            return;
        }
        // Defaults: deleting the file restores the schema defaults.
        try {
            Files.deleteIfExists(path);
        } catch (Exception error) {
            helper.fail("Config defaults restore failed: " + error);
            return;
        }
        FabricConfigAdapter.reload(path);
        if (FabricConfigAdapter.currentValues().getInt(AdapterConfigSchema.SECTION_ADAPTER, AdapterConfigSchema.PARAM_TEST_VALUE) != 1
            || !FabricConfigAdapter.currentValues().getBool(AdapterConfigSchema.SECTION_ADAPTER, AdapterConfigSchema.PARAM_ENABLED)) {
            helper.fail("Config defaults must restore after reload");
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
        writeConfig(path, 42, false);
        helper.succeedWhen(() -> {
            if (FabricConfigAdapter.currentValues().getInt(AdapterConfigSchema.SECTION_ADAPTER, AdapterConfigSchema.PARAM_TEST_VALUE) != 42
                || FabricConfigAdapter.currentValues().getBool(AdapterConfigSchema.SECTION_ADAPTER, AdapterConfigSchema.PARAM_ENABLED)) {
                helper.fail("Config watcher must reload new values");
            }
        });
    }

    // Writes the full config file with every section the gametests rely on:
    // the machine reload test writes the same shape concurrently, so partial
    // files would erase the other test's values (both tests run in parallel).
    private static void writeConfig(Path path, int testValue, boolean enabled) {
        try {
            JsonObject root = new JsonObject();
            JsonObject adapter = new JsonObject();
            adapter.addProperty(AdapterConfigSchema.PARAM_TEST_VALUE, testValue);
            adapter.addProperty(AdapterConfigSchema.PARAM_ENABLED, enabled);
            root.add(AdapterConfigSchema.SECTION_ADAPTER, adapter);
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
