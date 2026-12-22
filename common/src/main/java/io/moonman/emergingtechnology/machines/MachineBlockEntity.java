package io.moonman.emergingtechnology.machines;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jspecify.annotations.Nullable;

// Base class for all machine block entities (multiloader port of the stable
// MachineTileBase): ticking is driven by the owning block's ticker, sync via
// getUpdateTag/getUpdatePacket, NBT via saveAdditional/loadAdditional in
// subclasses, and the inventory drops on block removal.
public abstract class MachineBlockEntity extends BlockEntity {
    // ContainerData field indices served to the generic machine menu.
    public static final int FIELD_ENERGY = 0;
    public static final int FIELD_MAX_ENERGY = 1;
    public static final int FIELD_FLUID = 2;
    public static final int FIELD_MAX_FLUID = 3;
    public static final int FIELD_NUTRIENT = 4;
    public static final int FIELD_MAX_NUTRIENT = 5;
    public static final int FIELD_PROGRESS = 6;
    public static final int FIELD_MAX_PROGRESS = 7;
    public static final int FIELD_TOTAL_INPUT = 8;
    public static final int FIELD_TOTAL_OUTPUT = 9;
    public static final int FIELD_SIDES = 10;
    // Batch 3 (processors): cooker heat + optimiser boost values.
    public static final int FIELD_HEAT = 11;
    public static final int FIELD_OPT_FLUID = 12;
    public static final int FIELD_OPT_ENERGY = 13;
    public static final int FIELD_OPT_GAS = 14;
    public static final int FIELD_OPT_PROGRESS = 15;
    public static final int FIELD_OPT_CORES = 16;
    public static final int FIELD_FAB_SELECTION = 17;
    public static final int FIELD_FAB_PRINTING = 18;
    public static final int FIELD_FAB_STATUS = 19;
    // beta.113 (batch 5): Aquaponic multiblock GUI fields (stable
    // EnumTileField.MULTIBLOCK / FISHOUTPUT).
    public static final int FIELD_MULTIBLOCK = 20;
    public static final int FIELD_FISHOUTPUT = 21;
    // Hydroponic Grow Bed growth panel (stable EnumTileField.GROWTH*): the
    // per-factor growth percentages are computed SERVER-side (they depend on
    // the plant above the bed, the fluid id and the neighbouring grow light's
    // bulb state) and travel to the screen as ready values.
    public static final int FIELD_GROWTH_MEDIUM = 22;
    public static final int FIELD_GROWTH_FLUID = 23;
    public static final int FIELD_BOOST_MEDIUM = 24;
    public static final int FIELD_BOOST_FLUID = 25;
    public static final int FIELD_GROWTH_LIGHT = 26;
    // Optimiser target summary: total followed by one count per supported type.
    public static final int FIELD_OPT_TARGET_TOTAL = 27;
    public static final int FIELD_OPT_TARGET_ALGAE_BIOREACTOR = 28;
    public static final int FIELD_OPT_TARGET_AQUAPONIC = 29;
    public static final int FIELD_OPT_TARGET_BIOREACTOR = 30;
    public static final int FIELD_OPT_TARGET_FABRICATOR = 31;
    public static final int FIELD_OPT_TARGET_INJECTOR = 32;
    public static final int FIELD_OPT_TARGET_PROCESSOR = 33;
    public static final int FIELD_OPT_TARGET_SCAFFOLDER = 34;
    public static final int FIELD_OPT_TARGET_SCRUBBER = 35;
    public static final int FIELD_OPT_TARGET_SHREDDER = 36;
    // Aquaponic structure tooltip: controller origin as three 32-bit values,
    // then error counts and packed controller-relative first-error positions.
    public static final int FIELD_STRUCTURE_CONTROLLER_X = 37;
    public static final int FIELD_STRUCTURE_CONTROLLER_Y = 38;
    public static final int FIELD_STRUCTURE_CONTROLLER_Z = 39;
    public static final int FIELD_STRUCTURE_BASE_ERRORS = 40;
    public static final int FIELD_STRUCTURE_FRAME_ERRORS = 41;
    public static final int FIELD_STRUCTURE_CONTENTS_ERRORS = 42;
    public static final int FIELD_STRUCTURE_BASE_FIRST = 43;
    public static final int FIELD_STRUCTURE_FRAME_FIRST = 44;
    public static final int FIELD_STRUCTURE_CONTENTS_FIRST = 45;
    public static final int FIELD_COUNT = 46;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // Post-construction hook for change callbacks that capture `this`
    // (setOnChange -> setChanged/markDirtyClient): binding inside a
    // constructor lets `this` escape before a platform subclass finishes
    // initializing. The hook is invoked by the content factories right after
    // the block entity is built, before it is handed to the world.
    public void postConstruct() {
    }

    public boolean isClient() {
        return level == null || level.isClientSide();
    }

    public void markDirtyClient() {
        setChanged();
        if (level != null) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(getBlockPos(), state, state, 3);
        }
    }

    // Server-side tick; the owning block's ticker calls this every tick.
    public void tick() {
        if (isClient()) {
            return;
        }
        cycle();
    }

    // Machine logic lives here in subclasses.
    public void cycle() {
    }

    // Inventory dropped on block removal; null = no item inventory.
    public @Nullable MachineItemStackHandler inventory() {
        return null;
    }

    // Main energy storage of the machine; null = no energy storage.
    public @Nullable MachineEnergyStorage energyStorage() {
        return null;
    }

    // The energy view exposed to external automation through the platform
    // capability (generator view for generators, consumer view for consumers).
    // Null = no external energy access.
    public @Nullable EnergyView energyCapabilityView() {
        return null;
    }

    // Side-aware variant (the battery exposes per-side views). Platforms
    // resolve their capability through this one.
    public EnergyView energyCapabilityView(
        Direction side) {
        return energyCapabilityView();
    }

    // GUI button press from the open menu (battery side toggles); false when
    // the machine has no buttons.
    public boolean clickMenuButton(int buttonId) {
        return false;
    }

    // Fluid tanks exposed to external automation; empty = no fluid access.
    public MachineFluidTank[] fluidTanks() {
        return new MachineFluidTank[0];
    }

    // The tank index that accepts external filling (-1 = fill-only machine
    // tanks are not exposed).
    public int externalFillTankIndex() {
        return -1;
    }

    // The tank index that allows external extraction.
    public int externalDrainTankIndex() {
        return -1;
    }

    // Live value of a menu field; 0 when the machine has no such resource.
    public int getField(int field) {
        return 0;
    }

    public boolean isEnergyGenerator() {
        return false;
    }

    // Receives energy pushed through the generator network (generator chains).
    public int receiveNetworkedEnergy(int amount) {
        return 0;
    }

    // The stable save keeps the "Inventory" child key; the typed
    // ContainerHelper API (ValueOutput/ValueInput) carries the registries
    // internally, so the deprecated ValueInput.lookup() is not needed. Both
    // saveAllItems overloads write the same "Items" ItemStackWithSlot list,
    // so this shape is identical to what older builds persisted (guarded by
    // the verifyMachineInventoryLegacyNbt game test).
    protected static void saveInventoryItems(ValueOutput output, MachineItemStackHandler items) {
        ContainerHelper.saveAllItems(output.child(NbtKeys.KEY_INVENTORY), stackList(items), true);
    }

    protected static void loadInventoryItems(ValueInput input, MachineItemStackHandler items) {
        var list = stackList(items);
        ContainerHelper.loadAllItems(input.childOrEmpty(NbtKeys.KEY_INVENTORY), list);
        for (int i = 0; i < items.getSlots(); i++) {
            items.setItem(i, list.get(i));
        }
    }

    private static NonNullList<ItemStack> stackList(MachineItemStackHandler items) {
        var list = NonNullList.withSize(items.getSlots(), ItemStack.EMPTY);
        for (int i = 0; i < items.getSlots(); i++) {
            list.set(i, items.getStackInSlot(i));
        }
        return list;
    }

    public boolean isUsableByPlayer(Player player) {
        return player.blockPosition().distSqr(getBlockPos()) <= 64.0D;
    }

    public Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    // The menu provider served on right-click; built from the per-machine
    // menu type resolved by MachineContent. Null = the machine has no GUI.
    public @Nullable MenuProvider getMenuProvider() {
        MenuType<?> type = MachineContent.menuTypeFor(this);
        if (type == null) {
            return null;
        }
        return new SimpleMenuProvider(
            (windowId, inventory, player) -> MachineContent.createMenu(type, windowId, inventory, this),
            getDefaultName());
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide()) {
            MachineItemStackHandler inventory = inventory();
            if (inventory != null) {
                for (int slot = 0; slot < inventory.getSlots(); slot++) {
                    ItemStack stack = inventory.getStackInSlot(slot);
                    if (!stack.isEmpty()) {
                        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
                    }
                }
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    // Slot layout for the generic machine menu (2-slot machines: input +
    // extract-only output); machines with other layouts override this.
    // Positions follow the stable TWO_SLOT table: input at (17,35), output
    // at (80,35).
    public int[][] slotLayout() {
        return new int[][] {{0, 17, 35}, {1, 80, 35}};
    }

    // Slots the tile writes produced items into must reject player insertion
    // (extraction stays allowed).
    public boolean isOutputSlot(int index) {
        return index == 1;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
