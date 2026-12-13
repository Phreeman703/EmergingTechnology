package io.moonman.emergingtechnology.content.items;

import java.util.function.Consumer;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

// Base for syringes: tooltip carries the sampled entity's display name.
// Ported from the stable Forge SyringeItemBase.
public class SyringeItem extends Item {
    private static final String DESCRIPTION_KEY = "info.emergingtechnology.syringe.description";


    public final String entityId;

    public SyringeItem(Properties properties, String entityId) {
        super(properties);
        this.entityId = entityId;
    }

    public String getEntityId() {
        return this.entityId;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable(DESCRIPTION_KEY,
            Component.translatable(entityDisplayKey(this.entityId))));
    }

    public static String entityDisplayKey(String entityId) {
        return "entity." + entityId.replace(':', '.');
    }
}
