package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// Waste collector screen: 5 extract-only slots, no bars (the machine has no
// energy or fluid) — the generic layout covers everything.
public class CollectorScreen extends MachineScreen {
    public CollectorScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "collectorgui.png");
    }

    @Override
    protected boolean drawEnergyBar() {
        return false;
    }

    @Override
    protected boolean drawProgressArrow() {
        return false;
    }
}
