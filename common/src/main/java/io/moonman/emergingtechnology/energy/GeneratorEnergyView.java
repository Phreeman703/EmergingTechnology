package io.moonman.emergingtechnology.energy;


// Read-only passthrough view over the main machine storage for energy
// GENERATION side: automation may extract, but nothing may insert from the
// outside. Ported from the stable Forge GeneratorEnergyStorageHandler.
public final class GeneratorEnergyView implements EnergyView {
    private final MachineEnergyStorage storage;

    public GeneratorEnergyView(MachineEnergyStorage storage) {
        this.storage = storage;
    }

    @Override
    public int receive(int maxReceive, boolean simulate) {
        return 0;
    }

    @Override
    public int extract(int maxExtract, boolean simulate) {
        return storage.extract(maxExtract, simulate);
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public boolean canReceive() {
        return false;
    }

    @Override
    public int getStored() {
        return storage.getStored();
    }

    @Override
    public int getCapacity() {
        return storage.getCapacity();
    }
}
