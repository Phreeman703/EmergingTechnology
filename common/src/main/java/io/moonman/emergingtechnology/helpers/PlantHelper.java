package io.moonman.emergingtechnology.helpers;

import io.moonman.emergingtechnology.machines.hydroponic.HydroponicBlockEntity;
import io.moonman.emergingtechnology.mixin.BlockBehaviourRandomTickInvoker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import org.jspecify.annotations.Nullable;

/**
 * Plant helpers for the CO2 Diffuser and the Hydroponic Grow Light.
 * Minimal port of the 1.12.2 original (the parts needed by the batch 4b
 * machines; the rest arrives with the hydroponics stage 3d).
 * Note: the Forge IPlantable contract has no vanilla/common equivalent, so
 * plant detection uses the bonemeal contract plus the generic "age"
 * property marker (sugar cane, nether wart and cactus grow by AGE states
 * but implement no bonemeal interface in modern vanilla).
 */
public final class PlantHelper {

    public static boolean isPlantBlock(Block block) {
        return block instanceof BonemealableBlock;
    }

    /**
     * State-based plant check: bonemeal-growable blocks plus the age-state
     * plants (the common proxy for the 1.12 IPlantable gate).
     */
    public static boolean isPlantBlock(BlockState state) {
        return isPlantBlock(state.getBlock()) || hasAgeProperty(state);
    }

    /**
     * Whether the state carries an "age" growth property (sugar cane AGE_15,
     * nether wart AGE_3, cactus AGE_15, ...).
     */
    public static boolean hasAgeProperty(BlockState state) {
        for (var property : state.getProperties()) {
            if (property instanceof IntegerProperty ageProperty
                && property.getName().equalsIgnoreCase("age")) {
                return true;
            }
        }
        return false;
    }

    /**
     * Registry path of the block itself ("nothing" for air — matches no
     * crop → boost 0).
     */
    public static String getPlantRegistryName(BlockState state) {
        if (state.isAir()) {
            return "nothing";
        }
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
    }

    /**
     * Forces one growth step on a plant block (modern replacement of the
     * original's block.updateTick call). Bonemeal-growable blocks take the
     * bonemeal path; the age-state plants (sugar cane, nether wart, cactus)
     * grow through their natural random tick — the same semantics vanilla
     * uses, invoked through the BlockBehaviour mixin invoker.
     * Returns true when the block could grow.
     */
    public static boolean forceGrowthTick(Level level, BlockState state, BlockPos position) {
        return forceGrowthTick(level, state, position, RandomSource.create());
    }

    public static boolean forceGrowthTick(Level level, BlockState state, BlockPos position, RandomSource random) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }

        if (state.getBlock() instanceof BonemealableBlock growable) {
            if (!growable.isValidBonemealTarget(level, position, state, BonemealSource.INTERACTION)) {
                return false;
            }

            if (!growable.isBonemealSuccess(level, random, position, state, BonemealSource.INTERACTION)) {
                return false;
            }

            growable.performBonemeal(serverLevel, random, position, state, BonemealSource.INTERACTION);
            return true;
        }

        if (hasAgeProperty(state)
            && state.getBlock() instanceof BlockBehaviourRandomTickInvoker growable) {
            growable.invokeRandomTick(state, serverLevel, position, random);
            return true;
        }

        return false;
    }

    /**
     * True when the crop at the position has reached its maximum age
     * (generic "age" IntegerProperty check, as in the original).
     */
    public static boolean isCropAtPositionReadyForHarvest(Level level, BlockPos position) {
        BlockState state = level.getBlockState(position);
        Block block = state.getBlock();

        if (block instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }

        for (var property : state.getProperties()) {
            if (property instanceof IntegerProperty ageProperty
                && property.getName().equalsIgnoreCase("age")) {
                int maxAge = ageProperty.getPossibleValues().stream().max(Integer::compare).orElse(0);
                int age = state.getValue(ageProperty);
                return maxAge > 0 && age == maxAge;
            }
        }

        return false;
    }

    private PlantHelper() {
    }

    // --- Harvester planting helpers (1:1 with the 1.12.2 PlantHelper; the
    // Forge IPlantable branch became a vanilla seed-to-crop mapping) ---

    public static boolean isSeedItem(Item item) {
        return getPlantBlockForItem(item) != null;
    }

    public static boolean isValidSoil(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();

        if (block instanceof FarmlandBlock) {
            return state.getValue(FarmlandBlock.MOISTURE) > 0;
        }

        if (level.getBlockEntity(pos) instanceof HydroponicBlockEntity bed) {
            return bed.getWater() > 0;
        }

        return false;
    }

    /**
     * The crop block state that a seed item plants (vanilla mapping; the 1.12
     * Forge IPlantable branch has no modern equivalent in the common code).
     */
    public static @Nullable BlockState getBlockStateFromItemStackForPlanting(ItemStack itemStack,
        Level level, BlockPos pos) {
        Item item = itemStack.getItem();
        Block block = getPlantBlockForItem(item);
        return block != null ? block.defaultBlockState() : null;
    }

    private static @Nullable Block getPlantBlockForItem(Item item) {
        if (item == Items.WHEAT_SEEDS) {
            return Blocks.WHEAT;
        }
        if (item == Items.POTATO) {
            return Blocks.POTATOES;
        }
        if (item == Items.CARROT) {
            return Blocks.CARROTS;
        }
        if (item == Items.BEETROOT_SEEDS) {
            return Blocks.BEETROOTS;
        }
        if (item == Items.SUGAR_CANE) {
            return Blocks.SUGAR_CANE;
        }
        if (item == Items.PUMPKIN_SEEDS) {
            return Blocks.PUMPKIN_STEM;
        }
        if (item == Items.MELON_SEEDS) {
            return Blocks.MELON_STEM;
        }
        return null;
    }
}
