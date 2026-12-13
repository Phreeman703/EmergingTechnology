package io.moonman.emergingtechnology.machines.light;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.helpers.machines.LightHelper;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Hydroponic Grow Light block: horizontal facing (inherited) plus POWERED and
 * BULBTYPE (bulb colour 0-4) properties driven by the block entity; emits
 * light 15 while powered. Ported from the 1.12.2 original (custom AABBs
 * deferred to the polish pass).
 */
public class LightBlock extends MachineBlock {

    public static final BooleanProperty POWERED = BooleanProperty.create("powered");
    public static final IntegerProperty BULBTYPE = IntegerProperty.create("bulbtype", 0, 4);

    @SuppressWarnings("this-escape") // vanilla block idiom: registerDefaultState only stores the default-state field; nothing overrides it in this hierarchy
    public LightBlock(BlockBehaviour.Properties properties) {
        super(properties.lightLevel(state -> state.getValue(POWERED) ? 15 : 0));
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(POWERED, Boolean.FALSE)
            .setValue(BULBTYPE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POWERED, BULBTYPE);
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.LIGHT_BLOCK_ENTITY_FACTORY, pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
        BlockHitResult hit) {

        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof LightBlockEntity tile) {
            ItemStack itemStackHeld = player.getMainHandItem();

            if (LightHelper.isItemStackValidBulb(itemStackHeld) && tile.inventory().getStackInSlot(0).isEmpty()) {
                ItemStack remainder = tile.inventory().insert(0, itemStackHeld.copy(), false);

                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, remainder);
                }

                return InteractionResult.SUCCESS;
            }

            // No bulb in hand: open the GUI (falls through to MachineBlock)
            return super.useWithoutItem(state, level, pos, player, hit);
        }

        return InteractionResult.SUCCESS;
    }

    /**
     * Modern replacement of the 1.12 setState: setBlock with the same block
     * keeps the existing BlockEntity, no validate/re-attach dance needed.
     */
    public static void setState(boolean hasPower, int bulbType, Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        level.setBlock(pos, state.setValue(POWERED, hasPower).setValue(BULBTYPE, bulbType), 3);
    }
}
