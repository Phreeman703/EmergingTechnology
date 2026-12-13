package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// Algae Bioreactor screen: the generic layout; the nutrient pair carries the
// CO2 gas, so its bar keeps the gas sprite and the tooltip reads "Gas
// Storage" (1:1 with the diffuser's gas handling).
public class AlgaeBioreactorScreen extends MachineScreen {
    public AlgaeBioreactorScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "algaebioreactorgui.png");
    }

    @Override
    protected boolean nutrientIsGas() {
        return true;
    }
}
