package io.moonman.emergingtechnology.fabric;


import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.gametest.GeneratorGameTestScenarios;
import io.moonman.emergingtechnology.machines.battery.BatteryBlockEntity;
import io.moonman.emergingtechnology.machines.biomass.BiomassGeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.generators.GeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;

// Batch 2 (generators) tests, mirroring the forge module. The test functions
// register as vanilla TEST_FUNCTION entries; the datapack test instances call
// them by name.
public final class FabricGeneratorGameTests {
    private FabricGeneratorGameTests() {
    }

    public static void testGeneratorSolar(GameTestHelper helper) {
        GeneratorBlockEntity solar = generatorAt(helper, new BlockPos(1, 1, 1), MachineContent.SOLAR_BLOCK);
        if (solar == null) {
            return;
        }
        GeneratorGameTestScenarios.verifySolarGenerates(helper, solar);
    }

    public static void testGeneratorWind(GameTestHelper helper) {
        GeneratorBlockEntity wind = generatorAt(helper, new BlockPos(1, 1, 1), MachineContent.WIND_BLOCK);
        if (wind == null) {
            return;
        }
        GeneratorGameTestScenarios.verifyWindGenerates(helper, wind);
    }

    public static void testGeneratorTidal(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        GeneratorBlockEntity tidal = generatorAt(helper, pos, MachineContent.TIDAL_GENERATOR_BLOCK);
        if (tidal == null) {
            return;
        }
        GeneratorGameTestScenarios.verifyTidalGenerates(helper, tidal, pos);
    }

    public static void testGeneratorPiezo(GameTestHelper helper) {
        GeneratorBlockEntity piezo = generatorAt(helper, new BlockPos(1, 1, 1), MachineContent.PIEZOELECTRIC_BLOCK);
        if (piezo == null) {
            return;
        }
        GeneratorGameTestScenarios.verifyPiezoelectricStep(helper, piezo);
    }

    public static void testSolarGlassArrayNetwork(GameTestHelper helper) {
        GeneratorGameTestScenarios.verifySolarGlassArrayNetwork(helper);
    }

    public static void testBatterySpread(GameTestHelper helper) {
        BlockPos batteryPos = new BlockPos(1, 1, 1);
        BlockPos consumerPos = new BlockPos(2, 1, 1);
        helper.setBlock(batteryPos, MachineContent.BATTERY_BLOCK);
        helper.setBlock(consumerPos, MachineContent.INJECTOR_BLOCK);
        BatteryBlockEntity battery = batteryAt(helper, batteryPos);
        InjectorBlockEntity injector = injectorAt(helper, consumerPos);
        if (battery == null || injector == null) {
            return;
        }
        GeneratorGameTestScenarios.verifyBatterySpread(helper, battery, injector);
    }

    public static void testBatterySideConfig(GameTestHelper helper) {
        BatteryBlockEntity battery = batteryAt(helper, new BlockPos(1, 1, 1));
        if (battery == null) {
            return;
        }
        GeneratorGameTestScenarios.verifyBatterySideConfig(helper, battery);
    }

    public static void testBatteryMenu(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.BATTERY_BLOCK);
        BatteryBlockEntity battery = batteryAt(helper, pos);
        if (battery == null) {
            return;
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        var type = MachineContent.menuTypeFor(battery);
        if (type == null) {
            helper.fail("The battery must have a menu type");
            return;
        }
        MachineMenu serverMenu = new MachineMenu(type, 1, player.getInventory(), battery);
        MachineMenu clientMenu = new MachineMenu(type, 1, player.getInventory());
        GeneratorGameTestScenarios.verifyBatteryMenuData(helper, battery, serverMenu, clientMenu);
    }

    // beta.108 regression: the generator network must respect the battery
    // side configuration (the generator sits on the battery's WEST side,
    // which starts as OUTPUT).
    public static void testBatteryNetworkSides(GameTestHelper helper) {
        BlockPos batteryPos = new BlockPos(3, 1, 1);
        BlockPos generatorPos = new BlockPos(2, 1, 1);
        helper.setBlock(batteryPos, MachineContent.BATTERY_BLOCK);
        helper.setBlock(generatorPos, MachineContent.BIOMASS_GENERATOR_BLOCK);
        BatteryBlockEntity battery = batteryAt(helper, batteryPos);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(generatorPos))
                instanceof BiomassGeneratorBlockEntity generator)) {
            helper.fail("Biomass generator block entity missing");
            return;
        }
        if (battery == null) {
            return;
        }
        generator.inventory().insert(0, new ItemStack(MachineContent.BIOMASS_ITEM, 4), false);
        helper.startSequence()
            .thenExecuteAfter(60, () -> GeneratorGameTestScenarios.verifyBatteryNetworkSides(helper, battery))
            .thenExecuteAfter(120, () -> GeneratorGameTestScenarios.verifyBatteryNetworkSidesCharged(helper, battery))
            .thenSucceed();
    }

    // Registers the generator scenarios as vanilla test functions.
    public static void registerTestFunctions() {
        Identifier base =
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "gametests");
        register(base.withPath(base.getPath() + "/test_generator_solar"), FabricGeneratorGameTests::testGeneratorSolar);
        register(base.withPath(base.getPath() + "/test_generator_wind"), FabricGeneratorGameTests::testGeneratorWind);
        register(base.withPath(base.getPath() + "/test_generator_tidal"), FabricGeneratorGameTests::testGeneratorTidal);
        register(base.withPath(base.getPath() + "/test_generator_piezo"), FabricGeneratorGameTests::testGeneratorPiezo);
        register(base.withPath(base.getPath() + "/test_solar_glass_array_network"), FabricGeneratorGameTests::testSolarGlassArrayNetwork);
        register(base.withPath(base.getPath() + "/test_battery_spread"), FabricGeneratorGameTests::testBatterySpread);
        register(base.withPath(base.getPath() + "/test_battery_side_config"), FabricGeneratorGameTests::testBatterySideConfig);
        register(base.withPath(base.getPath() + "/test_battery_menu"), FabricGeneratorGameTests::testBatteryMenu);
        register(base.withPath(base.getPath() + "/test_battery_network_sides"), FabricGeneratorGameTests::testBatteryNetworkSides);
    }

    private static void register(Identifier id, Consumer<GameTestHelper> test) {
        Registry.register(BuiltInRegistries.TEST_FUNCTION, id, test);
    }

    private static GeneratorBlockEntity generatorAt(GameTestHelper helper, BlockPos pos,
        Block block) {
        helper.setBlock(pos, block);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof GeneratorBlockEntity machine)) {
            helper.fail("Generator block entity missing");
            return null;
        }
        return machine;
    }

    private static BatteryBlockEntity batteryAt(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, MachineContent.BATTERY_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BatteryBlockEntity battery)) {
            helper.fail("Battery block entity missing");
            return null;
        }
        return battery;
    }

    private static InjectorBlockEntity injectorAt(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof InjectorBlockEntity injector)) {
            helper.fail("Injector block entity missing");
            return null;
        }
        return injector;
    }
}
