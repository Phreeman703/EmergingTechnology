package io.moonman.emergingtechnology.content.blocks;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

// Registry-compatibility block for a platform fluid (beta.108 review): the
// stable port registered `nutrientblock`/`carbondioxideblock`, so worlds
// saved with those ids must keep resolving against the same registry keys.
// On NeoForge/Fabric the fluids are plain source instances that are never
// placed into the world by machines, so this block renders invisible (the
// vanilla LiquidBlock also renders through the fluid layer, not a
// blockstate model) and carries the fluid reference for tooling /setblock
// inspection. beta.108 review (2): the block reports the fluid's
// defaultFluidState, so it BEHAVES as the fluid too (world parity with the
// Forge LiquidBlock: physics, /setblock). KNOWN LIMITATION: client fluid
// RENDERING on NeoForge/Fabric needs sprite registration (fluid render
// registry / FluidType client extensions) that arrives with the render
// pass - until then the fluid layer may draw untextured there; Forge
// renders its registered textures.
public class FluidSourceBlock extends Block {

    private final Fluid fluid;

    public FluidSourceBlock(Fluid fluid, Properties properties) {
        super(properties);
        this.fluid = fluid;
    }

    public Fluid getFluid() {
        return this.fluid;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return this.fluid.defaultFluidState();
    }
}
