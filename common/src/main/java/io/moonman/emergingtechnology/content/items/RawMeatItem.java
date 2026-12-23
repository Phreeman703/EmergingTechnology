package io.moonman.emergingtechnology.content.items;

import net.minecraft.world.item.Item;

// Raw synthetic meat: deliberately NOT edible in the original mod (only the
// cooked variants feed). Dynamic ItemLore names the mob it was grown from.
// Ported from the stable Forge RawMeatItemBase.
public class RawMeatItem extends Item {
    private static final String DESCRIPTION_KEY = "info.emergingtechnology.rawmeat.description";

    public final String entityId;

    public RawMeatItem(Properties properties, String entityId) {
        super(SyringeItem.descriptionProperties(properties, DESCRIPTION_KEY, entityId));
        this.entityId = entityId;
    }

    public String getEntityId() {
        return this.entityId;
    }
}
