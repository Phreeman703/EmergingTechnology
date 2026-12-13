package io.moonman.emergingtechnology.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes the protected natural-growth tick (declared on BlockBehaviour,
 * overridden by sugar cane / nether wart / cactus) to the common code: those
 * plants carry no bonemeal contract in modern vanilla, so the grow bed grows
 * them through the same random tick the world itself uses.
 */
@Mixin(BlockBehaviour.class)
public interface BlockBehaviourRandomTickInvoker {

    @Invoker("randomTick")
    void invokeRandomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random);
}
