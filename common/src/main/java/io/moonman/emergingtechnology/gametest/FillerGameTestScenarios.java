package io.moonman.emergingtechnology.gametest;

import io.moonman.emergingtechnology.machines.filler.FillerBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;

import net.minecraft.gametest.framework.GameTestHelper;

// beta.108: the Water Filler arrives from batch 5 early as the in-game test
// tool for water machines. The filler self-fills every cycle and pushes
// water to all adjacent machine tanks; the verification reads the injector
// water tank next to it.
public final class FillerGameTestScenarios {
    private FillerGameTestScenarios() {
    }

    public static void verifyFillerFillsMachine(GameTestHelper helper, InjectorBlockEntity injector) {
        if (injector.getWater() <= 0) {
            helper.fail("The filler must push water into the adjacent machine tank");
            return;
        }
        helper.succeed();
    }

    public static void verifyFillerTankWater(GameTestHelper helper, FillerBlockEntity filler) {
        if (filler.getStoredWater() <= 0) {
            helper.fail("The filler must keep its own tank filled with water");
            return;
        }
        helper.succeed();
    }
}
