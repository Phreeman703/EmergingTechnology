package io.moonman.emergingtechnology.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

// A plain source fluid without world interaction: enough for the storage and
// capability contracts (the machines never place the nutrient into the world).
public class StillFluid extends Fluid {

    public StillFluid() {
        super(Fluid.Properties.of().bucketItem(emptyBucketItem()));
    }

    private static ResourceKey<Item> emptyBucketItem() {
        return BuiltInRegistries.ITEM.getResourceKey(Items.AIR).orElseThrow();
    }

    @Override
    public ResourceKey<Item> getBucket() {
        return emptyBucketItem();
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState fluid, Direction direction) {
        return false;
    }

    @Override
    protected Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState state) {
        return Vec3.ZERO;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return 20;
    }

    @Override
    protected float getExplosionResistance() {
        return 1.0F;
    }

    @Override
    public float getHeight(FluidState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public float getOwnHeight(FluidState state) {
        return 1.0F;
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        // Never placed into the world; the legacy block is unreachable.
        return Blocks.AIR.defaultBlockState();
    }

    @Override
    public boolean isSource(FluidState state) {
        return true;
    }

    @Override
    public boolean isFalling(FluidState state) {
        return false;
    }

    @Override
    public int getAmount(FluidState state) {
        return 8;
    }

    @Override
    public VoxelShape getShape(FluidState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }
}
