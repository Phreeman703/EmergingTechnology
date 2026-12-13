package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// Generic two-slot processor screens (shredder/processor/cooker): the 1.12
// GUI layout — energy/water bars top-right (where present), progress arrow
// centre. The cooker overrides drawEnergyBar (no energy — heat via the
// synced heat field).
public class ShredderScreen extends MachineScreen {
    public ShredderScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "shreddergui.png");
    }
}
