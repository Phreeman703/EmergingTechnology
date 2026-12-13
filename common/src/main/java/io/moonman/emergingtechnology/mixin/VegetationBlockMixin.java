package io.moonman.emergingtechnology.mixin;

import io.moonman.emergingtechnology.helpers.PlantAdapterHooks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Plant adapter (required mixin): vanilla vegetation (all crops — CropBlock
 * extends VegetationBlock — and decorative plants) survives above a WATERED
 * grow bed. Replaces the stable Forge port's IPlantable canSustainPlant hook,
 * which does not exist on the other loaders.
 */
@Mixin(VegetationBlock.class)
public abstract class VegetationBlockMixin {
    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void allowHydroponicBed(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (PlantAdapterHooks.isWateredBed(level, pos.below())) {
            cir.setReturnValue(true);
        }
    }
}
