package io.moonman.emergingtechnology.machines.cooker;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.recipes.CookerRecipes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// Solar cooker: accumulates heat from sunlight and cooks food without fuel.
// Ported from the stable CookerTile (no energy — heat + progress only;
// canSeeSky checks the CELL ABOVE, the 26.2 heightmap difference).
public class CookerBlockEntity extends MachineBlockEntity {

    public static final int HEAT_CAPACITY = 675;

    private final MachineItemStackHandler items = new MachineItemStackHandler(2);
    private int heat;
    private int progress;

    public CookerBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.COOKER_BLOCK_ENTITY_TYPE, pos, state);
        items.setValidator(0, stack -> CookerRecipes.canCookItemStack(stack));
        items.setExtractOnly(1);
    }

    @Override
    public void postConstruct() {
        items.setOnChange(this::setChanged);
    }

    @Override
    public MachineItemStackHandler inventory() {
        return items;
    }

    @Override
    public void cycle() {
        if (level == null) {
            return;
        }

        CookerRecipes.ensureBuilt(level);
        updateHeat();

        ItemStack inputStack = getInputStack();
        if (inputStack.isEmpty()) {
            progress = 0;
            return;
        }

        ItemStack plannedStack = CookerRecipes.getOutputByItemStack(inputStack);
        if (plannedStack.isEmpty()) {
            return;
        }

        ItemStack outputStack = getOutputStack();
        if (!outputStack.isEmpty() && !ItemStack.isSameItemSameComponents(outputStack, plannedStack)) {
            return;
        }
        if (!outputStack.isEmpty() && outputStack.getCount() + plannedStack.getCount() > outputStack.getMaxStackSize()) {
            return;
        }

        // Not enough heat
        if (heat < MachineConfig.cookerRequiredCookingHeat()) {
            return;
        }

        if (progress < MachineConfig.cookerBaseTimeTaken()) {
            progress++;
            setChanged();
            return;
        }

        items.insertInternal(1, plannedStack.copy(), false);
        items.extract(0, 1, false);
        progress = 0;
    }

    // canSeeSky must check the CELL ABOVE the cooker: in 26.2 the cooker's own
    // cell is closed by the heightmap (skylight < 15), unlike 1.12.
    private void updateHeat() {
        if (level.canSeeSky(getBlockPos().above()) && level.isBrightOutside()) {
            setHeat(heat + MachineConfig.cookerBaseHeatGain());
        } else {
            setHeat(heat - MachineConfig.cookerBaseHeatLoss());
        }
    }

    public ItemStack getInputStack() {
        return items.getStackInSlot(0);
    }

    public ItemStack getOutputStack() {
        return items.getStackInSlot(1);
    }

    public int getHeat() {
        return heat;
    }

    public int getProgress() {
        return progress;
    }

    private void setHeat(int quantity) {
        heat = Math.max(0, Math.min(HEAT_CAPACITY, quantity));
    }

    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_HEAT -> heat;
            case FIELD_PROGRESS -> progress;
            case FIELD_MAX_PROGRESS -> MachineConfig.cookerBaseTimeTaken();
            default -> 0;
        };
    }

    @Override
    public boolean isOutputSlot(int index) {
        return index == 1;
    }

    // Stable save shape: GuiProgress + GuiHeat + Inventory.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(NbtKeys.KEY_GUI_PROGRESS, progress);
        output.putInt(NbtKeys.KEY_GUI_HEAT, heat);
        MachineBlockEntity.saveInventoryItems(output, items);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        progress = input.getIntOr(NbtKeys.KEY_GUI_PROGRESS, 0);
        heat = input.getIntOr(NbtKeys.KEY_GUI_HEAT, 0);
        MachineBlockEntity.loadInventoryItems(input, items);
    }
}
