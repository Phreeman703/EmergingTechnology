package io.moonman.emergingtechnology.content.items;

import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.minecraft.util.Prediction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

// Synthetic drink: config-dynamic eating (FoodItem) and, like the 1.12
// original, finishing it returns an empty PlasticBottle to the inventory
// (dropped when full); creative players keep their drink without a bottle.
// Ported from the stable Forge Drink.
public class DrinkItem extends FoodItem {

    private final Supplier<Item> bottleItem;

    public DrinkItem(Properties properties,
        IntSupplier hungerConfig, DoubleSupplier saturationConfig,
        Supplier<Item> bottleItem) {
        super(properties, hungerConfig, saturationConfig);
        this.bottleItem = bottleItem;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide() && entity instanceof Player player && !player.isCreative()) {
            ItemStack bottle = new ItemStack(this.bottleItem.get());
            if (!player.getInventory().add(bottle)) {
                player.drop(bottle, false, Prediction.SERVER_ONLY);
            }
        }
        return result;
    }
}
