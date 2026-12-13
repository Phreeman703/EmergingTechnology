package io.moonman.emergingtechnology.machines;

import io.moonman.emergingtechnology.energy.MachineEnergyStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

// Energy network walk: a generator pushes energy along chains of generator
// machines into the first non-generator consumer per direction.
// Ported from the stable EnergyNetworkHelper; the platform-specific receive
// is injected through PlatformReceivers (capability lookups per loader).
public final class EnergyNetwork {

    // Platform capability lookup: receives energy into the block entity at
    // pos from the given side; returns the accepted amount (0 = no receiver).
    public interface PlatformReceivers {
        int receiveEnergyAt(Level level, BlockPos pos, Direction side, int amount);
    }

    private static PlatformReceivers platform;

    public static void setPlatform(PlatformReceivers bound) {
        platform = bound;
    }

    public static void pushEnergy(Level level, BlockPos origin, MachineEnergyStorage source) {
        if (level == null) {
            return;
        }
        for (Direction facing : Direction.values()) {

            BlockPos position = origin;
            int count = 1;

            while (true) {
                BlockPos previousPosition = position;
                position = origin.relative(facing, count);

                if (isGeneratorAt(level, previousPosition) && !isGeneratorAt(level, position)) {
                    pushToLastGenerator(level, previousPosition, source);
                }

                if (!isGeneratorAt(level, position)) {
                    break;
                }

                count++;
            }

            pushToNeighbor(level, position, facing.getOpposite(), source);
        }
    }

    // Single-tile push used by the battery's side spread: the neighbouring ET
    // machine first (its own receive hook), then foreign blocks/modded
    // machines through the platform capability lookup.
    public static void pushToNeighbor(Level level, BlockPos position, Direction facing, MachineEnergyStorage source) {
        if (level == null) {
            return;
        }
        pushToTile(level, position, facing, source);
    }

    private static boolean isGeneratorAt(Level level, BlockPos position) {
        return level.getBlockEntity(position) instanceof MachineBlockEntity machine
            && machine.isEnergyGenerator();
    }

    private static void pushToLastGenerator(Level level, BlockPos position, MachineEnergyStorage source) {
        if (level.getBlockEntity(position) instanceof MachineBlockEntity machine && machine.isEnergyGenerator()) {
            int pushed = machine.receiveNetworkedEnergy(source.getStored());
            source.extract(pushed, false);
        }
    }

    private static void pushToTile(Level level, BlockPos position, Direction facing, MachineEnergyStorage source) {
        if (level.getBlockEntity(position) == null) {
            return;
        }
        // First: a neighbouring ET machine machine-to-machine push handled by
        // the common receive hook.
        if (level.getBlockEntity(position) instanceof MachineBlockEntity machine && !machine.isEnergyGenerator()) {
            int pushed = machine.receiveNetworkedEnergy(source.getStored());
            source.extract(pushed, false);
            if (source.getStored() <= 0) {
                return;
            }
        }
        // Second: the platform capability lookup covers foreign blocks and
        // modded machines.
        if (platform != null) {
            int pushed = platform.receiveEnergyAt(level, position, facing, source.getStored());
            source.extract(pushed, false);
        }
    }

    private EnergyNetwork() {
    }
}
