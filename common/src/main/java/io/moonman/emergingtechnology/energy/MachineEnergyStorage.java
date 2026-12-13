package io.moonman.emergingtechnology.energy;

import io.moonman.emergingtechnology.NbtKeys;

import java.util.function.IntConsumer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

// Common int-based energy storage for machine block entities with
// simulate-capable receive/extract; platform adapters wrap it into
// Forge/NeoForge capabilities and the Fabric TeamReborn Energy API.
// Extendable (the battery counts its input/output totals in a subclass).
public class MachineEnergyStorage implements EnergyView {
    private final int capacity;
    private final int maxReceive;
    private final int maxExtract;
    private int stored;
    private IntConsumer onChange;

    public MachineEnergyStorage(int capacity, int maxReceive, int maxExtract) {
        this.capacity = capacity;
        this.maxReceive = maxReceive;
        this.maxExtract = maxExtract;
    }

    // Generator-side view: external extraction only. Consumer-side view:
    // external insertion only.
    public EnergyView generatorView() {
        return new GeneratorEnergyView(this);
    }

    public EnergyView consumerView() {
        return new ConsumerEnergyView(this);
    }

    public void setOnChange(IntConsumer onChange) {
        this.onChange = onChange;
    }

    private void markChanged() {
        if (onChange != null) {
            onChange.accept(stored);
        }
    }

    // Returns the accepted part; simulate never changes the stored amount.
    public int receive(int amount, boolean simulate) {
        int accepted = Math.min(capacity - stored, Math.min(maxReceive, Math.max(0, amount)));
        if (!simulate && accepted > 0) {
            stored += accepted;
            markChanged();
        }
        return accepted;
    }

    public int extract(int amount, boolean simulate) {
        int taken = Math.min(stored, Math.min(maxExtract, Math.max(0, amount)));
        if (!simulate && taken > 0) {
            stored -= taken;
            markChanged();
        }
        return taken;
    }

    public int getStored() {
        return stored;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getMaxReceive() {
        return maxReceive;
    }

    public int getMaxExtract() {
        return maxExtract;
    }

    public void setStored(int value) {
        stored = Math.max(0, Math.min(capacity, value));
        markChanged();
    }

    public Tag save() {
        CompoundTag root = new CompoundTag();
        root.putInt(NbtKeys.KEY_STORED, stored);
        return root;
    }

    public void load(Tag tag) {
        if (tag instanceof CompoundTag compound) {
            stored = Math.max(0, Math.min(capacity, compound.getIntOr(NbtKeys.KEY_STORED, 0)));
            markChanged();
        }
    }
}
