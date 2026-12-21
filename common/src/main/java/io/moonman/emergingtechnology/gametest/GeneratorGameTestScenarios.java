package io.moonman.emergingtechnology.gametest;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.machines.EnergyNetwork;
import io.moonman.emergingtechnology.machines.battery.BatteryBlock;
import io.moonman.emergingtechnology.machines.battery.BatteryBlockEntity;
import io.moonman.emergingtechnology.machines.generators.GeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.generators.PiezoelectricBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

// Batch 2 (generators) verification helpers: direct generation calls (the
// sky/day conditions are read live), the battery spread into a consumer, the
// side configuration round trip (tile + blockstate + stable save format) and
// the battery menu data. Patterns follow MachineGameTestScenarios.
public final class GeneratorGameTestScenarios {
    private GeneratorGameTestScenarios() {
    }

    // Solar: a direct generation call must fill the storage (the gametest
    // structures sit in open sky at day time). The `weather: clear` test
    // environment cancels a persisted storm, but the rain level ramps down
    // at 0.01/tick and skyDarken stays above the brightness threshold for up
    // to ~100 ticks — the call waits that ramp out before asserting.
    public static void verifySolarGenerates(GameTestHelper helper, GeneratorBlockEntity solar) {
        helper.startSequence()
            .thenExecuteAfter(100, () -> {
                solar.generate();
                if (solar.energyStorage().getStored() <= 0) {
                    helper.fail("The solar generator must generate energy under an open sky at day");
                    return;
                }
                helper.succeed();
            })
            .thenSucceed();
    }

    // Wind: the 5x5 ring in a gametest structure is open air, so a direct
    // generation call must fill the storage.
    public static void verifyWindGenerates(GameTestHelper helper, GeneratorBlockEntity wind) {
        wind.generate();
        if (wind.energyStorage().getStored() <= 0) {
            helper.fail("The wind generator must generate energy in open air");
            return;
        }
        helper.succeed();
    }

    // Tidal: the 5x5 ring is flooded, so generation must work.
    public static void verifyTidalGenerates(GameTestHelper helper, GeneratorBlockEntity tidal, BlockPos origin) {
        GameTestBounds.require(helper, origin.offset(-2, 0, -2), origin.offset(2, 0, 2));
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                helper.setBlock(origin.offset(x, 0, z), Blocks.WATER);
            }
        }
        tidal.generate();
        if (tidal.energyStorage().getStored() <= 0) {
            helper.fail("The tidal generator must generate energy surrounded by water");
            return;
        }
        helper.succeed();
    }

    // Piezoelectric: a step fills the storage once, the cooldown holds the
    // immediate second step.
    public static void verifyPiezoelectricStep(GameTestHelper helper, GeneratorBlockEntity piezo) {
        PiezoelectricBlockEntity tile = (PiezoelectricBlockEntity) piezo;
        int before = tile.energyStorage().getStored();
        tile.walkedOn();
        int after = tile.energyStorage().getStored();
        tile.walkedOn();
        int afterRepeat = tile.energyStorage().getStored();
        if (after <= before || afterRepeat != after) {
            helper.fail("A step must generate energy once and hold the cooldown");
            return;
        }
        helper.succeed();
    }

    public static void verifySolarGlassArrayNetwork(GameTestHelper helper) {
        String failures = verifyArrayDirection(helper, new BlockPos(0, 2, 0), new BlockPos(1, 1, 0), "bottom")
            + verifyArrayDirection(helper, new BlockPos(0, 2, 10), new BlockPos(1, 5, 10), "top")
            + verifyArrayDirection(helper, new BlockPos(0, 2, 20), new BlockPos(3, 2, 20), "side")
            + verifyBatteryDirection(helper);
        if (!failures.isEmpty()) {
            helper.fail(failures);
            return;
        }
        helper.succeed();
    }

    private static String verifyArrayDirection(GameTestHelper helper, BlockPos origin, BlockPos consumerPos,
        String direction) {
        GameTestBounds.require(helper, origin.offset(-1, -1, 0), origin.offset(3, 3, 0));
        helper.setBlock(consumerPos, MachineContent.INJECTOR_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(consumerPos)) instanceof InjectorBlockEntity consumer)) {
            return "Array consumer missing for " + direction + "; ";
        }
        List<GeneratorBlockEntity> generators = new ArrayList<>();
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                BlockPos pos = origin.offset(x, y, 0);
                helper.setBlock(pos, MachineContent.SOLAR_GLASS_MACHINE_BLOCK);
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof GeneratorBlockEntity generator)) {
                    return "Array generator missing for " + direction + " at " + pos + "; ";
                }
                generators.add(generator);
            }
        }
        for (int cycle = 0; cycle < 10; cycle++) {
            for (GeneratorBlockEntity generator : generators) {
                generator.energyStorage().receive(25, false);
                EnergyNetwork.pushEnergy(helper.getLevel(), generator.getBlockPos(), generator.energyStorage());
            }
        }
        int remaining = generators.stream().mapToInt(generator -> generator.energyStorage().getStored()).sum();
        if (consumer.getEnergy() != 2250 || remaining != 0) {
            return "Array " + direction + " after 10 cycles: consumer=" + consumer.getEnergy()
                + ", remaining=" + remaining + "; ";
        }
        return "";
    }

    private static String verifyBatteryDirection(GameTestHelper helper) {
        BlockPos origin = new BlockPos(0, 2, 30);
        BlockPos sourcePos = origin.offset(0, 2, 0);
        BlockPos batteryPos = origin.offset(3, 0, 0);
        GameTestBounds.require(helper, origin, origin.offset(3, 2, 0));
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                helper.setBlock(origin.offset(x, y, 0), MachineContent.SOLAR_GLASS_MACHINE_BLOCK);
            }
        }
        helper.setBlock(batteryPos, MachineContent.BATTERY_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(sourcePos)) instanceof GeneratorBlockEntity source)
            || !(helper.getLevel().getBlockEntity(helper.absolutePos(batteryPos)) instanceof BatteryBlockEntity battery)) {
            return "Battery direction fixture missing; ";
        }
        source.energyStorage().setStored(500);
        EnergyNetwork.pushEnergy(helper.getLevel(), source.getBlockPos(), source.energyStorage());
        if (battery.energyStorage().getStored() != 0 || source.energyStorage().getStored() != 500) {
            return "Battery WEST OUTPUT accepted energy: battery=" + battery.energyStorage().getStored()
                + ", source=" + source.energyStorage().getStored() + "; ";
        }
        if (!battery.clickMenuButton(11)) {
            return "Battery WEST INPUT button failed; ";
        }
        EnergyNetwork.pushEnergy(helper.getLevel(), source.getBlockPos(), source.energyStorage());
        if (battery.energyStorage().getStored() != 500 || source.energyStorage().getStored() != 0) {
            return "Battery WEST INPUT transfer mismatch: battery=" + battery.energyStorage().getStored()
                + ", source=" + source.energyStorage().getStored() + "; ";
        }
        return "";
    }

    // Battery spread: a charged battery distributes into the adjacent consumer
    // machine through its output side within a few ticks.
    public static void verifyBatterySpread(GameTestHelper helper, BatteryBlockEntity battery,
        InjectorBlockEntity consumer) {
        battery.energyStorage().setStored(5000);
        if (consumer.energyStorage().getStored() != 0) {
            helper.fail("The consumer must start empty");
            return;
        }
        helper.startSequence()
            .thenExecuteAfter(6, () -> {
                if (consumer.energyStorage().getStored() <= 0) {
                    helper.fail("The battery must spread energy into the adjacent consumer");
                    return;
                }
                if (battery.energyStorage().getStored() >= 5000) {
                    helper.fail("The battery must lose the spread energy");
                }
            })
            .thenSucceed();
    }

    // Side configuration: the menu button protocol toggles a side, the tile
    // mirrors it into the INPUT_* blockstate, and the stable save format
    // (GuiEnergy + EnergyHandler + BatteryConfig) round-trips. NORTH starts
    // as INPUT (the 1.12 default — the generator chain works out of the box).
    public static void verifyBatterySideConfig(GameTestHelper helper, BatteryBlockEntity battery) {
        int northInput = 4; // SIDE_ORDER bit 2 = NORTH
        if (battery.sidesBitmask() != northInput) {
            helper.fail("The battery must start with NORTH as INPUT and the rest as OUTPUT");
            return;
        }
        if (!battery.clickMenuButton(1)) {
            helper.fail("The battery must handle the 1.12 button protocol");
            return;
        }
        if (battery.sidesBitmask() != (northInput | 1)) {
            helper.fail("Button 1 (UP input) must set bit 0 of the side mask");
            return;
        }
        BlockState state = helper.getLevel().getBlockState(battery.getBlockPos());
        if (!(state.getBlock() instanceof BatteryBlock) || !state.getValue(BatteryBlock.INPUT_UP)) {
            helper.fail("The tile must sync the side configuration into the blockstate");
            return;
        }
        CompoundTag saved = battery.saveWithFullMetadata(helper.getLevel().registryAccess());
        if (!saved.contains(NbtKeys.KEY_BATTERY_CONFIG) || !saved.contains(NbtKeys.KEY_ENERGY_HANDLER) || !saved.contains(NbtKeys.KEY_GUI_ENERGY)) {
            helper.fail("The save must carry the stable battery keys (GuiEnergy + EnergyHandler + BatteryConfig)");
            return;
        }
        BatteryBlockEntity restored = new BatteryBlockEntity(MachineContent.BATTERY_BLOCK_ENTITY_TYPE,
            battery.getBlockPos(), battery.getBlockState());
        restored.postConstruct();
        restored.loadWithComponents(TagValueInput.create(
            ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        if (restored.sidesBitmask() != (northInput | 1)) {
            helper.fail("The side configuration must round-trip without loss");
            return;
        }
        if (!battery.clickMenuButton(0) || battery.sidesBitmask() != northInput) {
            helper.fail("Button 0 (UP output) must clear bit 0 of the side mask");
            return;
        }
        helper.succeed();
    }

    // Battery menu data: the server menu reads the live battery fields and
    // forwards the button-click protocol to the tile.
    public static void verifyBatteryMenuData(GameTestHelper helper, BatteryBlockEntity battery,
        MachineMenu serverMenu,
        MachineMenu clientMenu) {
        int northInput = 4; // SIDE_ORDER bit 2 = NORTH
        if (serverMenu.syncedSides() != northInput || serverMenu.syncedSides() != battery.sidesBitmask()) {
            helper.fail("The battery menu must start with NORTH as INPUT");
            return;
        }
        // The vanilla button-click path drives the side toggle end to end.
        if (!serverMenu.clickMenuButton(null, 3)) {
            helper.fail("The menu must forward the battery button clicks to the tile");
            return;
        }
        if (battery.sidesBitmask() != serverMenu.syncedSides() || battery.sidesBitmask() == northInput) {
            helper.fail("A button click must update the tile and re-sync the menu data");
            return;
        }
        helper.succeed();
    }
    // beta.108 regression: the generator network must respect the battery
    // side configuration. A generator adjacent to an OUTPUT side must not
    // charge the battery (the stable BatteryTile was never a network
    // generator — pushes resolve through the side-aware capability); after
    // switching that side to INPUT the same generator must charge it.
    public static void verifyBatteryNetworkSides(GameTestHelper helper, BatteryBlockEntity battery) {
        if (battery.energyStorage().getStored() > 0) {
            helper.fail("The battery must refuse energy through an OUTPUT side");
            return;
        }
        // SIDE_ORDER bit 5 = WEST: the generator sits on the battery's west
        // side; button 11 (odd = INPUT) opens it.
        if (!battery.clickMenuButton(11) || !battery.getConfiguration().getSideInput(Direction.WEST)) {
            helper.fail("The battery must accept the WEST input button");
            return;
        }
        helper.succeed();
    }

    public static void verifyBatteryNetworkSidesCharged(GameTestHelper helper, BatteryBlockEntity battery) {
        if (battery.energyStorage().getStored() <= 0) {
            helper.fail("The battery must charge through the INPUT side once the generator pushes");
            return;
        }
        helper.succeed();
    }

}
