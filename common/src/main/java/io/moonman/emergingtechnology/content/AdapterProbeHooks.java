package io.moonman.emergingtechnology.content;

import java.util.function.BiFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

// Platform override point for the adapter test block entity. Forge needs a
// block entity subclass that exposes the classic capability overrides, so the
// forge module replaces the factory during mod construction; the default
// creates the common block entity. Keeping the hook in a separate class avoids
// triggering the content class init outside the registration phase.
public final class AdapterProbeHooks {
    public static BiFunction<BlockPos, BlockState, AdapterProbeBlockEntity> BLOCK_ENTITY_FACTORY =
        AdapterProbeBlockEntity::new;

    private AdapterProbeHooks() {
    }
}
