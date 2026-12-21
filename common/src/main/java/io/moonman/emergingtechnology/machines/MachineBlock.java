package io.moonman.emergingtechnology.machines;

import io.moonman.emergingtechnology.machines.aquaponic.AquaponicBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

// Base class for machine blocks: EntityBlock that ticks its machine block
// entity on the server, with horizontal facing on placement and a machine
// collision shape; right-click opens the machine menu (the menu type is
// resolved per machine by the block entity).
// Ported 1:1 from the stable Forge MachineBlock.
public abstract class MachineBlock extends Block implements EntityBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    // 1:1 with the stable port's machine rim shape (15/16 base slab + thin top
    // rims); the selection outline stays a full cube, same as the 1.12 original.
    private static final VoxelShape MACHINE_COLLISION_SHAPE = Shapes.or(
        Block.box(0.0D, 0.0D, 0.0D, 16.0D, 15.0D, 16.0D),
        Block.box(0.0D, 15.0D, 15.68D, 16.0D, 16.0D, 16.0D),
        Block.box(15.68D, 15.0D, 0.0D, 16.0D, 16.0D, 16.0D),
        Block.box(0.0D, 15.0D, 0.0D, 16.0D, 16.0D, 0.32D),
        Block.box(0.0D, 15.0D, 0.0D, 0.32D, 16.0D, 16.0D)
    );

    @SuppressWarnings("this-escape") // vanilla block idiom: registerDefaultState only stores the default-state field; nothing overrides it in this hierarchy
    protected MachineBlock(Properties properties) {
        super(properties.noOcclusion().pushReaction(PushReaction.IMMOVEABLE));
        this.registerDefaultState(this.stateDefinition.any());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        Direction facing = (player == null) ? Direction.NORTH : Direction.fromYRot(player.getYRot());
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return MACHINE_COLLISION_SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.createTile(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
        BlockHitResult hit) {

        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            MenuProvider provider = machine.getMenuProvider();
            if (provider != null && player instanceof ServerPlayer serverPlayer) {
                // Refresh the detailed structure tooltip before the menu
                // opens; regular ticks keep using the cheaper validity scan.
                if (machine instanceof AquaponicBlockEntity aquaponic) {
                    aquaponic.updateStructureDiagnostic();
                }
                serverPlayer.openMenu(provider);
                return InteractionResult.CONSUME;
            }
        }

        return InteractionResult.PASS;
    }

    protected abstract BlockEntity createTile(BlockPos pos, BlockState state);

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof MachineBlockEntity machine) {
                machine.tick();
            }
        };
    }
}
