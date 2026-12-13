package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// Injector screen: water bar in the primary slot, energy bar below it,
// nutrient bar in the lower region — the 1.12 InjectorGui layout.
public class InjectorScreen extends MachineScreen {
    public InjectorScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "injectorgui.png");
    }
}
