package io.moonman.emergingtechnology.content.items;

import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

// Edible item with config-dynamic eating: hunger/saturation are read from
// MachineConfig at EAT time so config edits apply without a restart. The
// baked food component on the item properties only drives edibility and the
// eating animation.
// Ported from the stable Forge ItemFoodBase.applyConfigFoodAndConsume.
public class FoodItem extends Item {

    private final IntSupplier hungerConfig;
    private final DoubleSupplier saturationConfig;

    public FoodItem(Properties properties, IntSupplier hungerConfig, DoubleSupplier saturationConfig) {
        super(properties);
        this.hungerConfig = hungerConfig;
        this.saturationConfig = saturationConfig;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity == null) {
            return stack;
        }
        if (!level.isClientSide()) {
            if (entity instanceof Player player) {
                player.getFoodData().eat(this.hungerConfig.getAsInt(), (float) this.saturationConfig.getAsDouble());
            }
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        stack.consume(1, entity);
        return stack;
    }
}
