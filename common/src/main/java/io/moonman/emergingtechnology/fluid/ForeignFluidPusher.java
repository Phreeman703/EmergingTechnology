package io.moonman.emergingtechnology.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import org.jspecify.annotations.Nullable;

/**
 * Platform hook for pushing fluid into FOREIGN consumers (tiles that are not
 * ET machines): fills the given amount through the neighbor's fluid capability
 * on the given side and returns the accepted part. Bound by the platform
 * modules during mod construction; shared by the Injector, the Aquaponic
 * controller and the Aquaponic Port (all three actively push fluid out, the
 * common module cannot touch loader capabilities itself).
 */
public final class ForeignFluidPusher {

    public interface Push {
        // Fills up to amountMb on the given side; returns the accepted amount.
        int push(Level level, BlockPos pos, Direction side, int amountMb);
    }

    private static volatile @Nullable Push pusher;

    public static void bind(Push bound) {
        pusher = bound;
    }

    // Returns the accepted amount; 0 when no hook is bound or the neighbour
    // has no fluid handler on the given side.
    public static int push(Level level, BlockPos pos, Direction side, int amountMb) {
        return pusher != null ? pusher.push(level, pos, side, amountMb) : 0;
    }

    private ForeignFluidPusher() {
    }
}
