package io.moonman.emergingtechnology.menu;

import io.moonman.emergingtechnology.content.AdapterProbeBlockEntity;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class AdapterProbeMenu extends AbstractContainerMenu {
    private final MachineEnergyStorage energy;
    private final boolean clientSide;
    private int cachedEnergy;
    private final ContainerData energyData = new ContainerData() {
        @Override
        public int get(int index) {
            // Server reads the live block entity storage; the client instance
            // (no block entity) reads the cache assembled from setData.
            int stored = clientSide || energy == null ? cachedEnergy : energy.getStored();
            return index == 0 ? stored & 0xFFFF : (stored >>> 16) & 0xFFFF;
        }

        @Override
        public void set(int index, int value) {
            // Client side of the vanilla data sync: reassemble the cached
            // value from the hi/lo halves.
            if (index == 0) {
                cachedEnergy = (cachedEnergy & 0xFFFF0000) | (value & 0xFFFF);
            } else {
                cachedEnergy = (cachedEnergy & 0xFFFF) | ((value & 0xFFFF) << 16);
            }
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public AdapterProbeMenu(MenuType<?> type, int containerId, Inventory inventory, AdapterProbeBlockEntity blockEntity) {
        this(type, containerId, inventory, blockEntity.getItems(), blockEntity.getEnergy(),
            inventory.player.level().isClientSide());
    }

    // Client-side instance: no block entity exists there, all state arrives
    // through the vanilla ContainerData and slot sync.
    public AdapterProbeMenu(MenuType<?> type, int containerId, Inventory inventory) {
        this(type, containerId, inventory, new MachineItemStackHandler(2),
            new MachineEnergyStorage(1_000_000, 100_000, 100_000), true);
    }

    public AdapterProbeMenu(MenuType<?> type, int containerId, Inventory inventory, MachineItemStackHandler items, MachineEnergyStorage energy) {
        this(type, containerId, inventory, items, energy, inventory.player.level().isClientSide());
    }

    private AdapterProbeMenu(MenuType<?> type, int containerId, Inventory inventory, MachineItemStackHandler items, MachineEnergyStorage energy, boolean clientSide) {
        super(type, containerId);
        this.energy = energy;
        this.clientSide = clientSide;
        addSlot(new Slot(items, 0, 56, 17));
        addSlot(new Slot(items, 1, 116, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false; // output slot rejects insertion
            }
        });
        addDataSlots(energyData);
    }

    // Platform factories read the block position from the buffer and resolve
    // the block entity server-side before constructing this menu.

    // Reads the synced container data back as the full stored value (hi/lo split).
    public int getSyncedEnergy() {
        return (energyData.get(1) << 16) | (energyData.get(0) & 0xFFFF);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY; // no shift-click paths in the test menu
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
