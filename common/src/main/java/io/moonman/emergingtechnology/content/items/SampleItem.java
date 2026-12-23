package io.moonman.emergingtechnology.content.items;

import net.minecraft.world.item.Item;

// Base for mob tissue samples: dynamic ItemLore carries the sampled entity's name.
// Ported from the stable Forge SampleItemBase.
public class SampleItem extends Item {
    private static final String DESCRIPTION_KEY = "info.emergingtechnology.sample.description";

    public final String entityId;

    public SampleItem(Properties properties, String entityId) {
        super(SyringeItem.descriptionProperties(properties, DESCRIPTION_KEY, entityId));
        this.entityId = entityId;
    }

    public String getEntityId() {
        return this.entityId;
    }
}
