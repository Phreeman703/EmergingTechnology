package io.moonman.emergingtechnology.energy;


// Consumer-side view: automation may insert, but nothing may extract.
// Ported from the stable Forge ConsumerEnergyStorageHandler.
public final class ConsumerEnergyView implements EnergyView {
    private final MachineEnergyStorage storage;

    public ConsumerEnergyView(MachineEnergyStorage storage) {
        this.storage = storage;
    }

    @Override
    public int receive(int maxReceive, boolean simulate) {
        return storage.receive(maxReceive, simulate);
    }

    @Override
    public int extract(int maxExtract, boolean simulate) {
        return 0;
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return true;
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
