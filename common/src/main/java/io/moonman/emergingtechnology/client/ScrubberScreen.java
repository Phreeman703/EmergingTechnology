package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// CO2 Scrubber screen: water + gas (CO2) bars, progress arrow, biochar slot.
// Ported from the 1.12 ScrubberGui layout.
public class ScrubberScreen extends MachineScreen {
    public ScrubberScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "scrubbergui.png");
    }

    // The nutrient pair carries the produced CO2 gas — same layout as the
    // diffuser (gas sprite + "Gas Storage" tooltip).
    @Override
    protected boolean nutrientIsGas() {
        return true;
    }
}
