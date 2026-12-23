package io.moonman.emergingtechnology.neoforge;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MultiloaderConfigSchema;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.gametest.AdapterGameTestScenarios;
import io.moonman.emergingtechnology.machines.battery.BatteryBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;
import io.moonman.emergingtechnology.recipes.RecipeInputs;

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
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.crafting.CustomDisplayIngredient;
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

        public static void testAdapterConfigRanges(GameTestHelper helper) {
        AdapterGameTestScenarios.verifyConfigRanges(helper);
    }

    public static void testAdapterIdealGrowthBoosts(GameTestHelper helper) {
        AdapterGameTestScenarios.verifyIdealGrowthBoostConfig(helper);
    }

    public static void testAdapterSurvivalRecipes(GameTestHelper helper) {
        verifyCustomDisplayIngredient(helper);
        AdapterGameTestScenarios.verifySurvivalRecipes(helper);
    }

    private static void verifyCustomDisplayIngredient(GameTestHelper helper) {
        var custom = CustomDisplayIngredient.of(Ingredient.of(Items.BEEF), Ingredient.of(Items.PORKCHOP).display());
        var accepted = RecipeInputs.resolveAccepted(custom);
        var displayed = RecipeInputs.resolveDisplay(custom, SlotDisplayContext.fromLevel(helper.getLevel()));
        if (accepted.size() != 1 || !accepted.getFirst().is(Items.BEEF)
            || displayed.size() != 1 || !displayed.getFirst().is(Items.PORKCHOP)) {
            helper.fail("Custom display must not replace the accepted ingredient: accepted=" + accepted
                + ", displayed=" + displayed);
            return;
        }
        var partial = CustomDisplayIngredient.of(Ingredient.of(Items.BEEF, Items.CHICKEN),
            Ingredient.of(Items.BEEF).display());
        var acceptedPartial = RecipeInputs.resolveAccepted(partial);
        var displayedPartial = RecipeInputs.resolveDisplay(partial, SlotDisplayContext.fromLevel(helper.getLevel()));
        if (acceptedPartial.size() != 2
            || acceptedPartial.stream().noneMatch(stack -> stack.is(Items.BEEF))
            || acceptedPartial.stream().noneMatch(stack -> stack.is(Items.CHICKEN))
            || displayedPartial.size() != 1 || !displayedPartial.getFirst().is(Items.BEEF)) {
            helper.fail("Partial display must not truncate accepted ingredients: accepted=" + acceptedPartial
                + ", displayed=" + displayedPartial);
        }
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
        ItemStack named = new ItemStack(MachineContent.FERTILIZER_ITEM);
        named.set(DataComponents.CUSTOM_NAME,
            Component.literal("injector"));
        int namedInserted;
        try (Transaction tx =
                 Transaction.openRoot()) {
            namedInserted = items.insert(0, ItemResource.of(named), 3, tx);
            tx.commit();
        }
        if (namedInserted != 3
            || !Component.literal("injector").equals(
                blockEntity.inventory().getStackInSlot(0).get(DataComponents.CUSTOM_NAME))) {
            helper.fail("NeoForge item adapter must preserve item components");
            return;
        }
        try (Transaction tx =
                 Transaction.openRoot()) {
            if (items.extract(0, ItemResource.of(named), 2, tx) != 0) {
                helper.fail("NeoForge automation must reject extraction from the Injector input slot");
                return;
            }
            tx.commit();
        }
        blockEntity.inventory().extract(0, 2, false);
        ItemStack extractedBack = blockEntity.inventory().getStackInSlot(0);
        if (extractedBack.getCount() != 1
            || !Component.literal("injector").equals(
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
        int inserted = items.insert(0, ItemResource.of(new ItemStack(MachineContent.FERTILIZER_ITEM)), 20, null);
        if (inserted != 20 || blockEntity.inventory().getStackInSlot(0).getCount() != 20) {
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
        EnergyHandler energy = Capabilities.Energy.BLOCK.getCapability(helper.getLevel(),
            helper.absolutePos(pos), helper.getLevel().getBlockState(helper.absolutePos(pos)), blockEntity, Direction.NORTH);
        if (energy == null) {
            helper.fail("Energy capability missing");
            return;
        }
        long simulated;
        try (Transaction txSim = Transaction.openRoot()) {
            simulated = energy.insert(50_000, txSim);
        }
        if (simulated != 50_000 || blockEntity.energyStorage().getStored() != 0) {
            helper.fail("NeoForge energy adapter simulate failed");
            return;
        }
        try (Transaction txCommit = Transaction.openRoot()) {
            if (energy.insert(50_000, txCommit) != 50_000) {
                helper.fail("NeoForge energy adapter transaction insert failed");
                return;
            }
            txCommit.commit();
        }
        if (blockEntity.energyStorage().getStored() != 50_000) {
            helper.fail("NeoForge energy adapter commit must persist the change");
            return;
        }
        try (Transaction txAbort = Transaction.openRoot()) {
            energy.insert(20_000, txAbort);
        }
        if (blockEntity.energyStorage().getStored() != 50_000) {
            helper.fail("NeoForge energy adapter abort must roll back");
            return;
        }
        if (energy.insert(50_000, null) != 50_000 || blockEntity.energyStorage().getStored() != 100_000) {
            helper.fail("NeoForge energy adapter direct insert failed");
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
        var tank = Capabilities.Fluid.BLOCK.getCapability(helper.getLevel(),
            helper.absolutePos(pos), helper.getLevel().getBlockState(helper.absolutePos(pos)), blockEntity, Direction.UP);
        if (tank == null) {
            helper.fail("Fluid capability missing");
            return;
        }
        FluidResource water = FluidResource.of(Fluids.WATER);
        FluidResource nutrient = FluidResource.of(NeoForgeFluids.NUTRIENT_SOURCE.get());
        int filled = tank.insert(0, water, 1000, null);
        if (filled != 1000 || blockEntity.getWater() != 1000) {
            helper.fail("NeoForge injector water input failed");
            return;
        }
        blockEntity.fillNutrient(1000);
        int drained = tank.extract(1, nutrient, 400, null);
        if (drained != 400 || blockEntity.getNutrientFluid() != 600 || blockEntity.getWater() != 1000) {
            helper.fail("NeoForge injector nutrient output must use the output tank");
            return;
        }
        try (Transaction txCommit = Transaction.openRoot()) {
            if (tank.insert(0, water, 300, txCommit) != 300) {
                helper.fail("NeoForge injector transaction water input failed");
                return;
            }
            txCommit.commit();
        }
        if (blockEntity.getWater() != 1300) {
            helper.fail("NeoForge injector commit must persist the water input");
            return;
        }
        try (Transaction txAbort = Transaction.openRoot()) {
            tank.extract(1, nutrient, 300, txAbort);
        }
        if (blockEntity.getNutrientFluid() != 600) {
            helper.fail("NeoForge injector abort must restore the nutrient output");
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
                || small.getHoverName().getString().isEmpty() || bucket.getHoverName().getString().isEmpty()) {
                helper.fail("Every NeoForge fluid must have a shared translation and valid 60/1000 mB JEI stacks: "
                    + fluid.getId());
                return;
            }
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
            MachineContent.BATTERY_MENU_TYPE, 1, player.getInventory(), blockEntity);
        AdapterGameTestScenarios.verifyMenuData(helper, menu);
        AdapterGameTestScenarios.verifyMenuClientSync(helper, MachineContent.BATTERY_MENU_TYPE);
    }
}
