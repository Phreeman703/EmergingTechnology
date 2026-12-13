package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.machines.filler.FillerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;

// Forge-side Water Filler (beta.108, batch 5 pull-forward): the common block
// entity plus the classic Forge capability override. The tank refuses
// external fills (fill index -1) but stays drainable — the stable
// FillerTile.canFillFluidType(false) behaviour.
public final class ForgeFillerBlockEntity extends FillerBlockEntity {
    private final LazyOptional<IFluidHandler> fluidCap =
        LazyOptional.of(() -> ForgeAdapters.tankHandler(fluidTanks(), externalFillTankIndex(), externalDrainTankIndex()));

    public ForgeFillerBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.FILLER_BLOCK_ENTITY_TYPE, pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            return fluidCap.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidCap.invalidate();
    }
}
