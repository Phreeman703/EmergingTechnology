package io.moonman.emergingtechnology.machines.generators.blocks;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;
import io.moonman.emergingtechnology.machines.generators.WindBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

// Wind generator block. The `turbine` blockstate mirrors the tile's turbine
// speed (0 off, 1 slow, 2 fast) for the client renderer. Collision shape
// ported 1:1 for all six facings (rotor column plus base slab at the
// mounting side): the block faces the clicked surface (floor -> column up,
// wall -> column out of the wall). Ported from the stable WindBlock.
public class WindBlock extends MachineBlock {

    /** All six directions, 1:1 with the 1.12 PropertyDirection (default UP). */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    public static final IntegerProperty TURBINE = IntegerProperty.create("turbine", 0, 2);

    private static final VoxelShape NORTH_SHAPE = Shapes.or(
        Block.box(4.0D, 4.0D, 3.2D, 12.0D, 12.0D, 16.0D),
        Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 3.2D));
    private static final VoxelShape SOUTH_SHAPE = Shapes.or(
        Block.box(4.0D, 4.0D, 0.0D, 12.0D, 12.0D, 12.8D),
        Block.box(0.0D, 0.0D, 12.8D, 16.0D, 16.0D, 16.0D));
    private static final VoxelShape WEST_SHAPE = Shapes.or(
        Block.box(3.2D, 4.0D, 4.0D, 16.0D, 12.0D, 12.0D),
        Block.box(0.0D, 0.0D, 0.0D, 3.2D, 16.0D, 16.0D));
    private static final VoxelShape EAST_SHAPE = Shapes.or(
        Block.box(0.0D, 4.0D, 4.0D, 12.8D, 12.0D, 12.0D),
        Block.box(12.8D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D));
    private static final VoxelShape UP_SHAPE = Shapes.or(
        Block.box(4.0D, 3.2D, 4.0D, 12.0D, 16.0D, 12.0D),
        Block.box(0.0D, 0.0D, 0.0D, 16.0D, 3.2D, 16.0D));
    private static final VoxelShape DOWN_SHAPE = Shapes.or(
        Block.box(4.0D, 0.0D, 4.0D, 12.0D, 12.8D, 12.0D),
        Block.box(0.0D, 12.8D, 0.0D, 16.0D, 16.0D, 16.0D));

    @SuppressWarnings("this-escape") // vanilla block idiom: registerDefaultState only stores the default-state field; nothing overrides it in this hierarchy
    public WindBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP).setValue(TURBINE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        // 6-way facing replaces the inherited horizontal one (same "facing"
        // key, default UP like 1.12) — no super call, 1:1 with the stable block.
        builder.add(FACING);
        builder.add(TURBINE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // 1:1 with the 1.12 placement: the block faces the clicked surface.
        return this.defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.WIND_BLOCK_ENTITY_FACTORY, pos, state);
    }

    // Collision shape: the six-facings override of the machine rim.
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level,
        BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case DOWN -> DOWN_SHAPE;
            case UP -> UP_SHAPE;
            case SOUTH -> SOUTH_SHAPE;
            case WEST -> WEST_SHAPE;
            case EAST -> EAST_SHAPE;
            default -> NORTH_SHAPE;
        };
    }
    /**
     * Server ticker comes from MachineBlock; the client additionally ticks the
     * tile so it can accumulate the rotor spin angle (prev/current pair,
     * lerped by the renderer — beta.108, batch 6 pull-forward).
     */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level, BlockState state,
        BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return (lvl, pos, st, be) -> {
                if (be instanceof WindBlockEntity wind) {
                    WindBlockEntity.clientTick(lvl, pos, st, wind);
                }
            };
        }
        return super.getTicker(level, state, type);
    }


}
