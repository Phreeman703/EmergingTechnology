package io.moonman.emergingtechnology.machines.hydroponic;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.PlantHelper;
import io.moonman.emergingtechnology.helpers.machines.HydroponicHelper;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Hydroponic Grow Bed block. Right-click behaviour is 1:1 with the 1.12
 * Hydroponic.onBlockActivated: a water or lava bucket fills the bed, a growth medium
 * (dirt/clay) goes into the bed's slot, anything else opens the GUI.
 * Planting seeds ON the bed (canSustainPlant hook) arrives with the
 * plant-adapter pass — until then crops are planted beside the bed or grown
 * through the block entity directly.
 */
public class HydroponicBlock extends MachineBlock {

    public HydroponicBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.HYDROPONIC_BLOCK_ENTITY_FACTORY, pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof HydroponicBlockEntity tile) {
            // Water and lava buckets fill the bed (1.12 Hydroponic.onBlockActivated).
            if (stack.getItem() == Items.WATER_BUCKET || stack.getItem() == Items.LAVA_BUCKET) {
                if (!level.isClientSide()) {
                    var fluidId = stack.getItem() == Items.WATER_BUCKET ? ModFluidIds.WATER : ModFluidIds.LAVA;
                    int filled = tile.fluidTanks()[tile.externalFillTankIndex()]
                        .fill(fluidId, 1000, false);
                    if (filled > 0 && !player.getAbilities().instabuild) {
                        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
                    }
                }
                return InteractionResult.SUCCESS;
            }
            // Growth medium (dirt/clay — HydroponicHelper.isItemStackValid) into the bed's slot.
            if (HydroponicHelper.isItemStackValid(stack) && tile.inventory().getStackInSlot(0).isEmpty()) {
                if (!level.isClientSide()) {
                    ItemStack remainder = tile.inventory().insert(0, stack.copy(), false);
                    player.setItemInHand(InteractionHand.MAIN_HAND, remainder);
                }
                return InteractionResult.SUCCESS;
            }
            // Plant items (seeds): 1:1 with the stable canSustainPlant pass-through —
            // a seed used on the UP face plants directly onto the WATERED bed
            // (the vanilla crop placement would need the Forge-only IPlantable
            // hook, so the shared block places the mapped crop itself; survival
            // above the bed comes from the required plant-adapter mixins).
            if (PlantHelper.isSeedItem(stack.getItem()) && hit.getDirection() == Direction.UP) {
                if (!level.isClientSide() && tile.getWater() > 0
                    && level.getBlockState(pos.above()).isAir()) {
                    BlockState plant = PlantHelper.getBlockStateFromItemStackForPlanting(stack, level, pos.above());
                    if (plant != null) {
                        level.setBlock(pos.above(), plant, Block.UPDATE_CLIENTS);
                        if (!player.getAbilities().instabuild) {
                            stack.shrink(1);
                        }
                    }
                }
                return InteractionResult.SUCCESS;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    // The 1.12 block faced the placement direction; the modern machines keep
    // the shared horizontal facing from MachineBlock (no extra logic needed).
    public static Direction getFacing(BlockState state) {
        return state.getValue(FACING);
    }
}
