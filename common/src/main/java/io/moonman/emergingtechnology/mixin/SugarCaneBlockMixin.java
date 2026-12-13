package io.moonman.emergingtechnology.mixin;

import io.moonman.emergingtechnology.helpers.PlantAdapterHooks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Plant adapter (required mixin): sugar cane survives above a WATERED grow
 * bed (the 1.12 mod grew cane on the beds).
 */
@Mixin(SugarCaneBlock.class)
public abstract class SugarCaneBlockMixin {
    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void allowHydroponicBed(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (PlantAdapterHooks.isWateredBed(level, pos.below())) {
            cir.setReturnValue(true);
        }
    }
}
