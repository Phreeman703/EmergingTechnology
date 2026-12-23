package io.moonman.emergingtechnology.machines;

import io.moonman.emergingtechnology.energy.MachineEnergyStorage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import org.jspecify.annotations.Nullable;

// Energy network walk: a generator pushes its stored energy to consumers
// reachable through the connected generator network. Paths may turn at any
// generator; the platform-specific receive is injected through
// PlatformReceivers (capability lookups per loader).
public final class EnergyNetwork {

    // Platform capability lookup: receives energy into the block entity at
    // pos from the given side; returns the accepted amount (0 = no receiver).
    public interface PlatformReceivers {
        int receiveEnergyAt(Level level, BlockPos pos, Direction side, int amount);
    }

    private record Receiver(BlockPos pos, Direction side) {
    }

    private record Network(long gameTime, Set<BlockPos> members, List<Receiver> topology,
        ArrayDeque<Receiver> receivers, @Nullable Receiver tickStart) {
    }

    private static final class LevelCache {
        private final Map<BlockPos, Network> byMember = new HashMap<>();
    }

    private static final Map<Level, LevelCache> CACHE = new WeakHashMap<>();
    private static PlatformReceivers platform;

    public static PlatformReceivers setPlatform(PlatformReceivers bound) {
        PlatformReceivers previous = platform;
        platform = bound;
        return previous;
    }

    public static void invalidate(Level level, BlockPos position) {
        if (level == null) {
            return;
        }
        LevelCache cache = CACHE.get(level);
        if (cache == null) {
            return;
        }
        Set<Network> affected = Collections.newSetFromMap(new IdentityHashMap<>());
        addNetworkAt(cache, affected, position);
        for (Direction direction : Direction.values()) {
            addNetworkAt(cache, affected, position.relative(direction));
        }
        for (Network network : affected) {
            for (BlockPos member : network.members()) {
                cache.byMember.remove(member, network);
            }
        }
    }

    private static void addNetworkAt(LevelCache cache, Set<Network> affected, BlockPos position) {
        Network network = cache.byMember.get(position);
        if (network != null) {
            affected.add(network);
        }
    }

    public static void pushEnergy(Level level, BlockPos origin, MachineEnergyStorage source) {
        if (level == null || source.getStored() <= 0 || !level.isLoaded(origin)) {
            return;
        }

        Network network = networkFor(level, origin);
        int attemptsLeft = network.receivers().size();
        while (source.getStored() > 0 && attemptsLeft-- > 0) {
            Receiver receiver = network.receivers().pollFirst();
            if (receiver == null) {
                return;
            }
            int pushed = pushToNeighbor(level, receiver.pos(), receiver.side(), source);
            if (pushed > 0) {
                network.receivers().addLast(receiver);
            }
        }
    }

    private static Network networkFor(Level level, BlockPos origin) {
        LevelCache cache = CACHE.computeIfAbsent(level, unused -> new LevelCache());
        Network cached = cache.byMember.get(origin);
        if (cached != null) {
            if (cached.gameTime() == level.getGameTime()) {
                return cached;
            }
            for (BlockPos member : cached.members()) {
                cache.byMember.remove(member, cached);
            }
        }

        Network discovered = discover(level, origin);
        if (cached != null) {
            discovered = carryRotation(cached, discovered);
        }
        for (BlockPos member : discovered.members()) {
            cache.byMember.put(member, discovered);
        }
        return discovered;
    }

    private static Network carryRotation(Network previous, Network discovered) {
        ArrayDeque<Receiver> receivers = new ArrayDeque<>(discovered.topology());
        Receiver start = previous.receivers().peekFirst();
        if (start == null) {
            start = previous.tickStart();
        }
        if (start != null) {
            int size = receivers.size();
            for (int i = 0; i < size && !start.equals(receivers.peekFirst()); i++) {
                receivers.addLast(receivers.removeFirst());
            }
        }
        return new Network(discovered.gameTime(), discovered.members(), discovered.topology(), receivers,
            receivers.peekFirst());
    }

    private static Network discover(Level level, BlockPos origin) {
        ArrayDeque<BlockPos> pending = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        List<Receiver> receivers = new ArrayList<>();
        pending.add(origin);
        visited.add(origin);

        while (!pending.isEmpty()) {
            BlockPos position = pending.removeFirst();
            for (Direction facing : Direction.values()) {
                BlockPos neighbour = position.relative(facing);
                if (!level.isLoaded(neighbour)) {
                    continue;
                }
                var blockEntity = level.getBlockEntity(neighbour);
                if (blockEntity instanceof MachineBlockEntity machine && machine.isEnergyGenerator()) {
                    if (visited.add(neighbour)) {
                        pending.addLast(neighbour);
                    }
                } else if (blockEntity != null) {
                    receivers.add(new Receiver(neighbour, facing.getOpposite()));
                }
            }
        }
        return new Network(level.getGameTime(), visited, receivers, new ArrayDeque<>(receivers),
            receivers.isEmpty() ? null : receivers.getFirst());
    }

    // Single-tile push used by the battery's side spread: the neighbouring ET
    // machine first (its own receive hook), then foreign blocks/modded
    // machines through the platform capability lookup.
    public static int pushToNeighbor(Level level, BlockPos position, Direction facing, MachineEnergyStorage source) {
        if (level == null || !level.isLoaded(position)) {
            return 0;
        }
        return pushToTile(level, position, facing, source);
    }

    private static int pushToTile(Level level, BlockPos position, Direction facing, MachineEnergyStorage source) {
        var blockEntity = level.getBlockEntity(position);
        if (blockEntity == null) {
            return 0;
        }
        int total = 0;
        // First: a neighbouring ET machine machine-to-machine push handled by
        // the common receive hook.
        if (blockEntity instanceof MachineBlockEntity machine && !machine.isEnergyGenerator()) {
            int pushed = machine.receiveNetworkedEnergy(source.getStored());
            source.extract(pushed, false);
            total += pushed;
            if (source.getStored() <= 0) {
                return total;
            }
        }
        // Second: the platform capability lookup covers foreign blocks and
        // modded machines.
        if (platform != null) {
            int pushed = platform.receiveEnergyAt(level, position, facing, source.getStored());
            source.extract(pushed, false);
            total += pushed;
        }
        return total;
    }

    private EnergyNetwork() {
    }
}
