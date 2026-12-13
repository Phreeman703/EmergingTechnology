package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// Harvester screen: seed store + three extract-only outputs, energy bar.
// Ported from the 1.12 HarvesterGui layout.
public class HarvesterScreen extends MachineScreen {
    public HarvesterScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "harvestergui.png");
    }

    @Override
    protected boolean drawProgressArrow() {
        return false; // the harvester acts on neighbour ticks, no processing bar
    }
}
