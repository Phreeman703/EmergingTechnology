package io.moonman.emergingtechnology.content.blocks;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

// Polluted terrain: right-clicking the top face converts the block into its
// clean counterpart and pops plastic waste. Breaking it yields plastic waste
// plus the clean block; pick-block yields the polluted block itself.
// Ported from the stable Forge PollutedDirt/PollutedGravel/PollutedSand with
// two deliberate additions beyond that baseline: the conversion plays a
// pickup sound and the block emits occasional ash particles.
// The waste item is read through a supplier at interaction time so block
// construction does not force the item registry holder before it exists.
public class PollutedBlock extends Block {

    private static final VoxelShape TOP_INTERACTION_SHAPE = Block.box(0.0D, 14.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    private final Supplier<Block> convertsTo;
    private final Supplier<Item> wasteItem;

    public PollutedBlock(Properties properties, Supplier<Block> convertsTo, Supplier<Item> wasteItem) {
        super(properties);
        this.convertsTo = convertsTo;
        this.wasteItem = wasteItem;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
        BlockHitResult hit) {
        if (hit.getDirection() == Direction.UP) {
            if (!level.isClientSide()) {
                level.setBlock(pos, this.convertsTo.get().defaultBlockState(), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.7F, 1.0F);
                level.addFreshEntity(new ItemEntity(level,
                    pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D,
                    new ItemStack(this.wasteItem.get())));
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        Item waste = this.wasteItem.get();
        return List.of(new ItemStack(waste), new ItemStack(this.convertsTo.get()));
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return TOP_INTERACTION_SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(24) == 0) {
            double x = pos.getX() + random.nextDouble();
            double y = pos.getY() + 1.05D;
            double z = pos.getZ() + random.nextDouble();
            level.addParticle(ParticleTypes.ASH, x, y, z, 0.0D, 0.02D, 0.0D);
        }
    }
}
