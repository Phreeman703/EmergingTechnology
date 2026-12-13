package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// Generic machine screen wrapper (batch 4b): the stable port opened these
// machines with the generic layout; the texture carries the machine art.
public class LightScreen extends MachineScreen {
    public LightScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "lightgui.png");
    }
    @Override
    protected boolean drawProgressArrow() {
        return false; // the machine boosts/grows directly, no processing bar
    }
}
