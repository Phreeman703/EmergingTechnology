package io.moonman.emergingtechnology.machines.generators.blocks;

import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.machines.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

// Solar generator block. Collision shape ported 1:1 from 1.12.2: bottom slab
// plus a top quarter slab on the facing side (a wedge). The outline stays a
// full cube, like 1.12. Ported from the stable SolarBlock.
public class SolarBlock extends MachineBlock {

    private static final VoxelShape BASE_SLAB = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D);

    private static final VoxelShape NORTH_SHAPE = Shapes.or(BASE_SLAB, Block.box(0.0D, 8.0D, 0.0D, 16.0D, 16.0D, 8.0D));
    private static final VoxelShape SOUTH_SHAPE = Shapes.or(BASE_SLAB, Block.box(0.0D, 8.0D, 8.0D, 16.0D, 16.0D, 16.0D));
    private static final VoxelShape WEST_SHAPE = Shapes.or(BASE_SLAB, Block.box(0.0D, 8.0D, 0.0D, 8.0D, 16.0D, 16.0D));
    private static final VoxelShape EAST_SHAPE = Shapes.or(BASE_SLAB, Block.box(8.0D, 8.0D, 0.0D, 16.0D, 16.0D, 16.0D));

    public SolarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH_SHAPE;
            case WEST -> WEST_SHAPE;
            case EAST -> EAST_SHAPE;
            default -> NORTH_SHAPE;
        };
    }

    @Override
    protected BlockEntity createTile(BlockPos pos, BlockState state) {
        return MachineHooks.create(MachineHooks.SOLAR_BLOCK_ENTITY_FACTORY, pos, state);
    }
}
