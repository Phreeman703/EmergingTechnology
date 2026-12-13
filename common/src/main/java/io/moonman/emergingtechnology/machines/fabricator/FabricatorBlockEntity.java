package io.moonman.emergingtechnology.machines.fabricator;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentItems;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.helpers.machines.enums.FabricatorStatusEnum;
import io.moonman.emergingtechnology.machines.ProcessorMachineBlockEntity;
import io.moonman.emergingtechnology.recipes.FabricatorRecipe;
import io.moonman.emergingtechnology.recipes.FabricatorRecipes;
import io.moonman.emergingtechnology.recipes.MachineRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// The programmable polymer printer: select one of 12 programs, feed
// Filament, and it prints items while consuming energy. Ported from the
// stable FabricatorTile (ProcessorTileBase flow + selection/printing/status).
public class FabricatorBlockEntity extends ProcessorMachineBlockEntity {

    private int selection;
    private boolean printing;
    private FabricatorStatusEnum status = FabricatorStatusEnum.IDLE;

    public FabricatorBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.FABRICATOR_BLOCK_ENTITY_TYPE, pos, state, MachineContent.FABRICATOR_ENERGY_CAPACITY);
        items.setValidator(0, stack -> !stack.isEmpty() && stack.is(ContentItems.FILAMENT));
        items.setExtractOnly(1);
    }

    @Override
    protected boolean isValidInput(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ContentItems.FILAMENT);
    }

    @Override
    protected int baseEnergyUsage() {
        return MachineConfig.fabricatorEnergyBaseUsage();
    }

    @Override
    protected int baseTimeTaken() {
        return MachineConfig.fabricatorBaseTimeTaken();
    }

    @Override
    protected MachineRecipe recipeFor(ItemStack input) {
        return null; // the fabricator prints the SELECTED program, not a lookup
    }

    @Override
    public void cycle() {
        doPrinting();
        getPacket().reset();
    }

    private void doPrinting() {
        FabricatorRecipes.build();

        if (!printing) {
            status = FabricatorStatusEnum.IDLE;
            return;
        }

        ItemStack inputStack = getInputStack();
        if (inputStack.isEmpty()) {
            setProgress(0);
            status = FabricatorStatusEnum.INSUFFICIENT_INPUT;
            return;
        }

        FabricatorRecipe recipe = FabricatorRecipes.getRecipeByIndex(selection);
        if (recipe == null || recipe.getInput().isEmpty() || recipe.getOutput().isEmpty() || recipe.cost == 0) {
            setProgress(0);
            status = FabricatorStatusEnum.ERROR;
            return;
        }

        if (!ItemStack.isSameItemSameComponents(inputStack, recipe.getInput())) {
            status = FabricatorStatusEnum.INVALID_INPUT;
            return;
        }

        if (inputStack.getCount() < recipe.cost) {
            status = FabricatorStatusEnum.INSUFFICIENT_INPUT;
            return;
        }

        ItemStack outputStack = getOutputStack();
        ItemStack planned = recipe.getOutput();

        if (!outputStack.isEmpty() && !ItemStack.isSameItemSameComponents(outputStack, planned)) {
            status = FabricatorStatusEnum.INVALID_OUTPUT;
            return;
        }
        if (!outputStack.isEmpty() && outputStack.getCount() + planned.getCount() > outputStack.getMaxStackSize()) {
            status = FabricatorStatusEnum.OUTPUT_FULL;
            return;
        }

        int energyUse = getPacket().calculateEnergyUse(MachineConfig.fabricatorEnergyBaseUsage());
        if (energy.getStored() < energyUse) {
            status = FabricatorStatusEnum.INSUFFICIENT_ENERGY;
            return;
        }

        energy.extract(energyUse, false);

        if (progress < getPacket().calculateProgress(MachineConfig.fabricatorBaseTimeTaken())) {
            progress++;
            status = FabricatorStatusEnum.RUNNING;
            setChanged();
            return;
        }

        items.insertInternal(1, planned.copy(), false);
        items.extract(0, recipe.cost, false);

        setProgress(0);
        status = FabricatorStatusEnum.RUNNING;
    }

    public int getSelection() {
        return selection;
    }

    public FabricatorStatusEnum getStatus() {
        return status;
    }

    // 1:1 with the stable FabricatorContainer: input (17,35), output cell at
    // (123,35) — right of the print cell.
    @Override
    public int[][] slotLayout() {
        return new int[][] {{0, 17, 35}, {1, 123, 35}};
    }

    // 1.12 GuiFabricator button protocol (the menu forwards 100..103):
    // 100/101 = previous/next program, 102 = start printing, 103 = stop.
    @Override
    public boolean clickMenuButton(int buttonId) {
        int count = FabricatorRecipes.getRecipeCount();
        switch (buttonId) {
            case 100 -> selection = (selection <= 0) ? count - 1 : selection - 1;
            case 101 -> selection = (selection >= count - 1) ? 0 : selection + 1;
            case 102 -> printing = true;
            case 103 -> printing = false;
            default -> {
                return false;
            }
        }
        // beta.108 review fix: switching the program must discard the old
        // recipe's progress — otherwise the new program completes instantly
        // on the leftover ticks.
        if (buttonId == 100 || buttonId == 101) {
            setProgress(0);
        }
        setChanged();
        return true;
    }

    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> energy.getStored();
            case FIELD_MAX_ENERGY -> energy.getCapacity();
            case FIELD_PROGRESS -> progress;
            case FIELD_MAX_PROGRESS -> getPacket().calculateProgress(MachineConfig.fabricatorBaseTimeTaken());
            case FIELD_FAB_SELECTION -> selection;
            case FIELD_FAB_PRINTING -> printing ? 1 : 0;
            case FIELD_FAB_STATUS -> FabricatorStatusEnum.getId(status);
            default -> 0;
        };
    }

    @Override
    public boolean isOutputSlot(int index) {
        return index == 1;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(NbtKeys.KEY_GUI_SELECTION, selection);
        output.putInt(NbtKeys.KEY_GUI_PRINTING, printing ? 1 : 0);
        output.putInt(NbtKeys.KEY_GUI_STATUS, FabricatorStatusEnum.getId(status));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        selection = input.getIntOr(NbtKeys.KEY_GUI_SELECTION, 0);
        printing = input.getIntOr(NbtKeys.KEY_GUI_PRINTING, 0) == 1;
        status = FabricatorStatusEnum.getById(input.getIntOr(NbtKeys.KEY_GUI_STATUS, 0));
    }
}
