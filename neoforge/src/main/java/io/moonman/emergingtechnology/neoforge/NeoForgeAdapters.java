package io.moonman.emergingtechnology.neoforge;

import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

// NeoForge transfer API adapters over the common machine storages. Both
// adapters keep a SnapshotJournal: the change is computed with a simulate
// probe, the journal snapshots the state BEFORE the mutation and NeoForge
// reverts it automatically when the transaction aborts — so a committed
// transaction persists and an aborted one leaves the storage untouched.
// A null context is a direct (already committed) call.
public final class NeoForgeAdapters {
    static final class ItemAdapter implements ResourceHandler<ItemResource> {
        private final MachineItemStackHandler items;
        private final boolean automation;
        private final SnapshotJournal<List<ItemStack>> journal = new SnapshotJournal<>() {
            @Override
            protected List<ItemStack> createSnapshot() {
                List<ItemStack> copy = new ArrayList<>();
                for (int i = 0; i < items.getSlots(); i++) {
                    copy.add(items.getStackInSlot(i).copy());
                }
                return List.copyOf(copy);
            }

            @Override
            protected void revertToSnapshot(List<ItemStack> snapshot) {
                for (int i = 0; i < snapshot.size() && i < items.getSlots(); i++) {
                    items.setItem(i, snapshot.get(i).copy());
                }
            }
        };

        ItemAdapter(MachineItemStackHandler items, boolean automation) {
            this.items = items;
            this.automation = automation;
        }

        @Override
        public int size() {
            return items.getSlots();
        }

        @Override
        public ItemResource getResource(int index) {
            ItemStack stack = items.getStackInSlot(index);
            return stack.isEmpty() ? ItemResource.EMPTY : ItemResource.of(stack);
        }

        @Override
        public long getAmountAsLong(int index) {
            return items.getStackInSlot(index).getCount();
        }

        @Override
        public long getCapacityAsLong(int index, ItemResource resource) {
            return isValid(index, resource) ? items.getSlotLimit(index) : 0;
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return !resource.isEmpty() && items.isItemValid(index, resource.toStack(1));
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            if (resource.isEmpty() || amount <= 0 || !isValid(index, resource)) {
                return 0;
            }
            // Simulate probe: the common handler computes the accepted part
            // (slot rules, stacking) without touching the storage.
            ItemStack probe = resource.toStack(amount);
            int accepted = amount - items.insert(index, probe, true).getCount();
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                journal.updateSnapshots(transaction);
            }
            ItemStack rest = items.insert(index, resource.toStack(accepted), false);
            return accepted - rest.getCount();
        }

        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
            if (amount <= 0 || resource.isEmpty() || items.getStackInSlot(index).isEmpty()) {
                return 0;
            }
            if (!ItemResource.of(items.getStackInSlot(index)).equals(resource)) {
                return 0;
            }
            int accepted = Math.min(amount, items.getStackInSlot(index).getCount());
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                journal.updateSnapshots(transaction);
            }
            return automation
                ? items.extractForAutomation(index, accepted, false).getCount()
                : items.extract(index, accepted, false).getCount();
        }
    }

    public static ItemAdapter itemHandler(MachineItemStackHandler items) {
        return new ItemAdapter(items, false);
    }

    // Automation view: extraction only from the extract-only output slots
    // (stable AutomationItemStackHandler); inserts keep the slot rules.
    public static ItemAdapter automationItemHandler(MachineItemStackHandler items) {
        return new ItemAdapter(items, true);
    }

    static final class EnergyAdapter implements EnergyHandler {
        // The view carries the direction policy (generator: extract only,
        // consumer: insert only); the base storage performs the rollback —
        // a one-way view cannot restore a simulation probe on abort.
        private final MachineEnergyStorage storage;
        private final EnergyView view;
        private final SnapshotJournal<Integer> journal = new SnapshotJournal<>() {
            @Override
            protected Integer createSnapshot() {
                return view.getStored();
            }

            @Override
            protected void revertToSnapshot(Integer snapshot) {
                storage.setStored(snapshot);
            }
        };

        EnergyAdapter(MachineEnergyStorage storage, EnergyView view) {
            this.storage = storage;
            this.view = view;
        }

        @Override
        public long getAmountAsLong() {
            return view.getStored();
        }

        @Override
        public long getCapacityAsLong() {
            return view.getCapacity();
        }

        @Override
        public int insert(int maxInsert, TransactionContext transaction) {
            int accepted = view.receive(maxInsert, true);
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                journal.updateSnapshots(transaction);
            }
            view.receive(accepted, false);
            return accepted;
        }

        @Override
        public int extract(int maxExtract, TransactionContext transaction) {
            int accepted = view.extract(maxExtract, true);
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                journal.updateSnapshots(transaction);
            }
            view.extract(accepted, false);
            return accepted;
        }
    }

    public static EnergyAdapter energyStorage(MachineEnergyStorage storage, EnergyView view) {
        return new EnergyAdapter(storage, view);
    }

    record FluidSnapshot(Identifier fluidId, int amountMb) {
    }

    static final class FluidAdapter implements ResourceHandler<FluidResource> {
        private final MachineFluidTank tank;
        private final SnapshotJournal<FluidSnapshot> journal = new SnapshotJournal<>() {
            @Override
            protected FluidSnapshot createSnapshot() {
                return new FluidSnapshot(tank.getFluidId(), tank.getStoredMb());
            }

            @Override
            protected void revertToSnapshot(FluidSnapshot snapshot) {
                if (!tank.isEmpty()) {
                    tank.drain(tank.getStoredMb(), false);
                }
                if (snapshot.fluidId() != null && snapshot.amountMb() > 0) {
                    tank.fill(snapshot.fluidId(), snapshot.amountMb(), false);
                }
            }
        };

        FluidAdapter(MachineFluidTank tank) {
            this.tank = tank;
        }

        @Override
        public int size() {
            return 1;
        }

        @Override
        public FluidResource getResource(int index) {
            if (index != 0 || tank.isEmpty()) {
                return FluidResource.EMPTY;
            }
            return FluidResource.of(fluid());
        }

        @Override
        public long getAmountAsLong(int index) {
            return tank.getStoredMb();
        }

        @Override
        public long getCapacityAsLong(int index, FluidResource resource) {
            return tank.getCapacityMb();
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            return !resource.isEmpty() && tank.acceptsFluid(identifier(resource.getFluid()));
        }

        @Override
        public int insert(int index, FluidResource resource, int amountMb, TransactionContext transaction) {
            if (index != 0 || resource.isEmpty() || amountMb <= 0) {
                return 0;
            }
            int accepted = tank.fill(identifier(resource.getFluid()), amountMb, true);
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                journal.updateSnapshots(transaction);
            }
            tank.fill(identifier(resource.getFluid()), accepted, false);
            return accepted;
        }

        @Override
        public int extract(int index, FluidResource resource, int amountMb, TransactionContext transaction) {
            if (index != 0 || amountMb <= 0 || tank.isEmpty()) {
                return 0;
            }
            if (!FluidResource.of(fluid()).equals(resource)) {
                return 0;
            }
            int accepted = tank.drain(amountMb, true);
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                journal.updateSnapshots(transaction);
            }
            tank.drain(accepted, false);
            return accepted;
        }

        private Fluid fluid() {
            return BuiltInRegistries.FLUID.getValueOrThrow(
                ResourceKey.create(Registries.FLUID, tank.getFluidId()));
        }

        private static Identifier identifier(Fluid fluid) {
            return BuiltInRegistries.FLUID.getKey(fluid);
        }
    }

    public static FluidAdapter fluidHandler(MachineFluidTank tank) {
        return new FluidAdapter(tank);
    }

    // Machine tanks with an external fill/drain policy (fill tank + drain
    // tank), ported from the stable InputOutputFluidStorageHandler behaviour.
    // Snapshot/revert covers the whole tank array so any abort restores all
    // tanks.
    static final class TanksHandler implements ResourceHandler<FluidResource> {
        private final MachineFluidTank[] tanks;
        private final int fillIndex;
        private final int drainIndex;
        private final SnapshotJournal<List<FluidSnapshot>> journal = new SnapshotJournal<>() {
            @Override
            protected List<FluidSnapshot> createSnapshot() {
                List<FluidSnapshot> snapshot = new ArrayList<>(tanks.length);
                for (MachineFluidTank tank : tanks) {
                    snapshot.add(new FluidSnapshot(tank.getFluidId(), tank.getStoredMb()));
                }
                return snapshot;
            }

            @Override
            protected void revertToSnapshot(List<FluidSnapshot> snapshot) {
                for (int i = 0; i < snapshot.size() && i < tanks.length; i++) {
                    MachineFluidTank tank = tanks[i];
                    FluidSnapshot stored = snapshot.get(i);
                    if (!tank.isEmpty()) {
                        tank.drain(tank.getStoredMb(), false);
                    }
                    if (stored.fluidId() != null && stored.amountMb() > 0) {
                        tank.fill(stored.fluidId(), stored.amountMb(), false);
                    }
                }
            }
        };

        TanksHandler(MachineFluidTank[] tanks, int fillIndex, int drainIndex) {
            this.tanks = tanks;
            this.fillIndex = fillIndex;
            this.drainIndex = drainIndex;
        }

        @Override
        public int size() {
            return tanks.length;
        }

        @Override
        public FluidResource getResource(int index) {
            MachineFluidTank tank = tanks[index];
            if (tank.isEmpty()) {
                return FluidResource.EMPTY;
            }
            return FluidResource.of(fluid(tank));
        }

        @Override
        public long getAmountAsLong(int index) {
            return tanks[index].getStoredMb();
        }

        @Override
        public long getCapacityAsLong(int index, FluidResource resource) {
            return tanks[index].getCapacityMb();
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
        if (!resource.isEmpty() && fillIndex == MachineFluidTank.SMART_FILL) {
            // Smart fill: any tank whose filter accepts the fluid is valid.
            Identifier fluidId = identifier(resource.getFluid());
            for (MachineFluidTank tank : tanks) {
                if (tank.acceptsFluid(fluidId)) {
                    return true;
                }
            }
            return false;
        }
        return !resource.isEmpty() && index == fillIndex && tanks[index].acceptsFluid(identifier(resource.getFluid()));
        }

        @Override
        public int insert(int index, FluidResource resource, int amountMb, TransactionContext transaction) {
            if (resource.isEmpty() || amountMb <= 0) {
                return 0;
            }
            if (fillIndex == MachineFluidTank.SMART_FILL) {
                // Smart fill: route to the first tank whose filter accepts the fluid.
                Identifier smartFluidId = identifier(resource.getFluid());
                index = -1;
                for (int t = 0; t < tanks.length; t++) {
                    if (!tanks[t].acceptsFluid(smartFluidId)) {
                        continue;
                    }
                    index = t;
                    if (smartFluidId.equals(tanks[t].getFluidId())) {
                        break;
                    }
                }
                if (index < 0) {
                    return 0;
                }
            } else if (index != fillIndex) {
                return 0;
            }
            int accepted = tanks[index].fill(identifier(resource.getFluid()), amountMb, true);
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                journal.updateSnapshots(transaction);
            }
            tanks[index].fill(identifier(resource.getFluid()), accepted, false);
            return accepted;
        }

        @Override
        public int extract(int index, FluidResource resource, int amountMb, TransactionContext transaction) {
            if (index != drainIndex || amountMb <= 0 || tanks[index].isEmpty()) {
                return 0;
            }
            if (!FluidResource.of(fluid(tanks[index])).equals(resource)) {
                return 0;
            }
            int accepted = tanks[index].drain(amountMb, true);
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                journal.updateSnapshots(transaction);
            }
            tanks[index].drain(accepted, false);
            return accepted;
        }

        private static Fluid fluid(MachineFluidTank tank) {
            return BuiltInRegistries.FLUID.getValueOrThrow(
                ResourceKey.create(Registries.FLUID, tank.getFluidId()));
        }

        private static Identifier identifier(Fluid fluid) {
            return BuiltInRegistries.FLUID.getKey(fluid);
        }
    }

    public static TanksHandler tanksHandler(MachineFluidTank[] tanks, int fillIndex, int drainIndex) {
        return new TanksHandler(tanks, fillIndex, drainIndex);
    }

    private NeoForgeAdapters() {
    }
}
