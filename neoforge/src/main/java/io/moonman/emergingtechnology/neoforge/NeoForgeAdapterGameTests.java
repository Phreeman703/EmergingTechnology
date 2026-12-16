package io.moonman.emergingtechnology.neoforge;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MultiloaderConfigSchema;
import io.moonman.emergingtechnology.content.AdapterProbeBlockEntity;
import io.moonman.emergingtechnology.content.AdapterProbeContent;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.gametest.AdapterGameTestScenarios;
import io.moonman.emergingtechnology.menu.AdapterProbeMenu;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlParser;

// NeoForge adapter tests over the transfer API. Transactions are real: an
// operation inside an open transaction is applied optimistically and rolled
// back on abort, and only tx.commit() persists it; a null context is a direct
// committed call. The gametest functions are registered into the vanilla test
// function registry and the datapack test instances reference them,
// mirroring the fabric module.
public final class NeoForgeAdapterGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
        DeferredRegister.create(Registries.TEST_FUNCTION, MachineContent.MOD_ID);

    static {
        TEST_FUNCTIONS.register("gametests/test_adapter_block", () -> NeoForgeAdapterGameTests::testAdapterBlock);
        TEST_FUNCTIONS.register("gametests/test_adapter_items", () -> NeoForgeAdapterGameTests::testAdapterItems);
        TEST_FUNCTIONS.register("gametests/test_adapter_energy", () -> NeoForgeAdapterGameTests::testAdapterEnergy);
        TEST_FUNCTIONS.register("gametests/test_adapter_fluid", () -> NeoForgeAdapterGameTests::testAdapterFluid);
        TEST_FUNCTIONS.register("gametests/test_adapter_save_load", () -> NeoForgeAdapterGameTests::testAdapterSaveLoad);
        TEST_FUNCTIONS.register("gametests/test_adapter_menu", () -> NeoForgeAdapterGameTests::testAdapterMenu);
        TEST_FUNCTIONS.register("gametests/test_adapter_config_ranges", () -> NeoForgeAdapterGameTests::testAdapterConfigRanges);
        TEST_FUNCTIONS.register("gametests/test_adapter_config_file", () -> NeoForgeAdapterGameTests::testAdapterConfigFile);
        TEST_FUNCTIONS.register("gametests/test_adapter_ideal_growth_boosts", () -> NeoForgeAdapterGameTests::testAdapterIdealGrowthBoosts);
        TEST_FUNCTIONS.register("gametests/test_adapter_survival_recipes", () -> NeoForgeAdapterGameTests::testAdapterSurvivalRecipes);
    }

    private NeoForgeAdapterGameTests() {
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

        public static void testAdapterConfigRanges(GameTestHelper helper) {
        AdapterGameTestScenarios.verifyConfigRanges(helper);
    }

    public static void testAdapterIdealGrowthBoosts(GameTestHelper helper) {
        AdapterGameTestScenarios.verifyIdealGrowthBoostConfig(helper);
    }

    public static void testAdapterSurvivalRecipes(GameTestHelper helper) {
        AdapterGameTestScenarios.verifySurvivalRecipes(helper);
    }

    public static void testAdapterConfigFile(GameTestHelper helper) {
        MultiloaderConfigSchema.MultiloaderConfig previous = NeoForgeConfigAdapter.currentValues();
        Path path = null;
        try {
            path = Files.createTempFile("emergingtechnology-neoforge-config-", ".toml");
            Files.writeString(path, """
                [boosts.dirt]
                wheatAddedProbability = 37
                [biomass]
                disabled = true
                [syntheticfood]
                chickenHungerSaturation = 2.5
                """);
            CommentedConfig config = new TomlParser().parse(Files.newBufferedReader(path));
            NeoForgeConfigAdapter.SPEC.acceptConfig(loadedConfig(config));
            MultiloaderConfigSchema.MultiloaderConfig values = NeoForgeConfigAdapter.currentValues();
            if (values.getInt("boosts.dirt", "wheatAddedProbability") != 37
                || !values.getBool(AdapterConfigSchema.SECTION_BIOMASS, AdapterConfigSchema.PARAM_DISABLED)
                || values.getDouble(AdapterConfigSchema.SECTION_SYNTHETIC_FOOD, "chickenHungerSaturation") != 2.5) {
                helper.fail("NeoForge config reload must apply boost, boolean and double values from the real file");
                return;
            }
            if (config.get(List.of("boosts", "boosts", "dirt", "wheatAddedProbability")) != null) {
                helper.fail("NeoForge config must not accumulate a second boosts path segment");
                return;
            }
        } catch (Exception error) {
            helper.fail("NeoForge config file test failed: " + error);
            return;
        } finally {
            NeoForgeConfigAdapter.SPEC.acceptConfig(loadedConfig(snapshotAsConfig(previous)));
            if (path != null) {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception error) {
                    helper.fail("NeoForge config test cleanup failed: " + error);
                }
            }
        }
        helper.succeed();
    }

    private static IConfigSpec.ILoadedConfig loadedConfig(CommentedConfig config) {
        try {
            // The public spec API consumes this sealed implementation; no save
            // callback is needed for the synchronous in-memory test.
            var constructor = Class.forName("net.neoforged.fml.config.LoadedConfig")
                .getDeclaredConstructor(CommentedConfig.class, Path.class, ModConfig.class);
            constructor.setAccessible(true);
            return (IConfigSpec.ILoadedConfig) constructor.newInstance(config, null, currentModConfig());
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot create the NeoForge loaded-config test bridge", error);
        }
    }

    private static ModConfig currentModConfig() throws ReflectiveOperationException {
        var loadedField = NeoForgeConfigAdapter.SPEC.getClass().getDeclaredField("loadedConfig");
        loadedField.setAccessible(true);
        Object loaded = loadedField.get(NeoForgeConfigAdapter.SPEC);
        if (loaded == null) {
            throw new IllegalStateException("The production config must be loaded before the test");
        }
        var modConfigField = loaded.getClass().getDeclaredField("modConfig");
        modConfigField.setAccessible(true);
        return (ModConfig) modConfigField.get(loaded);
    }

    private static CommentedConfig snapshotAsConfig(MultiloaderConfigSchema.MultiloaderConfig snapshot) {
        CommentedConfig config = CommentedConfig.inMemory();
        for (MultiloaderConfigSchema.IntEntry entry : AdapterConfigSchema.SCHEMA.ints().values()) {
            List<String> path = new ArrayList<>(List.of(entry.section().split("\\.")));
            path.add(entry.key());
            config.set(path, snapshot.getInt(entry.section(), entry.key()));
        }
        for (MultiloaderConfigSchema.BoolEntry entry : AdapterConfigSchema.SCHEMA.bools().values()) {
            List<String> path = new ArrayList<>(List.of(entry.section().split("\\.")));
            path.add(entry.key());
            config.set(path, snapshot.getBool(entry.section(), entry.key()));
        }
        for (MultiloaderConfigSchema.DoubleEntry entry : AdapterConfigSchema.SCHEMA.doubles().values()) {
            List<String> path = new ArrayList<>(List.of(entry.section().split("\\.")));
            path.add(entry.key());
            config.set(path, snapshot.getDouble(entry.section(), entry.key()));
        }
        return config;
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
        resetBlockEntity(helper, pos);
        blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        var items = Capabilities.Item.BLOCK.getCapability(helper.getLevel(),
            helper.absolutePos(pos), helper.getLevel().getBlockState(helper.absolutePos(pos)), blockEntity, Direction.UP);
        if (items == null) {
            helper.fail("Item capability missing");
            return;
        }
        // Components must survive the adapter: ItemResource carries item +
        // data components and the handler must convert losslessly.
        ItemStack named = new ItemStack(Items.GOLD_INGOT);
        named.set(DataComponents.CUSTOM_NAME,
            Component.literal("adapter-probe"));
        int namedInserted;
        try (Transaction tx =
                 Transaction.openRoot()) {
            namedInserted = items.insert(0, ItemResource.of(named), 3, tx);
            tx.commit();
        }
        if (namedInserted != 3
            || !Component.literal("adapter-probe").equals(
                blockEntity.getItems().getStackInSlot(0).get(DataComponents.CUSTOM_NAME))) {
            helper.fail("NeoForge item adapter must preserve item components");
            return;
        }
        ItemStack extractedBack;
        try (Transaction tx =
                 Transaction.openRoot()) {
            if (items.extract(0, ItemResource.of(named), 2, tx) != 2) {
                helper.fail("NeoForge item adapter extract failed");
                return;
            }
            tx.commit();
        }
        extractedBack = blockEntity.getItems().getStackInSlot(0);
        if (extractedBack.getCount() != 1
            || !Component.literal("adapter-probe").equals(
                extractedBack.get(DataComponents.CUSTOM_NAME))) {
            helper.fail("NeoForge item adapter must keep components on extract");
            return;
        }
        resetBlockEntity(helper, pos);
        blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        items = Capabilities.Item.BLOCK.getCapability(helper.getLevel(),
            helper.absolutePos(pos), helper.getLevel().getBlockState(helper.absolutePos(pos)), blockEntity, Direction.UP);
        if (items == null) {
            helper.fail("Item capability missing after reset");
            return;
        }
        int inserted = items.insert(0, ItemResource.of(new ItemStack(Items.GOLD_INGOT)), 20, null);
        if (inserted != 20 || blockEntity.getItems().getStackInSlot(0).getCount() != 20) {
            helper.fail("NeoForge item adapter insert failed");
            return;
        }
        if (items.insert(1, ItemResource.of(new ItemStack(Items.DIAMOND)), 4, null) != 0) {
            helper.fail("NeoForge item adapter must respect the output slot");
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
        EnergyHandler energy = Capabilities.Energy.BLOCK.getCapability(helper.getLevel(),
            helper.absolutePos(pos), helper.getLevel().getBlockState(helper.absolutePos(pos)), blockEntity, Direction.UP);
        if (energy == null) {
            helper.fail("Energy capability missing");
            return;
        }
        // Simulate: an aborted transaction must leave the storage untouched.
        // Mid-transaction the change is applied optimistically; the assertion
        // moves AFTER the close, where abort must have restored the state.
        long simulated;
        try (Transaction txSim = Transaction.openRoot()) {
            simulated = energy.insert(50_000, txSim);
        }
        if (simulated != 50_000 || blockEntity.getEnergy().getStored() != 0) {
            helper.fail("NeoForge energy adapter simulate failed");
            return;
        }
        // Commit: a committed transaction must persist the change.
        try (Transaction txCommit = Transaction.openRoot()) {
            if (energy.insert(50_000, txCommit) != 50_000) {
                helper.fail("NeoForge energy adapter transaction insert failed");
                return;
            }
            txCommit.commit();
        }
        if (blockEntity.getEnergy().getStored() != 50_000) {
            helper.fail("NeoForge energy adapter commit must persist the change");
            return;
        }
        // Abort: a closed-but-uncommitted transaction must roll back.
        try (Transaction txAbort = Transaction.openRoot()) {
            energy.insert(20_000, txAbort);
        }
        if (blockEntity.getEnergy().getStored() != 50_000) {
            helper.fail("NeoForge energy adapter abort must roll back");
            return;
        }
        // Direct (null context) call applies immediately.
        if (energy.insert(50_000, null) != 50_000 || blockEntity.getEnergy().getStored() != 100_000) {
            helper.fail("NeoForge energy adapter direct insert failed");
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
        var tank = Capabilities.Fluid.BLOCK.getCapability(helper.getLevel(),
            helper.absolutePos(pos), helper.getLevel().getBlockState(helper.absolutePos(pos)), blockEntity, Direction.UP);
        if (tank == null) {
            helper.fail("Fluid capability missing");
            return;
        }
        FluidResource water = FluidResource.of(Fluids.WATER);
        int filled = tank.insert(0, water, 1000, null);
        if (filled != 1000 || blockEntity.getTank().getStoredMb() != 1000) {
            helper.fail("NeoForge fluid adapter fill failed");
            return;
        }
        int drained = tank.extract(0, water, 400, null);
        if (drained != 400 || blockEntity.getTank().getStoredMb() != 600) {
            helper.fail("NeoForge fluid adapter drain failed");
            return;
        }
        // Transaction commit must persist, abort must roll back.
        try (Transaction txCommit = Transaction.openRoot()) {
            if (tank.insert(0, water, 300, txCommit) != 300) {
                helper.fail("NeoForge fluid adapter transaction fill failed");
                return;
            }
            txCommit.commit();
        }
        if (blockEntity.getTank().getStoredMb() != 900) {
            helper.fail("NeoForge fluid adapter commit must persist the change");
            return;
        }
        try (Transaction txAbort = Transaction.openRoot()) {
            tank.extract(0, water, 300, txAbort);
        }
        if (blockEntity.getTank().getStoredMb() != 900) {
            helper.fail("NeoForge fluid adapter abort must roll back");
            return;
        }
        for (var fluid : List.of(NeoForgeFluids.NUTRIENT_SOURCE, NeoForgeFluids.NUTRIENT_FLOWING,
            NeoForgeFluids.CARBON_DIOXIDE_SOURCE, NeoForgeFluids.CARBON_DIOXIDE_FLOWING)) {
            FluidStack small = new FluidStack(fluid.get(), 60);
            FluidStack bucket = new FluidStack(fluid.get(), 1000);
            String path = fluid.getId().getPath();
            String basePath = path.endsWith("_flowing") ? path.substring(0, path.length() - 8) : path;
            String expectedDescription = "fluid." + MachineContent.MOD_ID + "." + basePath;
            if (small.getAmount() != 60 || bucket.getAmount() != 1000
                || !small.getDescriptionId().equals(expectedDescription)
                || !bucket.getDescriptionId().equals(expectedDescription)
                || small.getHoverName().getString().isEmpty() || bucket.getHoverName().getString().isEmpty()
                || fluid.get().getFluidType() == null) {
                helper.fail("Every NeoForge fluid must expose a FluidType and valid 60/1000 mB JEI stacks: "
                    + fluid.getId());
                return;
            }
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
            NeoForgePlatform.adapterProbeMenuType(), 1, player.getInventory(), blockEntity);
        AdapterGameTestScenarios.verifyMenuData(helper, menu);
        AdapterGameTestScenarios.verifyMenuClientSync(helper, NeoForgePlatform.adapterProbeMenuType());
    }
}
