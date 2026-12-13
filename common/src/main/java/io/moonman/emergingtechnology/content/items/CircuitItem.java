package io.moonman.emergingtechnology.content.items;

import net.minecraft.world.item.Item;

// Processor circuit carrying a core count for the Optimiser boost logic.
// Ported from the stable Forge CircuitBase/CircuitBasic/Advanced/Superior.
public class CircuitItem extends Item {

    public final int cores;

    public CircuitItem(Properties properties, int cores) {
        super(properties);
        this.cores = cores;
    }

    public int getCores() {
        return this.cores;
    }
}
