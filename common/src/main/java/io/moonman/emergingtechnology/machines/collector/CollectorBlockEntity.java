package io.moonman.emergingtechnology.machines.collector;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.helpers.machines.CollectorHelper;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// Waste Collector: passively fishes plastic waste out of the ocean while
// floating on water, with the full/empty HAS_ITEMS blockstate switch driven
// by the inventory. Ported from the stable CollectorTile 1:1.
public class CollectorBlockEntity extends MachineBlockEntity {

    private final MachineItemStackHandler items = new MachineItemStackHandler(5);

    public CollectorBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.COLLECTOR_BLOCK_ENTITY_TYPE, pos, state);
        // The collector fills its own slots; automation may only extract.
        for (int i = 0; i < 5; i++) {
            items.setExtractOnly(i);
        }
    }

    @Override
    public void postConstruct() {
        items.setOnChange(this::setChanged);
    }

    @Override
    public MachineItemStackHandler inventory() {
        return items;
    }

    // 5-slot GUI layout: a centred row above the player inventory.
    @Override
    public int[][] slotLayout() {
        // Stable CollectorTile row (ModMenus.slotsFor): 22/50/78/106/134, y=35.
        return new int[][] {{0, 22, 35}, {1, 50, 35}, {2, 78, 35}, {3, 106, 35}, {4, 134, 35}};
    }

    @Override
    public void cycle() {
        cycle(RandomSource.create());
    }

    public void cycle(RandomSource random) {
        if (level == null) {
            return;
        }
        doCollectionProcess(random);
        syncHasItemsState();
    }

    // Full/empty model switch: the desired value is compared against the
    // actual blockstate every cycle (also self-heals stale states).
    private void syncHasItemsState() {
        boolean hasInventory = hasInventory();
        if (getBlockState().getValue(CollectorBlock.HAS_ITEMS) != hasInventory) {
            CollectorBlock.setState(hasInventory, level, getBlockPos());
        }
    }

    public void doCollectionProcess() {
        doCollectionProcess(RandomSource.create());
    }

    public void doCollectionProcess(RandomSource randomSource) {
        if (!CollectorHelper.isInValidBiome(level, getBlockPos())) {
            return;
        }

        int random = randomSource.nextInt(1001);

        if (random >= MachineConfig.collectorPlasticRecoveryProbability()) {
            return;
        }

        if (!CollectorHelper.isFloatingInWater(level, getBlockPos())) {
            return;
        }

        ItemStack recoveredItemStack = CollectorHelper.getRandomRecoveredItemStack(randomSource);

        for (int i = 0; i < 5; i++) {
            // Merge/set directly: the handler rejects automation inserts
            // (extract-only slots), but passive collection must fill its own
            // output slots.
            ItemStack current = items.getStackInSlot(i);
            if (current.isEmpty()) {
                items.setItem(i, recoveredItemStack.copy());
                return;
            }
            if (ItemStack.isSameItemSameComponents(current, recoveredItemStack)
                && current.getCount() + recoveredItemStack.getCount() <= current.getMaxStackSize()) {
                ItemStack merged = current.copy();
                merged.grow(recoveredItemStack.getCount());
                items.setItem(i, merged);
                return;
            }
        }
    }

    private boolean hasInventory() {
        for (int i = 0; i < 5; i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public boolean hasItems() {
        return hasInventory();
    }

    @Override
    public boolean isOutputSlot(int index) {
        return true; // all 5 slots are extract-only output
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        MachineBlockEntity.saveInventoryItems(output, items);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        MachineBlockEntity.loadInventoryItems(input, items);
    }
}
