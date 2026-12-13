package io.moonman.emergingtechnology.energy;

// Minimal energy view contract shared by the machine storage, its generator
// and consumer wrappers, so platform adapters can expose one shape.
public interface EnergyView {
    int receive(int maxReceive, boolean simulate);

    int extract(int maxExtract, boolean simulate);

    int getStored();

    int getCapacity();

    // Direction capabilities, independent of the current charge: external
    // mods cache them, so they must not depend on the stored amount.
    default boolean canExtract() {
        return true;
    }

    default boolean canReceive() {
        return true;
    }
}
