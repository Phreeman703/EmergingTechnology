package io.moonman.emergingtechnology.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.AABB;

public final class GameTestBounds {

    public static void require(GameTestHelper helper, BlockPos... positions) {
        for (BlockPos relative : positions) {
            requireAbsolute(helper, helper.absolutePos(relative));
        }
    }

    public static void requireAbsolute(GameTestHelper helper, BlockPos... positions) {
        AABB bounds = helper.getBoundsWithPadding();
        for (BlockPos absolute : positions) {
            if (absolute.getX() < bounds.minX || absolute.getX() >= bounds.maxX
                || absolute.getY() < bounds.minY || absolute.getY() >= bounds.maxY
                || absolute.getZ() < bounds.minZ || absolute.getZ() >= bounds.maxZ) {
                helper.fail("Test setup escapes its reserved bounds (absolute=" + absolute
                    + ", bounds=" + bounds + ")");
                return;
            }
        }
    }

    private GameTestBounds() {
    }
}
