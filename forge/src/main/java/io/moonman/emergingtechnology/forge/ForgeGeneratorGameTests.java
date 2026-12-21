package io.moonman.emergingtechnology.forge;


import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.gametest.GeneratorGameTestScenarios;
import io.moonman.emergingtechnology.machines.battery.BatteryBlockEntity;
import io.moonman.emergingtechnology.machines.biomass.BiomassGeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.generators.GeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;

import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;

import net.minecraftforge.gametest.ForgeGameTestHooks;
import net.minecraftforge.gametest.GameTest;
import net.minecraftforge.gametest.GameTestNamespace;
import net.minecraftforge.gametest.GameTestPrefix;
import net.minecraftforge.registries.DeferredRegister;

// Batch 2 (generators) tests, mirroring the machine slice: direct generation
// calls (solar/wind/tidal/piezo), the battery spread into a consumer, the
// side configuration round trip and the battery menu.
@GameTestNamespace(MachineContent.MOD_ID)
@GameTestPrefix("gametests")
public final class ForgeGeneratorGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
        DeferredRegister.create(Registries.TEST_FUNCTION, MachineContent.MOD_ID);

    static {
        Map<Identifier, ForgeGameTestHooks.TestReference> tests =
            ForgeGameTestHooks.gatherTests(ForgeGeneratorGameTests.class, new ForgeGeneratorGameTests());
        for (Map.Entry<Identifier, ForgeGameTestHooks.TestReference> entry : tests.entrySet()) {
            TEST_FUNCTIONS.register(entry.getKey().getPath(), entry.getValue()::consumer);
        }
    }

    private ForgeGeneratorGameTests() {
    }

    @GameTest
    public void testGeneratorSolar(GameTestHelper helper) {
        GeneratorBlockEntity solar = generatorAt(helper, new BlockPos(1, 1, 1), MachineContent.SOLAR_BLOCK);
        if (solar == null) {
            return;
        }
        GeneratorGameTestScenarios.verifySolarGenerates(helper, solar);
    }

    @GameTest
    public void testGeneratorWind(GameTestHelper helper) {
        GeneratorBlockEntity wind = generatorAt(helper, new BlockPos(1, 1, 1), MachineContent.WIND_BLOCK);
        if (wind == null) {
            return;
        }
        GeneratorGameTestScenarios.verifyWindGenerates(helper, wind);
    }

    @GameTest
    public void testGeneratorTidal(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        GeneratorBlockEntity tidal = generatorAt(helper, pos, MachineContent.TIDAL_GENERATOR_BLOCK);
        if (tidal == null) {
            return;
        }
        GeneratorGameTestScenarios.verifyTidalGenerates(helper, tidal, pos);
    }

    @GameTest
    public void testGeneratorPiezo(GameTestHelper helper) {
        GeneratorBlockEntity piezo = generatorAt(helper, new BlockPos(1, 1, 1), MachineContent.PIEZOELECTRIC_BLOCK);
        if (piezo == null) {
            return;
        }
        GeneratorGameTestScenarios.verifyPiezoelectricStep(helper, piezo);
    }

    @GameTest
    public void testSolarGlassArrayNetwork(GameTestHelper helper) {
        GeneratorGameTestScenarios.verifySolarGlassArrayNetwork(helper);
    }

    @GameTest
    public void testBatterySpread(GameTestHelper helper) {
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

    @GameTest
    public void testBatterySideConfig(GameTestHelper helper) {
        BatteryBlockEntity battery = batteryAt(helper, new BlockPos(1, 1, 1));
        if (battery == null) {
            return;
        }
        GeneratorGameTestScenarios.verifyBatterySideConfig(helper, battery);
    }

    @GameTest
    public void testBatteryMenu(GameTestHelper helper) {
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
    @GameTest
    public void testBatteryNetworkSides(GameTestHelper helper) {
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
