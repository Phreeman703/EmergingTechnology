package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// Generic machine screen wrapper (batch 4b): the stable port opened these
// machines with the generic layout; the texture carries the machine art.
public class DiffuserScreen extends MachineScreen {
    public DiffuserScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "diffusergui.png");
    }
    @Override
    protected boolean drawProgressArrow() {
        return false; // the machine boosts/grows directly, no processing bar
    }

    // beta.108 review fix: the nutrient pair carries the CO2 gas — the bar
    // sits in the PRIMARY slot (131,8) with the gas sprite and the tooltip
    // reads "Gas Storage" (1:1 with the 1.12 DiffuserGui layout).
    @Override
    protected boolean nutrientIsGas() {
        return true;
    }
}
