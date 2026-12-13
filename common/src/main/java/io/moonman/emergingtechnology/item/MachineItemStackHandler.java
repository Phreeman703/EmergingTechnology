package io.moonman.emergingtechnology.item;

import io.moonman.emergingtechnology.NbtKeys;

import java.util.Arrays;
import java.util.function.Predicate;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

// Common item storage for machine block entities: slots with per-slot
// validation, extract-only output slots, simulate-capable insert/extract,
// change callback and NBT round-trip. Implements vanilla Container so it
// feeds vanilla Slots directly.
public final class MachineItemStackHandler implements Container {
    private final ItemStack[] slots;
    private final Predicate<ItemStack>[] validators;
    private final boolean[] extractOnly;
    private final int[] slotLimits;
    private Runnable onChange;

    // Java cannot create generic arrays; the array is only ever read/written
    // through the typed accessors below, so the unchecked conversion is safe.
    @SuppressWarnings({"unchecked", "rawtypes"})
    public MachineItemStackHandler(int size) {
        this.slots = new ItemStack[size];
        this.validators = (Predicate<ItemStack>[]) new Predicate[size];
        this.extractOnly = new boolean[size];
        this.slotLimits = new int[size];
        Arrays.fill(slots, ItemStack.EMPTY);
        Arrays.fill(slotLimits, 64);
    }

    public int getSlots() {
        return slots.length;
    }

    public ItemStack getStackInSlot(int slot) {
        return slots[slot];
    }

    public void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }

    public void setValidator(int slot, Predicate<ItemStack> validator) {
        validators[slot] = validator;
    }

    // Output slots reject insertion; player/automation access is restricted
    // separately on the platform side (anti-dup rule).
    public void setExtractOnly(int slot) {
        extractOnly[slot] = true;
    }

    private void markChanged() {
        if (onChange != null) {
            onChange.run();
        }
    }

    public boolean isItemValid(int slot, ItemStack stack) {
        if (extractOnly[slot]) {
            return false;
        }
        Predicate<ItemStack> validator = validators[slot];
        return stack.isEmpty() || validator == null || validator.test(stack);
    }

    // Returns the part that did NOT fit; simulate never touches the storage.
    public ItemStack insert(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !isItemValid(slot, stack)) {
            return stack;
        }
        ItemStack inSlot = slots[slot];
        if (inSlot.isEmpty()) {
            int moved = Math.min(stack.getCount(), Math.min(stack.getMaxStackSize(), slotLimits[slot]));
            if (moved <= 0) {
                return stack;
            }
            if (!simulate) {
                slots[slot] = stack.copyWithCount(moved);
                markChanged();
            }
            return stack.copyWithCount(stack.getCount() - moved);
        }
        if (!ItemStack.isSameItemSameComponents(inSlot, stack)) {
            return stack;
        }
        // The merge cap honours the item stack size as well as the slot limit
        // (10 + 10 ender pearls must stay at 16, not grow to 20).
        int moved = Math.min(stack.getCount(),
            Math.min(stack.getMaxStackSize(), slotLimits[slot]) - inSlot.getCount());
        if (moved <= 0) {
            return stack;
        }
        if (!simulate) {
            inSlot.grow(moved);
            markChanged();
        }
        return stack.copyWithCount(stack.getCount() - moved);
    }

    // Per-slot storage limit; machine configs can tighten this later.
    public void setSlotLimit(int slot, int limit) {
        slotLimits[slot] = Math.max(1, limit);
        markChanged();
    }

    public int getSlotLimit(int slot) {
        return slotLimits[slot];
    }

    // Whether the slot is an extract-only output (automation rule source).
    public boolean isExtractOnly(int slot) {
        return extractOnly[slot];
    }

    // Automation-facing extraction (pipes, external mods): only the
    // extract-only output slots give items away — the input slots stay under
    // the machine's control. Ported from the stable AutomationItemStackHandler
    // extract rule; the GUI and machine internals keep using extract().
    public ItemStack extractForAutomation(int slot, int amount, boolean simulate) {
        return extractOnly[slot] ? extract(slot, amount, simulate) : ItemStack.EMPTY;
    }

    // Internal machine write: the machine storing its own product into the
    // output slot. Bypasses the extract-only insertion rule on purpose —
    // player/automation access must keep using insert(), which rejects
    // extract-only slots.
    public ItemStack insertInternal(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return stack;
        }
        ItemStack inSlot = slots[slot];
        if (!inSlot.isEmpty() && !ItemStack.isSameItemSameComponents(inSlot, stack)) {
            return stack;
        }
        int limit = Math.min(stack.getMaxStackSize(), slotLimits[slot]);
        int moved = Math.min(stack.getCount(), inSlot.isEmpty() ? limit : limit - inSlot.getCount());
        if (moved <= 0) {
            return stack;
        }
        if (!simulate) {
            if (inSlot.isEmpty()) {
                slots[slot] = stack.copyWithCount(moved);
            } else {
                inSlot.grow(moved);
            }
            markChanged();
        }
        return stack.copyWithCount(stack.getCount() - moved);
    }

    public ItemStack extract(int slot, int amount, boolean simulate) {
        ItemStack inSlot = slots[slot];
        if (inSlot.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int taken = Math.min(inSlot.getCount(), Math.max(0, amount));
        if (taken <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack out = inSlot.copyWithCount(taken);
        if (!simulate) {
            inSlot.shrink(taken);
            if (inSlot.isEmpty()) {
                slots[slot] = ItemStack.EMPTY;
            }
            markChanged();
        }
        return out;
    }

    @Override
    public int getContainerSize() {
        return slots.length;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack slot : slots) {
            if (!slot.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slots[slot];
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return extract(slot, amount, false);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack out = slots[slot];
        slots[slot] = ItemStack.EMPTY;
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        slots[slot] = stack;
        markChanged();
    }

    @Override
    public void setChanged() {
        markChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        // Used by vanilla Container consumers and the Fabric ContainerStorage:
        // keeps the biomass-only input and the extract-only output rules.
        return isItemValid(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        Arrays.fill(slots, ItemStack.EMPTY);
        markChanged();
    }

    public Tag save(HolderLookup.Provider provider) {
        CompoundTag root = new CompoundTag();
        root.putInt(NbtKeys.KEY_SIZE, slots.length);
        ListTag items = new ListTag();
        NbtOps ops = NbtOps.INSTANCE;
        for (int i = 0; i < slots.length; i++) {
            if (!slots[i].isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putInt(NbtKeys.KEY_SLOT, i);
                entry.put(NbtKeys.KEY_STACK, ItemStack.CODEC.encodeStart(
                    provider.createSerializationContext(ops), slots[i]).getOrThrow());
                items.add(entry);
            }
        }
        root.put(NbtKeys.KEY_ITEMS, items);
        return root;
    }

    public void load(HolderLookup.Provider provider, Tag tag) {
        if (!(tag instanceof CompoundTag root)) {
            return;
        }
        Arrays.fill(slots, ItemStack.EMPTY);
        ListTag items = root.getListOrEmpty(NbtKeys.KEY_ITEMS);
        NbtOps ops = NbtOps.INSTANCE;
        for (int i = 0; i < items.size(); i++) {
            CompoundTag entry = items.getCompoundOrEmpty(i);
            int slot = entry.getIntOr(NbtKeys.KEY_SLOT, 0);
            if (slot >= 0 && slot < slots.length) {
                slots[slot] = ItemStack.CODEC.parse(
                        provider.createSerializationContext(ops), entry.getCompoundOrEmpty(NbtKeys.KEY_STACK))
                    .result().orElse(ItemStack.EMPTY);
            }
        }
        markChanged();
    }
}
