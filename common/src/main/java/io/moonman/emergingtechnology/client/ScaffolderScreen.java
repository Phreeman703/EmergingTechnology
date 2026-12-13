package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

// Tissue Scaffolder screen: scaffold/sample slots + output + energy/progress
// bars. Ported from the 1.12 ScaffolderGui layout (175x185).
public class ScaffolderScreen extends MachineScreen {
    public ScaffolderScreen(MachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "scaffoldergui.png", 185);
    }
}
