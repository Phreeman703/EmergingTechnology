package io.moonman.emergingtechnology.mixin;

import io.moonman.emergingtechnology.machines.EnergyNetwork;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntity.class)
public abstract class BlockEntityEnergyNetworkMixin {
    @Inject(method = "setLevel", at = @At("HEAD"))
    private void emergingtechnology$invalidateOnLevel(Level level, CallbackInfo ci) {
        EnergyNetwork.invalidate(level, ((BlockEntity) (Object) this).getBlockPos());
    }

    @Inject(method = {"setRemoved", "clearRemoved"}, at = @At("HEAD"))
    private void emergingtechnology$invalidateOnRemoval(CallbackInfo ci) {
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (level != null) {
            EnergyNetwork.invalidate(level, ((BlockEntity) (Object) this).getBlockPos());
        }
    }
}
