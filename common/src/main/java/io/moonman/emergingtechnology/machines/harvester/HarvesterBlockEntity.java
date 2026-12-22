package io.moonman.emergingtechnology.machines.harvester;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.helpers.PlantHelper;
import io.moonman.emergingtechnology.helpers.machines.HarvesterHelper;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.MachineBlock;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Harvester: harvests and replants crops in the four horizontal neighbours,
 * vacuums the item drops, and chains energy to adjacent harvesters.
 * Ported from the 1.12.2 original (the swinging-arm client animation arrives
 * with the batch 6 polish pass; the working blockstate already drives the
 * static frame swap).
 */
public class HarvesterBlockEntity extends MachineBlockEntity {

    private final MachineEnergyStorage energy = new MachineEnergyStorage(
        MachineContent.HARVESTER_ENERGY_CAPACITY, MachineContent.HARVESTER_ENERGY_CAPACITY, MachineContent.HARVESTER_ENERGY_CAPACITY);
    private final MachineItemStackHandler items = new MachineItemStackHandler(4);

    private int harvestAnimCooldown = 0;

    public HarvesterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void postConstruct() {
        // Slot 0 is the seed store for replanting: players and machines may
        // INSERT, but automation never extracts from it. Slots 1-3 are the
        // extract-only outputs: automation takes from them through
        // extractForAutomation and the GUI rejects inserting into them
        // (junk in an output slot would block the harvest vacuum).
        this.items.setExtractOnly(1);
        this.items.setExtractOnly(2);
        this.items.setExtractOnly(3);
        this.items.setOnChange(this::setChanged);
        this.energy.setOnChange(stored -> setChanged());
    }

    // Platform factory signature (BlockPos, BlockState); the shared type is
    // assigned by the platform registration before any block entity exists.
    public HarvesterBlockEntity(BlockPos pos, BlockState state) {
        this(MachineContent.HARVESTER_BLOCK_ENTITY_TYPE, pos, state);
    }


    @Override
    public void cycle() {

        if (this.harvestAnimCooldown > 0) {
            this.harvestAnimCooldown--;
        }

        if (level == null) {
            return;
        }

        boolean acted = false;

        for (Direction facing : Direction.Plane.HORIZONTAL) {

            tryPlant(facing);

            if (canHarvest(facing)) {
                // 1:1 with the 1.12 Harvester.rotateFacing: the harvester TURNS
                // to face the ripe crop before harvesting it (the arm swings
                // over its front edge). Without this the block never turned and
                // doHarvest re-checked the placement facing instead — crops on
                // the other sides were never harvested while the arm swung
                // non-stop (beta.55 report).
                rotateToFace(facing);
                doHarvest();
                acted = true;
            }
        }

        // Keep the arm swinging for a moment after a successful harvest
        // (simplified replacement for the 1.12 Start/Stop animation packets).
        if (acted && this.harvestAnimCooldown == 0) {
            this.harvestAnimCooldown = 20;
        }

        this.syncWorkingState();

        doEnergyTransferProcess();
    }

    /**
     * Mirrors the swing animation flag into the blockstate so the client
     * renderer can animate the arm without dedicated packets (replaces the 1.12
     * HarvesterStart/StopAnimationPackets).
     */
    private void syncWorkingState() {
        if (level == null || level.isClientSide()) {
            return;
        }

        boolean working = this.harvestAnimCooldown > 0;
        BlockState state = level.getBlockState(getBlockPos());

        if (state.hasProperty(HarvesterBlock.WORKING) && state.getValue(HarvesterBlock.WORKING) != working) {
            level.setBlock(getBlockPos(), state.setValue(HarvesterBlock.WORKING, working), Block.UPDATE_CLIENTS);
        }
    }

    private Direction getFacing() {
        return level.getBlockState(getBlockPos()).getValue(MachineBlock.FACING);
    }

    private BlockPos getTarget(Direction facing) {
        return getBlockPos().relative(facing);
    }

    private BlockState getTargetBlockState(Direction facing) {
        return level.getBlockState(getTarget(facing));
    }

    private boolean sufficientEnergy() {
        return getEnergy() >= MachineConfig.harvesterEnergyBaseUsage();
    }

    private void useEnergy() {
        energy.extract(MachineConfig.harvesterEnergyBaseUsage(), false);
    }

    public boolean canHarvest(Direction facing) {

        if (!sufficientEnergy()) {
            return false;
        }

        if (outputsFull()) {
            return false;
        }

        if (HarvesterHelper.isInteractableCrop(getTargetBlockState(facing).getBlock())) {
            if (level instanceof ServerLevel serverLevel) {
                return HarvesterHelper.isInteractableCropReadyForHarvest(getTargetBlockState(facing), serverLevel,
                    getTarget(facing));
            }
            return false;
        }

        return PlantHelper.isCropAtPositionReadyForHarvest(level, getTarget(facing));
    }

    public void doHarvest() {

        Direction facing = getFacing();

        if (facing == Direction.UP || facing == Direction.DOWN) {
            return;
        }

        if (!canHarvest(facing)) {
            return;
        }

        level.destroyBlock(getTarget(facing), true);

        pullItems(facing);

        useEnergy();
    }

    /**
     * 1:1 with the 1.12 Harvester.rotateFacing — turns the block toward the
     * ripe crop (the BE is preserved: same block, only FACING changes).
     */
    private void rotateToFace(Direction facing) {
        BlockState state = level.getBlockState(getBlockPos());
        if (state.getValue(MachineBlock.FACING) != facing) {
            level.setBlock(getBlockPos(), state.setValue(MachineBlock.FACING, facing), 3);
        }
    }

    private boolean pullItems(Direction facing) {

        // Includes target and directly above target
        AABB collectionArea = new AABB(getTarget(facing)).expandTowards(0, 1, 0);

        List<ItemEntity> entityItems = level.getEntitiesOfClass(ItemEntity.class, collectionArea);
        insertItems(entityItems);

        return true;
    }

    private void insertItems(List<ItemEntity> entityItems) {
        for (ItemEntity entity : entityItems) {

            if (entity == null) {
                continue;
            } else {
                ItemStack itemStack = entity.getItem().copy();

                // Try insert seeds into seed slot
                if (PlantHelper.isSeedItem(itemStack.getItem()) && !inputFull() && (getInputStack().isEmpty()
                    || ItemStack.isSameItemSameComponents(itemStack, getInputStack()))) {

                    ItemStack inserted = this.items.insert(0, itemStack, false);
                    handleEntity(entity, inserted);
                } else {
                    // Otherwise try insert to output
                    ItemStack inserted = this.tryInsertItemStackIntoOutput(itemStack);
                    handleEntity(entity, inserted);
                }
            }
        }
    }

    private ItemStack tryInsertItemStackIntoOutput(ItemStack itemStack) {

        if (this.outputsFull()) {
            return itemStack;
        }

        for (int i = 1; i < this.items.getSlots(); i++) {
            ItemStack outputStack = this.items.getStackInSlot(i);

            if (outputStack.getCount() == outputStack.getMaxStackSize()) {
                continue;
            }

            if (!outputStack.isEmpty() && !ItemStack.isSameItemSameComponents(itemStack, outputStack)) {
                continue;
            }

            return this.items.insertInternal(i, itemStack, false);
        }

        return itemStack;
    }

    private void handleEntity(ItemEntity entity, ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            entity.discard();
        } else {
            entity.setItem(itemStack);
        }
    }

    private void tryPlant(Direction facing) {

        // If non-break-harvest plant, return
        if (HarvesterHelper.isInteractableCrop(getTargetBlockState(facing).getBlock())) {
            return;
        }

        ItemStack inputStack = getInputStack();

        // If no seeds to plant, return
        if (inputStack.isEmpty()) {
            return;
        }

        // If crop space is occupied, return
        if (!getTargetBlockState(facing).isAir()) {
            return;
        }

        BlockPos soilTarget = getTarget(facing).below();

        if (!PlantHelper.isValidSoil(level, soilTarget)) {
            return;
        }

        BlockState blockStateToPlace = PlantHelper.getBlockStateFromItemStackForPlanting(inputStack, level,
            getTarget(facing));

        // No crop block associated with this item, return
        if (blockStateToPlace == null) {
            return;
        }

        level.setBlock(getTarget(facing), blockStateToPlace, 3);

        this.items.extract(0, 1, false);
    }

    public void doEnergyTransferProcess() {
        int transferEnergy = MachineConfig.harvesterEnergyTransferRate();

        for (Direction facing : Direction.Plane.HORIZONTAL) {

            if (getEnergy() < transferEnergy) {
                break;
            }

            var neighbour = level.getBlockEntity(getBlockPos().relative(facing));

            if (neighbour instanceof HarvesterBlockEntity targetTile) {

                int accepted = targetTile.energy.receive(transferEnergy, false);

                if (accepted > 0) {
                    this.energy.extract(accepted, false);
                }
            }
        }
    }

    private boolean inputFull() {
        return getInputStack().getCount() == getInputStack().getMaxStackSize();
    }

    private boolean outputsFull() {

        boolean isFull = true;

        for (int i = 1; i < items.getSlots(); i++) {
            ItemStack outputStack = items.getStackInSlot(i);
            if (outputStack.getCount() < outputStack.getMaxStackSize()) {
                isFull = false;
            }
        }

        return isFull;
    }

    public ItemStack getInputStack() {
        return items.getStackInSlot(0);
    }

    public int getEnergy() {
        return energy.getStored();
    }

    @Override
    public MachineItemStackHandler inventory() {
        return items;
    }

    @Override
    public MachineEnergyStorage energyStorage() {
        return energy;
    }

    @Override
    public EnergyView energyCapabilityView() {
        return energy.consumerView();
    }

    @Override
    public int receiveNetworkedEnergy(int amount) {
        return energy.receive(amount, false);
    }

    // Slot 0 (seeds) rejects automation extraction; slots 1-3 are the
    // extract-only outputs (marked in the handler — the automation view and
    // the menu both serve them through isItemValid/extractForAutomation).
    @Override
    public boolean isOutputSlot(int index) {
        return index >= 1;
    }

    // Stable HarvesterContainer layout: seed store (17,35), outputs at
    // 52/80/108 on the same row.
    @Override
    public int[][] slotLayout() {
        return new int[][] {{0, 17, 35}, {1, 52, 35}, {2, 80, 35}, {3, 108, 35}};
    }

    /**
     * 1.12 HarvesterGui read the capacity from Reference directly; here MAXENERGY
     * travels through the sync field — without this case the energy bar never
     * fills and the bar tooltip stays silent (max = 0), even when the battery
     * stack below is feeding the harvester.
     */
    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> getEnergy();
            case FIELD_MAX_ENERGY -> energy.getCapacity();
            default -> 0;
        };
    }

    // Stable save shape: Inventory + EnergyHandler.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        MachineBlockEntity.saveInventoryItems(output, items);
        CompoundTag energyTag = new CompoundTag();
        energyTag.putInt(NbtKeys.KEY_ENERGY, energy.getStored());
        energyTag.putInt(NbtKeys.KEY_CAPACITY, energy.getCapacity());
        energyTag.putInt(NbtKeys.KEY_MAX_RECEIVE, energy.getMaxReceive());
        energyTag.putInt(NbtKeys.KEY_MAX_EXTRACT, energy.getMaxExtract());
        output.store(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC, energyTag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        MachineBlockEntity.loadInventoryItems(input, items);
        var energyTag = input.read(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC);
        if (energyTag.isPresent()) {
            energy.setStored(energyTag.get().getIntOr(NbtKeys.KEY_ENERGY, 0));
        }
    }

    // --- Client-side arm swing (smooth), 1:1 with the stable HarvesterTile:
    // the phase accumulates while WORKING, the amplitude eases in/out and the
    // yaw eases toward the current facing — no instant snap on start/stop.
    // The block client ticker (HarvesterBlock) drives this; the renderer
    // interpolates prev -> current between ticks.

    private float clientAngle = 0.0F;
    private float prevClientAngle = 0.0F;
    private float clientPhase = 0.0F;
    private float swingScale = 0.0F;
    private float clientReach = 0.0F;
    private float prevClientReach = 0.0F;
    private float clientYaw = 0.0F;
    private float prevClientYaw = 0.0F;

    /** Client block ticker (registered from {@link HarvesterBlock#getTicker}). */
    public static void clientTick(Level level, BlockPos pos, BlockState state,
        HarvesterBlockEntity tile) {
        tile.updateClientAnimation(state);
    }

    private void updateClientAnimation(BlockState state) {
        this.prevClientAngle = this.clientAngle;
        this.prevClientYaw = this.clientYaw;
        this.prevClientReach = this.clientReach;

        // Ease the arm yaw toward the current facing (the block model snaps
        // instantly on rotateFacing — the arm catches up smoothly, 15 deg/tick).
        Direction facing = state.hasProperty(MachineBlock.FACING)
            ? state.getValue(MachineBlock.FACING)
            : Direction.NORTH;
        float targetYaw = switch (facing) {
            case EAST -> -90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };
        float yawDiff = Mth.wrapDegrees(targetYaw - this.clientYaw);
        this.clientYaw += Math.max(-15.0F, Math.min(15.0F, yawDiff));

        boolean working = state.hasProperty(HarvesterBlock.WORKING) && state.getValue(HarvesterBlock.WORKING);
        this.swingScale = working
            ? Math.min(1.0F, this.swingScale + 0.1F)
            : Math.max(0.0F, this.swingScale - 0.1F);

        if (this.swingScale > 0.0F) {
            this.clientPhase += 18.0F; // full +-20 deg sine cycle every 20 ticks (1 s) — calm robotic swing
        }
        this.clientAngle = Mth.sin(this.clientPhase * Mth.DEG_TO_RAD)
            * 20.0F * this.swingScale;
        this.clientReach = -0.099F * this.swingScale;
        if (this.clientPhase > 720720.0F) {
            this.clientPhase -= 720720.0F;
        }
    }

    public float getClientAngle() {
        return this.clientAngle;
    }

    public float getPrevClientAngle() {
        return this.prevClientAngle;
    }

    public float getClientReach() {
        return this.clientReach;
    }

    public float getPrevClientReach() {
        return this.prevClientReach;
    }

    public float getClientYaw() {
        return this.clientYaw;
    }

    public float getPrevClientYaw() {
        return this.prevClientYaw;
    }
}
