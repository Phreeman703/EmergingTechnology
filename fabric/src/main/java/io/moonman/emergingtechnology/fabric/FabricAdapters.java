package io.moonman.emergingtechnology.fabric;

import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

import org.jspecify.annotations.Nullable;

import team.reborn.energy.api.EnergyStorage;

// Fabric adapters over the common machine storages. The adapters implement
// real transaction support: the change is computed with a simulate probe, the
// original state is snapshotted and registered as a close callback BEFORE the
// mutation, and the callback restores the snapshot when the transaction
// aborts — a committed transaction persists, an aborted one leaves the
// storage untouched. A null context is a direct (already committed) call.
// Fluid amounts use the Fabric droplet unit: 81 droplets per millibucket.
public final class FabricAdapters {
    public static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000;

    // Automation view over a machine storage (stable AutomationItemStackHandler
    // semantics): external extraction only from the extract-only output slots,
    // external insertion follows the slot rules. A dedicated Storage adapter —
    // Fabric's ContainerStorage mutates the wrapped stacks in place, which
    // would bypass the automation gate.
    public static final class AutomationItemStorage extends SnapshotParticipant<List<ItemStack>>
        implements Storage<ItemVariant> {
        private final MachineItemStackHandler items;

        public AutomationItemStorage(MachineItemStackHandler items) {
            this.items = items;
        }

        @Override
        protected List<ItemStack> createSnapshot() {
            List<ItemStack> copy = new ArrayList<>();
            for (int i = 0; i < items.getSlots(); i++) {
                copy.add(items.getStackInSlot(i).copy());
            }
            return copy;
        }

        @Override
        protected void readSnapshot(List<ItemStack> snapshot) {
            for (int i = 0; i < snapshot.size() && i < items.getSlots(); i++) {
                items.setItem(i, snapshot.get(i).copy());
            }
        }

        @Override
        public long insert(ItemVariant variant, long maxAmount, @Nullable TransactionContext tx) {
            if (maxAmount <= 0 || variant.isBlank()) {
                return 0;
            }
            long total = 0;
            for (int slot = 0; slot < items.getSlots(); slot++) {
                int probeCount = (int) Math.min(maxAmount - total, Integer.MAX_VALUE);
                ItemStack probe = variant.toStack(probeCount);
                int accepted = probeCount - items.insert(slot, probe, true).getCount();
                if (accepted <= 0) {
                    continue;
                }
                if (tx != null) {
                    updateSnapshots(tx);
                }
                ItemStack remainder = items.insert(slot, variant.toStack(accepted), false);
                total += accepted - remainder.getCount();
                if (total >= maxAmount) {
                    break;
                }
            }
            return total;
        }

        @Override
        public long extract(ItemVariant variant, long maxAmount, @Nullable TransactionContext tx) {
            if (maxAmount <= 0 || variant.isBlank()) {
                return 0;
            }
            long total = 0;
            for (int slot = 0; slot < items.getSlots(); slot++) {
                // Automation rule: only the extract-only output slots give items.
                if (!items.isExtractOnly(slot)) {
                    continue;
                }
                ItemStack stack = items.getStackInSlot(slot);
                if (stack.isEmpty() || !variant.matches(stack)) {
                    continue;
                }
                int accepted = (int) Math.min(maxAmount - total, stack.getCount());
                if (accepted <= 0) {
                    continue;
                }
                if (tx != null) {
                    updateSnapshots(tx);
                }
                items.extract(slot, accepted, false);
                total += accepted;
                if (total >= maxAmount) {
                    break;
                }
            }
            return total;
        }

        @Override
        public Iterator<StorageView<ItemVariant>> iterator() {
            List<StorageView<ItemVariant>> views = new ArrayList<>();
            for (int slot = 0; slot < items.getSlots(); slot++) {
                final int current = slot;
                views.add(new StorageView<ItemVariant>() {
                    @Override
                    public ItemVariant getResource() {
                        return ItemVariant.of(items.getStackInSlot(current));
                    }

                    @Override
                    public long getAmount() {
                        return items.getStackInSlot(current).getCount();
                    }

                    @Override
                    public boolean isResourceBlank() {
                        return items.getStackInSlot(current).isEmpty();
                    }

                    @Override
                    public long getCapacity() {
                        return items.getSlotLimit(current);
                    }

                    @Override
                    public long extract(ItemVariant variant, long maxAmount, @Nullable TransactionContext tx) {
                        return AutomationItemStorage.this.extract(variant, maxAmount, tx);
                    }
                });
            }
            return views.iterator();
        }
    }

    public static AutomationItemStorage automationStorage(MachineItemStackHandler items) {
        return new AutomationItemStorage(items);
    }


    public static final class EnergyAdapter extends SnapshotParticipant<Integer> implements EnergyStorage {
        // The view carries the direction policy (generator: extract only,
        // consumer: insert only); the base storage performs the rollback —
        // a one-way view cannot restore a simulation probe on abort.
        private final MachineEnergyStorage storage;
        private final EnergyView view;

        EnergyAdapter(MachineEnergyStorage storage, EnergyView view) {
            this.storage = storage;
            this.view = view;
        }

        @Override
        protected Integer createSnapshot() {
            return view.getStored();
        }

        @Override
        protected void readSnapshot(Integer snapshot) {
            storage.setStored(snapshot);
        }

        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            long accepted = view.receive((int) Math.min(maxAmount, Integer.MAX_VALUE), true);
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                updateSnapshots(transaction);
            }
            view.receive((int) accepted, false);
            return accepted;
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            long accepted = view.extract((int) Math.min(maxAmount, Integer.MAX_VALUE), true);
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                updateSnapshots(transaction);
            }
            view.extract((int) accepted, false);
            return accepted;
        }

        @Override
        public long getAmount() {
            return view.getStored();
        }

        @Override
        public long getCapacity() {
            return view.getCapacity();
        }
    }

    public static EnergyAdapter energyStorage(MachineEnergyStorage storage, EnergyView view) {
        return new EnergyAdapter(storage, view);
    }

    // Single-slot fluid storage over the common tank, in Fabric droplets.
    // Transaction support mirrors the energy adapter: snapshot + close
    // callback restore the pre-transaction fluid on abort.
    public static final class FluidAdapter extends SnapshotParticipant<FluidAdapter.FluidSnapshot>
        implements Storage<FluidVariant> {
        private final MachineFluidTank tank;

        FluidAdapter(MachineFluidTank tank) {
            this.tank = tank;
        }

        record FluidSnapshot(@Nullable Identifier fluidId, int amountMb) {
        }

        @Override
        protected FluidSnapshot createSnapshot() {
            return new FluidSnapshot(tank.getFluidId(), tank.getStoredMb());
        }

        @Override
        protected void readSnapshot(FluidSnapshot snapshot) {
            if (!tank.isEmpty()) {
                tank.drain(tank.getStoredMb(), false);
            }
            if (snapshot.fluidId() != null && snapshot.amountMb() > 0) {
                tank.fill(snapshot.fluidId(), snapshot.amountMb(), false);
            }
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource == null || resource.isBlank() || maxAmount <= 0) {
                return 0;
            }
            int amountMb = (int) Math.min(maxAmount / DROPLETS_PER_MB, Integer.MAX_VALUE);
            int accepted = tank.fill(identifier(resource.getFluid()), amountMb, true);
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                updateSnapshots(transaction);
            }
            tank.fill(identifier(resource.getFluid()), accepted, false);
            return accepted * DROPLETS_PER_MB;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource == null || resource.isBlank() || maxAmount <= 0 || tank.isEmpty()) {
                return 0;
            }
            if (!FluidVariant.of(fluid()).equals(resource)) {
                return 0;
            }
            int accepted = tank.drain((int) Math.min(maxAmount / DROPLETS_PER_MB, Integer.MAX_VALUE), true);
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                updateSnapshots(transaction);
            }
            tank.drain(accepted, false);
            return accepted * DROPLETS_PER_MB;
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            return List.of((StorageView<FluidVariant>) new View()).iterator();
        }

        @Override
        public long getVersion() {
            return tank.getVersion();
        }

        private Fluid fluid() {
            return BuiltInRegistries.FLUID.getValueOrThrow(
                ResourceKey.create(Registries.FLUID, tank.getFluidId()));
        }

        private static Identifier identifier(Fluid fluid) {
            return BuiltInRegistries.FLUID.getKey(fluid);
        }

        private final class View implements StorageView<FluidVariant> {
            @Override
            public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
                return FluidAdapter.this.extract(resource, maxAmount, transaction);
            }

            @Override
            public boolean isResourceBlank() {
                return tank.isEmpty();
            }

            @Override
            public FluidVariant getResource() {
                return tank.isEmpty() ? FluidVariant.blank() : FluidVariant.of(fluid());
            }

            @Override
            public long getAmount() {
                return tank.getStoredMb() * DROPLETS_PER_MB;
            }

            @Override
            public long getCapacity() {
                return tank.getCapacityMb() * DROPLETS_PER_MB;
            }
        }
    }

    public static FluidAdapter fluidHandler(MachineFluidTank tank) {
        return new FluidAdapter(tank);
    }

    // Machine tanks with an external fill/drain policy (fill tank + drain
    // tank), ported from the stable InputOutputFluidStorageHandler behaviour.
    // Transaction support mirrors the single-tank adapter: a whole-array
    // snapshot restores every tank on abort.
    public static final class TanksAdapter extends SnapshotParticipant<List<TanksAdapter.TankSnapshot>>
        implements Storage<FluidVariant> {
        private final MachineFluidTank[] tanks;
        private final int fillIndex;
        private final int drainIndex;

        TanksAdapter(MachineFluidTank[] tanks, int fillIndex, int drainIndex) {
            this.tanks = tanks;
            this.fillIndex = fillIndex;
            this.drainIndex = drainIndex;
        }

        record TankSnapshot(@Nullable Identifier fluidId, int amountMb) {
        }

        @Override
        protected List<TankSnapshot> createSnapshot() {
            List<TankSnapshot> snapshot = new ArrayList<>(tanks.length);
            for (MachineFluidTank tank : tanks) {
                snapshot.add(new TankSnapshot(tank.getFluidId(), tank.getStoredMb()));
            }
            return snapshot;
        }

        @Override
        protected void readSnapshot(List<TankSnapshot> snapshot) {
            for (int i = 0; i < snapshot.size() && i < tanks.length; i++) {
                MachineFluidTank tank = tanks[i];
                TankSnapshot stored = snapshot.get(i);
                if (!tank.isEmpty()) {
                    tank.drain(tank.getStoredMb(), false);
                }
                if (stored.fluidId() != null && stored.amountMb() > 0) {
                    tank.fill(stored.fluidId(), stored.amountMb(), false);
                }
            }
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource == null || resource.isBlank() || maxAmount <= 0) {
                return 0;
            }
            MachineFluidTank smartTank = null;
            if (fillIndex == MachineFluidTank.SMART_FILL) {
                // Smart fill: route to the first tank whose filter accepts the
                // fluid (preference to one already holding it).
                Identifier smartFluidId = identifier(resource.getFluid());
                for (MachineFluidTank candidate : tanks) {
                    if (!candidate.acceptsFluid(smartFluidId)) {
                        continue;
                    }
                    smartTank = candidate;
                    if (smartFluidId.equals(candidate.getFluidId())) {
                        break;
                    }
                }
                if (smartTank == null) {
                    return 0;
                }
            } else if (fillIndex < 0) {
                return 0;
            }
            MachineFluidTank tank = smartTank != null ? smartTank : tanks[fillIndex];
            int amountMb = (int) Math.min(maxAmount / DROPLETS_PER_MB, Integer.MAX_VALUE);
            int accepted = tank.fill(identifier(resource.getFluid()), amountMb, true);
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                updateSnapshots(transaction);
            }
            tank.fill(identifier(resource.getFluid()), accepted, false);
            return accepted * DROPLETS_PER_MB;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource == null || resource.isBlank() || maxAmount <= 0 || drainIndex < 0 || tanks[drainIndex].isEmpty()) {
                return 0;
            }
            MachineFluidTank tank = tanks[drainIndex];
            if (!FluidVariant.of(fluid(tank)).equals(resource)) {
                return 0;
            }
            int accepted = tank.drain((int) Math.min(maxAmount / DROPLETS_PER_MB, Integer.MAX_VALUE), true);
            if (accepted <= 0) {
                return 0;
            }
            if (transaction != null) {
                updateSnapshots(transaction);
            }
            tank.drain(accepted, false);
            return accepted * DROPLETS_PER_MB;
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            List<StorageView<FluidVariant>> views = new ArrayList<>(tanks.length);
            for (int i = 0; i < tanks.length; i++) {
                views.add(new TankView(i));
            }
            return views.iterator();
        }

        @Override
        public long getVersion() {
            long version = 0;
            for (MachineFluidTank tank : tanks) {
                version += tank.getVersion();
            }
            return version;
        }

        private Fluid fluid(MachineFluidTank tank) {
            return BuiltInRegistries.FLUID.getValueOrThrow(
                ResourceKey.create(Registries.FLUID, tank.getFluidId()));
        }

        private static Identifier identifier(Fluid fluid) {
            return BuiltInRegistries.FLUID.getKey(fluid);
        }

        // Per-tank view: extraction goes through the adapter, so the drain
        // policy applies even when consumers iterate the tanks directly.
        private final class TankView implements StorageView<FluidVariant> {
            private final int index;

            TankView(int index) {
                this.index = index;
            }

            private MachineFluidTank tank() {
                return tanks[index];
            }

            @Override
            public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
                return TanksAdapter.this.extract(resource, maxAmount, transaction);
            }

            @Override
            public boolean isResourceBlank() {
                return tank().isEmpty();
            }

            @Override
            public FluidVariant getResource() {
                return tank().isEmpty() ? FluidVariant.blank() : FluidVariant.of(fluid(tank()));
            }

            @Override
            public long getAmount() {
                return tank().getStoredMb() * DROPLETS_PER_MB;
            }

            @Override
            public long getCapacity() {
                return tank().getCapacityMb() * DROPLETS_PER_MB;
            }
        }
    }

    public static TanksAdapter tankStorage(MachineFluidTank[] tanks, int fillIndex, int drainIndex) {
        return new TanksAdapter(tanks, fillIndex, drainIndex);
    }

    // Pushes up to maxDroplets of the fluid into a foreign storage. Any
    // partial acceptance that is not a whole number of mB (a multiple of
    // 81 droplets) is aborted — committing it would create the droplet
    // remainder in the consumer without draining it from the injector.
    // Returns the accepted whole mB (0 = nothing to drain).
    public static int pushDroplets(Storage<FluidVariant> storage, Fluid fluid, long maxDroplets) {
        if (storage == null || maxDroplets <= 0) {
            return 0;
        }
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = storage.insert(FluidVariant.of(fluid), maxDroplets, tx);
            if (inserted % DROPLETS_PER_MB != 0) {
                // Aborted on close: the optimistic insert is rolled back.
                return 0;
            }
            tx.commit();
            return (int) (inserted / DROPLETS_PER_MB);
        }
    }

    private FabricAdapters() {
    }
}
