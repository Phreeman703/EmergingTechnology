package io.moonman.emergingtechnology.content.items;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;

// Base for syringes: dynamic ItemLore carries the sampled entity's display name.
// Ported from the stable Forge SyringeItemBase.
public class SyringeItem extends Item {
    private static final String DESCRIPTION_KEY = "info.emergingtechnology.syringe.description";
    private static final Style TOOLTIP_STYLE = Style.EMPTY.withColor(ChatFormatting.WHITE).withItalic(false);

    public final String entityId;

    public SyringeItem(Properties properties, String entityId) {
        super(descriptionProperties(properties, DESCRIPTION_KEY, entityId));
        this.entityId = entityId;
    }

    static Properties descriptionProperties(Properties properties, String descriptionKey, String entityId) {
        Component description = Component.translatable(descriptionKey,
            Component.translatable(entityDisplayKey(entityId))).withStyle(TOOLTIP_STYLE);
        return properties.component(DataComponents.LORE, new ItemLore(List.of(description)));
    }

    public String getEntityId() {
        return this.entityId;
    }

    public static String entityDisplayKey(String entityId) {
        return "entity." + entityId.replace(':', '.');
    }
}
