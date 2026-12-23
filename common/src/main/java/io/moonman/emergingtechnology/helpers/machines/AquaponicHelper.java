package io.moonman.emergingtechnology.helpers.machines;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.ContentBlocks;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.machines.classes.FishPair;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.aquaponic.AquaponicBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponicport.AquaponicPortBlock;
import io.moonman.emergingtechnology.machines.aquaponicport.AquaponicPortBlockEntity;
import io.moonman.emergingtechnology.recipes.AquaponicRecipes;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import org.jspecify.annotations.Nullable;

/**
 * Provides useful methods for the Aquaponic machine: multiblock validation,
 * water fill and fish breeding.
 * Ported from the 1.12.2 original. Fish recognition is modernised: the single
 * 1.12 "minecraft:fish" item became four separate vanilla fish items.
 */
public class AquaponicHelper {

    public static int getFluidGeneratedFromFish(MachineItemStackHandler itemHandler) {

        int generated = 0;

        int slots = itemHandler.getSlots();

        for (int i = 0; i < slots; i++) {
            ItemStack stack = itemHandler.getStackInSlot(i);

            if (isValidFish(stack)) {
                generated += stack.getCount();
            }
        }

        return generated;
    }

    public static boolean isValidFish(ItemStack itemStack) {
        return AquaponicRecipes.isFish(itemStack);
    }

    public static void tryBreedFish(MachineItemStackHandler itemHandler, boolean toExcessPool) {
        List<FishPair> uniqueFish = new ArrayList<FishPair>();
        List<FishPair> allFish = new ArrayList<FishPair>();
        int slots = itemHandler.getSlots();

        for (int i = 0; i < slots; i++) {

            if (i > 8) continue;

            ItemStack stack = itemHandler.getStackInSlot(i);
            if (isValidFish(stack)) {
                allFish.add(new FishPair(stack));
            }
        }

        if (allFish.size() == 0)
            return;

        allFish.stream().forEach(x -> {
            if (uniqueFish.stream().allMatch(y -> !ItemStack.isSameItemSameComponents(x.itemStack, y.itemStack))) {
                uniqueFish.add(new FishPair(x.itemStack));
            } else {
                uniqueFish.stream().forEach(z -> {
                    if (ItemStack.isSameItemSameComponents(z.itemStack, x.itemStack)) {
                        z.add(x.quantity);
                    }
                });
            }
        });

        // No fish
        if (uniqueFish.size() == 0)
            return;

        uniqueFish.stream().forEach(x -> {

            // If more than one of this species and species exists, continue
            if (x.quantity > 1) {
                // If passes random roll, continue
                if (new Random().nextInt(1000000) <= MachineConfig.aquaponicFishBreedProbability()) {
                    for (int i = 0; i < slots; i++) {

                        if (toExcessPool && i < 9)
                            continue;

                        // Try insert
                        ItemStack itemStack = itemHandler.insertInternal(i,
                            new ItemStack(x.itemStack.getItem(), 1), false);

                        // If successfully inserted, break
                        if (itemStack.isEmpty()) {
                            break;
                        }
                    }
                }
            }
        });
    }

    public static void fillMultiblockStructure(Level level, BlockPos pos, Direction facing) {

        Direction left = facing.getClockWise();
        Direction right = facing.getCounterClockWise();
        Direction behind = facing.getOpposite();
        List<BlockPos> positions = new ArrayList<BlockPos>();

        for (int h = 1; h < 3; h++) {
            for (int i = 0; i < 5; i++) {

                BlockPos row = pos.relative(behind, i);

                row = row.above(h);

                if (i > 0 && i < 4) {
                    positions.add(row);
                    positions.add(row.relative(left, 1));
                    positions.add(row.relative(right, 1));
                }
            }
        }

        for (BlockPos position : positions) {
            if (requiresFill(level, position)) {
                level.setBlock(position, Blocks.WATER.defaultBlockState(), 3);
            }
        }
    }

    public static void setPortControllerBlocks(AquaponicBlockEntity controller, Level level, BlockPos pos,
        Direction facing) {
        Direction left = facing.getClockWise();
        Direction right = facing.getCounterClockWise();
        Direction behind = facing.getOpposite();

        for (int i = 0; i < 5; i++) {
            List<BlockPos> positions = new ArrayList<BlockPos>();

            BlockPos row = pos.relative(behind, i);

            if (i > 0) {
                positions.add(row);
            }

            positions.add(row.relative(left, 1));
            positions.add(row.relative(left, 2));
            positions.add(row.relative(right, 1));
            positions.add(row.relative(right, 2));

            positions.stream().forEach(x -> {
                trySetAquaponicPortBlockController(controller, level, x);
            });
        }
    }

    public static boolean isValidMultiblockStructure(Level level, BlockPos pos, Direction facing) {
        return isValidBaseStructure(level, pos, facing) && isValidFrameStructure(level, pos, facing)
            && isEmptyFrameStructure(level, pos, facing);
    }

    private static boolean isValidBaseStructure(Level level, BlockPos pos, Direction facing) {

        Direction left = facing.getClockWise();
        Direction right = facing.getCounterClockWise();
        Direction behind = facing.getOpposite();

        for (int i = 0; i < 5; i++) {
            List<BlockPos> positions = new ArrayList<BlockPos>();

            BlockPos row = pos.relative(behind, i);

            if (i > 0) {
                positions.add(row);
            }

            positions.add(row.relative(left, 1));
            positions.add(row.relative(left, 2));
            positions.add(row.relative(right, 1));
            positions.add(row.relative(right, 2));

            if (!positions.stream().allMatch(x -> isValidBaseBlock(level, x)))
                return false;
        }

        return true;
    }

    private static boolean isValidFrameStructure(Level level, BlockPos pos, Direction facing) {
        Direction left = facing.getClockWise();
        Direction right = facing.getCounterClockWise();
        Direction behind = facing.getOpposite();

        for (int h = 1; h < 3; h++) {
            for (int i = 0; i < 5; i++) {
                List<BlockPos> positions = new ArrayList<BlockPos>();

                BlockPos row = pos.relative(behind, i);
                row = row.above(h);

                if (i == 0 || i == 4) {
                    positions.add(row);
                    positions.add(row.relative(left, 1));
                    positions.add(row.relative(right, 1));
                } else {
                    positions.add(row.relative(left, 2));
                    positions.add(row.relative(right, 2));
                }

                if (!positions.stream().allMatch(x -> isValidFrameBlock(level, x)))
                    return false;
            }
        }

        return true;
    }

    private static boolean isEmptyFrameStructure(Level level, BlockPos pos, Direction facing) {
        Direction left = facing.getClockWise();
        Direction right = facing.getCounterClockWise();
        Direction behind = facing.getOpposite();

        for (int h = 1; h < 3; h++) {
            for (int i = 0; i < 5; i++) {
                List<BlockPos> positions = new ArrayList<BlockPos>();

                BlockPos row = pos.relative(behind, i);
                row = row.above(h);

                if (i > 0 && i < 4) {
                    positions.add(row);
                    positions.add(row.relative(left, 1));
                    positions.add(row.relative(right, 1));
                }

                if (!positions.stream().allMatch(x -> isValidContentsBlock(level, x)))
                    return false;
            }
        }

        return true;
    }

    private static void trySetAquaponicPortBlockController(AquaponicBlockEntity controller, Level level, BlockPos pos) {
        if (level.getBlockState(pos).getBlock() instanceof AquaponicPortBlock) {
            if (level.getBlockEntity(pos) instanceof AquaponicPortBlockEntity port) {
                port.setController(controller);
            }
        }
    }

    private static boolean isValidBaseBlock(Level level, BlockPos pos) {

        BlockState state = level.getBlockState(pos);

        return state.getBlock() == ContentBlocks.AQUAPONIC_BASE
            || state.getBlock() instanceof AquaponicPortBlock;
    }

    private static boolean isValidFrameBlock(Level level, BlockPos pos) {

        BlockState state = level.getBlockState(pos);

        return state.getBlock() == ContentBlocks.AQUAPONIC_GLASS
            || state.getBlock() == ContentBlocks.AQUAPONIC_BLOCK;
    }

    private static boolean isValidContentsBlock(Level level, BlockPos pos) {

        // Water or air inside the frame (the modern equivalent of the
        // original's Blocks.WATER/Blocks.FLOWING_WATER/AIR check)
        if (level.getBlockState(pos).isAir()) {
            return true;
        }

        FluidState fluid = level.getFluidState(pos);
        return fluid.is(ModFluidIds.WATER_TAG) && fluid.createLegacyBlock().getBlock() == Blocks.WATER;
    }

    private static boolean requiresFill(Level level, BlockPos pos) {
        return level.getBlockState(pos).isAir();
    }

    /**
     * Structured result for the controller GUI. The scan walks every layer
     * instead of stopping at the first invalid block so the tooltip can show
     * both error totals and the first offending position.
     */
    public static StructureDiagnostic scanStructureDiagnostic(Level level, BlockPos pos, Direction facing) {
        Direction left = facing.getClockWise();
        Direction right = facing.getCounterClockWise();
        Direction behind = facing.getOpposite();

        int baseBad = 0;
        BlockPos baseFirst = null;
        for (int i = 0; i < 5; i++) {
            BlockPos row = pos.relative(behind, i);
            List<BlockPos> cells = new ArrayList<BlockPos>();
            if (i > 0) {
                cells.add(row);
            }
            cells.add(row.relative(left, 1));
            cells.add(row.relative(left, 2));
            cells.add(row.relative(right, 1));
            cells.add(row.relative(right, 2));
            for (BlockPos cell : cells) {
                if (!isValidBaseBlock(level, cell)) {
                    baseBad++;
                    if (baseFirst == null) {
                        baseFirst = cell;
                    }
                }
            }
        }

        int frameBad = 0;
        BlockPos frameFirst = null;
        int contentsBad = 0;
        BlockPos contentsFirst = null;
        for (int h = 1; h < 3; h++) {
            for (int i = 0; i < 5; i++) {
                BlockPos row = pos.relative(behind, i).above(h);
                List<BlockPos> frameCells = new ArrayList<BlockPos>();
                List<BlockPos> contentsCells = new ArrayList<BlockPos>();
                if (i == 0 || i == 4) {
                    frameCells.add(row);
                    frameCells.add(row.relative(left, 1));
                    frameCells.add(row.relative(right, 1));
                } else {
                    frameCells.add(row.relative(left, 2));
                    frameCells.add(row.relative(right, 2));
                }
                if (i > 0 && i < 4) {
                    contentsCells.add(row);
                    contentsCells.add(row.relative(left, 1));
                    contentsCells.add(row.relative(right, 1));
                }
                for (BlockPos cell : frameCells) {
                    if (!isValidFrameBlock(level, cell)) {
                        frameBad++;
                        if (frameFirst == null) {
                            frameFirst = cell;
                        }
                    }
                }
                for (BlockPos cell : contentsCells) {
                    if (!isValidContentsBlock(level, cell)) {
                        contentsBad++;
                        if (contentsFirst == null) {
                            contentsFirst = cell;
                        }
                    }
                }
            }
        }

        return new StructureDiagnostic(
            new LayerDiagnostic(baseBad, baseFirst),
            new LayerDiagnostic(frameBad, frameFirst),
            new LayerDiagnostic(contentsBad, contentsFirst));
    }

    public record StructureDiagnostic(
        LayerDiagnostic base,
        LayerDiagnostic frame,
        LayerDiagnostic contents) {

        public static final StructureDiagnostic EMPTY = new StructureDiagnostic(
            LayerDiagnostic.EMPTY, LayerDiagnostic.EMPTY, LayerDiagnostic.EMPTY);

        public boolean isValid() {
            return base.errors() == 0 && frame.errors() == 0 && contents.errors() == 0;
        }
    }

    public record LayerDiagnostic(int errors, @Nullable BlockPos firstError) {
        public static final LayerDiagnostic EMPTY = new LayerDiagnostic(0, null);
    }
}
