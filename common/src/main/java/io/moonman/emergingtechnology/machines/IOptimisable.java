package io.moonman.emergingtechnology.machines;

import io.moonman.emergingtechnology.helpers.machines.OptimiserPacket;

// A machine whose efficiency can be boosted by a nearby Optimiser
// (multiloader port of the stable IOptimisableTile).
public interface IOptimisable {

    // The packet accumulates merges from every optimiser covering the machine;
    // the machine resets it at the end of its own cycle (stable 1:1).
    OptimiserPacket getPacket();

    default void addPacket(OptimiserPacket packet) {
        getPacket().merge(packet);
    }
}
