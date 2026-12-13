package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// Processor screen: water bar in the primary slot, energy bar below it —
// the 1.12 ProcessorGui layout.
public class ProcessorScreen extends MachineScreen {
    public ProcessorScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "processorgui.png");
    }
}
