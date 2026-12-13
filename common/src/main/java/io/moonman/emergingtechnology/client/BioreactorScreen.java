package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// Bioreactor screen (batch 4): the generic machine layout — water bar and
// energy bar top-right, progress arrow centre (the 1.12 BioreactorGui had no
// extra widgets: the syringe→sample conversion is a standard processor flow).
public class BioreactorScreen extends MachineScreen {
    public BioreactorScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "bioreactorgui.png");
    }
}
