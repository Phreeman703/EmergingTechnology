package io.moonman.emergingtechnology.helpers.machines;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * Provides useful methods for the Harvester.
 * Ported from the 1.12.2 original (third-party Agricraft check dropped).
 */
public class HarvesterHelper {

    public static boolean isInteractableCrop(Block block) {
        // In 1.12 this only matched Agricraft crops; there is no Agricraft
        // for modern versions, so nothing is interactable for now.
        return false;
    }

    public static boolean isInteractableCropReadyForHarvest(BlockState blockState, ServerLevel level, BlockPos pos) {

        int itemCount = 0;

        List<ItemStack> drops = getCropDrops(blockState, level, pos);

        for (ItemStack drop : drops) {
            itemCount += drop.getCount();
        }

        return itemCount > 2;
    }

    private static List<ItemStack> getCropDrops(BlockState blockState, ServerLevel level, BlockPos pos) {
        return blockState.getDrops(new LootParams.Builder(level)
            .withParameter(LootContextParams.ORIGIN,
                Vec3.atCenterOf(pos))
            .withParameter(LootContextParams.TOOL,
                ItemStack.EMPTY));
    }

    private HarvesterHelper() {
    }
}
